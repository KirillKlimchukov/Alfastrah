package ru.alfastrah.test.journeys

import io.qameta.allure.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Tags
import org.junit.jupiter.api.Test
import ru.alfastrah.test.SuiteBase
import ru.alfastrah.test.common.openMainPage

@Epic("Клиентские пути")
@Feature("Главная страница")
@DisplayName("Главная страница открывается")
class MainPageTest : SuiteBase() {

    @Test
    @Story("MAIN-01 — Главная страница открывается")
    @DisplayName("Открытие главной страницы alfastrah.ru")
    @Description(
        """
            1.  Открыть главную страницу.
            2.  Проверить, что страница загружена.
        """
    )
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("smoke"))
    fun mainPageIsLoadedTest() {
        openMainPage(testContext)
    }
}
