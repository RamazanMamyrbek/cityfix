# Шпаргалка для устной защиты (практический показ + Q&A)

По разделу 9 `Advanced Web Exam.pdf` на защите нужно не только показать слайды и демо, но и уметь выполнить **5 практических проверок** и ответить на технические вопросы. Ниже — готовые команды и короткие, точные ответы.

---

## Часть 1. Пять обязательных практических проверок

### 1. Запустить автотесты вживую
```powershell
cd backend
.\mvnw.cmd verify
```
Что показать:
- `checkstyle:check` — **0 нарушений**;
- `Tests run: 42, Failures: 0, Errors: 0, Skipped: 0`;
- Дополнительно открыть в браузере зелёный прогон GitHub Actions.

### 2. Объяснить один защищённый API-эндпоинт
Удобнее всего показать `PATCH /api/requests/{id}/status` (`ServiceRequestController.java` + `ServiceRequestServiceImpl.java`):
1. `JwtAuthenticationFilter` читает заголовок `Authorization: Bearer ...`, проверяет подпись `HS256` и срок действия, кладёт пользователя в `SecurityContext`.
2. `@PreAuthorize("hasRole('EMPLOYEE')")` отсекает жителей с кодом `403`.
3. `@Valid` проверяет DTO `UpdateStatusRequestDto`.
4. Внутри `@Transactional` сервис загружает заявку, проверяет:
   - назначен ли именно этот сотрудник (`employee.id == currentUser.id`, иначе `403`);
   - разрешён ли переход статуса по `RequestStatus.canTransitionTo(...)` (иначе `409`);
   - есть ли комментарий при `REJECTED` (иначе `400`).
5. Обновляет заявку (Hibernate автоматически проверяет и увеличивает `@Version`), записывает строку в `request_status_history` и публикует `RequestNotificationEvent`.
6. После `COMMIT` срабатывает асинхронный слушатель и отправляет email жителю через Mailpit.

### 3. Показать доступ к БД и реальные таблицы
```powershell
docker exec -it cityfix-postgres psql -U cityfix -d cityfix -c "\dt"
docker exec -it cityfix-postgres psql -U cityfix -d cityfix -c "SELECT id, title, status, priority, version FROM service_requests ORDER BY id DESC LIMIT 5;"
docker exec -it cityfix-postgres psql -U cityfix -d cityfix -c "SELECT request_id, old_status, new_status, comment, created_at FROM request_status_history ORDER BY id DESC LIMIT 10;"
```
Также можно показать индексы таблицы `service_requests`:
```powershell
docker exec -it cityfix-postgres psql -U cityfix -d cityfix -c "\d service_requests"
```

### 4. Проследить один запрос от UI до БД
Пример — кнопка «Взять в работу» на странице карточки заявки:
1. **UI:** `frontend/src/pages/RequestDetailPage.tsx` вызывает `assignRequest(id)`.
2. **HTTP-клиент:** `frontend/src/api/apiClient.ts` шлёт `POST /api/requests/{id}/assign` с заголовком `Authorization: Bearer <token>` из `AuthContext`.
3. **Proxy:** Nginx в контейнере `cityfix-frontend` (`frontend/nginx.conf`) проксирует `/api/*` на `http://backend:8080`.
4. **Security & Controller:** `JwtAuthenticationFilter` → `ServiceRequestController#assign`.
5. **Service & DB:** `ServiceRequestServiceImpl#assign` в `@Transactional` проверяет `status == NEW && employee == null`, ставит `ACCEPTED` и `employee_id`, пишет запись `NEW → ACCEPTED` в `request_status_history`, коммитит в PostgreSQL.
6. **Async:** `NotificationEventListener` после коммита шлёт письмо в Mailpit.
7. **Ответ:** UI получает обновлённый JSON, перезагружает историю статусов и обновляет бейджи.

### 5. Обсудить один компромисс (Security / Performance trade-off)
Выберите любой из двух (оба сильные и честные):
- **Безопасность — JWT в памяти вместо `localStorage`:** защищает от XSS-кражи токена, но после F5 пользователю приходится войти снова. В продакшене решается через `HttpOnly; Secure; SameSite=Lax` refresh-cookie.
- **Производительность — составной индекс `(status, district_id, created_at DESC)`:** ускорил чтение очереди по SQL в **38.5×** (`11.89 мс → 0.31 мс`) и убрал `Sort`, ценой небольшого замедления `INSERT`/`UPDATE` и дополнительного места под индекс. Так как чтений очереди намного больше, чем записей, компромисс полностью оправдан.

---

## Часть 2. Быстрые ответы на частые вопросы комиссии

**В: Почему модульный монолит, а не микросервисы?**
О: В системе 6 связанных таблиц и нужна строгая транзакционность (обновление заявки + запись истории + блокировка от двойного взятия). Модульный монолит даёт ACID-транзакции без распределённых саг и простой запуск в Docker, при этом код уже разбит на независимые пакеты-модули.

**В: Как защитились от ситуации, когда два сотрудника одновременно нажимают «Взять в работу»?**
О: На сущности `ServiceRequest` стоит `@Version` (оптимистическая блокировка JPA). Hibernate делает `UPDATE ... WHERE id = ? AND version = ?`. Первый запрос успешно обновляет строку и увеличивает `version`, второй получает `OptimisticLockingFailureException`, который `GlobalExceptionHandler` превращает в `409 Conflict`. Это проверено многопоточным тестом в `ServiceRequestWorkflowIntegrationTest`.

**В: Что будет, если почтовый сервер (SMTP) упадёт во время смены статуса?**
О: Ничего страшного для заявки: отправка идёт после `COMMIT` транзакции (`@TransactionalEventListener(AFTER_COMMIT)`) в отдельном `@Async`-потоке. Сервис делает до 3 попыток с паузой 500 мс и пишет ошибку в лог, а заявка остаётся сохранённой. Это покрыто тестом `NotificationFailureIntegrationTest`.

**В: Почему отключили CSRF в Spring Security?**
О: Потому что аутентификация полностью stateless и передаётся через заголовок `Authorization: Bearer`, а не через cookie. Браузер сам не подставляет такой заголовок в сторонних запросах, поэтому CSRF не применим.

**В: Как вы защищаете загрузку файлов?**
О: Проверяем не расширение, а реальные первые байты файла (magic bytes JPEG `FF D8 FF` и PNG `89 50 4E 47`), ограничиваем размер 5 МБ, переименовываем файл в случайный UUID (защита от Path Traversal), храним вне публичной папки и отдаём только через авторизованный endpoint `GET /api/requests/{id}/attachment`.

**В: Почему при ускорении SQL в 38.5× сам HTTP-ответ ускорился только на 36.4%?**
О: Потому что в локальном бенчмарке HTTP-запрос включает работу PowerShell-клиента, проверку JWT и загрузку пользователя, второй запрос `COUNT(*)` для пагинации и сериализацию JSON (~40–50 мс). Но главное — индекс перевёл SQL-поиск из линейного $O(N)$ (`Seq Scan`) в логарифмический $O(\log N)$ (`Index Scan`), поэтому при 100 000+ заявок разница будет уже на порядок больше.

**В: Зачем нужна защита от формул в CSV-экспорте?**
О: Если пользователь введёт в заголовок заявки `=CMD|...` или `+SUM(...)`, Excel может выполнить это как формулу при открытии отчёта (CSV Formula Injection). В `ServiceRequestCsvExporter` значения, начинающиеся с `=`, `+`, `-`, `@`, `\t`, `\r`, экранируются ведущим апострофом `'`.

**В: Как гарантируется, что в системе может быть только один администратор?**
О: На двух уровнях: в `AdminUserServiceImpl` запрещено создавать или назначать роль `ADMIN` (`409 Conflict`), а в PostgreSQL (миграция `V7`) создан частичный уникальный индекс `CREATE UNIQUE INDEX uq_users_single_admin ON users (role) WHERE role = 'ADMIN'`. Даже при прямом запросе в БД второго администратора вставить нельзя — это проверено в `AdminUsersIntegrationTest`.

**В: Почему вы не добавили Kafka, Redis или MinIO?**
О: Для текущей нагрузки они не нужны и только усложнили бы развёртывание и отладку. В отчёте и ADR описано, при каких условиях их стоит подключать в будущем (Outbox/брокер для гарантированной доставки писем, Redis для кеша справочников, S3/MinIO для хранения фото в кластере).
