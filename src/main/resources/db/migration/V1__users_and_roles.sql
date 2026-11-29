CREATE TABLE users (
  id            BIGSERIAL PRIMARY KEY,
  username      VARCHAR NOT NULL UNIQUE,
  password_hash VARCHAR NOT NULL,
  enabled       BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE user_roles (
  user_id BIGINT  NOT NULL REFERENCES users (id),
  role    VARCHAR NOT NULL,
  PRIMARY KEY (user_id, role)
);
