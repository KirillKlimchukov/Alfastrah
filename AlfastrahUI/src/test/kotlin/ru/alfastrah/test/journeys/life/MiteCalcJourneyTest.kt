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
@DisplayName("Клещ: расчёт стоимости страховки от укуса клеща")
class MiteCalcJourneyTest : SuiteBase() {

    @Test
    @Story("LIFE-01 — Расчёт «АльфаКлещ»: город → число застрахованных → стоимость программы")
    @DisplayName("Клещ: расчёт выдаёт программу со стоимостью")
    @Description(
        """
            1.  Открыть калькулятор страхования от клеща, закрыть баннер cookies.
            2.  Указать город «Москва» и одного взрослого.
            3.  Нажать «Рассчитать».
            4.  Проверить, что показана программа «АльфаКлещ» со стоимостью в рублях.
            Кнопка «Выбрать» (оформление) не нажимается, ПД не вводятся.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("life"), Tag("journey"), Tag("smoke"))
    fun miteCalculationTest() {
        allureStep("Рассчитываем страховку от клеща") {
            testContext.miteCalcPage
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .fillAdults(1)
                .fillCity("Москва")
                .clickCalculate()
                .checkProgramWithPriceIsShown()
        }
    }
}
