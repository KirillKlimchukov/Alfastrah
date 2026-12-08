package ru.alfastrah.test.enums

/**
 * Лендинги продуктов, с которых главная CTA («Рассчитать …») ведёт прямо в калькулятор.
 * Лендинг ВЗР (`/travel/vzr/`) сюда не входит: на нём калькулятор встроен, а не открывается по ссылке.
 *
 * @param path    путь лендинга
 * @param heading полный текст `<h1>` лендинга — смысловой якорь
 * @param ctaText видимый текст CTA-ссылки в первом экране
 * @param target  калькулятор, в который ведёт CTA
 */
enum class ProductLanding(
    val title: String,
    val path: String,
    val heading: String,
    val ctaText: String,
    val target: ProductCalc
) {
    KASKO("КАСКО", "/individuals/auto/kasko/", "Страхование КАСКО", "Рассчитать стоимость", ProductCalc.KASKO),
    MORTGAGE("Ипотека", "/individuals/housing/mortgage/", "Ипотечное страхование", "Рассчитать", ProductCalc.MORTGAGE),
    TRAVEL_PASSENGERS(
        "Путешествия → перелёты",
        "/individuals/travel/",
        "Туристическая страховка",
        "Рассчитать",
        ProductCalc.TRAVEL_PASSENGERS
    )
}
