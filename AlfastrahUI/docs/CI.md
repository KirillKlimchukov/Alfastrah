# Запуск AlfaSiteUI в Jenkins

Модуль `AlfaSiteUI` — UI-мониторинг клиентских путей сайта `https://www.alfastrah.ru` (Selenide + JUnit 5 + Allure).
В CI он запускается **одним прогоном на выбранном устройстве** (`DEVICE`, по умолчанию `DESKTOP`)
против Selenoid. Нужны другие устройства — запустите сборку с другим `DEVICE`.

Пайплайн лежит в [`../Jenkinsfile`](../Jenkinsfile) и написан скриптовым стилем (`node { … }`).

## Что делает pipeline

1. `Preparation`: checkout репозитория `ms-tests`, получение `tool 'Maven'` и `tool 'JDK 21'`.
2. `Run Tests`:

   ```
   mvn -B -ntp clean test -f AlfaSiteUI \
       -Dtest.device=<DEVICE> \
       -Dtest.isRemote=true \
       -Dtest.selenoidHost=http://10.213.36.30:4444/wd/hub/ \
       -Dtest.env=PROD
   ```

3. `Test Results` (в `finally`, т.е. всегда): публикация surefire XML в Jenkins (JUnit) и архивирование логов.
4. `Allure Reports` (в `finally`): сборка Allure-отчёта.
5. `Report to AMIS` (в `finally`): отправка агрегата по сборке и по каждому тесту в AMIS API
   через `mvn exec:java` (Kotlin, `AmisReporter`) + аннотация при падении. См. [AMIS.md](AMIS.md).
   Ошибка отправки сборку не роняет.
6. `Notify Mattermost` (в `finally`): сообщение в канал при неуспешной сборке. **Выключена по умолчанию** — включается
   параметром `NOTIFY_MATTERMOST`. Пока результаты идут только в AMIS/Grafana. См. [MATTERMOST.md](MATTERMOST.md).

## Что нужно на том же хосте, где стоит Jenkins

| Что | Зачем |
|-----|-------|
| **Инструменты `Maven` и `JDK 21`** в Manage Jenkins → Tools | пайплайн берёт их через `tool 'Maven'` и `tool 'JDK 21'` |
| **Allure Commandline 3** | построение отчёта (`allureVersion: '3'`) + Allure Jenkins Plugin |
| **`~/.m2/settings.xml`** | корпоративный Nexus/зеркала — без него не скачаются зависимости |
| Сеть до `https://www.alfastrah.ru` | собственно тесты |
| Сеть до Selenoid (`10.213.36.30:4444` по умолчанию) | браузеры в remote-режиме |
| Свободные сессии Selenoid | 1 прогон × 4 потока JUnit = до **4** одновременных сессий |

Агент дефолтный (`node { }` без лейбла) — отдельных лейблов/нод не требуется.

Рекомендуется держать **remote-режим** (`IS_REMOTE=true`). Локальный запуск (`IS_REMOTE=false`)
требует установленного Chrome и скачивания chromedriver через WebDriverManager — в закрытом контуре
это обычно недоступно.

## Настройка job в Jenkins

1. **New Item → Pipeline** (или Multibranch Pipeline).
2. **Pipeline → Definition**: `Pipeline script from SCM`.
3. **SCM**: `git`, URL `git@gitlab.alfastrah.ru:mservices-adt/ms-tests.git`, нужные credentials,
   ветка (например `*/master`).
4. **Script Path**: `AlfaSiteUI/Jenkinsfile`.
5. В **Manage Jenkins → Tools** должны быть инструменты с именами `Maven` и `JDK 21`
   (Job настраивать не нужно — их получает пайплайн через `tool`).
6. Сохранить, запустить **Build with Parameters** (`DEVICE` по умолчанию — `DESKTOP`).
   Параметры объявлены в самом `Jenkinsfile` через `properties(...)`, отдельно в job их задавать не нужно.

Если в Jenkins включён Multibranch Pipeline, достаточно добавить `Jenkinsfile` в ветку — job подхватится
автоматически (Script Path указывается в настройках multibranch-проекта).

## Параметры запуска

| Параметр | По умолчанию | Назначение |
|----------|--------------|-----------|
| `DEVICE` | `DESKTOP` | устройство эмуляции: `DESKTOP`, `TABLET`, `MOBILE` |
| `IS_REMOTE` | `true` | Selenoid / локальный браузер |
| `SELENOID_HOST` | `http://10.213.36.30:4444/wd/hub/` | адрес грида |
| `JENKINS_BASE_URL` | `http://10.213.36.30:8080` | внешний адрес Jenkins для ссылок в AMIS (пусто — брать `env.BUILD_URL`) |
| `TEST_FILTER` | пусто | `-Dtest=…`: класс или `Class#method` |
| `EXTRA_MVN_ARGS` | пусто | доп. аргументы Maven |
| `AMIS_ENDPOINT` | `http://amis-api.vesta.ru/api/v1` | база AMIS API для отправки результатов; пусто — не отправлять |

Остальное зафиксировано: контур всегда `PROD`, ретраи выключены, Allure собирается всегда.

## Отчёты и артефакты

- **Allure-отчёт** — ссылка `Allure Report` в сайдбаре сборки (требуется Allure Jenkins Plugin,
  поддерживающий Allure 3, и установленный Allure Commandline 3). Собирается на каждой сборке.
- **Артефакты сборки**:
  - `AlfaSiteUI/target/log/**` — логи автотестов (по файлу на тест);
  - surefire XML публикуется в Jenkins шагом `junit` (вкладка `Test Result`);
  - «сырые» результаты Allure — внутри Allure-отчёта.
- Видео Selenoid не скачивается, а прикладывается к Allure как ссылка на `<selenoid>/video/<session>.mp4`.

## Запуск через API

```bash
# поставить сборку в очередь
curl -u "$JENKINS_USER:$JENKINS_TOKEN" -X POST \
  "https://<jenkins>/job/AlfaSiteUI/buildWithParameters?DEVICE=MOBILE&IS_REMOTE=true"

# дождаться и забрать консоль
curl -u "$JENKINS_USER:$JENKINS_TOKEN" "https://<jenkins>/job/AlfaSiteUI/lastBuild/consoleText"
```

`$JENKINS_USER` / `$JENKINS_TOKEN` — логин и API-токен (Manage Jenkins → Users → Configure → API Token).
Для job'а удобно включить параметр `TOKEN` в настройках (Build Triggers → Trigger builds remotely).

## Troubleshooting

| Симптом | Что проверить |
|---------|---------------|
| `403` / антибот на сайте | заголовок куратора `x-clientwaytesting: selenoid` (по умолчанию в `pom.xml`), доступ хоста в интернет |
| Долгие таймауты `window.load` | `EXTRA_MVN_ARGS=-Dtest.blockHosts=ad.adriver.ru,...` для диагностики |
| Selenoid 429 / нет свободных сессий | уменьшить `junit.jupiter.execution.parallel.config.fixed.parallelism` в `src/test/resources/junit-platform.properties` |
| `No such DSL method 'allure'` | не установлен Allure Jenkins Plugin; сборка при этом не падает — результаты остаются в Allure-артефактах |
| Отчёт пустой | адаптер Allure 3 требует CLI Allure 3: в `allure` step указан `allureVersion: '3'` |
| `Could not resolve dependencies` | нет `~/.m2/settings.xml` с корпоративными репозиториями |
| `Tool type "Maven"/"JDK 21" not found` | добавьте инструменты с такими именами в Manage Jenkins → Tools |
| Пустая страница/нулевой размер окна на MOBILE | эмуляция задаётся в `enums/Device.kt`; проверьте `-Dtest.device=MOBILE` |
