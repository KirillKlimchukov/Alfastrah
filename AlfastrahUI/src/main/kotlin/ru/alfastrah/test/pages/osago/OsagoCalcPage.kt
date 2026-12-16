package ru.alfastrah.test.pages.osago

import com.codeborne.selenide.Condition.exactValue
import com.codeborne.selenide.Condition.exist
import com.codeborne.selenide.Condition.text
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.CollectionCondition.sizeGreaterThan
import ru.alfastrah.test.enums.Device
import com.codeborne.selenide.Selenide.`$`
import com.codeborne.selenide.Selenide.`$$`
import com.codeborne.selenide.Selenide.`$$x`
import com.codeborne.selenide.Selenide.`$x`
import com.codeborne.selenide.Selenide.executeJavaScript
import com.codeborne.selenide.Selenide.open
import com.codeborne.selenide.SelenideElement
import com.codeborne.selenide.WebDriverRunner.url
import ru.alfastrah.test.data.TestVehicle
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail
import ru.alfastrah.test.extentions.replaceValue
import ru.alfastrah.test.logger.Logger
import ru.alfastrah.test.pages.BasePage
import java.time.Duration

/**
 * Калькулятор ОСАГО, шаг 1 «Данные ТС» (`/individuals/auto/eosago/calc/`).
 * Сюда ведут все клиентские пути на расчёт ОСАГО. Шаги 2–5 пока не исследованы.
 */
class OsagoCalcPage : BasePage<OsagoCalcPage>("Калькулятор ОСАГО") {

    companion object {
        // Максимальное ожидание любого шага на странице — 30 с (поиск авто, модалка ФИО, лоадеры).
        private val MAX_WAIT: Duration = Duration.ofSeconds(30)
        const val PATH = "/individuals/auto/eosago/calc/"
        // Лоадер «Подождите 10 секунд. Проверяем данные» перекрывает форму при загрузке.
        // Сайт обещает 10 секунд; всё, что дольше порога, считаем деградацией и валим тест.
        private val LOADER_MAX_DURATION: Duration = MAX_WAIT
        // Сам лоадер появляется не мгновенно (скрипт добавляет его уже после DOMContentLoaded).
        private val LOADER_APPEAR_TIMEOUT: Duration = Duration.ofSeconds(8)
        private const val DRIVERS_STEP_URL_PART = "/eosago/calc/mod/"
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
    // Мобильная/планшетная раскладка: вместо трёх полей (номер/регион/страна) — одно общее поле «A111AA | 111».
    private val plateFullInput = `$`("input[name='AUTO_NUMBER_FULL']")
    // Поле номера в любой раскладке: якорь готовности формы.
    private val anyPlateInput = `$`("input#AUTO_NUMBER, input[name='AUTO_NUMBER_FULL']")
    private val plateRegionInput = `$`("input[name='AUTO_REGION']")
    private val plateCountryInput = `$`("input[name='AUTO_COUNTRY']")
    // Сами чекбоксы стилизованы, поэтому проверяем видимость по подписям.
    private val noRegistrationLabel = `$x`("//label[normalize-space()='Не поставлен на учет']")
    private val anotherFormatLabel = `$x`("//label[normalize-space()='Номер другого формата']")
    private val noRegistrationCheckbox = `$`("input#NO_REGISTRATION")
    private val anotherFormatCheckbox = `$`("input#ANOTHER_FORMAT")

    // Поиск авто по госномеру и автозаполнение формы (стабильные id/name полей).
    // «Найти» в форме номера — ссылка <a>; на странице есть и скрытые «Найти» (поиск по сайту) — берём видимую.
    private val findButton
        get() = `$$x`("//*[self::a or self::button][normalize-space()='Найти']")
            .filterBy(visible)
            .first()

    private val searchModalText = `$x`("//*[normalize-space()='Ищем ваш автомобиль'][not(*)]")

    // Модалка запроса ФИО страхователя: в чистой сессии показывается после поиска по госномеру.
    private val ownerModalTitle = `$x`(
        "//*[contains(normalize-space(), 'Укажите данные страхователя')]" +
            "[not(.//*[contains(normalize-space(), 'Укажите данные страхователя')])]"
    )

    private fun visibleField(name: String) =
        `$$`("input[name='$name']")
            .filterBy(visible)
            .first()

    private val ownerContinueButton
        get() = `$$x`("//*[self::a or self::button][normalize-space()='Продолжить']")
            .filterBy(visible)
            .first()

    private val brandInput = `$`("input#mark")
    private val modelInput = `$`("input#model")
    private val yearInput = `$`("input#year")
    private val categorySelect = `$`("select#category")
    private val powerSelect = `$`("select#carPower")
    // На странице есть скрытые дубли «Далее» — берём видимую.
    private val nextButton
        get() = `$$x`("//*[self::a or self::button][normalize-space()='Далее']")
            .filterBy(visible)
            .first()

    fun openPage(siteUrl: String = ""): OsagoCalcPage = allureStep("Открыть калькулятор ОСАГО по прямой ссылке $siteUrl") {
        try {
            // Пустой siteUrl — основной домен (Configuration.baseUrl).
            open(siteUrl + PATH)

            Logger.info("Открыта страница: ${url()}")
        } catch (e: Throwable) {
            fail(e, "Не удалось открыть калькулятор ОСАГО")
        }
        this
    }

    fun checkThePageIsLoaded(): OsagoCalcPage = allureStep("Проверить, что калькулятор ОСАГО загружен") {
        try {
            check(url()?.contains(PATH) == true) { "Открылся не калькулятор ОСАГО: ${url()}" }
            heading.shouldBe(visible.because("Заголовок «Калькулятор ОСАГО от лидера рынка» должен быть виден"))

            waitForLoaderToFinish()

            anyPlateInput
                .shouldBe(
                    visible
                        .because("Поле номера авто должно быть доступно после завершения загрузки формы")
                )
        } catch (e: Throwable) {
            fail(e, "Калькулятор ОСАГО загрузился не полностью")
        }
        this
    }

    /**
     * Ждёт, пока лоадер «Проверяем данные» появится и исчезнет, и проверяет, что он не висел дольше порога.
     * Лоадер может не показаться вовсе (кэш/быстрый ответ) — это не ошибка.
     */
    private fun waitForLoaderToFinish(maxDuration: Duration = LOADER_MAX_DURATION) {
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
            visible.because("Лоадер «Проверяем данные» должен исчезнуть не позже чем через ${maxDuration.seconds} с"),
            maxDuration
        )

        val tookMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis()

        Logger.info("Лоадер расчёта исчез через $tookMs мс (порог ${maxDuration.toMillis()} мс)")
    }

    fun checkStepsAreShown(): OsagoCalcPage = allureStep("Проверить шаги оформления: Данные ТС → Оплата") {
        try {
            val steps = listOf("Данные ТС", "Водители", "Страхователь", "Документы ТС", "Оплата")
            if (Device.current == Device.MOBILE) {
                // Мобильный степпер: подпись видна только у текущего шага (span-заголовок над полосками),
                // остальные шаги — полоски без текста; их проверяем по data-analytics-name.
                `$$x`("//span[normalize-space()='Данные ТС']")
                    .filterBy(visible)
                    .shouldHave(sizeGreaterThan(0).because("Текущий шаг «Данные ТС» должен быть виден"))

                steps.forEach {
                    `$$`("[data-analytics-name='$it']")
                        .shouldHave(sizeGreaterThan(0).because("Шаг «$it» должен быть в мастере расчёта"))
                }
            } else {
                steps.forEach {
                    stepLabel(it)
                        .shouldBe(visible.because("Шаг «$it» должен отображаться в мастере расчёта"))
                }
            }
        } catch (e: Throwable) {
            fail(e, "Не показаны шаги калькулятора ОСАГО")
        }
        this
    }

    fun checkVehicleFormIsShown(): OsagoCalcPage = allureStep("Проверить форму «Параметры расчета»: поля номера авто") {
        try {
            anyPlateInput.shouldBe(visible.because("Поле номера авто должно быть видно"))

            // На мобильной раскладке заголовок «Параметры расчета» скрыт (hide-in-mobile) — достаточно наличия в DOM.
            if (Device.current == Device.MOBILE) {
                paramsHeading.shouldBe(exist.because("Заголовок «Параметры расчета» должен быть в DOM"))
            } else {
                paramsHeading.shouldBe(visible.because("Заголовок «Параметры расчета» должен быть виден"))
            }

            if (plateFullInput.exists()) {
                // Компактная раскладка: поля региона/страны нет — одно общее поле «A111AA | 111».
                Logger.info("Компактная форма номера (AUTO_NUMBER_FULL)")
            } else {
                plateNumberInput.shouldBe(visible.because("Поле номера авто должно быть видно"))

                plateRegionInput.shouldBe(visible.because("Поле региона должно быть видно"))

                plateCountryInput.shouldBe(visible.because("Поле страны должно быть видно"))
            }

            noRegistrationLabel.shouldBe(visible.because("Опция «Не поставлен на учет» должна быть видна"))

            anotherFormatLabel.shouldBe(visible.because("Опция «Номер другого формата» должна быть видна"))

            noRegistrationCheckbox.shouldBe(exist.because("Чекбокс «Не поставлен на учет» должен быть на странице"))

            anotherFormatCheckbox.shouldBe(exist.because("Чекбокс «Номер другого формата» должен быть на странице"))
        } catch (e: Throwable) {
            fail(e, "Форма данных об автомобиле показана не полностью")
        }
        this
    }

    fun enterPlate(vehicle: TestVehicle): OsagoCalcPage = allureStep("Ввести госномер ${vehicle.fullPlate}") {
        try {
            plateNumberInput
                .shouldBe(visible.because("Поле госномера должно быть видно"))
                .replaceValue(vehicle.plateNumber)

            // Маска поля может переставить символы при посимвольном вводе — тогда задаём значение через JS.
            if (plateNumberInput.value?.replace(" ", "") != vehicle.plateNumber) {
                Logger.info("Маска исказила номер («${plateNumberInput.value}»), задаём значение через JS")

                val p = vehicle.plateNumber

                setValueViaJs(plateNumberInput, "${p.take(1)} ${p.substring(1, 4)} ${p.drop(4)}")
            }

            plateRegionInput
                .shouldBe(visible.because("Поле региона госномера должно быть видно"))
                .replaceValue(vehicle.plateRegion)

            // Валидация поля срабатывает при потере фокуса — только после неё появляется «Найти».
            plateRegionInput.pressTab()

            check(plateNumberInput.value?.replace(" ", "") == vehicle.plateNumber) {
                "Номер в поле «${plateNumberInput.value}», ожидался ${vehicle.plateNumber}"
            }
        } catch (e: Throwable) {
            fail(e, "Не удалось ввести госномер автомобиля")
        }
        this
    }

    private fun setValueViaJs(element: SelenideElement, value: String) {
        executeJavaScript<Any>(
            "const s=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;" +
                "s.call(arguments[0],arguments[1]);" +
                "arguments[0].dispatchEvent(new Event('input',{bubbles:true}));" +
                "arguments[0].dispatchEvent(new Event('change',{bubbles:true}));arguments[0].blur();",
            element, value
        )
    }

    fun clickFindVehicle(): OsagoCalcPage = allureStep("Нажать «Найти» и дождаться поиска авто") {
        try {
            findButton
                .shouldBe(visible.because("Кнопка «Найти» появляется после ввода номера"), MAX_WAIT)
                .click()

            val startedAt = System.nanoTime()

            // Модалка может не успеть показаться — это не ошибка; важно, что она не висит дольше порога.
            val shown = try {
                searchModalText.shouldBe(visible, Duration.ofSeconds(5))
                true
            } catch (_: Throwable) {
                false
            }

            if (shown) {
                searchModalText.shouldNotBe(
                    visible.because("Поиск авто должен завершиться не позже чем через ${MAX_WAIT.seconds} с"),
                    MAX_WAIT
                )
            }
            Logger.info("Поиск авто занял ${Duration.ofNanos(System.nanoTime() - startedAt).toMillis()} мс")
        } catch (e: Throwable) {
            fail(e, "Не удалось найти автомобиль по госномеру")
        }
        this
    }

    /**
     * Если после поиска по номеру сайт просит ФИО страхователя («на основе ранее сделанных расчётов») —
     * вводит данные собственника из [vehicle] и нажимает «Продолжить». Телефон/SMS не вводим.
     */
    fun fillOwnerNameIfRequested(vehicle: TestVehicle): OsagoCalcPage =
        allureStep("Ввести ФИО страхователя, если сайт его запросил") {
            try {
                val asked = try {
                    ownerModalTitle.shouldBe(visible, Duration.ofSeconds(15))
                    true
                } catch (_: Throwable) {
                    false
                }

                if (asked) {
                    visibleField("lastName")
                        .shouldBe(visible.because("Поле фамилии страхователя должно быть видно"))
                        .replaceValue(vehicle.ownerLastName)

                    visibleField("firstName").replaceValue(vehicle.ownerFirstName)

                    visibleField("middleName").replaceValue(vehicle.ownerMiddleName)

                    ownerContinueButton
                        .shouldBe(visible.because("Кнопка «Продолжить» в окне ФИО должна быть видна"))
                        .click()

                    ownerModalTitle
                        .shouldNotBe(visible.because("Модалка ФИО должна закрыться после «Продолжить»"), MAX_WAIT)
                } else {
                    Logger.info("Сайт не запросил ФИО страхователя — пропускаем шаг")
                }
            } catch (e: Throwable) {
                fail(e, "Не удалось ввести ФИО страхователя")
            }
            this
        }

    fun checkVehicleIsAutofilled(vehicle: TestVehicle): OsagoCalcPage =
        allureStep("Проверить автозаполнение: ${vehicle.brand} ${vehicle.model} ${vehicle.manufactureYear}") {
            try {
                brandInput
                    .shouldBe(visible.because("Марка должна подставиться по госномеру"), MAX_WAIT)
                    .shouldHave(exactValue(vehicle.brand).because("Марка должна быть ${vehicle.brand}"))

                modelInput
                    .shouldHave(
                        exactValue(vehicle.model.uppercase())
                            .because("Модель должна быть ${vehicle.model}")
                    )

                yearInput
                    .shouldHave(
                        exactValue(vehicle.manufactureYear.toString())
                            .because("Год выпуска должен быть ${vehicle.manufactureYear}")
                    )

                categorySelect.selectedOption
                    .shouldHave(
                        text("${vehicle.category} - легковые")
                            .because("Категория ТС должна быть ${vehicle.category} - легковые")
                    )

                powerSelect.selectedOption
                    .shouldHave(
                        text("${vehicle.enginePowerHpRounded} л.с.")
                            .because("Мощность должна быть ${vehicle.enginePowerHpRounded} л.с.")
                    )
            } catch (e: Throwable) {
                fail(e, "Данные автомобиля подставились неверно")
            }
            this
        }

    fun clickNext(): OsagoCalcPage = allureStep("Нажать «Далее»") {
        try {
            // После автозаполнения сайт снова показывает лоадер «Проверяем данные» — кнопка недоступна, пока он висит.
            waitForLoaderToFinish(MAX_WAIT)

            // Подтверждено экспериментом: сразу после исчезновения лоадера форма ещё переинициализируется,
            // и «Далее» даёт «Не заполнено поле Модель/Марка» (вручную, с паузой, проходит).
            // TODO fragile: заменить паузу на явный признак готовности формы.
            com.codeborne.selenide.Selenide.sleep(3000)

            nextButton
                .shouldBe(
                    visible
                        .because("Кнопка «Далее» должна быть видна после завершения проверки данных"),
                    MAX_WAIT
                )
                .click()
        } catch (e: Throwable) {
            fail(e, "Не удалось нажать «Далее»")
        }
        this
    }

    fun checkDriversStepIsOpened(vehicle: TestVehicle): OsagoCalcPage =
        allureStep("Проверить, что открыт шаг «Водители»") {
            try {
                com.codeborne.selenide.Selenide.Wait()
                    .withMessage("Адрес страницы не перешёл на шаг «Водители»")
                    .until { url()?.contains(DRIVERS_STEP_URL_PART) == true }

                val carTitle = "${vehicle.brand} ${vehicle.model} ${vehicle.manufactureYear}"

                val carTitleUpper = "${vehicle.brand} ${vehicle.model.uppercase()} ${vehicle.manufactureYear}"

                `$x`("//h4[normalize-space()='$carTitleUpper']")
                    .shouldBe(visible.because("Заголовок шага с авто «$carTitle» должен быть виден"))
            } catch (e: Throwable) {
                fail(e, "Не открылся шаг «Водители»")
            }
            this
        }
}
