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
@DisplayName("ОСАГО: расчёт по госномеру")
class OsagoCalcJourneyTest : SuiteBase() {

    @Test
    @Story("OSAGO-10 — Госномер → автозаполнение ТС → шаг «Водители»")
    @DisplayName("ОСАГО: поиск авто по госномеру и переход к водителям")
    @Description(
        """
            1.  Открыть калькулятор ОСАГО (чистый профиль, без авторизации).
            2.  Ввести госномер и регион тестового авто, нажать «Найти».
            3.  Если сайт просит ФИО страхователя — ввести ФИО собственника, «Продолжить».
            4.  Проверить автозаполнение: марка, модель, год, категория, мощность.
            5.  Нажать «Далее» и проверить, что открыт шаг «Водители» с нужным авто.
            Данные водителей и оформление не затрагиваются.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun plateSearchToDriversStepTest() {
        val vehicle = TestVehicles.HYUNDAI_SANTA_FE.vehicle

        allureStep("Открываем калькулятор ОСАГО") {
            testContext.osagoCalcPage.openPage().closeCookieBannerIfShown().checkThePageIsLoaded()
        }
        allureStep("Ищем авто по госномеру") {
            testContext.osagoCalcPage
                .enterPlate(vehicle)
                .clickFindVehicle()
                .fillOwnerNameIfRequested(vehicle)
                .checkVehicleIsAutofilled(vehicle)
        }
        allureStep("Переходим к водителям") {
            testContext.osagoCalcPage.clickNext().checkDriversStepIsOpened(vehicle)
        }
    }
}
