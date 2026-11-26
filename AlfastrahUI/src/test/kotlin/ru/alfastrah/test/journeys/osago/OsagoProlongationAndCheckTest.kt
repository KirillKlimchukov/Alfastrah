package ru.alfastrah.test.journeys.osago

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.common.openEosagoLanding
import ru.alfastrah.test.common.openMainPage
import ru.alfastrah.test.common.openOsagoLanding
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("ОСАГО")
@DisplayName("ОСАГО: продление и проверка полиса (страницы открываются, данные не вводятся)")
class OsagoProlongationAndCheckTest : SuiteBase() {

    @Test
    @Story("OSAGO-07 — Лендинг ОСАГО → «продлить полис» → продление")
    @DisplayName("Лендинг ОСАГО: «продлить полис» ведёт на продление")
    @Description(
        """
            1.  Открыть лендинг /individuals/auto/osago/.
            2.  Нажать «продлить полис».
            3.  Проверить, что открыта страница продления с полем номера полиса.
        """
    )
    @Severity(SeverityLevel.NORMAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun osagoLandingToProlongationTest() {
        openOsagoLanding(testContext)

        allureStep("Переходим к продлению") {
            testContext.osagoLandingPage
                .clickProlong()
                .checkThePageIsLoaded()
        }
    }

    @Test
    @Story("OSAGO-08 — Лендинг Е-ОСАГО → «Продлить» → продление")
    @DisplayName("Лендинг Е-ОСАГО: «Продлить» ведёт на продление")
    @Description(
        """
            1.  Открыть лендинг /individuals/auto/eosago/.
            2.  Нажать «Продлить».
            3.  Проверить, что открыта страница продления с полем номера полиса.
        """
    )
    @Severity(SeverityLevel.NORMAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun eosagoLandingToProlongationTest() {
        openEosagoLanding(testContext)

        allureStep("Переходим к продлению") {
            testContext.eosagoLandingPage
                .clickProlong()
                .checkThePageIsLoaded()
        }
    }

    @Test
    @Story("OSAGO-09 — Продление ОСАГО открывается по прямой ссылке")
    @DisplayName("Продление ОСАГО открывается по прямой ссылке")
    @Description(
        """
            1.  Открыть /individuals/auto/osago/prolongation/.
            2.  Проверить заголовок и поле номера полиса.
        """
    )
    @Severity(SeverityLevel.NORMAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("smoke"))
    fun prolongationOpensByDirectLinkTest() {
        allureStep("Открываем продление ОСАГО напрямую") {
            testContext.osagoProlongationPage
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
        }
    }

    @Test
    @Story("OSAGO-10 — Главная → футер «Проверить ОСАГО» → проверка полиса")
    @DisplayName("Футер: «Проверить ОСАГО» ведёт на проверку полиса")
    @Description(
        """
            1.  Открыть главную страницу, закрыть баннер cookies.
            2.  В футере нажать «Проверить ОСАГО».
            3.  Проверить, что открыта страница проверки полиса с полем номера.
        """
    )
    @Severity(SeverityLevel.NORMAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("osago"), Tag("journey"))
    fun footerToCheckPolicyTest() {
        openMainPage(testContext)

        allureStep("Переходим к проверке полиса из футера") {
            testContext.mainPage
                .openOsagoCheckFromFooter()
                .checkThePageIsLoaded()
        }
    }
}
