# ServiceHub — Trust-Based Service Marketplace API

A Spring Boot REST backend connecting **customers** who need home/repair services with **technicians** who fulfill them — built with JWT authentication, role-based access control, a job-lifecycle state machine, and a Bayesian-smoothed technician reputation system.

> Backend companion to the trust-based marketplace concept researched at Lab@IIIT-Delhi: 88% of repair requests in semi-urban/rural India flow through informal, untracked channels. This API models the trust layer (verified job history + smoothed ratings) needed to move that flow onto a structured platform.

## Tech Stack

| Layer | Choice |
|---|---|
| Language / Runtime | Java 17, Spring Boot 3.2 |
| Security | Spring Security + JWT (jjwt 0.12) |
| Persistence | Spring Data JPA / Hibernate |
| Database | H2 (dev, in-memory) / PostgreSQL (prod) |
| Validation | Jakarta Bean Validation |
| Docs | springdoc-openapi (Swagger UI) |
| Build | Maven |
| Containerization | Docker, multi-stage build |
| Testing | JUnit 5, Mockito |

## Architecture

```
Controller  →  Service  →  Repository  →  Database
    ↓             ↓
  DTOs      Business rules
    ↓        (state machine,
JWT Filter    auth checks,
(Security)   Bayesian rating)
```

- **Layered architecture**: controllers only handle HTTP concerns; all business rules (job state transitions, ownership checks, rating math) live in the service layer.
- **DTOs everywhere**: entities never leave the service layer — requests/responses are mapped explicitly, so the API contract is decoupled from the DB schema.
- **Stateless JWT auth**: no server-side sessions; every request is authenticated via a Bearer token validated in a custom `OncePerRequestFilter`.
- **Centralized error handling**: a `@RestControllerAdvice` maps every exception type to a consistent JSON error shape with proper HTTP status codes.

## Domain Model

- **User** — `CUSTOMER`, `TECHNICIAN`, or `ADMIN`, with a running `ratingAverage` / `ratingCount`.
- **Category** — service type (Electrician, Plumber, etc).
- **ServiceRequest (Job)** — the core entity, with a strict lifecycle:

  ```
  PENDING --(technician accepts)--> ACCEPTED --(technician starts)--> IN_PROGRESS --(technician completes)--> COMPLETED
     |                                  |
     +---------(customer cancels)-------+--------------------------------------------------> CANCELLED
  ```

  Transitions are enforced server-side in `JobService` — e.g. only the *assigned* technician can move a job to `IN_PROGRESS` or `COMPLETED`; only the *owning* customer can `CANCEL`; you cannot skip states.

- **Review** — one-per-job, only on `COMPLETED` jobs, only by the customer who booked it. Submitting a review updates the technician's reputation using a **Bayesian-smoothed average**:

  ```
  bayesian_avg = (C·m + Σratings) / (C + n)
  ```

  where `m` is a prior mean (4.0) and `C` is a prior weight (5). This pulls new technicians (low `n`) toward a neutral score and prevents a single 1★ or 5★ review from swinging their reputation — the same cold-start/rating-gaming mitigation described in the resume project this API supports.

## Getting Started

### Option A — Run locally with Maven (fastest, uses in-memory H2)

```bash
mvn spring-boot:run
```

The app starts on `http://localhost:8080` with an in-memory H2 database, pre-seeded with 5 service categories. No setup required.

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:servicehub`, user `sa`, no password)

### Option B — Run with Docker (production-like, PostgreSQL)

```bash
docker compose up --build
```

This builds the app in a multi-stage Docker image and starts it alongside a PostgreSQL container. App available at `http://localhost:8080`.

### Option C — Build a standalone jar

```bash
mvn clean package -DskipTests
java -jar target/servicehub-backend-1.0.0.jar
```

## Running Tests

```bash
mvn test
```

Includes unit tests for the job state-machine logic (`JobServiceTest`) covering role authorization and illegal state transitions, plus a Spring context load test.

## API Overview

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register as CUSTOMER or TECHNICIAN |
| POST | `/api/auth/login` | Public | Returns a JWT |
| GET | `/api/users/me` | Any | Current user's profile |
| GET | `/api/categories` | Public | List service categories |
| POST | `/api/jobs` | CUSTOMER | Create a service request |
| GET | `/api/jobs/open` | TECHNICIAN | List unclaimed (`PENDING`) jobs |
| GET | `/api/jobs/mine` | Any | Jobs relevant to the caller |
| PATCH | `/api/jobs/{id}/accept` | TECHNICIAN | Claim a pending job |
| PATCH | `/api/jobs/{id}/status` | Owner/Technician | Advance the job lifecycle |
| POST | `/api/reviews` | CUSTOMER | Review a completed job |
| GET | `/api/reviews/technician/{id}` | Any | A technician's reviews |

Full interactive docs at `/swagger-ui.html` once running.

### Quick curl walkthrough

```bash
# 1. Register a customer
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Anita Sharma","email":"anita@test.com","password":"pass123","role":"CUSTOMER"}'

# 2. Register a technician
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Raju Verma","email":"raju@test.com","password":"pass123","role":"TECHNICIAN"}'

# 3. Login as customer, grab the token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"anita@test.com","password":"pass123"}' | jq -r .token)

# 4. Create a job (categoryId 1 = Electrician, seeded by default)
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" -H "Authorization: Bearer $TOKEN" \
  -d '{"categoryId":1,"description":"Fan not working","location":"Dwarka, Delhi"}'
```

## Design Decisions Worth Mentioning in an Interview

1. **Why a state machine in the service layer instead of just a status field?** Prevents illegal transitions (e.g. `PENDING → COMPLETED`) and centralizes authorization per-transition, rather than scattering `if` checks across controllers.
2. **Why JWT over sessions?** Stateless, horizontally scalable, no server-side session store needed — fits a REST API consumed by a future mobile/web client.
3. **Why DTOs instead of returning entities directly?** Avoids leaking JPA proxies/lazy-loading issues over JSON, and decouples the API contract from schema changes.
4. **Why Bayesian smoothing for ratings?** A naive average lets one early review (good or bad) dominate a new technician's score — directly relevant to the cold-start problem this project is meant to solve.

## Project Structure

```
src/main/java/com/servicehub/app/
├── config/        # SecurityConfig
├── controller/     # REST endpoints
├── dto/            # request/ and response/ payloads
├── entity/         # JPA entities
├── exception/       # custom exceptions + global handler
├── repository/      # Spring Data JPA repositories
├── security/        # JWT filter, util, UserDetails
└── service/          # business logic
```

## Next Steps (not yet implemented)

- Pagination on job/review list endpoints
- WhatsApp/SMS notification hooks (referenced in the marketplace research this API supports)
- Refresh tokens
- Flyway migrations for prod schema versioning instead of `ddl-auto: update`
