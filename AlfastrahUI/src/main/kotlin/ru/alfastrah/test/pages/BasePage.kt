package ru.alfastrah.test.pages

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
}
