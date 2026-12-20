# user-service-spring

REST API для управления пользователями (CRUD) на **Spring Boot 4.2.1** (Java 17).

## Стек
- Java 17, Spring Boot 4.2.1
- Spring WebMVC, Spring Data JPA (Hibernate 6), Validation, AOP (AspectJ)
- PostgreSQL 16 (Docker)
- JUnit 5, Mockito, MockMvc

## Паттерны
- SOLID, DI (constructor injection)
- Singleton / Prototype (`@Scope`)
- Factory (`FactoryBean`)
- Proxy (`@Aspect` LoggingAspect)
- Template Method (`JdbcTemplate`)
- Front Controller (`DispatcherServlet`)
- Adapter (`UserMapper`, `HandlerAdapter`)
- DAO (`UserRepository extends JpaRepository`)

## Запуск
```bash
docker compose up -d
mvn spring-boot:run