package ru.alfastrah.test.reporting

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import ru.alfastrah.test.logger.Logger
import java.io.File

/**
 * Чтение результатов прогона из Allure и общие настройки репортеров ([AmisReporter], [MattermostNotifier]).
 */
object AllureResults {

    private const val DEFAULT_ALLURE_RESULTS_DIR = "target/allure-results"

    private val json = ObjectMapper()

    /** Результат одного теста из Allure. [className] — `@DisplayName` класса, [javaClass] — его полное имя. */
    data class TestResult(
        val id: String,
        val className: String,
        val javaClass: String,
        val name: String,
        val scenario: String,
        val failed: Boolean,
        val skipped: Boolean,
        val error: String?,
        val videoUrl: String?,
        val reportKey: ReportKey,
        val stop: Long
    )

    /** Ключ теста в сгенерированном отчёте: отчёт переносит эти поля из результатов без изменений. */
    data class ReportKey(val fullName: String, val scenario: String, val start: Long)

    /** Ссылка на тест в отчёте сборки: `<allureUrl>/#testresult/<uid>`, без uid — на отчёт целиком. */
    fun link(result: TestResult, allureUrl: String?, reportUids: Map<ReportKey, String>): String? {
        val reportUrl = allureUrl ?: return null

        val uid = reportUids[result.reportKey] ?: return reportUrl

        return "${reportUrl.trimEnd('/')}/#testresult/$uid"
    }

    /**
     * Результаты тестов из `*-result.json`. При перезапусках (`rerunFailingTestsCount`) на один тест
     * приходится несколько файлов — берётся последняя попытка.
     */
    fun read(dir: File, maxErrorLength: Int): List<TestResult> {
        val files = jsonFiles(dir, "-result.json")

        if (files.isEmpty()) {
            Logger.warn("Allure: результаты Allure не найдены: ${dir.path}")
        }

        return files
            .map { toTestResult(json.readTree(it), dir, maxErrorLength) }
            .groupBy { it.id }
            .map { (_, attempts) -> attempts.maxBy { it.stop } }
            .sortedWith(compareBy({ it.javaClass }, { it.name }))
    }

    private fun toTestResult(node: JsonNode, dir: File, maxErrorLength: Int): TestResult {
        val labels = node.path("labels").associate { it.path("name").asText() to it.path("value").asText() }

        val status = node.path("status").asText()

        val fullName = node.path("fullName").asText()

        val scenario = node.path("name").asText()

        val uniqueId = labels["junit.platform.uniqueid"]

        return TestResult(
            id = uniqueId ?: node.path("historyId").asText(),
            className = labels["suite"].orEmpty(),
            javaClass = labels["testClass"].orEmpty(),
            name = testName(uniqueId, labels["testMethod"] ?: fullName.substringAfterLast('.')),
            scenario = scenario,
            failed = status == "failed" || status == "broken",
            skipped = status == "skipped",
            error = errorText(node.path("statusDetails").path("message").asText(), maxErrorLength),
            videoUrl = videoUrl(node, dir),
            reportKey = ReportKey(fullName, scenario, node.path("start").asLong()),
            stop = node.path("stop").asLong()
        )
    }

    /**
     * Имя теста в том же виде, что и в surefire (чтобы не разорвать серии в Grafana):
     * `footerToCalcTest(ProductCalc)[1]` для параметризованного теста, имя метода — для обычного.
     */
    private fun testName(uniqueId: String?, method: String): String {
        val template = Regex("\\[test-template:[^(]+\\(([^)]*)\\)]/\\[test-template-invocation:#(\\d+)]")
            .find(uniqueId.orEmpty())
            ?: return method

        val (parameters, index) = template.destructured

        val types = parameters.split(',')
            .joinToString(", ") { it.trim().substringAfterLast('.') }

        return "$method($types)[$index]"
    }

    /** Первая строка ошибки без технических подробностей — то, что читают в Grafana и Mattermost. */
    private fun errorText(message: String, maxLength: Int): String? =
        message.lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.substringBefore(" (технически:")
            // Адреса лямбд меняются от прогона к прогону и ничего не говорят о причине
            ?.replace(Regex("\\$\\\$Lambda[^\\s,]*"), "")
            ?.replace('\\', '/')
            ?.replace(Regex("[\\s\\p{Cntrl}]+"), " ")
            ?.trim()
            ?.let { if (it.length > maxLength) it.take(maxLength - 1) + "…" else it }

    /**
     * Ссылка на видео Selenoid: вложение `text/uri-list`, которое кладёт `SuiteBase` в `@AfterEach`.
     * Оно может лежать как у самого теста, так и внутри шага, поэтому ищем по всему дереву.
     */
    private fun videoUrl(node: JsonNode, dir: File): String? =
        node.findValues("attachments")
            .flatten()
            .filter { it.path("type").asText() == "text/uri-list" }
            .firstNotNullOfOrNull { readHttpLine(File(dir, it.path("source").asText())) }

    /** uid тестов из сгенерированного отчёта Allure (`data/test-cases/<uid>.json`). */
    fun reportUids(dir: File): Map<ReportKey, String> {
        val files = jsonFiles(File(dir, "data/test-cases"), ".json")

        if (files.isEmpty()) {
            Logger.warn("Allure: Allure-отчёт не найден, ссылки будут на отчёт сборки целиком: ${dir.path}")
        }

        return files.associate { file ->
            val node = json.readTree(file)

            val key = ReportKey(
                fullName = node.path("fullName").asText(),
                scenario = node.path("name").asText(),
                start = node.path("time").path("start").asLong()
            )

            key to node.path("uid").asText()
        }
    }

    private fun jsonFiles(dir: File, suffix: String): List<File> =
        dir.listFiles { file -> file.isFile && file.name.endsWith(suffix) }
            ?.sortedBy { it.name }
            .orEmpty()

    private fun readHttpLine(file: File): String? =
        file.takeIf { it.isFile }
            ?.readLines(Charsets.UTF_8)
            ?.map { it.trim() }
            ?.firstOrNull { it.startsWith("http") }

    /**
     * Каталог результатов Allure по умолчанию. `exec:java` запускается в JVM Maven, а её рабочий
     * каталог — тот, откуда вызвали `mvn` (из корня монорепозитория или из каталога модуля),
     * поэтому определяем модуль по наличию `AlfaSiteUI/pom.xml` рядом.
     */
    fun defaultResultsDir(): File {
        val workDir = File(System.getProperty("user.dir") ?: ".")
        val moduleDir = File(workDir, "AlfaSiteUI").takeIf { File(it, "pom.xml").isFile } ?: workDir
        return File(moduleDir, DEFAULT_ALLURE_RESULTS_DIR)
    }

    /**
     * Значение system property (`-Damis.xxx`), иначе переменная окружения, иначе [default].
     * Плейсхолдеры вида `${...}` из pom считаем незаданными.
     */
    fun setting(property: String, env: String, default: String): String {
        val fromProperty = System.getProperty(property)?.trim()
            ?.takeIf { it.isNotEmpty() && !it.startsWith("\${") }
        if (fromProperty != null) return fromProperty

        val fromEnv = System.getenv(env)?.trim()?.takeIf { it.isNotEmpty() }
        return fromEnv ?: default
    }
}
