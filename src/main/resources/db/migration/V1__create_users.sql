CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(255) NOT NULL UNIQUE,
    password_salt VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(128) NOT NULL
);
