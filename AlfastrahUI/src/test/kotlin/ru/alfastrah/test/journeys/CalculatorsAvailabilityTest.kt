package ru.alfastrah.test.journeys

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.enums.ProductCalc
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("Доступность расчётов")
@DisplayName("Калькуляторы продуктов доступны по прямой ссылке")
class CalculatorsAvailabilityTest : SuiteBase() {

    @ParameterizedTest(name = "[{index}] {0}")
    @EnumSource(ProductCalc::class)
    @Story("CALC-01 — Калькулятор продукта открывается")
    @Description(
        """
            1.  Открыть страницу калькулятора продукта по прямой ссылке, закрыть баннер cookies.
            2.  Проверить, что страница не 404 и виден заголовок калькулятора.
            Данные не вводятся, расчёт не запускается.
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("calc"), Tag("smoke"))
    fun calculatorOpensTest(calc: ProductCalc) {
        allureStep("Открываем калькулятор «${calc.title}»") {
            testContext.productCalcPage(calc)
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
        }
    }
}
