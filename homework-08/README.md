# Домашняя работа №7 — Spring Cloud

## Описание

Микросервисное приложение на Java 21 и Spring Boot 3.5.15, расширяющее функциональность предыдущих домашних работ.

Проект реализует четыре паттерна микросервисной архитектуры с использованием Spring Cloud:

- **API Gateway** — единая точка входа и маршрутизация запросов.
- **Service Discovery** — регистрация и обнаружение сервисов через Netflix Eureka.
- **Circuit Breaker** — обработка отказов с помощью Resilience4j.
- **External Configuration** — централизованное управление настройками через Spring Cloud Config Server.

Дополнительно сохранены REST API, Swagger/OpenAPI, HATEOAS, PostgreSQL и асинхронный обмен событиями через Apache Kafka.

## Технологии

- Java 21
- Spring Boot 3.5.15
- Spring Cloud 2025.0.3
- Spring Cloud Gateway (WebFlux)
- Netflix Eureka
- Spring Cloud Config Server
- Resilience4j
- Spring Data JPA / Hibernate
- PostgreSQL 17
- Apache Kafka
- Spring HATEOAS / Springdoc OpenAPI
- Docker Compose
- JUnit 5, Mockito, Testcontainers, JaCoCo
- Maven

## Структура проекта

```text
homework-07/
├── api-gateway/           # Маршрутизация и Circuit Breaker
├── eureka-server/         # Service Discovery
├── config-server/         # Централизованная конфигурация
├── config-repo/           # Внешние YAML-конфигурации
├── user-service/          # REST API и управление пользователями
├── notification-service/  # Обработка Kafka-событий и отправка писем
├── compose.yaml           # PostgreSQL, Kafka, Mailpit
├── .env.example           # Пример переменных окружения
└── README.md
```

## Архитектура

```text
                  Client
                     |
                     v
              API Gateway :8082
               | Circuit Breaker
               | Eureka Discovery
                     |
                     v
              User Service :8080
                     |
               PostgreSQL :5434
                     |
              Kafka :9093
                     |
                     v
           Notification Service :8081
                     |
               SMTP :1026
                     |
               Mailpit :8026

Eureka Server :8761 — регистрация сервисов
Config Server :8888 — централизованная конфигурация
```

### API Gateway

API Gateway принимает запросы по `/api/users` и `/api/users/**` и перенаправляет их в `USER-SERVICE`.

Маршрутизация осуществляется через `lb://USER-SERVICE` с использованием Eureka и Spring Cloud LoadBalancer.

Для корректного формирования HATEOAS-ссылок используется фильтр `PreserveHostHeader`.

### Service Discovery

Eureka Server позволяет микросервисам автоматически регистрироваться и обнаруживать друг друга.

В реестре регистрируются:

- `USER-SERVICE`
- `NOTIFICATION-SERVICE`
- `API-GATEWAY`

Веб-интерфейс: `http://localhost:8761`

### Circuit Breaker

Для маршрута User Service реализован Circuit Breaker на базе Resilience4j.

Используются состояния:

- `CLOSED` — запросы проходят к микросервису.
- `OPEN` — вызовы блокируются, используется fallback.
- `HALF_OPEN` — выполняются пробные запросы.

При недоступности User Service Gateway возвращает HTTP `503` с JSON-сообщением:

```json
{
  "service": "user-service",
  "message": "User Service is temporarily unavailable"
}
```

Переходы между состояниями записываются в журнал API Gateway.

### External Configuration

Spring Cloud Config Server работает с файловым backend (`native`).

Конфигурации расположены в каталоге `config-repo`:

- `user-service.yml`
- `notification-service.yml`
- `api-gateway.yml`

Настройки загружаются при запуске приложений с помощью `spring.config.import`.

Пароль PostgreSQL передаётся через переменную окружения и не хранится в Git.

## Запуск проекта

### Требования

- JDK 21
- Maven
- Docker Engine / Docker Desktop
- PowerShell

Все команды выполняются из корневой директории репозитория `Intensive`.

### 1. Подготовка окружения

Создать файл `homework-07/.env` по образцу `.env.example` и указать пароль PostgreSQL:

```dotenv
DB_PASSWORD=your_password
```

Запустить инфраструктуру:

```powershell
docker compose --env-file homework-07/.env -f homework-07/compose.yaml up -d
```

### 2. Запуск Config Server

В отдельном терминале PowerShell:

```powershell
$env:CONFIG_REPO_PATH = (
    Resolve-Path .\homework-07\config-repo
).Path.Replace('\', '/')

mvn -f homework-07/config-server/pom.xml spring-boot:run
```

Config Server: `http://localhost:8888`

Пример запроса конфигурации:

```text
http://localhost:8888/user-service/default
```

### 3. Запуск Eureka Server

```powershell
mvn -f homework-07/eureka-server/pom.xml spring-boot:run
```

Eureka Dashboard: `http://localhost:8761`

### 4. Запуск User Service

Перед запуском передать пароль БД в переменную окружения `DB_PASSWORD`.

```powershell
mvn -f homework-07/user-service/pom.xml spring-boot:run
```

User Service: `http://localhost:8080`

Swagger UI: `http://localhost:8080/swagger-ui/index.html`

### 5. Запуск Notification Service

```powershell
mvn -f homework-07/notification-service/pom.xml spring-boot:run
```

Notification Service: `http://localhost:8081`

### 6. Запуск API Gateway

```powershell
mvn -f homework-07/api-gateway/pom.xml spring-boot:run
```

Единая точка входа:

```text
http://localhost:8082/api/users
```

## Проверка работы

### REST API через Gateway

Получение пользователей:

```powershell
curl.exe -i http://localhost:8082/api/users
```

Создание пользователя:

```powershell
$body = @{
    name  = "Test User"
    email = "test@example.com"
    age   = 25
} | ConvertTo-Json

Invoke-RestMethod `
    -Uri "http://localhost:8082/api/users" `
    -Method Post `
    -ContentType "application/json" `
    -Body $body
```

### Kafka и уведомления

При создании или удалении пользователя User Service публикует событие `CREATED` или `DELETED` в Kafka после успешной фиксации транзакции.

Notification Service обрабатывает событие и отправляет электронное письмо через SMTP.

Отправленные письма можно просмотреть в Mailpit:

`http://localhost:8026`

### Проверка Circuit Breaker

1. Убедиться, что запрос через Gateway возвращает `200 OK`.
2. Остановить User Service.
3. Повторить запрос через Gateway.
4. Проверить fallback-ответ со статусом `503`.
5. Запустить User Service повторно.
6. Убедиться, что Gateway снова возвращает `200 OK`.

Переходы состояний `CLOSED`, `OPEN` и `HALF_OPEN` можно наблюдать в логах Gateway.

## Тестирование

Для проверки основных микросервисов используются JUnit 5, Mockito и Testcontainers.

**User Service:**

```powershell
mvn -f homework-07/user-service/pom.xml clean verify
```

**Notification Service:**

```powershell
mvn -f homework-07/notification-service/pom.xml clean verify
```

Результаты проверки:

| Модуль | Тесты | Результат |
|---|---:|---|
| User Service | 75 | Успешно |
| Notification Service | 13 | Успешно |
| **Всего** | **88** | **0 ошибок** |

Модули Eureka Server, API Gateway и Config Server успешно собираются Maven и проверены запуском в локальном окружении.

## Результат

Реализованы и практически проверены четыре паттерна Spring Cloud: API Gateway, Service Discovery, Circuit Breaker и External Configuration.

Проверена полная цепочка взаимодействия: HTTP-запрос через Gateway, создание пользователя в PostgreSQL, публикация Kafka-события, его обработка Notification Service и доставка уведомления в Mailpit.