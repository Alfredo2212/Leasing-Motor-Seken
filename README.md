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
- Auth (session cookie `MOTOSESSION`):
  - `POST /api/auth/login` `{ "username", "password" }`
  - `POST /api/auth/logout`
  - `GET /api/me`
- Seed SA (dev): `admin` / `Admin@123`
- Schema: Flyway (`backend/src/main/resources/db/migration/`). Hibernate `ddl-auto=validate`.
- Env datasource (opsional): `DATABASE_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD`
- **Master wilayah nasional (offline):** Flyway **V70** memuat `wilayah_master.csv.gz` sekali per DB saat start (lihat bagian di bawah).

Cek migrasi + seed SA:

```bash
docker compose exec db psql -U motokredit -d motokredit -c '\dt'
docker compose exec db psql -U motokredit -d motokredit -c 'SELECT * FROM flyway_schema_history;'
docker compose exec db psql -U motokredit -d motokredit -c "SELECT id, username, is_sa, is_active FROM users;"
```

## Frontend

```bash
cd frontend
npm install
npm run dev
```

UI: http://localhost:5173  
Vite mem-proxy `/api` dan `/actuator` ke `localhost:8080` (cookie sesi same-origin).

## Master wilayah nasional (offline)

Dropdown alamat Nasabah (KTP + Domisili) memakai tabel lokal Postgres `wilayah` (4 level). **Runtime tidak memanggil wilayah.id atau API eksternal** — cukup Postgres + backend.

| Item | Nilai |
|------|--------|
| Load sekali per DB | Flyway **V70** saat `mvn spring-boot:run` (classpath `wilayah/wilayah_master.csv.gz`) |
| Re-import / PC baru | `./scripts/import-wilayah.sh` (idempotent; men-null-kan FK alamat debitur, baris debitur tetap) |
| Smoke | `./scripts/smoke-2.1.4-wilayah.sh` |
| Regenerasi artifact | `bash scripts/wilayah/download_sources.sh` (sekali, butuh jaringan) → `python3 scripts/wilayah/transform_wilayah.py` (offline) |
| Docs sumber + atrtribusi | [`data/wilayah/README.md`](data/wilayah/README.md) — [cahyadsn/wilayah](https://github.com/cahyadsn/wilayah) + [cahyadsn/wilayah_kodepos](https://github.com/cahyadsn/wilayah_kodepos) (MIT) |

Hitungan master: **38** provinsi / **514** kab-kota / **7.285** kecamatan / **83.762** kelurahan (~91.599 baris). Kode Kemendagri bertitik; `kode_pos` di level kelurahan.

## Smoke Section 1.2 (Mac)

Prasyarat: Compose up + backend `mvn spring-boot:run` (+ FE `npm run dev` untuk cek UI).

```bash
chmod +x scripts/smoke-1.2*.sh
./scripts/smoke-1.2.1.sh   # login/logout/seed SA
./scripts/smoke-1.2.2.sh   # sesi + guard + checklist shell
# atau sekaligus:
./scripts/smoke-1.2.sh
```

## Branding perusahaan (offline)

Pengaturan Sistem (`Setting → Pengaturan Sistem`) menyimpan identitas merek (nama, warna, logo, latar login, kop surat) sebagai singleton di DB. File logo & latar login disimpan **lokal** di `data/uploads/company` (sama pola dengan avatar/nasabah/agunan) — **tanpa CDN / internet**. Baca publik untuk halaman login: `GET /api/public/branding`.

## Struktur

- `backend/` — API Spring Boot 3 (Java 21)
- `frontend/` — UI React + Vite + TypeScript + Ant Design
- `scripts/` — smoke test bash (Mac)
- `docker-compose.yml` — PostgreSQL 16 lokal (laptop)
- `motokredit_prod/` — paket siap salin ke PC server Windows
- `data/uploads/company/` — file branding lokal (logo, latar login)

## PC server (Windows)

Yang disalin hanya folder `motokredit_prod`, bukan seluruh repo. `.env` laptop tidak ikut. PC staf lain hanya membuka browser.

Sebelum menyalin, pastikan isi paket terbaru:

```bash
./scripts/package-prod.sh
```

atau klik `Siapkan-Paket-Produksi.command`. Lalu salin folder `motokredit_prod` ke `C:\motokredit`. Hindari OneDrive dan Desktop.

Di PC server, klik dua kali `Mulai-MotoKredit.bat`. Berkas itu meminta izin Administrator, memasang WSL dan Docker Desktop bila belum ada, menyalakan database/API/tampilan, lalu membuka http://localhost/. Pemasang ada di `motokredit_prod/installers/`. Kalau file itu belum ada dan PC online, berkas yang sama mengunduhnya.

Windows mungkin restart sekali. Setelah login lagi, klik `Mulai-MotoKredit.bat` lagi. Kunci layar dengan Win+L, jangan sign out.

Login awal `admin` / `Admin@123`, lalu ganti password dari dalam aplikasi.

Kalau port 80 sudah terpakai, alamatnya menjadi `http://localhost:8080/`.

Pembaruan: jalankan `./scripts/package-prod.sh`, salin folder `motokredit_prod` lagi (folder `installers` boleh tetap), lalu klik `Mulai-MotoKredit.bat`. Foto nasabah, agunan, logo, dan audit ada di volume Docker, bukan di folder yang disalin.
