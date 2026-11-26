package ru.alfastrah.test.enums

import org.openqa.selenium.MutableCapabilities
import org.openqa.selenium.chrome.ChromeOptions
import org.openqa.selenium.firefox.FirefoxOptions
import org.openqa.selenium.firefox.FirefoxProfile

private fun blockedHostsArgument(): String? =
    System.getProperty("test.blockHosts").orEmpty()
        .split(',').map { it.trim() }.filter { it.isNotEmpty() }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(prefix = "--host-resolver-rules=", separator = ", ") { "MAP $it ~NOTFOUND" }

enum class Browser(
    val browserName: String,
    val version: String,
    val capabilities: MutableCapabilities
) {

    // Chrome с эмуляцией выбранного «устройства» (Device.current): для TABLET/MOBILE включается
    // mobileEmulation, для DESKTOP — обычное окно.
    CHROME_128(
        "chrome",
        "128.0",
        MutableCapabilities().apply {
            setCapability(
                ChromeOptions.CAPABILITY, ChromeOptions().apply {
                    addArguments(
                        "--lang=ru",
                        "--no-first-run",
                        "--disable-blink-features=AutomationControlled"
                    )
                    // Убираем явные признаки автоматизации (баннер и navigator.webdriver), иначе WAF сайта отдаёт 403.
                    setExperimentalOption("excludeSwitches", listOf("enable-automation"))
                    setExperimentalOption("useAutomationExtension", false)
                    Device.current.applyTo(this)
                    // Диагностика: -Dtest.blockHosts=ad.adriver.ru,... — хосты мгновенно «не резолвятся».
                    // Нужно, чтобы отделить зависание лоадера из-за «чёрной дыры» стороннего хоста (window.load
                    // ждёт все ресурсы) от проблем самого сайта. По умолчанию выключено — клиенту никто хосты не режет.
                    blockedHostsArgument()?.let { addArguments(it) }
                })
        }),

    FIREFOX_121(
        "firefox",
        "121",
        FirefoxOptions().apply {
            addPreference("intl.accept_languages", "ru-ru, ru")
            addPreference("dom.security.https_only_mode", false)
            profile = FirefoxProfile().apply {
                setPreference("dom.security.https_only_mode", false)
            }
        })
}
