package ru.alfastrah.test.enums

/**
 * Реестр расчётных страниц (калькуляторов) продуктов. Источник — карта ссылок главной alfastrah.ru.
 * Расчёт ОСАГО здесь не нужен: у него отдельные page objects в `pages/osago`.
 *
 * @param domain  домен/продукт (совпадает с тегом теста и пакетом journeys)
 * @param title   человекочитаемое название для отчёта
 * @param path    путь страницы калькулятора
 * @param heading часть заголовка `<h1>` — смысловой якорь страницы
 */
enum class ProductCalc(
    val domain: String,
    val title: String,
    val path: String,
    val heading: String
) {
    KASKO("kasko", "КАСКО", "/individuals/auto/kasko/calc/", "Калькулятор страхования КАСКО"),
    FLAT("housing", "Квартира", "/individuals/housing/flat/calculator/", "Калькулятор страхования квартиры"),
    HOUSE("housing", "Дом и дача", "/individuals/housing/house/calc/", "Калькулятор страхования дома и дачи"),
    MORTGAGE("housing", "Ипотека", "/individuals/housing/mortgage/calc/", "Калькулятор страхования ипотеки"),
    TRAVEL_VZR(
        "travel",
        "Путешествия (ВЗР)",
        "/individuals/travel/vzr/calculator/",
        "Калькулятор страховки для выезда"
    ),
    TRAVEL_PASSENGERS("travel", "Перелёты", "/individuals/travel/passengers/calc/", "Страхование при перелетах"),
    DMS("health", "ДМС", "/individuals/life/dms-online/calc/", "Добровольное медицинское страхование"),
    ANTIONKO("health", "Онкология", "/individuals/life/antionko/calc/", "Страхование от онкологических заболеваний"),
    MITE("health", "Клещ", "/individuals/life/mite/calc/", "Страхование от укуса клеща"),
    PROTECTION_FAMILY(
        "health",
        "Несчастный случай",
        "/individuals/life/protection-family/calc/",
        "Страхование от несчастного случая"
    ),
    SPORT_TOURISM("health", "Спорт и туризм", "/individuals/life/sport-tourism/calc/", "Спорт и туризм");
}
