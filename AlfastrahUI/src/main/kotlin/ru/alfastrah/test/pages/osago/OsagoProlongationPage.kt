package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage

/**
 * Продление ОСАГО (`/individuals/auto/osago/prolongation/`), шаг 1 «Данные полиса».
 * Форма требует данных действующего полиса и страхователя, поэтому тесты только открывают
 * страницу и проверяют критические элементы — без ввода и отправки данных.
 */
class OsagoProlongationPage : BasePage<OsagoProlongationPage>("Продление ОСАГО") {

    companion object {
        const val PATH = "/individuals/auto/osago/prolongation/"
    }

    // ===== Локаторы =====
    private val heading = `$x`("//h1[normalize-space()='Продлить полис ОСАГО']")
    private val policyNumberInput = `$`("input[name='policy-number']")

    fun openPage(): OsagoProlongationPage = allureStep("Открыть продление ОСАГО по прямой ссылке") {
        try {
            open(PATH)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open OSAGO prolongation: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): OsagoProlongationPage =
        allureStep("Проверить, что страница продления ОСАГО загружена") {
            try {
                check(url()?.contains(PATH) == true) { "Открылась не страница продления ОСАГО: ${url()}" }

                heading.shouldBe(visible.because("Заголовок «Продлить полис ОСАГО» должен быть виден"))

                policyNumberInput.shouldBe(visible.because("Поле номера действующего полиса должно быть видно"))
            } catch (e: Throwable) {
                fail(e, "OSAGO prolongation page is not fully loaded: ${e.message}")
            }
            this
        }
}
