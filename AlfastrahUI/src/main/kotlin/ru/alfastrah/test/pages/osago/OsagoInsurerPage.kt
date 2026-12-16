package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.enabled
import com.codeborne.selenide.Condition.attributeMatching
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$$`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.extentions.replaceValue
import ru.alfastrah.test.pages.BasePage
import java.time.Duration

/**
 * Калькулятор ОСАГО, шаг 3 «Страхователь» (`/individuals/auto/eosago/calc/pers/`).
 * ФИО, дату рождения, паспорт и адрес сайт подставляет сам (по госномеру), поля маскированы.
 * Остаются e-mail, телефон и согласие на обработку ПД.
 *
 * Кнопку «Рассчитать ОСАГО» тест НЕ нажимает: расчёт требует подтверждения телефона по SMS
 * (иначе «Не подтвержден номер телефона»), а реальные ПД на живой сайт мы не отправляем.
 */
class OsagoInsurerPage : BasePage<OsagoInsurerPage>("ОСАГО: страхователь") {

    companion object {
        private val MAX_WAIT: Duration = Duration.ofSeconds(30)
        private const val STEP_URL_PART = "/eosago/calc/pers/"
    }

    // ===== Локаторы =====
    private val insurerHeading = `$x`("//h2[normalize-space()='Страхователь']")

    private val emailInput = `$`("input[name='insurerEmail']")

    private val phoneInput = `$`("input[name='insurerPhone']")

    // Собственно чекбокс скрыт и стилизован — кликаем по его подписи (id чекбокса автогенерируемый).
    private val personalDataAgreeCheckbox = `$`("input[name='userAgree']")
    private val personalDataAgreeLabel =
        `$x`("//label[input[@name='userAgree']] | //label[@for=//input[@name='userAgree']/@id]")

    private val calculateButton = `$`("button[name='submit_step2']")

    private val insurerNameFields = `$$`("input[name='insurerSurname'], input[name='insurerName']")

    fun checkThePageIsLoaded(): OsagoInsurerPage = allureStep("Проверить, что открыт шаг «Страхователь»") {
        try {
            com.codeborne.selenide.Selenide.Wait()
                .withMessage("Адрес страницы не перешёл на шаг «Страхователь»")
                .until { url()?.contains(STEP_URL_PART) == true }

            insurerHeading.shouldBe(visible.because("Заголовок «Страхователь» должен быть виден"), MAX_WAIT)

            emailInput.shouldBe(visible.because("Поле e-mail должно быть видно"))

            phoneInput.shouldBe(visible.because("Поле телефона должно быть видно"))
        } catch (e: Throwable) {
            fail(e, "Шаг «Страхователь» загрузился не полностью")
        }
        this
    }

    fun checkInsurerIsAutofilled(): OsagoInsurerPage = allureStep("Проверить, что данные страхователя подставлены сайтом") {
        try {
            insurerNameFields.forEach {
                it.shouldBe(visible.because("Поле «${it.name()}» должно быть видно"))
                    .shouldHave(attributeMatching("value", ".+").because("Поле «${it.name()}» должно быть заполнено сайтом"))
            }
        } catch (e: Throwable) {
            fail(e, "Данные страхователя не подставились")
        }
        this
    }

    fun enterContacts(email: String, phone: String): OsagoInsurerPage =
        allureStep("Ввести e-mail и телефон страхователя") {
            try {
                emailInput.shouldBe(visible.because("Поле e-mail должно быть видно")).replaceValue(email)

                phoneInput.shouldBe(visible.because("Поле телефона должно быть видно")).replaceValue(phone)

                // Валидация срабатывает при потере фокуса.
                phoneInput.pressTab()

                emailInput.shouldHave(attributeMatching("value", ".+").because("E-mail должен сохраниться в поле"))

                phoneInput.shouldHave(attributeMatching("value", ".+").because("Телефон должен сохраниться в поле"))
            } catch (e: Throwable) {
                fail(e, "Не удалось ввести контакты страхователя")
            }
            this
        }

    fun acceptPersonalDataProcessing(): OsagoInsurerPage = allureStep("Принять согласие на обработку ПД") {
        try {
            if (!personalDataAgreeCheckbox.isSelected) {
                personalDataAgreeLabel
                    .shouldBe(visible.because("Подпись согласия на обработку ПД должна быть видна"))
                    .click()
            }

            personalDataAgreeCheckbox.shouldBe(
                com.codeborne.selenide.Condition.selected.because("Согласие на обработку ПД должно быть отмечено")
            )
        } catch (e: Throwable) {
            fail(e, "Не удалось принять согласие на обработку ПД")
        }
        this
    }

    /** Последний шаг до расчёта цены: кнопка «Рассчитать ОСАГО» видна и доступна. Саму кнопку не нажимаем. */
    fun checkCalculateIsAvailable(): OsagoInsurerPage = allureStep("Проверить, что доступна кнопка «Рассчитать ОСАГО»") {
        try {
            calculateButton
                .shouldBe(visible.because("Кнопка «Рассчитать ОСАГО» должна быть видна"))
                .shouldBe(enabled.because("Кнопка «Рассчитать ОСАГО» должна быть доступна"))
        } catch (e: Throwable) {
            fail(e, "Кнопка «Рассчитать ОСАГО» недоступна")
        }
        this
    }
}
