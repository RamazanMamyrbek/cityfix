# 5.3. Замер производительности и оптимизация БД (10 000 заявок)

## 1. Постановка эксперимента

Основной рабочий запрос сотрудника — получение отфильтрованной очереди новых заявок по конкретному району с сортировкой по дате создания:

```http
GET /api/requests?status=NEW&districtId=1&page=0&size=20&sort=createdAt,desc
```

Цель: измерить базовую производительность (baseline) **до** добавления составного индекса и сравнить её с вариантом **после** добавления индекса `V5`:

```sql
CREATE INDEX idx_service_requests_status_district_created_at
    ON service_requests (status, district_id, created_at DESC);
```

---

## 2. Методика (полностью воспроизводима)

- **Скрипты:** `scripts/benchmark/seed_10k_requests.sql` и `scripts/benchmark/run-benchmark.ps1 -CleanupAfter`.
- **Стенд:** локальный Docker Compose (`postgres:16-alpine`, `Spring Boot 3.5.3`, Java 21 Alpine).
- **Данные:** 10 000 синтетических заявок, равномерно распределённых по 5 статусам, 5 районам и 4 категориям (под условие `status = 'NEW' AND district_id = 1` подходит ~2 000 строк).
- **Нагрузка:** 20 прогревочных + 100 измеряемых HTTP-запросов для каждого этапа в одинаковых условиях.

---

## 3. Фактические результаты замеров

| Метрика | До составного индекса | После составного индекса | Эффект |
|---|---|---|---|
| Объём таблицы `service_requests` | 10 000 строк | 10 000 строк | — |
| Размер JSON-ответа (`size=20`) | 11 649 байт (~11.4 КБ) | 11 649 байт (~11.4 КБ) | — |
| План выполнения PostgreSQL | `Seq Scan` + `Sort (top-N heapsort)` | `Index Scan` (без `Sort`) | Исчезло полное сканирование и сортировка |
| Обращения к страницам (`Buffers`) | `shared hit=304` (отброшено 8 001 строк) | `shared hit=8 read=2` (всего 10) | **−96.7%** чтений страниц |
| **SQL Execution Time** | **11.889 мс** | **0.309 мс** | **−97.4% (ускорение в 38.5×)** |
| API `avg` latency | 80.01 мс | 50.32 мс | **−37.1%** |
| API `p50` latency | 70.09 мс | 42.74 мс | **−39.0%** |
| **API `p95` latency** | **142.09 мс** | **90.41 мс** | **−36.4%** (цель < 500 мс выполнена с запасом) |
| API `min` / `max` latency | 44.59 / 254.49 мс | 32.96 / 165.52 мс | Стабильнее «хвост» задержек |

---

## 4. Фактический `EXPLAIN (ANALYZE, BUFFERS)`

### До добавления индекса
```text
Limit  (cost=461.66..461.71 rows=20 width=55) (actual time=11.738..11.747 rows=20 loops=1)
  Buffers: shared hit=304
  ->  Sort  (cost=461.66..462.66 rows=400 width=55) (actual time=11.734..11.738 rows=20 loops=1)
        Sort Key: created_at DESC
        Sort Method: top-N heapsort  Memory: 30kB
        ->  Seq Scan on service_requests  (actual time=0.054..10.359 rows=2000 loops=1)
              Filter: (((status)::text = 'NEW'::text) AND (district_id = 1))
              Rows Removed by Filter: 8001
Execution Time: 11.889 ms
```

### После добавления индекса `(status, district_id, created_at DESC)`
```text
Limit  (cost=0.29..48.42 rows=20 width=55) (actual time=0.131..0.173 rows=20 loops=1)
  Buffers: shared hit=8 read=2
  ->  Index Scan using idx_service_requests_status_district_created_at on service_requests
        Index Cond: (((status)::text = 'NEW'::text) AND (district_id = 1))
Execution Time: 0.309 ms
```

---

## 5. Анализ узких мест и план масштабирования

- **Почему SQL ускорился в 38.5×, а сквозной API — на 36.4%:** на локальной машине оставшиеся ~40–50 мс — это накладные расходы HTTP-клиента, проверки JWT, подсчёта `COUNT(*)` для пагинации, загрузки связей и JSON-сериализации. При росте базы до 500 000+ строк `Seq Scan` будет расти линейно $O(N)$, а `Index Scan + LIMIT 20` останется логарифмическим $O(\log N)$.
- **Дополнительные меры против узких мест, уже внедрённые в код:**
  - `@EntityGraph` на запросах списка заявок устраняет проблему N+1 для `citizen`, `employee`, `category`, `district`.
  - Признак `hasAttachment` для всей страницы загружается одним пакетным запросом `WHERE request_id IN (...)`.
  - Верхний лимит пагинации `size <= 100` ограничивает размер ответа (~58 КБ), а фотографии загружаются отдельно и лениво (`loading="lazy"`).
- **Как масштабировать дальше (при росте нагрузки):** кешировать неизменяемые справочники (`categories`, `districts`), заменить `OFFSET`-пагинацию на keyset-пагинацию для глубоких страниц, вынести файлы в S3-хранилище и запустить несколько stateless-экземпляров backend за Nginx/Load Balancer.
