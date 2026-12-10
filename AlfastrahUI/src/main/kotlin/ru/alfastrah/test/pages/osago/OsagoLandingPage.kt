package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.enabled
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.ScrollIntoViewOptions.Block.center
import com.codeborne.selenide.ScrollIntoViewOptions.instant
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.Selenide.switchTo
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage

/**
 * Лендинг «ОСАГО» (`/individuals/auto/osago/`): CTA ведут в калькулятор и на продление.
 */
class OsagoLandingPage : BasePage<OsagoLandingPage>("Лендинг ОСАГО") {

    companion object {
        const val PATH = "/individuals/auto/osago/"
    }

    // ===== Локаторы =====
    private val heading = `$x`("//h1[normalize-space()='ОСАГО']")

    private val buyOnlineLink = `$x`("//a[normalize-space()='купить онлайн']")

    private val calculateLink = `$x`("//a[normalize-space()='рассчитать страховку']")

    private val prolongLink = `$x`("//a[normalize-space()='продлить полис']")

    // Быстрая форма расчёта на лендинге (то же поле номера, что и в калькуляторе).
    private val fastFormPlateInput = `$x`("//form[contains(@class,'calculator-fast-form')]//input[@id='AUTO_NUMBER']")

    private val fastFormCalculateButton = `$`("button#btnCalculate")

    fun openPage(): OsagoLandingPage = allureStep("Открыть лендинг ОСАГО по прямой ссылке") {
        try {
            open(PATH)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open OSAGO landing: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): OsagoLandingPage = allureStep("Проверить, что лендинг ОСАГО загружен") {
        try {
            check(url()?.contains(PATH) == true) { "Открылся не лендинг ОСАГО: ${url()}" }
            heading.shouldBe(visible.because("Заголовок «ОСАГО» должен быть виден"))
        } catch (e: Throwable) {
            fail(e, "OSAGO landing is not fully loaded: ${e.message}")
        }
        this
    }

    fun checkFastCalcFormIsShown(): OsagoLandingPage = allureStep("Проверить быструю форму расчёта на лендинге") {
        try {
            fastFormPlateInput.shouldBe(visible.because("Поле номера авто в быстрой форме должно быть видно"))

            fastFormCalculateButton
                .shouldBe(visible.because("Кнопка «Рассчитать» должна быть видна"))
                .shouldBe(enabled.because("Кнопка «Рассчитать» в быстрой форме должна быть доступна"))
        } catch (e: Throwable) {
            fail(e, "Fast calc form is not shown: ${e.message}")
        }
        this
    }

    fun clickBuyOnline(): OsagoCalcPage = allureStep("Нажать «купить онлайн»") {
        try {
            buyOnlineLink
                .shouldBe(visible.because("Ссылка «купить онлайн» должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Failed to click «купить онлайн»: ${e.message}")
        }
        OsagoCalcPage()
    }

    fun clickCalculateInsurance(): OsagoCalcPage = allureStep("Нажать «рассчитать страховку»") {
        try {
            // Ссылка в тексте «Как рассчитать стоимость» открывается в НОВОЙ вкладке (target=_blank).
            calculateLink
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Ссылка «рассчитать страховку» должна быть видна"))
                .click()

            switchTo().window(1)
        } catch (e: Throwable) {
            fail(e, "Failed to click «рассчитать страховку»: ${e.message}")
        }
        OsagoCalcPage()
    }

    fun clickProlong(): OsagoProlongationPage = allureStep("Нажать «продлить полис»") {
        try {
            prolongLink
                .shouldBe(visible.because("Ссылка «продлить полис» должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Failed to click «продлить полис»: ${e.message}")
        }
        OsagoProlongationPage()
    }
}
