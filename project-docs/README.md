# Пакет документации проекта CityFix

Эта папка содержит все материалы для сдачи и защиты курсового проекта по дисциплине **Advanced Web Technologies** (тема № 8 — *City Service Request and Maintenance Tracking Portal*).

## Навигация по документам

| Раздел | Файл | Что внутри |
|---|---|---|
| **1. Требования** | [01-requirements-and-scope.md](01-requirements-and-scope.md) | Проблема, роли, пользовательские истории, критерии приёмки, бизнес-правила и нефункциональные требования |
| **2. Архитектура** | [02-architecture-and-diagrams.md](02-architecture-and-diagrams.md) | Диаграммы Context, Component, Deployment, ER-модель БД (`V1`–`V7`), жизненный цикл статусов и путь запроса |
| **3. Архитектурные решения (ADR)** | [ADR-001](03-adr/ADR-001-modular-monolith.md), [ADR-002](03-adr/ADR-002-postgresql-flyway.md), [ADR-003](03-adr/ADR-003-async-email-mailpit.md) | Сравнение альтернатив: монолит vs микросервисы, PostgreSQL vs NoSQL, async email vs брокер сообщений |
| **4. API и база данных** | [API_REFERENCE.md](04-api-and-database/API_REFERENCE.md), [openapi.json](04-api-and-database/openapi.json) | Описание всех 23 REST-эндпоинтов (включая `/api/admin/users`), примеры JSON/CSV, коды ошибок и OpenAPI 3 |
| **5. Доказательства качества** | [TEST_AND_CI_REPORT.md](05-evidence/TEST_AND_CI_REPORT.md) | 42 автотеста (JUnit + MockMvc + PostgreSQL Testcontainers), Checkstyle, ESLint и GitHub Actions CI |
| | [SECURITY_AND_A11Y_REVIEW.md](05-evidence/SECURITY_AND_A11Y_REVIEW.md) | Проверка по OWASP Top 10, матрица прав доступа, защита от XSS/SQLi/CSV-инъекций и доступность UI |
| | [PERFORMANCE_BENCHMARK.md](05-evidence/PERFORMANCE_BENCHMARK.md) | Замеры на 10 000 заявках: `EXPLAIN ANALYZE` и `p95` до и после составного индекса |
| | [DEPLOYMENT_AND_DEMO_GUIDE.md](05-evidence/DEPLOYMENT_AND_DEMO_GUIDE.md) | Запуск в Docker Compose, healthcheck-проверки, тестовые учётки и сценарий 5-минутного демо |
| **6. Технический отчёт** | [CityFix Technical Report.docx](CityFix%20Technical%20Report.docx) | Итоговый отчёт в формате Word (12 разделов, классическое оформление, схемы, библиотеки, вклад и декларация ИИ) |
| **7. Материалы для защиты** | [CityFix Presentation.pptx](07-defense/CityFix%20Presentation.pptx) | Минималистичная презентация из 10 слайдов со встроенными схемами |
| | [PRESENTATION_SLIDES.md](07-defense/PRESENTATION_SLIDES.md) | Текст слайдов и заметки докладчика |
| | [DEFENSE_QA_CHEATSHEET.md](07-defense/DEFENSE_QA_CHEATSHEET.md) | План живого показа и ответы на частые технические вопросы комиссии |

## Быстрый запуск проекта

```bash
cp .env.example .env
# Задайте POSTGRES_PASSWORD, JWT_SECRET (>= 32 символов) и пароли демо-пользователей в .env
docker compose up --build -d
```

После запуска:
- Веб-интерфейс: `http://localhost:3000`
- Backend API / Swagger UI: `http://localhost:8080/swagger-ui.html`
- Mailpit (перехват писем): `http://localhost:8025`
- Healthcheck: `http://localhost:8080/actuator/health`
