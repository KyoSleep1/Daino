# Daino Deployment and Rollback

Daino is deployed as one Spring Boot JAR containing Java classes, Thymeleaf templates, static
assets, and the PDF parser. MariaDB is the only required external runtime service. Terminate TLS
at the reverse proxy and forward the original scheme so secure session cookies are honored.

## Runtime prerequisite

Daino is compiled for Java 21. The production host must run the packaged JAR with a Java 21 (or
newer compatible) runtime. Verify the selected executable before deployment:

```sh
java -version
```

If the host has multiple JDKs, set `JAVA_HOME` and place `$JAVA_HOME/bin` first in `PATH` before
starting the service. A Java 17 runtime cannot launch this JAR.

## Required environment

| Variable | Required | Purpose |
|---|---|---|
| `DB_HOST` | Yes | MariaDB hostname |
| `DB_PORT` | Yes | MariaDB TCP port, normally `3306` |
| `DB_NAME` | Yes | Application database |
| `DB_USER` | Yes | Least-privilege application user |
| `DB_PASSWORD` | Yes | Application database password |
| `APP_PORT` | No | HTTP listen port; defaults to `8082` |
| `SESSION_TIMEOUT` | No | Session lifetime; defaults to `30m` |
| `APP_MAIL_ENABLED` | No | Enables delivery of verification and recovery codes |
| `MAIL_*` | When mail is enabled | SMTP host, port, credentials, authentication, and STARTTLS |

Do not place database or mail secrets in Git. In production, set `SPRING_PROFILES_ACTIVE=prod`
and serve the application only behind HTTPS. The production profile sets `HttpOnly`, `Secure`,
and `SameSite=Lax` on the session cookie. When `APP_MAIL_ENABLED=false`, email verification is
disabled intentionally and any non-empty verification value is accepted; enable SMTP before using
this mode for a public deployment.

## Database preparation and migrations

1. Back up the database before every release:

   ```sh
   mariadb-dump --single-transaction -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p "$DB_NAME" > "daino-$(date +%Y%m%d-%H%M%S).sql"
   ```

2. For a new empty database, apply the complete schema:

   ```sh
   mariadb -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p "$DB_NAME" < src/main/resources/schema.sql
   ```

3. For an existing installation, apply the versioned SQL files in filename order. Record each
   applied filename in the release ticket and never rerun a non-idempotent migration:

   ```sh
   for migration in migrations/*.sql; do
     mariadb -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p "$DB_NAME" < "$migration"
   done
   ```

## Build and release

```sh
java -version # must report Java 21 or a newer compatible runtime
./gradlew clean test bootJar
java -jar build/libs/daino-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

After startup, request `/login` through the public HTTPS endpoint, verify a `200` response, log in
with a non-production smoke-test account, and verify `/home`, `/subjects`, `/calendar`, and logout.
The reverse proxy must send `X-Forwarded-Proto: https`.

## Rollback

1. Stop the failed application instance and keep its logs and JAR for diagnosis.
2. Restore the previous JAR and its environment file or secret revision.
3. If the release changed the schema incompatibly, stop all writers and restore the pre-release
   MariaDB dump. The current migrations only add or normalize data and do not define destructive
   down migrations.
4. Start the previous JAR, verify `/login`, authenticate, and repeat the smoke checks.
5. Document the failed release, database backup used, and rollback completion time.
