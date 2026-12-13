# 2. Архитектура и диаграммы системы

## 2.1. Контекстная диаграмма (System Context)

Показывает внешних участников и границы системы CityFix.

```mermaid
flowchart LR
    Citizen["Житель (CITIZEN)<br/>Браузер"] -->|"HTTPS / HTTP<br/>(React SPA)"| CityFix["Портал CityFix<br/>Frontend + Backend + PostgreSQL"]
    Employee["Сотрудник службы (EMPLOYEE)<br/>Браузер"] -->|"HTTPS / HTTP<br/>(React SPA)"| CityFix
    Admin["Администратор (ADMIN, 1 шт.)<br/>Браузер"] -->|"HTTPS / HTTP<br/>(/admin)"| CityFix
    CityFix -->|"SMTP (порт 1025)<br/>Асинхронные уведомления"| Mailpit["Mailpit<br/>(SMTP + Web UI :8025)"]
    CityFix -->|"Чтение / запись фото"| Disk["Локальный Docker volume<br/>/data/uploads"]
```

---

## 2.2. Компонентная диаграмма (Component View)

Backend построен как **модульный монолит** на Spring Boot 3.5.3 (Java 21). Каждый бизнес-модуль изолирован в своём пакете (`auth`, `users`, `catalogs`, `requests`, `attachments`, `notifications`) с единой слоистой структурой: `Controller → Service → Repository → Entity`.

```mermaid
flowchart TB
    subgraph Client["Frontend — React 19 + TypeScript + Vite (Nginx :3000)"]
        Router["React Router (7 маршрутов)"]
        AuthCtx["AuthContext<br/>(JWT только в памяти)"]
        ApiClient["apiClient.ts<br/>(fetch + Bearer + единые ошибки)"]
        Pages["Страницы:<br/>Login, Register, MyRequests,<br/>NewRequest, RequestDetail,<br/>StaffQueue, AdminUsers"]
        Components["Компоненты:<br/>StaffDashboard, StatusBadge,<br/>PriorityBadge, Layout, RouteGuards"]
        Router --> Pages
        Pages --> Components
        Pages --> AuthCtx
        Pages --> ApiClient
        AuthCtx --> ApiClient
    end

    subgraph Backend["Backend — Spring Boot 3.5.3 Modular Monolith (:8080)"]
        Sec["Spring Security + JwtAuthenticationFilter"]
        Err["GlobalExceptionHandler (единый JSON ошибок)"]

        subgraph Modules["Бизнес-модули"]
            AuthMod["auth<br/>Регистрация, вход, JWT"]
            CatMod["catalogs<br/>Категории и районы"]
            ReqMod["requests<br/>CRUD, очередь, история статусов,<br/>приоритеты, статистика, CSV"]
            AttMod["attachments<br/>Валидация magic bytes, диск"]
            NotifMod["notifications<br/>AFTER_COMMIT + @Async + Retry"]
        end

        Sec --> Modules
        Modules --> Err
        ReqMod -->|"Domain Event"| NotifMod
        ReqMod --> AttMod
    end

    subgraph Infra["Хранение и инфраструктура"]
        PG[("PostgreSQL 16<br/>Flyway V1–V7")]
        Vol[("Docker Volume<br/>/data/uploads")]
        MP["Mailpit SMTP :1025"]
    end

    ApiClient -->|"/api/* (Nginx reverse proxy)"| Sec
    AuthMod --> PG
    CatMod --> PG
    ReqMod --> PG
    AttMod --> PG
    AttMod --> Vol
    NotifMod --> MP
```

---

## 2.3. Диаграмма развёртывания (Deployment View)

Все четыре сервиса запускаются одной командой `docker compose up --build -d` в общей внутренней сети Docker с проверками состояния (`healthcheck`) и постоянными томами.

```mermaid
flowchart TB
    User["Браузер пользователя"] -->|"http://localhost:3000"| FE["cityfix-frontend<br/>Nginx Alpine (:80)<br/>Раздача SPA + proxy /api/"]
    User -.->|"http://localhost:8080/swagger-ui.html"| BE
    User -.->|"http://localhost:8025"| MP["cityfix-mailpit<br/>axllent/mailpit:v1.24<br/>SMTP :1025 / Web UI :8025"]

    FE -->|"http://backend:8080/api/*"| BE["cityfix-backend<br/>Java 21 JRE Alpine (:8080)<br/>Health: /actuator/health"]
    BE -->|"JDBC :5432"| DB[("cityfix-postgres<br/>postgres:16-alpine<br/>Health: pg_isready")]
    BE -->|"SMTP :1025"| MP
    BE -->|"Mount /data/uploads"| VolAtt[("Volume:<br/>cityfix_attachments")]
    DB -->|"Mount /var/lib/postgresql/data"| VolDB[("Volume:<br/>cityfix_postgres_data")]
```

---

## 2.4. Модель данных (ER-диаграмма, миграции Flyway V1–V7)

База данных состоит из **6 таблиц** со строгими внешними ключами, `CHECK`-ограничениями и индексами:

```mermaid
erDiagram
    USERS ||--o{ SERVICE_REQUESTS : "создаёт (citizen_id)"
    USERS ||--o{ SERVICE_REQUESTS : "обрабатывает (employee_id)"
    USERS ||--o{ REQUEST_STATUS_HISTORY : "изменяет (changed_by)"
    CATEGORIES ||--o{ SERVICE_REQUESTS : "классифицирует"
    DISTRICTS ||--o{ SERVICE_REQUESTS : "локализует"
    SERVICE_REQUESTS ||--o| ATTACHMENTS : "имеет 0..1 фото"
    SERVICE_REQUESTS ||--o{ REQUEST_STATUS_HISTORY : "история статусов"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role "CITIZEN | EMPLOYEE | ADMIN (1)"
        timestamptz created_at
    }

    CATEGORIES {
        bigint id PK
        varchar name UK "4 значения"
    }

    DISTRICTS {
        bigint id PK
        varchar name UK "5 значений"
    }

    SERVICE_REQUESTS {
        bigint id PK
        varchar title "5..120"
        text description "10..2000"
        varchar address "5..200"
        varchar status "NEW|ACCEPTED|IN_PROGRESS|RESOLVED|REJECTED"
        varchar priority "LOW|MEDIUM|HIGH|CRITICAL"
        int priority_rank "1..4"
        text resolution_note
        bigint version "Optimistic Lock"
        bigint citizen_id FK
        bigint employee_id FK "NULL до взятия"
        bigint category_id FK
        bigint district_id FK
        timestamptz created_at
        timestamptz updated_at
    }

    ATTACHMENTS {
        bigint id PK
        bigint request_id FK "UNIQUE, ON DELETE CASCADE"
        varchar original_filename
        varchar storage_key UK
        varchar content_type "image/jpeg | image/png"
        bigint size_bytes "<= 5242880"
        timestamptz created_at
    }

    REQUEST_STATUS_HISTORY {
        bigint id PK
        bigint request_id FK "ON DELETE CASCADE"
        varchar old_status "NULL при создании"
        varchar new_status
        bigint changed_by FK
        varchar comment
        timestamptz created_at
    }
```

### Ключевые миграции и индексы

- `V1__create_users_table.sql` — таблица `users`, `CHECK (role IN ('CITIZEN', 'EMPLOYEE'))`, уникальный индекс по `email`.
- `V2__create_catalogs_and_seed.sql` — справочники `categories` (`Дороги`, `Освещение`, `Мусор`, `Благоустройство`) и `districts` (`Северный`, `Центральный`, `Южный`, `Восточный`, `Западный`).
- `V3__create_service_requests_table.sql` — таблица `service_requests` с колонкой `version` (оптимистическая блокировка) и базовыми индексами по `citizen_id`, `employee_id`, `status`, `district_id`, `category_id`, `created_at`.
- `V4__create_attachments_table.sql` — таблица `attachments` с ограничением 1 файл на заявку (`UNIQUE(request_id)`), `CHECK (size_bytes <= 5242880)` и `ON DELETE CASCADE`.
- `V5__add_requests_status_district_created_at_index.sql` — составной индекс `idx_service_requests_status_district_created_at (status, district_id, created_at DESC)` для ускорения очереди сотрудника.
- `V6__add_priority_and_status_history.sql` — поля `priority` / `priority_rank`, индекс `(priority_rank DESC, created_at DESC)` и таблица `request_status_history` с автозаполнением для существующих записей.
- `V7__add_admin_role_and_single_admin_constraint.sql` — добавление роли `ADMIN` в `CHECK`-ограничение таблицы `users` и частичный уникальный индекс `uq_users_single_admin ON users (role) WHERE role = 'ADMIN'`, гарантирующий наличие строго одного администратора.

---

## 2.5. Жизненный цикл статуса и сквозной поток запроса

### Диаграмма переходов статусов

```mermaid
stateDiagram-v2
    [*] --> NEW : Житель создаёт заявку
    NEW --> ACCEPTED : Сотрудник берёт заявку (/assign)
    ACCEPTED --> IN_PROGRESS : Назначенный сотрудник
    ACCEPTED --> REJECTED : Назначенный сотрудник (комментарий обязателен)
    IN_PROGRESS --> RESOLVED : Назначенный сотрудник
    IN_PROGRESS --> REJECTED : Назначенный сотрудник (комментарий обязателен)
    RESOLVED --> [*]
    REJECTED --> [*]
```

### Путь одного запроса от UI до БД и почты (пример: смена статуса)

```mermaid
sequenceDiagram
    actor Emp as Сотрудник (React UI)
    participant Nginx as Nginx Proxy (:3000)
    participant Filter as JwtAuthenticationFilter
    participant Ctrl as ServiceRequestController
    participant Svc as ServiceRequestServiceImpl
    participant DB as PostgreSQL
    participant Async as NotificationEventListener (@Async)
    participant Mail as Mailpit (SMTP)

    Emp->>Nginx: PATCH /api/requests/10/status + Bearer JWT
    Nginx->>Filter: Проксирует /api/* на :8080
    Filter->>Filter: Проверяет подпись и срок JWT
    Filter->>Ctrl: Передаёт SecurityContext (role=EMPLOYEE)
    Ctrl->>Ctrl: Валидирует DTO (@Valid)
    Ctrl->>Svc: updateStatus(10, dto, currentUser)
    Svc->>DB: SELECT service_request (проверка employee_id и статуса)
    Svc->>DB: UPDATE service_requests SET status=..., version=version+1
    Svc->>DB: INSERT INTO request_status_history (...)
    Svc->>Svc: Публикует RequestNotificationEvent
    DB-->>Svc: COMMIT транзакции
    Svc-->>Emp: 200 OK (обновлённый DTO заявки)
    Svc--)Async: AFTER_COMMIT запускает отправку в отдельном потоке
    Async->>Mail: Отправка письма жителю (до 3 попыток)
```
