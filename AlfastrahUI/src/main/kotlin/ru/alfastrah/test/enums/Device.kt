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
    // Высота увеличена (было 900), чтобы в видео Selenoid помещалось больше страницы, в том числе футер.
    DESKTOP(1440, 1200, null),
    TABLET(820, 1180, null),
    MOBILE(390, 844, "iPhone 12 Pro");

    val browserSize: String get() = "${width}x$height"

    /**
     * Разрешение виртуального экрана Selenoid (`screenResolution`). Для десктопа равно окну браузера —
     * иначе окно не занимает весь кадр видео. Chrome не открывается уже ~500px, поэтому для планшета/телефона
     * экран не меньше 1280x1024 (эмуляция сама задаёт метрики страницы).
     */
    val screenResolution: String
        get() = if (isMobileLayout) "${maxOf(width, 1280)}x${maxOf(height, 1024)}x24" else "${width}x${height}x24"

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
