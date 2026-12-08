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

- **Backend Checkstyle (`.\mvnw.cmd checkstyle:check`):** `0 Checkstyle violations` (включая `src/main` и `src/test`).
- **Backend компиляция (`.\mvnw.cmd test-compile`):** успешно (Java 21 LTS, Spring Boot 3.5.3).
- **Backend unit-тесты (`.\mvnw.cmd test -Dtest=*Test,!*IntegrationTest`):** 9/9 passed, 0 failures, 0 errors.
- **Frontend ESLint (`npm run lint`):** 0 errors, 0 warnings.
- **Frontend TypeScript + Vite build (`npm run build`):** `tsc -b && vite build` успешно, production bundle собран.

## 3. Статус интеграционных тестов Testcontainers

На рабочей станции во время сборки Docker Desktop daemon не был запущен (`npipe:////./pipe/dockerDesktopLinuxEngine` недоступен), поэтому интеграционные тесты (`*IntegrationTest`) компилируются и готовы к выполнению, но **фактический прогон Testcontainers** требуется выполнить при запущенном Docker Engine локально (`cd backend && .\mvnw.cmd verify`) и в GitHub Actions CI (`.github/workflows/ci.yml`). Ложные прогоны не фиксируются.
