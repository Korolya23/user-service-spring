# user-service-spring (monorepo)

Два микросервиса на Spring Boot 4.2.1 (Java 17):

- **user-service** (корень, порт 8080) — CRUD пользователей, публикует события в Kafka.
- **notification-service** (`notification-service/`, порт 8082) — слушает Kafka, отправляет email; отдельный REST API для ручной отправки.

## Архитектура

Postman → user-service → Kafka (topic `user-events`) → notification-service → SMTP (Gmail / MailHog)
user-service также имеет `NotificationClient` (RestClient) для синхронного вызова notification-service.

## Запуск

```bash
# всё в Docker (Gmail App Password)
MAIL_USERNAME="you@gmail.com" MAIL_PASSWORD="app-password" docker compose up --build -d

# без Gmail — письма в MailHog: http://localhost:8025
MAIL_HOST=mailhog MAIL_PORT=1025 docker compose --profile dev up --build -d

# только инфраструктура, сервисы локально
docker compose up -d user-db notification-db kafka
mvn spring-boot:run                                     # user-service
(cd notification-service && mvn spring-boot:run)        # notification-service