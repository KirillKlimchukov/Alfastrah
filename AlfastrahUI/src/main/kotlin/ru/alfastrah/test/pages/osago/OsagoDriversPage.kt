package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.exactValue
import com.codeborne.selenide.Condition.text
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$$`
import com.codeborne.selenide.Selenide.`$$x`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.SelenideElement
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.data.TestDriver
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.extentions.replaceValue
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage
import java.time.Duration

/**
 * Калькулятор ОСАГО, шаг 2 «Водители» (`/individuals/auto/eosago/calc/mod/`).
 * Блоки водителей нумеруются с 1: поля `driver[N][Surname|Name|Patronymic|BirthDate|Serial|Number|DateIssue]`.
 * Оформление не затрагиваем — только ввод данных и проверка расчётных признаков (КБМ).
 */
class OsagoDriversPage : BasePage<OsagoDriversPage>("ОСАГО: водители") {

    companion object {
        private val MAX_WAIT: Duration = Duration.ofSeconds(30)
        private const val STEP_URL_PART = "/eosago/calc/mod/"
    }

    // ===== Локаторы =====
    private val driversHeading = `$x`("//h2[normalize-space()='Водители']")

    private val limitedModeButton = `$`("label[for='driversNumber-limited']")

    private val unlimitedModeButton = `$`("label[for='driversNumber-unlimited']")

    private val addDriverLink = `$x`("//a[normalize-space()='Добавить водителя']")

    // На странице есть скрытые дубли «Далее» — берём видимую.
    private val nextButton
        get() = `$$x`("//*[self::a or self::button][normalize-space()='Далее']")
            .filterBy(visible)
            .first()

    // Блок водителя — контейнер с атрибутом data-driver=N;
    // заголовок «Водитель <span>N</span>» и бейдж «КБМ: 0.46» внутри него.
    private fun driverTitle(n: Int) =
        `$$x`("//div[@data-driver='$n']//*[normalize-space()='Водитель $n']")
            .filterBy(visible)
            .first()

    private fun kbmBadge(n: Int) =
        `$$x`(
            "//div[@data-driver='$n']" +
                "//*[starts-with(normalize-space(), 'КБМ:')][not(*[starts-with(normalize-space(), 'КБМ:')])]"
        )
            .filterBy(visible)
            .first()

    private fun driverField(n: Int, field: String): SelenideElement = `$`("input[name='driver[$n][$field]']")

    private fun driverFieldsOnPage() = `$$`("input[name$='[Surname]']")

    fun checkThePageIsLoaded(): OsagoDriversPage = allureStep("Проверить, что открыт шаг «Водители»") {
        try {
            com.codeborne.selenide.Selenide.Wait()
                .withMessage("Адрес страницы не перешёл на шаг «Водители»")
                .until { url()?.contains(STEP_URL_PART) == true }

            driversHeading.shouldBe(visible.because("Заголовок «Водители» должен быть виден"), MAX_WAIT)

            limitedModeButton.shouldBe(visible.because("Переключатель «1 и более» должен быть виден"))

            unlimitedModeButton.shouldBe(visible.because("Переключатель «Неограниченно» должен быть виден"))
        } catch (e: Throwable) {
            fail(e, "Шаг «Водители» загрузился не полностью")
        }
        this
    }

    fun selectLimitedDrivers(): OsagoDriversPage = allureStep("Выбрать «1 и более» водителей") {
        try {
            limitedModeButton
                .shouldBe(visible.because("Переключатель «1 и более» должен быть виден"))
                .click()

            driverTitle(1).shouldBe(visible.because("При «1 и более» должен быть блок «Водитель 1»"))
        } catch (e: Throwable) {
            fail(e, "Не удалось выбрать режим «Ограниченный список водителей»")
        }
        this
    }

    fun selectUnlimitedDrivers(): OsagoDriversPage = allureStep("Выбрать «Неограниченно» водителей") {
        try {
            unlimitedModeButton
                .shouldBe(visible.because("Переключатель «Неограниченно» должен быть виден"))
                .click()

            driverFieldsOnPage()
                .filterBy(visible)
                .shouldHave(
                    com.codeborne.selenide.CollectionCondition
                        .size(0)
                        .because("При «Неограниченно» блоки водителей должны скрываться")
                )
        } catch (e: Throwable) {
            fail(e, "Не удалось выбрать режим «Без ограничений»")
        }
        this
    }

    /** Число блоков водителей, видимых на странице (сайт сам подставляет известных по госномеру водителей). */
    fun visibleDriversCount(): Int = driverFieldsOnPage().filterBy(visible).size()

    /** Заполняет блок водителя [n] (с 1) данными [driver]; стаж задаётся датой выдачи первого ВУ. */
    fun fillDriver(n: Int, driver: TestDriver): OsagoDriversPage =
        allureStep("Ввести данные водителя $n: ${driver.fullName}") {
            try {
                driverField(n, "Surname")
                    .shouldBe(visible.because("Поле фамилии водителя $n должно быть видно"))
                    .replaceValue(driver.lastName)

                driverField(n, "Name")
                    .shouldBe(visible.because("Поле имени водителя $n должно быть видно"))
                    .replaceValue(driver.firstName)

                driverField(n, "Patronymic")
                    .shouldBe(visible.because("Поле отчества водителя $n должно быть видно"))
                    .replaceValue(driver.middleName)

                driverField(n, "BirthDate")
                    .shouldBe(visible.because("Поле даты рождения водителя $n должно быть видно"))
                    .replaceValue(driver.birthDate)

                driverField(n, "Serial")
                    .shouldBe(visible.because("Поле серии ВУ водителя $n должно быть видно"))
                    .replaceValue(driver.licenseSeriesDigits)

                driverField(n, "Number")
                    .shouldBe(visible.because("Поле номера ВУ водителя $n должно быть видно"))
                    .replaceValue(driver.licenseNumber)

                driverField(n, "DateIssue")
                    .shouldBe(visible.because("Поле даты выдачи ВУ водителя $n должно быть видно"))
                    .replaceValue(driver.experienceStartDate)

                // Валидация и пересчёт КБМ срабатывают при потере фокуса.
                driverField(n, "DateIssue").pressTab()
            } catch (e: Throwable) {
                fail(e, "Не удалось ввести данные водителя №$n")
            }
            this
        }

    fun checkDriverIsFilled(n: Int, driver: TestDriver): OsagoDriversPage =
        allureStep("Проверить введённые данные водителя $n") {
            try {
                // ФИО и ВУ сайт маскирует после ввода, поэтому сверяем только даты.
                driverField(n, "BirthDate")
                    .shouldHave(exactValue(driver.birthDate).because("Дата рождения должна сохраниться"))

                driverField(n, "DateIssue")
                    .shouldHave(
                        exactValue(driver.experienceStartDate)
                            .because("Дата выдачи первого ВУ должна сохраниться")
                    )
            } catch (e: Throwable) {
                fail(e, "Данные водителя №$n не совпадают с введёнными")
            }
            this
        }

    fun checkKbmIsCalculated(n: Int): OsagoDriversPage = allureStep("Проверить, что для водителя $n рассчитан КБМ") {
        try {
            val badge = kbmBadge(n)
                .shouldBe(visible.because("Бейдж КБМ водителя $n должен быть виден"), MAX_WAIT)
                .shouldHave(text("КБМ:").because("В бейдже водителя $n должен быть рассчитан КБМ"))

            Logger.info("Водитель $n: ${badge.text()}")
        } catch (e: Throwable) {
            fail(e, "Не показан КБМ для водителя №$n")
        }
        this
    }

    fun clickAddDriver(): OsagoDriversPage = allureStep("Нажать «Добавить водителя»") {
        try {
            addDriverLink
                .shouldBe(visible.because("Ссылка «Добавить водителя» должна быть видна"))
                .click()
        } catch (e: Throwable) {
            fail(e, "Не удалось нажать «Добавить водителя»")
        }
        this
    }

    fun checkDriverBlockIsShown(n: Int): OsagoDriversPage = allureStep("Проверить, что показан блок «Водитель $n»") {
        try {
            driverTitle(n).shouldBe(visible.because("Блок «Водитель $n» должен быть виден"))
        } catch (e: Throwable) {
            fail(e, "Не показан блок водителя №$n")
        }
        this
    }

    fun clickNext(): OsagoDriversPage = allureStep("Нажать «Далее» на шаге «Водители»") {
        try {
            nextButton
                .shouldBe(visible.because("Кнопка «Далее» должна быть видна"), MAX_WAIT)
                .click()
        } catch (e: Throwable) {
            fail(e, "Не удалось нажать «Далее» на шаге «Водители»")
        }
        this
    }
}
