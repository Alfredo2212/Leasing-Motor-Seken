# Xentrix EDGE

Zona Edge (VPS / Cloudflare) — terpisah dari CORE. Auth session cookie **tidak** memakai `MOTOSESSION`.

## Struktur

- `backend/` — Spring Boot (port default **8090**), DB PostgreSQL terpisah, Flyway sendiri
- `frontend/` — Vite + React, branding **Xentrix EDGE**

## Boot cepat (dev)

### Database

Buat DB kosong, contoh:

```sql
CREATE DATABASE xentrix_edge;
```

### Backend

```bash
cd edge/backend
# opsional: set EDGE_DATABASE_URL / EDGE_API_KEY
mvn spring-boot:run
```

Default:

| Key | Default |
| --- | --- |
| Port | `8090` |
| Cookie session | `XENTRIX_EDGE_SESSION` |
| JDBC | `jdbc:postgresql://localhost:8888/xentrix_edge` |
| API key CORE bridge | `EDGE_API_KEY` env (default dev: `dev-edge-api-key-change-me`) |

### Frontend

```bash
cd edge/frontend
npm install
npm run dev
```

Vite proxy → `http://localhost:8090` (port **5174**).

## Kontrak CORE ↔ Edge (PHASE 2.3)

| Endpoint | Auth | Keterangan |
| --- | --- | --- |
| `GET /api/health` | publik | Health ringkas |
| `GET /api/core/health` | header `X-Edge-Api-Key` | Health untuk CORE pull/push |
| `POST /api/core/ping` | header `X-Edge-Api-Key` | Smoke bridge |

Tanpa key / key salah → **401** pesan Indonesia: `API key Edge tidak valid.`

Di CORE: Pengaturan → Jadwal Otomatisasi → isi base URL `http://localhost:8090` + API key yang sama.
