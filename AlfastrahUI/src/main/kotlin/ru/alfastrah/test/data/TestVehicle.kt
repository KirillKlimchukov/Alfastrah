package ru.alfastrah.test.data

/**
 * Данные автомобиля для расчёта ОСАГО/КАСКО. Только для калькулятора — оформление не выполняется.
 */
data class TestVehicle(
    // Регистрационные данные (СТС)
    val plateNumber: String,          // буквы кириллицей, без региона
    val plateRegion: String,
    val stsSeries: String,
    val stsNumber: String,
    val stsIssueDate: String,         // dd.MM.yyyy
    val registrationDate: String,     // дата постановки на учёт, dd.MM.yyyy
    // Идентификация
    val vin: String,
    val bodyNumber: String,
    val engineNumber: String,
    val epts: String,
    // Марка и модель
    val brand: String,
    val model: String,
    val bodyType: String,
    val category: String,
    val manufactureYear: Int,
    // Технические характеристики
    val engineVolumeCc: Int,
    val enginePowerKw: Int,
    val enginePowerHp: Double,
    val fuel: String,
    val seats: Int,
    val curbWeightKg: Int,
    val maxWeightKg: Int,
    val color: String,
    // Собственник
    val ownerLastName: String,
    val ownerFirstName: String,
    val ownerMiddleName: String,
    val ownerAddress: String
) {
    /** Госномер вместе с регионом, например `Х460ВН977`. */
    val fullPlate: String get() = plateNumber + plateRegion

    /** Мощность двигателя в целых л.с. (как её вводят в калькуляторах). */
    val enginePowerHpRounded: Int get() = Math.round(enginePowerHp).toInt()

    val stsFull: String get() = "$stsSeries $stsNumber"
}
