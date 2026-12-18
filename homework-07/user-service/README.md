# Homework 04 — User Service REST API

REST API для управления пользователями на Java с использованием Spring Boot, Spring Data JPA и PostgreSQL. Проект продолжает Homework-03: ручная реализация DAO на Hibernate заменена репозиторием Spring Data JPA, а консольный интерфейс — REST-контроллером.

## Возможности

- Создание, получение, обновление и удаление пользователей.
- Автоматическая генерация ID и даты создания.
- Валидация входящих данных и проверка уникальности email.
- DTO для входящих и исходящих данных.
- Централизованная обработка бизнес-ошибок и логирование.
- Модульные, MVC- и интеграционные тесты с PostgreSQL.

Дополнительные методы поиска по имени, возрасту, email и дате создания сохранены в сервисе и репозитории, но не опубликованы как отдельные REST endpoints.

## Технологии

- Java 21, Maven
- Spring Boot 3.5.15, Spring MVC, Spring Data JPA
- Hibernate ORM (JPA-провайдер), PostgreSQL 17
- SLF4J, Logback
- JUnit Jupiter, Mockito, MockMvc, AssertJ
- Testcontainers 2.0.5, JaCoCo 0.8.13

## Структура проекта

```text
src/
├── main/
│   ├── java/org/redfeather/
│   │   ├── Main.java
│   │   ├── controller/     — REST API
│   │   ├── dto/            — входящие и исходящие данные API
│   │   ├── exception/      — исключения и их обработчики
│   │   ├── mapper/         — преобразование Entity и DTO
│   │   ├── model/          — сущность User
│   │   ├── repository/     — Spring Data JPA
│   │   ├── service/        — бизнес-логика и транзакции
│   │   └── validation/     — валидация данных
│   └── resources/
│       ├── application.properties
│       └── logback.xml
└── test/java/org/redfeather/
    ├── controller/UserControllerTest.java
    ├── integration/UserIntegrationTest.java
    └── service/UserServiceTest.java
```

Контроллер принимает HTTP-запросы и возвращает DTO. Сервис проверяет данные, выполняет бизнес-операции и управляет транзакциями. Репозиторий взаимодействует с PostgreSQL через Spring Data JPA и Hibernate.

## Требования для запуска

- JDK 21
- Maven
- Docker с поддержкой Linux-контейнеров (для локальной PostgreSQL и интеграционных тестов)
- Доступ к Maven-репозиториям и Docker Registry при первой загрузке зависимостей и образов

Все Maven-команды выполняются из директории `homework-04`.

## Настройка PostgreSQL

Пример запуска новой локальной базы в Docker:

```bash
docker run --name homework-04-postgres -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=user_service -p 127.0.0.1:5432:5432 -v homework-04-pgdata:/var/lib/postgresql/data -d postgres:17
```

Пароль `postgres` используется только как пример для локальной разработки. Если контейнер уже существует, достаточно запустить его командой `docker start homework-04-postgres` (при условии, что он настроен с подходящими параметрами). Переменные инициализации PostgreSQL применяются при создании новой базы в пустом томе.

Параметры подключения в `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/user_service
spring.datasource.username=postgres
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
```

Перед запуском передайте пароль своей БД через переменную окружения `DB_PASSWORD`. Например, в PowerShell для локальной демонстрационной базы:

```powershell
$env:DB_PASSWORD = "postgres"
```

В Bash:

```bash
export DB_PASSWORD=postgres
```

В IntelliJ IDEA переменную можно указать в Run → Edit Configurations → Environment variables. Если порт 5432 занят, выберите другой внешний порт и измените JDBC URL. Hibernate автоматически создаёт таблицу `users` при первом запуске. Реальные пароли не следует сохранять в репозитории.

## Запуск приложения

```bash
mvn spring-boot:run
```

Также приложение можно запустить через `Main.main()` в IntelliJ IDEA. API доступно по адресу `http://localhost:8080/api/users`.

Сборка исполняемого JAR:

```bash
mvn clean verify
```

После сборки (при настроенной переменной окружения и запущенной локальной PostgreSQL):

```bash
java -jar target/homework-04-1.0-SNAPSHOT.jar
```

Для `verify` Docker должен быть запущен, поскольку выполняются интеграционные тесты.

## REST API

| Метод | Endpoint | Операция | Успешный статус |
| --- | --- | --- | --- |
| GET | `/api/users` | Получить всех пользователей | 200 OK |
| GET | `/api/users/{id}` | Получить пользователя по ID | 200 OK |
| POST | `/api/users` | Создать пользователя | 201 Created |
| PUT | `/api/users/{id}` | Обновить пользователя | 200 OK |
| DELETE | `/api/users/{id}` | Удалить пользователя | 204 No Content |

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

Пример ответа (`201 Created`, заголовок `Location: /api/users/1`):

```json
{
  "id": 1,
  "name": "Alex",
  "email": "alex@example.com",
  "age": 30,
  "createdAt": "2026-11-29T19:32:16.626192"
}
```

ID и дата генерируются автоматически. Для обновления используется такой же JSON с новыми значениями имени, email и возраста. ID и дата создания остаются прежними.

Примеры запросов также находятся в `requests.http` и могут выполняться через IntelliJ IDEA HTTP Client. Для запросов по ID необходимо использовать фактический ID созданного пользователя, а не предполагать, что он всегда равен 1.

### Валидация и обработка ошибок

- Имя и email не должны быть пустыми и превышать 256 символов.
- Email должен соответствовать используемому в приложении шаблону и быть уникальным.
- Возраст — целое неотрицательное значение.
- ID — положительное число.

| Статус | Причина |
| --- | --- |
| 400 Bad Request | Некорректные входные данные или ID |
| 404 Not Found | Пользователь не найден |
| 409 Conflict | Email уже используется |

Пример ответа на бизнес-ошибку:

```json
{
  "status": 409,
  "message": "Email already exists"
}
```

## Тестирование

- `UserServiceTest` — модульные тесты сервиса с Mockito, включая параметризованные сценарии валидации.
- `UserControllerTest` — тесты REST API с MockMvc, настоящим сервисом и подменённым репозиторием.
- `UserIntegrationTest` — интеграционные тесты полного Spring-контекста с MockMvc и настоящей PostgreSQL в Testcontainers. Проверяют CRUD, фактическое изменение данных в БД, уникальность email, поиск и границы диапазона дат.

Интеграционные тесты автоматически создают отдельный контейнер `postgres:17` и используют динамические параметры подключения. Основная база данных не используется. Перед каждым интеграционным тестом таблица очищается. Тесты не зависят от фиксированных ID или порядка выполнения.

Запуск всех тестов:

```bash
mvn clean test
```

Запуск отдельных классов:

```bash
mvn test -Dtest=UserServiceTest
mvn test -Dtest=UserControllerTest
mvn test -Dtest=UserIntegrationTest
```

Для первых двух классов PostgreSQL и Docker не нужны. Для интеграционных тестов Docker должен быть запущен.

Отчёты Surefire находятся в `target/surefire-reports/`.

## Покрытие кода

Для формирования отчёта JaCoCo:

```bash
mvn clean verify
```

HTML-отчёт: `target/site/jacoco/index.html`.

Результат контрольного запуска до финальных правок: 74 тестовых сценария без ошибок и пропусков, 95% инструкций, 39 из 40 ветвей и 148 из 154 строк. Сервис и контроллер покрыты на 100% по инструкциям и ветвлениям. Актуальные показатели определяются после повторной сборки.

## Логирование

Logback выводит сообщения в консоль и в `logs/user-service.log`. Настроена ежедневная ротация логов и хранение архивов в течение 7 периодов. Сгенерированные логи и файлы сборки не должны попадать в Git.
