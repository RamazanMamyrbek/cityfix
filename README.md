# CityFix — City Service Request and Maintenance Tracking Portal

Full-stack capstone project for **Advanced Web Technologies** (Topic 8).  
Allows citizens to report municipal issues with an optional photo and track full status history, while municipal staff view dashboard statistics, filter and prioritize the queue (`LOW`–`CRITICAL`), self-assign requests safely under concurrency, update workflow states, export filtered reports to CSV, and trigger asynchronous email notifications.

## Stack

- **Backend:** Java 21, Spring Boot 3.5, Spring Web, Bean Validation, Spring Data JPA, Spring Security (BCrypt + short-lived Bearer JWT), Flyway, Spring Mail, Springdoc OpenAPI/Swagger (23 endpoints, including `/api/admin/users`), Checkstyle
- **Database & Storage:** PostgreSQL 16 (6 tables, Flyway migrations `V1`–`V7` with single-admin partial unique index), private filesystem volume for JPEG/PNG attachments (≤ 5 MB)
- **Notifications:** Asynchronous post-commit email delivery with bounded retries; local Mailpit SMTP + Web UI
- **Frontend:** React 19, TypeScript, Vite, React Router 7 (7 routes including `/admin`), responsive accessible CSS, ESLint
- **Tests & Delivery:** JUnit 5, MockMvc, PostgreSQL Testcontainers (42 tests across 14 classes), Docker Compose, GitHub Actions CI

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

### Demo & Admin Accounts (Configured via `.env`)

- Single administrator: `admin@gmail.com` (`ADMIN`), provisioned by `AdminAccountInitializer` when `ADMIN_PASSWORD` is set in `.env`.
- Demo accounts (when `SPRING_PROFILES_ACTIVE=demo` and `DEMO_SEED_ENABLED=true` with non-empty `DEMO_*_PASSWORD` variables):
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

Backend (Checkstyle + unit + PostgreSQL Testcontainers integration tests — 42 tests):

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

See [project-docs/05-evidence/PERFORMANCE_BENCHMARK.md](project-docs/05-evidence/PERFORMANCE_BENCHMARK.md) for methodology and measured results (SQL `11.889 ms -> 0.309 ms`, API `p95: 142.09 ms -> 90.41 ms`).

## Documentation & Defense Package (`project-docs/`)

- Full index: [project-docs/README.md](project-docs/README.md)
- Requirements & scope: [project-docs/01-requirements-and-scope.md](project-docs/01-requirements-and-scope.md)
- Architecture & diagrams (Context, Component, Deployment, ER, Workflow): [project-docs/02-architecture-and-diagrams.md](project-docs/02-architecture-and-diagrams.md)
- ADRs: [ADR-001](project-docs/03-adr/ADR-001-modular-monolith.md), [ADR-002](project-docs/03-adr/ADR-002-postgresql-flyway.md), [ADR-003](project-docs/03-adr/ADR-003-async-email-mailpit.md)
- API Reference & OpenAPI 3 snapshot: [API_REFERENCE.md](project-docs/04-api-and-database/API_REFERENCE.md), [openapi.json](project-docs/04-api-and-database/openapi.json)
- Engineering Evidence: [TEST_AND_CI_REPORT.md](project-docs/05-evidence/TEST_AND_CI_REPORT.md), [SECURITY_AND_A11Y_REVIEW.md](project-docs/05-evidence/SECURITY_AND_A11Y_REVIEW.md), [PERFORMANCE_BENCHMARK.md](project-docs/05-evidence/PERFORMANCE_BENCHMARK.md), [DEPLOYMENT_AND_DEMO_GUIDE.md](project-docs/05-evidence/DEPLOYMENT_AND_DEMO_GUIDE.md)
- Technical Report (Word): [project-docs/CityFix Technical Report.docx](project-docs/CityFix%20Technical%20Report.docx)
- Defense Presentation & Q&A: [CityFix Presentation.pptx](project-docs/07-defense/CityFix%20Presentation.pptx), [PRESENTATION_SLIDES.md](project-docs/07-defense/PRESENTATION_SLIDES.md), [DEFENSE_QA_CHEATSHEET.md](project-docs/07-defense/DEFENSE_QA_CHEATSHEET.md)

## License & Attributions

Licensed under the MIT License — see [LICENSE](LICENSE).

Third-party open-source frameworks and tools used:
- Spring Boot, Spring Framework, Spring Security, Spring Data JPA (Apache-2.0)
- Hibernate ORM (LGPL-2.1), Flyway Community (Apache-2.0), PostgreSQL JDBC Driver (BSD-2-Clause)
- JJWT (Apache-2.0), springdoc-openapi (Apache-2.0), Checkstyle (LGPL-2.1)
- JUnit 5 (EPL-2.0), Mockito (MIT), Testcontainers (MIT)
- React, React Router, Vite, TypeScript, ESLint (MIT), Nginx (BSD-2-Clause), Mailpit (MIT)
