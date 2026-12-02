package ru.alfastrah.test.journeys

import io.qameta.allure.*
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.common.openMainPage
import ru.alfastrah.test.enums.Device
import ru.alfastrah.test.common.openProductLanding
import ru.alfastrah.test.enums.ProductCalc
import ru.alfastrah.test.enums.ProductLanding
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("Входы на калькуляторы")
@DisplayName("Главная: входы на калькуляторы КАСКО, ипотеки, квартиры и путешествий")
class ProductEntryPointsTest : SuiteBase() {

    @ParameterizedTest(name = "[{index}] {0}")
    @EnumSource(ProductCalc::class, names = ["KASKO", "MORTGAGE", "FLAT"])
    @Story("ENTRY-01 — Главная → карточка продукта → калькулятор")
    @DisplayName("Главная: карточка продукта ведёт в калькулятор")
    @Description(
        """
            1.  Открыть главную страницу, закрыть баннер cookies.
            2.  Нажать карточку продукта в блоке «Мои полисы».
            3.  Проверить, что открыт калькулятор продукта.
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("calc"), Tag("journey"), Tag("smoke"))
    fun mainCardToCalcTest(calc: ProductCalc) {
        openMainPage(testContext)

        allureStep("Переходим к расчёту «${calc.title}» через карточку на главной") {
            testContext.mainPage
                .openCalcFromCard(calc)
                .checkThePageIsLoaded()
        }
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @EnumSource(ProductCalc::class, names = ["KASKO", "MORTGAGE", "FLAT", "TRAVEL_PASSENGERS"])
    @Story("ENTRY-02 — Главная → меню → калькулятор")
    @DisplayName("Главная: пункт меню ведёт в калькулятор")
    @Description(
        """
            1.  Открыть главную страницу, закрыть баннер cookies.
            2.  Навести на раздел меню и выбрать ссылку на калькулятор.
            3.  Проверить, что открыт калькулятор продукта.
            Только DESKTOP: мобильное меню (бургер) ещё не исследовано.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("calc"), Tag("journey"))
    fun mainMenuToCalcTest(calc: ProductCalc) {
        assumeFalse(testData.device.isMobileLayout, "Мобильное меню не реализовано в page object'е")
        openMainPage(testContext)

        allureStep("Переходим к расчёту «${calc.title}» через меню") {
            testContext.mainPage
                .openCalcFromMenu(calc)
                .checkThePageIsLoaded()
        }
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @EnumSource(ProductLanding::class)
    @Story("ENTRY-04 — Лендинг продукта → «Рассчитать» → калькулятор")
    @DisplayName("Лендинг продукта: CTA «Рассчитать» ведёт в калькулятор")
    @Description(
        """
            1.  Открыть лендинг продукта (КАСКО, ипотека, путешествия), закрыть баннер cookies.
            2.  Нажать CTA «Рассчитать …» первого экрана.
            3.  Проверить, что открыт калькулятор продукта.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("calc"), Tag("journey"))
    fun landingToCalcTest(landing: ProductLanding) {
        openProductLanding(testContext, landing)

        allureStep("Переходим к расчёту «${landing.target.title}» с лендинга") {
            testContext.productLandingPage(landing)
                .clickCalculate()
                .checkThePageIsLoaded()
        }
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @EnumSource(ProductCalc::class, names = ["KASKO", "MORTGAGE", "TRAVEL_VZR", "TRAVEL_PASSENGERS"])
    @Story("ENTRY-03 — Главная → футер → калькулятор")
    @DisplayName("Футер: ссылка ведёт в калькулятор")
    @Description(
        """
            1.  Открыть главную страницу, закрыть баннер cookies.
            2.  Раскрыть футер («Все страховые продукты») и нажать ссылку на калькулятор.
            3.  Проверить, что открыт калькулятор продукта.
        """
    )
    @Severity(SeverityLevel.NORMAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("calc"), Tag("journey"))
    fun footerToCalcTest(calc: ProductCalc) {
        // На MOBILE в <footer> нет ссылок на продукты — навигация лежит в другом блоке (не исследовано).
        assumeFalse(testData.device == Device.MOBILE, "Футер на MOBILE устроен иначе, не исследован")
        openMainPage(testContext)

        allureStep("Переходим к расчёту «${calc.title}» через футер") {
            testContext.mainPage
                .openCalcFromFooter(calc)
                .checkThePageIsLoaded()
        }
    }
}
