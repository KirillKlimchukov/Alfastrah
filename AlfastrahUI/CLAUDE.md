# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Selenium/Selenide UI-автотесты клиентских путей сайта страховой компании АльфаСтрахование (`https://www.alfastrah.ru`).
Kotlin + JUnit 5 + Allure. Тесты управляют настоящим браузером против живого сайта — здесь только тестовая
автоматизация, кода приложения нет.

Задача проекта: исследовать клиентские пути и проверять доступность самых важных расчётов продуктов
с разных «устройств» (DESKTOP / TABLET / MOBILE).

## Commands

Gradle wrapper (Gradle 9.6, JVM toolchain 25, Kotlin 2.4). Запуск из каталога `AlfastrahUI`.

```bash
./gradlew test                                   # все тесты, локальный браузер, DESKTOP
./gradlew test -Dtest.device=MOBILE              # то же с эмуляцией телефона
./gradlew test --tests "*.MainPageTest"          # один класс
```

- Параметры прогона — **JVM system properties** (`-Dtest.xxx=...` в командной строке gradle), а не `-P`.
  `build.gradle.kts` пробрасывает их в тестовую JVM:
  - `test.isRemote=true` — удалённый Selenoid (адрес в `-Dtest.selenoidHost=http://host:4444/wd/hub/`); по умолчанию локально.
  - `test.device=DESKTOP|TABLET|MOBILE` — «устройство» (размер окна + эмуляция Chrome), см. `enums/Device.kt`.
  - `test.env=PROD` — контур (см. `enums/Environment.kt`).
- `-PmaxRetries=N` — повторы упавших тестов (настоящий Gradle project property, по умолчанию `0`).
- Тесты идут **конкурентно** (`@Execution(CONCURRENT)` на `SuiteBase`); общий конфиг Selenide глобален —
  не добавлять мутабельное глобальное состояние.
- Allure-результаты — `build/allure-results/`, логи — `build/log/`. Отчёт: `allure serve build/allure-results`.

## Important gotchas

- **Framework-код живёт в `src/main`, не в `src/test`.** Page objects, `SuiteBase`, `TestData`, `TestContext`,
  инициализаторы и extensions — в `src/main/kotlin/ru/alfastrah/test/...`; в `src/test` — только `@Test`-классы.
- **Allure `@Step`/`@Attachment` требуют AspectJ weaver agent** — он подключён в `build.gradle.kts` к задаче `test`.
- **JDK 25 → bytecode major 69.** ASM-агенты/плагины (`aspectjweaver`, `test-retry`) должны быть достаточно новыми
  (`aspectjweaver` ≥ 1.9.25.1, `test-retry` ≥ 1.6.4); при повышении toolchain сначала обновить их.
- **Пакет совпадает с путём каталога** (`ru.alfastrah.test.*`).
- Сайт публичный и живой: тесты **не должны оформлять реальные заявки/покупки/платежи** и не должны отправлять
  персональные данные. Расчёт (калькулятор) — да, оформление — нет, если иное явно не согласовано.
- Сайт может показывать баннеры cookies/региона/чат-виджет и антибот-защиту — учитывать в общих шагах
  (`common/CommonTestScenarios.kt`), а не в каждом тесте.

## Architecture

Классический Page Object Model с fluent-API (методы возвращают `this`/следующую страницу).

- **`SuiteBase`** — базовый класс тестов. `@BeforeEach` настраивает Selenide через `SelenideInitializer`,
  `@AfterEach` закрывает драйвер, прикладывает видео Selenoid (remote) и лог теста в Allure.
- **`TestData`** — единый источник конфигурации и данных прогона (браузер, remote, устройство, baseUrl, random).
- **`TestContext`** — ленивый реестр page objects: `testContext.<page>`.
- **`SelenideInitializer`** — цепочка `setSelenideLoggers().configureSelenide(testInfo).setupWebDriverManager()`.
- **`Browser`** / **`Device`** / **`Environment`** (enums) — браузер и capabilities / устройство / контур.
- **`pages/`** — по классу на страницу, наследуют `BasePage<SELF>`; `pages/dialog/`, `pages/panel/`,
  `pages/component/` — по мере появления (модалки, встроенные блоки, переиспользуемые компоненты).
- **`common/CommonTestScenarios.kt`** — общие шаги (`openMainPage(testContext)` и т.п.); переиспользовать.
- Тесты клиентских путей — `src/test/kotlin/ru/alfastrah/test/journeys/` (по пакету на домен/продукт).

### Конвенции

**Перед реализацией любого page object или теста прочитать `docs/test-plan/CONVENTIONS.md`** — это поддерживаемый
рецепт с шаблонами; он приоритетнее краткого списка ниже.

## Локаторы
- Любые локаторы ($, $$, By, page object) пишем по скиллу `selenide-locators`.
- Запрещено: классы стилей (Tailwind/Bootstrap), data-v-*, автогенерированные id, индексы и абсолютные XPath.
- Новые локаторы объявляем полями в page object, не в тестах.
- Аудит всех локаторов проекта — скилл `selenide-locator-audit`.

Незыблемые правила:

- Каждое действие page object возвращает `this` (или следующий page object).
- Каждое публичное действие обёрнуто в `allureStep("...") { try { ... } catch (e: Throwable) { fail(e, "...") }; this }`
  (`extentions/Extentions.kt`): `fail` прикладывает скриншот и перебрасывает `AssertionError`.
- У каждой страницы есть `checkThePageIsLoaded()` с `.shouldBe(visible.because("<причина по-русски>"))`.
- Новый page object регистрируется в `TestContext` как `by lazy { ... }`.
- Логирование — через `logger/Logger.kt`, не `println`.

## Коммиты

Скилл `commit` (`.claude/skills/commit`). Сообщения на русском; **никогда не добавлять** `Co-Authored-By` /
`Claude-Session` в коммиты этого репозитория.
