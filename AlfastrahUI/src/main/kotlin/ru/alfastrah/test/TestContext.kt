package ru.alfastrah.test

import ru.alfastrah.test.enums.ProductCalc
import ru.alfastrah.test.enums.ProductLanding
import ru.alfastrah.test.pages.ProductLandingPage
import ru.alfastrah.test.pages.MainPage
import ru.alfastrah.test.pages.ProductCalcPage
import ru.alfastrah.test.pages.housing.FlatCalcPage
import ru.alfastrah.test.pages.housing.MortgageCalcPage
import ru.alfastrah.test.pages.life.AccidentCalcPage
import ru.alfastrah.test.pages.life.MiteCalcPage
import ru.alfastrah.test.pages.travel.VzrCalcPage
import ru.alfastrah.test.pages.osago.EosagoLandingPage
import ru.alfastrah.test.pages.osago.OsagoCalcPage
import ru.alfastrah.test.pages.osago.OsagoCheckPage
import ru.alfastrah.test.pages.osago.OsagoDriversPage
import ru.alfastrah.test.pages.osago.OsagoInsurerPage
import ru.alfastrah.test.pages.osago.OsagoLandingPage
import ru.alfastrah.test.pages.osago.OsagoProlongationPage

/**
 * Ленивый реестр page object'ов. Каждый новый page object регистрируется здесь как `by lazy { ... }`.
 */
class TestContext(val testData: TestData) {

    val mainPage: MainPage by lazy { MainPage(testData) }

    // ОСАГО
    val osagoLandingPage: OsagoLandingPage by lazy { OsagoLandingPage() }
    val eosagoLandingPage: EosagoLandingPage by lazy { EosagoLandingPage() }
    val osagoCalcPage: OsagoCalcPage by lazy { OsagoCalcPage() }
    val osagoDriversPage: OsagoDriversPage by lazy { OsagoDriversPage() }
    val osagoInsurerPage: OsagoInsurerPage by lazy { OsagoInsurerPage() }
    val osagoProlongationPage: OsagoProlongationPage by lazy { OsagoProlongationPage() }
    val osagoCheckPage: OsagoCheckPage by lazy { OsagoCheckPage() }

    // Путешествия
    val vzrCalcPage: VzrCalcPage by lazy { VzrCalcPage() }

    // Жильё
    val flatCalcPage: FlatCalcPage by lazy { FlatCalcPage() }
    val mortgageCalcPage: MortgageCalcPage by lazy { MortgageCalcPage() }

    // Здоровье и жизнь
    val miteCalcPage: MiteCalcPage by lazy { MiteCalcPage() }
    val accidentCalcPage: AccidentCalcPage by lazy { AccidentCalcPage() }

    // Калькуляторы остальных продуктов — универсальная страница по реестру ProductCalc
    fun productCalcPage(calc: ProductCalc): ProductCalcPage = ProductCalcPage(calc)

    // Лендинги продуктов — по реестру ProductLanding
    fun productLandingPage(landing: ProductLanding): ProductLandingPage = ProductLandingPage(landing)
}
