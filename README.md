# Xentrix (CORE)

Sistem leasing motor seken (kredit motor) — produk **Xentrix CORE**. Monorepo: `backend/` (Spring Boot) + `frontend/` (React + Vite).

Blueprint: `BLUEPRINT-CORE-XENTRIX.md` · Edge: `BLUEPRINT-EDGE-XENTRIX.md` · Cabang: `BLUEPRINT-CABANG-XENTRIX.md` · HQ: `BLUEPRINT-HQ-XENTRIX.md` · Persediaan: `BLUEPRINT-PERSEDIAAN-XENTRIX.md`.  
Playbook coding (copy-paste per phase): `PLAYBOOK-IMPLEMENTASI-XENTRIX.md`.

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
- `Xentrix/` — kerangka paket Windows (skrip dan Docker). Sumber aplikasi diisi ulang oleh `scripts/package-prod.sh`, tidak di-commit
- `data/uploads/company/` — file branding lokal (logo, latar login)

## Paket produksi Xentrix

Folder `Xentrix/` yang ada di git hanya kerangka: `Xentrix-init.bat`, `scripts/Start-Server.ps1`, `docker-compose.yml`, Dockerfile, nginx, `assets/logo.ico`, dan `.env.example`. Sumber aplikasi, `.env`, pemasang Windows, dan `Xentrix.zip` sengaja tidak di-commit. Paket yang dijalankan di PC server dibangun ulang dari commit yang sama, jadi hasilnya mengikuti isi repo, bukan salinan folder di laptop lain. Shortcut `Xentrix.lnk` di Desktop tidak ada di git; file itu dibuat di Desktop pemasang setelah init berhasil (target: `Xentrix.bat` di folder aplikasi, icon: `assets/logo.ico`).

Yang disalin ke Windows hanya folder `Xentrix`, bukan seluruh repo. `.env` laptop tidak ikut. PC staf lain hanya membuka browser ke IP PC server.

### Bangun paket di komputer lain

Di Mac (atau mesin yang menyiapkan paket), cukup Git dan `rsync` — keduanya sudah ada di macOS. JDK, Maven, dan Node tidak dipakai di langkah ini. Kompilasi Java dan tampilan terjadi nanti di PC Windows, di dalam Docker, dari sumber yang baru disalin.

```bash
git clone https://github.com/Alfredo2212/Leasing-Motor-Seken.git
cd Leasing-Motor-Seken
./scripts/package-prod.sh
```

Bisa juga klik `Siapkan-Paket-Produksi.command` di Finder. Skrip itu mengisi:

| Dari repo | Ke paket | Yang tidak disalin |
|-----------|----------|--------------------|
| `backend/src/` dan `backend/pom.xml` | `Xentrix/backend/` | `target/`, `data/`, Dockerfile paket (tetap yang di kerangka) |
| `frontend/` | `Xentrix/frontend/` | `node_modules/`, `dist/` |

Kerangka Docker dan skrip Windows tidak ditimpa. Ulangi perintah yang sama setiap kali repo berubah; sumber lama di dalam `Xentrix/` diganti.

Lalu salin **seluruh** folder `Xentrix` ke `C:\Xentrix`. Jangan taruh folder aplikasi di Desktop atau OneDrive. Yang boleh di Desktop hanya ikon/shortcut `Xentrix` yang dibuat setelah pasang berhasil. Jangan salin `.env` laptop ke folder itu.

Sebelum menyalin, taruh dua berkas ini di `Xentrix/installers/` bila sudah ada (nama berkas harus persis):

1. `wsl.3.0.3.0.x64.msi` — https://github.com/microsoft/WSL/releases/download/3.0.3/wsl.3.0.3.0.x64.msi
2. `Docker Desktop Installer.exe` — https://desktop.docker.com/win/main/amd64/Docker%20Desktop%20Installer.exe

`Xentrix-init.bat` mengunduh pemasang WSL dan Docker hanya jika file itu belum ada di `installers/`. Build pertama tetap butuh internet untuk image Docker (PostgreSQL, Java, Node, nginx) meskipun MSI sudah lokal. Ikon Xentrix di Desktop tidak mengunduh apa pun.

### Jalankan di PC server Windows

Syarat PC server: 64-bit; Windows 10 22H2 (build 19045) Pro, Enterprise, atau Education yang sudah update, atau Windows 11; RAM 8 GB; virtualisasi BIOS nyala. Windows 10 Home, 32-bit, dan ARM tidak dijamin atau tidak didukung.

Pasang sekali:

1. Salin folder ke `C:\Xentrix`.
2. Klik dua kali `C:\Xentrix\Xentrix-init.bat` dan izinkan Administrator.
3. Kalau Windows minta restart, restart, login, lalu klik `Xentrix-init.bat` lagi.
4. Tunggu sampai browser membuka Xentrix. Build pertama lama: unduh image, kompilasi Java, bangun tampilan, isi data wilayah. Setelah sukses, ikon `Xentrix` muncul di Desktop orang yang mengklik init (`Xentrix.bat` tetap di folder aplikasi bersama `Xentrix-init.bat`).
5. Login `admin` / `Admin@123`, lalu ganti password dari dalam aplikasi.
6. Hari-hari berikutnya: klik ikon `Xentrix` di Desktop. Tanpa Administrator dan tanpa internet.

Kunci layar dengan Win+L. Jangan sign out. Setelah mati listrik, biasanya Docker dan container nyala sendiri. Kalau aplikasi tidak terbuka, klik ikon `Xentrix` di Desktop.

Run pertama membuat `Xentrix/.env` dari `.env.example`: password database acak dan `MOTOKREDIT_MACHINE_ID` dari MachineGuid Windows PC itu. `MOTOKREDIT_INSTALLED_VERSION` ditulis oleh init setelah build sukses; jangan diisi tangan. Berkas `.env` itu milik satu PC. Jangan disalin ke PC server lain.

Kalau port 80 sudah terpakai, alamatnya menjadi `http://localhost:8080/`. Dari PC lain: `http://IP-PC-server/` (tambah `:8080` bila port bergeser).

Pembaruan **berurutan** (disarankan): siapkan zip patch di `releases/patches/` (lihat README + `NOTES-FOR-CURSOR.md` di situ). Tiap naik versi buat patch `prev→new` dan **simpan arsip** agar buyer yang stuck bisa naik bertahap (mis. `.04` → kasih `.05` lalu `.06`). Extract ke `C:\Xentrix\updates\<versi>\`, lalu klik **`Xentrix-update.bat`** — bukan init, bukan ikon Desktop. `.env` / `installers` / volume data tidak ditimpa. Folder patch dihapus otomatis jika sukses.

Pembaruan **loncat versi** atau pasang ulang: di mesin penyiapan jalankan `./scripts/package-prod.sh`, salin folder `Xentrix` ke `C:\Xentrix` (biarkan `.env` dan `installers` bila data tetap), lalu klik `Xentrix-init.bat`. Foto nasabah, agunan, logo, dan audit ada di volume Docker, bukan di folder yang disalin.

Kunci tanda tangan lisensi (`tools/license/private.pem`) dan daftar penerbitan (`tools/license/issued-requests.txt`) tidak ada di git. Membangun paket tidak membutuhkannya. Menerbitkan kode lisensi tetap dilakukan di mesin yang menyimpan kedua berkas itu.
