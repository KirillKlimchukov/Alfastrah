package ru.alfastrah.test.journeys.domain

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.enums.TestVehicles
import ru.alfastrah.test.extentions.allureStep

/**
 * alfastrakh.ru — второй домен того же сайта. Проверяем только его доступность двумя главными расчётами,
 * остальные клиентские пути на этом домене не дублируем.
 */
@Epic("Клиентские пути")
@Feature("Домен alfastrakh.ru")
@DisplayName("Домен alfastrakh.ru: основные расчёты доступны")
class AlternativeDomainTest : SuiteBase() {

    @Test
    @Story("DOMAIN-01 — ОСАГО на alfastrakh.ru: госномер → шаг «Водители»")
    @DisplayName("alfastrakh.ru: расчёт ОСАГО по госномеру доходит до водителей")
    @Description(
        """
            1.  Открыть калькулятор ОСАГО на домене alfastrakh.ru.
            2.  Найти тестовое авто по госномеру, проверить автозаполнение.
            3.  Нажать «Далее» и проверить, что открыт шаг «Водители».
            Данные водителей и оформление не затрагиваются.
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("domain"), Tag("osago"))
    fun osagoCalculationTest() {
        val vehicle = TestVehicles.HYUNDAI_SANTA_FE.vehicle

        allureStep("Считаем ОСАГО на alfastrakh.ru") {
            testContext.osagoCalcPage
                .openPage(testContext.testData.environment.alternativeUrl)
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .enterPlate(vehicle)
                .clickFindVehicle()
                .fillOwnerNameIfRequested(vehicle)
                .checkVehicleIsAutofilled(vehicle)
                .clickNext()
                .checkDriversStepIsOpened(vehicle)
        }
    }

    @Test
    @Story("DOMAIN-02 — ВЗР на alfastrakh.ru: страна → участник → стоимость программ")
    @DisplayName("alfastrakh.ru: расчёт ВЗР выдаёт программы со стоимостью")
    @Description(
        """
            1.  Открыть калькулятор ВЗР на домене alfastrakh.ru.
            2.  Выбрать страну «Турция», указать тестовую дату рождения участника.
            3.  Нажать «Рассчитать стоимость» и проверить программы с ценами.
            Оформление и оплата не выполняются.
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("domain"), Tag("travel"))
    fun vzrCalculationTest() {

        allureStep("Считаем ВЗР на alfastrakh.ru") {
            testContext.vzrCalcPage
                .openPage(testContext.testData.environment.alternativeUrl)
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .chooseCountry("Турция")
                .fillFirstParticipantBirthdate("01.01.1990")
                .clickCalculate()
                .checkProgramsWithPricesAreShown()
        }
    }
}
