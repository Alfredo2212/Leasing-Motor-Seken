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

## Kontrak CORE ↔ Edge (PHASE 2.3–2.4)

| Endpoint | Auth | Keterangan |
| --- | --- | --- |
| `GET /api/health` | publik | Health ringkas |
| `GET /api/core/health` | header `X-Edge-Api-Key` | Health untuk CORE pull/push |
| `POST /api/core/ping` | header `X-Edge-Api-Key` | Smoke bridge |
| `POST /api/core/users/push` | header `X-Edge-Api-Key` | Upsert batch user (hash + Akses Edge + menu) |
| `POST /api/auth/login` | publik | Login Edge (BCrypt hash sama CORE) |
| `GET /api/auth/session` | cookie | Status sesi + `edgeMenuCodes` |
| `POST /api/auth/logout` | cookie | Logout |

Tanpa key / key salah → **401** pesan Indonesia: `API key Edge tidak valid.`

Kill-switch: `edge_access=false` → login ditolak (`Akses Edge dinonaktifkan…`).

Face gate (PHASE 2.5):

| Endpoint | Auth | Keterangan |
| --- | --- | --- |
| `GET /api/face/status` | cookie login | enrolled + verifiedToday (WIB) |
| `POST /api/face/enroll` | cookie | body `{ descriptor: number[] }` |
| `POST /api/face/verify` | cookie | threshold Euclidean longgar `0.68` |

- Login cookie permanen (`max-age` 1 tahun); face OK reset tiap **00:00 WIB** / buka app baru setelah login.
- Tab non-Absensi **disabled** sampai face OK; Absensi aksi terkunci sampai face OK.
- Reset wajah: SA di CORE → `POST /api/users/{id}/reset-face` → push `face_reset_token`.
- **Kamera = HTTPS** (kecuali `localhost`). Set `EDGE_COOKIE_SECURE=true` di produksi.
- Model face-api self-host: `cd edge/frontend && npm run download-face-models`

Di CORE: Pengaturan → Jadwal Otomatisasi → isi base URL Edge + API key yang sama. Job **Push User** ikut interval / “Jalankan sekarang” / event (reset password, toggle Akses Edge, ubah Menu Edge, status, reset wajah).
