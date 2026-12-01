# AgriQuest Backend

Spring Boot backend for AgriQuest using PostgreSQL.

## Run locally

1. Start PostgreSQL and create a database named `agriquest`.
2. Set the database environment variables before starting the backend:
   - `SPRING_DATASOURCE_URL`
   - `SPRING_DATASOURCE_USERNAME`
   - `SPRING_DATASOURCE_PASSWORD`

   The password must be supplied through the environment; no database password is stored in the application configuration.
3. Run:

PowerShell:

```powershell
$env:SPRING_DATASOURCE_PASSWORD = "<your-local-database-password>"
.\mvnw.cmd spring-boot:run
```

macOS/Linux:

```bash
export SPRING_DATASOURCE_PASSWORD="<your-local-database-password>"
./mvnw spring-boot:run
```

## Health check

- `GET /api/health`

## Authentication

The API uses a server-side session cookie and requires a CSRF token for state-changing requests. The frontend obtains the token from `GET /api/auth/csrf` before login or registration. For HTTPS deployments, set `SESSION_COOKIE_SECURE=true`.

Public account registration is limited to student and farmer roles. Teacher accounts must be provisioned by an administrator.

## Virtual Farm workspace

The authenticated `GET /api/farm/workspace` endpoint loads the current user's saved farm (`204 No Content` when none exists). The frontend saves versioned snapshots with `PUT /api/farm/workspace`; the user identity is taken from the authenticated session, and the request requires the CSRF token.