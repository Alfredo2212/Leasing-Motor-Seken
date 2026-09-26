# backend

Spring Boot 3 (Java 21) — MotoKredit API.

Schema owned by **Flyway** (`src/main/resources/db/migration/`).  
`spring.jpa.hibernate.ddl-auto=validate` — Hibernate does not create/update tables.

## Prerequisites

Postgres via Compose (port host `8888`):

```bash
# dari root repo
docker compose up -d
```

## Jalankan

```bash
export JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
# atau: export JAVA_HOME=$(/usr/libexec/java_home -v 21)

cd backend
mvn spring-boot:run
```

On start, Flyway applies pending migrations. App fails clearly if Postgres is unreachable.

| Item | Default |
|------|---------|
| JDBC URL | `jdbc:postgresql://localhost:8888/motokredit` |
| User / Password | `motokredit` / `motokredit` |
| Override | `DATABASE_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD` |

Health: `GET http://localhost:8080/actuator/health`

Verify tables:

```bash
docker compose exec db psql -U motokredit -d motokredit -c '\dt'
docker compose exec db psql -U motokredit -d motokredit -c 'SELECT * FROM flyway_schema_history;'
docker compose exec db psql -U motokredit -d motokredit -c 'SELECT * FROM app_meta;'
```
