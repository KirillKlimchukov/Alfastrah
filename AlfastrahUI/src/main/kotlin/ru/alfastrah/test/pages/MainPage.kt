package ru.alfastrah.test.pages

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.TestData
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.osago.OsagoCalcPage
import ru.alfastrah.test.pages.osago.OsagoCheckPage
import java.time.Duration

/**
 * Главная страница alfastrah.ru — пока минимальный эталон page object'а для нового проекта.
 */
class MainPage(
    private val testData: TestData
) : BasePage<MainPage>("Главная") {

    private companion object {
        const val MENU_HOVER_ATTEMPTS = 3
    }

    // Любая видимая ссылка в шапке: подтверждает, что страница отрендерилась.
    // TODO fragile: заменить на осмысленный якорь (логотип/меню) после изучения разметки сайта
    private val headerLink = `$x`("//header//a")

    // Карточка «Автомобили / ОСАГО» в блоке «Мои полисы → Купить».
    private val osagoCard = `$`("#main-policies-buy a[href$='/eosago/calc/']")

    // Выпадающее меню «Автомобили» (десктоп): раскрывается по наведению.
    // Наводим на ссылку верхнего уровня (а не на широкий контейнер): именно она открывает выпадашку.
    private val autoMenuItem = `$x`("//*[@id='nav__item-auto']/a[1]")
    private val autoMenuOsagoCalcLink = `$x`("//*[@id='nav__item-auto']//a[normalize-space()='Калькулятор ОСАГО']")

    // Навигация футера свёрнута и раскрывается кнопкой «Все страховые продукты».
    private val footerAllProductsToggle = `$x`("//footer//a[normalize-space()='Все страховые продукты']")
    private val footerCalcOsagoLink = `$x`("//footer//a[normalize-space()='Калькулятор ОСАГО']")
    private val footerCheckOsagoLink = `$x`("//footer//a[normalize-space()='Проверить ОСАГО']")

    private fun expandFooterNavigation() {
        footerAllProductsToggle.scrollIntoView("{block: 'center'}")
            .shouldBe(visible.because("Кнопка «Все страховые продукты» в футере должна быть видна")).click()
    }

    /**
     * Выпадашка открывается по hover, а обработчики меню навешиваются скриптом после DOMContentLoaded
     * (при pageLoadStrategy=eager hover может прийтись «в пустоту»). Поэтому наводим повторно,
     * уводя курсор между попытками, пока пункт не станет виден.
     */
    private fun hoverAutoMenuUntilOpened() {
        autoMenuItem.shouldBe(visible.because("Пункт меню «Автомобили» должен быть виден"))
        repeat(MENU_HOVER_ATTEMPTS) { attempt ->
            if (attempt > 0) headerLink.hover()
            autoMenuItem.hover()
            if (autoMenuOsagoCalcLink.has(visible, Duration.ofSeconds(3))) return
            Logger.info("Выпадающее меню «Автомобили» не раскрылось, попытка ${attempt + 1}/$MENU_HOVER_ATTEMPTS")
        }
    }

    fun openOsagoCalcFromCard(): OsagoCalcPage = allureStep("Нажать карточку «ОСАГО» в блоке «Мои полисы»") {
        try {
            osagoCard.scrollIntoView("{block: 'center'}").shouldBe(visible.because("Карточка ОСАГО должна быть видна")).click()
        } catch (e: Throwable) {
            fail(e, "Failed to open OSAGO from main page card: ${e.message}")
        }
        OsagoCalcPage()
    }

    /**
     * Меню «Автомобили → Калькулятор ОСАГО».
     * TODO: на MOBILE/TABLET меню — бургер, раскладка не исследована; пока только десктоп.
     */
    fun openOsagoCalcFromMenu(): OsagoCalcPage = allureStep("Меню «Автомобили» → «Калькулятор ОСАГО»") {
        try {
            check(!testData.device.isMobileLayout) { "Меню для мобильной раскладки ещё не реализовано" }
            hoverAutoMenuUntilOpened()
            autoMenuOsagoCalcLink.shouldBe(visible.because("В меню «Автомобили» должен быть пункт «Калькулятор ОСАГО»")).click()
        } catch (e: Throwable) {
            fail(e, "Failed to open OSAGO calc from menu: ${e.message}")
        }
        OsagoCalcPage()
    }

    fun openOsagoCalcFromFooter(): OsagoCalcPage = allureStep("Футер → «Калькулятор ОСАГО»") {
        try {
            expandFooterNavigation()
            footerCalcOsagoLink.shouldBe(visible.because("Ссылка «Калькулятор ОСАГО» в футере должна быть видна")).click()
        } catch (e: Throwable) {
            fail(e, "Failed to open OSAGO calc from footer: ${e.message}")
        }
        OsagoCalcPage()
    }

    fun openOsagoCheckFromFooter(): OsagoCheckPage = allureStep("Футер → «Проверить ОСАГО»") {
        try {
            expandFooterNavigation()
            footerCheckOsagoLink.shouldBe(visible.because("Ссылка «Проверить ОСАГО» в футере должна быть видна")).click()
        } catch (e: Throwable) {
            fail(e, "Failed to open OSAGO check from footer: ${e.message}")
        }
        OsagoCheckPage()
    }

    fun openPage(): MainPage = allureStep("Открыть главную страницу (${testData.device})") {
        try {
            open("/")
            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open main page: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): MainPage = allureStep("Проверить, что главная страница загружена") {
        try {
            check(url()?.contains("alfastrah.ru") == true) { "Открылся не alfastrah.ru: ${url()}" }
            headerLink.shouldBe(visible.because("В шапке сайта должна быть видна ссылка"))
        } catch (e: Throwable) {
            fail(e, "Main page is not fully loaded: ${e.message}")
        }
        this
    }
}
