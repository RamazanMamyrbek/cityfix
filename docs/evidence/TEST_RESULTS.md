# Отчёт о тестировании и статическом анализе (CityFix)

## 1. Покрытие 15 обязательных сценариев (T01–T15)

| ID | Сценарий | Тестовый класс и метод | Тип теста |
|---|---|---|---|
| T01 | Валидная регистрация → 201, CITIZEN, BCrypt | `AuthIntegrationTest#t01ValidRegistrationCreatesCitizenWithHashedPassword` | MockMvc + Testcontainers PostgreSQL |
| T02 | Повторный email → 409 | `AuthIntegrationTest#t02DuplicateEmailRegistrationReturnsConflict` | MockMvc + Testcontainers PostgreSQL |
| T03 | Неверный пароль → 401 | `AuthIntegrationTest#t03WrongPasswordLoginReturnsUnauthorized` | MockMvc + Testcontainers PostgreSQL |
| T04 | Создание заявки → 201, NEW, автор из токена | `ServiceRequestCrudIntegrationTest#t04CreateValidRequestSetsNewAndOwnerFromToken` | MockMvc + Testcontainers PostgreSQL |
| T05 | Невалидные поля → 400 + `fieldErrors` | `ServiceRequestCrudIntegrationTest#t05InvalidFieldsReturnBadRequestWithFieldErrors` | MockMvc + Testcontainers PostgreSQL |
| T06 | Чтение чужой заявки → 403, список ограничен | `ServiceRequestCrudIntegrationTest#t06CitizenCannotReadAnotherCitizensRequestAndListIsScoped` | MockMvc + Testcontainers PostgreSQL |
| T07 | Житель меняет статус / назначает → 403 | `ServiceRequestWorkflowIntegrationTest#t07CitizenCannotChangeStatusOrAssign` | MockMvc + Testcontainers PostgreSQL |
| T08 | Сотрудник берёт заявку → 200, ACCEPTED | `ServiceRequestWorkflowIntegrationTest#t08EmployeeClaimsRequestAndCitizenCannotModifyAfterClaim` | MockMvc + Testcontainers PostgreSQL |
| T09 | Конкурирующее назначение 2 сотрудников → 200 и 409 | `ServiceRequestWorkflowIntegrationTest#t09CompetingEmployeeAssignmentsHaveSingleWinnerAndOneConflict` | Многопоточный MockMvc + Testcontainers PostgreSQL |
| T10 | Допустимые переходы + обязательное пояснение отказа | `ServiceRequestWorkflowIntegrationTest#t10ValidTransitionsReachResolvedAndRejectionRequiresNote` | MockMvc + Testcontainers PostgreSQL |
| T11 | Недопустимый переход → 409 | `ServiceRequestWorkflowIntegrationTest#t11InvalidTransitionReturnsConflict` | MockMvc + Testcontainers PostgreSQL |
| T12 | Неподдерживаемый тип файла (подмена имени) → 415 | `AttachmentIntegrationTest#t12UnsupportedFileTypeReturns415EvenWithSpoofedFilename` | MockMvc + Testcontainers PostgreSQL |
| T13 | Фильтр по району на списке | `ServiceRequestCrudIntegrationTest#t13DistrictFilterReturnsOnlyMatchingRequests` | MockMvc + Testcontainers PostgreSQL |
| T14 | Изменение чужой назначенной заявки сотрудником → 403 | `ServiceRequestWorkflowIntegrationTest#t14DifferentEmployeeCannotUpdateAssignedRequest` | MockMvc + Testcontainers PostgreSQL |
| T15 | Сбой SMTP не откатывает статус, ограниченные ретраи | `NotificationFailureIntegrationTest#t15SmtpFailureDoesNotRollbackStatusChangeAndRetriesBoundedTimes` | MockMvc + Testcontainers PostgreSQL + MockitoBean |

Дополнительные проверки:
- `CityFixApplicationIntegrationTest`: `/actuator/health`, `/v3/api-docs`, `/swagger-ui/index.html`.
- `AuthIntegrationTest`: `/api/me` для обеих ролей, 401 без токена и с невалидным токеном.
- `AttachmentIntegrationTest`: размер > 5 МБ → 413, повторная загрузка → 409, доступ чужого жителя → 403, удаление файла с диска при удалении заявки.
- Unit-тесты без внешних зависимостей: `OpenApiConfigTest`, `JwtServiceTest`, `RequestStatusTest`, `ImageContentTypeDetectorTest`, `EmailNotificationServiceTest` (9 тестов).

## 2. Фактические результаты локальных проверок

Дата прогона: 2026-12-08 (Java 21.0.12 LTS, Docker Desktop / Engine 29.8.0, Node.js 22.14.0).

- **Backend полная проверка (`cd backend && .\mvnw.cmd verify`):** **BUILD SUCCESS** за 01:01 мин:
  - Checkstyle: `0 Checkstyle violations` (`src/main` и `src/test`).
  - Всего выполнено тестов: **33 из 33 пройдены** (`Failures: 0, Errors: 0, Skipped: 0`), включая 24 интеграционных теста с реальным PostgreSQL 16 (`postgres:16-alpine` через Testcontainers) и 9 unit-тестов:
    - `AuthIntegrationTest` — 5/5 (T01, T02, T03, `/api/me`, 401 без/с невалидным токеном)
    - `ServiceRequestCrudIntegrationTest` — 6/6 (T04, T05, T06, T13, справочники, PUT/DELETE)
    - `ServiceRequestWorkflowIntegrationTest` — 6/6 (T07, T08, многопоточный T09, T10, T11, T14)
    - `AttachmentIntegrationTest` — 3/3 (T12, лимит > 5 МБ 413, дубль 409, доступ 403, очистка файла)
    - `NotificationFailureIntegrationTest` — 1/1 (T15 — сбой SMTP не откатывает статус, 3 повтора)
    - `CityFixApplicationIntegrationTest` — 3/3 (`/actuator/health`, `/v3/api-docs`, `/swagger-ui/index.html`)
    - Unit-тесты (`OpenApiConfigTest`, `JwtServiceTest`, `RequestStatusTest`, `ImageContentTypeDetectorTest`, `EmailNotificationServiceTest`) — 9/9.
- **Frontend ESLint (`npm run lint`):** 0 errors, 0 warnings.
- **Frontend TypeScript + Vite build (`npm run build`):** `tsc -b && vite build` успешно, production bundle собран.

## 3. Дефекты, выявленные и исправленные при реальном прогоне Testcontainers

1. **Docker Engine 29.8.0 (MinAPI 1.40) + Testcontainers 1.21.2:** добавлен `backend/src/test/resources/docker-java.properties` (`api.version=1.44`).
2. **Actuator `MailHealthIndicator` ронял `/actuator/health` в 503 при недоступном SMTP:** отключён (`management.health.mail.enabled: false`), чтобы сбой SMTP не выводил из строя API и контейнер (согласно T15).
3. **Валидация `@Email` до нормализации пробелов в `RegisterRequestDto` / `LoginRequestDto`:** добавлен компактный конструктор с `.trim()`, чтобы пробелы по краям email корректно нормализовались до Bean Validation.

## 4. Статус GitHub Actions CI

Workflow `.github/workflows/ci.yml` настроен и повторяет локально проверенные команды (`./mvnw verify -B`, `npm ci && npm run lint && npm run build`); фактический запуск в GitHub Actions произойдёт после `git push` в удалённый репозиторий.
