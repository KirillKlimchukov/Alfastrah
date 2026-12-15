# Уведомления о падениях в Mattermost

> **Сейчас выключено.** Стадия `Notify Mattermost` запускается только при параметре сборки `NOTIFY_MATTERMOST=true`
> (по умолчанию `false`). Код и настройка сохранены на будущее; результаты идут только в AMIS/Grafana.

После прогона Jenkins (стадия `Notify Mattermost`) отправляет в канал одно сообщение на неуспешную сборку:
число упавших, ссылки на сборку и Allure-отчёт, а по каждому упавшему тесту (не больше 10) — название,
первую строку ошибки, видео и отчёт по тесту. При успешной сборке сообщений нет.

Реализация — [`MattermostNotifier.kt`](../src/main/kotlin/ru/alfastrah/test/reporting/MattermostNotifier.kt).

## Настройка (один раз)

1. В <https://mattermost.alfastrah.ru> создать канал, например `ui-tests-alerts`.
2. Меню продукта → **Integrations → Incoming Webhooks → Add Incoming Webhook**: выбрать этот канал,
   включить «Lock to this channel», скопировать URL.
   Если пункта нет, webhook'и отключены или нет прав — нужен администратор Mattermost.
3. В Jenkins: **Manage Jenkins → Credentials → Add** — тип `Secret text`, ID `mattermost-ui-webhook`,
   значение — URL webhook'а.

URL webhook'а — секрет (по нему можно писать в канал без авторизации): не коммитить и не пересылать в чатах.

## Проверка без Jenkins

После локального прогона тестов:

```bash
# только сформировать сообщение в target/mattermost-payload.json
mvn exec:java -Dexec.mainClass=ru.alfastrah.test.reporting.MattermostNotifier -Dmattermost.dryRun=true
```

Для реальной отправки задать переменную окружения `MATTERMOST_WEBHOOK_URL` и убрать `dryRun`.

## Конфигурация

System property, иначе переменная окружения.

| Свойство | Env | По умолчанию |
|---|---|---|
| `mattermost.webhookUrl` | `MATTERMOST_WEBHOOK_URL` | пусто — отправка отключена |
| `mattermost.device` | `MATTERMOST_DEVICE` | `test.device` → `DESKTOP` |
| `mattermost.buildResult` | `MATTERMOST_BUILD_RESULT` | пусто — сообщение только при упавших тестах |
| `mattermost.buildUrl` | `BUILD_URL` | пусто |
| `mattermost.allureUrl` | `MATTERMOST_ALLURE_URL` | пусто |
| `mattermost.allureResultsDir` | `MATTERMOST_ALLURE_RESULTS_DIR` | `target/allure-results` |
| `mattermost.allureReportDir` | `MATTERMOST_ALLURE_REPORT_DIR` | `allure-report` |
| `mattermost.dryRun` | `MATTERMOST_DRY_RUN` | `false` |

## Доступность ссылок

- Ссылки на сборку и Allure живут, пока Jenkins хранит сборку (`buildDiscarder` в Jenkinsfile).
- Видео лежит в Selenoid (`10.213.36.30`) и открывается только из корпоративной сети или через VPN.
