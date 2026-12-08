-- Synthetic benchmark dataset: 10,000 service requests for reproducible p95 / EXPLAIN ANALYZE measurement.
-- Intended strictly for isolated local benchmark databases, never production.

DO $$
DECLARE
    v_citizen_id BIGINT;
    v_cat_ids BIGINT[];
    v_dist_ids BIGINT[];
BEGIN
    SELECT id INTO v_citizen_id FROM users WHERE email = 'bench-citizen@cityfix.local';
    IF v_citizen_id IS NULL THEN
        INSERT INTO users (name, email, password_hash, role, created_at)
        VALUES ('Benchmark Citizen', 'bench-citizen@cityfix.local', '$2a$10$benchmarkplaceholderhashonlynotforlogin000000000000000', 'CITIZEN', NOW())
        RETURNING id INTO v_citizen_id;
    END IF;

    SELECT ARRAY(SELECT id FROM categories ORDER BY id) INTO v_cat_ids;
    SELECT ARRAY(SELECT id FROM districts ORDER BY id) INTO v_dist_ids;

    INSERT INTO service_requests (
        title, description, address, status, citizen_id, employee_id,
        category_id, district_id, resolution_note, created_at, updated_at, version
    )
    SELECT
        'Synthetic request #' || gs,
        'Synthetic benchmark description for municipal issue number ' || gs || ' in test district.',
        'Test Street, building ' || ((gs % 250) + 1),
        (ARRAY['NEW', 'ACCEPTED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED'])[1 + (gs % 5)],
        v_citizen_id,
        NULL,
        v_cat_ids[1 + (gs % array_length(v_cat_ids, 1))],
        v_dist_ids[1 + (gs % array_length(v_dist_ids, 1))],
        CASE WHEN (gs % 5) = 4 THEN 'Synthetic rejection note' ELSE NULL END,
        NOW() - ((10000 - gs) || ' minutes')::INTERVAL,
        NOW() - ((10000 - gs) || ' minutes')::INTERVAL,
        0
    FROM generate_series(1, 10000) AS gs;
END $$;

ANALYZE service_requests;
