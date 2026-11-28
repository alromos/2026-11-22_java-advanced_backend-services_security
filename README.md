# Java Advanced Backend Services: Security

Spring Boot application with HTTP Basic authentication backed by a PostgreSQL database.

## Requirements

- JDK 25 (the Gradle toolchain downloads it if missing)
- Docker, running (Testcontainers uses it to start PostgreSQL)

## Run locally

```shell
./gradlew bootTestRun
```

On Windows use `gradlew.bat bootTestRun`.

This starts `TestApplication` (`src/test/java`), which launches the application together with a
disposable `postgres:19` container via Testcontainers. The datasource is configured automatically
from the container, and Flyway creates the schema. The container is removed when the application
stops, so data does not survive restarts.

The `local` profile is active and seeds these users (see `src/test/resources/application-local.yaml`):

| Username                  | Password      |
|---------------------------|---------------|
| `test.user.1@example.org` | `test.user.1` |
| `test.user.2@example.org` | `test.user.2` |

## Try the API

```shell
# public, no credentials needed: describes the available APIs
curl http://localhost:8080/api/about

# protected: requires HTTP Basic credentials
curl -u test.user.1@example.org:test.user.1 http://localhost:8080/api/info
```

Without valid credentials `/api/info` returns `401 Unauthorized`.
Swagger UI is available at <http://localhost:8080/swagger-ui.html>.

## Password storage

Passwords are never stored in plain text. Each user gets a random 16-byte salt, and the password is
hashed with PBKDF2-HMAC-SHA256 (600,000 iterations). The `users` table stores `password_salt` and
`password_hash`, and hashes are compared in constant time.

## Run tests

```shell
./gradlew test
```

Tests use the same Testcontainers PostgreSQL setup, so Docker must be running.

## Running against your own database

Outside `bootTestRun`, the application reads `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`
(defaults: `jdbc:postgresql://localhost:5432/security`, `security`, `security`).
No users are seeded in that mode. To seed users, configure:

```yaml
java-advanced-security:
  seed:
    enabled: true
    users:
      - username: user.1@example.org
        password: change-me
      - username: user.2@example.org
        password: change-me-too
```

Users that already exist are skipped.
