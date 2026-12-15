package ru.alfastrah.test.initializers

import com.codeborne.selenide.Configuration
import com.codeborne.selenide.WebDriverRunner
import com.codeborne.selenide.logevents.LogEvent
import com.codeborne.selenide.logevents.LogEvent.EventStatus
import com.codeborne.selenide.logevents.LogEventListener
import com.codeborne.selenide.logevents.SelenideLogger
import io.github.bonigarcia.wdm.WebDriverManager
import io.qameta.allure.selenide.AllureSelenide
import org.junit.jupiter.api.TestInfo
import org.openqa.selenium.remote.Augmenter
import org.openqa.selenium.chromium.HasCdp
import org.openqa.selenium.logging.LogType
import org.openqa.selenium.logging.LoggingPreferences
import org.openqa.selenium.remote.DesiredCapabilities
import ru.alfastrah.test.TestData
import ru.alfastrah.test.enums.Browser
import ru.alfastrah.test.logger.Logger
import java.util.logging.Level


class SelenideInitializer(
    private val testData: TestData
) {

    fun setSelenideLoggers(): SelenideInitializer {

        SelenideLogger.addListener(
            "slf4j",
            object : LogEventListener {
                override fun afterEvent(logEvent: LogEvent) {
                    when (logEvent.status) {
                        EventStatus.PASS -> Logger.info("Selenide: ${logEvent.element} ${logEvent.subject}")
                        EventStatus.FAIL ->
                            Logger.warn("Selenide action failed: ${logEvent.element} ${logEvent.subject}")

                        else -> Logger.debug("Selenide action: ${logEvent.element} ${logEvent.subject}")
                    }
                }

                override fun beforeEvent(logEvent: LogEvent) {
                    // Заглушка на случай дебага
                }
            }
        )

        SelenideLogger.addListener(
            "AllureSelenide", AllureSelenide()
                .screenshots(true)
                .savePageSource(true)
        )
        return this
    }


    fun configureSelenide(testInfo: TestInfo): SelenideInitializer {

        Configuration.baseUrl = testData.baseUrl
        Configuration.browser = testData.browser.browserName
        Configuration.browserVersion = testData.browser.version
        Configuration.browserCapabilities = testData.browser.capabilities
        Configuration.webdriverLogsEnabled = true
        Configuration.browserSize = testData.device.browserSize
        Configuration.headless = false
        Configuration.pageLoadTimeout = 120_000L
        Configuration.timeout = 15_000
        // eager: open() возвращается после DOMContentLoaded, не дожидаясь картинок/счётчиков/чат-виджета.
        // Готовность страницы подтверждают явные ожидания в checkThePageIsLoaded().
        Configuration.pageLoadStrategy = "eager"
        Configuration.reportsFolder = "target/allure-results/screenshots"

        configureRemoteCapabilities(testInfo, testData)

        return this
    }

    private fun configureRemoteCapabilities(testInfo: TestInfo, testData: TestData) {
        if (testData.isRemote) {
            Configuration.remote = testData.remoteSelenoidHost

            val selenoidOptions: HashMap<String, Any> = HashMap()
            selenoidOptions.apply {
                put("enableVNC", true)
                put("enableVideo", true)
                // Экран Selenoid по умолчанию меньше окна браузера: видео обрезается, низа страницы (футера) не видно.
                put("screenResolution", testData.device.screenResolution)
                put("name", testInfo.displayName)
                put("sessionTimeout", "3m")
            }

            // merge() не мутирует исходный объект, поэтому selenoid-опции обязаны попадать
            // в новую копию DesiredCapabilities. Копия ещё и защищает capabilities из enum
            // Browser (это общий синглтон для параллельных тестов) от мутации.
            val capabilities = DesiredCapabilities(Configuration.browserCapabilities)
            capabilities.setCapability("selenoid:options", selenoidOptions)
            capabilities.setCapability("goog:loggingPrefs", LoggingPreferences().apply {
                enable(LogType.BROWSER, Level.ALL)
                enable(LogType.PERFORMANCE, Level.ALL)
            })
            Configuration.browserCapabilities = capabilities
        }
    }

    /**
     * Добавляет кастомный заголовок ко всем HTTP-запросам браузера через CDP (Network.setExtraHTTPHeaders).
     * Вызывать после старта драйвера (Selenide.open()) и до первого перехода на сайт.
     */
    fun applyExtraHeaders(): SelenideInitializer {
        if (testData.curatorHeaderName.isBlank()) return this

        val driver = Augmenter().augment(WebDriverRunner.getWebDriver())
        val cdp = driver as? HasCdp
            ?: throw IllegalStateException(
                "Драйвер не поддерживает CDP: заголовок ${testData.curatorHeaderName} не передать"
            )

        cdp.executeCdpCommand("Network.enable", emptyMap())
        cdp.executeCdpCommand(
            "Network.setExtraHTTPHeaders",
            mapOf("headers" to mapOf(testData.curatorHeaderName to testData.curatorHeaderValue))
        )
        Logger.info("Добавлен заголовок ${testData.curatorHeaderName} для всех запросов браузера")
        return this
    }

    fun setupWebDriverManager(): SelenideInitializer {

        // При удалённом запуске драйвер создаёт Selenoid: локальный chromedriver/geckodriver
        // не нужен (WebDriverManager его не скачивает и не разрешает версию).
        if (testData.isRemote) {
            Logger.info("Remote mode: selenoid ${testData.remoteSelenoidHost}, local webdriver setup skipped")
            return this
        }

        when (testData.browser) {
            Browser.CHROME_128 -> {
                System.setProperty("chromeoptions.args", "--remote-allow-origins=*")
                System.setProperty("webdriver.chrome.args", "--lang=ru")

                WebDriverManager
                    .chromedriver()
                    .ignoreDriverVersions()
                    .setup()
            }

            Browser.FIREFOX_121 -> WebDriverManager
                .firefoxdriver()
                .driverVersion("121")
                .setup()
        }
        return this
    }
}
