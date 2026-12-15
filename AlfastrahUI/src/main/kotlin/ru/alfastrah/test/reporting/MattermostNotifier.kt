package ru.alfastrah.test.reporting

import com.fasterxml.jackson.databind.ObjectMapper
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.reporting.AllureResults.setting
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Сообщение об упавших тестах в канал Mattermost через Incoming Webhook (см. docs/MATTERMOST.md).
 *
 * `mvn exec:java -Dexec.mainClass=ru.alfastrah.test.reporting.MattermostNotifier`
 *
 * Одно сообщение на неуспешную сборку: по каждому упавшему тесту — название, ошибка, ссылки на видео
 * и отчёт. При успешной сборке ничего не отправляется. Пустой `mattermost.webhookUrl` отключает отправку.
 */
object MattermostNotifier {

    private const val MAX_ERROR_LENGTH = 500

    /** Остальные упавшие смотрят в отчёте: сообщение Mattermost ограничено по длине. */
    private const val MAX_TESTS_IN_MESSAGE = 10

    private val json = ObjectMapper()

    @JvmStatic
    fun main(args: Array<String>) {
        // Адрес webhook — секрет: не логируем и не пишем в payload
        val webhookUrl = setting("mattermost.webhookUrl", "MATTERMOST_WEBHOOK_URL", "")
        val dryRun = setting("mattermost.dryRun", "MATTERMOST_DRY_RUN", "false").toBoolean()

        if (webhookUrl.isBlank() && !dryRun) {
            Logger.info("Mattermost: webhook не задан — отправка отключена")
            return
        }

        val resultsDir = File(
            setting("mattermost.allureResultsDir", "MATTERMOST_ALLURE_RESULTS_DIR", "")
                .ifBlank { AllureResults.defaultResultsDir().path }
        )

        val results = AllureResults.read(resultsDir, MAX_ERROR_LENGTH)
        val failed = results.filter { it.failed }
        val buildResult = setting("mattermost.buildResult", "MATTERMOST_BUILD_RESULT", "")
        val buildFailed = buildResult.isNotBlank() && !buildResult.equals("SUCCESS", ignoreCase = true)

        if (failed.isEmpty() && !buildFailed) {
            Logger.info("Mattermost: падений нет — сообщение не отправляется")
            return
        }

        val text = message(results, failed)
        val payload = json.writeValueAsString(mapOf("text" to text))

        val payloadFile = File(resultsDir.parentFile ?: File("target"), "mattermost-payload.json")
        payloadFile.parentFile?.mkdirs()
        payloadFile.writeText(payload, Charsets.UTF_8)

        if (dryRun) {
            Logger.info("Mattermost: dry-run — отправка пропущена, payload: ${payloadFile.path}")
            return
        }

        post(webhookUrl, payload)

        Logger.info("Mattermost: сообщение отправлено (упало ${failed.size})")
    }

    private fun message(results: List<AllureResults.TestResult>, failed: List<AllureResults.TestResult>): String {
        val device = setting("mattermost.device", "MATTERMOST_DEVICE", System.getProperty("test.device") ?: "DESKTOP")
        val buildUrl = setting("mattermost.buildUrl", "BUILD_URL", "").ifBlank { null }
        val allureUrl = setting("mattermost.allureUrl", "MATTERMOST_ALLURE_URL", "").ifBlank { null }
        val reportDir = File(setting("mattermost.allureReportDir", "MATTERMOST_ALLURE_REPORT_DIR", "allure-report"))
        val reportUids = AllureResults.reportUids(reportDir)

        val summary = when {
            results.isEmpty() -> "сборка упала, результатов тестов нет"
            failed.isEmpty() -> "сборка упала, упавших тестов нет (всего ${results.size})"
            else -> "упало ${failed.size} из ${results.size}"
        }

        val header = listOfNotNull(
            "#### :red_circle: UI-тесты $device: $summary",
            links("Сборка" to buildUrl, "Allure-отчёт" to allureUrl)
        )

        val tests = failed.take(MAX_TESTS_IN_MESSAGE).map { test ->
            listOfNotNull(
                "**${test.scenario}**",
                // Блок кода: текст ошибки не размечается и не упоминает пользователей через @
                test.error?.let { "```\n${it.replace("```", "'''")}\n```" },
                links("Видео" to test.videoUrl, "Отчёт по тесту" to AllureResults.link(test, allureUrl, reportUids))
            ).joinToString("\n")
        }

        val rest = (failed.size - MAX_TESTS_IN_MESSAGE)
            .takeIf { it > 0 }
            ?.let { "…и ещё $it — см. Allure-отчёт" }

        return (listOf(header.joinToString("\n")) + tests + listOfNotNull(rest)).joinToString("\n\n")
    }

    /** `[Название](url) · [Название](url)`, ссылки без адреса пропускаются; null — если не осталось ни одной. */
    private fun links(vararg links: Pair<String, String?>): String? =
        links.mapNotNull { (title, url) -> url?.let { "[$title]($it)" } }
            .joinToString(" · ")
            .ifEmpty { null }

    private fun post(url: String, payload: String) {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json; charset=utf-8")
            .POST(HttpRequest.BodyPublishers.ofString(payload, Charsets.UTF_8))
            .build()

        val client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.ofString())

        if (response.statusCode() !in 200..299) {
            error("Mattermost ${response.statusCode()}: ${response.body()}")
        }
    }
}
