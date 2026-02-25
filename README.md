# Pizza System

A Spring Boot application that demonstrates **order-to-delivery** pizza workflows using [LittleHorse](https://littlehorse.io) for durable workflow orchestration. Orders are created via REST API, payment is validated asynchronously, and the workflow drives preparation, baking, and delivery (or cancellation).

## Table of Contents

- [Prerequisites](#prerequisites)
- [Quick Start (Local)](#quick-start-local)
- [How to Run](#how-to-run)
- [Scripts](#scripts)
- [Workflow](#workflow)
- [API Endpoints](#api-endpoints)
- [Configuration](#configuration)
- [Project Structure](#project-structure)
- [Testing](#testing)
- [Documentation & Resources](#documentation--resources)

---

## Prerequisites

- **Java 21**
- **Docker & Docker Compose** (for local PostgreSQL and LittleHorse)
- **Gradle** (wrapper included: `./gradlew`)

---

## Quick Start (Local)

1. **Start dependencies** (PostgreSQL + LittleHorse) and run Flyway migrations:

   ```bash
   ./scripts/local-setup.sh
   ```

2. **Run the application** (with `local` profile so DB and port are preconfigured):

   ```bash
   ./gradlew bootRun --args='--spring.profiles.active=local'
   ```

   The API will be available at **http://localhost:8082/api/pizza-system**.

3. **Optional: run the local order test script** (create orders, validate/cancel payment):

   ```bash
   ./scripts/local-order-test.sh
   ```

---

## How to Run

### Local development

| Step | Command | Notes |
|------|---------|--------|
| 1. Start infra | `./scripts/local-setup.sh` | Starts `db`, `lh-standalone`, runs Flyway |
| 2. Run app | `./gradlew bootRun --args='--spring.profiles.active=local'` | Port 8082, DB at `localhost:5454` |
| 3. (Optional) Test | `./scripts/local-order-test.sh` | Uses `BASE_URL=http://localhost:8082/api/pizza-system` |

### Other environments

- Set `ENVIRONMENT` (e.g. `staging`, `prod`) so the correct Spring profile is active.
- Provide: `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and optionally `SERVER_PORT`.
- For LittleHorse: set `LHC_API_HOST` and `LHC_API_PORT` (see [Configuration](#configuration)).

### Build

```bash
./gradlew build
```

### Run tests

```bash
./gradlew test
```

---

## Scripts

| Script | Purpose |
|--------|--------|
| **`scripts/local-setup.sh`** | Starts Docker Compose services (`db`, `lh-standalone`), waits for DB, runs Flyway migrations. Run once before `bootRun`. |
| **`scripts/local-order-test.sh`** | Creates 3 orders, validates payment for 2 and cancels 1. Override with `BASE_URL` if your API is elsewhere (default: `http://localhost:8082/api/pizza-system`). |

---

## Workflow

The **pizza-order** workflow is defined in `PizzaOrderWorkflow` and runs on LittleHorse.

1. **Create order** – Task creates the order in the database.
2. **Wait for payment** – Workflow waits for external event `payment-validated` (or `payment-canceled`).
3. **Cancel path** – On `payment-canceled`, interrupt handler runs **cancel-order** and the run ends.
4. **Success path** – On `payment-validated`, **confirm-payment** runs; if result is `"paid"`:
   - **get-duration** (prep) → **prepare-pizza** (with retries; on repeated failure → cancel order).
   - **get-duration** (bake) → **bake-pizza** → **deliver-pizza**.

The app registers the workflow spec and external event definitions on startup (`RegisterWorkflowRunner`), starts the LittleHorse worker (`StartWorkerRunner`), and the REST API starts workflows and sends external events when payment is validated or canceled.

---

## API Endpoints

Base path: **`/api/pizza-system`** (e.g. local: `http://localhost:8082/api/pizza-system`).

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/v1/orders` | List all orders. |
| `GET` | `/v1/orders/{id}` | Get order by UUID. |
| `POST` | `/v1/orders` | Create a new order (starts the `pizza-order` workflow). Body: `orderId` (UUID), `pizzaType` (MARGARITA, PEPPERONI, HAWAIIAN), `size` (SMALL, MEDIUM, LARGE). |
| `POST` | `/v1/orders/{id}/validate-payment` | Submit payment result. Body: `status` (SUCCESSFUL or CANCELED). Triggers the corresponding external event in the workflow. |

### Example: create order

```bash
curl -X POST http://localhost:8082/api/pizza-system/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"orderId":"550e8400-e29b-41d4-a716-446655440000","pizzaType":"PEPPERONI","size":"LARGE"}'
```

### Example: validate payment

```bash
curl -X POST http://localhost:8082/api/pizza-system/v1/orders/550e8400-e29b-41d4-a716-446655440000/validate-payment \
  -H "Content-Type: application/json" \
  -d '{"status":"SUCCESSFUL"}'
```

---

## Configuration

### Spring (application.yaml)

| Variable | Default | Description |
|----------|---------|-------------|
| `ENVIRONMENT` | `local` | Active Spring profile. |
| `SERVER_PORT` | `8080` | Server port (overridden to `8082` in `application-local.yaml`). |
| `DATABASE_URL` | (required in non-local) | JDBC URL for PostgreSQL. |
| `DATABASE_USERNAME` | (required) | DB user. |
| `DATABASE_PASSWORD` | (required) | DB password. |

### LittleHorse client (LHConfig)

The app uses `LHConfig()` with no arguments, so it reads from **environment variables**. Typical ones:

| Variable | Typical local value | Description |
|----------|----------------------|-------------|
| `LHC_API_HOST` | `localhost` | LittleHorse API host. |
| `LHC_API_PORT` | `2023` | LittleHorse gRPC port (exposed by `lh-standalone` in Docker). |

For full options (mTLS, OAuth, worker threads): [LittleHorse – Configuring the Clients](https://littlehorse.io/docs/server/developer-guide/client-configuration).

### Local Docker Compose (docker-compose-local.yml)

| Service | Ports | Purpose |
|---------|--------|---------|
| `db` | 5454→5432 | PostgreSQL 16. |
| `flyway` | — | Runs migrations from `db/migrations/`. |
| `lh-standalone` | 2023 (gRPC), 8080, 9092 | LittleHorse standalone server. |

---

## Project Structure

```
├── build.gradle.kts
├── docker-compose-local.yml
├── db/
│   └── migrations/
│       └── V001__create_orders_table.sql
├── scripts/
│   ├── local-setup.sh
│   └── local-order-test.sh
└── src/
    ├── main/
    │   ├── java/org/example/pizzasystem/
    │   │   ├── config/          # LittleHorseConfig
    │   │   ├── controller/      # OrderController
    │   │   ├── domain/          # Order, enums (PizzaType, Size, Status, PaymentStatus)
    │   │   ├── dto/             # CreateOrderRequest, OrderResponse, ValidatePaymentRequest
    │   │   ├── exception/       # GlobalExceptionHandler, API exceptions
    │   │   ├── repository/      # OrderRepository
    │   │   ├── service/         # OrderService (workflow + DB)
    │   │   ├── startup/         # StartWorkerRunner, RegisterWorkflowRunner
    │   │   ├── workflow/        # PizzaOrderWorkflow
    │   │   └── worker/          # PizzaOrderWorker, PizzaOrderTask
    │   └── resources/
    │       ├── application.yaml
    │       └── application-local.yaml
    └── test/
        └── java/.../service/OrderServiceTest.java
```

---

## Testing

- **Unit/service tests**: `./gradlew test` (e.g. `OrderServiceTest`).
- **Manual API test**: use `scripts/local-order-test.sh` after the app and worker are running.

---

## Documentation & Resources

- **LittleHorse**
  - [Documentation](https://littlehorse.io/docs)
  - [Getting Started](https://littlehorse.io/docs/getting-started)
  - [Quickstart](https://littlehorse.io/docs/getting-started/quickstart)
  - [Client configuration (Java)](https://littlehorse.io/docs/server/developer-guide/client-configuration)
  - [Server / Operations](https://littlehorse.io/docs/server)
  - [API Reference](https://littlehorse.io/docs/server/api)

---

## Best Practices (for contributors)

- **Java 21**: Keep code and toolchain on 21.
- **Profiles**: Use `local` for dev; use env-based profiles and env vars for other environments.
- **DB schema**: Change schema only via Flyway migrations under `db/migrations/`.
- **Workflow changes**: Update `PizzaOrderWorkflow`, task definitions, and worker tasks together; ensure event names match between API and workflow.
- **Errors**: API errors are normalized via `GlobalExceptionHandler` and `ErrorResponse`; keep exception types in `exception/` and use them in the service layer.
- **Validation**: Use Jakarta Validation on request DTOs (`@Valid`, `@NotNull`, etc.).

---
