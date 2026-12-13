ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;

ALTER TABLE users
    ADD CONSTRAINT users_role_check CHECK (role IN ('CITIZEN', 'EMPLOYEE', 'ADMIN'));

CREATE UNIQUE INDEX uq_users_single_admin
    ON users (role)
    WHERE role = 'ADMIN';
