# Лабораторная работа №6. План хранения данных в H2

Документ описывает первоначальную схему `PUBLIC` и JDBC-реализацию. Текущая версия использует схему `WUMP` с JPA и Flyway. [Текущая документация](../../docs/README.md#локальная-база-данных)

## Сущности и связи

| Таблица | Атрибуты | Назначение |
| --- | --- | --- |
| `app_users` | `login` — первичный ключ, `password_salt` — 16 байт, `password_hash` — 32 байта | Хранит логин, соль и SHA-256 от соли и пароля. Начальные значения перенесены из прежней версии приложения. |
| `resources` | `resource_path` — первичный ключ, `parent_path` — внешний ключ на `resources.resource_path`, `volume_limit` — целое число от нуля | Хранит иерархию и лимит каждого ресурса. У корня `parent_path` равен `NULL`. Ограничение проверяет, что `parent_path` совпадает с путём без последнего сегмента. |
| `resource_grants` | `login` и `resource_path` — внешние ключи, `action_name` — `read`, `write` или `execute` | Связывает пользователя с правом на ресурс. Составной первичный ключ из всех трёх полей исключает повтор одного и того же права. |

Пользователь может иметь несколько прав. На один ресурс могут быть выданы права разным пользователям. Ресурс имеет до одного родителя и любое число детей. Грант действует на указанный ресурс и его потомков по полным сегментам пути. Лимит всегда берётся у запрошенного ресурса.

```mermaid
erDiagram
    APP_USERS ||--o{ RESOURCE_GRANTS : receives
    RESOURCES ||--o{ RESOURCE_GRANTS : defines_scope
    RESOURCES |o..o{ RESOURCES : has_children

    APP_USERS {
        varchar login PK
        varbinary password_salt
        varbinary password_hash
    }
    RESOURCES {
        varchar resource_path PK
        varchar parent_path FK
        integer volume_limit
    }
    RESOURCE_GRANTS {
        varchar login PK, FK
        varchar resource_path PK, FK
        varchar action_name PK
    }
```

## Драйвер и инициализация

1. H2 JDBC `2.5.252` объявлен в [`pom.xml`](../../pom.xml). Maven включает драйвер в `target/app.jar` и копирует его в `target/h2.jar` для SQL-скриптов. Приложение использует файловую H2 в режиме embedded. [Режимы подключения H2](https://h2database.com/html/features.html#connection_modes) · [Релиз H2 2.5.252](https://github.com/h2database/h2database/releases/tag/version-2.5.252)
2. Прежний скрипт инициализации вызывал H2 `RunScript`. Исходный SQL доступен как [фикстура миграции](../../src/test/resources/legacy-h2.sql). Сначала создавались таблицы, затем добавлялись отсутствующие начальные записи. Ресурсы вставлялись в порядке от родителей к детям. [H2 RunScript](https://www.h2database.com/javadoc/org/h2/tools/RunScript.html)
3. Файл базы по умолчанию находится в `data/wump.mv.db` в корне Maven-проекта или рядом с отдельно размещённым JAR. Для временных баз используется `WUMP_DB_PATH`. Обычный запуск открывает файл с `IFEXISTS=TRUE`, а создание базы выполняет скрипт инициализации. [Открытие существующей базы](https://h2database.com/html/features.html#database_only_if_exists)

## Компоненты программы

| Слой | Компоненты и обязанности |
| --- | --- |
| `wump.domain` | [`ResourcePath`](../../src/main/kotlin/wump/domain/ResourcePath.kt) и [`Action`](../../src/main/kotlin/wump/domain/Action.kt) определяют формат пути, наследование и набор действий. |
| `wump.application` | [`AccessControl`](../../src/main/kotlin/wump/application/AccessControl.kt) проверяет учётные данные, входные значения, права и объём в прежней последовательности. [`AccountRepository`, `ResourceCatalog` и `PasswordVerifier`](../../src/main/kotlin/wump/application/AccessData.kt) задают необходимые этому сценарию операции. |
| `wump.infrastructure` | `H2Database` открывал `java.sql.Connection`. `JdbcAccessData` читал записи через `PreparedStatement`, а `Sha256PasswordVerifier` сравнивал вычисленный хэш с сохранённым. |
| `wump.cli` | `AccessCommand` разбирал флаги, вызывал сервис, закрывал JDBC-соединение и преобразовывал результат в код процесса. Справка обрабатывалась до открытия базы. |

Ошибка открытия файла БД даёт `9`. Ошибка подготовки или выполнения запроса, чтения результата либо закрытия JDBC-ресурса после открытия соединения даёт `10`. Запросы завершаются кодом без текста, а справка печатается с кодом `1`.

## Проверка

`./scripts/run-unit-tests.sh` проверяет бизнес-правила с тестовыми реализациями хранилищ. `./scripts/test.sh` создаёт временные файловые базы, проверяет прежние коды, ошибки `9` и `10` и считывает изменённый SQL-запросом лимит после повторной инициализации.
