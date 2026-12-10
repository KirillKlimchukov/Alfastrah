package ru.alfastrah.test.pages.housing

import com.codeborne.selenide.Condition.*
import com.codeborne.selenide.ScrollIntoViewOptions.Block.center
import com.codeborne.selenide.ScrollIntoViewOptions.instant
import com.codeborne.selenide.Selenide
import com.codeborne.selenide.Selenide.*
import com.codeborne.selenide.SelenideElement
import com.codeborne.selenide.WebDriverRunner.url
import org.openqa.selenium.Keys
import ru.alfastrah.test.data.TestAddress
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage
import java.time.Duration

/**
 * Калькулятор страхования квартиры «АльфаКвартира», шаг 1 «Расчёт»
 * (`/individuals/housing/flat/calculator/`). Оформление и оплата не затрагиваются.
 *
 * Стоимость полиса появляется только после выбора адреса из подсказок DaData (город → улица → дом);
 * до этого кнопка «Перейти к оформлению» неактивна, а вместо цены показана статичная «Минимальная стоимость от».
 */
class FlatCalcPage : BasePage<FlatCalcPage>("Калькулятор страхования квартиры") {

    companion object {
        const val PATH = "/individuals/housing/flat/calculator/"
    }

    private val heading = `$x`("//h1[contains(normalize-space(), 'страхования квартиры')]")

    // Поля адреса: id задан разработчиками осмысленно (city/street/houseNumber/flat), подсказки — DaData.
    private val cityInput = `$`("input#city")
    private val streetInput = `$`("input#street")
    private val houseInput = `$`("input#houseNumber")
    private val flatInput = `$`("input#flat")

    // Выпадающий список подсказок DaData (tooltip под полем): у каждого поля свой, виден только открытый.
    // js-dadata-list__item — поведенческий хук разработчиков, не стилевой класс.
    private val visibleSuggestions get() = `$$`("div.js-dadata-list__item").filterBy(visible)

    // Блок цены: рядом с подписью «Стоимость полиса» — «N ₽ / год». Блок дублируется под раскладки, берём видимый.
    private val policyPriceBlock
        get() = `$$x`("//*[normalize-space()='Стоимость полиса']/ancestor::*[contains(., '₽')][1]")
            .filterBy(visible)
            .first()

    // Кнопка продублирована под раскладки — берём видимую.
    private val checkoutButton
        get() = `$$x`("//button[normalize-space()='Перейти к оформлению']")
            .filterBy(visible).first()

    fun openPage(): FlatCalcPage = allureStep("Открыть калькулятор страхования квартиры по прямой ссылке") {
        try {
            open(PATH)
            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open flat calculator: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): FlatCalcPage = allureStep("Проверить, что калькулятор квартиры загружен") {
        try {
            check(url()?.contains(PATH) == true)
            { "Открылся не калькулятор квартиры: ${url()}" }

            heading
                .shouldBe(
                    visible
                        .because("Заголовок калькулятора страхования квартиры должен быть виден")
                )

            cityInput
                .shouldBe(
                    visible
                        .because("Поле «Город / н. п.» должно быть видно")
                )
        } catch (e: Throwable) {
            fail(e, "Flat calculator is not fully loaded: ${e.message}")
        }
        this
    }

    fun checkCheckoutIsBlockedWithoutAddress(): FlatCalcPage =
        allureStep("Проверить, что без адреса переход к оформлению недоступен") {
            try {
                checkoutButton
                    .scrollIntoView(instant().block(center))
                    .shouldNotBe(
                        enabled
                            .because("Без адреса кнопка «Перейти к оформлению» должна быть неактивна")
                    )
            } catch (e: Throwable) {
                fail(e, "Checkout button is enabled without address: ${e.message}")
            }
            this
        }

    fun fillAddress(address: TestAddress): FlatCalcPage =
        allureStep("Указать адрес квартиры: ${address.city}, ${address.street}, д. ${address.house}") {
            try {
                typeAndPickSuggestion(cityInput, address.city)

                typeAndPickSuggestion(streetInput, address.street)

                typeAndPickSuggestion(houseInput, address.house)

                address.flat?.let {
                    flatInput
                        .scrollIntoView(instant().block(center))
                        .setValue(it)
                }

                // Расчёт стартует по уходу фокуса с последнего поля.
                // (заголовок «Адрес квартиры» на MOBILE скрыт, поэтому снимаем фокус программно)
                Selenide.executeJavaScript<Any>("document.activeElement && document.activeElement.blur()")
            } catch (e: Throwable) {
                fail(e, "Failed to fill flat address: ${e.message}")
            }
            this
        }

    fun checkPolicyPriceIsShown(): FlatCalcPage =
        allureStep("Проверить, что рассчитана стоимость полиса и доступно оформление") {
            try {
                policyPriceBlock
                    .scrollIntoView(instant().block(center))
                    .shouldHave(
                        matchText("\\d[\\d\\s\\u00a0]*₽\\s*/\\s*год")
                            .because("После выбора адреса должна появиться стоимость полиса в ₽ / год")
                    )

                checkoutButton
                    .shouldBe(
                        enabled
                            .because("После расчёта кнопка «Перейти к оформлению» должна стать активной")
                    )

                Logger.info("Стоимость полиса: ${policyPriceBlock.text().replace(Regex("\\s+"), " ")}")
            } catch (e: Throwable) {
                fail(e, "Flat policy price is not shown: ${e.message}")
            }
            this
        }

    /**
     * Вводит текст и выбирает первую подсказку DaData. Подсказки иногда не открываются после мгновенного
     * ввода — тогда перебиваем последний символ, чтобы вызвать повторный запрос.
     */
    private fun typeAndPickSuggestion(input: SelenideElement, text: String) {
        input
            .scrollIntoView(instant().block(center))
            .shouldBe(visible.because("Поле адреса должно быть видно"))
            .shouldBe(enabled.because("Поле адреса должно быть доступно для ввода"))
            .click()

        input.clear()

        input.setValue(text)

        try {
            visibleSuggestions
                .first()
                .shouldBe(visible, Duration.ofSeconds(3))
        } catch (_: Throwable) {
            // Подсказки иногда не открываются после мгновенного ввода — перебиваем последний символ.
            input.sendKeys(Keys.BACK_SPACE, text.last().toString())
        }

        visibleSuggestions
            .first()
            .shouldBe(visible.because("Подсказка адреса для «$text» должна появиться"))
            .click()
    }
}
