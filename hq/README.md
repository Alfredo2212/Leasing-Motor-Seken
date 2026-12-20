# Xentrix HQ

Tool **internal** PT Xentrix — generate/lacak lisensi & paket update (bukan aplikasi buyer).  
Auth **terpisah total** dari user CORE. Playbook: Section 17 · Blueprint: `BLUEPRINT-HQ-XENTRIX.md`.

## Struktur

- `backend/` — Spring Boot (port default **8091**), DB PostgreSQL **terpisah** (`xentrix_hq`), Flyway sendiri
- `frontend/` — Vite + React, branding **Xentrix HQ**

Lab awal–akhir (DB, kunci, Full zip, tes UI): [`docs/lab-hq/01-persiapan-hq.md`](../docs/lab-hq/01-persiapan-hq.md).  
Skrip mesin: `./scripts/prepare-hq-lab.sh` (tambah `--with-full-zip` untuk membuat `Xentrix-full-{VERSION}.zip` dengan root folder `Xentrix/`). Unduhan Full lewat UI selalu **`Xentrix.zip`**.

## Boot cepat (dev)

### Database

```sql
CREATE DATABASE xentrix_hq;
```

(Sama cluster Postgres lab: `localhost:8888`, user/password `motokredit`.)

### Backend

```bash
cd hq/backend
mvn spring-boot:run
```

| Key | Default |
| --- | --- |
| Port | `8091` |
| Cookie session | `XENTRIX_HQ_SESSION` |
| JDBC | `jdbc:postgresql://localhost:8888/xentrix_hq` |

Seed login (lab): **admin** / **Admin@123** — ganti di produksi.

### Frontend

```bash
cd hq/frontend
npm install
npm run dev
```

Vite proxy → `http://localhost:8091` (port **5175**).

## PHASE 17.1 — API

| Endpoint | Auth | Keterangan |
| --- | --- | --- |
| `GET /api/health` | publik | Health ringkas |
| `POST /api/auth/login` | publik | Login HQ |
| `GET /api/auth/session` | cookie | Status sesi |
| `POST /api/auth/logout` | cookie | Logout |
| `GET/POST /api/companies` | cookie | List / buat perusahaan |
| `GET/PUT/DELETE /api/companies/{id}` | cookie | Detail / ubah / soft-nonaktif |

## PHASE 17.2 — Lisensi

| Endpoint | Auth | Keterangan |
| --- | --- | --- |
| `POST /api/licenses/issue` | cookie | Generate token v2 (wajib perusahaan) |
| `GET /api/licenses` | cookie | Riwayat + filter |
| `GET /api/licenses/branch-seats` | cookie | Dropdown seat BRANCH merah/hijau |
| `GET /api/licenses/export` | cookie | CSV sesuai filter |

Private key: `HQ_LICENSE_PRIVATE_KEY` (default `../tools/license/private.pem`).  
Token copy-paste = raw `payload.sig` (claim `kind` di JSON) — selaras CORE verifier.

## PHASE 17.3 — Package zip

| Endpoint | Auth | Keterangan |
| --- | --- | --- |
| `GET /api/packages/catalog` | cookie | Daftar Delta/Full dari arsip |
| `POST /api/packages/download` | cookie | Zip + catat `hq_package_requests` |
| `GET /api/packages` | cookie | Riwayat request |
| `GET /api/packages/instruction-full` | cookie | Instruksi Full/init |

Sumber: `releases/patches/archive/Xentrix-update-*.zip`, `Xentrix-full-*.zip`, atau `staging/<ver>/`.
UI Package: **Update (From→To)** resolve otomatis Delta (satu tangga) atau Full (loncat); **Full** = init/repair. Unduhan Full tetap `Xentrix.zip`; rentang From→To terlihat di preview/riwayat.  
Bukan git-diff per request.  
Init buyer memakai Full `Xentrix-full-1.0.7.zip` (unduh HQ = `Xentrix.zip`). Zip itu harus dibuat ulang setelah `package-prod.sh` pada `VERSION` 1.0.7; jar lama 1.0.6 gagal start karena siklus bean. Delta buyer yang sudah di 1.0.6: `staging/1.0.7/` lalu `Xentrix-update.bat`.
