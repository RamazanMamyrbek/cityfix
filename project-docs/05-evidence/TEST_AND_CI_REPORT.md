# 5.1. Отчёт о тестировании, качестве кода и CI

## 1. Стратегия тестирования

Проект проверяется на трёх уровнях:
1. **Unit-тесты (JUnit 5)** — проверяют чистую бизнес-логику без поднятия БД (генерация/валидация JWT, таблица переходов статусов, детектор сигнатур JPEG/PNG, логика повторов отправки email, экранирование и защита от формул при CSV-экспорте).
2. **Интеграционные тесты (MockMvc + PostgreSQL Testcontainers)** — поднимают реальный контейнер `postgres:16-alpine`, применяют все миграции Flyway (`V1`–`V7`) и прогоняют HTTP-запросы через полный стек Spring Security → Controller → Service → JPA → PostgreSQL. Перед каждым тестом база очищается через `TRUNCATE ... RESTART IDENTITY CASCADE` в `AbstractIntegrationTest`, поэтому тесты не зависят от порядка запуска.
3. **Статический анализ и сборка** — Checkstyle 10.26.1 для Java (включая тестовый код), ESLint 9 и TypeScript `tsc -b` + Vite production build для фронтенда.

---

## 2. Реестр автотестов (всего 42 теста в 14 классах)

| Класс теста | Тип | Кол-во | Что проверяет |
|---|---|---|---|
| `CityFixApplicationIntegrationTest` | Integration | 3 | Поднятие контекста, миграции Flyway `V1`–`V7`, `/actuator/health`, справочники `/api/categories` и `/api/districts` |
| `AuthIntegrationTest` | Integration | 5 | Регистрация `CITIZEN` (включая trim пробелов в email), дубль email (`409`), невалидные данные (`400`), вход и `/api/me`, неверный пароль (`401`), запрет доступа без токена |
| `AdminUsersIntegrationTest` | Integration | 4 | Полный CRUD пользователей единственным `ADMIN`, инвариант одного администратора в API и БД (`409` / unique index), запрет не-админам (`403`), запрет удаления пользователя со связанными заявками (`409`) |
| `ServiceRequestCrudIntegrationTest` | Integration | 6 | Создание заявки жителем, запрет создания сотрудником (`403`), изоляция списка жителя (видит только свои), запрет чужого `GET`/`PUT`/`DELETE` (`403`), редактирование и удаление `NEW`, фильтрация по району, статусу и поиску, защита от `size > 100` и невалидного `sort` |
| `ServiceRequestWorkflowIntegrationTest` | Integration | 6 | Взятие заявки сотрудником (`NEW → ACCEPTED`), **конкурирующее взятие двумя сотрудниками** (один `200`, второй `409`), запрет смены статуса неназначенным сотрудником (`403`), полный цикл `ACCEPTED → IN_PROGRESS → RESOLVED`, запрет перехода из `RESOLVED` (`409`), обязательный комментарий при `REJECTED` (`400` без комментария) |
| `ServiceRequestEnhancementsIntegrationTest` | Integration | 3 | Автоматическая запись полной истории статусов (`GET /history`), агрегация статистики дашборда (`GET /stats`) и запрет для жителя (`403`), смена приоритета (`PATCH /priority`), сортировка по приоритету и CSV-экспорт (`GET /export`) |
| `AttachmentIntegrationTest` | Integration | 3 | Загрузка валидного PNG, авторизованное скачивание, запрет скачивания чужим жителем (`403`), отклонение поддельного файла с расширением `.jpg` (`400`), ограничение 1 файл на заявку (`409`), очистка файла на диске при удалении заявки |
| `NotificationFailureIntegrationTest` | Integration | 1 | При отказе SMTP-сервера смена статуса заявки **не откатывается** (`200 OK`), уведомление делает 3 попытки и фиксирует ошибку в лог |
| `JwtServiceTest` | Unit | 2 | Генерация/разбор валидного токена, отклонение подделанного или просроченного JWT |
| `RequestStatusTest` | Unit | 2 | Корректные и запрещённые переходы конечного автомата статусов |
| `ImageContentTypeDetectorTest` | Unit | 2 | Определение JPEG/PNG по magic bytes и отклонение текстовых/бинарных подделок |
| `EmailNotificationServiceTest` | Unit | 2 | Повтор отправки при временном сбое SMTP и остановка после `maxAttempts` |
| `ServiceRequestCsvExporterTest` | Unit | 2 | Корректный UTF-8 BOM, экранирование кавычек/запятых, нейтрализация опасных формул (`=`, `+`, `-`, `@`) |
| `OpenApiConfigTest` | Unit | 1 | Наличие конфигурации Bearer JWT и метаданных OpenAPI |
| **ИТОГО** | **8 Integration + 6 Unit** | **42** | **Checkstyle 0, ESLint 0, 0 ошибок** |

---

## 3. Результаты локальных проверок и GitHub Actions CI

### Локальный прогон
- **Backend:** `.\mvnw.cmd verify -DrunOrder=reversealphabetical`
  - Checkstyle (`maven-checkstyle-plugin:3.6.0`): **0 нарушений**
  - Тесты: **Tests run: 42, Failures: 0, Errors: 0, Skipped: 0** (требуется запущенный Docker для Testcontainers)
- **Frontend:** `npm run lint` и `npm run build`
  - ESLint 9: **0 ошибок, 0 предупреждений**
  - TypeScript (`tsc -b`) + Vite build: **успешно**

### GitHub Actions CI (`.github/workflows/ci.yml`)
Пайплайн автоматически запускается на каждый `push` и `pull_request` в `main` и состоит из двух независимых джоб:
1. `Backend Build, Checkstyle & Tests (Java 21 + Testcontainers)` — **success**
2. `Frontend ESLint & Production Build (Node 22)` — **success**

**Подтверждённый зелёный прогон CI:**
- Коммит: `7d4ec67`
- Run URL: https://github.com/RamazanMamyrbek/cityfix/actions/runs/48077445602

---

## 4. Пример найденной и исправленной проблемы в ходе CI (Code Quality Evidence)

Во время прогона на Linux-раннере GitHub Actions выявилась плавающая ошибка: при другом порядке запуска классов 5 тестов в `AuthIntegrationTest` падали с нарушением внешнего ключа `service_requests_citizen_id_fkey`, так как очистка выполняла только `userRepository.deleteAll()`.

**Исправление (коммит `7d4ec67`):** очистка БД вынесена в единый метод `@BeforeEach` в `AbstractIntegrationTest` через `TRUNCATE TABLE attachments, request_status_history, service_requests, users RESTART IDENTITY CASCADE`. Повторная проверка с обратным порядком тестов (`-DrunOrder=reversealphabetical`) и в GitHub Actions подтвердила стабильный проход всех 38 тестов.
