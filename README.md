# Alfastrah

Автотесты клиентских путей и доступности расчётов продуктов сайта alfastrah.ru.

- `AlfastrahUI/` — Gradle-проект UI-тестов (Kotlin, Selenide, JUnit 5, Allure). Подробности — `AlfastrahUI/CLAUDE.md`.
- `.claude/` — настройки и скиллы Claude Code (`commit`, `selenide-locators`, `selenide-locator-audit`).

Запуск: `cd AlfastrahUI && ./gradlew test -Dtest.device=DESKTOP|TABLET|MOBILE`
