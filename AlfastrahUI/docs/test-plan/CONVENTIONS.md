# Конвенции реализации — page objects и тесты

> Рецепт, которому следует весь фреймворк. Читать перед реализацией любого page object или теста.
> Эталоны в коде: `pages/MainPage.kt` (page object), `pages/BasePage.kt` (базовый класс),
> `common/CommonTestScenarios.kt` (общие шаги), `test/journeys/MainPageTest.kt` (тест).

## Где что лежит

- **Framework-код (page objects, диалоги, компоненты, helpers) → `src/main`**, пакет `ru.alfastrah.test.*`.
  Путь пакета обязан совпадать с путём каталога.
- **`@Test`-классы → `src/test`**, пакет `ru.alfastrah.test.journeys.<domain>` (домен = продукт/клиентский путь:
  `osago`, `kasko`, `travel`, `mortgage`, ...).
- Каталоги: страницы — `.../pages/`, модальные окна — `.../pages/dialog/`, встроенные блоки/виджеты —
  `.../pages/panel/`, переиспользуемые компоненты (шапка, футер, мобильное меню, форма расчёта) — `.../pages/component/`.

## Незыблемые правила

1. **Fluent POM** — каждый публичный метод возвращает `this` (или следующий page object).
2. **`checkThePageIsLoaded()`** у каждой страницы: проверяет ключевые элементы через
   `.shouldBe(visible.because("<причина по-русски>"))`. Тесты зовут его перед взаимодействием.
3. **Каждое действие — `allureStep` + `try/catch` + `fail`**:
   ```kotlin
   fun someAction(): XxxPage = allureStep("Описание шага") {
       try {
           // ...
       } catch (e: Throwable) {
           fail(e, "Что пошло не так: ${e.message}")
       }
       this
   }
   ```
4. **Локаторы — по скиллу `selenide-locators`**: смысл элемента, а не вёрстка. Порядок: `data-testid` →
   роль/`aria-label` → подписи и плейсхолдеры → видимый текст (`normalize-space()`) → стабильные атрибуты →
   структура от стабильного якоря. **Запрещено:** классы стилей, `data-v-*`, автогенерируемые id, индексы,
   абсолютные XPath. Локаторы — приватные поля page object'а; параметризованные — отдельными функциями класса.
   Если якорь слабый — комментарий `// TODO fragile: ...` и рекомендация разработчикам сайта.
5. **Регистрация в `TestContext`** как `by lazy { ... }`.
6. **Логирование — только `logger/Logger.kt`.**
7. **Никакого мутабельного глобального состояния** — тесты идут конкурентно.
8. **Адаптивность.** Один page object обслуживает все устройства (`testData.device`). Различия раскладки
   (бургер-меню на MOBILE, свёрнутые блоки) инкапсулировать внутри page object'а/компонента (ветка по
   `testData.device.isMobileLayout`), а не размножать тесты. Тест клиентского пути пишется один и
   запускается с `-Dtest.device=...`.
9. **Без необратимых действий.** Расчёт — да; оформление заявки, оплата, отправка реальных ПД — нет.

## Шаблон page object

```kotlin
package ru.alfastrah.test.pages

import com.codeborne.selenide.Condition.enabled
import com.codeborne.selenide.Condition.visible
import com.codeborne.selenide.Selenide.`$x`
import ru.alfastrah.test.extentions.allureStep
import ru.alfastrah.test.extentions.fail

class XxxPage : BasePage<XxxPage>("Xxx") {

    // ===== Локаторы (по смыслу элемента) =====
    private val heading = `$x`("//h1[normalize-space()='Xxx']")
    private val calculateButton = `$x`("//button[normalize-space()='Рассчитать']")

    fun checkThePageIsLoaded(): XxxPage = allureStep("Проверить, что страница «Xxx» загружена") {
        try {
            heading.shouldBe(visible.because("Заголовок страницы «Xxx» должен быть виден"))
        } catch (e: Throwable) {
            fail(e, "Xxx page is not fully loaded: ${e.message}")
        }
        this
    }

    fun clickCalculate(): XxxPage = allureStep("Нажать «Рассчитать»") {
        try {
            calculateButton.shouldBe(visible).shouldBe(enabled).click()
        } catch (e: Throwable) {
            fail(e, "Failed to click calculate: ${e.message}")
        }
        this
    }
}
```

Регистрация: `val xxxPage: XxxPage by lazy { XxxPage() }` (или `XxxPage(testData)`, если нужны данные теста).

## Шаблон теста (`src/test`)

```kotlin
package ru.alfastrah.test.journeys.<domain>

@Epic("Клиентские пути")
@Feature("<Продукт>")
@DisplayName("<человекочитаемое имя>")
class XxxJourneyTest : SuiteBase() {

    @Test
    @Story("<ID — Story>")
    @DisplayName("<человекочитаемое имя>")
    @Description("""<пошаговое описание сценария>""")
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Kirill Klimchukov")
    @Tags(Tag("<domain>"), Tag("journey"))
    fun xxxJourneyTest() {
        openMainPage(testContext)

        allureStep("Переходим к расчёту «Xxx»") {
            // ...
        }
    }
}
```

Теги: `smoke` — страница/расчёт доступны; `journey` — сквозной клиентский путь; `<domain>` — продукт.
Запуск по устройству: `./gradlew test -Dtest.device=MOBILE`.

## Правила для тестовых данных

- Тестовые значения — в `TestData` (data class'ы с префиксом `AT_` в текстовых полях), без хардкода в тестах.
- Никаких реальных персональных данных клиентов.
