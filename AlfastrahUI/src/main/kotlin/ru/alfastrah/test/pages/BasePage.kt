package ru.alfastrah.test.pages

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$`
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.logger.Logger
import java.time.Duration

/**
 * Базовый класс страниц сайта.
 *
 * Self-type [SELF] сохраняет fluent-цепочки: унаследованные действия возвращают конкретную
 * страницу, а не базовый тип. Общие для всех страниц элементы (шапка, футер, баннер cookies,
 * мобильное меню) добавлять сюда, когда они появятся минимум на двух страницах.
 *
 * @param pageTitle человекочитаемое имя страницы для шагов Allure
 */
abstract class BasePage<SELF : BasePage<SELF>>(protected val pageTitle: String) {

    @Suppress("UNCHECKED_CAST")
    protected val self: SELF get() = this as SELF

    // Баннер согласия на cookies показывается на любой странице сайта.
    private val cookieAcceptButton = `$`("#closeCookieInfo")

    /**
     * Закрывает баннер cookies, если он появился. Отсутствие баннера — не ошибка
     * (он не показывается повторно в рамках сессии), поэтому исключение глушится.
     */
    fun closeCookieBannerIfShown(): SELF = allureStep("Закрыть баннер cookies, если он показан") {
        try {
            cookieAcceptButton.shouldBe(visible, Duration.ofSeconds(5)).click()
            Logger.info("Баннер cookies закрыт")
        } catch (_: Throwable) {
            Logger.info("Баннер cookies не показан — пропускаем")
        }
        self
    }
}
