package ru.alfastrah.test.enums

import ru.alfastrah.test.data.TestDriver

/** Водители для тестов расчёта ОСАГО. */
enum class TestDrivers(val driver: TestDriver) {
    KLIMCHUKOV(
        TestDriver(
            lastName = "Климчуков",
            firstName = "Кирилл",
            middleName = "Сергеевич",
            birthDate = "16.05.1984",
            birthPlace = "Москва",
            licenseSeries = "99 39",
            licenseNumber = "829175",
            licenseIssueDate = "26.11.2024",
            licenseValidUntil = "26.11.2034",
            licenseCategories = listOf("B", "B1", "M"),
            experienceStartDate = "17.02.2004",
            experienceStartYear = 2004
        )
    )
}
