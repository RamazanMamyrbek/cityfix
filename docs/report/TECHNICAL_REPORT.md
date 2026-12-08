# Технический отчёт по проекту CityFix

**Название проекта:** CityFix — City Service Request and Maintenance Tracking Portal  
**Дисциплина:** Advanced Web Technologies (Магистратура, Capstone Project, тема № 8)  
**Автор:** Ramazan Mamyrbek  
**Репозиторий:** `https://github.com/RamazanMamyrbek/cityfix`

---

## 1. Постановка задачи и границы MVP

Городские жители сталкиваются с бытовыми инфраструктурными проблемами (ямы на дорогах, неработающее уличное освещение, переполненные мусорные контейнеры, повреждённые элементы благоустройства), но не имеют прозрачного способа зафиксировать обращение и отслеживать ход его решения. Коммунальным службам, в свою очередь, необходима единая очередь обращений с фильтрацией по районам и защитой от дублирующего назначения одной заявки разным сотрудникам.

**Заинтересованные стороны:**
- **Житель (`CITIZEN`)** — подаёт обращение с описанием, адресом, категорией, районом и опциональным фото; отслеживает статус и получает email-уведомления.
- **Сотрудник службы (`EMPLOYEE`)** — фильтрует и ищет обращения, берёт свободную заявку на себя и переводит её по рабочему процессу до завершения или мотивированного отказа.
- **Руководство службы** — получает прозрачность статусов и гарантию отсутствия конфликтующих назначений.

**Выбор веб-формата:** адаптивное веб-приложение работает на смартфоне (360 px) и настольном компьютере (1280 px) без установки мобильного приложения.

**Осознанно вне рамок MVP:** отдельная админ-панель и роль `DISPATCHER`, интерактивные карты/GPS/геокодирование, WebSocket/чат, платежи, ML, микросервисы, Redis, Kafka/RabbitMQ, MinIO и Kubernetes. (Использование стека Java/Spring Boot и самостоятельное принятие заявки сотрудником зафиксированы как предмет согласования с преподавателем.)

---

## 2. Пользовательские истории и критерии приёмки

| ID | История | Реализация и проверка |
|---|---|---|
| US-01 | Регистрация и вход жителя | `POST /api/auth/register` (всегда `CITIZEN`, нормализация email, BCrypt), `POST /api/auth/login` (короткоживущий JWT), `GET /api/me`; тесты T01–T03. |
| US-02 | Создание городского обращения | `POST /api/requests`, серверная валидация длины полей и справочников, владелец из JWT, статус `NEW`; тесты T04–T05. |
| US-03 | Прикрепление фотографии | `POST /GET /api/requests/{id}/attachment`, проверка magic bytes JPEG/PNG, лимит 5 МБ, приватный volume, очистка файла при удалении; тест T12. |
| US-04 | Управление своими обращениями | `GET/PUT/DELETE /api/requests/{id}`, серверная изоляция выборки жителя, редактирование/удаление только свободных `NEW`; тест T06. |
| US-05 | Поиск по району и взятие в работу | `GET /api/requests` (Criteria API Specifications + пагинация ≤ 100), `POST /api/requests/{id}/assign` с `@Version`; тесты T08, T09, T13. |
| US-06 | Обновление статуса обработки | `PATCH /api/requests/{id}/status`, матрица переходов `NEW -> ACCEPTED -> IN_PROGRESS -> RESOLVED` / `REJECTED` с обязательным `resolutionNote`; тесты T07, T10, T11, T14. |
| US-07 | Асинхронные email-уведомления | `RequestStatusChangedEvent` + `@Async` + `@TransactionalEventListener(AFTER_COMMIT)` + до 3 попыток + Mailpit; тест T15. |

---

## 3. Архитектура и выбор технологий

Архитектурные диаграммы (Context, Component, Deployment, ER) приведены в [docs/architecture/DIAGRAMS.md](../architecture/DIAGRAMS.md).

**Обоснование ключевых решений (подробно в ADR):**
1. **Модульный монолит Spring Boot ([ADR-001](../adr/ADR-001-modular-monolith.md)):** шесть изолированных feature-пакетов (`auth`, `users`, `catalogs`, `requests`, `attachments`, `notifications`) с чёткой слоистой структурой (тонкие контроллеры, интерфейсы сервисов + реализации, репозитории, неизменяемые DTO `record`, централизованный `@RestControllerAdvice`).
2. **PostgreSQL 16 + Flyway ([ADR-002](../adr/ADR-002-postgresql.md)):** строгие внешние ключи, `CHECK`-ограничения, транзакции ACID, `@Version` для оптимистической блокировки и воспроизводимые миграции `V1`–`V5`.
3. **Асинхронный email + Mailpit ([ADR-003](../adr/ADR-003-async-email.md)):** уведомление пользователя при закрытой вкладке без усложнения инфраструктуры постоянными WebSocket-соединениями и внешними брокерами.

---

## 4. Модель данных и миграции

Схема базы данных полностью управляется Flyway (`spring.jpa.hibernate.ddl-auto=validate`):
- `V1__create_users_table.sql` — таблица `users` (`email UNIQUE`, `role IN ('CITIZEN', 'EMPLOYEE')`).
- `V2__create_catalogs_and_seed.sql` — справочники `categories` (4 категории) и `districts` (5 вымышленных районов).
- `V3__create_service_requests_table.sql` — таблица `service_requests` со связями `citizen_id`, `employee_id`, `category_id`, `district_id`, `version` и базовыми индексами по `citizen_id` и `employee_id`.
- `V4__create_attachments_table.sql` — таблица `attachments` (`request_id UNIQUE FK ON DELETE CASCADE`, `storage_key UNIQUE`, `mime_type IN ('image/jpeg', 'image/png')`, `size_bytes <= 5242880`).
- `V5__add_requests_status_district_created_at_index.sql` — отдельный составной индекс `(status, district_id, created_at DESC)` для ускорения фильтрации очереди.

---

## 5. REST API и бизнес-логика

Реализованы и документированы в OpenAPI/Swagger (`/swagger-ui/index.html`, `/v3/api-docs`) все 14 маршрутов `/api`:
- Аутентификация и профиль: `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/me`.
- Справочники: `GET /api/categories`, `GET /api/districts`.
- Обращения: `GET /api/requests`, `GET /api/requests/{id}`, `POST /api/requests`, `PUT /api/requests/{id}`, `DELETE /api/requests/{id}`.
- Обработка: `POST /api/requests/{id}/assign`, `PATCH /api/requests/{id}/status`.
- Вложения: `POST /api/requests/{id}/attachment`, `GET /api/requests/{id}/attachment`.

**Трассировка сквозного запроса (пример для защиты — `PATCH /api/requests/42/status`):**
1. Браузер (React `RequestDetailPage`) отправляет `PATCH /api/requests/42/status` с заголовком `Authorization: Bearer <JWT>` через Nginx reverse proxy (`/api/` -> `backend:8080`).
2. `JwtAuthenticationFilter` валидирует подпись и срок действия HS256-токена, загружает пользователя из `UserRepository` и помещает `AuthenticatedUser` в `SecurityContext`.
3. `ServiceRequestController` валидирует `UpdateStatusRequestDto` (`@Valid`) и делегирует в `ServiceRequestServiceImpl#updateStatus`.
4. В рамках `@Transactional` сервис проверяет роль `EMPLOYEE`, факт назначения текущего сотрудника, допустимость перехода по `RequestStatus#canTransitionTo`, наличие `resolutionNote` при `REJECTED`, обновляет статус и вызывает `saveAndFlush` (проверка `@Version`).
5. Публикуется `RequestStatusChangedEvent`; после успешного `COMMIT` в PostgreSQL `RequestNotificationListener` в пуле `notificationTaskExecutor` асинхронно отправляет письмо в Mailpit с до 3 попыток.

---

## 6. Frontend-инженерия (React + TypeScript)

Реализованы все 6 маршрутов (`/login`, `/register`, `/requests`, `/requests/new`, `/requests/:id`, `/staff`):
- Хранение JWT исключительно в памяти (`AuthContext`), автоматический сброс сессии при HTTP 401.
- Серверные поиск, фильтрация, сортировка и пагинация без подмены API моками.
- Понятная обработка частичного успеха: если заявка создана, а загрузка фото завершилась ошибкой, пользователь перенаправляется на карточку с предупреждением и может повторить загрузку.
- Загрузка фото на карточке через `fetch` с `Authorization: Bearer` и `URL.createObjectURL` (без передачи токена в URL) с освобождением ресурса при размонтировании.
- Адаптивность (360–1280 px, контейнерный запрос `@container` для таблицы), доступность с клавиатуры, семантические теги, `aria-invalid`, `aria-live`, текстовые подписи статусов.

---

## 7. Безопасность, тестирование и качество кода

Подробные отчёты сохранены в `docs/evidence/`:
- **Тестирование ([TEST_RESULTS.md](../evidence/TEST_RESULTS.md)):** реализованы все 15 сценариев `T01`–`T15` + дополнительные проверки (включая многопоточный тест конкурентного назначения `T09` и тест недоступности SMTP `T15`), а также 9 быстрых unit-тестов.
- **Линтеры и сборка:** Checkstyle (`0 violations`), ESLint (`0 errors, 0 warnings`), `tsc -b && vite build` успешно.
- **Self-Review ([CODE_REVIEW.md](../evidence/CODE_REVIEW.md)):** зафиксированы реальные найденные и устранённые недочёты.
- **OWASP и A11y ([SECURITY_AND_A11Y_REVIEW.md](../evidence/SECURITY_AND_A11Y_REVIEW.md)):** контроль доступа на сервере, BCrypt, Bearer JWT без cookies (обоснование CSRF), CORS whitelist, защита от SQL-инъекций, XSS и Path Traversal, проверка magic bytes вложений.

---

## 8. Производительность, развёртывание и CI/CD

- **Развёртывание:** `backend/Dockerfile`, `frontend/Dockerfile` (+ Nginx), `docker-compose.yml` (PostgreSQL, Mailpit, backend, frontend, persistent volumes, health checks), `.env.example`, `README.md`, `LICENSE`.
- **CI:** `.github/workflows/ci.yml` запускает на каждый push/PR в `main`: `./mvnw verify -B` (Checkstyle + unit + PostgreSQL Testcontainers) и `npm ci && npm run lint && npm run build`.
- **Производительность ([PERFORMANCE_BENCHMARK.md](../evidence/PERFORMANCE_BENCHMARK.md)):** подготовлен изолированный воспроизводимый пакет `scripts/benchmark/seed_10k_requests.sql` + `scripts/benchmark/run-benchmark.ps1` для сравнения p95 и `EXPLAIN (ANALYZE, BUFFERS)` на 10 000 заявках до/после составного индекса `V5`.

---

## 9. Известные ограничения и дальнейшее развитие

1. **Локальное хранилище вложений:** файлы хранятся на одном Docker volume; для нескольких реплик backend потребуется переход на S3-совместимое объектное хранилище.
2. **Доставка email при аварийном падении JVM:** очередь `@Async` хранится в оперативной памяти; для гарантированной доставки требуется паттерн Transactional Outbox.
3. **Сессия в памяти клиента:** перезагрузка вкладки сбрасывает JWT (допустимо для MVP); в production можно добавить защищённый механизм refresh-токенов.
4. **Невыполненные на текущей машине проверки из-за неактивного Docker daemon:** фактический локальный прогон Testcontainers, `docker compose up --build`, замер `run-benchmark.ps1` и прогон GitHub Actions CI необходимо выполнить после запуска Docker Desktop и push в GitHub.

---

## 10. Индивидуальный вклад, источники и декларация ИИ

- **Индивидуальный вклад:** индивидуальная разработка (100% — проектирование, backend, миграции, frontend, тесты, Docker/CI, документация и честный self-review).
- **Сторонние библиотеки и источники:** указаны в [README.md](../../README.md) (Spring Boot, PostgreSQL, Flyway, JJWT, springdoc-openapi, Testcontainers, React, Vite, Nginx, Mailpit); стилистическим ориентиром структуры Java-слоёв выступал собственный репозиторий автора `RamazanMamyrbek/SkillMate-backend`.
- **Декларация использования ИИ:** при разработке и подготовке документации использовался ИИ-ассистент для генерации шаблонного кода, тестов, конфигураций Docker/CI и структурирования документации; весь код, архитектурные решения, ограничения безопасности и бизнес-правила проверены, адаптированы под ТЗ CityFix и валидированы автором.
