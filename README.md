# CityFix — City Service Request and Maintenance Tracking Portal

Full-stack academic MVP for **Advanced Web Technologies** (Topic 8).  
Allows citizens to report municipal issues with an optional photo and track processing status, while municipal staff filter the queue by district/category/status, self-assign requests safely under concurrency, update workflow states, and trigger asynchronous email notifications.

## Stack

- **Backend:** Java 21, Spring Boot 3.5, Spring Web, Bean Validation, Spring Data JPA, Spring Security (BCrypt + short-lived Bearer JWT), Flyway, Spring Mail, Springdoc OpenAPI/Swagger, Checkstyle
- **Database & Storage:** PostgreSQL 16 (5 tables, Flyway migrations `V1`–`V5`), private filesystem volume for JPEG/PNG attachments (≤ 5 MB)
- **Notifications:** Asynchronous post-commit email delivery with bounded retries; local Mailpit SMTP + Web UI
- **Frontend:** React 19, TypeScript, Vite, React Router 7, responsive accessible CSS, ESLint
- **Tests & Delivery:** JUnit 5, MockMvc, PostgreSQL Testcontainers (T01–T15), Docker Compose, GitHub Actions CI

## Prerequisites

- Docker & Docker Compose (for full-stack run, Mailpit, and Testcontainers)
- Java 21 LTS (optional, for running backend outside Docker)
- Node.js 22+ & npm (optional, for running frontend dev server outside Docker)

## Quick Start (Docker Compose)

1. Copy `.env.example` to `.env` and fill in local-only passwords and a random `JWT_SECRET` (at least 32 characters):

```bash
cp .env.example .env
```

2. Build and start all services (`postgres`, `mailpit`, `backend`, `frontend`):

```bash
docker compose up -d --build
```

3. Verify service health and open the application:
- **Web Portal (React):** `http://localhost:3000`
- **Backend API & Health:** `http://localhost:8080/actuator/health`
- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Mailpit UI (local emails):** `http://localhost:8025`

4. Stop services (preserving PostgreSQL & attachment volumes):

```bash
docker compose down
```

### Demo Accounts (Local Demo Only)

When `SPRING_PROFILES_ACTIVE=demo` and `DEMO_SEED_ENABLED=true` are set in `.env` together with non-empty `DEMO_*_PASSWORD` variables, `DemoDataSeeder` idempotently creates local demo accounts:
- `citizen@cityfix.local` (`CITIZEN`)
- `employee@cityfix.local` (`EMPLOYEE`)
- `employee2@cityfix.local` (`EMPLOYEE`)

No production credentials or hardcoded demo passwords are committed to source control.

## Local Development (Without Building App Containers)

Start infrastructure only:

```bash
docker compose up -d postgres mailpit
```

Run backend (Windows PowerShell):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Run frontend dev server:

```powershell
cd frontend
npm ci
npm run dev
```

Frontend dev server runs at `http://localhost:5173` and proxies `/api` to `http://localhost:8080`.

## Build, Lint & Test Commands

Backend (Checkstyle + unit + PostgreSQL Testcontainers integration tests T01–T15):

```powershell
cd backend
.\mvnw.cmd verify
```

Backend Checkstyle + unit tests only (no Docker required):

```powershell
cd backend
.\mvnw.cmd checkstyle:check test "-Dtest=*Test,!*IntegrationTest"
```

Frontend (ESLint + TypeScript + Vite production build):

```powershell
cd frontend
npm ci
npm run lint
npm run build
```

## Performance Benchmark (10,000 Requests)

With Docker Compose running and demo employee credentials configured in `.env`:

```powershell
.\scripts\benchmark\run-benchmark.ps1 -EmployeePassword "<DEMO_EMPLOYEE_PASSWORD>"
```

See [docs/evidence/PERFORMANCE_BENCHMARK.md](docs/evidence/PERFORMANCE_BENCHMARK.md) for methodology and analysis.

## Documentation & Academic Deliverables

- Technical Specification: `docs/TECHNICAL_SPECIFICATION.md`
- Implementation Plan: `docs/IMPLEMENTATION_PLAN.md`
- Architecture Diagrams (Context, Component, Deployment, ER): `docs/architecture/DIAGRAMS.md`
- ADRs: `docs/adr/ADR-001-modular-monolith.md`, `docs/adr/ADR-002-postgresql.md`, `docs/adr/ADR-003-async-email.md`
- Engineering Evidence: `docs/evidence/TEST_RESULTS.md`, `docs/evidence/CODE_REVIEW.md`, `docs/evidence/SECURITY_AND_A11Y_REVIEW.md`, `docs/evidence/PERFORMANCE_BENCHMARK.md`
- Capstone Technical Report & Presentation Outline: `docs/report/TECHNICAL_REPORT.md`, `docs/report/PRESENTATION_SLIDES.md`

## License & Attributions

Licensed under the MIT License — see [LICENSE](LICENSE).

Third-party open-source frameworks and tools used:
- Spring Boot, Spring Framework, Spring Security, Spring Data JPA (Apache-2.0)
- Hibernate ORM (LGPL-2.1), Flyway Community (Apache-2.0), PostgreSQL JDBC Driver (BSD-2-Clause)
- JJWT (Apache-2.0), springdoc-openapi (Apache-2.0), Checkstyle (LGPL-2.1)
- JUnit 5 (EPL-2.0), Mockito (MIT), Testcontainers (MIT)
- React, React Router, Vite, TypeScript, ESLint (MIT), Nginx (BSD-2-Clause), Mailpit (MIT)
