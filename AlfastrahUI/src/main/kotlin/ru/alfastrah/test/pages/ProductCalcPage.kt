package ru.alfastrah.test.pages

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.enums.ProductCalc
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger

/**
 * Универсальная страница калькулятора продукта (см. [ProductCalc]).
 * Проверяет доступность страницы расчёта: URL, заголовок и отсутствие страницы ошибки.
 * Специфичные шаги расчёта конкретного продукта выносить в отдельные page objects.
 */
class ProductCalcPage(private val calc: ProductCalc) : BasePage<ProductCalcPage>(calc.title) {

    private val heading = `$x`("//h1[contains(normalize-space(), '${calc.heading}')]")

    // Видимая кнопка/ссылка «Рассчитать» не везде есть (мастера), поэтому якорь страницы — заголовок.
    private val notFoundMarker = `$x`("//*[self::h1 or self::h2][contains(normalize-space(), 'Страница не найдена')]")

    fun openPage(): ProductCalcPage = allureStep("Открыть калькулятор «${calc.title}» по прямой ссылке") {
        try {
            open(calc.path)
            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open calculator ${calc.title}: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): ProductCalcPage = allureStep("Проверить, что калькулятор «${calc.title}» загружен") {
        try {
            check(url()?.contains(calc.path) == true) { "Открылась не страница калькулятора «${calc.title}»: ${url()}" }
            notFoundMarker.shouldNotBe(visible.because("Страница калькулятора не должна быть 404"))
            heading.shouldBe(visible.because("Заголовок «${calc.heading}» должен быть виден"))
        } catch (e: Throwable) {
            fail(e, "Calculator ${calc.title} is not fully loaded: ${e.message}")
        }
        this
    }
}
