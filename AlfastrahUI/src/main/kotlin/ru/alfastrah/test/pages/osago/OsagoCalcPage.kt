package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.exist
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage
import java.time.Duration

/**
 * Калькулятор ОСАГО, шаг 1 «Данные ТС» (`/individuals/auto/eosago/calc/`).
 * Сюда ведут все клиентские пути на расчёт ОСАГО. Шаги 2–5 пока не исследованы.
 */
class OsagoCalcPage : BasePage<OsagoCalcPage>("Калькулятор ОСАГО") {

    companion object {
        const val PATH = "/individuals/auto/eosago/calc/"
        // Лоадер «Подождите 10 секунд. Проверяем данные» перекрывает форму при загрузке.
        // Сайт обещает 10 секунд; всё, что дольше порога, считаем деградацией и валим тест.
        private val LOADER_MAX_DURATION: Duration = Duration.ofSeconds(15)
        // Сам лоадер появляется не мгновенно (скрипт добавляет его уже после DOMContentLoaded).
        private val LOADER_APPEAR_TIMEOUT: Duration = Duration.ofSeconds(8)
    }

    // ===== Локаторы =====
    // Полноэкранный оверлей (.preloader, position: fixed) с текстом. Классы не используем — якорь по тексту.
    // TODO fragile: попросить разработчиков добавить data-testid оверлею загрузки.
    private val loaderText = `$x`(
        "//*[contains(normalize-space(.), 'Проверяем данные')]" +
            "[not(.//*[contains(normalize-space(.), 'Проверяем данные')])]"
    )

    private val heading = `$x`("//h1[normalize-space()='Калькулятор ОСАГО от лидера рынка']")
    private val paramsHeading = `$x`("//h2[normalize-space()='Параметры расчета']")

    // Шаги мастера. Тег div + точный текст (классы вёрстки не используем).
    private fun stepLabel(name: String) = `$x`("//div[normalize-space()='$name'][not(*)]")

    private val plateNumberInput = `$`("input#AUTO_NUMBER")
    private val plateRegionInput = `$`("input[name='AUTO_REGION']")
    private val plateCountryInput = `$`("input[name='AUTO_COUNTRY']")
    // Сами чекбоксы стилизованы, поэтому проверяем видимость по подписям.
    private val noRegistrationLabel = `$x`("//label[normalize-space()='Не поставлен на учет']")
    private val anotherFormatLabel = `$x`("//label[normalize-space()='Номер другого формата']")
    private val noRegistrationCheckbox = `$`("input#NO_REGISTRATION")
    private val anotherFormatCheckbox = `$`("input#ANOTHER_FORMAT")

    fun openPage(): OsagoCalcPage = allureStep("Открыть калькулятор ОСАГО по прямой ссылке") {
        try {
            open(PATH)
            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Couldn't open OSAGO calculator: ${e.message}")
        }
        this
    }

    fun checkThePageIsLoaded(): OsagoCalcPage = allureStep("Проверить, что калькулятор ОСАГО загружен") {
        try {
            check(url()?.contains(PATH) == true) { "Открылся не калькулятор ОСАГО: ${url()}" }
            heading.shouldBe(visible.because("Заголовок «Калькулятор ОСАГО от лидера рынка» должен быть виден"))
            waitForLoaderToFinish()
            plateNumberInput.shouldBe(visible.because("Поле номера авто должно быть доступно после завершения загрузки формы"))
        } catch (e: Throwable) {
            fail(e, "OSAGO calculator is not fully loaded: ${e.message}")
        }
        this
    }

    /**
     * Ждёт, пока лоадер «Проверяем данные» появится и исчезнет, и проверяет, что он не висел дольше порога.
     * Лоадер может не показаться вовсе (кэш/быстрый ответ) — это не ошибка.
     */
    private fun waitForLoaderToFinish() {
        val appeared = try {
            loaderText.shouldBe(visible, LOADER_APPEAR_TIMEOUT)
            true
        } catch (_: Throwable) {
            false
        }
        if (!appeared) {
            Logger.info("Лоадер расчёта не показан — пропускаем ожидание")
            return
        }
        val startedAt = System.nanoTime()
        loaderText.shouldNotBe(
            visible.because("Лоадер «Проверяем данные» должен исчезнуть не позже чем через ${LOADER_MAX_DURATION.seconds} с"),
            LOADER_MAX_DURATION
        )
        val tookMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis()
        Logger.info("Лоадер расчёта исчез через $tookMs мс (порог ${LOADER_MAX_DURATION.toMillis()} мс)")
    }

    fun checkStepsAreShown(): OsagoCalcPage = allureStep("Проверить шаги оформления: Данные ТС → Оплата") {
        try {
            listOf("Данные ТС", "Водители", "Страхователь", "Документы ТС", "Оплата").forEach {
                stepLabel(it).shouldBe(visible.because("Шаг «$it» должен отображаться в мастере расчёта"))
            }
        } catch (e: Throwable) {
            fail(e, "Calculator steps are not shown: ${e.message}")
        }
        this
    }

    fun checkVehicleFormIsShown(): OsagoCalcPage = allureStep("Проверить форму «Параметры расчета»: поля номера авто") {
        try {
            paramsHeading.shouldBe(visible.because("Заголовок «Параметры расчета» должен быть виден"))
            plateNumberInput.shouldBe(visible.because("Поле номера авто должно быть видно"))
            plateRegionInput.shouldBe(visible.because("Поле региона должно быть видно"))
            plateCountryInput.shouldBe(visible.because("Поле страны должно быть видно"))
            noRegistrationLabel.shouldBe(visible.because("Опция «Не поставлен на учет» должна быть видна"))
            anotherFormatLabel.shouldBe(visible.because("Опция «Номер другого формата» должна быть видна"))
            noRegistrationCheckbox.shouldBe(exist)
            anotherFormatCheckbox.shouldBe(exist)
        } catch (e: Throwable) {
            fail(e, "Vehicle form is not fully shown: ${e.message}")
        }
        this
    }
}
