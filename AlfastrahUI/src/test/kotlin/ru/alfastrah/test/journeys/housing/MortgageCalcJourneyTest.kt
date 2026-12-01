package ru.alfastrah.test.journeys.housing

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("Жильё")
@DisplayName("Ипотека: расчёт стоимости страхования ипотеки")
class MortgageCalcJourneyTest : SuiteBase() {

    @Test
    @Story("HOUSING-02 — Расчёт страхования ипотеки: кредит, объект, заёмщик → стоимость полиса")
    @DisplayName("Ипотека: расчёт выдаёт стоимость полиса")
    @Description(
        """
            1.  Открыть калькулятор страхования ипотеки, закрыть баннер cookies.
            2.  Оставить банк (Сбербанк) и квартиру по умолчанию, указать остаток долга и дату кредитного договора.
            3.  Указать город Москва и год постройки, заёмщика (синтетическая дата рождения, без спорта и заболеваний).
            4.  Нажать «Рассчитать».
            5.  Проверить, что показана «Стоимость полиса» в рублях и кнопка «Оформить».
            Оформление не выполняется, реальные ПД не вводятся.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("housing"), Tag("journey"), Tag("smoke"))
    fun mortgageCalculationTest() {
        allureStep("Рассчитываем страхование ипотеки") {
            testContext.mortgageCalcPage
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .fillLoan(debt = "3000000", creditDocDate = "01.06.2026")
                .fillProperty(city = "Москва", buildYear = 2015)
                .fillBorrower(birthDate = "01.01.1985", sport = "Не занимаюсь спортом")
                .clickCalculate()
                .checkPolicyPriceIsShown()
        }
    }
}
