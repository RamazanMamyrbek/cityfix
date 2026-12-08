# Чек-лист Code Review / Self-Review (CityFix)

**Тип проверки:** самостоятельный инженерный аудит (self-review), выполненный автором проекта в рамках индивидуальной разработки (честно помечено согласно разделу 16 ТЗ и AGENTS.md).

## Проверенные критерии

| Область | Статус | Фактические замечания и исправления |
|---|---|---|
| Соответствие ТЗ (2 роли, 5 таблиц, 14 API, 6 маршрутов) | Проверено | Все 14 маршрутов `/api/**` и 6 маршрутов React сверены с разделом 5 и 7 ТЗ. Лишние роли (`ADMIN`, `DISPATCHER`) и инфраструктура не добавлены. |
| Разделение слоёв (тонкие контроллеры, сервисы, репозитории, DTO) | Проверено | Контроллеры не обращаются к репозиториям и не содержат бизнес-логики; все DTO — неизменяемые Java `record`. |
| Checkstyle конфигурация | Исправлено | При первой сборке Maven выдал предупреждение на параметры `failsOnViolation`/`encoding` в `maven-checkstyle-plugin 3.6.0`; исправлено на `failOnViolation` и `inputEncoding`. Итог: 0 нарушений. |
| Совместимость Spring Data JPA Specification | Исправлено | Метод `Specification.unrestricted()` не поддерживается в выбранной версии Spring Data JPA; заменён на нейтральный предикат `(root, query, cb) -> cb.conjunction()`. |
| N+1 запросы при выдаче списка заявок | Предотвращено | Использован `@EntityGraph(attributePaths = {"citizen", "employee", "category", "district"})` и пакетный запрос `AttachmentRepository#findRequestIdsWithAttachments(ids)`. |
| Транзакционная целостность и конкурентность | Проверено | Поле `@Version` на `ServiceRequest`, `saveAndFlush` внутри `@Transactional`, перевод `OptimisticLockingFailureException` в HTTP 409; очистка файла вложения и отправка email выполняются строго `AFTER_COMMIT`. |
| Чистота репозитория и секреты | Исправлено | Обнаружен и удалён из индекса Git сгенерированный `frontend/tsconfig.tsbuildinfo`, добавлено правило `*.tsbuildinfo` в `.gitignore`. Добавлены `.dockerignore` для `backend/` и `frontend/` (сокращение build context frontend с 89 МБ до 1.3 КБ). Проверено отсутствие захардкоженных паролей и JWT-секретов в `application.yaml` и `docker-compose.yml`. |
| ESLint и TypeScript strict | Исправлено | Добавлен `src/vite-env.d.ts` для типизации `import.meta.env`; убран неиспользуемый экспорт `getStatusLabel` из `StatusBadge.tsx` для соответствия `react-refresh/only-export-components`. Итог: 0 ошибок и 0 предупреждений. |
| Устойчивость healthcheck и нормализация email | Исправлено | При прогоне Testcontainers обнаружено, что `MailHealthIndicator` переводил `/actuator/health` в 503 при недоступном SMTP, а `@Email` отклонял пробелы до нормализации. Отключён `management.health.mail.enabled: false`, добавлено `.trim()` в компактных конструкторах `RegisterRequestDto`/`LoginRequestDto`, добавлен `docker-java.properties` (`api.version=1.44`) для совместимости с Docker Engine 29. |
