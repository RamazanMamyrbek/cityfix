CREATE TABLE service_requests (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    address VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('NEW', 'ACCEPTED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED')),
    citizen_id BIGINT NOT NULL REFERENCES users(id),
    employee_id BIGINT NULL REFERENCES users(id),
    category_id BIGINT NOT NULL REFERENCES categories(id),
    district_id BIGINT NOT NULL REFERENCES districts(id),
    resolution_note VARCHAR(1000) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_service_requests_citizen_id ON service_requests (citizen_id);
CREATE INDEX idx_service_requests_employee_id ON service_requests (employee_id);
