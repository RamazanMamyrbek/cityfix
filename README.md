# CityFix — City Service Request and Maintenance Tracking Portal

Full-stack academic MVP for Advanced Web Technologies (Topic 8).

## Prerequisites

- Java 21 LTS
- Docker & Docker Compose (for PostgreSQL and Testcontainers)

## Configuration

Copy `.env.example` to `.env` and set local credentials:

```bash
cp .env.example .env
```

## Run PostgreSQL locally

```bash
docker compose up -d postgres
```

## Run Backend

Linux / macOS:

```bash
cd backend
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Endpoints after startup:
- Health check: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Build, Lint & Test

```powershell
cd backend
.\mvnw.cmd verify
```
