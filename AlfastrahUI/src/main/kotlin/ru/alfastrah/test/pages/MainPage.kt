package ru.alfastrah.test.pages

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.ScrollIntoViewOptions.Block.center
import com.codeborne.selenide.ScrollIntoViewOptions.instant
import com.codeborne.selenide.Selenide
import com.codeborne.selenide.SelenideElement
import ru.alfastrah.test.enums.ProductCalc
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
        const val MENU_HOVER_ATTEMPTS = 4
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
        footerAllProductsToggle
            .scrollIntoView(instant().block(center))
            .shouldBe(visible.because("Кнопка «Все страховые продукты» в футере должна быть видна"))
            .click()
    }

    /**
     * Выпадашка открывается по hover, а обработчики меню навешиваются скриптом после DOMContentLoaded
     * (при pageLoadStrategy=eager hover может прийтись «в пустоту»). Поэтому наводим повторно,
     * уводя курсор между попытками, пока пункт не станет виден.
     */
    private fun hoverAutoMenuUntilOpened() = hoverMenuUntilOpened(autoMenuItem, autoMenuOsagoCalcLink)

    private fun hoverMenuUntilOpened(item: SelenideElement, expectedLink: SelenideElement) {
        // «Прилипшая» шапка при прокрутке меню не раскрывает
        // (readyState не ждём: на живом сайте он не становится complete).
        Selenide.executeJavaScript<Any>("window.scrollTo(0, 0)")

        item.shouldBe(visible.because("Пункт меню верхнего уровня должен быть виден"))

        repeat(MENU_HOVER_ATTEMPTS) { attempt ->
            // Шапка иногда «застревает» в полупереходном состоянии (прилипание при скролле):
            // тогда помогает только перезагрузка.
            if (attempt == MENU_HOVER_ATTEMPTS / 2) {
                Logger.info("Меню не раскрывается — перезагружаем страницу")

                Selenide.refresh()

                Selenide.executeJavaScript<Any>("window.scrollTo(0, 0)")

                item.shouldBe(visible.because("Пункт меню верхнего уровня должен быть виден после перезагрузки"))
            }

            // Уводим курсор с меню перед каждой попыткой: повторный hover по уже «наведённому» пункту событий не даёт.
            headerLink.hover()

            item.hover()

            if (expectedLink.has(visible, Duration.ofSeconds(4))) return

            Logger.info("Выпадающее меню не раскрылось, попытка ${attempt + 1}/$MENU_HOVER_ATTEMPTS")
        }
    }

    // ===== Входы на калькуляторы остальных продуктов (по реестру ProductCalc) =====

    // Карточка в блоке «Мои полисы → Купить» ведёт прямо в калькулятор (у ВЗР карточка ведёт на лендинг — не входит).
    private fun productCard(calc: ProductCalc) = `$`("#main-policies-buy a[href$='${calc.path}']")

    // Пункт верхнего уровня меню, в выпадашке которого лежит ссылка на калькулятор.
    private fun menuItem(menuId: String) = `$x`("//*[@id='$menuId']/a[1]")
    private fun menuCalcLink(menuId: String, calc: ProductCalc) = `$x`("//*[@id='$menuId']//a[@href='${calc.path}']")
    private fun footerCalcLink(calc: ProductCalc) = `$x`("//footer//a[@href='${calc.path}']")

    /** Продукты, чьи карточки на главной ведут сразу в калькулятор. */
    val calcsWithMainCard: Set<ProductCalc> = setOf(ProductCalc.KASKO, ProductCalc.MORTGAGE, ProductCalc.FLAT)

    /** Продукты и раздел меню, в выпадашке которого есть прямая ссылка на их калькулятор. */
    val calcsInMenu: Map<ProductCalc, String> = mapOf(
        ProductCalc.KASKO to "nav__item-auto",
        ProductCalc.FLAT to "nav__item-housing",
        ProductCalc.MORTGAGE to "nav__item-housing",
        ProductCalc.TRAVEL_PASSENGERS to "nav__item-travel"
    )

    /** Продукты, у которых есть ссылка на калькулятор в футере. */
    val calcsInFooter: Set<ProductCalc> = setOf(
        ProductCalc.KASKO, ProductCalc.MORTGAGE, ProductCalc.TRAVEL_VZR, ProductCalc.TRAVEL_PASSENGERS
    )

    fun openCalcFromCard(calc: ProductCalc): ProductCalcPage =
        allureStep("Нажать карточку «${calc.title}» в блоке «Мои полисы»") {
            try {
                check(calc in calcsWithMainCard) { "На главной нет карточки калькулятора «${calc.title}»" }

                productCard(calc)
                    .scrollIntoView(instant().block(center))
                    .shouldBe(visible.because("Карточка «${calc.title}» должна быть видна"))
                    .click()
            } catch (e: Throwable) {
                fail(e, "Failed to open ${calc.title} from main page card: ${e.message}")
            }
            ProductCalcPage(calc)
        }

    /** Меню раскрывается по hover; на MOBILE/TABLET меню — бургер, раскладка не исследована. */
    fun openCalcFromMenu(calc: ProductCalc): ProductCalcPage =
        allureStep("Меню → «${calc.title}»") {
            try {
                check(!testData.device.isMobileLayout) { "Меню для мобильной раскладки ещё не реализовано" }
                val menuId = checkNotNull(calcsInMenu[calc]) { "В меню нет ссылки на калькулятор «${calc.title}»" }
                val link = menuCalcLink(menuId, calc)

                hoverMenuUntilOpened(menuItem(menuId), link)

                link
                    .shouldBe(visible.because("В меню должна быть ссылка на калькулятор «${calc.title}»"))
                    .click()
            } catch (e: Throwable) {
                fail(e, "Failed to open ${calc.title} from menu: ${e.message}")
            }
            ProductCalcPage(calc)
        }

    fun openCalcFromFooter(calc: ProductCalc): ProductCalcPage =
        allureStep("Футер → «${calc.title}»") {
            try {
                check(calc in calcsInFooter) { "В футере нет ссылки на калькулятор «${calc.title}»" }
                expandFooterNavigation()

                // После раскрытия футер сдвигает раскладку — выравниваем ссылку по центру перед кликом.
                footerCalcLink(calc)
                    .shouldBe(visible.because("Ссылка на «${calc.title}» в футере должна быть видна"))
                    .scrollIntoView(instant().block(center))
                    .click()
            } catch (e: Throwable) {
                fail(e, "Failed to open ${calc.title} from footer: ${e.message}")
            }
            ProductCalcPage(calc)
        }

    fun openOsagoCalcFromCard(): OsagoCalcPage = allureStep("Нажать карточку «ОСАГО» в блоке «Мои полисы»") {
        try {
            osagoCard
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("Карточка ОСАГО должна быть видна"))
                .click()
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

            autoMenuOsagoCalcLink
                .shouldBe(visible.because("В меню «Автомобили» должен быть пункт «Калькулятор ОСАГО»"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Failed to open OSAGO calc from menu: ${e.message}")
        }
        OsagoCalcPage()
    }

    fun openOsagoCalcFromFooter(): OsagoCalcPage = allureStep("Футер → «Калькулятор ОСАГО»") {
        try {
            expandFooterNavigation()

            footerCalcOsagoLink
                .shouldBe(visible.because("Ссылка «Калькулятор ОСАГО» в футере должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Failed to open OSAGO calc from footer: ${e.message}")
        }
        OsagoCalcPage()
    }

    fun openOsagoCheckFromFooter(): OsagoCheckPage = allureStep("Футер → «Проверить ОСАГО»") {
        try {
            expandFooterNavigation()

            footerCheckOsagoLink
                .shouldBe(visible.because("Ссылка «Проверить ОСАГО» в футере должна быть видна"))
                .click()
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
