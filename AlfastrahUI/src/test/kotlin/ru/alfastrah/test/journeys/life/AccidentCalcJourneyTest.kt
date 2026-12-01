package ru.alfastrah.test.journeys.life

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("Здоровье и жизнь")
@DisplayName("Несчастный случай: расчёт стоимости полиса")
class AccidentCalcJourneyTest : SuiteBase() {

    @Test
    @Story("LIFE-02 — Расчёт страхования от несчастного случая: страховая сумма → стоимость полиса")
    @DisplayName("Несчастный случай: расчёт выдаёт стоимость полиса")
    @Description(
        """
            1.  Открыть калькулятор страхования от несчастного случая, закрыть баннер cookies.
            2.  Оставить параметры по умолчанию (годовой, 18-65 лет, базовое покрытие), выбрать сумму 300 000.
            3.  Нажать «Рассчитать».
            4.  Проверить, что показана «Стоимость полиса» в рублях и кнопка «Оформить полис».
            Кнопка «Оформить полис» не нажимается, ПД не вводятся.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("life"), Tag("journey"), Tag("smoke"))
    fun accidentCalculationTest() {
        allureStep("Рассчитываем страховку от несчастного случая") {
            testContext.accidentCalcPage
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .selectSum("300 000")
                .clickCalculate()
                .checkPolicyPriceIsShown()
        }
    }
}
