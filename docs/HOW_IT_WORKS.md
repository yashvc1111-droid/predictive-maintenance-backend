# How it works (plain English)

## The big picture
A machine (or the ML pipeline acting for it) sends a **reading**: some sensor values plus a **predicted RUL** - how many
operating cycles the machine is predicted to have left. The backend stores the reading and asks one question:
*is the RUL low enough to worry?* If yes it raises an **alert**; if the alert is serious it also opens a **work order** so a
technician fixes the machine. The work order is then tracked until it is closed.

## The layers (top to bottom)

**Controller (`controller/`)** - receives HTTP requests, checks the JSON is valid (`@Valid`), checks the caller's role
(`@PreAuthorize`) and calls a service. It contains no business logic. Example: `WorkOrderController.updateStatus`.

**DTO (`dto/`)** - small Java `record`s that define exactly what JSON goes in and out. Validation annotations
(`@NotBlank`, `@PositiveOrZero`, ...) live here. Entities are never returned directly, so database details (lazy relations, the
password hash) can't leak.

**Service (`service/`)** - all business rules. Each public method is a transaction (`@Transactional`): either everything
succeeds or everything is rolled back. Services convert entities to DTOs *inside* the transaction because relations are lazy
and `open-in-view` is off.
- `AlertRuleEngine` - pure logic: RUL → severity (or nothing).
- `ReadingService` - saves a reading, runs the alert rule, then the work-order rule.
- `WorkOrderService` - create from alert (with the "one open work order per machine" check), assign, forward-only status changes, permission check for technicians, history rows.
- `AlertService`, `MachineService`, `DashboardService`, `AuthService` - the simpler parts.
- `MlPredictionClient` - optional HTTP call to the Python service.

**Repository (`repository/`)** - interfaces extending `JpaRepository`. Spring Data generates the SQL from method names
(`existsByMachineIdAndStatusNot`) or from the single `@Query` (JPQL with named parameters). No SQL is built from strings.

**Entity (`entity/`)** - Java classes mapped to tables (`@Entity`). Enums are saved as text (`EnumType.STRING`).
`WorkOrderStatus.canTransitionTo` holds the allowed moves.

**Exception (`exception/`)** - custom exceptions (404, 409, 400, 502) and `GlobalExceptionHandler`, which turns every exception
into the same JSON error shape.

**Config (`config/`)** - typed configuration records read from `application.yml` (alert thresholds, JWT, ML) and the Swagger setup.

**Security (`security/`)** - `JwtService` creates and verifies tokens; `JwtAuthFilter` reads the `Authorization: Bearer ...`
header on every request and logs the user in for that request; `SecurityConfig` makes the API stateless and decides which URLs
need a login.

**Database (`resources/db/migration`)** - Flyway runs `V1` (schema) and `V2` (demo data) at startup. Hibernate is set to
`validate`, so it only checks the entities match the tables.

## Main flow: posting a reading
1. `POST /api/machines/1/readings` with a JWT. The JWT filter identifies the user; `@PreAuthorize("hasRole('ADMIN')")` allows it.
2. `ReadingService.ingest` loads the machine (404 if missing). If `predictedRul` is missing and ML integration is enabled, it asks the Python service.
3. The reading is saved.
4. `AlertRuleEngine.evaluate(rul)`: not below threshold → done. Otherwise an `Alert` with a severity is saved.
5. If the severity is HIGH or CRITICAL, `WorkOrderService.createForAlert` checks whether the machine already has a work order that is not CLOSED. If not, it saves an OPEN work order and a history row (`null → OPEN`, by `system`).
6. The response contains the saved reading plus the alert and work order that were created (or `null`).

## Main flow: working a work order
1. ADMIN calls `PATCH /work-orders/{id}/assign` with a technician id → `OPEN → ASSIGNED`.
2. The assigned technician calls `PATCH /work-orders/{id}/status` with `IN_PROGRESS`, later `CLOSED` (closing stores `closedAt`).
3. For each call the service first checks **who** is asking (a technician must be the assignee), then whether the **move is allowed**. A wrong move → HTTP 409. A valid move writes a `work_order_history` row (old status, new status, who, when).

## Security in one paragraph
Login checks the password with BCrypt and returns a signed JWT containing the username. On later requests the filter verifies the
signature and expiry, then loads the user from the database (so a deleted user or changed role takes effect immediately).
Roles become Spring authorities (`ROLE_ADMIN`, ...). The public register endpoint always creates a VIEWER unless an ADMIN token is
sent, so nobody can make themselves admin.

## Tests
- `AlertRuleEngineTest` - severity bands and threshold edges.
- `WorkOrderStatusTest` - allowed and forbidden transitions.
- `WorkOrderServiceTest`, `ReadingServiceTest` - rules 2, 3, 4 and the main flow with mocked repositories.
- `*ControllerTest` - MockMvc: status codes, validation errors, error JSON. Security filters are disabled in these tests.
