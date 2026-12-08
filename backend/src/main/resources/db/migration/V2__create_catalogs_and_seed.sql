CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE districts (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

INSERT INTO categories (name) VALUES
    ('Дороги'),
    ('Освещение'),
    ('Мусор'),
    ('Благоустройство');

INSERT INTO districts (name) VALUES
    ('Северный район'),
    ('Центральный район'),
    ('Южный район'),
    ('Восточный район'),
    ('Западный район');
