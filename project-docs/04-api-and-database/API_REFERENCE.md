# 4. Справочник REST API и базы данных

Интерактивная документация доступна при запущенном приложении по адресу `http://localhost:8080/swagger-ui.html`. Статический снимок спецификации OpenAPI 3 сохранён рядом в [openapi.json](openapi.json).

## 4.1. Все 23 эндпоинта API

| № | Метод и путь | Доступ | Назначение | Основные коды ответа |
|---|---|---|---|---|
| 1 | `POST /api/auth/register` | Публичный | Регистрация нового жителя (всегда роль `CITIZEN`) | `201`, `400`, `409` |
| 2 | `POST /api/auth/login` | Публичный | Вход по email и паролю, выдача Bearer JWT (1 час) | `200`, `400`, `401` |
| 3 | `GET /api/me` | Авторизован | Профиль текущего пользователя (`id`, `fullName`, `email`, `role`) | `200`, `401` |
| 4 | `GET /api/categories` | Публичный | Список 4 категорий проблем | `200` |
| 5 | `GET /api/districts` | Публичный | Список 5 районов города | `200` |
| 6 | `POST /api/requests` | `CITIZEN` | Создание новой заявки (статус `NEW`, приоритет `MEDIUM`) | `201`, `400`, `403` |
| 7 | `GET /api/requests` | Авторизован | Список заявок с фильтрами, поиском, сортировкой и пагинацией (`size <= 100`). Житель видит только свои, сотрудник — все | `200`, `400`, `401` |
| 8 | `GET /api/requests/{id}` | Владелец / `EMPLOYEE` | Карточка конкретной заявки | `200`, `403`, `404` |
| 9 | `PUT /api/requests/{id}` | Автор (`CITIZEN`) | Редактирование своей заявки (только если `NEW` и не назначена) | `200`, `400`, `403`, `404`, `409` |
| 10 | `DELETE /api/requests/{id}` | Автор (`CITIZEN`) | Удаление своей заявки (только `NEW`, удаляет и фото на диске) | `204`, `403`, `404`, `409` |
| 11 | `POST /api/requests/{id}/assign` | `EMPLOYEE` | Взять свободную заявку в работу (`NEW` → `ACCEPTED`) | `200`, `403`, `404`, `409` |
| 12 | `PATCH /api/requests/{id}/status` | Назначенный `EMPLOYEE` | Смена статуса по workflow + комментарий (`resolutionNote`) | `200`, `400`, `403`, `404`, `409` |
| 13 | `PATCH /api/requests/{id}/priority` | `EMPLOYEE` | Изменение приоритета (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) для активной заявки | `200`, `400`, `403`, `404`, `409` |
| 14 | `GET /api/requests/{id}/history` | Владелец / `EMPLOYEE` | Хронология всех переходов статусов заявки | `200`, `403`, `404` |
| 15 | `GET /api/requests/stats` | `EMPLOYEE` | Агрегированная статистика для дашборда (по статусам и категориям) | `200`, `403` |
| 16 | `GET /api/requests/export` | `EMPLOYEE` | Выгрузка отфильтрованного списка заявок в `CSV` (`UTF-8` + BOM) | `200`, `403` |
| 17 | `POST /api/requests/{id}/attachment` | Автор (`CITIZEN`) | Загрузка 1 фото (JPEG/PNG ≤ 5 МБ) к своей заявке в статусе `NEW` | `201`, `400`, `403`, `404`, `409` |
| 18 | `GET /api/requests/{id}/attachment` | Владелец / `EMPLOYEE` | Авторизованное скачивание/просмотр прикреплённого фото | `200`, `403`, `404` |
| 19 | `GET /api/admin/users` | `ADMIN` | Список пользователей с фильтрацией по роли, поиском и пагинацией | `200`, `400`, `403` |
| 20 | `POST /api/admin/users` | `ADMIN` | Создание пользователя (`CITIZEN` или `EMPLOYEE`; второй `ADMIN` запрещён) | `201`, `400`, `403`, `409` |
| 21 | `PUT /api/admin/users/{id}` | `ADMIN` | Обновление имени, email и роли пользователя (роль `ADMIN` защищена) | `200`, `400`, `403`, `404`, `409` |
| 22 | `PATCH /api/admin/users/{id}/password` | `ADMIN` | Сброс/изменение пароля пользователя (минимум 8 символов, BCrypt) | `204`, `400`, `403`, `404` |
| 23 | `DELETE /api/admin/users/{id}` | `ADMIN` | Удаление пользователя (кроме `ADMIN` и пользователей со связанными заявками) | `204`, `403`, `404`, `409` |

---

## 4.2. Параметры фильтрации и сортировки (`GET /api/requests` и `/export`)

- `status` — `NEW | ACCEPTED | IN_PROGRESS | RESOLVED | REJECTED`
- `priority` — `LOW | MEDIUM | HIGH | CRITICAL`
- `categoryId` — ID категории (`1..4`)
- `districtId` — ID района (`1..5`)
- `search` — регистронезависимый поиск по заголовку, описанию и адресу
- `page` (по умолчанию `0`), `size` (по умолчанию `20`, максимум `100`)
- `sort` — белый список полей: `createdAt`, `updatedAt`, `status`, `title`, `priority` (сортировка по `priority` использует числовой `priorityRank`). Неизвестное поле сортировки возвращает `400`.

---

## 4.3. Примеры запросов и ответов

### Вход (`POST /api/auth/login`)

```json
// Запрос
{
  "email": "employee@cityfix.local",
  "password": "EmployeePassword123!"
}

// Ответ 200 OK
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "user": {
    "id": 2,
    "fullName": "Сотрудник службы",
    "email": "employee@cityfix.local",
    "role": "EMPLOYEE"
  }
}
```

### Создание заявки (`POST /api/requests`)

```json
// Запрос (Authorization: Bearer <citizen_token>)
{
  "title": "Не горит фонарь у школы №12",
  "description": "На пешеходном переходе возле входа в школу перегорел уличный фонарь, вечером темно.",
  "address": "ул. Абая, д. 45",
  "categoryId": 2,
  "districtId": 2
}

// Ответ 201 Created (фрагмент)
{
  "id": 15,
  "title": "Не горит фонарь у школы №12",
  "status": "NEW",
  "priority": "MEDIUM",
  "categoryId": 2,
  "categoryName": "Освещение",
  "districtId": 2,
  "districtName": "Центральный район",
  "hasAttachment": false,
  "version": 0
}
```

### История статусов (`GET /api/requests/15/history`)

```json
[
  {
    "id": 21,
    "oldStatus": null,
    "newStatus": "NEW",
    "changedByName": "Тестовый Житель",
    "changedByRole": "CITIZEN",
    "comment": null,
    "createdAt": "2026-12-08T10:15:00Z"
  },
  {
    "id": 22,
    "oldStatus": "NEW",
    "newStatus": "ACCEPTED",
    "changedByName": "Сотрудник службы",
    "changedByRole": "EMPLOYEE",
    "comment": null,
    "createdAt": "2026-12-08T11:30:00Z"
  }
]
```

### Статистика дашборда (`GET /api/requests/stats`)

```json
{
  "totalCount": 12,
  "newCount": 4,
  "inWorkCount": 5,
  "resolvedCount": 2,
  "rejectedCount": 1,
  "byCategory": [
    { "categoryId": 1, "categoryName": "Дороги", "count": 5 },
    { "categoryId": 2, "categoryName": "Освещение", "count": 4 },
    { "categoryId": 3, "categoryName": "Мусор", "count": 2 },
    { "categoryId": 4, "categoryName": "Благоустройство", "count": 1 }
  ]
}
```

### Единый формат ошибки (`GlobalExceptionHandler`)

Все ошибки валидации, доступа и конфликтов возвращаются в одном предсказуемом формате (без утечки stack trace):

```json
{
  "timestamp": "2026-12-08T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/requests",
  "fieldErrors": {
    "title": "size must be between 5 and 120"
  }
}
```

---

## 4.4. Миграции и стартовые данные БД

Схема полностью управляется **Flyway** (`backend/src/main/resources/db/migration/`), а Hibernate запущен с `ddl-auto: validate`:
- `V1` — таблица `users`.
- `V2` — справочники `categories` (4 значения) и `districts` (5 значений).
- `V3` — таблица `service_requests` и базовые индексы.
- `V4` — таблица `attachments`.
- `V5` — составной индекс `(status, district_id, created_at DESC)`.
- `V6` — колонки `priority` / `priority_rank`, индекс по приоритету и таблица `request_status_history`.
- `V7` — роль `ADMIN` и частичный уникальный индекс `uq_users_single_admin` (гарантия одного администратора в системе).

Единственный администратор (`admin@gmail.com`) инициализируется при старте через `AdminAccountInitializer` при заданной переменной `ADMIN_PASSWORD` в `.env`. Демо-пользователи (`citizen@cityfix.local`, `employee@cityfix.local`, `employee2@cityfix.local`) создаются/синхронизируются при включённом `DEMO_SEED_ENABLED=true` с паролями из `.env`.
