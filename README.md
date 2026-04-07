# Lusan POS

Modern point-of-sale, inventory, and Bolivia SIAT fiscal invoicing platform built with Spring Boot and React.

Lusan POS combines a transactional checkout flow, stock control, JWT-based authentication, reporting, and a pluggable SIAT integration strategy so the same codebase can run in local development with a mock fiscal client or in production with the real SOAP-based flow.

## Highlights

- Full-stack app with `Spring Boot 4`, `React 19`, `Vite`, and `TypeScript`
- POS checkout flow with invoice generation
- Inventory management with barcode lookup, categories, and stock adjustments
- Bolivia SIAT integration via `MockSiatClient` and `RealSiatClient`
- JWT stateless authentication with role-based access
- Dev profile with seeded users, seeded products, and in-memory H2
- Production profile with PostgreSQL, Flyway, metrics, and Docker deployment

## Stack

| Layer | Technology |
| --- | --- |
| Backend | Java 21 module runtime, Spring Boot 4.0.3, Spring Security, Spring Data JPA |
| Frontend | React 19, Vite 6, TypeScript, React Query, Zustand |
| Database | H2 for dev, PostgreSQL for production |
| Fiscal | Bolivia SIAT mock/real strategy, SOAP, XML signature, CUF/CUFD support |
| Ops | Docker Compose, Flyway, Actuator, Prometheus, Nginx |

## Architecture

```text
backend/
  com.lusan.pos         Authentication, checkout, reports
  com.lusan.inventory   Stock entities, repository, service, controller
  com.lusan.fiscal      SIAT clients, XML builders, fiscal services, config
frontend/
  pages/                POS, inventory, invoices, reports, login
  components/           Checkout and layout UI
  api/                  HTTP client and API helpers
  store/                Auth state
```

The fiscal layer uses a strategy-style switch:

```text
SPRING_PROFILES_ACTIVE=dev  -> MockSiatClient
SPRING_PROFILES_ACTIVE=pro  -> RealSiatClient
```

That keeps local development fast while preserving a path to production-grade SIAT integration.

## Quick Start

### Local development

Run the backend and frontend in separate terminals:

```bash
cd backend
mvn spring-boot:run
```

```bash
cd frontend
npm install
npm run dev
```

Local URLs:

- Backend API: `http://localhost:8383`
- Swagger UI: `http://localhost:8383/swagger-ui.html`
- H2 console: `http://localhost:8383/h2-console`
- Frontend: `http://localhost:5173`

### Docker development

```bash
docker-compose --profile dev up --build
```

### Docker production

```bash
cp .env.example .env
docker-compose --profile prod up --build
```

Before starting the production profile, fill `.env` with real credentials and SIAT certificate values.

## Environment Variables

The repository includes `.env.example` with the required production variables:

- `DB_USER`
- `DB_PASS`
- `JWT_SECRET`
- `SIAT_TOKEN`
- `SIAT_CERT_BASE64`
- `SIAT_CERT_PASSWORD`
- `SIAT_CERT_ALIAS`

## Development Access

Seeded development users:

| User | Password | Role |
| --- | --- | --- |
| `admin` | `admin123` | `ADMIN` |
| `cajero1` | `cajero123` | `CAJERO` |
| `cajero2` | `cajero123` | `CAJERO` |

The dev profile also seeds sample inventory and a mock CUFD record.

## Core API Surface

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/auth/login` | Authenticate and receive JWT |
| `POST` | `/api/pos/checkout` | Finalize sale and generate invoice |
| `GET` | `/api/inventory/stock` | List products |
| `GET` | `/api/inventory/stock/barcode/{code}` | Lookup product by barcode |
| `GET` | `/api/inventory/stock/categories` | List inventory categories |
| `PUT` | `/api/inventory/stock/{sku}/adjust` | Adjust stock quantity |
| `GET` | `/api/reports/today` | Daily KPIs |
| `GET` | `/api/reports/sales/recent` | Recent sales |
| `GET` | `/actuator/health` | Health endpoint |
| `GET` | `/actuator/prometheus` | Prometheus metrics |

## Production-Ready Features

- Virtual threads enabled
- BCrypt password hashing
- JWT stateless security
- Flyway migrations
- Prometheus metrics and Actuator health endpoints
- Resilience4j circuit breaker and retry behavior for SIAT calls
- Optimistic locking on inventory records
- Non-root container setup
- Nginx-based frontend delivery in production
- Certificate loading from environment variables instead of committed files

## Enabling Real SIAT

1. Set `SPRING_PROFILES_ACTIVE=pro`.
2. Configure PostgreSQL credentials.
3. Provide the SIAT token and P12 certificate values through environment variables.
4. Validate the integration against the SIN pilot environment before switching to production endpoints.

## Repository Layout

```text
.
|- backend/
|- frontend/
|- docker-compose.yml
|- .env.example
`- README.md
```
