package ru.alfastrah.test.pages.housing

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
 * Калькулятор страхования ипотеки, шаг 1 «Расчёт» (`/individuals/housing/mortgage/calc/`).
 * Даты и остаток долга — синтетические тестовые значения; оформление («Оформить») не нажимается.
 *
 * Банк-кредитор (Сбербанк), вид имущества (квартира), пол, профессия и срок страхования заполнены по умолчанию.
 */
class MortgageCalcPage : BasePage<MortgageCalcPage>("Калькулятор страхования ипотеки") {

    companion object {
        const val PATH = "/individuals/housing/mortgage/calc/"
    }

    private val heading = `$x`("//h1[contains(normalize-space(), 'ипотек')]")

    // Поля формы: у них стабильные name.
    private val debtInput = `$`("input[name='creditValue']")

    private val creditDocDateInput = `$`("input[name='dateCreditDoc']")

    private val cityInput = `$`("input[name='city']")

    private val buildYearInput = `$`("input[name='property[year]']")

    private val birthDateInput = `$`("input[name='insurer[dateOfBirth]']")

    // Быстрый выбор города (ссылка под полем) и подсказка автокомплита.
    private fun cityQuickLink(city: String) =
        `$$x`("//*[self::a or self::button or self::span][normalize-space()='$city']")
            .filterBy(visible)
            .first()

    // Спорт — select2: исходный <select> скрыт, кликабельна соседняя обёртка.
    private val sportSelect = `$x`("//select[@name='life[sportId]']/following-sibling::span[1]")

    private fun sportOption(name: String) =
        `$$x`("//*[@role='option' or self::li][normalize-space()='$name']")
            .filterBy(visible)
            .first()

    private fun radioLabel(text: String) =
        `$$x`("//label[normalize-space()='$text']")
            .filterBy(visible)
            .first()

    private val calculateButton
        get() = `$$x`("//button[normalize-space()='Рассчитать']")
            .filterBy(visible)
            .first()

    private val checkoutButton
        get() = `$$x`("//*[self::button or self::a or @role='button'][normalize-space()='Оформить']")
            .filterBy(visible)
            .first()

    private val policyPriceBlock
        get() = `$$x`("//*[normalize-space()='Стоимость полиса']/ancestor::*[contains(., '₽')][1]")
            .filterBy(visible)
            .first()

    fun openPage(): MortgageCalcPage = allureStep("Открыть калькулятор страхования ипотеки по прямой ссылке") {
        try {
            open(PATH)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open mortgage calculator: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): MortgageCalcPage =
        allureStep("Проверить, что калькулятор страхования ипотеки загружен") {
            try {
                check(url()?.contains(PATH) == true) { "Открылся не калькулятор ипотеки: ${url()}" }

                heading
                    .shouldBe(
                        visible
                            .because("Заголовок калькулятора страхования ипотеки должен быть виден")
                    )

                debtInput.shouldBe(visible.because("Поле «Остаток долга по ипотеке» должно быть видно"))

                calculateButton.shouldBe(visible.because("Кнопка «Рассчитать» должна быть видна"))
            } catch (e: Throwable) {
                fail(e, "Mortgage calculator is not fully loaded: ${e.message}")
            }
            this
        }

    fun fillLoan(debt: String, creditDocDate: String): MortgageCalcPage =
        allureStep("Указать кредит: остаток долга $debt ₽, дата кредитного договора $creditDocDate") {
            try {
                debtInput
                    .scrollIntoView(instant().block(center))
                    .shouldBe(visible.because("Поле «Остаток долга» должно быть видно"))
                    .setValue(debt)

                creditDocDateInput
                    .scrollIntoView(instant().block(center))
                    .shouldBe(visible.because("Поле даты кредитного договора должно быть видно"))
                    .setValue(creditDocDate)
            } catch (e: Throwable) {
                fail(e, "Failed to fill loan data: ${e.message}")
            }
            this
        }

    fun fillProperty(city: String, buildYear: Int): MortgageCalcPage =
        allureStep("Указать объект: город «$city», год постройки $buildYear") {
            try {
                cityQuickLink(city)
                    .scrollIntoView(instant().block(center))
                    .shouldBe(visible.because("Быстрый выбор города «$city» должен быть доступен"))
                    .click()

                buildYearInput
                    .scrollIntoView(instant().block(center))
                    .shouldBe(visible.because("Поле года постройки должно быть видно"))
                    .setValue(buildYear.toString())
            } catch (e: Throwable) {
                fail(e, "Failed to fill property data: ${e.message}")
            }
            this
        }

    fun fillBorrower(birthDate: String, sport: String): MortgageCalcPage =
        allureStep("Указать заёмщика: дата рождения $birthDate, спорт «$sport», без хронических заболеваний") {
            try {
                birthDateInput
                    .scrollIntoView(instant().block(center))
                    .shouldBe(visible.because("Поле даты рождения заёмщика должно быть видно"))
                    .setValue(birthDate)

                // Календарь после ввода даты перекрывает поле «Спорт» — уходим фокусом, чтобы он закрылся.
                birthDateInput.pressTab()

                sportSelect.shouldBe(visible.because("Поле «Спорт» должно быть видно"))

                sportSelect
                    .scrollIntoView(instant().block(center))
                    .click()

                sportOption(sport)
                    .shouldBe(visible.because("Вариант спорта «$sport» должен быть в списке"))
                    .click()

                radioLabel("Нет заболевания")
                    .scrollIntoView(instant().block(center))
                    .click()
            } catch (e: Throwable) {
                fail(e, "Failed to fill borrower data: ${e.message}")
            }
            this
        }

    fun clickCalculate(): MortgageCalcPage = allureStep("Нажать «Рассчитать»") {
        try {
            calculateButton
                .scrollIntoView(instant().block(center))
                .shouldBe(
                    enabled
                        .because("Кнопка «Рассчитать» должна стать доступной после заполнения формы")
                )
                .click()
        } catch (e: Throwable) {
            fail(e, "Failed to click calculate: ${e.message}")
        }
        this
    }

    fun checkPolicyPriceIsShown(): MortgageCalcPage = allureStep("Проверить, что рассчитана стоимость полиса") {
        try {
            policyPriceBlock
                .scrollIntoView(instant().block(center))
                .shouldHave(
                    matchText("\\d[\\d\\s\\u00a0]*₽\\s*/\\s*год")
                        .because("После расчёта должна появиться стоимость полиса в ₽ / год")
                )

            checkoutButton.shouldBe(visible.because("После расчёта должна появиться кнопка «Оформить»"))

            Logger.info("Стоимость полиса: ${policyPriceBlock.text().replace(Regex("\\s+"), " ")}")
        } catch (e: Throwable) {
            fail(e, "Mortgage policy price is not shown: ${e.message}")
        }
        this
    }
}
