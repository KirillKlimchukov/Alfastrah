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
    -Damis.buildUrl=http://10.213.36.30:8080/job/AlfaSiteUI/42/ \
    -Damis.allureUrl=http://10.213.36.30:8080/job/AlfaSiteUI/42/allure/
```

Внешний адрес Jenkins берётся из параметра `JENKINS_BASE_URL` (`http://10.213.36.30:8080` по умолчанию),
а не из `env.BUILD_URL`: последний отдаёт внутреннее имя хоста (`http://jenkins/...`), которое снаружи
(Grafana, браузер) недоступно.

`exec-maven-plugin` объявлен в `pom.xml`; `mainClass` задан в конфигурации плагина,
так что достаточно `exec:java`. Результаты тестов читаются из `target/allure-results` модуля,
а сгенерированный отчёт (`allure-report`) — только чтобы дать ссылку на конкретный тест. Поэтому
шаг `Report to AMIS` должен идти после `Allure Reports`.

## Что отправляется

На каждую точку — отдельный `GET <endpoint>/write` (спецификация AMIS API 2.0: в GET-запросе одно измерение).
`it_service` = `alfasite_ui`, в InfluxDB данные ложатся в **`alfasite_ui_data`**.

**`value` — всегда только 0 (успех) или 1 (падение).** Всё остальное передаётся тегами.

```
GET <endpoint>/write?it_service=alfasite_ui&measurement=ui_test&source=jenkins-alfasiteui
    &time=2026-12-10T12:15:00&device=DESKTOP&env=PROD&feature=osago
    &test_class=ОСАГО: шаг «Водители»&test=<имя тест-метода>&scenario=<название теста>
    &result=true&value=0
```

(в реальном запросе значения URL-кодируются.)

| `measurement` | Точка | `value` |
|---|---|---|
| `ui_test` | на каждый тест-кейс (пропущенные не отправляются) | 0 — прошёл, 1 — упал |
| `ui_build` | одна на сборку, `test_class=Сборка целиком` | 0 — `SUCCESS` в Jenkins, 1 — иначе |

- `test_class` — `@DisplayName` класса, `test` — имя тест-метода (у параметризованного —
  `метод(Тип)[номер]`), `feature` — пакет после `journeys`.
- `scenario` — название теста из Allure, например «Футер: ссылка ведёт в калькулятор [1] KASKO».
- Только у упавшего теста:
  - `error` — первая строка ошибки без технических подробностей, не длиннее 200 символов;
  - `allure` — ссылка на этот тест в отчёте сборки (`…/allure/#testresult/<uid>`);
  - `video` — запись Selenoid.
- У точки неуспешной сборки тоже есть `allure` — ссылка на отчёт целиком.
- Перезапущенный тест даёт одну точку — по последней попытке.
- Ссылки на Allure живут, пока Jenkins хранит сборку (`buildDiscarder` в Jenkinsfile).
- `result` дублирует `value` булевым значением (параметр AMIS API).
- Длительности, счётчики тестов и `pass_rate` **не отправляются**: они попали бы в то же поле `value`
  и при усреднении смешались бы с 0/1. Длительности смотрим в Allure.
- Доля упавших прогонов в Grafana — `mean(value)`; «было ли падение в интервале» — `max(value)`.

### 3. Событие-аннотация при падении

При неуспешной сборке вызывается `GET /api/v1/write_events`:

- `type=incident`, `tags=jenkins,ui,<DEVICE>,alfasite_ui`;
- `title=FAILED AlfaSiteUI <DEVICE>`;
- `text` — ссылки на сборку Jenkins, Allure-отчёт и видео упавших тестов, число тестов и упавших.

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
| `amis.buildUrl` | `BUILD_URL` | пусто | ссылка на сборку в аннотации |
| `amis.allureUrl` | `AMIS_ALLURE_URL` | пусто | ссылка на Allure в аннотации |
| `amis.allureResultsDir` | `AMIS_ALLURE_RESULTS_DIR` | `<модуль>/target/allure-results` | результаты тестов |
| `amis.allureReportDir` | `AMIS_ALLURE_REPORT_DIR` | `allure-report` | сгенерированный отчёт, для `uid` тестов |
| `amis.videoUrl` | `AMIS_VIDEO_URL` | пусто | заменяет ссылки на видео в аннотации |
| `amis.dryRun` | `AMIS_DRY_RUN` | `false` | сформировать payload и не отправлять |

Payload всегда сохраняется в `target/amis-payload.txt` (по URL на строку) — удобно посмотреть, что уйдёт.

Для отладки: `-Damis.endpoint=.../api/v1/test` — запись в тестовую БД AMIS (хранит данные
1 неделю, аннотации при этом не отправляются). Ошибка отправки роняет `exec:java`, но шаг в
Jenkinsfile обёрнут в `try/catch` — сборка от этого не падает.

## HTTPS на amis-api.vesta.ru

Сервер отдаёт самоподписанный сертификат Kubernetes ingress
(`CN=Kubernetes Ingress Controller Fake Certificate`, issuer `ssl-untrust`), поэтому HTTPS
из JVM (и из браузера/curl) не проходит проверку. Пока AMIS не починит сертификат, используем
`http://amis-api.vesta.ru/api/v1`. Когда TLS починят — достаточно поменять схему в `AMIS_ENDPOINT`.

## Пороги

Регистрировать пороги не обязательно: `result` репортер передаёт сам. Если команде AMIS они нужны (например, для
алертов), порог для `ui_test` и `ui_build` — `0`: значение больше порога (1) означает падение.

## Grafana

- **Time series** «Прохождение тестов»: `mean("value")` по `measurement = 'ui_test'`, группировка по
  `test_class`, `device`.
- **Table** «Упавшие тесты»: `value = 1` — колонки `device`, `scenario`, `error`, `allure`, `video`.
  Строку сборки можно убрать условием `feature != 'build'`.
- **Annotations** — события из `write_events`.

Панели настраивает команда AMIS.

## Ограничения

- AMIS хранит только числа и тексты: **видео и скриншоты остаются в Allure/Selenoid**,
  в теги и аннотацию кладутся ссылки.
- Время — московское, ISO 8601 **без таймзоны** (репортер форматирует явно через `Europe/Moscow`).
- В тегах не должно быть build id/таймштампов (номер сборки есть только в тексте аннотации).
- Нельзя смешивать с прод-мониторингом `site_alfastrah*` — там свои пороги-тайминги по сценариям,
  прогоны автотестов их испортят.

## Чек-лист внедрения

1. Прогнать сборку с `AMIS_ENDPOINT=.../api/v1/test`, убедиться по логу, что точки пишутся.
2. Переключить `AMIS_ENDPOINT` на `.../api/v1`.
3. Запросить у AMIS дашборд/панели.

## Troubleshooting

| Симптом | Что проверить |
|---|---|
| `AMIS: endpoint не задан — отправка отключена` | параметр `AMIS_ENDPOINT` пустой |
| `AMIS: результаты Allure не найдены` | тесты упали до запуска или неверный `amis.allureResultsDir` |
| `AMIS: Allure-отчёт не найден` | неверный `amis.allureReportDir` или не отработал шаг `Allure Reports` |
| `SSLHandshakeException: PKIX path building failed` | используется `https`; замените на `http` (см. раздел про HTTPS) |
| `AMIS 400/422` в логе | неверные параметры/endpoint; смотрите `target/amis-payload.txt` |
| `AMIS: отчёт не отправлен — …` | сеть до `amis-api.vesta.ru` с агента, `curl`/прокси, `AMIS_ENDPOINT` |
| Точек нет, а ошибок нет | `AMIS_ENDPOINT` пустой или `-Damis.dryRun=true` |
