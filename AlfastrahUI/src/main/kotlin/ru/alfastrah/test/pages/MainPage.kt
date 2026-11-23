package ru.alfastrah.test.pages

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.TestData
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger

/**
 * Главная страница alfastrah.ru — пока минимальный эталон page object'а для нового проекта.
 */
class MainPage(
    private val testData: TestData
) : BasePage<MainPage>("Главная") {

    // Любая видимая ссылка в шапке: подтверждает, что страница отрендерилась.
    // TODO fragile: заменить на осмысленный якорь (логотип/меню) после изучения разметки сайта
    private val headerLink = `$x`("//header//a")

    fun openPage(): MainPage = allureStep("Открыть главную страницу (${testData.device})") {
        try {
            open("/")
            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open main page: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): MainPage = allureStep("Проверить, что главная страница загружена") {
        try {
            check(url()?.contains("alfastrah.ru") == true) { "Открылся не alfastrah.ru: ${url()}" }
            headerLink.shouldBe(visible.because("В шапке сайта должна быть видна ссылка"))
        } catch (e: Throwable) {
            fail(e, "Main page is not fully loaded: ${e.message}")
        }
        this
    }
}
