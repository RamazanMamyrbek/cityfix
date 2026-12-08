ALTER TABLE service_requests
    ADD COLUMN priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM'
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    ADD COLUMN priority_rank INTEGER NOT NULL DEFAULT 2
        CHECK (priority_rank BETWEEN 1 AND 4);

CREATE INDEX idx_service_requests_priority_rank ON service_requests (priority_rank DESC, created_at DESC);

CREATE TABLE request_status_history (
    id BIGSERIAL PRIMARY KEY,
    request_id BIGINT NOT NULL REFERENCES service_requests(id) ON DELETE CASCADE,
    old_status VARCHAR(20) NULL CHECK (
        old_status IS NULL OR old_status IN ('NEW', 'ACCEPTED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED')
    ),
    new_status VARCHAR(20) NOT NULL CHECK (
        new_status IN ('NEW', 'ACCEPTED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED')
    ),
    changed_by BIGINT NOT NULL REFERENCES users(id),
    comment VARCHAR(1000) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_request_status_history_request_id
    ON request_status_history (request_id, created_at ASC, id ASC);

INSERT INTO request_status_history (request_id, old_status, new_status, changed_by, comment, created_at)
SELECT id, NULL, status, COALESCE(employee_id, citizen_id), resolution_note, created_at
FROM service_requests;
