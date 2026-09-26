# MotoKredit

Sistem leasing motor seken (kredit motor). Monorepo: `backend/` (Spring Boot) + `frontend/` (React + Vite).

## Prerequisites

- JDK 21 (`JAVA_HOME` → openjdk@21; hindari Java 27 default Homebrew)
- Maven 3.9+
- Node 22+
- Docker + Compose

## Postgres (Docker)

1. Salin env contoh:
   ```bash
   cp .env.example .env
   ```
2. Jalankan Postgres 16:
   ```bash
   docker compose up -d
   ```
3. Cek koneksi:
   ```bash
   docker compose exec db psql -U motokredit -d motokredit -c 'SELECT 1;'
   ```

| Item | Nilai default (dev) |
|------|---------------------|
| Host | `localhost` |
| Port | `8888` (host) → `5432` (container) |
| Database | `motokredit` |
| User / Password | `motokredit` / `motokredit` |

## Backend (butuh Postgres jalan)

```bash
# 1) Postgres dulu
docker compose up -d

# 2) Jalankan API (Flyway migrasi otomatis saat start)
export JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
cd backend
mvn spring-boot:run
```

- Health: http://localhost:8080/actuator/health
- Schema: Flyway (`backend/src/main/resources/db/migration/`). Hibernate `ddl-auto=validate` — bukan auto-update.
- Env datasource (opsional; default cocok dengan Compose): `DATABASE_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD`

Cek migrasi terpasang:

```bash
docker compose exec db psql -U motokredit -d motokredit -c '\dt'
docker compose exec db psql -U motokredit -d motokredit -c 'SELECT * FROM flyway_schema_history;'
docker compose exec db psql -U motokredit -d motokredit -c 'SELECT * FROM app_meta;'
```

## Frontend

```bash
cd frontend
npm install
npm run dev
```

UI: http://localhost:5173

## Struktur

- `backend/` — API Spring Boot 3 (Java 21)
- `frontend/` — UI React + Vite + TypeScript + Ant Design
- `docker-compose.yml` — PostgreSQL 16 lokal
