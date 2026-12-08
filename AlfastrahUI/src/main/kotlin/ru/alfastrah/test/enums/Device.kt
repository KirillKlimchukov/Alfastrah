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
    TABLET(820, 1180, null),
    MOBILE(390, 844, "iPhone 12 Pro");

    val browserSize: String get() = "${width}x$height"

    val isMobileLayout: Boolean get() = this != DESKTOP

    fun applyTo(options: ChromeOptions) {
        when {
            emulatedDeviceName != null ->
                options.setExperimentalOption("mobileEmulation", mapOf("deviceName" to emulatedDeviceName))
            // Планшета нет в каталоге устройств chromedriver — задаём метрики и UA вручную (iPad Air).
            this == TABLET -> options.setExperimentalOption(
                "mobileEmulation",
                mapOf(
                    "deviceMetrics" to mapOf(
                        "width" to width,
                        "height" to height,
                        "pixelRatio" to 2.0,
                        "touch" to true
                    ),
                    "userAgent" to "Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 " +
                        "(KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
                )
            )
        }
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
