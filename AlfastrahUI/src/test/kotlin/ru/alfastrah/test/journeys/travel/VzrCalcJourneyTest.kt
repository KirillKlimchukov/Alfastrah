package ru.alfastrah.test.journeys.travel

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("Путешествия")
@DisplayName("ВЗР: расчёт стоимости страховки для выезда за границу")
class VzrCalcJourneyTest : SuiteBase() {

    @Test
    @Story("TRAVEL-01 — Расчёт ВЗР: страна → участник → стоимость программ")
    @DisplayName("ВЗР: расчёт выдаёт программы со стоимостью")
    @Description(
        """
            1.  Открыть калькулятор ВЗР, закрыть баннер cookies.
            2.  Выбрать страну «Турция» (даты по умолчанию), указать тестовую дату рождения участника.
            3.  Нажать «Рассчитать стоимость».
            4.  Проверить, что показаны программы страхования со стоимостью в рублях.
            Оформление и оплата не выполняются, ПД не вводятся.
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("travel"), Tag("journey"), Tag("smoke"))
    fun vzrCalculationTest() {
        allureStep("Рассчитываем страховку ВЗР") {
            testContext.vzrCalcPage
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .chooseCountry("Турция")
                .fillFirstParticipantBirthdate("01.01.1990")
                .clickCalculate()
                .checkProgramsWithPricesAreShown()
        }
    }
}
