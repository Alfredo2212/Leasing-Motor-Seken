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

**Wilayah nasional (offline):** migrasi Java **V70** memuat `src/main/resources/wilayah/wilayah_master.csv.gz` ke tabel `wilayah` (sekali per DB). Runtime API hanya `GET /api/wilayah` — tanpa panggilan ke wilayah.id. Re-seed manual: `../scripts/import-wilayah.sh`. Sumber/atrtribusi: [`data/wilayah/README.md`](../data/wilayah/README.md).

| Item | Default |
|------|---------|
| JDBC URL | `jdbc:postgresql://localhost:8888/motokredit` |
| User / Password | `motokredit` / `motokredit` |
| Override | `DATABASE_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD` |
| Session cookie | `MOTOSESSION` (HttpOnly, SameSite=Lax) |

Health: `GET http://localhost:8080/actuator/health`

Auth (Phase 1.2.1):

| Method | Path | Keterangan |
|--------|------|------------|
| POST | `/api/auth/login` | body JSON username/password → set cookie |
| POST | `/api/auth/logout` | invalidate session |
| GET | `/api/me` | user aktif / 401 |

Seed SA: `admin` / `Admin@123` (Flyway `V2__users_and_seed_sa.sql`, idempotent).

Verify tables:

```bash
docker compose exec db psql -U motokredit -d motokredit -c '\dt'
docker compose exec db psql -U motokredit -d motokredit -c 'SELECT * FROM flyway_schema_history;'
docker compose exec db psql -U motokredit -d motokredit -c "SELECT id, username, is_sa FROM users;"
```

Smoke:

```bash
./scripts/smoke-1.2.1.sh
```
