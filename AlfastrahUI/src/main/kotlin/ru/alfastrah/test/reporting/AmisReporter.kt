package ru.alfastrah.test.reporting

import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.reporting.AllureResults.ReportKey
import ru.alfastrah.test.reporting.AllureResults.TestResult
import ru.alfastrah.test.reporting.AllureResults.setting
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpClient.newBuilder
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Отправка результатов сборки AlfaSiteUI в AMIS API (Grafana).
 *
 * Запускается Jenkins'ом после прогона тестов:
 * `mvn -f AlfaSiteUI exec:java -Damis.endpoint=... -Damis.device=... -Damis.buildResult=...`
 * (см. шаг `Report to AMIS` в Jenkinsfile и docs/AMIS.md).
 *
 * Единственный источник данных о тестах — `target/allure-results`: в одном `*-result.json` лежат и статус,
 * и ошибка, и ссылка на видео, поэтому сопоставлять разные отчёты по именам не нужно.
 * В AMIS уходит по одному `GET /write` на точку. В `value` — только 0 (успех) или 1 (падение), остальное — теги:
 * - `measurement=ui_test` — точка на каждый тест (теги device/env/feature/test_class/test/scenario;
 *   у упавшего теста — ещё `error`, `allure` и `video`);
 * - `measurement=ui_build` — точка на сборку (у неуспешной — тег `allure`);
 * - событие-аннотацию (write_events) при неуспешной сборке со ссылками на Jenkins, Allure и видео упавших тестов.
 *
 * Сгенерированный Allure-отчёт нужен только для ссылки на конкретный тест: его uid появляется при генерации.
 * Если отчёта нет, тег `allure` ведёт на отчёт сборки целиком.
 *
 * Длительности и счётчики намеренно не отправляются: все значения попадают в одно поле `value`
 * и при усреднении на графике смешались бы с 0/1.
 *
 * Конфигурация — system properties (`-Damis.*`), с fallback на переменные окружения.
 * Пустой `amis.endpoint` отключает отправку.
 */
object AmisReporter {

    private const val DEFAULT_IT_SERVICE = "alfasite_ui"
    private const val DEFAULT_SOURCE = "jenkins-alfasiteui"
    private const val DEFAULT_ALLURE_REPORT_DIR = "allure-report"
    private const val MAX_ERROR_LENGTH = 200

    private val mskTime: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    private val http: HttpClient = newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    /** Параметры запуска. */
    private data class Config(
        val endpoint: String,
        val itService: String,
        val source: String,
        val device: String,
        val env: String,
        val buildResult: String?,
        val buildUrl: String?,
        val allureUrl: String?,
        val videoUrl: String?,
        val allureResultsDir: File,
        val allureReportDir: File,
        val dryRun: Boolean
    )

    @JvmStatic
    fun main(args: Array<String>) {
        val config = loadConfig()

        if (config.endpoint.isBlank()) {
            Logger.info("AMIS: endpoint не задан — отправка отключена")
            return
        }

        val time = LocalDateTime.now(ZoneId.of("Europe/Moscow")).format(mskTime)

        val results = AllureResults.read(config.allureResultsDir, MAX_ERROR_LENGTH)

        val total = results.size

        val failed = results.count { it.failed }

        val buildResult = config.buildResult ?: if (failed > 0) "FAILURE" else "SUCCESS"

        val buildPassed = buildResult.equals("SUCCESS", ignoreCase = true)

        val reportUids = AllureResults.reportUids(config.allureReportDir)

        val urls = results
            .filter { !it.skipped }
            .map { testUrl(it, config, time, reportUids) } + buildUrl(buildPassed, config, time)

        val payloadFile = payloadFile(config)

        payloadFile.parentFile?.mkdirs()

        payloadFile.writeText(urls.joinToString("\n"), Charsets.UTF_8)

        Logger.info("AMIS: сформировано точек ${urls.size} (тестов $total, упало $failed), payload: ${payloadFile.path}")

        if (config.dryRun) {
            Logger.info("AMIS: dry-run — отправка пропущена")
            return
        }

        urls.forEach { get(it) }

        Logger.info("AMIS: измерения отправлены")

        if (!buildPassed && !config.endpoint.endsWith("/test")) {
            writeEvent(config, time, results)
        }
    }

    private fun testUrl(
        result: TestResult,
        config: Config,
        time: String,
        reportUids: Map<ReportKey, String>
    ): String {
        val tags = mutableListOf(
            "feature" to featureOf(result.javaClass),
            "test_class" to result.className,
            "test" to result.name,
            "scenario" to result.scenario
        )

        // Теги только у упавших: тексты ошибок и ссылки уникальны и раздували бы число серий в InfluxDB.
        if (result.failed) {
            result.error?.let { tags += "error" to it }

            AllureResults.link(result, config.allureUrl, reportUids)?.let { tags += "allure" to it }

            result.videoUrl?.let { tags += "video" to it }
        }

        return writeUrl(
            config = config,
            time = time,
            measurement = "ui_test",
            passed = !result.failed,
            tags = tags
        )
    }

    private fun buildUrl(passed: Boolean, config: Config, time: String): String {
        val tags = mutableListOf(
            "feature" to "build",
            "test_class" to "Сборка целиком",
            "test" to "build"
        )

        if (!passed) {
            config.allureUrl?.let { tags += "allure" to it }
        }

        return writeUrl(
            config = config,
            time = time,
            measurement = "ui_build",
            passed = passed,
            tags = tags
        )
    }

    /** `value` — последним: так запрос проще читать и сверять с тем, что видно в Grafana. */
    private fun writeUrl(
        config: Config,
        time: String,
        measurement: String,
        passed: Boolean,
        tags: List<Pair<String, String>>
    ): String {
        val params = listOf(
            "it_service" to config.itService,
            "measurement" to measurement,
            "source" to config.source,
            "time" to time,
            "device" to config.device,
            "env" to config.env
        ) + tags + listOf(
            "result" to passed.toString(),
            "value" to if (passed) "0" else "1"
        )

        return "${config.endpoint}/write?${query(params)}"
    }

    private fun writeEvent(config: Config, time: String, results: List<TestResult>) {
        val failed = results.filter { it.failed }

        val videoUrls = if (config.videoUrl != null) listOf(config.videoUrl) else failed.mapNotNull { it.videoUrl }

        val videoText = videoUrls.joinToString("\n")

        val text = "Сборка: ${config.buildUrl ?: "-"}\nAllure: ${config.allureUrl ?: "-"}\n" +
                "Видео: ${videoText.ifBlank { "-" }}\n" +
                "Тестов: ${results.size}, упало: ${failed.size}"

        val params = listOf(
            "it_service" to config.itService,
            "time" to time,
            "title" to "FAILED AlfaSiteUI ${config.device}",
            "text" to text,
            "type" to "incident",
            "tags" to "jenkins,ui,${config.device},${config.itService}"
        )

        val response = get("${config.endpoint}/write_events?${query(params)}")

        Logger.info("AMIS: событие добавлено, ответ: $response")
    }

    private fun get(url: String): String {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header("Accept", "application/json")
            .GET()
            .build()

        val response = http.send(request, HttpResponse.BodyHandlers.ofString())

        if (response.statusCode() !in 200..299) {
            error("AMIS ${response.statusCode()}: ${response.body()}")
        }

        return response.body()
    }

    /** Продуктовый домен из класса теста: ru.alfastrah.test.journeys.osago.XxxTest -> osago. */
    private fun featureOf(className: String): String {
        val parts = className.split('.')
        val index = parts.indexOf("journeys")
        return if (index >= 0 && index + 1 < parts.size) parts[index + 1] else "other"
    }

    private fun payloadFile(config: Config): File =
        File(config.allureResultsDir.parentFile ?: File("target"), "amis-payload.txt")

    private fun query(params: List<Pair<String, String>>): String =
        params.joinToString("&") { (key, value) -> "$key=${encode(value)}" }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

    private fun loadConfig(): Config {
        val endpoint = setting("amis.endpoint", "AMIS_ENDPOINT", "").trimEnd('/')

        return Config(
            endpoint = endpoint,
            itService = setting("amis.itService", "AMIS_IT_SERVICE", DEFAULT_IT_SERVICE),
            source = setting("amis.source", "AMIS_SOURCE", DEFAULT_SOURCE),
            device = setting("amis.device", "AMIS_DEVICE", System.getProperty("test.device") ?: "DESKTOP"),
            env = setting("amis.env", "AMIS_ENV", "PROD"),
            buildResult = setting("amis.buildResult", "AMIS_BUILD_RESULT", "").ifBlank { null },
            buildUrl = setting("amis.buildUrl", "BUILD_URL", "").ifBlank { null },
            allureUrl = setting("amis.allureUrl", "AMIS_ALLURE_URL", "").ifBlank { null },
            videoUrl = setting("amis.videoUrl", "AMIS_VIDEO_URL", "").ifBlank { null },
            allureResultsDir = File(
                setting("amis.allureResultsDir", "AMIS_ALLURE_RESULTS_DIR", "")
                    .ifBlank { AllureResults.defaultResultsDir().path }
            ),
            allureReportDir = File(
                setting("amis.allureReportDir", "AMIS_ALLURE_REPORT_DIR", DEFAULT_ALLURE_REPORT_DIR)
            ),
            dryRun = setting("amis.dryRun", "AMIS_DRY_RUN", "false").toBoolean()
        )
    }
}
