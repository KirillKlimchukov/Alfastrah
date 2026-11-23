package ru.alfastrah.test

import ru.alfastrah.test.pages.MainPage

/**
 * Ленивый реестр page object'ов. Каждый новый page object регистрируется здесь как `by lazy { ... }`.
 */
class TestContext(val testData: TestData) {

    val mainPage: MainPage by lazy { MainPage(testData) }
}
