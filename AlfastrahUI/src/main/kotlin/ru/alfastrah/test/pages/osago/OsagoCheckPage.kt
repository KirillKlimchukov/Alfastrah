package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage

/**
 * Проверка полиса ОСАГО по серии и номеру (`/individuals/auto/osago/proverit-osago-onlayn/`).
 */
class OsagoCheckPage : BasePage<OsagoCheckPage>("Проверка полиса ОСАГО") {

    companion object {
        const val PATH = "/individuals/auto/osago/proverit-osago-onlayn/"
    }

    // ===== Локаторы =====
    private val heading = `$x`("//h1[normalize-space()='Проверить полис ОСАГО']")
    private val policyNumberInput = `$`("input[name='NUMBER']")

    fun openPage(): OsagoCheckPage = allureStep("Открыть проверку полиса ОСАГО по прямой ссылке") {
        try {
            open(PATH)
            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Не удалось открыть страницу проверки полиса ОСАГО")
        }
        this
    }

    fun checkThePageIsLoaded(): OsagoCheckPage = allureStep("Проверить, что страница проверки полиса загружена") {
        try {
            check(url()?.contains(PATH) == true) { "Открылась не страница проверки полиса: ${url()}" }
            heading.shouldBe(visible.because("Заголовок «Проверить полис ОСАГО» должен быть виден"))
            policyNumberInput.shouldBe(visible.because("Поле номера полиса должно быть видно"))
        } catch (e: Throwable) {
            fail(e, "Страница проверки полиса ОСАГО загрузилась не полностью")
        }
        this
    }
}
