package ru.alfastrah.test.reporting

import com.fasterxml.jackson.databind.ObjectMapper
import org.w3c.dom.Element
import ru.alfastrah.test.logger.Logger
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpClient.*
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Отправка результатов сборки AlfaSiteUI в AMIS API (Grafana).
 *
 * Запускается Jenkins'ом после прогона тестов:
 * `mvn -f AlfaSiteUI exec:java -Damis.endpoint=... -Damis.device=... -Damis.buildResult=...`
 * (см. шаг `Report to AMIS` в Jenkinsfile и docs/AMIS.md).
 *
 * Читает surefire-отчёты из `target/surefire-reports` (XML по классу теста) и отправляет в AMIS:
 * - агрегат по сборке (build_failed, tests_*, pass_rate, duration_sec);
 * - точку на каждый тест-кейс (passed/duration_sec + теги device/feature/test) — для таблицы
 *   упавших тестов в Grafana;
 * - событие-аннотацию (write_events) при неуспешной сборке со ссылками на Jenkins и Allure.
 *
 * Конфигурация — system properties (`-Damis.*`), с fallback на переменные окружения.
 * Пустой `amis.endpoint` отключает отправку.
 */
object AmisReporter {

    private const val DEFAULT_IT_SERVICE = "alfasite_ui"
    private const val DEFAULT_SOURCE = "jenkins-alfasiteui"
    private const val DEFAULT_REPORTS_DIR = "target/surefire-reports"

    private val mskTime: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    private val mapper = ObjectMapper()
    private val http: HttpClient = newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    /** Один тестsrc -кейс из surefire XML. */
    private data class TestCase(
        val className: String,
        val name: String,
        val timeSec: Double,
        val failed: Boolean,
        val skipped: Boolean
    )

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
        val durationSec: Double?,
        val reportsDir: File,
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
        val cases = parseSurefire(config.reportsDir)

        val total = cases.size
        val failed = cases.count { it.failed }
        val skipped = cases.count { it.skipped }
        val passed = total - failed - skipped
        val testsTime = cases.filter { !it.skipped }.sumOf { it.timeSec }

        val buildResult = config.buildResult ?: if (failed > 0) "FAILURE" else "SUCCESS"
        val buildFailed = if (buildResult.equals("SUCCESS", ignoreCase = true)) 0 else 1

        val points = mutableListOf<Map<String, Any>>()
        cases.filter { !it.skipped }.forEach { case ->
            points += testPoint(case, config, time)
        }
        points += summaryPoint(
            config, time, buildFailed, total, passed, failed, skipped,
            config.durationSec ?: testsTime
        )

        val payloadFile = payloadFile(config)
        payloadFile.parentFile?.mkdirs()
        val json = mapper.writeValueAsString(points)
        payloadFile.writeText(json, Charsets.UTF_8)
        Logger.info(
            "AMIS: сформировано точек ${points.size} (тестов $total, упало $failed), " +
                    "payload: ${payloadFile.path}"
        )

        if (config.dryRun) {
            Logger.info("AMIS: dry-run — отправка пропущена")
            return
        }

        val response = postJson("${config.endpoint}/write", json)
        Logger.info("AMIS: измерения отправлены, ответ: $response")

        if (buildFailed != 0 && !config.endpoint.endsWith("/test")) {
            writeEvent(config, time, total, failed)
        }
    }

    private fun testPoint(case: TestCase, config: Config, time: String): Map<String, Any> = linkedMapOf(
        "it_service" to config.itService,
        "source" to config.source,
        "time" to time,
        "measurements" to linkedMapOf(
            "passed" to if (case.failed) 0 else 1,
            "duration_sec" to case.timeSec
        ),
        "tags" to linkedMapOf(
            "device" to config.device,
            "env" to config.env,
            "result" to !case.failed,
            "feature" to featureOf(case.className),
            "test_class" to case.className,
            "test" to case.name
        )
    )

    private fun summaryPoint(
        config: Config,
        time: String,
        buildFailed: Int,
        total: Int,
        passed: Int,
        failed: Int,
        skipped: Int,
        durationSec: Double
    ): Map<String, Any> = linkedMapOf(
        "it_service" to config.itService,
        "source" to config.source,
        "time" to time,
        "measurements" to linkedMapOf(
            "build_failed" to buildFailed,
            "tests_total" to total,
            "tests_passed" to passed,
            "tests_failed" to failed,
            "tests_skipped" to skipped,
            "pass_rate" to if (passed + failed > 0) Math.round(passed * 1000.0 / (passed + failed)) / 10.0 else 0.0,
            "duration_sec" to durationSec
        ),
        "tags" to linkedMapOf(
            "device" to config.device,
            "env" to config.env,
            "result" to (buildFailed == 0)
        )
    )

    private fun writeEvent(config: Config, time: String, total: Int, failed: Int) {
        val text = "Сборка: ${config.buildUrl ?: "-"}\nAllure: ${config.allureUrl ?: "-"}\n" +
                "Тестов: $total, упало: $failed"
        val query = listOf(
            "it_service" to config.itService,
            "time" to time,
            "title" to "FAILED AlfaSiteUI ${config.device}",
            "text" to text,
            "type" to "incident",
            "tags" to "jenkins,ui,${config.device},${config.itService}"
        ).joinToString("&") { (key, value) -> "$key=${encode(value)}" }

        val request = HttpRequest.newBuilder(URI.create("${config.endpoint}/write_events?$query"))
            .timeout(Duration.ofSeconds(30))
            .header("Accept", "application/json")
            .GET()
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            error("AMIS write_events ${response.statusCode()}: ${response.body()}")
        }
        Logger.info("AMIS: событие добавлено, ответ: ${response.body()}")
    }

    private fun postJson(url: String, body: String): String {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            error("AMIS ${response.statusCode()}: ${response.body()}")
        }
        return response.body()
    }

    private fun parseSurefire(dir: File): List<TestCase> {
        if (!dir.isDirectory) {
            Logger.warn("AMIS: каталог surefire-отчётов не найден: ${dir.path}")
            return emptyList()
        }
        val files = dir.listFiles { file -> file.isFile && file.name.endsWith(".xml") }
            ?.sortedBy { it.name }
            .orEmpty()
        if (files.isEmpty()) {
            Logger.warn("AMIS: surefire-отчёты не найдены в ${dir.path}")
        }
        val factory = DocumentBuilderFactory.newInstance()
        return files.flatMap { file ->
            val document = factory.newDocumentBuilder().parse(file)
            val nodes = document.getElementsByTagName("testcase")
            (0 until nodes.length).map { index ->
                val element = nodes.item(index) as Element
                TestCase(
                    className = element.getAttribute("classname"),
                    name = element.getAttribute("name"),
                    timeSec = element.getAttribute("time").toDoubleOrNull() ?: 0.0,
                    failed = element.getElementsByTagName("failure").length > 0 ||
                            element.getElementsByTagName("error").length > 0,
                    skipped = element.getElementsByTagName("skipped").length > 0
                )
            }
        }
    }

    /** Продуктовый домен из класса теста: ru.alfastrah.test.journeys.osago.XxxTest -> osago. */
    private fun featureOf(className: String): String {
        val parts = className.split('.')
        val index = parts.indexOf("journeys")
        return if (index >= 0 && index + 1 < parts.size) parts[index + 1] else "other"
    }

    private fun payloadFile(config: Config): File =
        File(config.reportsDir.parentFile ?: File("target"), "amis-payload.json")

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

    private fun loadConfig(): Config {
        val endpoint = setting("amis.endpoint", "AMIS_ENDPOINT", "").trimEnd('/')
        val reportsDir = setting("amis.reportsDir", "AMIS_REPORTS_DIR", "").ifBlank { defaultReportsDir().path }
        return Config(
            endpoint = endpoint,
            itService = setting("amis.itService", "AMIS_IT_SERVICE", DEFAULT_IT_SERVICE),
            source = setting("amis.source", "AMIS_SOURCE", DEFAULT_SOURCE),
            device = setting("amis.device", "AMIS_DEVICE", System.getProperty("test.device") ?: "DESKTOP"),
            env = setting("amis.env", "AMIS_ENV", "PROD"),
            buildResult = setting("amis.buildResult", "AMIS_BUILD_RESULT", "").ifBlank { null },
            buildUrl = setting("amis.buildUrl", "BUILD_URL", "").ifBlank { null },
            allureUrl = setting("amis.allureUrl", "AMIS_ALLURE_URL", "").ifBlank { null },
            durationSec = setting("amis.durationSec", "AMIS_DURATION_SEC", "").toDoubleOrNull(),
            reportsDir = File(reportsDir),
            dryRun = setting("amis.dryRun", "AMIS_DRY_RUN", "false").toBoolean()
        )
    }

    /**
     * Каталог surefire-отчётов по умолчанию. `exec:java` запускается в JVM Maven, а её рабочий
     * каталог — тот, откуда вызвали `mvn` (из корня монорепозитория или из каталога модуля),
     * поэтому определяем модуль по наличию `AlfaSiteUI/pom.xml` рядом.
     */
    private fun defaultReportsDir(): File {
        val workDir = File(System.getProperty("user.dir") ?: ".")
        val moduleDir = File(workDir, "AlfaSiteUI").takeIf { File(it, "pom.xml").isFile } ?: workDir
        return File(moduleDir, DEFAULT_REPORTS_DIR)
    }

    /**
     * Значение system property (`-Damis.xxx`), иначе переменная окружения, иначе [default].
     * Плейсхолдеры вида `${...}` из pom считаем незаданными.
     */
    private fun setting(property: String, env: String, default: String): String {
        val fromProperty = System.getProperty(property)?.trim()
            ?.takeIf { it.isNotEmpty() && !it.startsWith("\${") }
        if (fromProperty != null) return fromProperty

        val fromEnv = System.getenv(env)?.trim()?.takeIf { it.isNotEmpty() }
        return fromEnv ?: default
    }
}
