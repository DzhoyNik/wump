# Лабораторная работа №2. План интеграции SonarCloud

## Что анализировать

SonarQube Cloud (SonarCloud) будет анализировать Kotlin-код из `src/`. В GitHub Actions сканер запускается после сборки и проверок CLI. Для подготовки приложения используются `scripts/build.sh` и `scripts/test.sh`, а для анализа — SonarScanner CLI через официальный GitHub Action. [SonarScanner CLI](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/scanners/sonarscanner-cli) · [SonarQube Scan Action](https://github.com/SonarSource/sonarqube-scan-action)

## Порядок подключения

1. **Импортировать репозиторий.** Войти в SonarQube Cloud через GitHub и импортировать `DzhoyNik/wump`. При установке GitHub App выбрать этот репозиторий. Записать выданные сервисом `sonar.organization` и `sonar.projectKey` и сверить основную ветку проекта с `main`. [Начало работы с GitHub](https://docs.sonarsource.com/sonarqube-cloud/getting-started/github)
2. **Выбрать анализ в CI.** В настройках метода анализа проекта выключить Automatic Analysis, если он включился после импорта, и выбрать GitHub Actions. Проверить, поддерживает ли план организации анализ PR с целевой веткой `main`. [Способы анализа](https://docs.sonarsource.com/sonarqube-cloud/getting-started/github#analysis-methods) · [Планы подписки](https://docs.sonarsource.com/sonarqube-cloud/administering-sonarcloud/managing-subscription/subscription-plans)
3. **Настроить токен.** Создать для анализа токен с разрешением Execute Analysis для проекта. Положить его в секрет репозитория `SONAR_TOKEN` через GitHub Settings → Secrets and variables → Actions. Передавать секрет в окружение шага сканирования. [Настройка SonarQube Scan Action для Cloud](https://github.com/SonarSource/sonarqube-scan-action#for-sonarqube-cloud)
4. **Задать область анализа.** При внедрении создать `sonar-project.properties` в корне `wump` и заменить значения ключей на данные импортированного проекта. `sonar.sources=src` ограничивает анализ исходным кодом, а путь к библиотекам передаётся отдельно после сборки. [Настройка SonarScanner CLI](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/scanners/sonarscanner-cli) · [Параметры Kotlin](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/languages/kotlin)

   ```properties
   sonar.organization=<ключ организации>
   sonar.projectKey=<ключ проекта>
   sonar.sources=src
   sonar.sourceEncoding=UTF-8
   ```

5. **Добавить workflow.** При внедрении создать `.github/workflows/sonar.yml`. Запускать его на `push` в `main` и `pull_request` в `main`. В `actions/checkout` установить `fetch-depth: 0`. Подготовить JDK и зафиксированную версию `kotlinc`, поддерживаемую анализатором Kotlin. В окружении runner проверить `java`, `jar`, `kotlinc`, `curl` и `sha256sum`. [Пример GitHub Actions](https://github.com/SonarSource/sonarqube-scan-action#for-sonarqube-cloud) · [Поддерживаемые версии Kotlin](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/languages/kotlin#supported-versions)
6. **Собрать, протестировать, просканировать.** Последовательно выполнить `./scripts/build.sh`, `./scripts/test.sh` и `SonarSource/sonarqube-scan-action` с закреплённой версией. Для `sonar.java.libraries` передать `out/deps/kotlinx-cli-jvm-0.3.6.jar` и JAR-файлы Kotlin runtime из используемого дистрибутива `kotlinc`. Проверить наличие этих файлов на runner перед сканированием. `scripts/test.sh` даёт результат проверок CLI, а измерение покрытия JVM потребует отдельного отчёта, например JaCoCo. [Зависимости Kotlin](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/languages/kotlin#kotlin-analysis-and-bytecode) · [Отчёты покрытия](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/test-coverage/overview)
7. **Сверить результат в сервисах.** После первого прохода `main` проверить успешную обработку задачи и наличие `Main.kt` и `AccessControl.kt` в дереве исходников. Затем проверить в PR с изменением Kotlin-кода, что статус Quality Gate относится к нужному коммиту и на панели SonarQube Cloud виден отчёт по этому PR. После успешной проверки решить, делать ли Quality Gate обязательным для слияния. [Отчёты анализа и Quality Gate в GitHub](https://docs.sonarsource.com/sonarqube-cloud/managing-your-projects/administering-your-projects/devops-platform-integration/github)

## Что проверить при ошибке

| Симптом | Проверка |
| --- | --- |
| Ошибка авторизации | Проверить наличие `SONAR_TOKEN` у шага CI, разрешение Execute Analysis и совпадение ключей импортированного проекта. |
| Сканер не находит исходники или библиотеки | Проверить, что рабочая папка — корень репозитория, `src/` существует и `scripts/build.sh` подготовил JAR зависимостей. |
| Анализ PR отсутствует | Проверить связь проекта с репозиторием, целевую ветку `main`, условия запуска workflow и доступность анализа PR на выбранном плане. |
