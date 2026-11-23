package ru.alfastrah.test.enums

enum class Environment(
    val baseUrl: String
) {
    PROD("https://www.alfastrah.ru");

    companion object {
        // Читается напрямую из system property (-Dtest.env=...), по аналогии с test.isRemote в TestData.
        // Другой контур (если появится) добавляется отдельным значением enum.
        val current: Environment by lazy {
            val raw = System.getProperty("test.env")
            if (raw.isNullOrBlank()) {
                PROD
            } else {
                entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PROD
            }
        }
    }
}
