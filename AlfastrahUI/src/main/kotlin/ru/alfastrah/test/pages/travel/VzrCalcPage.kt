package ru.alfastrah.test.pages.travel

import com.codeborne.selenide.CollectionCondition
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.ScrollIntoViewOptions.Block.center
import com.codeborne.selenide.ScrollIntoViewOptions.instant
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$$`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.`$$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage

/**
 * Калькулятор «Страхование выезжающих за рубеж» (ВЗР), шаг 1 «Расчёт»
 * (`/individuals/travel/vzr/calculator/`). Оформление (шаги 2–3) не затрагивается.
 */
class VzrCalcPage : BasePage<VzrCalcPage>("Калькулятор ВЗР") {

    companion object {
        const val PATH = "/individuals/travel/vzr/calculator/"
    }

    private val heading = `$x`("//h1[contains(normalize-space(), 'Калькулятор страховки для выезда')]")

    private val tripParamsHeading = `$x`("//*[normalize-space()='Выберите параметры поездки']")

    private val travelDatesInput = `$`("input#vzrTravelDatesInput")

    // На странице несколько кнопок с одним id (под разные раскладки) — берём видимую.
    private val calculateButton
        get() = `$$`("button#vzrCalculateBtn")
            .filterBy(visible)
            .first()

    // Быстрый выбор страны — кнопки-«чипы» под полем страны.
    private fun countryChip(name: String) = `$x`("//button[normalize-space()='$name']")

    // Поля дат рождения участников; первое — для первого участника.
    // Пока поле не активировано, видна только обёртка с плейсхолдером; настоящий input скрыт.
    private val firstBirthdatePlaceholder = `$x`("//*[normalize-space()='Первый участник*'][not(*)]")

    private val participantsHeading = `$x`("//*[normalize-space()='Даты рождения участников поездки']")

    private val firstBirthdateInput = `$`("input[name='vzrBirthdatesCompanion']")

    // Результат расчёта: список программ (карточки с data-type='program'), у каждой своя цена в рублях.
    private val programsHeading = `$x`("//*[normalize-space()='Выберите программу']")

    private val programCardsWithPrice = `$$x`("//li[@data-type='program'][contains(., '₽')]")

    fun openPage(siteUrl: String = ""): VzrCalcPage = allureStep("Открыть калькулятор ВЗР по прямой ссылке $siteUrl") {
        try {
            // Пустой siteUrl — основной домен (Configuration.baseUrl).
            open(siteUrl + PATH)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Не удалось открыть калькулятор страхования для выезжающих за рубеж")
        }
        this
    }

    fun checkThePageIsLoaded(): VzrCalcPage = allureStep("Проверить, что калькулятор ВЗР загружен") {
        try {
            check(url()?.contains(PATH) == true) { "Открылся не калькулятор ВЗР: ${url()}" }

            heading.shouldBe(visible.because("Заголовок калькулятора ВЗР должен быть виден"))

            tripParamsHeading.shouldBe(visible.because("Блок «Выберите параметры поездки» должен быть виден"))

            travelDatesInput.shouldBe(visible.because("Поле дат поездки должно быть видно"))

            calculateButton.shouldBe(visible.because("Кнопка «Рассчитать стоимость» должна быть видна"))
        } catch (e: Throwable) {
            fail(e, "Калькулятор страхования для выезжающих за рубеж загрузился не полностью")
        }
        this
    }

    fun chooseCountry(name: String): VzrCalcPage = allureStep("Выбрать страну поездки «$name»") {
        try {
            countryChip(name)
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Быстрый выбор страны «$name» должен быть доступен"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Не удалось выбрать страну «$name»")
        }
        this
    }

    fun fillFirstParticipantBirthdate(date: String): VzrCalcPage =
        allureStep("Указать дату рождения первого участника") {
            try {
                firstBirthdatePlaceholder
                    .scrollIntoView(instant().block(center))
                    .shouldBe(visible.because("Поле «Первый участник» должно быть видно"))
                    .click()

                firstBirthdateInput
                    .shouldBe(visible.because("Поле даты рождения участника должно стать активным"))
                    .setValue(date)

                // На touch-раскладках открывается календарь-попап, перекрывающий кнопку, — закрываем кликом вне его.
                participantsHeading.click()
            } catch (e: Throwable) {
                fail(e, "Не удалось ввести дату рождения путешественника")
            }
            this
        }

    fun clickCalculate(): VzrCalcPage = allureStep("Нажать «Рассчитать стоимость»") {
        try {
            calculateButton
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Кнопка «Рассчитать стоимость» должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Не удалось нажать «Рассчитать»")
        }
        this
    }

    fun checkProgramsWithPricesAreShown(): VzrCalcPage =
        allureStep("Проверить, что расчёт выдал программы со стоимостью") {
            try {
                programsHeading
                    .scrollIntoView(instant().block(center))
                    .shouldBe(
                        visible
                            .because("После расчёта сайт должен показать блок «Выберите программу»")
                    )

                programCardsWithPrice.shouldHave(
                    CollectionCondition
                        .sizeGreaterThanOrEqual(1)
                        .because("Минимум одна программа страхования должна показать стоимость в рублях")
                )

                Logger.info("Программ со стоимостью: ${programCardsWithPrice.size()}")
            } catch (e: Throwable) {
                fail(e, "Не показан результат расчёта страхования для выезжающих за рубеж")
            }
            this
        }
}
