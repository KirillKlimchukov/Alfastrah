package ru.alfastrah.test

import ru.alfastrah.test.enums.Browser
import ru.alfastrah.test.enums.Device
import ru.alfastrah.test.enums.Environment

class TestData {

    var isRemote =
        if (System.getProperty("test.isRemote") != null && System.getProperty("test.isRemote").isNotBlank()) {
            System.getProperty("test.isRemote").toBoolean()
        } else {
            false
        }

    val environment = Environment.current
    val device = Device.current

    val browser = Browser.CHROME_128

    // Адрес Selenoid-грида для удалённого запуска: -Dtest.selenoidHost=http://host:4444/wd/hub/
    val remoteSelenoidHost: String = System.getProperty("test.selenoidHost").orEmpty()
    val baseUrl = environment.baseUrl

    // Заголовок для прохода через куратор: -Dtest.curatorHeaderName=... -Dtest.curatorHeaderValue=...
    // Пустое имя отключает передачу заголовка.
    val curatorHeaderName: String = System.getProperty("test.curatorHeaderName") ?: "x-clientwaytesting"
    val curatorHeaderValue: String = System.getProperty("test.curatorHeaderValue") ?: "selenoid"

    val random = (111111..999999).random()

    // Данные клиента для сценариев расчёта добавлять сюда data class'ами по мере появления сценариев
    // (с префиксом AT_ в именах, чтобы тестовые заявки отличались от реальных).
}
