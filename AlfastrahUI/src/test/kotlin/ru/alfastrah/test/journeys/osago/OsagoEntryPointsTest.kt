package ru.alfastrah.test.journeys.osago

import io.qameta.allure.*
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.common.openEosagoLanding
import ru.alfastrah.test.common.openMainPage
import ru.alfastrah.test.common.openOsagoLanding
import ru.alfastrah.test.enums.Device
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("ОСАГО")
@DisplayName("ОСАГО: все входы на расчёт")
class OsagoEntryPointsTest : SuiteBase() {

    @Test
    @Story("OSAGO-01 — Главная → карточка «ОСАГО» → калькулятор")
    @DisplayName("Главная: карточка ОСАГО ведёт в калькулятор")
    @Description(
        """
            1.  Открыть главную страницу, закрыть баннер cookies.
            2.  Нажать карточку «Автомобили / ОСАГО» в блоке «Мои полисы».
            3.  Проверить, что открыт калькулятор ОСАГО (шаг «Данные ТС»).
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"), Tag("smoke"))
    fun mainCardToCalcTest() {
        openMainPage(testContext)

        allureStep("Переходим к расчёту ОСАГО через карточку на главной") {
            testContext.mainPage
                .openOsagoCalcFromCard()
                .checkThePageIsLoaded()
                .checkStepsAreShown()
                .checkVehicleFormIsShown()
        }
    }

    @Test
    @Story("OSAGO-02 — Главная → меню «Автомобили» → калькулятор")
    @DisplayName("Главная: меню «Автомобили» → «Калькулятор ОСАГО»")
    @Description(
        """
            1.  Открыть главную страницу, закрыть баннер cookies.
            2.  Навести на «Автомобили» и выбрать «Калькулятор ОСАГО».
            3.  Проверить, что открыт калькулятор ОСАГО.
            Только DESKTOP: мобильное меню ещё не исследовано.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun mainMenuToCalcTest() {
        assumeFalse(testData.device.isMobileLayout, "Мобильное меню не реализовано в page object'е")
        openMainPage(testContext)

        allureStep("Переходим к расчёту ОСАГО через меню") {
            testContext.mainPage
                .openOsagoCalcFromMenu()
                .checkThePageIsLoaded()
                .checkVehicleFormIsShown()
        }
    }

    @Test
    @Story("OSAGO-03 — Лендинг ОСАГО → «купить онлайн» → калькулятор")
    @DisplayName("Лендинг ОСАГО: «купить онлайн» ведёт в калькулятор")
    @Description(
        """
            1.  Открыть лендинг /individuals/auto/osago/, проверить быструю форму расчёта.
            2.  Нажать «купить онлайн».
            3.  Проверить, что открыт калькулятор ОСАГО.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun osagoLandingBuyOnlineTest() {
        openOsagoLanding(testContext)

        allureStep("Переходим к расчёту через «купить онлайн»") {
            testContext.osagoLandingPage
                .checkFastCalcFormIsShown()
                .clickBuyOnline()
                .checkThePageIsLoaded()
                .checkVehicleFormIsShown()
        }
    }

    @Test
    @Story("OSAGO-04 — Лендинг ОСАГО → «рассчитать страховку» → калькулятор")
    @DisplayName("Лендинг ОСАГО: «рассчитать страховку» ведёт в калькулятор")
    @Description(
        """
            1.  Открыть лендинг /individuals/auto/osago/.
            2.  Нажать «рассчитать страховку».
            3.  Проверить, что открыт калькулятор ОСАГО.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun osagoLandingCalculateTest() {
        openOsagoLanding(testContext)

        allureStep("Переходим к расчёту через «рассчитать страховку»") {
            testContext.osagoLandingPage
                .clickCalculateInsurance()
                .checkThePageIsLoaded()
                .checkVehicleFormIsShown()
        }
    }

    @Test
    @Story("OSAGO-05 — Лендинг Е-ОСАГО → «Купить» → калькулятор")
    @DisplayName("Лендинг Е-ОСАГО: «Купить» ведёт в калькулятор")
    @Description(
        """
            1.  Открыть лендинг /individuals/auto/eosago/.
            2.  Нажать «Купить» в первом экране.
            3.  Проверить, что открыт калькулятор ОСАГО.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun eosagoLandingBuyTest() {
        openEosagoLanding(testContext)

        allureStep("Переходим к расчёту через «Купить»") {
            testContext.eosagoLandingPage
                .clickBuy()
                .checkThePageIsLoaded()
                .checkVehicleFormIsShown()
        }
    }

    @Test
    @Story("OSAGO-11 — Главная → футер «Калькулятор ОСАГО» → калькулятор")
    @DisplayName("Футер: «Калькулятор ОСАГО» ведёт в калькулятор")
    @Description(
        """
            1.  Открыть главную страницу, закрыть баннер cookies.
            2.  Раскрыть футер («Все страховые продукты») и нажать «Калькулятор ОСАГО».
            3.  Проверить, что открыт калькулятор ОСАГО.
        """
    )
    @Severity(SeverityLevel.NORMAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun footerToCalcTest() {
        // На MOBILE в <footer> нет ссылок на продукты — навигация лежит в бургер-меню (не исследовано).
        assumeFalse(testData.device == Device.MOBILE, "Футер на MOBILE устроен иначе, не исследован")
        openMainPage(testContext)

        allureStep("Переходим к расчёту ОСАГО через футер") {
            testContext.mainPage
                .openOsagoCalcFromFooter()
                .checkThePageIsLoaded()
                .checkVehicleFormIsShown()
        }
    }

    @Test
    @Story("OSAGO-06 — Калькулятор ОСАГО открывается по прямой ссылке")
    @DisplayName("Калькулятор ОСАГО открывается по прямой ссылке")
    @Description(
        """
            1.  Открыть /individuals/auto/eosago/calc/, закрыть баннер cookies.
            2.  Дождаться окончания загрузки формы.
            3.  Проверить шаги мастера и поля номера авто.
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("smoke"))
    fun calcOpensByDirectLinkTest() {
        allureStep("Открываем калькулятор ОСАГО напрямую") {
            testContext.osagoCalcPage
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .checkStepsAreShown()
                .checkVehicleFormIsShown()
        }
    }
}
