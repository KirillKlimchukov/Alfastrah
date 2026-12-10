# Отправка результатов в AMIS API (Grafana)

Jenkins-джоба `AlfaSiteUI` запускается по расписанию (раз в 15 минут) и прогоняет UI-тесты
на выбранном `DEVICE` против прода. Кроме JUnit/Allure-отчётов она отправляет результаты в
[AMIS API](https://amis-api.vesta.ru/docs), откуда они видны в Grafana: графики прогонов,
таблица упавших тестов, аннотации-инциденты со ссылками на сборку и видеозапись в Allure.

Реализация — Kotlin: [`AmisReporter.kt`](../src/main/kotlin/ru/alfastrah/test/reporting/AmisReporter.kt).
Запуск — шаг `Report to AMIS` в [`../Jenkinsfile`](../Jenkinsfile):

```bash
mvn -B -ntp -f AlfaSiteUI exec:java \
    -Damis.endpoint=http://amis-api.vesta.ru/api/v1 \
    -Damis.device=DESKTOP \
    -Damis.buildResult=SUCCESS \
    -Damis.durationSec=612.4 \
    -Damis.buildUrl=http://jenkins/job/AlfaSiteUI/42/ \
    -Damis.allureUrl=http://jenkins/job/AlfaSiteUI/42/allure/
```

`exec-maven-plugin` и Jackson объявлены в `pom.xml`; `mainClass` задан в конфигурации плагина,
так что достаточно `exec:java`. Отчёты читаются из `target/surefire-reports` модуля.

## Что отправляется

`it_service` = `alfasite_ui`. В InfluxDB измерения лягут в measurement **`alfasite_ui_data`**
(по правилу AMIS `{it_service}_data`). `source` = `jenkins-alfasiteui`.

### 1. Агрегат по сборке

```json
{
  "it_service": "alfasite_ui",
  "source": "jenkins-alfasiteui",
  "time": "2026-12-09T12:15:00",
  "measurements": {
    "build_failed": 1,
    "tests_total": 48,
    "tests_passed": 46,
    "tests_failed": 2,
    "tests_skipped": 0,
    "pass_rate": 95.8,
    "duration_sec": 612.4
  },
  "tags": { "device": "DESKTOP", "env": "PROD", "result": false }
}
```

- `build_failed` — 1, если сборка закончилась не `SUCCESS` (берётся из Jenkins, включая падение
  до запуска тестов).
- `pass_rate` — `passed / (passed + failed)` в процентах (пропущенные не занижают показатель).
- `duration_sec` — длительность сборки по Jenkins.

### 2. Точка на каждый тест-кейс

```json
{
  "it_service": "alfasite_ui",
  "source": "jenkins-alfasiteui",
  "time": "2026-12-09T12:15:00",
  "measurements": { "passed": 0, "duration_sec": 34.2 },
  "tags": {
    "device": "DESKTOP",
    "env": "PROD",
    "result": false,
    "feature": "osago",
    "test_class": "ru.alfastrah.test.journeys.osago.OsagoCalcJourneyTest",
    "test": "calcPriceFlow"
  }
}
```

`feature` — первый сегмент пакета после `journeys` (продуктовый домен), `result=false` —
стандартный тег AMIS «неуспешное измерение». Пропущенные (`skipped`) тесты точку не создают —
они попадают только в `tests_skipped` агрегата.

### 3. Событие-аннотация при падении

При `build_failed = 1` вызывается `GET /api/v1/write_events`:

- `type=incident`, `tags=jenkins,ui,<DEVICE>,alfasite_ui`;
- `title=FAILED AlfaSiteUI <DEVICE>`;
- `text` — ссылки на сборку Jenkins и Allure-отчёт, число тестов и упавших.

Аннотация рисуется вертикальной линией на графиках Grafana.

## Конфигурация

Всё — system properties `-Damis.*`; если свойство не задано, берётся одноимённая переменная
окружения, иначе значение по умолчанию.

| Свойство | Env | По умолчанию | Назначение |
|---|---|---|---|
| `amis.endpoint` | `AMIS_ENDPOINT` | пусто | база AMIS API; **пусто — отправка отключена** |
| `amis.itService` | `AMIS_IT_SERVICE` | `alfasite_ui` | ИТ-сервис в AMIS |
| `amis.source` | `AMIS_SOURCE` | `jenkins-alfasiteui` | источник измерений |
| `amis.device` | `AMIS_DEVICE` | `test.device` → `DESKTOP` | тег `device` |
| `amis.env` | `AMIS_ENV` | `PROD` | тег `env` |
| `amis.buildResult` | `AMIS_BUILD_RESULT` | по результатам тестов | статус сборки Jenkins |
| `amis.durationSec` | `AMIS_DURATION_SEC` | сумма длительностей тестов | `duration_sec` агрегата |
| `amis.buildUrl` | `BUILD_URL` | пусто | ссылка на сборку в аннотации |
| `amis.allureUrl` | `AMIS_ALLURE_URL` | пусто | ссылка на Allure в аннотации |
| `amis.reportsDir` | `AMIS_REPORTS_DIR` | `<модуль>/target/surefire-reports` | каталог surefire-отчётов |
| `amis.dryRun` | `AMIS_DRY_RUN` | `false` | сформировать payload и не отправлять |

Payload всегда сохраняется в `target/amis-payload.json` — удобно посмотреть, что уйдёт.

Для отладки: `-Damis.endpoint=.../api/v1/test` — запись в тестовую БД AMIS (хранит данные
1 неделю, аннотации при этом не отправляются). Ошибка отправки роняет `exec:java`, но шаг в
Jenkinsfile обёрнут в `try/catch` — сборка от этого не падает.

## HTTPS на amis-api.vesta.ru

Сервер отдаёт самоподписанный сертификат Kubernetes ingress
(`CN=Kubernetes Ingress Controller Fake Certificate`, issuer `ssl-untrust`), поэтому HTTPS
из JVM (и из браузера/curl) не проходит проверку. Пока AMIS не починит сертификат, используем
`http://amis-api.vesta.ru/api/v1`. Когда TLS починят — достаточно поменять схему в `AMIS_ENDPOINT`.

## Пороги (настраиваются один раз)

AMIS помечает измерение `result=false`, если значение **больше** порога. Поэтому пороги
ставятся на «плохие» метрики:

```bash
curl -X POST 'http://amis-api.vesta.ru/api/v1/write_thresholds' \
  -H 'Content-Type: application/json' \
  -d '{"it_service":"alfasite_ui","thresholds":{"build_failed":0,"tests_failed":0}}'
```

⚠️ `"tests_failed": null` удалит один порог, `"thresholds": null` — **все** пороги сервиса.
Регистрацию `it_service` в реестре AMIS и сам дашборд делает команда AMIS (запись через
`/write` работает и без регистрации, а пороги/реестр — нет).

## Grafana

- **Time series** «Падения сборок»: `_measurement == "alfasite_ui_data"`, `_field == "tests_failed"`,
  split by `device`.
- **Stat** «Последний pass rate»: `_field == "pass_rate"`, `last()`.
- **Table** «Упавшие тесты»: `_field == "passed"`, `filter(r.result == "false")`, `last()` —
  колонки `feature`, `test_class`, `test`, `device`.
- **Annotations** — события из `write_events`.

Flux-пример:

```flux
from(bucket: "<amis-bucket>")
  |> range(start: v.timeRangeStart, stop: v.timeRangeStop)
  |> filter(fn: (r) => r._measurement == "alfasite_ui_data" and r._field == "tests_failed")
  |> aggregateWindow(every: v.windowPeriod, fn: last, createEmpty: false)
```

Имя бакета уточняется у команды AMIS.

## Ограничения

- AMIS хранит только числа и текст событий: **видео и скриншоты остаются в Allure/Selenoid**,
  в аннотацию кладётся ссылка на отчёт.
- Время — московское, ISO 8601 **без таймзоны** (репортер форматирует явно через `Europe/Moscow`).
- В тегах не должно быть build id/таймштампов (номер сборки есть только в тексте аннотации).
- Нельзя смешивать с прод-мониторингом `site_alfastrah*` — там свои пороги-тайминги по сценариям,
  прогоны автотестов их испортят.

## Чек-лист внедрения

1. Прогнать сборку с `AMIS_ENDPOINT=.../api/v1/test`, убедиться по логу, что точки пишутся.
2. Переключить `AMIS_ENDPOINT` на `.../api/v1`.
3. Зарегистрировать пороги `build_failed=0`, `tests_failed=0`.
4. Запросить у AMIS дашборд/панели (Flux выше).

## Troubleshooting

| Симптом | Что проверить |
|---|---|
| `AMIS: endpoint не задан — отправка отключена` | параметр `AMIS_ENDPOINT` пустой |
| `AMIS: каталог surefire-отчётов не найден` | тесты не писали отчёты (упали до запуска) или неверный `amis.reportsDir` |
| `SSLHandshakeException: PKIX path building failed` | используется `https`; замените на `http` (см. раздел про HTTPS) |
| `AMIS 400/422` в логе | неверный payload/endpoint; смотрите `target/amis-payload.json` |
| `AMIS: отчёт не отправлен — …` | сеть до `amis-api.vesta.ru` с агента, `curl`/прокси, `AMIS_ENDPOINT` |
| Точек нет, а ошибок нет | `AMIS_ENDPOINT` пустой или `-Damis.dryRun=true` |
