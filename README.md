# Secret Providers

A Spring Boot application for sharing one-time secrets. A logged-in user with the `STANDARD` role creates a secret and gets a link. The first logged-in user who opens the link sees the secret, and the secret is deleted. Opening the link again shows a not-found page.

## Local startup

1. Make sure Docker is running. The app uses PostgreSQL and Redis containers started through Testcontainers.
2. Run `./gradlew bootTestRun` (on Windows `gradlew.bat bootTestRun` also works).
3. Open `http://localhost:8080`. The login page redirects to `/secrets/new` after a successful login.

Seed accounts (each password equals its username, for learning use only):

| Username      | Role       | Password      |
|---------------|------------|---------------|
| `test.user.1` | `STANDARD` | `test.user.1` |
| `test.user.2` | `STANDARD` | `test.user.2` |
| `test.user.3` | none       | `test.user.3` |

`test.user.3` can log in but gets 403 on the secret pages.

`./gradlew test` runs the integration tests with the same containers.
