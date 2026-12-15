package ru.alfastrah.test.pages.life

import com.codeborne.selenide.Condition.attributeMatching
import com.codeborne.selenide.Condition.enabled
import com.codeborne.selenide.Condition.matchText
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.ScrollIntoViewOptions.Block.center
import com.codeborne.selenide.ScrollIntoViewOptions.instant
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$$x`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage

/**
 * Калькулятор «Страхование от несчастного случая», шаг 1 «Расчёт»
 * (`/individuals/life/protection-family/calc/`). Кнопка «Оформить полис» не нажимается.
 *
 * Тип полиса, возрастная группа и спорт заданы по умолчанию (годовой, 18-65 лет, базовое покрытие);
 * до выбора страховой суммы расчёт не проходит, вместо цены показана статичная «Минимальная стоимость от».
 */
class AccidentCalcPage : BasePage<AccidentCalcPage>("Калькулятор страхования от несчастного случая") {

    companion object {
        const val PATH = "/individuals/life/protection-family/calc/"
    }

    private val heading = `$x`("//h1[contains(normalize-space(), 'от несчастного случая')]")

    private val sumInput = `$`("input[placeholder='сумма']")

    // Кнопка-чип суммы — радио с подписью (например, «300 000»).
    private fun sumChip(sum: String) = `$x`("//label[normalize-space()='$sum']")

    // Кнопка «Рассчитать» (после расчёта превращается в «Оформить полис») — берём видимую.
    private val calculateButton
        get() = `$$x`("//button[normalize-space()='Рассчитать']")
            .filterBy(visible)
            .first()

    private val checkoutButton
        get() = `$$x`("//*[self::button or self::a or @role='button'][normalize-space()='Оформить полис']")
            .filterBy(visible)
            .first()

    // Блок цены: подпись «Стоимость полиса» и «N ₽ / год».
    private val policyPriceBlock
        get() = `$$x`("//*[normalize-space()='Стоимость полиса']/ancestor::*[contains(., '₽')][1]")
            .filterBy(visible)
            .first()

    fun openPage(): AccidentCalcPage =
        allureStep("Открыть калькулятор страхования от несчастного случая по прямой ссылке") {
            try {
                open(PATH)

                Logger.info("Открыта страница: ${url()}")
            } catch (e: Throwable) {
                fail(e, "Не удалось открыть калькулятор страхования от несчастного случая")
            }
            this
        }

    fun checkThePageIsLoaded(): AccidentCalcPage =
        allureStep("Проверить, что калькулятор страхования от несчастного случая загружен") {
            try {
                check(url()?.contains(PATH) == true) { "Открылся не калькулятор несчастного случая: ${url()}" }

                heading
                    .shouldBe(
                        visible
                            .because("Заголовок калькулятора страхования от несчастного случая должен быть виден")
                    )

                sumInput.shouldBe(visible.because("Поле «Страховая сумма» должно быть видно"))

                calculateButton.shouldBe(visible.because("Кнопка «Рассчитать» должна быть видна"))
            } catch (e: Throwable) {
                fail(e, "Калькулятор страхования от несчастного случая загрузился не полностью")
            }
            this
        }

    fun selectSum(sum: String): AccidentCalcPage = allureStep("Выбрать страховую сумму $sum ₽") {
        try {
            sumChip(sum)
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Быстрый выбор суммы $sum ₽ должен быть доступен"))
                .click()

            sumInput.shouldHave(attributeMatching("value", ".*\\d.*").because("Сумма $sum должна попасть в поле"))
        } catch (e: Throwable) {
            fail(e, "Не удалось выбрать страховую сумму")
        }
        this
    }

    fun clickCalculate(): AccidentCalcPage = allureStep("Нажать «Рассчитать»") {
        try {
            calculateButton
                .scrollIntoView(instant().block(center))
                .shouldBe(
                    enabled
                        .because("Кнопка «Рассчитать» должна стать доступной после выбора суммы")
                )
                .click()
        } catch (e: Throwable) {
            fail(e, "Не удалось нажать «Рассчитать»")
        }
        this
    }

    fun checkPolicyPriceIsShown(): AccidentCalcPage = allureStep("Проверить, что рассчитана стоимость полиса") {
        try {
            policyPriceBlock
                .scrollIntoView(instant().block(center))
                .shouldHave(
                    matchText("\\d[\\d\\s\\u00a0]*₽\\s*/\\s*год")
                        .because("После расчёта должна появиться стоимость полиса в ₽ / год")
                )

            checkoutButton
                .shouldBe(
                    visible
                        .because("После расчёта вместо «Рассчитать» должна появиться кнопка «Оформить полис»")
                )

            Logger.info("Стоимость полиса: ${policyPriceBlock.text().replace(Regex("\\s+"), " ")}")
        } catch (e: Throwable) {
            fail(e, "Не показана стоимость полиса страхования от несчастного случая")
        }
        this
    }
}
