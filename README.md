# Predictive Maintenance Alert & Work-Order Backend

A Spring Boot REST API that receives machine **sensor readings** and **RUL (Remaining Useful Life) predictions**
from an ML model (e.g. an XGBoost/PyTorch model trained on NASA C-MAPSS). When the predicted RUL falls below a
configurable threshold the API creates an **Alert**, automatically opens a **Work Order** for serious alerts, and
tracks that work order (with a full history) until it is closed.

> Status: written as a portfolio/learning project. See "Known limitations" and `docs/` before presenting it.

## Tech stack
Java 17 · Spring Boot 3.3 · Spring Web · Spring Data JPA (Hibernate) · PostgreSQL · Spring Security + JWT (jjwt) ·
Bean Validation · springdoc-openapi (Swagger UI) · Flyway · JUnit 5 + Mockito + MockMvc · Docker / docker-compose ·
GitHub Actions · Python FastAPI (optional ML service)

## Architecture

```mermaid
flowchart LR
    ML["ML pipeline / client<br/>(your XGBoost / PyTorch model)"] -->|"POST /api/machines/{id}/readings<br/>JWT"| API
    UI["Swagger UI / curl / dashboard"] -->|JWT| API
    subgraph API["Spring Boot API"]
        C[Controllers] --> S[Services]
        S --> R[Repositories]
        S --> RE["AlertRuleEngine"]
        SEC["JWT filter + role checks"] -.-> C
    end
    R --> DB[("PostgreSQL<br/>Flyway migrations")]
    S -.->|"optional: reading without predictedRul"| PY["Python FastAPI<br/>ml-service"]
    PY --> M[["model.joblib"]]
```

Main flow: `POST reading` → save reading → **rule 1** (RUL below threshold → Alert) → **rule 2** (HIGH/CRITICAL and
no open work order → Work Order OPEN + history row) → technician works it `OPEN → ASSIGNED → IN_PROGRESS → CLOSED`.

## Business rules (all implemented and unit tested)
1. `predictedRul < threshold` (default 30) creates an Alert. Default severity bands: `< 10` CRITICAL, `< 20` HIGH, `< 25` MEDIUM, otherwise LOW. All values are in `application.yml`.
2. HIGH and CRITICAL alerts create an OPEN work order unless that machine already has a work order that is not CLOSED.
3. Work-order status only moves forward one step: OPEN → ASSIGNED → IN_PROGRESS → CLOSED. Anything else returns **409**. Every change is stored in `work_order_history`.
4. Roles: **ADMIN** manages everything; **TECHNICIAN** can update only work orders assigned to them; **VIEWER** is read-only.

## Setup and run

Prerequisites: Docker (for the quickest path), or Java 17 + Maven + a PostgreSQL instance.

### Option A - everything in Docker
```bash
cp .env.example .env            # then edit DB_PASSWORD and JWT_SECRET (openssl rand -base64 48)
docker compose up --build       # API on http://localhost:8080
```
Swagger UI: http://localhost:8080/swagger-ui.html

### Option B - run the API locally, database in Docker
```bash
cp .env.example .env
docker compose up -d db
export DB_PASSWORD=...  JWT_SECRET=...     # same values as in .env (PowerShell: $env:DB_PASSWORD="...")
mvn spring-boot:run
```

### Run the tests
```bash
mvn verify        # unit tests + MockMvc tests, no database needed
```

### Optional: Python ML service
See `ml-service/README.md`. With Docker: `docker compose --profile ml up --build` and set `ML_ENABLED=true` in `.env`.

## Demo accounts (seed data)
Flyway migration `V2__seed_demo_data.sql` inserts 4 machines, a few readings, one HIGH alert with an OPEN work order, and:

| username | role | password |
|---|---|---|
| admin | ADMIN | `ChangeMe123!` |
| tech1, tech2 | TECHNICIAN | `ChangeMe123!` |
| viewer | VIEWER | `ChangeMe123!` |

These are **demo credentials only**. Delete `V2__seed_demo_data.sql` (or the users) before any real deployment.

## API overview

| Method | Path | Roles |
|---|---|---|
| POST | `/api/auth/register` | public (anonymous → VIEWER; an ADMIN token may create any role) |
| POST | `/api/auth/login` | public, returns JWT |
| GET / POST / PUT / DELETE | `/api/machines` , `/api/machines/{id}` | read: any logged-in user; write: ADMIN |
| POST | `/api/machines/{id}/readings` | ADMIN |
| GET | `/api/machines/{id}/readings?page=0&size=20` | any logged-in user |
| GET | `/api/alerts?severity=&acknowledged=&page=&size=` | any logged-in user |
| PATCH | `/api/alerts/{id}/acknowledge` | ADMIN, TECHNICIAN |
| GET | `/api/work-orders?status=&page=&size=` | any logged-in user |
| PATCH | `/api/work-orders/{id}/assign` | ADMIN |
| PATCH | `/api/work-orders/{id}/status` | ADMIN, assigned TECHNICIAN |
| GET | `/api/dashboard/summary` | any logged-in user |

Errors always use one JSON shape: `{"timestamp","status","error","message","path","details"}`.

## Example calls (curl)
```bash
# 1. Log in as admin and keep the token
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"ChangeMe123!"}' | python3 -c 'import sys,json; print(json.load(sys.stdin)["token"])')

# 2. Create a machine
curl -X POST localhost:8080/api/machines -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Turbofan Engine D1","type":"Turbofan Engine","location":"Test Cell 3"}'

# 3. Post a reading with a low RUL (machine id 1 from the seed data) -> HIGH alert + work order
curl -X POST localhost:8080/api/machines/1/readings -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"cycle":185,"sensorValues":{"sensor_2":644.9,"sensor_3":1601.2},"predictedRul":14.5,"failureProbability":0.8}'

# 4. See the dashboard
curl localhost:8080/api/dashboard/summary -H "Authorization: Bearer $TOKEN"

# 5. Assign the new work order to tech1 (id 2 in the seed data), then walk it forward
curl -X PATCH localhost:8080/api/work-orders/2/assign -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{"technicianId":2}'
TECH=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"tech1","password":"ChangeMe123!"}' | python3 -c 'import sys,json; print(json.load(sys.stdin)["token"])')
curl -X PATCH localhost:8080/api/work-orders/2/status -H "Authorization: Bearer $TECH" -H 'Content-Type: application/json' -d '{"status":"IN_PROGRESS"}'
curl -X PATCH localhost:8080/api/work-orders/2/status -H "Authorization: Bearer $TECH" -H 'Content-Type: application/json' -d '{"status":"OPEN"}'   # -> 409
```
(The work-order id in step 5 depends on your data; check `GET /api/work-orders`.)

## Screenshots (placeholders)
| Swagger UI | Dashboard response | Work-order history in DB |
|---|---|---|
| `docs/screenshots/swagger-ui.png` | `docs/screenshots/dashboard.png` | `docs/screenshots/history.png` |

*(Add your own screenshots after you run the project.)*

## Project layout
```
src/main/java/com/example/pdm/
  controller/  REST endpoints (+ @PreAuthorize role checks)
  service/     business logic: AlertRuleEngine, ReadingService, WorkOrderService, ...
  repository/  Spring Data JPA interfaces
  entity/      JPA entities and enums
  dto/         request/response records with Bean Validation
  exception/   custom exceptions + @RestControllerAdvice
  config/      typed properties (alert, jwt, ml) + OpenAPI
  security/    JWT service, filter, SecurityConfig
src/main/resources/  application.yml, db/migration (Flyway)
src/test/java/       unit tests (rules, transitions) + MockMvc tests
ml-service/          optional FastAPI wrapper for the model
docs/                HOW_IT_WORKS, INTERVIEW_QUESTIONS, RESUME_BULLETS
```

## Known limitations (honest list)
- Every reading below the threshold creates a new alert (no de-duplication), so a machine reporting low RUL repeatedly gets many alerts.
- Only unit and MockMvc tests exist; there is **no** database integration test (e.g. Testcontainers) and no test of the JWT/role setup end to end.
- Work-order history is stored but there is no endpoint to read it (query the `work_order_history` table).
- No refresh tokens, rate limiting or account management beyond register/login.
- Reassigning a technician after assignment is not supported.
