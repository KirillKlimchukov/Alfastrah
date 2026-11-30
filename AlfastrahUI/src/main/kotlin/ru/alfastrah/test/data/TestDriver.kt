package ru.alfastrah.test.data

/**
 * Данные водителя для расчёта ОСАГО. Только для калькулятора — оформление не выполняется.
 */
data class TestDriver(
    val lastName: String,
    val firstName: String,
    val middleName: String,
    val birthDate: String,              // dd.MM.yyyy
    val birthPlace: String,
    // Водительское удостоверение
    val licenseSeries: String,          // «99 39» → вводится как 9939
    val licenseNumber: String,
    val licenseIssueDate: String,       // dd.MM.yyyy
    val licenseValidUntil: String,
    val licenseCategories: List<String>,
    // Стаж
    val experienceStartDate: String,    // дата начала стажа по категории B
    val experienceStartYear: Int
) {
    val fullName: String get() = "$lastName $firstName $middleName"
    val licenseSeriesDigits: String get() = licenseSeries.replace(" ", "")
}
