# Persiapan Xentrix HQ — awal sampai akhir

> **Tujuan:** mesin vendor bisa login HQ, issue lisensi, dan unduh package Full/Delta.  
> **Bukan:** bump versi buyer, git-diff live, atau host HQ ke internet.  
> **Versi lab saat ini:** `VERSION` = **1.0.7**. Full/init berikutnya wajib dari hasil `package-prod.sh` pada versi ini (jar berisi perbaikan siklus `RincianAbaService`). Bump berikut (`1.0.8`) = sesi terpisah, template patch sudah `1.0.7` → `1.0.8`.

Centang saat mengerjakan. Isi **Catatan** dengan hasil aktual.

**Tanggal:** ________   **Operator:** ________

---

## 0. Peta peran (jangan campur)

| Mesin / app | Peran | Login |
| --- | --- | --- |
| **Xentrix HQ** (`hq/`) | Internal PT Xentrix: lisensi + zip | `admin` / `Admin@123` (lab) |
| **CORE** | Aplikasi buyer | user CORE / SA |
| **EDGE** | Lapangan | user yang di-push dari CORE |

Private key lisensi **hanya** di mesin HQ. Jangan salin `private.pem` ke folder `Xentrix/` buyer.

---

## 1. Prasyarat software

- [ ] JDK 21 + Maven
- [ ] Node.js (npm)
- [ ] Docker Desktop **jalan** (Postgres lab)
- [ ] Repo di `leasing-motor-seken`

Cek cepat:

```bash
java -version
mvn -v
node -v
docker info
```

---

## 2. Postgres + database `xentrix_hq`

HQ memakai **database sendiri** di cluster yang sama (`localhost:8888`), user `motokredit` / `motokredit`.  
CORE tetap di DB `motokredit`. Jangan campur tabel.

```bash
docker compose up -d db
```

Buat DB HQ (sekali):

```bash
docker exec motokredit-db psql -U motokredit -d postgres -c "CREATE DATABASE xentrix_hq;"
```

Kalau sudah ada: `already exists` = OK.

- [ ] Container `motokredit-db` healthy
- [ ] Database `xentrix_hq` ada

Atau jalankan skrip: `./scripts/prepare-hq-lab.sh`

---

## 3. Private key lisensi (wajib untuk tab Lisensi)

Berkas **tidak** ada di git: `tools/license/private.pem`.  
Harus **pasangan** `tools/license/public.pem` yang sudah di-commit (CORE verifier).

- [ ] `tools/license/private.pem` ada di mesin ini
- [ ] **Jangan** `openssl genrsa` baru — token tidak akan lolos di CORE

Kalau file hilang: salin dari mesin HQ / backup vendor yang **sama** dengan `public.pem` lab.

Cek:

```bash
test -f tools/license/private.pem && echo "private.pem OK" || echo "HILANG"
```

---

## 4. Arsip package (wajib untuk tab Package)

HQ **tidak** compile dari git. Dropdown hanya membaca folder ini:

```text
releases/patches/
  archive/
    Xentrix-full-1.0.7.zip      ← Full (init / repair / loncat)
    Xentrix-update-1.0.7.zip    ← Delta 1.0.6 → 1.0.7
  staging/
    1.0.7/                      ← alternatif Delta (folder + manifest.json)
```

### 4.1 Full lab @ 1.0.7 (disarankan dulu)

```bash
./scripts/package-prod.sh
# Mesin penyiapan (Docker + Maven + Node). Hasil: Xentrix/app + Xentrix/images/*.tar
# PC buyer memuat tar itu secara lokal, tanpa Maven/npm/pull.

mkdir -p releases/patches/archive
# Root folder Xentrix/ di dalam zip (bukan flat) agar extract → folder Xentrix
zip -r releases/patches/archive/Xentrix-full-1.0.7.zip Xentrix \
  -x "*.DS_Store" -x "**/.DS_Store" -x "__MACOSX/*" \
  -x "Xentrix/.env"
```

Zip ini **besar** (image runtime + pemasang WSL/Docker). Jangan commit ke git.  
Arsip di disk tetap `Xentrix-full-{ver}.zip`; **unduh lewat HQ** selalu bernama `Xentrix.zip`.

- [ ] `releases/patches/archive/Xentrix-full-1.0.7.zip` ada
- [ ] Isi zip punya root `Xentrix/`, **dengan** `installers/` (WSL + Docker), **tanpa** `.env` laptop

### 4.2 Delta (opsional, jangan dicampur Full)

Hanya jika ada patch tangga `from → to`. Lab HQ bisa diuji Full dulu; Delta menyusul saat bump versi.

- [ ] *(opsional)* `Xentrix-update-*.zip` atau `staging/<ver>/manifest.json`

---

## 5. Frontend HQ (sekali)

```bash
cd hq/frontend
npm install
```

- [ ] `npm install` sukses

---

## 6. Boot HQ (dua terminal)

**Terminal A — API**

```bash
cd hq/backend
mvn spring-boot:run
```

Tunggu Flyway V1–V5 + log seed `admin`.

**Terminal B — UI**

```bash
cd hq/frontend
npm run dev
```

- [ ] Health: `http://localhost:8091/api/health`
- [ ] UI: `http://localhost:5175`

---

## 7. Login + master perusahaan

1. Buka `http://localhost:5175`
2. Username **admin** · password **Admin@123**
3. Tab **Perusahaan** → Tambah (contoh: `Lab Cabang Bandung`) + notes opsional → simpan

- [ ] Login sukses (bukan login CORE)
- [ ] Cookie `XENTRIX_HQ_SESSION` (DevTools) — **bukan** `MOTOSESSION`
- [ ] Perusahaan aktif muncul di daftar

Ganti password `Admin@123` sebelum dipakai di jaringan kantor.

---

## 8. Tes lisensi (butuh CORE + private.pem)

### 8.1 Ambil MID dari CORE

1. Jalankan CORE seperti biasa (`:8080` / `:5173`)
2. Login SA → **Pengaturan → Lisensi** tab CORE
3. Salin **kode permintaan / MID** (25 karakter)

- [ ] MID tersalin

### 8.2 Issue di HQ

1. Tab **Lisensi**
2. Pilih perusahaan
3. Tempel MID
4. Jenis **CORE** → Generate → **salin token** (berlaku ~1 jam)
5. Ulangi **EDGE** (longgar, boleh berkali-kali)
6. Jenis **BRANCH**: dropdown seat — `002` merah dulu → Generate → jadi hijau; `003` merah muncul
7. Tidak bisa pilih `004` sebelum `003` pernah di-generate
8. Export CSV (filter aktif)

- [ ] Token CORE tampil
- [ ] Token EDGE tampil
- [ ] BRANCH `002` hijau setelah generate
- [ ] Riwayat bertambah (bukan timpa baris lama)
- [ ] **Tidak** ada tombol blacklist

### 8.3 Redeem di CORE (sebelum 1 jam)

1. Tempel token CORE di tab Lisensi CORE → UNLOCKED
2. Tempel token EDGE → menu Edge un-hide
3. Tempel token BRANCH seat=2 → slot **002** muncul (NONAKTIF, nama kosong)
4. Token CORE kedua setelah sudah UNLOCKED → no-op / “sudah aktif”, bukan error keras wajib

- [ ] CORE unlock
- [ ] EDGE aktif
- [ ] BRANCH `002` terbit

Kalau lewat 1 jam: Generate lagi di HQ (baris riwayat baru).

---

## 9. Tes package Full lewat HQ

1. Tab **Package**
2. Pilih **perusahaan** (wajib)
3. Jenis **Full**
4. Dropdown versi **1.0.7** (dari zip langkah 4.1)
5. Generate / unduh
6. Cek file **`Xentrix.zip`** di Downloads (bukan `Xentrix-full-…`)
7. Extract ke `C:\` → folder `C:\Xentrix`; jika sudah ada: **OK to all** (`.env` aman — tidak di zip; `installers/` ikut Full untuk init pertama)
8. Cek riwayat request di tab yang sama
9. Baca instruksi: init = Full + `Xentrix-init.bat`; update rutin berikutnya = Delta + `Xentrix-update.bat`

- [ ] Dropdown Full tidak kosong
- [ ] Unduhan sukses sebagai `Xentrix.zip`
- [ ] Baris `hq_package_requests` / riwayat UI ada (`artifactName` = `Xentrix.zip`)
- [ ] Pesan UI bahasa Indonesia

Kalau dropdown kosong: zip belum di `archive/` dengan nama `Xentrix-full-{ver}.zip`, atau HQ di-start sebelum zip diletakkan (refresh halaman).

---

## 10. Yang tidak dilakukan di lab ini

| Item | Alasan |
| --- | --- |
| Bump `VERSION` → 1.0.8 | Sesi rilis terpisah (`NOTES-FOR-CURSOR.md`); template sudah `from: 1.0.7` |
| Git-diff live per unduhan HQ | Dilarang HQ §6 |
| Hosting HQ publik / Cloudflare | Internal vendor |
| Blacklist lisensi | Bukan MVP |
| Masukkan HQ ke paket buyer | HQ hanya di mesin vendor |

---

## Port & seed (ringkas)

| Item | Nilai |
| --- | --- |
| HQ UI | `http://localhost:5175` |
| HQ API | `http://localhost:8091` |
| DB | `xentrix_hq` @ `localhost:8888` |
| Login lab | `admin` / `Admin@123` |
| Full zip | `releases/patches/archive/Xentrix-full-1.0.7.zip` |

**Lab hijau?** [ ] Ya · Catatan: ________________________________
