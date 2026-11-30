package ru.alfastrah.test.enums

import ru.alfastrah.test.data.TestVehicle

/** Автомобили для тестов расчёта ОСАГО и КАСКО. */
enum class TestVehicles(val vehicle: TestVehicle) {
    HYUNDAI_SANTA_FE(
        TestVehicle(
            plateNumber = "Х460ВН",
            plateRegion = "977",
            stsSeries = "99 70",
            stsNumber = "515302",
            stsIssueDate = "05.03.2025",
            registrationDate = "05.03.2025",
            vin = "KMHS381HHNU421239",
            bodyNumber = "KMHS381HHNU421239",
            engineNumber = "D4HEMH772513",
            epts = "164302048382065",
            brand = "HYUNDAI",
            model = "Santa Fe",
            bodyType = "легковой универсал",
            category = "B",
            manufactureYear = 2022,
            engineVolumeCc = 2151,
            enginePowerKw = 146,
            enginePowerHp = 198.5,
            fuel = "дизель",
            seats = 5,
            curbWeightKg = 1980,
            maxWeightKg = 2510,
            color = "серый",
            ownerLastName = "Климчуков",
            ownerFirstName = "Кирилл",
            ownerMiddleName = "Сергеевич",
            ownerAddress = "г. Москва, пр-кт Волгоградский, д. 52, корп. 2, кв. 51"
        )
    )
}
