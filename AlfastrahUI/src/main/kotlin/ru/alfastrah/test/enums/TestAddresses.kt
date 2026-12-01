package ru.alfastrah.test.enums

import ru.alfastrah.test.data.TestAddress

/** Адреса для тестов расчёта страхования жилья. */
enum class TestAddresses(val address: TestAddress) {
    MOSCOW_TVERSKAYA(TestAddress(city = "Москва", street = "Тверская", house = "10", flat = "1"))
}
