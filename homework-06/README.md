# Homework 06 — Swagger и HATEOAS

Продолжение Homework-04: REST API для управления пользователями дополнено интерактивной документацией OpenAPI / Swagger UI и гипермедиа-ссылками Spring HATEOAS. Бизнес-логика CRUD, валидация и работа с PostgreSQL сохранены.

## Возможности

- Создание, получение, обновление и удаление пользователей; автоматическая генерация ID и даты создания.
- Валидация данных, проверка уникальности email, централизованная обработка бизнес-ошибок.
- Документирование операций, параметров, DTO, HTTP-статусов и ограничений входных данных с помощью Springdoc OpenAPI.
- Интерактивное выполнение HTTP-запросов через Swagger UI.
- Формирование ответов в формате HAL с навигационными ссылками `_links` и коллекцией `_embedded.users`.
- Использование `EntityModel`, `CollectionModel`, `RepresentationModelAssembler` и `WebMvcLinkBuilder`.
- Формирование заголовка `Location` при создании пользователя на основе ссылки `self`.
- Разделение сервисного слоя на интерфейс `UserService` и реализацию `UserServiceImpl`; JavaDoc на русском языке.
- Модульное, MVC- и интеграционное тестирование, включая проверку HATEOAS и наличия OpenAPI-документации.

Дополнительные методы поиска по имени, возрасту, email и дате создания сохранены в сервисе и репозитории, но не опубликованы как отдельные REST endpoints.

## Технологии

- Java 21, Maven, Spring Boot 3.5.15, Spring MVC, Spring Data JPA
- Hibernate ORM, PostgreSQL 17
- Springdoc OpenAPI, Swagger UI, Spring HATEOAS, HAL, Jackson
- SLF4J, Logback
- JUnit Jupiter, Mockito, MockMvc, AssertJ, Testcontainers 2.0.5, JaCoCo 0.8.13

## Структура проекта

```text
src/
├── main/
│   ├── java/org/redfeather/
│   │   ├── Main.java
│   │   ├── assembler/UserModelAssembler.java
│   │   ├── config/OpenApiConfig.java
│   │   ├── controller/UserController.java
│   │   ├── dto/                         — DTO запросов, ответов и ошибок
│   │   ├── exception/                   — исключения и их обработчики
│   │   ├── mapper/UserMapper.java
│   │   ├── model/User.java
│   │   ├── repository/UserRepository.java
│   │   ├── service/
│   │   │   ├── UserService.java         — контракт сервиса
│   │   │   └── impl/UserServiceImpl.java
│   │   └── validation/UserValidator.java
│   └── resources/
│       ├── application.yml
│       └── logback.xml
└── test/java/org/redfeather/
    ├── controller/UserControllerTest.java
    ├── integration/UserIntegrationTest.java
    └── service/UserServiceTest.java
```

Контроллер принимает HTTP-запросы и делегирует бизнес-операции сервису. Сервис выполняет валидацию, управляет транзакциями и обращается к репозиторию. `UserMapper` преобразует сущность в DTO, а `UserModelAssembler` формирует гипермедиа-представления и ссылки на методы контроллера. `OpenApiConfig` задаёт общую информацию об API.

## Требования и настройка PostgreSQL

Необходимы JDK 21, Maven, Docker с поддержкой Linux-контейнеров (для локальной PostgreSQL и интеграционных тестов). При первой сборке требуется доступ к Maven-репозиториям и Docker Registry.

Все команды Maven выполняются из директории `homework-06`.

Пример запуска новой локальной базы в Docker (если порт 5432 свободен):

```bash
docker run --name homework-06-postgres -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=user_service -p 127.0.0.1:5432:5432 -v homework-06-pgdata:/var/lib/postgresql/data -d postgres:17
```

Можно использовать уже существующую PostgreSQL с подходящей конфигурацией. Для ранее созданного контейнера `homework-06-postgres` достаточно `docker start homework-06-postgres`. Переменные инициализации PostgreSQL применяются при первом запуске с пустым томом.

Параметры подключения в `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/user_service
    username: postgres
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: update
```

Перед запуском необходимо задать пароль через переменную окружения `DB_PASSWORD`.

PowerShell:

```powershell
$env:DB_PASSWORD = "postgres"
```

Bash:

```bash
export DB_PASSWORD=postgres
```

Пароль `postgres` приведён только для локальной демонстрационной базы. Реальные пароли не следует хранить в Git. В IntelliJ IDEA переменная задаётся через Run → Edit Configurations → Environment variables. Если порт занят, измените внешний порт и JDBC URL. Hibernate создаёт или обновляет таблицу `users` при запуске.

## Запуск приложения

```bash
mvn spring-boot:run
```

Также можно запустить `Main.main()` в IntelliJ IDEA. Сборка и запуск исполняемого JAR:

```bash
mvn clean verify
java -jar target/homework-06-1.0-SNAPSHOT.jar
```

Для `verify` необходим запущенный Docker. Для запуска приложения необходимы локальная БД и `DB_PASSWORD`.

## Swagger / OpenAPI

| Ресурс | URL |
| --- | --- |
| Swagger UI | [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) |
| OpenAPI JSON | [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs) |
| OpenAPI YAML | [http://localhost:8080/v3/api-docs.yaml](http://localhost:8080/v3/api-docs.yaml) |

В Swagger UI доступны описания пяти операций, параметры запросов, схемы DTO и HTTP-статусы. Кнопки **Try it out → Execute** позволяют отправить реальный запрос к приложению.

## REST API

| Метод | Endpoint | Операция | Успех | Бизнес-ошибки |
| --- | --- | --- | --- | --- |
| GET | `/api/users` | Получить всех пользователей | 200 | — |
| GET | `/api/users/{id}` | Получить пользователя по ID | 200 | 400, 404 |
| POST | `/api/users` | Создать пользователя | 201 | 400, 409 |
| PUT | `/api/users/{id}` | Обновить пользователя | 200 | 400, 404, 409 |
| DELETE | `/api/users/{id}` | Удалить пользователя | 204 | 400, 404 |

### Создание пользователя

```http
POST http://localhost:8080/api/users
Content-Type: application/json
Accept: application/hal+json

{
  "name": "Alex",
  "email": "alex@example.com",
  "age": 30
}
```

Пример ответа: `201 Created`, `Content-Type: application/hal+json`, `Location: http://localhost:8080/api/users/1`.

```json
{
  "id": 1,
  "name": "Alex",
  "email": "alex@example.com",
  "age": 30,
  "createdAt": "2026-12-09T15:30:00",
  "_links": {
    "self": {"href": "http://localhost:8080/api/users/1"},
    "users": {"href": "http://localhost:8080/api/users"},
    "update": {"href": "http://localhost:8080/api/users/1"},
    "delete": {"href": "http://localhost:8080/api/users/1"}
  }
}
```

ID и дата создания генерируются автоматически. При обновлении ID и `createdAt` сохраняются. При удалении возвращается `204 No Content` без тела.

### Получение коллекции

`GET /api/users` возвращает HAL-представление. Пример непустой коллекции:

```json
{
  "_embedded": {
    "users": [
      {
        "id": 1,
        "name": "Alex",
        "email": "alex@example.com",
        "age": 30,
        "createdAt": "2026-12-09T15:30:00",
        "_links": {
          "self": {"href": "http://localhost:8080/api/users/1"},
          "users": {"href": "http://localhost:8080/api/users"},
          "update": {"href": "http://localhost:8080/api/users/1"},
          "delete": {"href": "http://localhost:8080/api/users/1"}
        }
      }
    ]
  },
  "_links": {
    "self": {"href": "http://localhost:8080/api/users"},
    "create": {"href": "http://localhost:8080/api/users"}
  }
}
```

### Гипермедиа-ссылки

| Представление | Отношение | Назначение | HTTP-метод |
| --- | --- | --- | --- |
| Пользователь | `self` | Текущий пользователь | GET |
| Пользователь | `users` | Коллекция пользователей | GET |
| Пользователь | `update` | Обновление пользователя | PUT |
| Пользователь | `delete` | Удаление пользователя | DELETE |
| Коллекция | `self` | Текущая коллекция | GET |
| Коллекция | `create` | Создание пользователя | POST |

HAL-ссылки содержат адрес и отношение, но сами по себе не задают HTTP-метод или тело запроса. Эти сведения описаны в OpenAPI.

Примеры запросов находятся в `requests.http`. В IntelliJ IDEA HTTP Client сначала выполните создание пользователя: сценарий сохраняет фактические ID, email и ссылку `self` в глобальные переменные. Затем выполните получение, обновление, проверку дубликата и удаление. Проверку дубликата выполняйте до удаления.

### Валидация и обработка ошибок

- Имя и email обязательны, не могут быть пустыми или состоять только из пробелов; максимальная длина — 256.
- Email должен соответствовать шаблону приложения и быть уникальным.
- Возраст — обязательное целое неотрицательное число; ID — положительное целое число.

| Статус | Причина |
| --- | --- |
| 400 Bad Request | Некорректные данные или числовой ID |
| 404 Not Found | Пользователь не найден |
| 409 Conflict | Email уже используется |

Пример ответа на бизнес-ошибку:

```json
{
  "status": 409,
  "message": "Email already exists"
}
```

Ответы бизнес-ошибок имеют поля `status` и `message`; формат содержимого зависит от согласования форматов HTTP. Для запроса с `Accept: application/hal+json` ответ 404 также был получен с таким Content-Type.

## Тестирование

| Класс | Назначение | Сценариев |
| --- | --- | ---: |
| `UserServiceTest` | Модульные тесты бизнес-логики и валидации с Mockito | 48 |
| `UserControllerTest` | MockMvc, реальный сервис, ассемблер и подменённый репозиторий; статусы, данные и HAL-ссылки | 15 |
| `UserIntegrationTest` | Полный Spring-контекст, PostgreSQL, CRUD, ограничения БД, HAL и наличие OpenAPI-документации | 12 |
| **Всего** | | **75** |

Интеграционные тесты используют отдельный контейнер `postgres:17` и динамические параметры подключения. Основная база не используется. Перед каждым интеграционным тестом таблица очищается.

```bash
mvn clean test
mvn test -Dtest=UserServiceTest
mvn test -Dtest=UserControllerTest
mvn test -Dtest=UserIntegrationTest
```

Для первых двух классов PostgreSQL и Docker не нужны. Для интеграционных тестов Docker должен быть запущен. Отчёты Surefire: `target/surefire-reports/`.

## Покрытие кода

```bash
mvn clean verify
```

HTML-отчёт JaCoCo: `target/site/jacoco/index.html`.

Результаты контрольной сборки от 9 декабря 2026 года: 75 тестовых сценариев, 0 failures, 0 errors, 0 skipped.

| Метрика | Покрыто | Покрытие |
| --- | ---: | ---: |
| Инструкции | 631 / 649 | 97% |
| Ветвления | 40 / 40 | 100% |
| Строки | 184 / 187 | 98,4% |
| Методы | 49 / 51 | 96,1% |

Покрытие инструкций пакетов сервиса, контроллера, ассемблера, валидации, конфигурации, DTO, маппера и обработки исключений — 100%. Актуальные результаты могут измениться после последующих правок.

## Логирование

Logback выводит сообщения в консоль и `logs/user-service.log`. Настроена ежедневная ротация и хранение архивов в течение 7 периодов. Логи, локальные секреты и результаты сборки не должны попадать в Git.
