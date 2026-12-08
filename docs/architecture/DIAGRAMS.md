# Архитектурные диаграммы CityFix

Все диаграммы отражают фактическую реализацию MVP в репозитории `cityfix`.

## 1. Context Diagram (Контекстная диаграмма)

```mermaid
flowchart LR
    Citizen["Житель (CITIZEN)<br/>Браузер (360–1280 px)"] -->|"HTTPS/HTTP REST + SPA"| CityFix["CityFix Portal<br/>(React + Spring Boot + PostgreSQL)"]
    Employee["Сотрудник службы (EMPLOYEE)<br/>Браузер"] -->|"HTTPS/HTTP REST + SPA"| CityFix
    CityFix -->|"Async SMTP (после коммита)"| Mailpit["Mailpit / SMTP-сервер<br/>Локальная проверка писем"]
    Mailpit -.->|"Email-уведомление о статусе"| Citizen
```

## 2. Component Diagram (Диаграмма компонентов)

```mermaid
flowchart TD
    subgraph Frontend["Frontend (React 19 + TypeScript + Vite)"]
        Router["React Router (6 маршрутов)"]
        AuthCtx["AuthContext (JWT в памяти)"]
        ApiClient["apiClient (fetch + Bearer)"]
        Pages["Pages: Login, Register, Requests, New, Detail, Staff"]
        Router --> Pages
        Pages --> AuthCtx
        Pages --> ApiClient
    end

    subgraph Backend["Backend (Spring Boot 3.5 — Модульный монолит)"]
        Sec["SecurityFilterChain + JwtAuthenticationFilter"]
        AuthMod["auth (AuthController, AuthService, JwtService, DemoDataSeeder)"]
        UsersMod["users (UserController, UserService, UserRepository)"]
        CatMod["catalogs (CatalogController, CatalogService)"]
        ReqMod["requests (ServiceRequestController, ServiceRequestService, Specifications)"]
        AttMod["attachments (AttachmentController, AttachmentService, ImageContentTypeDetector, LocalAttachmentStorage)"]
        NotifMod["notifications (RequestNotificationListener, EmailNotificationService)"]
        ExHandler["GlobalExceptionHandler (централизованные 400–500)"]

        Sec --> AuthMod
        Sec --> UsersMod
        Sec --> CatMod
        Sec --> ReqMod
        Sec --> AttMod
        ReqMod -->|"AFTER_COMMIT event"| NotifMod
        ReqMod --> AttMod
    end

    DB[("PostgreSQL 16<br/>Flyway V1–V5")]
    Vol[("Private Attachment Volume<br/>/data/uploads")]
    Mail["Mailpit SMTP :1025"]

    ApiClient -->|"/api/** JSON & multipart"| Sec
    AuthMod --> DB
    UsersMod --> DB
    CatMod --> DB
    ReqMod --> DB
    AttMod --> DB
    AttMod --> Vol
    NotifMod -->|"Async SMTP (до 3 попыток)"| Mail
```

## 3. Deployment Diagram (Диаграмма развёртывания Docker Compose)

```mermaid
flowchart TB
    Browser["Клиентский браузер"] -->|":3000 HTTP"| FE

    subgraph DockerHost["Docker Compose Network (cityfix)"]
        FE["Container: cityfix-frontend<br/>nginx:1.27-alpine + React SPA<br/>reverse-proxy /api -> backend:8080"]
        BE["Container: cityfix-backend<br/>eclipse-temurin:21-jre-alpine<br/>Spring Boot :8080 (non-root)"]
        PG["Container: cityfix-postgres<br/>postgres:16-alpine :5432"]
        MP["Container: cityfix-mailpit<br/>axllent/mailpit:v1.24<br/>SMTP :1025 / UI :8025"]

        VolDB[("Volume: cityfix_postgres_data")]
        VolFiles[("Volume: cityfix_attachments<br/>/data/uploads")]

        FE -->|"/api/**"| BE
        BE -->|"JDBC :5432"| PG
        BE -->|"SMTP :1025"| MP
        PG --- VolDB
        BE --- VolFiles
    end

    Browser -->|":8080 Swagger / Health"| BE
    Browser -->|":8025 Mailpit Web UI"| MP
```

## 4. ER Diagram (Модель данных PostgreSQL)

```mermaid
erDiagram
    users {
        bigint id PK
        varchar name "NOT NULL"
        varchar email UK "NOT NULL, lowercase"
        varchar password_hash "NOT NULL, BCrypt"
        varchar role "NOT NULL, CITIZEN|EMPLOYEE"
        timestamptz created_at "NOT NULL"
    }

    categories {
        bigint id PK
        varchar name UK "NOT NULL"
    }

    districts {
        bigint id PK
        varchar name UK "NOT NULL"
    }

    service_requests {
        bigint id PK
        varchar title "NOT NULL (5-120)"
        varchar description "NOT NULL (10-2000)"
        varchar address "NOT NULL (5-200)"
        varchar status "NOT NULL (NEW..REJECTED)"
        bigint citizen_id FK "NOT NULL"
        bigint employee_id FK "NULLABLE"
        bigint category_id FK "NOT NULL"
        bigint district_id FK "NOT NULL"
        varchar resolution_note "NULLABLE"
        timestamptz created_at "NOT NULL"
        timestamptz updated_at "NOT NULL"
        bigint version "NOT NULL, @Version"
    }

    attachments {
        bigint id PK
        bigint request_id UK,FK "NOT NULL, ON DELETE CASCADE"
        varchar storage_key UK "NOT NULL, UUID + ext"
        varchar original_name "NOT NULL"
        varchar mime_type "NOT NULL, image/jpeg|image/png"
        bigint size_bytes "NOT NULL, 1..5242880"
    }

    users ||--o{ service_requests : "creates (citizen_id)"
    users ||--o{ service_requests : "handles (employee_id)"
    categories ||--o{ service_requests : "classifies"
    districts ||--o{ service_requests : "locates"
    service_requests ||--o| attachments : "has 0..1"
```
