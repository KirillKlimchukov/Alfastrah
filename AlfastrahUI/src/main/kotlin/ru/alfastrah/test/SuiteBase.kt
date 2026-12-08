package ru.alfastrah.test


import com.codeborne.selenide.Selenide
import com.codeborne.selenide.WebDriverRunner
import io.qameta.allure.Allure
import io.qameta.allure.AttachmentOptions
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInfo
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import ru.alfastrah.test.initializers.SelenideInitializer
import ru.alfastrah.test.logger.Logger

@Execution(ExecutionMode.CONCURRENT)
open class SuiteBase {

    companion object {
        // Общий на все параллельные тест-инстансы лок: Selenide.Configuration — глобальный
        // статический объект, поэтому настройку capabilities и Selenide.open() нужно
        // сериализовать между потоками, а не только внутри одного экземпляра SuiteBase.
        private val configLock = Any()
    }

    val testData = TestData()
    val testContext = TestContext(testData)

    @BeforeEach

    fun setUp(testInfo: TestInfo) {

        // У параметризованных тестов имя метода одинаково — добавляем displayName, чтобы логи не затирали друг друга
        val methodName = testInfo.testMethod.map { it.name }.orElse(testInfo.displayName)!!

        Logger.startTestLog(
            if (testInfo.displayName.startsWith("[")) "${methodName}_${testInfo.displayName}" else methodName
        )

        initSelenide(testInfo)

    }

    private fun initSelenide(testInfo: TestInfo) {

        synchronized(configLock) {
            SelenideInitializer(testData)
                .setSelenideLoggers()
                .configureSelenide(testInfo)
                .setupWebDriverManager()

            Selenide.open()
        }
        // CDP-команда действует на конкретный драйвер потока, лок не нужен
        SelenideInitializer(testData).applyExtraHeaders()
    }

    @AfterEach
    fun tearDown() {
        try {
            if (testData.isRemote && WebDriverRunner.hasWebDriverStarted()) {
                val sessionId = WebDriverRunner.getWebDriver().toString()
                    .substringAfter("(").substringBefore(")")
                val selenoidBase = testData.remoteSelenoidHost.substringBefore("/wd/hub")
                Allure.attachment("video", "text/uri-list", "$selenoidBase/video/$sessionId.mp4")
            }
        } finally {
            if (WebDriverRunner.hasWebDriverStarted()) {
                Selenide.closeWebDriver()
                if (testData.isRemote) {
                    Thread.sleep(3000)
                }
            }
            attachTestLog()
        }
    }

    private fun attachTestLog() {
        val logFile = Logger.finishTestLog()
        if (logFile != null && logFile.exists()) {
            Allure.attachment(
                "Лог автотеста",
                "text/plain",
                logFile.inputStream(),
                AttachmentOptions.withFileExtension("log")
            )
        }
    }
}
