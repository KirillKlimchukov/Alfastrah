package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage

/**
 * Лендинг «Е-ОСАГО» (`/individuals/auto/eosago/`): в первом экране кнопки «Купить» и «Продлить».
 */
class EosagoLandingPage : BasePage<EosagoLandingPage>("Лендинг Е-ОСАГО") {

    companion object {
        const val PATH = "/individuals/auto/eosago/"
    }

    // ===== Локаторы =====
    private val heading = `$x`("//h1[normalize-space()='Е-ОСАГО — электронный полис ОСАГО']")

    // «Купить» на странице встречается несколько раз, поэтому скоупим на первый экран:
    // ближайший предок заголовка, в котором есть обе кнопки.
    private val buyButton = `$x`(
        "//h1/ancestor::*[.//a[normalize-space()='Продлить']][1]//a[normalize-space()='Купить']"
    )

    private val prolongButton = `$x`(
        "//h1/ancestor::*[.//a[normalize-space()='Купить']][1]//a[normalize-space()='Продлить']"
    )

    fun openPage(): EosagoLandingPage = allureStep("Открыть лендинг Е-ОСАГО по прямой ссылке") {
        try {
            open(PATH)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open E-OSAGO landing: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): EosagoLandingPage = allureStep("Проверить, что лендинг Е-ОСАГО загружен") {
        try {
            check(url()?.contains(PATH) == true) { "Открылся не лендинг Е-ОСАГО: ${url()}" }
            heading.shouldBe(visible.because("Заголовок «Е-ОСАГО — электронный полис ОСАГО» должен быть виден"))

            buyButton.shouldBe(visible.because("Кнопка «Купить» в первом экране должна быть видна"))

            prolongButton.shouldBe(visible.because("Кнопка «Продлить» в первом экране должна быть видна"))
        } catch (e: Throwable) {
            fail(e, "E-OSAGO landing is not fully loaded: ${e.message}")
        }
        this
    }

    fun clickBuy(): OsagoCalcPage = allureStep("Нажать «Купить»") {
        try {
            buyButton
                .shouldBe(visible.because("Кнопка «Купить» должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Failed to click «Купить»: ${e.message}")
        }
        OsagoCalcPage()
    }

    fun clickProlong(): OsagoProlongationPage = allureStep("Нажать «Продлить»") {
        try {
            prolongButton
                .shouldBe(visible.because("Кнопка «Продлить» должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Failed to click «Продлить»: ${e.message}")
        }
        OsagoProlongationPage()
    }
}
