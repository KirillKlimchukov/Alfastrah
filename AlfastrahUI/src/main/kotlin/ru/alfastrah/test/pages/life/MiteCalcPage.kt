package ru.alfastrah.test.pages.life

import com.codeborne.selenide.Condition.cssClass
import com.codeborne.selenide.Condition.enabled
import com.codeborne.selenide.Condition.exactText
import com.codeborne.selenide.Condition.matchText
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.ScrollIntoViewOptions.Block.center
import com.codeborne.selenide.ScrollIntoViewOptions.instant
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$$`
import com.codeborne.selenide.Selenide.`$$x`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage

/**
 * Калькулятор «Страхование от укуса клеща» (АльфаКлещ), шаг 1 «Расчёт»
 * (`/individuals/life/mite/calc/`). Кнопка «Выбрать» (переход к оформлению) не нажимается.
 */
class MiteCalcPage : BasePage<MiteCalcPage>("Калькулятор страхования от клеща") {

    companion object {
        const val PATH = "/individuals/life/mite/calc/"
    }

    private val heading = `$x`("//h1[contains(normalize-space(), 'от укуса клеща')]")

    private val paramsHeading = `$x`("//h2[normalize-space()='Параметры для расчета']")

    // Поля формы: у них стабильные name.
    private val cityInput = `$`("input[name='city']")

    private val adultsInput = `$`("input[name='adults_num']")

    private val childrenInput = `$`("input[name='children_num']")

    // Подсказка города (jQuery-autocomplete): на странице несколько контейнеров, виден только открытый.
    private fun citySuggestion(city: String) =
        `$$`("div.autocomplete-suggestions .autocomplete-suggestion")
            .filterBy(visible)
            .findBy(exactText(city))

    // На странице две кнопки «Рассчитать» (под разные раскладки) — берём видимую.
    private val calculateButton
        get() = `$$x`("//button[normalize-space()='Рассчитать']")
            .filterBy(visible)
            .first()

    // Результат: блок «Выберите программу страхования» со строкой программы;
    // в строке — ссылка «О программе» и цена в ₽.
    private val programsHeading = `$x`("//*[normalize-space()='Выберите программу страхования']")

    private val programRowWithPrice
        get() = `$$x`("//a[normalize-space()='О программе']/ancestor::*[contains(., '₽')][1]")
            .filterBy(visible)
            .first()

    fun openPage(): MiteCalcPage = allureStep("Открыть калькулятор страхования от клеща по прямой ссылке") {
        try {
            open(PATH)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open mite calculator: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): MiteCalcPage =
        allureStep("Проверить, что калькулятор страхования от клеща загружен") {
            try {
                check(url()?.contains(PATH) == true) { "Открылся не калькулятор клеща: ${url()}" }

                heading.shouldBe(visible.because("Заголовок калькулятора страхования от клеща должен быть виден"))

                paramsHeading.shouldBe(visible.because("Блок «Параметры для расчета» должен быть виден"))

                cityInput.shouldBe(visible.because("Поле «Город» должно быть видно"))

                calculateButton.shouldBe(visible.because("Кнопка «Рассчитать» должна быть видна"))
            } catch (e: Throwable) {
                fail(e, "Mite calculator is not fully loaded: ${e.message}")
            }
            this
        }

    fun fillCity(city: String): MiteCalcPage = allureStep("Указать город «$city»") {
        try {
            cityInput
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Поле города должно быть видно"))
                .shouldBe(enabled.because("Поле города должно быть доступно для ввода"))

            // Поле js-city-autocomplete (isSelect=true): город нужно выбрать из списка подсказок. Если набрать имя
            // целиком, поле станет is-valid без выбора, но идентификатор города не проставится и расчёт не пойдёт —
            // поэтому вводим префикс и кликаем подсказку с точным названием.
            cityInput.setValue(city.dropLast(2))

            citySuggestion(city)
                .shouldBe(visible.because("Подсказка города «$city» должна появиться"))
                .click()

            cityInput.shouldHave(cssClass("is-valid").because("Город «$city» должен быть принят полем"))
        } catch (e: Throwable) {
            fail(e, "Failed to fill city: ${e.message}")
        }
        this
    }

    fun fillAdults(count: Int): MiteCalcPage = allureStep("Указать число взрослых: $count") {
        try {
            adultsInput
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Поле числа взрослых должно быть видно"))
                .setValue(count.toString())
        } catch (e: Throwable) {
            fail(e, "Failed to fill adults count: ${e.message}")
        }
        this
    }

    fun fillChildren(count: Int): MiteCalcPage = allureStep("Указать число детей: $count") {
        try {
            childrenInput
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Поле числа детей должно быть видно"))
                .setValue(count.toString())
        } catch (e: Throwable) {
            fail(e, "Failed to fill children count: ${e.message}")
        }
        this
    }

    fun clickCalculate(): MiteCalcPage = allureStep("Нажать «Рассчитать»") {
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

    fun checkProgramWithPriceIsShown(): MiteCalcPage =
        allureStep("Проверить, что расчёт выдал программу со стоимостью") {
            try {
                programsHeading
                    .shouldBe(
                        visible
                            .because("После расчёта должен появиться блок «Выберите программу страхования»")
                    )

                programRowWithPrice
                    .scrollIntoView(instant().block(center))
                    .shouldHave(
                        matchText("\\d[\\d\\s\\u00a0]*₽")
                            .because("В строке программы должна быть стоимость в рублях")
                    )

                Logger.info("Программа: ${programRowWithPrice.text().replace(Regex("\\s+"), " ")}")
            } catch (e: Throwable) {
                fail(e, "Mite calculation result is not shown: ${e.message}")
            }
            this
        }
}
