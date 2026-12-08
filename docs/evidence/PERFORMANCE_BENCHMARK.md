# Методика и результаты проверки производительности (CityFix)

## 1. Цель эксперимента

Оценить влияние составного индекса `(status, district_id, created_at DESC)` на задержку (p95) и план выполнения (`EXPLAIN (ANALYZE, BUFFERS)`) ключевого запроса очереди сотрудника:

```http
GET /api/requests?status=NEW&districtId=1&page=0&size=20&sort=createdAt,desc
```

## 2. Воспроизводимая конфигурация эксперимента

- **Окружение:** локальный Docker Compose стек (Docker Engine 29.8.0, `postgres:16-alpine` 16.15, Spring Boot 3.5.3 на Java 21 JRE Alpine), дата замера: 2026-12-08.
- **Объём данных:** 10 000 синтетических заявок (`scripts/benchmark/seed_10k_requests.sql`), равномерно распределённых по 5 статусам, 5 районам и 4 категориям (в выборку `status = 'NEW' AND district_id = 1` попадает ~2 000 записей).
- **Профиль нагрузки:** 20 прогревочных + 100 измеряемых последовательных HTTP-запросов на каждый вариант (`page=0`, `size=20`, `sort=createdAt,desc`), одинаковые данные, параметры и окружение (`scripts/benchmark/run-benchmark.ps1 -CleanupAfter`).
- **Миграция индекса:** `backend/src/main/resources/db/migration/V5__add_requests_status_district_created_at_index.sql`:
  ```sql
  CREATE INDEX idx_service_requests_status_district_created_at
      ON service_requests (status, district_id, created_at DESC);
  ```

## 3. Фактические результаты замеров (до и после индекса)

| Метрика | До составного индекса | После составного индекса | Изменение |
|---|---|---|---|
| Объём данных | 10 000 заявок | 10 000 заявок | — |
| Прогрев / замер | 20 / 100 запросов | 20 / 100 запросов | — |
| Размер JSON-ответа (`size=20`) | 11 649 байт (~11.4 КБ) | 11 649 байт (~11.4 КБ) | — |
| SQL план (`EXPLAIN ANALYZE`) | `Seq Scan` + `Sort (top-N heapsort)` | `Index Scan` (без `Sort`) | Убран full scan и сортировка |
| Буферные чтения SQL (`Buffers`) | `shared hit=304` (отброшено 8 001 строк) | `shared hit=8 read=2` (всего 10) | **−96.7%** обращений к страницам |
| SQL `Execution Time` | **11.889 мс** | **0.309 мс** | **−97.4%** (ускорение в 38.5×) |
| API `avg` latency | 80.01 мс | 50.32 мс | **−37.1%** |
| API `p50` latency | 70.09 мс | 42.74 мс | **−39.0%** |
| API **`p95` latency** | **142.09 мс** | **90.41 мс** | **−36.4%** (ниже ориентира 500 мс) |
| API `min` / `max` latency | 44.59 / 254.49 мс | 32.96 / 165.52 мс | Стабильнее хвост задержек |

## 4. Фактический вывод `EXPLAIN (ANALYZE, BUFFERS)`

### До добавления составного индекса

```text
Limit  (cost=461.66..461.71 rows=20 width=55) (actual time=11.738..11.747 rows=20 loops=1)
  Buffers: shared hit=304
  ->  Sort  (cost=461.66..462.66 rows=400 width=55) (actual time=11.734..11.738 rows=20 loops=1)
        Sort Key: created_at DESC
        Sort Method: top-N heapsort  Memory: 30kB
        Buffers: shared hit=304
        ->  Seq Scan on service_requests  (cost=0.00..451.01 rows=400 width=55) (actual time=0.054..10.359 rows=2000 loops=1)
              Filter: (((status)::text = 'NEW'::text) AND (district_id = 1))
              Rows Removed by Filter: 8001
              Buffers: shared hit=301
Planning Time: 4.065 ms
Execution Time: 11.889 ms
```

### После добавления составного индекса `(status, district_id, created_at DESC)`

```text
Limit  (cost=0.29..48.42 rows=20 width=55) (actual time=0.131..0.173 rows=20 loops=1)
  Buffers: shared hit=8 read=2
  ->  Index Scan using idx_service_requests_status_district_created_at on service_requests  (cost=0.29..962.94 rows=400 width=55) (actual time=0.128..0.165 rows=20 loops=1)
        Index Cond: (((status)::text = 'NEW'::text) AND (district_id = 1))
        Buffers: shared hit=8 read=2
Planning Time: 3.705 ms
Execution Time: 0.309 ms
```

## 5. Выводы и анализ масштабирования (раздел 11 ТЗ)

- **Почему ускорение SQL составило 38.5×, а сквозного API — 36.4% по p95:** основная оставшаяся часть задержки (~40–50 мс в локальном PowerShell `Invoke-WebRequest`) складывается из HTTP-клиента, проверки JWT + lookup пользователя в БД, `COUNT(*)`-запроса пагинации Spring Data JPA, загрузки связанных сущностей и сериализации JSON. При росте таблицы до сотен тысяч строк вклад индекса будет ещё заметнее, так как `Seq Scan` растёт линейно $O(N)$, а `Index Scan + Limit 20` — логарифмически $O(\log N)$.
- **Размер страницы и объём ответа:** при `size=20` размер JSON-ответа составляет 11.6 КБ (~580 байт на запись). Ограничение `size <= 100` удерживает ответ в пределах ~58 КБ и защищает память и сеть от выгрузки всей таблицы.
- **Оптимизация N+1 и фото:** `@EntityGraph` загружает `citizen`, `employee`, `category`, `district` за один запрос; признак `hasAttachment` вычисляется одним пакетным запросом `WHERE request_id IN (...)`; изображения загружаются отдельно с `loading="lazy"` только на карточке обращения.
- **Путь масштабирования (вне MVP):** кеширование неизменяемых справочников `categories`/`districts`, keyset-пагинация для глубоких страниц, горизонтальное масштабирование stateless backend за load balancer, вынос вложений в S3-совместимое хранилище и Transactional Outbox для гарантированной доставки уведомлений.
