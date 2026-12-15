package ru.alfastrah.test.pages

import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.ScrollIntoViewOptions.Block.center
import com.codeborne.selenide.ScrollIntoViewOptions.instant
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.enums.ProductLanding
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger

/**
 * Универсальный лендинг продукта (см. [ProductLanding]): CTA «Рассчитать …» ведёт в калькулятор.
 */
class ProductLandingPage(
    private val landing: ProductLanding
) : BasePage<ProductLandingPage>("Лендинг «${landing.title}»") {

    // ===== Локаторы =====
    private val heading = `$x`("//h1[normalize-space()='${landing.heading}']")

    // CTA — ссылка на калькулятор с точным текстом; первая в DOM — кнопка первого экрана.
    private val calcCta = `$x`("//a[@href='${landing.target.path}'][normalize-space()='${landing.ctaText}']")

    fun openPage(): ProductLandingPage = allureStep("Открыть лендинг «${landing.title}» по прямой ссылке") {
        try {
            open(landing.path)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Не удалось открыть страницу продукта «${landing.title}»")
        }
        this
    }

    fun checkThePageIsLoaded(): ProductLandingPage = allureStep("Проверить, что лендинг «${landing.title}» загружен") {
        try {
            check(url()?.contains(landing.path) == true) { "Открылся не лендинг «${landing.title}»: ${url()}" }

            heading.shouldBe(visible.because("Заголовок «${landing.heading}» должен быть виден"))
        } catch (e: Throwable) {
            fail(e, "Страница продукта «${landing.title}» загрузилась не полностью")
        }
        this
    }

    fun clickCalculate(): ProductCalcPage = allureStep("Нажать «${landing.ctaText}» на лендинге «${landing.title}»") {
        try {
            calcCta
                .scrollIntoView(instant().block(center))
                .shouldBe(visible.because("CTA «${landing.ctaText}» должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Не удалось нажать главную кнопку на странице продукта «${landing.title}»")
        }
        ProductCalcPage(landing.target)
    }
}
