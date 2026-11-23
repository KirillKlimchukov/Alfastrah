package ru.alfastrah.test.enums

import org.openqa.selenium.chrome.ChromeOptions

/**
 * «Устройство», с которого проходится клиентский путь: размер окна и (для планшета/телефона)
 * эмуляция Chrome. Выбирается через `-Dtest.device=DESKTOP|TABLET|MOBILE`, по умолчанию DESKTOP.
 */
enum class Device(
    val width: Int,
    val height: Int,
    // Имя устройства из каталога Chrome DevTools; null — обычное десктопное окно без эмуляции.
    val emulatedDeviceName: String?
) {
    DESKTOP(1440, 900, null),
    TABLET(820, 1180, "iPad Air"),
    MOBILE(390, 844, "iPhone 12 Pro");

    val browserSize: String get() = "${width}x$height"

    val isMobileLayout: Boolean get() = this != DESKTOP

    fun applyTo(options: ChromeOptions) {
        emulatedDeviceName?.let { options.setExperimentalOption("mobileEmulation", mapOf("deviceName" to it)) }
    }

    companion object {
        val current: Device by lazy {
            val raw = System.getProperty("test.device")
            if (raw.isNullOrBlank()) {
                DESKTOP
            } else {
                entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: DESKTOP
            }
        }
    }
}
