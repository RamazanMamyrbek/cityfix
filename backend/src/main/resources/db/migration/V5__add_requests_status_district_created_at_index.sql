CREATE INDEX idx_service_requests_status_district_created_at
    ON service_requests (status, district_id, created_at DESC);
