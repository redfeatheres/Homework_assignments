# Домашняя работа №8 — Docker Compose

## Описание

Микросервисное приложение на Java 21 и Spring Boot 3.5.15, расширяющее домашнюю работу №7.

Цель работы — контейнеризация всей микросервисной системы, организация сетевого взаимодействия между сервисами и запуск приложения с помощью Docker Compose.

В контейнерах разворачиваются:

- User Service — REST API для управления пользователями.
- Notification Service — обработка Kafka-событий и отправка электронных писем.
- API Gateway — единая точка входа, маршрутизация и Circuit Breaker.
- Eureka Server — регистрация и обнаружение сервисов.
- Config Server — централизованное управление конфигурацией.
- PostgreSQL — хранение данных пользователей.
- Apache Kafka — асинхронный обмен событиями.
- Mailpit — отправка тестовых писем через SMTP и просмотр уведомлений.

Сохранена функциональность предыдущих домашних работ: REST API, Swagger/OpenAPI, HATEOAS, Kafka и паттерны Spring Cloud.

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
- Apache Kafka 3.8.0 (KRaft)
- Spring HATEOAS / Springdoc OpenAPI
- Mailpit
- Docker / Docker Compose
- JUnit 5, Mockito, Testcontainers, JaCoCo
- Maven

## Структура проекта

```text
homework-08/
├── api-gateway/           # Маршрутизация и Circuit Breaker
├── eureka-server/         # Service Discovery
├── config-server/         # Централизованная конфигурация
├── config-repo/           # Внешние YAML-конфигурации
├── user-service/          # REST API и управление пользователями
├── notification-service/  # Обработка Kafka-событий и отправка писем
├── docker-compose.yml     # Конфигурация всей микросервисной системы
├── .env.example           # Пример переменных окружения
├── .gitignore
└── README.md
```

Каждый из пяти Java-модулей содержит собственный `Dockerfile` для сборки Docker-образа приложения.

## Архитектура

```text
Client
  |
  v
API Gateway :8082
  |  Circuit Breaker / Eureka Discovery
  v
User Service :8080
  |
  +--> PostgreSQL :5432
  |
  +--> Kafka :19092
          |
          v
       Notification Service :8081
          |
          v
       Mailpit :1025 (SMTP)

Eureka Server :8761 — регистрация сервисов
Config Server :8888 — централизованная конфигурация
```

На схеме указаны внутренние порты контейнеров.

### Docker-образы

Для Java-приложений используется многоэтапная сборка (Multi-stage Build):

1. На первом этапе Maven и JDK 21 используются для загрузки зависимостей и сборки JAR-файла.
2. На втором этапе собранный JAR-файл копируется в образ с JRE 21.

В итоговый образ не попадают исходный код, Maven и компилятор Java. Для запуска системы не требуется устанавливать Java и Maven на хостовую машину.

Тесты при сборке Docker-образов пропускаются с помощью `-DskipTests`, поскольку интеграционным тестам Testcontainers требуется доступ к Docker. Тестирование запускается отдельно.

### Сетевое взаимодействие

Docker Compose автоматически создаёт общую bridge-сеть. Контейнеры взаимодействуют через внутренний DNS Docker, используя имена сервисов вместо IP-адресов и `localhost`.

Примеры внутренних адресов:

- PostgreSQL: `jdbc:postgresql://postgres:5432/user_service`
- Kafka: `kafka:19092`
- SMTP: `mailpit:1025`
- Eureka: `http://eureka-server:8761/eureka/`
- Config Server: `http://config-server:8888`

Kafka использует отдельные listeners для внутренних и внешних подключений. Eureka обеспечивает регистрацию и обнаружение Spring Cloud-сервисов, а Docker DNS — сетевое разрешение имён контейнеров.

### Порты сервисов

| Сервис | Порт контейнера | Порт хоста |
|---|---:|---:|
| API Gateway | 8082 | 8082 |
| User Service | 8080 | 8080 |
| Notification Service | 8081 | 8081 |
| Eureka Server | 8761 | 8761 |
| Config Server | 8888 | 8888 |
| PostgreSQL | 5432 | 5434 |
| Kafka (внешний listener) | 9092 | 9093 |
| Mailpit (SMTP) | 1025 | 1026 |
| Mailpit (Web UI) | 8025 | 8026 |

Порты публикуются на интерфейсе `127.0.0.1` хостовой машины.

### Хранение данных

Для сохранения данных используются именованные тома Docker:

- `postgres-data` — данные PostgreSQL.
- `kafka-data` — данные Kafka.

Конфигурационные файлы Config Server подключаются через bind mount каталога `config-repo` в режиме read-only.

### External Configuration

Spring Cloud Config Server работает с файловым backend (`native`).

Для запуска в Docker используется профиль `docker`. Конфигурационные файлы:

- `api-gateway.yml` — маршрутизация и Circuit Breaker.
- `user-service.yml` — базовые настройки User Service.
- `notification-service.yml` — базовые настройки Notification Service.
- `application-docker.yml` — общие настройки Eureka в контейнерной среде.
- `user-service-docker.yml` — внутренние адреса PostgreSQL и Kafka.
- `notification-service-docker.yml` — внутренние адреса Kafka и SMTP.

Адрес Config Server передаётся клиентам через переменную окружения `CONFIG_SERVER_IMPORT`.

Пароль PostgreSQL передаётся через переменную окружения `DB_PASSWORD`. Файл `.env` исключён из Git.

### Порядок запуска

Для управления зависимостями используются `depends_on` и проверки работоспособности (healthcheck).

PostgreSQL, Kafka, Mailpit, Config Server и Eureka Server проверяются на готовность. Зависимые сервисы запускаются после выполнения соответствующих условий готовности.

## Запуск проекта

### Требования

- Docker Engine с Docker Compose / Docker Desktop.
- PowerShell для выполнения приведённых команд.

Все команды далее выполняются из директории `homework-08`.

### 1. Подготовка окружения

Из корневой директории репозитория:

```powershell
cd .\homework-08
Copy-Item .env.example .env
```

Указать пароль PostgreSQL в файле `.env`:

```dotenv
DB_PASSWORD=your_password
```

### 2. Сборка и запуск системы

Проверить конфигурацию Docker Compose:

```powershell
docker compose config --quiet
```

Собрать образы и запустить все сервисы:

```powershell
docker compose up --build -d
```

Проверить состояние контейнеров:

```powershell
docker compose ps -a
```

Просмотр логов:

```powershell
docker compose logs -f
```

Просмотр логов отдельного сервиса:

```powershell
docker compose logs -f user-service
```

### 3. Доступ к приложению

- REST API через Gateway: <http://localhost:8082/api/users>
- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- Eureka Dashboard: <http://localhost:8761>
- Config Server: <http://localhost:8888/user-service/docker>
- Mailpit: <http://localhost:8026>

### 4. Остановка системы

Остановить и удалить контейнеры и сеть проекта с сохранением именованных томов:

```powershell
docker compose down
```

Для полного сброса системы вместе с именованными томами:

```powershell
docker compose down -v
```

**Внимание:** команда с флагом `-v` удаляет данные PostgreSQL и Kafka, хранящиеся в томах проекта.

## Проверка работы

### Service Discovery и External Configuration

В Eureka Dashboard должны быть зарегистрированы три приложения со статусом `UP`:

- `API-GATEWAY`
- `USER-SERVICE`
- `NOTIFICATION-SERVICE`

Для проверки внешней конфигурации:

```powershell
Invoke-RestMethod http://localhost:8888/user-service/docker

docker compose logs api-gateway user-service notification-service |
    Select-String "Fetching config from server"
```

Клиенты должны использовать внутренний адрес `http://config-server:8888`.

### REST API через Gateway

Получение списка пользователей:

```powershell
curl.exe -i http://localhost:8082/api/users
```

Создание пользователя:

```powershell
$body = @{
    name  = "Test User"
    email = "test-$(Get-Date -Format yyyyMMddHHmmss)@example.com"
    age   = 30
} | ConvertTo-Json

$user = Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8082/api/users" `
    -ContentType "application/json" `
    -Body $body

$user
```

Получение созданного пользователя:

```powershell
Invoke-RestMethod "http://localhost:8082/api/users/$($user.id)"
```

В ответе возвращаются данные пользователя и HATEOAS-ссылки, сформированные с адресом API Gateway.

Удаление пользователя:

```powershell
Invoke-RestMethod -Method Delete `
    -Uri "http://localhost:8082/api/users/$($user.id)"

curl.exe -i "http://localhost:8082/api/users/$($user.id)"
```

После удаления повторный запрос должен возвращать HTTP `404 Not Found`.

### Kafka и уведомления

Проверить топик `user-events`:

```powershell
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:19092 --describe --topic user-events
```

Топик содержит 3 партиции с коэффициентом репликации 1.

При создании или удалении пользователя User Service публикует событие `CREATED` или `DELETED` в Kafka после успешной фиксации транзакции.

Notification Service обрабатывает событие и отправляет электронное письмо через SMTP.

В Mailpit (<http://localhost:8026>) должны появиться два уведомления для указанного при создании пользователя email:

- `Account CREATED`
- `Account DELETED`

### Circuit Breaker

Для маршрута User Service используется Circuit Breaker на базе Resilience4j.

1. Убедиться, что запрос через Gateway возвращает `200 OK`.
2. Остановить User Service:

   ```powershell
   docker compose stop user-service
   ```

3. Выполнить несколько запросов через Gateway:

   ```powershell
   1..5 | ForEach-Object {
       curl.exe -i http://localhost:8082/api/users
   }
   ```

   При недоступности сервиса используется fallback со статусом HTTP `503`.

   ```json
   {
     "service": "user-service",
     "message": "User Service is temporarily unavailable"
   }
   ```

4. Запустить User Service повторно:

   ```powershell
   docker compose start user-service
   ```

5. Дождаться готовности сервиса и обновления реестра Eureka. После истечения времени ожидания Circuit Breaker выполнить не менее двух успешных запросов через Gateway.
6. Проверить восстановление ответа `200 OK` и переходы состояний в логах:

   ```powershell
   docker compose logs api-gateway |
       Select-String "Circuit Breaker state"
   ```

### Сохранение данных

Создать тестового пользователя, выполнить `docker compose down`, затем повторно запустить систему командой `docker compose up -d`.

После готовности сервисов запрос созданного пользователя должен вернуть его данные из PostgreSQL. Это подтверждает работу именованного тома.

## Тестирование

В основных микросервисах сохранены модульные и интеграционные тесты предыдущих домашних работ.

Для отдельного запуска тестов необходимы JDK 21, Maven и работающий Docker.

**User Service:**

```powershell
mvn -f user-service/pom.xml clean verify
```

**Notification Service:**

```powershell
mvn -f notification-service/pom.xml clean verify
```

Интеграционные тесты используют Testcontainers. Сборка Docker-образов не заменяет отдельный запуск тестов.

## Результат

Создан Docker Compose-файл для развёртывания всей микросервисной системы из восьми контейнеров.

Практически проверены:

- сборка образов и запуск контейнеров;
- состояние инфраструктуры и работа healthcheck;
- загрузка конфигурации через Config Server;
- регистрация приложений в Eureka;
- маршрутизация REST-запросов через API Gateway;
- создание, получение и удаление пользователя в PostgreSQL;
- сохранение данных при пересоздании контейнеров;
- создание топика Kafka, публикация и обработка событий;
- доставка уведомлений о создании и удалении пользователя в Mailpit;
- fallback Circuit Breaker при недоступности User Service.

Подтверждено взаимодействие сервисов в единой контейнерной среде Docker Compose.
