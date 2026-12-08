# CityFix — Презентация к защите (12 слайдов)

Рекомендуемый тайминг по требованиям курса: ~10 мин архитектура и результаты, ~5 мин живая демонстрация, 5–10 мин вопросы.

---

## Слайд 1. Титульный
- **CityFix — City Service Request and Maintenance Tracking Portal**
- Дисциплина: Advanced Web Technologies (Capstone Project, тема № 8)
- Автор: Ramazan Mamyrbek
- Стек: Java 21 · Spring Boot 3.5 · PostgreSQL 16 · React 19 · Docker Compose · GitHub Actions

## Слайд 2. Проблема и цель MVP
- **Проблема:** жителям неудобно сообщать о городских неисправностях и узнавать статус; у службы нет защищённой очереди без дублирующего назначения.
- **Заинтересованные стороны:** житель (`CITIZEN`), сотрудник (`EMPLOYEE`), руководство.
- **Границы MVP:** 2 роли, 5 сущностей, 14 REST API, 6 маршрутов UI, фото (≤ 5 МБ), асинхронные email-уведомления. Без карт/GPS, микросервисов, брокеров и админки.

## Слайд 3. Пользовательские сценарии и Workflow
- Жизненный цикл заявки:
  `NEW -> ACCEPTED -> IN_PROGRESS -> RESOLVED`
  (`ACCEPTED` / `IN_PROGRESS -> REJECTED` с обязательным `resolutionNote`).
- `NEW` без исполнителя → владелец может редактировать/удалять/добавлять фото.
- Самостоятельное взятие сотрудником (`POST /assign`) атомарно переводит `NEW -> ACCEPTED` с защитой от гонки через `@Version` (409 при конфликте).

## Слайд 4. Архитектура и выбор технологий (ADR)
- **Диаграмма:** React SPA (Nginx) → Spring Boot (модульный монолит) → PostgreSQL 16 + Private Volume + Mailpit.
- **ADR-001:** модульный монолит вместо микросервисов (ACID, низкая сложность, единая безопасность).
- **ADR-002:** PostgreSQL вместо NoSQL (FK, CHECK-ограничения, Flyway, `EXPLAIN ANALYZE`).
- **ADR-003:** async email (`AFTER_COMMIT`) вместо WebSocket (доставка при закрытом браузере, проще инфраструктура).

## Слайд 5. Модель данных и миграции Flyway
- 5 таблиц: `users`, `categories`, `districts`, `service_requests` (`@Version`), `attachments` (`1:0..1`).
- 5 неизменяемых миграций `V1`–`V5` (`ddl-auto: validate`).
- Индексы: `citizen_id`, `employee_id` и отдельный составной индекс `(status, district_id, created_at DESC)`.

## Слайд 6. REST API и трассировка запроса
- 14 документированных endpoints в OpenAPI/Swagger (`/swagger-ui/index.html`) с Bearer JWT.
- Централизованный формат ошибок (`status`, `message`, `fieldErrors`), коды 400/401/403/404/409/413/415.
- Трассировка: `RequestDetailPage -> Nginx /api -> JwtAuthenticationFilter -> ServiceRequestController -> ServiceRequestServiceImpl (@Transactional) -> PostgreSQL -> RequestNotificationListener -> Mailpit`.

## Слайд 7. Frontend-инженерия и доступность (A11y)
- 6 маршрутов: `/login`, `/register`, `/requests`, `/requests/new`, `/requests/:id`, `/staff`.
- JWT хранится только в памяти (`AuthContext`), обработка 401/403, loading/error/empty states, частичный успех при ошибке фото.
- Семантика, клавиатурная навигация, `aria-invalid`, `aria-live`, текстовые статусы, адаптация 360 px / 1280 px (`@container`).

## Слайд 8. Безопасность (OWASP)
- Контроль ролей и владения на сервере (выборка `CITIZEN` ограничена в SQL, клиентские `role`/`citizenId` игнорируются).
- BCrypt + HS256 JWT (секрет из env ≥ 32 байт), CORS whitelist, обоснованное отключение CSRF (нет auth-cookies).
- Защита загрузок: проверка magic bytes JPEG/PNG, случайный UUID-ключ, защита от Path Traversal, `X-Content-Type-Options: nosniff`, авторизованная выдача.

## Слайд 9. Асинхронные уведомления (Advanced Feature)
- Событие `RequestStatusChangedEvent` публикуется в транзакции и обрабатывается строго `AFTER_COMMIT` в отдельном пуле `notificationTaskExecutor`.
- Ограниченные повторы (до 3 попыток); сбой SMTP логируется и **не откатывает** статус в БД (подтверждено тестом T15).
- Локальная проверка писем через Mailpit (`http://localhost:8025`).

## Слайд 10. Тестирование, качество кода и CI
- Полный прогон `mvnw verify` с PostgreSQL 16 Testcontainers: **33/33 тестов пройдено (0 failures, 0 errors)**, покрыты все `T01`–`T15` (включая многопоточный `T09` и SMTP-сбой `T15`) + 9 unit-тестов.
- Checkstyle (`0 violations`), ESLint (`0 errors, 0 warnings`), все 4 контейнера Docker Compose `healthy`.
- GitHub Actions CI (`.github/workflows/ci.yml`): сборка, линтеры и тесты backend + frontend.

## Слайд 11. Производительность, масштабирование и ограничения
- Замер на 10 000 заявках (`scripts/benchmark/run-benchmark.ps1`, 20 warmup + 100 measured, ответ 11.6 КБ):
  - **До индекса:** `Seq Scan + Sort`, 304 buffers, SQL `11.889 мс`, API **`p95 = 142.09 мс`**.
  - **После индекса `V5 (status, district_id, created_at DESC)`:** `Index Scan`, 10 buffers, SQL `0.309 мс` (**−97.4%**), API **`p95 = 90.41 мс`** (**−36.4%**).
- Ограничения MVP: локальный volume для фото, in-memory async очередь (риск потери письма при падении JVM), JWT в памяти сбрасывается при F5.
- Путь масштабирования: stateless реплики backend, S3-хранилище, Transactional Outbox, кеширование справочников.

## Слайд 12. Сценарий 5-минутной живой демонстрации (EP-10.05)
1. Показать `docker compose ps` (все 4 контейнера `healthy`) и `README.md`.
2. Регистрация жителя на `/register` → вход на `/login` → создание заявки с фото на `/requests/new`.
3. Вход вторым окном под сотрудником → фильтрация по району на `/staff` → «Взять в работу» (`NEW -> ACCEPTED`) → открыть карточку → `IN_PROGRESS` → `RESOLVED`.
4. Открыть Mailpit (`:8025`) и показать полученные письма жителю.
5. Показать Swagger UI (`:8080/swagger-ui/index.html`) — защищённый endpoint (401 без токена, 200 с Bearer) и результаты тестов / CI / benchmark.
