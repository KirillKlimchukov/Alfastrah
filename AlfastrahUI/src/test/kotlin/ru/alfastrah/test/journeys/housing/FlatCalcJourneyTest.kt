package ru.alfastrah.test.journeys.housing

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.enums.TestAddresses
import ru.alfastrah.test.extentions.allureStep

@Epic("Клиентские пути")
@Feature("Жильё")
@DisplayName("Квартира: расчёт стоимости страховки")
class FlatCalcJourneyTest : SuiteBase() {

    @Test
    @Story("HOUSING-01 — Расчёт квартиры: адрес → стоимость полиса")
    @DisplayName("Квартира: после выбора адреса рассчитывается стоимость полиса")
    @Description(
        """
            1.  Открыть калькулятор квартиры, закрыть баннер cookies.
            2.  Проверить, что без адреса переход к оформлению недоступен.
            3.  Указать публичный адрес (Москва, ул. Тверская, д. 10) через подсказки DaData.
            4.  Проверить, что показана стоимость полиса в ₽ / год и кнопка «Перейти к оформлению» активна.
            Оформление и оплата не выполняются, ПД не вводятся.
        """
    )
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("housing"), Tag("journey"), Tag("smoke"))
    fun flatCalculationTest() {
        allureStep("Рассчитываем страховку квартиры") {
            testContext.flatCalcPage
                .openPage()
                .closeCookieBannerIfShown()
                .checkThePageIsLoaded()
                .checkCheckoutIsBlockedWithoutAddress()
                .fillAddress(TestAddresses.MOSCOW_TVERSKAYA.address)
                .checkPolicyPriceIsShown()
        }
    }
}
