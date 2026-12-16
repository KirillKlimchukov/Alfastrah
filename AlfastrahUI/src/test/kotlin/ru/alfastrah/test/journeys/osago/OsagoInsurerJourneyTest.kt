package ru.alfastrah.test.journeys.osago

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.enums.TestVehicles
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("ОСАГО")
@DisplayName("ОСАГО: шаг «Страхователь»")
class OsagoInsurerJourneyTest : SuiteBase() {

    companion object {
        // Заведомо вымышленные контакты: SMS-подтверждение и реальные ПД на живой сайт не отправляем.
        private const val AT_EMAIL = "at_test@example.com"
        private const val AT_PHONE = "9000000000"
    }

    @Test
    @Story("OSAGO-13 — Расчёт ОСАГО доходит до кнопки «Рассчитать»")
    @DisplayName("ОСАГО: от госномера до готовности к расчёту цены")
    @Description(
        """
            1.  Открыть калькулятор, найти авто по госномеру, проверить автозаполнение, «Далее».
            2.  На шаге «Водители» оставить подставленных сайтом водителей, «Далее».
            3.  На шаге «Страхователь» проверить автозаполнение, ввести e-mail и телефон, принять согласие на ПД.
            4.  Проверить, что кнопка «Рассчитать ОСАГО» доступна.
            Кнопку не нажимаем: расчёт требует подтверждения телефона по SMS, а реальные ПД мы не отправляем.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun journeyToCalculateButtonTest() {
        val vehicle = TestVehicles.HYUNDAI_SANTA_FE.vehicle

        allureStep("Шаг «Данные ТС»: госномер → автозаполнение → «Далее»") {
            testContext.osagoCalcPage.openPage().closeCookieBannerIfShown().checkThePageIsLoaded()
                .enterPlate(vehicle)
                .clickFindVehicle()
                .fillOwnerNameIfRequested(vehicle)
                .checkVehicleIsAutofilled(vehicle)
                .clickNext()
                .checkDriversStepIsOpened(vehicle)
        }
        allureStep("Шаг «Водители»: оставляем подставленных водителей → «Далее»") {
            testContext.osagoDriversPage.closeCookieBannerIfShown().checkThePageIsLoaded()
                .selectLimitedDrivers()
                .checkKbmIsCalculated(1)
                .clickNext()
        }
        allureStep("Шаг «Страхователь»: контакты и согласие") {
            testContext.osagoInsurerPage.checkThePageIsLoaded()
                .checkInsurerIsAutofilled()
                .enterContacts(AT_EMAIL, AT_PHONE)
                .acceptPersonalDataProcessing()
                .checkCalculateIsAvailable()
        }
    }
}
