# 20 likely interview questions about this project

Answers describe what the code in this repository actually does. Where something is a limitation, say so - interviewers respect that.

---

**1. Explain the project in 30 seconds.**
It is a Spring Boot backend that sits behind my predictive-maintenance ML model. The model predicts Remaining Useful Life (RUL) for machines. The API stores sensor readings with those predictions; when RUL drops below a configurable threshold it creates an alert, and for HIGH/CRITICAL alerts it opens a work order that is tracked through OPEN, ASSIGNED, IN_PROGRESS, CLOSED with an audit history. Access is controlled by JWT and three roles.

**2. Why did you build a backend for an ML model instead of just a notebook?**
A model alone only outputs numbers. A real maintenance process needs those numbers to trigger actions, be assigned to people, and be auditable. The backend turns a prediction into a workflow.

**3. Walk me through what happens when a reading is posted.**
Controller validates the JSON and the ADMIN role → `ReadingService.ingest` loads the machine → saves the reading → `AlertRuleEngine` maps RUL to a severity → alert saved → if severity is HIGH/CRITICAL, `WorkOrderService.createForAlert` creates an OPEN work order unless the machine already has a non-closed one, and writes a history row. All of it is one transaction.

**4. Why is the alert logic in a separate `AlertRuleEngine` class?**
Single responsibility and testability. It has no database access, so I unit test every band boundary with plain JUnit. Thresholds come from `application.yml` through a typed `@ConfigurationProperties` record, so they can change without recompiling.

**5. How do you enforce that status only moves forward?**
`WorkOrderStatus.canTransitionTo` is a switch that allows exactly OPEN→ASSIGNED, ASSIGNED→IN_PROGRESS, IN_PROGRESS→CLOSED. `WorkOrderService.applyTransition` calls it and throws `InvalidStateTransitionException`, which the global handler maps to 409 Conflict. Skipping steps, going backwards and changing a CLOSED order are all rejected. Tests cover these cases.

**6. Why 409 and not 400?**
The request is well-formed; it conflicts with the *current state* of the resource. 400 is for malformed/invalid input (like failed validation).

**7. How is the audit history written, and why in the same transaction?**
`applyTransition` saves a `WorkOrderHistory` row (old status, new status, user, time) right where the status changes. Because the method is `@Transactional`, the status change and the history row commit or roll back together, so history can't disagree with the data.

**8. How does authentication work?**
`/api/auth/login` verifies the password through Spring's `AuthenticationManager` (BCrypt) and returns an HS256-signed JWT with the username and expiry. A `OncePerRequestFilter` reads the Bearer token on each request, verifies it, loads the user from the DB and sets the SecurityContext. The app is stateless: no sessions.

**9. Why BCrypt?**
It is a deliberately slow, salted hash made for passwords, so stolen hashes are expensive to brute-force. The same password produces different hashes because of the salt. Plain text is never stored.

**10. How do you enforce the roles?**
Method security: `@EnableMethodSecurity` plus `@PreAuthorize("hasRole('ADMIN')")` on controller methods. The "technician only on their own work orders" rule depends on data, so it is checked in `WorkOrderService.checkMayUpdate`. Role checks on the URL layer alone cannot express that.

**11. Is it safe to let anyone call `/register`?**
Only because anonymous registration always produces a VIEWER. If the request asks for ADMIN or TECHNICIAN, the service requires the caller to be an authenticated ADMIN; otherwise 403. Otherwise anyone could make themselves an admin.

**12. Why is CSRF disabled?**
CSRF attacks rely on the browser automatically attaching cookies. This API authenticates with an `Authorization` header that the browser does not attach on its own and keeps no session, so CSRF protection adds nothing here. If I moved the JWT into a cookie, I would need to re-enable it.

**13. How do you prevent SQL injection?**
Only Spring Data derived queries and one JPQL query with named parameters are used - everything is a prepared statement. No SQL is built by string concatenation.

**14. Why DTOs instead of returning entities?**
Entities have lazy relations (serialization problems / N+1), can contain sensitive fields (password hash) and tie the API to the DB schema. DTO records define a stable contract and carry the validation annotations. They also let me map to JSON inside the transaction (`open-in-view: false`).

**15. How is validation done and how are errors returned?**
Bean Validation annotations on request records plus `@Valid` on the controller parameters. `GlobalExceptionHandler` (`@RestControllerAdvice`) converts validation errors, not-found, conflicts, access denied and unexpected errors to one JSON shape. Unexpected errors return a generic 500 message and the details are only logged.

**16. Why Flyway instead of `ddl-auto=update`?**
Versioned SQL migrations are repeatable and reviewable and the same on every environment; `update` can silently diverge and cannot handle data changes. Hibernate is set to `validate`, so it only verifies the entities match the schema.

**17. Why is the sensor data a JSONB column?**
C-MAPSS has 21 sensors and different machine types may have different ones. A JSON map avoids a very wide table. The trade-off: I can't easily index or query individual sensors with plain JPA. If I needed analytics on sensors I would reconsider (separate columns or a time-series store).

**18. How does the Spring Boot service talk to the Python model?**
Optional phase 2: if a reading has no `predictedRul` and `ML_ENABLED=true`, `MlPredictionClient` (Spring `RestClient`, with timeouts) calls the FastAPI `/predict` endpoint. Failures become HTTP 502. The ML service is a separate process so the model's Python dependencies stay out of the Java app. A limitation: the HTTP call happens inside the DB transaction, so I keep the timeout short.

**19. What did you test, and what did you not?**
Tested: alert bands, transition rules, work-order service rules (including technician ownership), the reading flow with mocked repositories, and controller status codes/validation/error format with MockMvc. Not tested: real PostgreSQL behaviour (no Testcontainers), the JWT filter and role annotations end to end (security filters are off in the MockMvc tests).

**20. What would you improve next?**
(a) De-duplicate alerts (e.g. don't create a new alert while an unacknowledged one of the same or higher severity exists). (b) Add Testcontainers integration tests and security tests. (c) An endpoint to read work-order history. (d) Refresh tokens and rate limiting on login. (e) Asynchronous/batch ingestion for high-volume sensor data.
