package ru.alfastrah.test.journeys.osago

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.enums.TestDrivers
import ru.alfastrah.test.enums.TestVehicles
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("ОСАГО")
@DisplayName("ОСАГО: шаг «Водители»")
class OsagoDriversJourneyTest : SuiteBase() {

    private fun openDriversStep() {
        val vehicle = TestVehicles.HYUNDAI_SANTA_FE.vehicle
        allureStep("Доходим до шага «Водители»") {
            testContext.osagoCalcPage.openPage().closeCookieBannerIfShown().checkThePageIsLoaded()
                .enterPlate(vehicle)
                .clickFindVehicle()
                .fillOwnerNameIfRequested(vehicle)
                .checkVehicleIsAutofilled(vehicle)
                .clickNext()
                .checkDriversStepIsOpened(vehicle)
            testContext.osagoDriversPage.closeCookieBannerIfShown().checkThePageIsLoaded()
        }
    }

    @Test
    @Story("OSAGO-11 — Водитель: КБМ рассчитывается")
    @DisplayName("ОСАГО: у водителя показан КБМ")
    @Description(
        """
            1.  Дойти до шага «Водители» (госномер → автозаполнение → «Далее»).
            2.  Сайт подставляет известных по госномеру водителей — проверить блок «Водитель 1» и его КБМ.
            3.  Добавить нового водителя, ввести его данные (ФИО, дата рождения, ВУ, дата выдачи первого ВУ).
            4.  Проверить, что введённые даты сохранились и для нового водителя показан КБМ.
            Переход к следующему шагу и оформление не выполняются.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun fillDriverAndKbmTest() {
        val driver = TestDrivers.KLIMCHUKOV.driver
        openDriversStep()
        val drivers = testContext.osagoDriversPage

        allureStep("Проверяем подставленного водителя") {
            drivers.selectLimitedDrivers().checkKbmIsCalculated(1)
        }
        allureStep("Добавляем и заполняем нового водителя") {
            val next = drivers.visibleDriversCount() + 1
            drivers.clickAddDriver()
                .checkDriverBlockIsShown(next)
                .fillDriver(next, driver)
                .checkDriverIsFilled(next, driver)
                .checkKbmIsCalculated(next)
        }
    }

    @Test
    @Story("OSAGO-12 — Неограниченное число водителей")
    @DisplayName("ОСАГО: режим «Неограниченно» скрывает блоки водителей")
    @Description(
        """
            1.  Дойти до шага «Водители».
            2.  Выбрать «Неограниченно» — блоки водителей скрываются.
            3.  Вернуться на «1 и более» — блок «Водитель 1» снова показан.
        """
    )
    @Severity(SeverityLevel.NORMAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun unlimitedDriversModeTest() {
        openDriversStep()

        allureStep("Переключаем режим количества водителей") {
            testContext.osagoDriversPage
                .selectUnlimitedDrivers()
                .selectLimitedDrivers()
                .checkDriverBlockIsShown(1)
        }
    }
}
