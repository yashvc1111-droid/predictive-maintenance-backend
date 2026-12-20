# Resume bullets (only things this project actually contains)

Use the ones you can explain. No performance numbers are included because none were measured.

- Built a Spring Boot 3 / Java 17 REST API that converts ML Remaining-Useful-Life predictions into alerts and work orders, using configurable RUL thresholds and severity bands.
- Implemented a forward-only work-order state machine (OPEN → ASSIGNED → IN_PROGRESS → CLOSED) with 409 responses for invalid transitions and an audit history table.
- Secured the API with stateless JWT authentication, BCrypt password hashing and role-based access control (ADMIN / TECHNICIAN / VIEWER), including a data-dependent rule that technicians can only update their own work orders.
- Designed a PostgreSQL schema with Flyway migrations (including demo seed data) and Spring Data JPA/Hibernate; used JSONB for variable sensor-value sets.
- Added layered architecture with DTOs and Bean Validation, a global `@RestControllerAdvice` returning a consistent error format, pagination, and Swagger/OpenAPI documentation with JWT support.
- Wrote JUnit 5 + Mockito unit tests for alert rules, status transitions and the reading flow, plus MockMvc tests for controller validation and error handling.
- Containerised the app with a multi-stage Dockerfile and docker-compose (app + PostgreSQL) and added a GitHub Actions workflow that builds and runs the tests.
- Added an optional Python FastAPI service that wraps a trained model, called from Spring Boot through `RestClient` when a reading arrives without a prediction.
