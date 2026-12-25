# Homework-05 — Микросервисная архитектура и Apache Kafka

Домашняя работа выполнена в рамках курса-интенсива **«Разработчик Java»**.

## Описание проекта

Приложение состоит из двух независимых микросервисов, взаимодействующих посредством Apache Kafka.

- **user-service** — REST API для управления пользователями с хранением данных в PostgreSQL.
- **notification-service** — микросервис отправки электронных уведомлений при создании и удалении пользователей, а также по прямому HTTP-запросу.

## Реализованный функционал

### User Service

- CRUD-операции над пользователями.
- Поиск пользователей по различным параметрам.
- Валидация входных данных.
- Публикация событий CREATED и DELETED в Apache Kafka.
- Публикация событий после успешного завершения транзакции PostgreSQL посредством ApplicationEventPublisher и @TransactionalEventListener.
- Асинхронная публикация сообщений с использованием KafkaTemplate.
- Логирование операций и результатов публикации.

### Notification Service

- Получение событий из Kafka посредством @KafkaListener.
- Десериализация JSON-сообщений.
- Отправка электронных писем через SMTP.
- Формирование уведомлений в зависимости от типа операции.
- Отдельный REST API для отправки уведомлений.
- Валидация входных запросов.
- Логирование операций.

## Архитектура

```text
HTTP Request
     |
     v
User Service -----> PostgreSQL
     |
     | AFTER_COMMIT
     v
Apache Kafka
     |
     v
Notification Service <----- HTTP Request
     |
     v
SMTP / Mailpit
```

Для публикации сообщений используется топик `user-events` с тремя партициями и фактором репликации 1.

В качестве ключа Kafka используется идентификатор пользователя.

## Стек технологий

- Java 21
- Maven
- Spring Boot
- Spring Web
- Spring Data JPA
- Spring Kafka
- Spring Mail
- Jakarta Bean Validation
- Hibernate
- PostgreSQL
- Apache Kafka
- Docker Compose
- Mailpit
- JUnit 5
- Mockito
- Testcontainers
- GreenMail
- Awaitility
- JaCoCo (user-service)
- SLF4J

## Структура проекта

```text
homework-05/
├── user-service/
│   ├── src/
│   ├── pom.xml
│   └── requests.http
├── notification-service/
│   ├── src/
│   ├── pom.xml
│   └── requests.http
├── compose.yaml
├── .env.example
├── .gitignore
└── README.md
```

## Запуск приложения

### 1. Требования

- JDK 21
- Maven
- Docker
- Docker Compose

### 2. Настройка переменных окружения

Создать файл `.env` в корневой директории homework-05 на основе `.env.example`.

Указать пароль PostgreSQL:

```properties
DB_PASSWORD=your_password
```

### 3. Запуск инфраструктуры

Из директории homework-05 выполнить:

```bash
docker compose up -d
```

### 4. Запуск микросервисов

Перед запуском user-service необходимо установить переменную окружения DB_PASSWORD со значением, указанным в файле .env.

Запустить оба Spring Boot приложения через IntelliJ IDEA либо Maven.

User Service:

```bash
cd user-service
mvn spring-boot:run
```

Notification Service — в отдельном терминале:

```bash
cd notification-service
mvn spring-boot:run
```

### 5. Адреса сервисов

| Сервис | Адрес |
|---|---|
| User Service | localhost:8080 |
| Notification Service | localhost:8081 |
| PostgreSQL | localhost:5433 |
| Apache Kafka | localhost:9092 |
| Mailpit SMTP | localhost:1025 |
| Mailpit Web UI | http://localhost:8025 |

Mailpit используется в качестве локального тестового SMTP-сервера. Письма не отправляются реальным получателям.

## REST API

### Создание пользователя

```http
POST http://localhost:8080/api/users
Content-Type: application/json

{
  "name": "Alex",
  "email": "alex@example.com",
  "age": 30
}
```

После успешного создания пользователя публикуется событие CREATED.

### Удаление пользователя

```http
DELETE http://localhost:8080/api/users/1
```

После успешного удаления пользователя публикуется событие DELETED.

### Прямая отправка уведомления

```http
POST http://localhost:8081/api/notifications
Content-Type: application/json

{
  "email": "alex@example.com",
  "operation": "CREATED"
}
```

Поддерживаемые операции: CREATED, DELETED.

Коды ответа:

- 204 No Content — уведомление успешно отправлено SMTP-серверу.
- 400 Bad Request — некорректные входные данные.
- 5xx — внутренняя ошибка или ошибка отправки письма.

Дополнительные примеры запросов находятся в файлах requests.http соответствующих микросервисов.

## Формат события Kafka

```json
{
  "userId": 1,
  "operation": "CREATED",
  "email": "alex@example.com"
}
```

## Тестирование

### User Service

- Модульные тесты бизнес-логики.
- Тестирование REST Controller.
- Интеграционные тесты с PostgreSQL Testcontainers.
- Проверка публикации событий создания и удаления пользователей.
- Проверка отсутствия публикации при ошибках.
- Проверка отсутствия отправки события при rollback транзакции.

### Notification Service

Реализовано 12 интеграционных тестов с использованием Kafka Testcontainers, GreenMail и Awaitility.

Проверяются:

- Отправка уведомлений CREATED и DELETED через REST API.
- Отправка уведомлений CREATED и DELETED через Kafka.
- Адрес получателя, тема и содержимое письма.
- Отклонение некорректных запросов.
- Отсутствие отправки писем при ошибках валидации.

Для выполнения тестов необходимо запустить Docker. Предварительный запуск инфраструктуры через Docker Compose не требуется.

Из директории соответствующего микросервиса выполнить:

```bash
mvn clean test
```

## Особенности реализации

Публикация событий выполняется после успешного завершения транзакции PostgreSQL. Это предотвращает отправку событий при rollback транзакции.

Transactional Outbox в рамках данной домашней работы не реализован. Поэтому при сбое между фиксацией транзакции и публикацией сообщения возможна потеря события.

При повторной обработке сообщения Kafka возможна повторная отправка электронного письма.

## Остановка инфраструктуры

```bash
docker compose down
```