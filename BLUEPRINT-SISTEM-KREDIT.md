# Blueprint MVP — Sistem Perusahaan Pemberi Pinjaman (PT Pembiayaan)

> **Status:** Draft **v0.14** — sumber kebenaran proyek (**fokus MVP, bisa jalan dulu**)  
> **Tanggal:** 23 September 2026  
> **Kedalaman:** Blueprint ringkas + katalog field + **IA/menu mockup MotoKredit (tersegmentasi di dokumen ini)** + rumus flat/denda + sanity check handoff  
> **Referensi:** PDF *Usulan Rancangan Aplikasi Kredit* (referensi saja; dokumen ini yang mengikat)  
> **Bentuk dokumen:** **satu file `.md` ini** (segment jelas) — jangan pecah menu ke file MD baru kecuali nanti disepakati  
> **Brand UI:** **MotoKredit** (folder repo boleh Alfredo)  
> **Platform:** **Web** (React responsive). Bukan native mobile app. Akses lewat browser di HP boleh; native app = nanti, di luar MVP.  
> **Companion:** `OVERVIEW-MVP-STATUS.md` = peta + status saja (bukan sumber field/menu detail).

---

## 0. Keputusan yang sudah dikunci

| No | Topik | Keputusan |
|----|--------|-----------|
| 1 | Badan usaha | **PT Pembiayaan** |
| 2 | Produk | **Kendaraan bermotor** (motor bekas & baru; model data sama) |
| 3 | Metode bunga | **Selalu flat**. Input suku bunga = **% per tahun (p.a.)**. Tenor dalam **bulan** (bebas, mis. 6–12+). Angsuran **dihitung sistem** (override dinamis = pasca-MVP) |
| 4 | Bahasa dokumen & UI | **Bahasa Indonesia penuh** |
| 5 | Kedalaman dokumen | **Blueprint ringkas** |
| 6 | Stack | **Backend:** Java + Spring Boot (**Maven**) · **DB:** PostgreSQL · **UI:** React + **Vite** + **Ant Design** · **Repo:** **monorepo** · **Auth:** **session cookie** (jangan JWT / over-engineer) · **Infra lokal/arah deploy 1 server:** Docker Compose untuk PostgreSQL (app menyusul) |
| 7 | Bentuk dokumen | **Satu file blueprint ini** (tersegmentasi). Overview terpisah hanya untuk status. Pecah file = kemudian bila perlu |
| 8 | Sumber kebenaran | **Dokumen ini (versi header)** · Overview mengikuti · PDF/chat lama yang bentrok = diabaikan |
| 9 | Titik masuk sistem | Berkas kredit **sudah disetujui di luar sistem** → lalu **diinput** ke aplikasi |
| 10 | Analisa kredit | **Tidak ada di MVP** |
| 11 | Otorisasi | **Ada di MVP**. Untuk saat ini **hanya dropping kredit** yang wajib otorisasi. Jenis lain = **menyusul** (lihat §12.6 F). Wajib **snapshot/histori otorisasi**. Alur = **penunjukan 1 tukang otor** + popup realtime + Inbox/Outbox. Katalog → **§5.6 + §12.6** |
| 11a | Otorisasi — Tolak | Status kredit → **`DITOLAK`** (label UI: **Tolak**). Nomor kontrak **tidak** digenerate. Kredit **terkunci total** — **tidak** boleh edit, **tidak** boleh ajukan ulang pada kredit yang sama. Pengaju harus **buat kredit draft baru** (nasabah lama boleh dipakai ulang). Identitas kredit ditolak (No. Referensi Internal) **tidak** di-recycle. Snapshot penolakan tetap tersimpan |
| 11b | Otorisasi — catatan | **Wajib jika Tolak**; **opsional jika Setuju** |
| 11c | Otorisasi — penunjukan & akses | Saat Ajukan Dropping: pengaju **wajib pilih tepat 1** tukang otor (dropdown). Kandidat = user yang SA beri **HAK OTORISASI** untuk jenis terkait (MVP: `DROPPING_KREDIT`) — **bukan** dari kepemilikan menu. Menu **Otorisasi** hanya untuk **melihat** Inbox/Outbox/histori. Self-authorize **boleh**. Assignee boleh diganti selama request masih `MENUNGGU` |
| 11d | Otorisasi — menu vs hak | **Menu** (assignment SA) dan **HAK OTORISASI** (assignment SA) **terpisah**. Menu = navigasi/lihat. Hak = boleh dipilih sebagai tukang otor. Tidak saling mewajibkan (kurangi dependency) |
| 11e | Otorisasi — popup & multi-pending | Assignee yang online: popup detail di **Dashboard** realtime. Offline (merah di dropdown): popup **setelah login**. Tombol **X** = tutup tanpa putusan; buka lagi via Inbox atau relogin. Multi-pending: **satu window stack** → list pilih dulu → double-click buka detail satu-per-satu |
| 11f | Otorisasi — edit saat menunggu | Selama `MENUNGGU`: pengaju boleh **edit data kredit** dan/atau **ganti tukang otor**. Otor selalu lihat **data terbaru**. Ganti assignee: popup lama assignee **hilang realtime** + aksi Setuju/Tolak **diblok backend**; popup muncul di assignee baru (jika online) |
| 11g | Otorisasi — cabut hak | SA **tidak boleh** mencabut HAK OTORISASI suatu jenis dari user jika masih ada request `MENUNGGU` yang ditunjuk ke user itu. Selesaikan (Setuju/Tolak) atau pengaju ganti assignee dulu |
| 11h | Otorisasi — assignee nonaktif/hapus | Request **boleh menggantung**. Tidak ada otor otomatis. Pengaju **wajib ganti tukang otor** lewat edit request |
| 12 | Akses | **Menu-based** (tanpa RBAC role/permission) + **HAK OTORISASI** terpisah (checklist per jenis otor, SA). User bawaan **Security Administrator** punya **semua menu** + semua hak otor; mengalokasikan menu & hak ke user lain. SA **tidak boleh dinonaktifkan / dihapus** |
| 13 | Collection | **Ada di MVP** — layar kerja JTO / DPD / PTP (bukan laporan PDF) |
| 14 | Accounting | **Arah MVP ada** (COA / jurnal / GL) — **tanpa laporan keuangan / generate PDF** untuk sekarang |
| 15 | Menu Laporan & home dashboard angka | **Fitur** laporan + **KPI/angka di home** = **ditunda** (termasuk PDF laporan). **Slot sidebar** Laporan / Notifikasi / Log Aktivitas / Bantuan **boleh tampil** ala mockup sebagai **“Segera hadir”** (bukan fitur jalan) |
| 16 | Audit Trail (modul) | **Paling akhir** — ditunda. Snapshot otorisasi **tetap ada**. Slot menu Log Aktivitas = Segera hadir dulu |
| 17 | Integrasi eksternal | **Tidak di MVP:** OCR, Dukcapil, credit bureau/SLIK, WhatsApp API, payment gateway, Bank API, native mobile, **GPS / geolocation** (foto agunan = upload biasa tanpa metadata lokasi) |
| 18 | Jenis nasabah MVP | **Perorangan saja**. Badan Usaha = **di luar MVP** |
| 19 | Form nasabah | Wizard gaya origination **Step 1–4** (lihat §12). Potongan field MVP vs ditunda sudah disepakati |
| 20 | Form kredit | **Input kontrak kendaraan** pasca-putusan (bukan aplikasi bank umum). Bunga **selalu flat**, tidak bisa diganti. Fasilitas kredit umum (Multiguna/Modal Kerja/Investasi) **tidak dipakai** |
| 21 | Master wilayah | **Menyusul**. MVP: alamat bertingkat sebagai input (teks / dropdown sederhana), belum master BPS penuh |
| 22 | Nomor kontrak | Pola **`XXXX/KRD/YYYY`** (contoh `0001/KRD/2026`). Sequence **global per tahun** (bukan per cabang). Digenerate **hanya** saat **Setuju**. Kredit **`DITOLAK`** tidak mendapat nomor kontrak; kredit draft **baru** yang kemudian Setuju memakai **sequence berikutnya**. No. Referensi Internal kredit ditolak tetap unik & tidak di-recycle ke submission lain |
| 23 | Alamat nasabah | Tetap **2 step** (Step 1 ringkas + Step 2 lengkap); field hierarki kota/kabupaten/kecamatan/kelurahan sesuai §12.1 |
| 24 | Checklist pra-dropping | Sesuai usulan §12.2 D (3 checkbox operasional). Dipakai sebagai gate UX **Ajukan Dropping** bila diaktifkan; **simpan draft** selalu longgar. **Validasi field keras = menyusul** setelah UI selesai (§0 no.35) |
| 25 | Urutan kerja input | **Wajib di awal:** **Nasabah** → **Kredit** (saat input kredit: **pilih nasabah mana**). Lalu **Dropping/otorisasi**. **Agunan boleh nanti** (sebelum atau sesudah drop), tapi saat input: **pilih kredit mana**. Overview kredit menampilkan nasabah + daftar agunan |
| 26 | Field / relasi agunan | Katalog **§12.3**. **Bukan** syarat dropping. Kardinalitas: **1 kredit : banyak agunan** (setiap agunan milik tepat satu kredit — **bukan** N:N). Agunan tidak boleh tanpa kredit |
| 27 | Rumus flat | Lihat **§13**. Pokok = plafon/tenor; bunga/bulan = plafon × (% p.a.) / 12 |
| 28 | Denda | **0,5% per hari** dari (pokok + bunga) baris angsuran yang telat; naik terus sampai baris itu dibayar. Lihat **§13** |
| 29 | LTV (Loan-to-Value) | Hitung bila ada agunan ter-link: `Plafon / Σ Nilai Taksasi agunan × 100%` (arah). **Peringatan** jika > 90% — **bukan** hard-block. Tanpa agunan → LTV kosong/tidak dihitung. Hard-validasi menyusul |
| 30 | Status setelah Setuju / Tolak | **Setuju** → status kredit **`ACTIVE`** (label UI: **Setuju** / **Aktif** operasional). **Tolak** → status kredit **`DITOLAK`** (label UI: **Tolak**) — terminal untuk kredit itu. **Tidak** memakai `DROPPED` / `DISBURSED`. “Pencairan/dropping” = momen Setuju + event accounting Phase 6 |
| 31 | Preview jadwal di form Kredit | **MVP:** preview hitung flat (pokok/bunga/total + tanggal dari JT pertama) — **read-only, tidak persist**. Baris `installment_schedules` nyata hanya saat **Setuju** |
| 31a | Tanggal jatuh tempo jadwal | **Hari anniversary** dari Tanggal Mulai / JT pertama + **clamp ke akhir bulan** (bukan pukul maju). Hari acuan tetap dari tanggal mulai; jika hari itu tidak ada di bulan target → **hari terakhir bulan itu**. Contoh & algoritma → **§12.7 C** |
| 31b | Alokasi ke jadwal (auto debet) | Bukan saat setor teller. Saat **auto debet / EOD** (sesi berikutnya + pembukuan): per baris **pokok → bunga → denda**; prioritas baris **OVERDUE dulu → DUE hari ini**; **jangan** potong `FUTURE` (uang tetap di saldo kontrak). Saldo kurang → **potong sebagian** (`PARTIAL`) — mempengaruhi akumulasi denda. Katalog EOD → **§5.8 B** (belum dibangun) |
| 32 | Pembulatan Rupiah | **Half-up ke Rupiah terdekat** untuk pokok, bunga, angsuran, denda. Selisih sisa tenor diluruskan di **baris terakhir** (pokok). Lihat **§13.4** |
| 33 | Admin / provisi | Field form tetap ada; **tidak mengubah** rumus angsuran flat §13 (biaya terpisah dari angsuran) |
| 34 | Accounting `LOAN_DISBURSED` | Arah **Phase 6** saja. Phase 3/4: opsional stub/catatan event — **jangan** bangun GL penuh |
| 35 | Validasi field (wajib/opsional) | **Untuk sekarang: jangan hard-wajibkan field** di form (nasabah / kredit / agunan / dll.). Fokus UI & alur dulu; **aturan validasi wajib** = fase setelah UI selesai |
| 36 | Cabang / organisasi | MVP = **satu pusat saja**. Seed satu entitas pusat bila perlu. Master multi-cabang + isolasi data antar cabang = **update berikutnya** |
| 37 | Foto agunan | Upload gambar biasa (jenis/slot bebas — admin yang input). **Tanpa GPS**. Jumlah/slot wajib = menyusul bersama paket validasi (§0 no.35) |
| 38 | Brand & shell UI | Brand **MotoKredit**. Login + shell mengikuti **mockup** (Ant Design). Setelah login: **Dashboard notebook kosong** (welcome banner saja; **tanpa** KPI/chart/tabel). Pengaturan “menu awal favorit” = menyusul |
| 39 | Seed SA (dev) | Username **`admin`** / password **`Admin@123`** (ganti di production). SA = semua menu assignable; tidak bisa nonaktif/hapus |
| 40 | IA / struktur menu | Sidebar **mengikuti mockup** (§7). Mapping label mockup → modul bisnis **terkunci di §7** (satu dokumen, tersegmentasi — **bukan** MD menu terpisah) |
| 41 | Kardinalitas inti | **1 nasabah : banyak kredit**. **1 kredit : banyak agunan**. (Setiap kredit wajib tepat satu nasabah; setiap agunan wajib tepat satu kredit.) |
| 42 | Teller MVP (Phase 4A) | **Cash saja**. Transfer/bank = sesi pembukuan/neraca. Menu **Teller** sendiri (bukan lewat Jadwal Angsuran). Fitur sekarang: **setoran cash + lihat saldo kontrak**. Auto debet / EOD = **sesi berikutnya** (wajib masuk pembukuan). Katalog → **§5.8 A + §12.8** |
| 42a | Saldo | **Per kontrak kredit** (`loan_contract`), bukan per data nasabah. Nama arah: **saldo kontrak** (setoran masuk ke saldo kontrak yang dipilih) |
| 42b | Alur setoran | Pilih **nasabah** → dropdown **kontrak milik nasabah** → pilih satu → isi **nominal** + **tanggal**. Nominal berapa pun boleh (mengisi saldo). Validasi keras / slip print teller = **nanti** (catat saja) |
| 42c | Reversal setoran | Teller yang sama boleh ajukan; **butuh otorisasi** (jenis & alur = diskusi berikutnya). **Tidak diblok** meski saldo sudah terpakai auto debet → saldo boleh **negatif**. Overlimit teller + detail otorisasi reversal = **setelah** teller basic non-otorisasi + menu SA |
| 42d | COA teller | Event setoran/reversal arah pakai **COA placeholder** dulu; mapping nyata + transfer bank saat diskusi pembukuan/neraca |
| 42e | Pelunasan dipercepat | **Ditunda** (menu berikutnya) |

### Catatan ruang lingkup “laporan” & slot mockup

Untuk sekarang yang penting sistem **bisa jalan** (transaksi operasional).

- **Fitur ditunda:** generate **PDF laporan**, **KPI/angka di home**, modul **Audit Trail** penuh.  
- **Slot UI mockup** (Laporan, Notifikasi, Log Aktivitas, Bantuan): boleh ada di sidebar → isi **“Segera hadir”**.  
- **Tetap ada (fitur):** layar operasional Collection (JTO/DPD/PTP) dan layar kerja accounting (COA/jurnal/GL) tanpa “laporan PDF”.  
- **Dashboard:** shell + welcome saja (notebook kosong) — **bukan** dashboard angka.

---

## 1. Visi MVP (sempit)

Sistem web untuk **mencatat dan menjalankan** kredit yang sudah diputus di luar sistem:

1. Input **nasabah** + **data kredit/kontrak** (wajib link nasabah) → **dropping + otorisasi**  
2. Input **agunan kendaraan** (rekam data + foto) — **boleh nanti / sebelum/sesudah drop**, wajib terkait **tepat satu** kredit; **1 kredit : banyak agunan**  
3. **Otorisasi** dropping + **snapshot/histori**  
4. **Jadwal angsuran flat** → **pembayaran + alokasi** → **reversal**  
5. **Collection** — layar JTO / DPD / PTP  
6. **Accounting** — event → jurnal → GL (bertahap; **tanpa laporan PDF**)  

**Ditunda:** modul Audit Trail (paling akhir), **fitur** Laporan/PDF, home dashboard **angka**, multi-cabang, hard-validasi field, GPS. Slot menu mockup terkait boleh “Segera hadir”.

### Tiga mesin (versi MVP)

1. **Loan Engine** — pokok, bunga flat, angsuran, outstanding, jatuh tempo, DPD, alokasi bayar, reversal  
2. **Accounting Engine** — event → jurnal → GL (tanpa paket laporan PDF di MVP ini)  
3. **Otorisasi** — HAK OTORISASI (SA) + penunjukan assignee + menu Inbox/Outbox + popup + snapshot (bukan RBAC; bukan modul audit trail penuh)

---

## 2. Alur bisnis MVP

```
[ Proses kredit di LUAR sistem: analisa + putusan ]
                    │
                    ▼
         INPUT NASABAH (Perorangan)
                    │
                    ▼
         INPUT DATA KREDIT / KONTRAK
         (wajib link nasabah; Keterangan bebas)
                    │
         ┌──────────┴──────────┐
         ▼                     ▼
  OTORISASI DROPPING           INPUT AGUNAN (boleh nanti)
  → pilih 1 tukang otor          → wajib pilih **satu** kredit
  → popup + Inbox/Outbox         → **1 kredit : banyak agunan**
  → Setuju → ACTIVE + jadwal     → bukan multi-link agunan
  → Tolak  → DITOLAK (kredit baru)
         │
         ▼
  PEMBAYARAN + ALOKASI / REVERSAL
         ├──► ACCOUNTING EVENT → JURNAL → GL (bertahap)
         └──► COLLECTION — JTO / DPD / PTP
```

**Syarat dropping:** nasabah + data kredit (+ checklist operasional bila dipakai). **Agunan bukan syarat dropping.**

**Tidak ada di alur MVP sekarang:** Credit Analysis, Approval komite analisa, home dashboard **angka/KPI**, fitur Laporan/PDF, modul Audit Trail, multi-cabang, GPS foto.

---

## 3. Scope MVP — masuk vs tidak masuk

### Masuk MVP

| Area | Isi |
|------|-----|
| Master data dasar | **Satu pusat** (seed); produk, parameter, bank/kas. Multi-cabang = belakangan |
| User & menu | User bawaan **Security Administrator** (semua menu + semua HAK OTORISASI); alokasi **menu** dan **hak otorisasi** ke user lain; SA tidak bisa nonaktif/hapus |
| Nasabah | Input & lihat data nasabah **Perorangan** (wizard Step 1–4; field longgar — validasi keras menyusul) |
| Kredit/kontrak | Input kontrak **kendaraan + flat** yang sudah disetujui luar sistem + **Keterangan**; **wajib link nasabah** |
| Kendaraan/agunan | Rekam data §12.3; **wajib terkait tepat satu kredit**; **1 kredit : banyak agunan**; **bukan** gate dropping; boleh diinput **nanti** setelah kredit ada |
| Otorisasi | Submenu **Otorisasi** (Inbox/Outbox) + **HAK OTORISASI** (SA) + popup Dashboard + **snapshot**; **hanya dropping** untuk saat ini; penunjukan 1 assignee |
| Jadwal | Generate & lihat angsuran **flat** |
| Payment | Penerimaan, alokasi, reversal |
| Collection | Layar kerja **JTO, DPD, PTP** |
| Accounting | COA, jurnal, GL (arah otomatis; **tanpa laporan PDF**) |

### Tidak masuk MVP (sekarang)

- Modul **analisa kredit**  
- Nasabah **Badan Usaha**  
- Form aplikasi kredit bank umum (Multiguna / Modal Kerja / Investasi; bunga non-flat)  
- RBAC klasik (role / permission matrix)  
- **Menu LAPORAN** & **home dashboard angka** sebagai **fitur jalan** (slot “Segera hadir” OK)  
- **Generate PDF laporan** (apa pun jenisnya)  
- Modul **Audit Trail** (ditunda **paling akhir**; snapshot otorisasi tetap ada)  
- OCR, Dukcapil, bureau/SLIK, WA API, payment gateway, Bank API, native mobile, **GPS / geolocation**  
- Master wilayah BPS penuh  
- **Multi-cabang** & isolasi data antar cabang  
- **N:N agunan↔kredit** / “tambah link ke kredit lain” (v0.10 diganti: **1 kredit : banyak agunan** saja)  
- Batasan palsu “1 nasabah = 1 kredit saja” — yang benar **1 nasabah : banyak kredit** 
- Hard-validasi field wajib (menyusul setelah UI)  
- Restrukturisasi penuh, write-off/recovery lengkap, fraud dashboard, month-end closing super lengkap — kecuali diminta nanti

---

## 4. Stack teknologi

| Lapisan | Pilihan (v0.12) |
|---------|-----------------|
| Brand UI | **MotoKredit** |
| Frontend | React + **Vite** + **TypeScript** + **Ant Design** — web responsive |
| Backend | Java, **Spring Boot**, REST API, build **Maven** |
| Database | **PostgreSQL** (Compose untuk lokal/arah 1 server) |
| Repo | **Monorepo** (`backend/` + `frontend/`) |
| Auth | **Session cookie** (Spring Security + React; jangan JWT-heavy) |
| UI login / shell | Ikuti **mockup** (§7.2); Dashboard = notebook kosong |
| Infrastruktur (arah) | Nginx, HTTPS, backup; Compose PostgreSQL dulu |

- Pesan UI / popup / warning: **Bahasa Indonesia**  
- Stack di atas: **dikunci** (§0 no.6, 38–40)

## 5. Modul MVP (ringkas)

### 5.1 Master data dasar

- **Pusat** — seed satu entitas pusat (bukan multi-cabang di MVP)  
- Produk  
- Parameter sistem (bunga default, urutan alokasi, denda — sesuai kebutuhan)  
- Bank / kas / rekening perusahaan  

Multi-cabang = update berikutnya (§0 no.36).
### 5.2 User & akses berbasis menu (bukan RBAC) + hak otorisasi

- Saat sistem siap pakai: ada **1 user bawaan = Security Administrator** (`admin` / `Admin@123` di dev — §0 no.39)  
- SA memiliki **semua menu assignable** aktif + **semua HAK OTORISASI** (jenis MVP: `DROPPING_KREDIT`)  
- SA membuat user lain dan:
  - **Mengaktifkan menu** (checklist) per user — navigasi / melihat layar  
  - **Memberi HAK OTORISASI** per jenis (checklist terpisah) — siapa boleh **dipilih** sebagai tukang otor  
- Rekomendasi UI: form User (profil + checklist **menu** + checklist **hak otorisasi**); item sidebar Setting dapat menunjuk layar yang sama / tab terpisah  
- SA **tidak boleh dinonaktifkan** dan **tidak boleh dihapus**  
- Tidak ada role/permission klasik  
- **Menu Otorisasi** ≠ hak memutus. Menu = Inbox / Outbox / buka detail. **Memutus (Setuju/Tolak)** hanya jika user itu adalah **assignee** request yang `MENUNGGU` **dan** masih punya HAK OTORISASI jenis terkait  
- Setelah login: landing **Dashboard** (notebook kosong + **popup otor** bila ada pending sebagai assignee). Pengaturan menu awal favorit = menyusul  

Contoh: User A → menu Nasabah, Kredit, Dropping (pengaju). User B → HAK OTORISASI dropping + (opsional) menu Otorisasi. A menunjuk B saat ajukan; hanya B yang boleh Setuju/Tolak request itu.

**Cabut HAK OTORISASI:** diblok jika masih ada request `MENUNGGU` dengan `assignee_user_id` = user tersebut (untuk jenis yang dicabut). Selesaikan atau ganti assignee dulu.

### 5.3 Nasabah

Input data nasabah **Perorangan** lewat wizard Step 1–4 (identitas, alamat, kontak/darurat, pekerjaan & kapasitas).  

Field **belum di-hard-wajibkan** — validasi menyusul setelah UI (§0 no.35).

**Relasi ke kredit (terkunci §0 no.41):**

- **1 nasabah : banyak kredit** — satu orang boleh punya beberapa kontrak  
- Setiap **kredit** wajib tepat **satu nasabah** (lookup saat input kredit)

Ringkasan kredit di layar nasabah (opsional ringan untuk operasional) — **bukan** home dashboard angka / fitur laporan.

**Katalog field lengkap + status MVP/ditunda → §12.1.**

### 5.4 Kendaraan / agunan

Rekam data **agunan kendaraan** (di bawah **Proses Pinjam**). **Bukan syarat dropping.** **Boleh diinput nanti** setelah kredit ada.

Aturan relasi (**v0.11**):

- Saat input agunan: **wajib pilih kredit mana** (tidak mengambang)  
- **1 kredit : banyak agunan** — satu kredit boleh banyak agunan; **satu agunan tepat satu kredit**  
- **Bukan N:N** — tidak ada “tambah link ke kredit lain” dari detail agunan  
- Waktu input: **sebelum atau sesudah** dropping (asal kredit sudah tersimpan)  
- Overview kredit: tampilkan nasabah + daftar agunan milik kredit itu  

Cakupan field (katalog §12.3):

1. **Informasi Kendaraan** — jenis, merk, type, tahun, nopol, mesin, rangka, warna  
2. **STNK** — nomor, tanggal berlaku mulai, tanggal berakhir  
3. **BPKB** — atas nama, nomor, tanggal dikeluarkan, pemilik  
4. **Nilai Taksasi** + **Keterangan**  
5. **Foto** — upload gambar biasa (tanpa GPS; slot/jenis bebas untuk sekarang)  

Field **belum di-hard-wajibkan**.

### 5.5 Input data kredit / kontrak

Input hasil putusan luar untuk **kredit kendaraan + bunga flat** (bukan form pengajuan bank umum).

Ringkasan field:

- Lookup **nasabah** — **wajib link** untuk alur dropping  
- Agunan: **tidak wajib** untuk dropping; daftar agunan milik kredit tampil di overview (dikelola dari menu Agunan; **N : 1**)  
- **LTV** read-only bila ada Σ nilai taksasi agunan kredit itu — peringatan jika **> 90%** (bukan hard-block); kosong jika belum ada agunan  
- Nomor kontrak **`XXXX/KRD/YYYY`** — **kosong sampai dropping otorisasi berhasil**; sequence **global per tahun**  
- Harga kendaraan, DP, plafon, tenor (**bulan**), suku bunga **flat % per tahun**, angsuran **hitung sistem** (§13)  
- Biaya admin/provisi (jika dipakai)  
- Rekening pencairan  
- Marketing / AO, **Keterangan** (teks bebas)  
- Checklist pra-dropping (3 item operasional) — gate UX Ajukan Dropping; field lain longgar (§0 no.35)  

**Katalog field lengkap → §12.2.**

Status arah MVP:

```
DRAFT_INPUT → MENUNGGU_OTORISASI_DROPPING → ACTIVE → PAID_OFF
                                           ↘ DITOLAK   (terminal; tidak kembali ke draft)
```

Label UI status kredit: Draft input → Menunggu otorisasi dropping → **Setuju / Aktif** → Lunas; atau **Tolak**.  
**Tidak ada** state `DROPPED` / `DISBURSED` terpisah — Setuju = go-live ke `ACTIVE`. Tolak = `DITOLAK` (kunci total; buat kredit baru jika mau lanjut).

### 5.6 Otorisasi (MVP) — dropping kredit

Satu-satunya transaksi wajib otorisasi di MVP: **dropping kredit**.  
Jenis lain = **DITUNDA / menyusul** (daftar singkat §12.6 F).  
Ini **bukan** modul Audit Trail; audit trail penuh = paling akhir.

#### Prinsip (terkunci v0.12)

1. **Satu assignee** per request (`MENUNGGU`) — dipilih pengaju saat Ajukan Dropping.  
2. **Kandidat dropdown** = user ber-**HAK OTORISASI** jenis `DROPPING_KREDIT` (setelan SA). Menu tidak menentukan kandidat.  
3. **Online** (session aktif sekarang) = bg putih di dropdown; **offline tapi kandidat** = warna merah (tetap bisa dipilih).  
4. **Self-authorize boleh** (pilih diri sendiri jika punya hak).  
5. **Menu Otorisasi** = Inbox (sebagai assignee) + Outbox (sebagai pengaju) + akses detail/histori. Bukan “antrian terbuka semua orang”.  
6. **Popup Dashboard** realtime untuk assignee; multi-pending → stack list → buka satu-per-satu.  
7. Selama `MENUNGGU`: data kredit & assignee **boleh diubah** pengaju; setelah Setuju/Tolak: **kunci**.

#### Siapa yang akses

| Aktor | Akses |
|-------|--------|
| Pengaju (menu Kredit / Dropping) | Ajukan Dropping + pilih 1 tukang otor; edit data/assignee selama `MENUNGGU`; lihat status di form kredit; **Outbox** (jika punya menu Otorisasi) |
| Tukang otor (assignee) | **Popup** Dashboard + **Inbox**; Setuju / Tolak / X (tutup); hanya untuk request yang ditunjuk ke dirinya |
| User lain (bukan assignee) | **Tidak** boleh Setuju/Tolak request itu (diblok API), meski punya HAK / menu |
| SA | Semua menu + semua hak; boleh self-authorize; mengatur HAK OTORISASI |

#### Alur flow (bukan pixel UI)

```
[Kredit] DRAFT_INPUT → centang checklist → Ajukan Dropping
        → pilih tepat 1 tukang otor (dropdown kandidat HAK OTORISASI)
        → status kredit MENUNGGU_OTORISASI_DROPPING
        → buat otorisasi_request
             (jenis=DROPPING_KREDIT, status=MENUNGGU, assignee=user dipilih)
                    │
         ┌──────────┴──────────┐
         ▼                     ▼
  Assignee ONLINE         Assignee OFFLINE
  → popup Dashboard       → popup setelah login
     segera (realtime)
                    │
                    ▼
        [Popup / Inbox] review data terbaru
        → Setuju (+ catatan opsional)
        → Tolak  (+ catatan WAJIB)
        → X = tutup saja (tetap MENUNGGU; buka lagi Inbox / relogin)
                    │
         ┌──────────┴──────────┐
         ▼                     ▼
      SETUJU                 TOLAK
  • no. kontrak            • status kredit → DITOLAK
    XXXX/KRD/YYYY            (label UI: Tolak)
  • jadwal flat §13        • no. kontrak tidak digenerate
  • status → ACTIVE        • jadwal tidak terbentuk
    (label: Setuju/Aktif)  • kredit terkunci total
  • request → DISETUJUI    • tidak edit / tidak ajukan ulang
  • snapshot + hilang      • buat kredit draft BARU
    dari Inbox menunggu      (nasabah lama OK)
                           • request → DITOLAK + snapshot
                           • No. Ref Internal ditolak tidak di-recycle;
                             Setuju kredit baru = sequence no. kontrak berikutnya
```

#### Ganti assignee / edit halfway (saat `MENUNGGU`)

```
Pengaju edit assignee A → B
  → backend: assignee_user_id = B; hanya B boleh Setuju/Tolak
  → popup A: hilang realtime (atau disable + block API jika masih terbuka)
  → popup B: muncul realtime jika B online; jika offline → saat B login
Pengaju edit data kredit (plafon, dll.)
  → request tetap sama; detail otor selalu data TERBARU (bukan snapshot sampai putusan)
```

#### Status request (`otorisasi_requests`)

| Status request | Arti |
|----------------|------|
| `MENUNGGU` | Menunggu putusan assignee |
| `DISETUJUI` | Putusan Setuju; efek dropping jalan |
| `DITOLAK` | Putusan Tolak; kredit → `DITOLAK` (terminal) |

Status **kredit/kontrak** (`loan_contracts`):

```
DRAFT_INPUT → MENUNGGU_OTORISASI_DROPPING → ACTIVE → PAID_OFF
                                           ↘ DITOLAK
```

**Katalog field lengkap (Inbox/Outbox, popup, detail, aksi, snapshot, efek, hak) → §12.6.**  
**Katalog jadwal angsuran → §12.7.**

### 5.7 Jadwal angsuran (flat)

- Generate jadwal **saat otorisasi dropping Setuju** (satu transaksi dengan nomor kontrak + status `ACTIVE`)  
- Sumber tanggal: field kredit **“Tanggal Mulai / Jatuh Tempo pertama”** → baris 1 = tanggal itu; baris berikutnya = +1 bulan kalender dengan **hari anniversary + clamp ke akhir bulan** (lihat §12.7 C) — **bukan** pukul maju ke bulan berikutnya  
- Setiap baris: no. angsuran, tanggal jatuh tempo, pokok, bunga, total, **denda awal = 0**, status awal `FUTURE` atau `DUE`  
- Rumus pokok/bunga/denda → **§13**; pembulatan → **§13.4**  
- Status angsuran: `FUTURE | DUE | PARTIAL | PAID | OVERDUE`  
- **Phase 3:** generate saja (side-effect Setuju). **Lihat jadwal** = menu Jadwal. **Setoran** = Phase **4A** (Teller). **Auto debet** = Phase **4B** + pembukuan  
- Katalog field lengkap → **§12.7**

### 5.8 Payment / Teller (setoran → saldo kontrak → auto debet)

Pemisahan tegas:

| Lapisan | Siapa | Kapan | Efek |
|---------|-------|-------|------|
| **A. Setoran teller** | Menu **Teller** | Phase **4A** (sekarang di dokumen) | Cash masuk → **naikkan saldo kontrak** |
| **B. Auto debet / EOD** | Job sistem | **Sesi berikutnya** (+ pembukuan/neraca) | Potong saldo → baris jadwal |
| **C. Reversal setoran** | Teller + **otorisasi** | Setelah teller basic; detail otor = diskusi berikutnya | Kurangi saldo (boleh **negatif**) |

#### A. Setoran cash + lihat saldo (Phase 4A — `TERKUNCI` arah)

- **Cash saja.** Transfer / bank / potong rekening = sesi pembukuan.  
- Menu **Teller** sendiri — **bukan** lewat Jadwal Angsuran (teller belum tentu punya menu Jadwal).  
- **Saldo kontrak** = bound ke `loan_contract` (bukan saldo global per nasabah).  
- Alur UI: pilih **nasabah** → dropdown **kontrak milik nasabah** (arah: status `ACTIVE`) → pilih satu → **nominal** + **tanggal** → simpan setoran → saldo kontrak naik.  
- Nominal **berapa pun** boleh (tampung di saldo).  
- Lihat **saldo berjalan** + histori setoran (ringkas) di layar Teller.  
- Pembayaran **tidak dihapus**; koreksi lewat **reversal** (lapisan C).  
- **Validasi keras / slip print teller** = **nanti** (catat di §12.8).  
- COA: arah event `TELLER_DEPOSIT` pakai **placeholder** sampai sesi pembukuan.  
- Katalog field → **§12.8**.

#### B. Auto debet / EOD — `DITUNDA` (note wajib)

> **Jangan bangun di Phase 4A.** Harus masuk **pembukuan + neraca** saat sesi EOD/accounting.

Arah aturan (sudah dicatat, belum dikatalog penuh):

- Sumber dana = **saldo kontrak**.  
- Prioritas baris: **OVERDUE** dulu → **DUE hari ini**. **Jangan** potong baris `FUTURE` (uang tetap di saldo sampai minimal due).  
- Dalam satu baris: **pokok → bunga → denda** (§0 no.31b). Sisa saldo → baris berikutnya yang eligible.  
- Saldo tidak cukup → **potong sebagian** (`PARTIAL`) — mempengaruhi akumulasi denda ke depan.  
- Event arah: `AUTO_DEBIT` / EOD batch → jurnal (Phase 6+).

#### C. Reversal setoran — note (detail + otorisasi menyusul)

- Diajukan teller (boleh teller yang sama).  
- **Wajib otorisasi** (jenis HAK / assignee = diskusi berikutnya).  
- **Tidak diblok** meskipun dana sudah terpakai auto debet → **saldo boleh negatif**.  
- Overlimit teller = dibahas **setelah** teller basic non-otorisasi + menu SA.

#### D. Di luar sekarang

- Pelunasan dipercepat — ditunda (§0 no.42e).  
- Alokasi langsung setoran ke jadwal tanpa saldo — **bukan** model MVP (usang).

### 5.9 Collection (layar kerja, bukan laporan PDF)

- **Phase 5** — layar JTO / DPD / PTP  
- **JTO** — daftar jatuh tempo  
- **DPD** — bucket keterlambatan  
- **PTP** — janji bayar (tanggal, jumlah, hasil, tindak lanjut)  

Layar ini **tetap tampil** di menu Collection. Bukan generate PDF.

### 5.10 Accounting (tanpa laporan PDF)

```
Transaksi → Accounting Event → Journal Rule → Journal Entry → GL
```

Event arah (dibangun penuh di **Phase 6**):

- `LOAN_DISBURSED` / dropping — **arah Phase 6**; Phase 3 boleh stub/catatan saja, **jangan** bangun GL penuh  
- `TELLER_DEPOSIT` / `TELLER_DEPOSIT_REVERSED` — arah Phase 4A+; **COA placeholder** dulu  
- `AUTO_DEBIT` / EOD — **sesi berikutnya** bersama pembukuan (jangan di 4A)  
- `PAYMENT_RECEIVED` — arah legacy/alias alokasi jadwal; di MVP diganti alur setoran→saldo→auto debet  
- `PAYMENT_REVERSED`  

**Kerangka COA (draft):**

```
1xxx ASET        — Kas, Bank, Piutang pembiayaan, …
2xxx LIABILITAS  — …
3xxx EKUITAS     — …
4xxx PENDAPATAN  — Bunga, admin, denda, …
5xxx BEBAN       — …
```

Tidak termasuk di MVP sekarang: neraca/laba-rugi/arus kas sebagai **laporan PDF**, trial balance cetak, dll. Layar GL/jurnal untuk operasional boleh ada.

### 5.11 Ditunda — Audit Trail & Laporan

| Ditunda | Keterangan |
|---------|------------|
| Modul Audit Trail | Paling akhir; field-level / menu audit |
| Menu LAPORAN | Outstanding, aging, collection report, dll. |
| Home dashboard angka | Ringkasan KPI di beranda |
| Generate PDF laporan | Semua jenis PDF laporan |

---

## 6. Struktur database (skema logis MVP)

```
auth_access/   users, user_menus, user_hak_otorisasi
               (tanpa roles/permissions; tanpa audit_logs di MVP awal)
               flag/proteksi: user Security Administrator tidak bisa nonaktif/hapus
               user_hak_otorisasi: (user_id, jenis_otorisasi) — MVP: DROPPING_KREDIT
               cabut hak diblok jika masih ada otorisasi_requests MENUNGGU
                 dengan assignee_user_id = user & jenis sama

master/        organization_unit / pusat (seed satu pusat — bukan multi-cabang MVP),
               products, parameters, banks, cash_accounts

customer/      debtors (Perorangan; wizard field sesuai §12.1; tanpa badan usaha di MVP)

collateral/    vehicles / agunan
                 (field §12.3: info kendaraan, STNK, BPKB, nilai_taksasi, keterangan)
                 **loan_contract_id** wajib (FK) — **1 kredit : banyak agunan**; bukan N:N
               vehicle_photos (file upload saja — tanpa GPS lat/long)

loan/          loan_contracts
                 (status: DRAFT_INPUT | MENUNGGU_OTORISASI_DROPPING | ACTIVE | DITOLAK | PAID_OFF;
                  debtor_id wajib untuk alur dropping;
                  nomor_kontrak kosong sampai Setuju — sequence GLOBAL per tahun;
                  No. Referensi Internal unik; kredit DITOLAK tidak di-recycle;
                  tanggal_mulai_jt_pertama untuk generate)
               installment_schedules
                 (loan_contract_id; no_angsuran; tgl_jatuh_tempo; pokok; bunga; total;
                  denda; status FUTURE|DUE|PARTIAL|PAID|OVERDUE — generate penuh saat Setuju)

otorisasi/     otorisasi_requests
                 (jenis=DROPPING_KREDIT MVP;
                  status MENUNGGU|DISETUJUI|DITOLAK;
                  link loan_contract; user_pengaju_id; assignee_user_id;
                  waktu ajukan; waktu ganti assignee terakhir)
               otorisasi_snapshots
                 (salinan putusan: plafon, tenor, bunga, angsuran, nasabah ringkas,
                  agunan ringkas jika sudah ter-link (opsional), no. kontrak,
                  user pengaju, user otorisasi (=assignee yang memutus),
                  waktu putusan, keputusan, catatan)

payment/       contract_balances
                 (loan_contract_id UNIQUE; saldo_berjalan — boleh negatif setelah reversal)
               teller_deposits
                 (loan_contract_id; debtor_id; nominal; tanggal_setor; user_teller_id;
                  status POSTED|REVERSED; cara_bayar=CASH MVP)
               teller_deposit_reversals
                 (deposit_id; nominal; alasan; status MENUNGGU_OTOR|DISETUJUI|DITOLAK;
                  — otorisasi menyusul; efek: saldo boleh negatif)
               auto_debit_runs / auto_debit_allocations  — DITUNDA (EOD + pembukuan)
                 (arah: potong saldo → installment; pokok→bunga→denda; OVERDUE lalu DUE)

collection/    collection_notes, promises_to_pay

accounting/    chart_of_accounts, accounting_events, journal_rules,
               journal_entries, journal_lines, general_ledger
```

**Belum di MVP:** `audit_logs` (modul), skema reporting/PDF, `credit_analysis`, role/permission, multi-cabang, GPS metadata foto, tabel N:N `loan_collateral_links` (diganti FK langsung di agunan).

---

## 7. Struktur menu & IA (mockup MotoKredit) — v0.12

Semua detail menu **ada di dokumen ini** (bukan file MD terpisah). Overview hanya meringkas.

### 7.1 Prinsip

- **Dashboard** = notebook kosong (welcome + quote); area KPI/chart/tabel mockup = **tidak dibangun**. **Phase 3:** popup otorisasi pending di Dashboard (lihat §5.6 / §12.6 C).  
- **Menu-based access:** item hanya jalan jika diaktifkan untuk user (kecuali Dashboard sebagai landing semua user login).  
- **HAK OTORISASI:** terpisah dari menu — diatur di Setting / User (§5.2).  
- Slot **Laporan / Notifikasi / Bantuan / Log Aktivitas** = **“Segera hadir”** dulu.  
- Setelah login → **Dashboard** (default; + popup otor bila ada pending assignee). Pengaturan menu awal favorit = menyusul.

### 7.2 Pohon sidebar (label mockup)

```
DASHBOARD              ← notebook kosong (landing default)
SETTING
  ├── User             ← buat/edit user + checklist menu + checklist HAK OTORISASI
  └── Aktifkan Menu    ← boleh alias ke layar User (tab/fokus checklist menu)
MASTER
  ├── Pusat            ← seed satu entitas (read/edit ringan)
  ├── Produk
  ├── Parameter
  └── Bank & Kas
TELLER                 ← Setoran cash + lihat saldo kontrak — Phase 4A
                          (reversal+otor, auto debet/EOD = menyusul)
PROSES PINJAM
  ├── Nasabah          ← Phase 2
  ├── Kredit           ← Phase 3 (wajib pilih nasabah)
  ├── Dropping         ← ajukan / pantau — Phase 3
  ├── Otorisasi        ← Inbox + Outbox + detail putusan — Phase 3
                          (popup otor di Dashboard; hak memutus = HAK OTORISASI + assignee)
  ├── Agunan           ← Phase 3 (setelah kredit ada; bukan syarat drop)
  └── Jadwal Angsuran  ← lihat jadwal ACTIVE (generate Setuju; bukan layar teller)
PEMBUKUAN
  ├── COA
  ├── Jurnal
  └── GL               ← Phase 6
COLLECTION             ← JTO / DPD / PTP — Phase 5
  ├── JTO
  ├── DPD
  └── PTP
LAPORAN                ← Segera hadir (fitur ditunda)
NOTIFIKASI             ← Segera hadir
BANTUAN                ← Segera hadir
LOG AKTIVITAS          ← Segera hadir (Audit Trail ditunda)
```

> **Collection** tidak ada di mockup asli — **tetap dimasukkan** ke sidebar MVP karena modul ada di scope (§0 no.13). Posisi: setingkat grup utama (di bawah Pembukuan / sebelum slot Laporan).

### 7.3 Mapping label → modul → phase → menu_code (arah)

| Label UI (mockup / sidebar) | Modul bisnis | Phase fitur | `menu_code` (arah) | Keterangan |
|-----------------------------|--------------|-------------|--------------------|------------|
| Dashboard | Shell landing | 1 | `DASHBOARD` | Selalu tersedia setelah login; tanpa KPI |
| Setting / User | User admin | 1 | `SETTING_USER` | + checklist menu + **HAK OTORISASI** |
| Setting / Aktifkan Menu | Alokasi menu | 1 | `SETTING_MENU` | Boleh sama layar dengan User (tab menu) |
| Master / Pusat | Org unit | 1 | `MASTER_PUSAT` | Seed satu pusat |
| Master / Produk | Produk | 1 | `MASTER_PRODUK` | |
| Master / Parameter | Parameter | 1 | `MASTER_PARAMETER` | Seed bunga default, denda, alokasi |
| Master / Bank & Kas | Bank + kas | 1 | `MASTER_BANK_KAS` | |
| Teller | Setoran cash + saldo kontrak | 4A | `TELLER` | Cash only; bukan lewat Jadwal. Reversal+otor & EOD menyusul |
| Proses Pinjam / Nasabah | Nasabah | 2 | `NASABAH` | |
| Proses Pinjam / Kredit | Kredit | 3 | `KREDIT` | Wajib pilih nasabah |
| Proses Pinjam / Dropping | Ajukan dropping | 3 | `DROPPING` | |
| Proses Pinjam / Otorisasi | Otorisasi dropping | 3 | `OTORISASI` | Inbox (assignee) + Outbox (pengaju); putusan hanya jika assignee |
| Proses Pinjam / Agunan | Agunan | 3 | `AGUNAN` | Wajib pilih **satu** kredit; 1 kredit : banyak agunan |
| Proses Pinjam / Jadwal | Jadwal angsuran | 3–4 | `JADWAL` | Generate di Setuju; lihat jadwal — **bukan** layar setor teller |
| Pembukuan /* | Accounting | 6 | `PEMBUKUAN_*` | Placeholder sampai Phase 6 |
| Collection /* | Collection | 5 | `COLLECTION_*` | |
| Laporan | — | akhir | `LAPORAN` | Segera hadir |
| Notifikasi | — | — | `NOTIFIKASI` | Segera hadir |
| Bantuan | — | — | `BANTUAN` | Segera hadir |
| Log Aktivitas | Audit Trail | akhir | `LOG_AKTIVITAS` | Segera hadir |

### 7.4 Login (mockup) — potongan MVP

**Ikut:** split hero + form; brand MotoKredit; username/password; tombol Masuk; copy ID.

**Phase 1 potong / stub:**
- “Lupa password?” → arahkan Hubungi IT Support (belum ada reset flow)  
- “Login dengan Akun Perusahaan” → **disembunyikan** (belum SSO)  
- Selector bahasa → **disembunyikan** (UI hanya Indonesia)

### 7.5 Yang tidak dibangun di shell

- KPI cards, chart, tabel JTO di home (area coretan merah mockup)  
- Fitur nyata Laporan / Notifikasi badge / Log Aktivitas / Bantuan (hanya Segera hadir)

---

## 8. Roadmap phase (MVP) + smoke test

Prinsip: **satu phase selesai + smoke test lulus → baru lanjut.**  
Fokus: **bisa jalan**. Field **belum hard-wajib** (§0 no.35).  
**Urutan wajib awal:** Nasabah → Kredit (+ otorisasi). **Agunan boleh nanti** (Phase 3, setelah kredit ada).

| Phase | Nama | Cakupan inti | Smoke test (arah) |
|-------|------|--------------|-------------------|
| **1** | Foundation | Monorepo Spring+React+AntD; login mockup; session cookie; seed SA; User + menu + **HAK OTORISASI**; Master pusat/produk/parameter/bank-kas; shell + **Dashboard kosong** (+ hook popup otor nanti Phase 3); slot Segera hadir | SA tidak bisa dihapus/nonaktif; user tanpa menu X tidak buka X (API+UI); landing = Dashboard kosong |
| **2** | Nasabah | CRUD nasabah Perorangan wizard §12.1 (**tanpa** agunan/kredit) | Simpan & cari nasabah |
| **3** | Kredit + Otorisasi + Agunan | Input kredit **wajib pilih nasabah**; preview jadwal; Ajukan Dropping + **pilih 1 tukang otor** (HAK OTORISASI); popup/Inbox/Outbox; Setuju/Tolak + snapshot; Setuju → no. kontrak + jadwal + `ACTIVE`; Tolak → `DITOLAK` (kunci; kredit baru). **Agunan:** CRUD §12.3. **Bukan** payment/GL | Tanpa Setuju tidak aktif; Setuju → kontrak+jadwal+`ACTIVE`; Tolak → `DITOLAK`+snapshot+tidak ajukan ulang; ganti assignee realtime; drop tanpa agunan OK; agunan wajib pilih 1 kredit |
| **4A** | Teller basic | Menu Teller: **setoran cash** + **lihat saldo kontrak** (nasabah→kontrak→nominal+tanggal). **Tanpa** auto debet/EOD; **tanpa** reversal berotor (menyusul). COA placeholder | Setoran naikkan saldo kontrak; histori setoran terlihat; cash only |
| **4B** | Auto debet / EOD + reversal otor | EOD potong saldo→jadwal (OVERDUE→DUE; pokok→bunga→denda; partial OK); reversal setoran + otorisasi; overlimit teller. **Wajib** dengan pembukuan/neraca | Saldo terpotong benar; FUTURE tidak dipotong; saldo boleh negatif setelah reverse |
| **5** | Collection | Layar JTO, DPD, PTP | Daftar & PTP sesuai data |
| **6** | Accounting (Pembukuan) | Event `LOAN_DISBURSED`, `TELLER_DEPOSIT`, `AUTO_DEBIT`, … → jurnal → GL (**tanpa PDF**). Transfer/bank + COA nyata | Jurnal terbentuk pada happy path |
| **Kemudian** | Validasi field + multi-cabang | Hard-wajib field; cabang tambahan | Menyusul |
| **Terakhir** | Audit Trail + Laporan/PDF + KPI | Isi slot yang selama ini Segera hadir | Menyusul |

### Definition of Done per phase

- [ ] Scope phase terpenuhi (atau dipotong tertulis)  
- [ ] Smoke checklist lulus  
- [ ] Tidak regresi kritis phase sebelumnya  
- [ ] UI berbahasa Indonesia  
- [ ] Mengikuti IA §7 (mockup) tanpa membangun area KPI home

---

## 9. Yang sengaja belum dirinci

- Mapping jurnal final & COA leaf  
- Formula **pelunasan dipercepat** (denda sudah dikunci di §13)  
- Wireframe pixel-perfect di luar mockup yang sudah ada  
- OpenAPI  
- Spesifikasi generate PDF laporan (fase akhir)  
- Master wilayah penuh (BPS/Kemendagri)  
- Field Badan Usaha (di luar MVP)  
- Hard-block / hard-wajib field (termasuk LTV > 90%) — fase validasi setelah UI  
- Maker–checker / larangan self-authorize (self-authorize **tetap boleh** di MVP)  
- Jenis otorisasi selain dropping (§12.6 F)  
- Detail pixel popup / warna dropdown (flow dikunci §5.6 + §12.6; polish UI belakangan)  
- Payment langsung alokasi ke jadwal tanpa saldo (model usang)  
- Auto debet / EOD penuh + jurnal (Phase 4B + pembukuan)  
- Reversal setoran + otorisasi detail / overlimit teller (setelah 4A + menu SA)  
- Validasi keras / slip print teller  
- Collection detail alokasi (Phase 5)  
- Mapping jurnal `LOAN_DISBURSED` penuh (Phase 6)  
- Multi-cabang & nomor kontrak per cabang  
- Pengaturan “menu awal favorit” per user  

**Sudah dikunci v0.14:** Teller Phase 4A = setoran cash → **saldo kontrak**; alur nasabah→kontrak→nominal+tanggal; auto debet/EOD ditunda (note aturan OVERDUE→DUE, pokok→bunga→denda, partial, no FUTURE); reversal boleh negatif + perlu otor (diskusi); COA placeholder.

**Sudah dikunci v0.13:** tanggal JT jadwal = hari anniversary + **clamp / pukul mundur ke akhir bulan** (contoh 29 Feb→28 Feb; 31 Jan→28 Feb→31 Mar→30 Apr); alokasi ke jadwal = **pokok → bunga → denda** di auto debet (§0 no.31a–31b).

**Sudah dikunci v0.12:** otorisasi = penunjukan 1 assignee + HAK OTORISASI (terpisah dari menu) + popup/Inbox/Outbox; Tolak → `DITOLAK` terminal + kredit draft baru; Setuju → `ACTIVE`; edit/ganti assignee selama `MENUNGGU`.

**Sudah dikunci v0.11:** IA mockup §7; session cookie + Ant Design + MotoKredit; Dashboard kosong; Phase 2 = Nasabah; Phase 3 = Kredit+Otorisasi+Agunan; kardinalitas **1 nasabah : banyak kredit**, **1 kredit : banyak agunan** (bukan N:N); dropping tanpa agunan; satu pusat; monorepo; tanpa GPS; validasi longgar.

**Sudah dirinci:** field nasabah (§12.1), kredit (§12.2), agunan (§12.3), otorisasi (§5.6 + §12.6), jadwal (§5.7 + §12.7), teller setoran (§5.8 A + §12.8), rumus (§13), menu (§7).

---

## 10. Rencana pecah dokumen (kemudian — opsional)

> **Sekarang:** tetap **satu** `BLUEPRINT-SISTEM-KREDIT.md` (tersegmentasi) + `OVERVIEW-MVP-STATUS.md`.  
> **Jangan** buat MD menu terpisah selama belum perlu.

Arah pecah *nanti* (jika dokumen terlalu panjang): overview / phase files / appendices — **setelah** Phase 1–2 stabil.

---

## 11. Langkah kerja segera

1. Baca §14 sanity check (**v0.14**).  
2. Sync `OVERVIEW-MVP-STATUS.md` ke v0.14.  
3. **Coding Phase 1 hanya setelah diminta eksplisit** — scaffold ikut §7–§8 (termasuk seed HAK OTORISASI).  
4. Phase 2 = **Nasabah saja**.  
5. Phase 3 = Kredit + Otorisasi (assignee + popup/Inbox/Outbox) + Agunan.  
6. Phase 4A = Teller setoran cash + saldo kontrak (**bukan** EOD dulu).  
7. Jangan hard-wajibkan field; jangan bangun KPI home / fitur Laporan.

---

## 12. Katalog field form (draft v0.14)

> **Sifat:** drafting untuk diskusi. Bukan tiket implementasi.  
> **Tag status:** `MVP` = masuk potongan form sekarang · `DITUNDA` = tetap dicatat, tidak dibangun dulu · `TERKUNCI` = keputusan tidak diganti  
> **Validasi:** kolom “Aturan” di bawah = **arah desain**. Untuk implementasi awal: **jangan hard-wajibkan** field (§0 no.35). Paket validasi wajib menyusul setelah UI selesai.

### 12.0 Prinsip yang mengikat form

| Prinsip | Isi |
|---------|-----|
| Jenis nasabah | **Perorangan** saja. Tidak ada radio Badan Usaha di MVP |
| Gaya form nasabah | Wizard **Step 1–4** (origination-style), dengan potongan field MVP |
| Form kredit | **Kontrak kendaraan** setelah putusan luar — **bukan** aplikasi bank umum |
| Bunga | **Selalu flat** — input **% per tahun (p.a.)**; tenor **bulan**; angsuran hitung sistem |
| Nomor kontrak | Pola `XXXX/KRD/YYYY` — **global per tahun**; keluar saat **dropping otorisasi berhasil (Setuju)** |
| Status setelah Setuju | Langsung **`ACTIVE`** (UI: **Aktif**); tanpa `DROPPED`/`DISBURSED` |
| Preview jadwal | Di form Kredit: hitung flat **read-only, tidak persist**; baris nyata saat Setuju |
| Tanggal JT | Hari anniversary + **clamp akhir bulan** (§12.7 C); bukan pukul maju |
| Teller 4A | Setoran **cash** → **saldo kontrak**; nasabah→kontrak→nominal+tanggal (§12.8) |
| Auto debet / EOD | **DITUNDA** — OVERDUE→DUE; pokok→bunga→denda; partial; no FUTURE; wajib + pembukuan |
| Jadwal angsuran | Katalog **§12.7**; generate = side-effect Setuju (akhir Phase 3); lihat di menu Jadwal (bukan teller) |
| Menu input | Di bawah **Proses Pinjam** (§7): Nasabah / Kredit / Agunan terpisah. Kredit: **wajib pilih nasabah**. Agunan: **wajib pilih satu kredit** (boleh nanti) |
| Dropping | Syarat: **nasabah + data kredit** (+ checklist operasional). **Agunan bukan syarat** |
| Otorisasi | Hanya **dropping kredit**; submenu Proses Pinjam; katalog → **§12.6** |
| Integrasi | Tidak ada OCR, SLIK, Bank API, **GPS** di MVP |
| Wilayah | Belum master BPS; field hierarki ada sebagai input sederhana (2 step) |
| Agunan | Katalog **§12.3**; **1 kredit : banyak agunan** (bukan N:N); foto tanpa GPS |
| Cabang | **Satu pusat** MVP |
| Validasi field | Longgar dulu; hard-wajib menyusul |
| Bahasa UI | Semua pesan & label layar **Bahasa Indonesia** |
| IA / landing | Mockup MotoKredit §7; landing **Dashboard kosong**; slot Laporan/dll = Segera hadir |
---

### 12.1 Input nasabah — Wizard Step 1–4

#### Step 1 — Identitas & dokumen awal

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Jenis Nasabah | Fixed / hidden | Nilai tetap `PERORANGAN` | `TERKUNCI` |
| NIK | Text numeric | 16 digit; unik (duplicate check) | `MVP` |
| Nomor KK | Text numeric | 16 digit | `MVP` |
| Nama Lengkap | Text | Sesuai e-KTP | `MVP` |
| Nama Panggilan | Text | Opsional | `MVP` |
| Tempat Lahir | Text | — | `MVP` |
| Tanggal Lahir | Date picker | — | `MVP` |
| Jenis Kelamin | Dropdown | Laki-laki / Perempuan | `MVP` |
| Status Perkawinan | Dropdown | Belum Kawin, Kawin, Cerai Hidup, Cerai Mati | `MVP` |
| Kewarganegaraan | Dropdown | WNI / WNA | `MVP` |
| Nama Gadis Ibu Kandung | Text | Wajib (standar validasi identitas) | `MVP` |
| Agama | Dropdown | Standar opsi umum | `MVP` |
| Pendidikan Terakhir | Dropdown | Standar opsi umum | `MVP` |
| NPWP Pribadi | Text | 15/16 digit, format otomatis; opsional | `MVP` |
| Email | Email | Format email | `MVP` |
| Nomor Handphone | Text | Format Indonesia | `MVP` |
| Alamat KTP ringkas | — | Provinsi, Kab/Kota, Kecamatan, Kelurahan, Kode Pos, RT, RW, Alamat Lengkap | `MVP` |
| Domisili berbeda KTP | Checkbox | Jika ya → isi alamat domisili di Step 2 | `MVP` |
| Foto Nasabah | Upload | JPG/PNG, max 2MB; simpan saja | `MVP` |
| Foto KTP | Upload | JPG/PNG, max 2MB; simpan saja | `MVP` |
| Foto NPWP | Upload | JPG/PNG, max 2MB; opsional | `MVP` |
| OCR KTP → auto-fill | — | Baca otomatis dari foto | `DITUNDA` (integrasi) |
| Validasi SLIK / core banking | — | — | `DITUNDA` (integrasi) |

#### Step 2 — Alamat lengkap

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Alamat Identitas (KTP) | Form hierarki | Provinsi → Kab/Kota → Kecamatan → Kelurahan → Kode Pos; RT; RW; Alamat Lengkap. Master wilayah penuh = menyusul | `MVP` |
| Sama dengan domisili | Checkbox | Pewarisan KTP ↔ domisili | `MVP` |
| Alamat Domisili | Form hierarki | Sama struktur dengan KTP | `MVP` |
| Status Kepemilikan Rumah | Dropdown | Milik Sendiri, Milik Orang Tua, Sewa/Kontrak, Rumah Dinas | `MVP` |
| Lama Tinggal | Numeric | Tahun + bulan | `MVP` |
| Alamat Kantor (penuh) | Form | Nama perusahaan + hierarki + RT/RW | `DITUNDA` (cukup di Step 4 ringkas) |
| Alamat Surat-Menyurat | Form + checkbox | Pewarisan dari domisili | `DITUNDA` |
| Koordinat Maps (lat/long) | Number + tombol GPS | Geolocation API | `DITUNDA` |
| Lampiran verifikasi alamat | Tabel upload | PLN / PDAM / SKRT + status Valid/Menunggu | `DITUNDA` |

#### Step 3 — Kontak & keluarga

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Nomor Handphone | Text | Format Indonesia (boleh sync Step 1) | `MVP` |
| Telepon Rumah | Text | Fixed line + kode area; opsional | `MVP` |
| Email Utama | Email | — | `MVP` |
| Email Alternatif | Email | — | `DITUNDA` |
| Metode Komunikasi Utama | Dropdown | WhatsApp, Telepon, SMS, Email | `DITUNDA` |
| Waktu Terbaik Dihubungi | Time range | Mis. 08:00–17:00 | `DITUNDA` |
| Alamat kontak alternatif | Form | Jika beda dari domisili | `DITUNDA` |
| Kontak Darurat | Tabel (1–2 baris) | Nama, Hubungan, No. HP; HP ≠ HP utama nasabah | `MVP` |
| Tabel Keluarga serumah | Tabel dinamis | Nama, Hubungan, Tgl Lahir, Pekerjaan, Status tinggal | `DITUNDA` |
| Tabel Referensi pribadi | Tabel dinamis | Non-keluarga | `DITUNDA` |
| Flag pasangan penjamin / co-borrower | Boolean | Jika Kawin | `DITUNDA` (bukan analisa MVP) |

#### Step 4 — Pekerjaan, penghasilan, kapasitas

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Status Pekerjaan | Dropdown | Karyawan Swasta, PNS, BUMN, Profesional, Wirausaha, TNI/Polri | `MVP` |
| Nama Perusahaan / Instansi | Text | — | `MVP` |
| Bidang Usaha / Jenis Industri | Text / Dropdown | — | `MVP` |
| Jabatan | Dropdown | Staff, Supervisor, Manajer, Direktur, Pemilik | `MVP` |
| Tanggal Masuk Kerja | Date | Auto hitung masa kerja (thn/bln) | `MVP` |
| Status Kepegawaian | Dropdown | Tetap, Kontrak, Probation; opsional | `MVP` |
| Telepon Kantor | Text | Opsional | `MVP` |
| NPWP Perusahaan | Text | Opsional | `MVP` |
| Alamat Kantor (ringkas) | Textarea / teks | Satu blok teks; bukan form hierarki penuh | `MVP` |
| Penghasilan Pokok / bulan | Currency | — | `MVP` |
| Tunjangan Tetap | Currency | Opsional | `MVP` |
| Tunjangan Tidak Tetap | Currency | Opsional | `MVP` |
| Penghasilan Lainnya | Currency | Opsional | `MVP` |
| **Total Penghasilan** | Read-only | Auto-sum | `MVP` |
| Biaya Rumah Tangga | Currency | — | `MVP` |
| Cicilan Kredit Lain | Currency | — | `MVP` |
| Biaya Pendidikan | Currency | Opsional | `MVP` |
| Biaya Lainnya | Currency | Opsional | `MVP` |
| **Total Pengeluaran** | Read-only | Auto-sum | `MVP` |
| **Sisa Penghasilan** | Read-only | Total Penghasilan − Total Pengeluaran | `MVP` |
| Pekerjaan sampingan | Checkbox + fields | Jenis, nama, penghasilan; opsional | `DITUNDA` |
| Blok Pemilik Usaha (penuh) | Conditional | Tahun berdiri, omzet, laba, jml karyawan | `DITUNDA` (kecuali status Wirausaha: boleh nama usaha + penghasilan di field utama saja) |

**Catatan Step 4:** angka kapasitas finansial = **data input operasional**, bukan modul analisa kredit / scoring engine.

---

### 12.2 Input data kredit / kontrak (kendaraan + flat)

Bukan Segment 1–5 aplikasi bank umum. Form ini mencatat **kontrak yang sudah diputus di luar sistem**.

#### A. Konteks nasabah & agunan

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Cari Nasabah | Lookup / search | Pilih nasabah Perorangan terdaftar — **wajib untuk alur dropping** | `TERKUNCI` |
| Nama Nasabah | Read-only | Dari CIF/nasabah | `MVP` |
| NIK | Read-only | — | `MVP` |
| Jenis Nasabah | Read-only | Selalu Perorangan | `TERKUNCI` |
| Daftar Agunan | List / ringkas | Agunan dengan `loan_contract_id` = kredit ini (**1 kredit : banyak agunan**). **Bukan** syarat dropping. Kelola di menu Agunan | `MVP` |
| LTV (%) | Read-only | Jika ada agunan: `Plafon / Σ Nilai Taksasi × 100%`. Merah jika > 90%. Kosong jika belum ada agunan. Bukan hard-block | `MVP` |
| Ringkasan SLIK / fasilitas aktif | Modal | Kelayakan | `DITUNDA` (integrasi / analisa) |
#### B. Parameter kontrak (core)

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Nomor Kontrak / No. Kredit | Read-only | Pola **`XXXX/KRD/YYYY`** — sequence **global per tahun**. **Belum ada** saat draft / menunggu otorisasi. Diisi otomatis saat **otorisasi dropping disetujui** | `TERKUNCI` |
| Produk Kredit | Dropdown | Produk pembiayaan **kendaraan** (master produk); bukan Multiguna/MK/Investasi bank | `MVP` |
| Tujuan Penggunaan | Dropdown / text | Mis. Pembelian kendaraan; opsional | `MVP` |
| Harga Kendaraan | Currency | — | `MVP` |
| Uang Muka (DP) | Currency | — | `MVP` |
| Plafon Kredit | Currency | Biasanya Harga − DP (boleh override dengan catatan) | `MVP` |
| Jangka Waktu (Tenor) | Numeric | Satuan **Bulan** saja (mis. 6, 7, 8, … 12, dst.) | `TERKUNCI` |
| Metode Bunga | Read-only / hidden | Nilai tetap **FLAT** | `TERKUNCI` |
| Suku Bunga Flat | Decimal | **% per tahun (p.a.)** — satu-satunya cara input bunga | `TERKUNCI` |
| Angsuran | Currency read-only | **Dihitung sistem** dari flat; override dinamis = **pasca-MVP** | `TERKUNCI` (MVP) |
| Biaya Administrasi | Currency / % | Opsional sesuai produk; **tidak mengubah** rumus angsuran flat §13 | `MVP` |
| Biaya Provisi | Currency / % | Opsional sesuai produk; **tidak mengubah** rumus angsuran flat §13 | `MVP` |
| Tanggal Pengajuan / Input | Date | — | `MVP` |
| Target Pencairan | Date | — | `MVP` |
| Tanggal Mulai / Jatuh Tempo pertama | Date | **Wajib** sebelum Ajukan Dropping. Sumber generate: baris 1 = tanggal ini; baris `k` = +`(k−1)` bulan dengan **hari anniversary + clamp akhir bulan** (lihat §12.7 C) | `TERKUNCI` |
| Cabang Pengajuan | Dropdown | Master cabang | `MVP` |
| Marketing / AO | Lookup user | User yang punya akses operasional | `MVP` |
| Skema Kredit (Reguler/Musiman/Balon) | — | — | **Dibuang** (tidak dipakai) |
| Metode Efektif / Anuitas / Sliding | — | — | **Dibuang** |
| Jenis Angsuran (pokok saja / bunga saja) | — | — | **Dibuang** (flat standar) |
| Grace Period | — | — | **Dibuang** dari MVP |
| Program / Promo / Campaign | Dropdown | — | `DITUNDA` |
| Preview amortisasi bank umum | — | — | **Dibuang** |
| Preview jadwal flat | Tabel read-only | Hitung di UI dari P/n/r + JT pertama (§13); **tidak disimpan** ke `installment_schedules` sampai Setuju | `MVP` / `TERKUNCI` |
| Panel rule-engine limit produk live | — | Min/max plafon-tenor-bunga sebagai validasi keras | `DITUNDA` (parameter produk boleh ada ringan) |

#### C. Rekening pencairan & referensi

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Bank Tujuan | Dropdown | Master bank | `MVP` |
| Nomor Rekening | Text | — | `MVP` |
| Nama Pemilik Rekening | Text | Peringatan jika ≠ nama nasabah (pihak ketiga) | `MVP` |
| Inquiry nama rekening antar-bank | Tombol API | — | `DITUNDA` (Bank API) |
| No. Referensi Internal | Read-only | Auto saat draft disimpan | `MVP` |
| Kode Campaign | Dropdown | — | `DITUNDA` |
| Cara bayar angsuran | Dropdown | Mis. Teller / transfer — sederhana | `MVP` (opsional) |

#### D. Catatan & checklist pra-dropping (usulan blueprint — dikunci)

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Keterangan / Catatan | Textarea | Max ~500 karakter | `MVP` |
| Checklist: data nasabah sudah lengkap | Checkbox | Operasional; bukan analisa | `MVP` |
| Checklist: plafon dan jangka waktu sesuai putusan | Checkbox | — | `MVP` |
| Checklist: dokumen pendukung tersedia | Checkbox | — | `MVP` |
| Gate **Ajukan Dropping** | UX rule | Tombol **Ajukan Dropping**: butuh nasabah ter-link + checklist (bila dipakai) + **pilih 1 tukang otor** (HAK OTORISASI). **Tidak** butuh agunan. **Simpan draft** longgar. Hard-validasi field lain = menyusul (§0 no.35) | `TERKUNCI` |

#### E. Alur setelah simpan

```
Simpan DRAFT_INPUT  (tanpa nomor kontrak; wajib arah: link nasabah; preview jadwal flat — tidak persist)
    → Ajukan Dropping (nasabah + checklist operasional; **agunan tidak wajib**)
      → wajib pilih tepat 1 tukang otor (dropdown HAK OTORISASI DROPPING_KREDIT)
      → satu request MENUNGGU saja per kredit
      → MENUNGGU_OTORISASI_DROPPING
      → popup ke assignee (realtime jika online; setelah login jika offline)
    → Selama MENUNGGU: pengaju boleh edit data kredit dan/atau ganti assignee
         (otor selalu data terbaru; popup pindah ke assignee baru)
    → Assignee: Setuju / Tolak / X tutup (+ snapshot saat putusan)  ← detail §12.6
    → Jika Setuju (satu transaksi):
         • generate nomor kontrak XXXX/KRD/YYYY (global per tahun; sequence next)
         • generate seluruh jadwal flat (§12.7 + §13); denda baris = 0
         • status kredit → ACTIVE (UI: Setuju / Aktif)
         • request → DISETUJUI; snapshot diisi nomor kontrak
         • hilang dari Inbox menunggu
         • LOAN_DISBURSED = arah Phase 6 (bukan GL di Phase 3)
    → Jika Tolak:
         • status kredit → DITOLAK (UI: Tolak) — terminal
         • nomor kontrak tidak digenerate; jadwal tidak terbentuk
         • kredit terkunci: tidak edit, tidak Ajukan Dropping ulang
         • buat kredit draft BARU (nasabah lama boleh dipakai ulang)
         • No. Referensi Internal kredit ditolak tidak di-recycle
         • snapshot penolakan tetap tersimpan
    → Agunan: input kapan saja (sebelum atau sesudah drop) selama kredit sudah ada
      (agunan pada kredit DITOLAK tetap histori; kredit baru butuh agunan sendiri bila perlu)
```

Payment / reversal / Collection = **Phase 4–5** — bukan side-effect Setuju (lihat §5.8–5.9).
---

### 12.3 Input agunan / kendaraan (katalog v0.11)

Form / menu **Agunan** di bawah Proses Pinjam. **Rekam data saja** — admin yang mengisi untuk pendataan.

> **Relasi:** sebelum simpan agunan, **wajib pilih tepat satu kredit** (tidak mengambang).  
> **Kardinalitas:** **1 kredit : banyak agunan** (satu agunan tidak boleh ke kredit lain).  
> **Dropping:** agunan **bukan** syarat; input **boleh nanti**.  
> **Validasi field:** longgar dulu (§0 no.35).  
> **GPS:** tidak dipakai.  
> **LTV:** di overview kredit bila ada Σ Nilai Taksasi agunan kredit itu.

#### Konteks link (sebelum / bersama form)

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Kredit terkait | Lookup / pilih | **Wajib** — tepat **satu** kredit (`loan_contract_id`) | `TERKUNCI` |

#### 1. Informasi Kendaraan

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Jenis Kendaraan | Dropdown / text | Label form | `MVP` |
| Merk | Dropdown / text | — | `MVP` |
| Type | Text / cascading | — | `MVP` |
| Tahun Pembuatan | Tahun / numeric | — | `MVP` |
| Nomor Polisi | Text | — | `MVP` |
| Nomor Mesin | Text | — | `MVP` |
| Nomor Rangka | Text | — | `MVP` |
| Warna | Text / dropdown | — | `MVP` |

#### 2. STNK (Surat Tanda Nomor Kendaraan)

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Nomor | Text | Nomor STNK | `MVP` |
| Tanggal Berlaku (mulai) | Date | Tanggal mulai masa berlaku | `MVP` |
| s/d (Tanggal berakhir) | Date | Masa berlaku / tanggal berakhir | `MVP` |

#### 3. BPKB (Bukti Pemilikan Kendaraan Bermotor)

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Atas Nama | Text | — | `MVP` |
| Nomor | Text | Nomor BPKB | `MVP` |
| Tanggal Dikeluarkan | Date | — | `MVP` |
| Pemilik | Text | — | `MVP` |

#### 4. Nilai Taksasi & Keterangan

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Nilai Taksasi | Currency | Dipakai untuk LTV di kredit bila ter-link | `MVP` |
| Keterangan | Textarea | Catatan bebas | `MVP` |

#### 5. Foto agunan

| Field / komponen | Tipe UI | Aturan | Status |
|------------------|---------|--------|--------|
| Upload foto | Multi upload | Gambar apa saja (admin input). Format umum JPG/PNG (arah). **Tanpa GPS** / metadata lokasi | `MVP` |
| Daftar foto | Grid / list | Lihat, hapus, ganti | `MVP` |

**Dibuang dari katalog lama:** GPS geotag; min. 5 slot inspeksi wajib; file upload BPKB/STNK terpisah sebagai dokumen wajib; nilai likuidasi / sumber nilai / surveyor; anti double-pledge hard-block; syarat agunan sebelum dropping; **N:N / “tambah link ke kredit lain”** (v0.10 → diganti **1 kredit : banyak agunan** di v0.11).

---

### 12.4 Keputusan open items (terkunci)

| No | Topik | Keputusan |
|----|--------|-----------|
| 1 | Nomor kontrak | Pola **`XXXX/KRD/YYYY`**; **global per tahun**; keluar saat **dropping otorisasi berhasil** |
| 2 | Bunga | Flat; input **% per tahun**; tenor **bulan** (6, 7, 8, …) |
| 3 | Angsuran | Hitung sistem (§13); override dinamis setelah MVP |
| 4 | Alamat | Tetap **2 step**, field lengkap sesuai §12.1 |
| 5 | Field agunan | Katalog **§12.3** (info kendaraan, STNK, BPKB, taksasi, keterangan, foto). Tanpa GPS |
| 6 | Checklist | §12.2 D sebagai gate UX dropping; field lain longgar |
| 7 | Urutan kerja | **Nasabah → Kredit** (wajib) di awal → dropping. **Agunan boleh nanti**, wajib pilih satu kredit |
| 8 | Otorisasi Tolak | Status kredit → **`DITOLAK`** (UI: Tolak); terkunci total; **buat kredit draft baru** (nasabah lama OK); snapshot penolakan tetap; No. Ref Internal tidak di-recycle; no. kontrak hanya saat Setuju (sequence next untuk kredit baru) |
| 9 | Catatan otorisasi | **Wajib jika Tolak**; opsional jika Setuju |
| 10 | Otorisasi — assignee & menu | Wajib **1** tukang otor (HAK OTORISASI). Menu Otorisasi = Inbox/Outbox (lihat). Putusan hanya assignee. Self-authorize boleh. Edit data/assignee selama `MENUNGGU` |
| 11 | Status setelah Setuju | Langsung **`ACTIVE`** (UI: **Setuju** / **Aktif**); tanpa `DROPPED`/`DISBURSED` |
| 12 | Preview jadwal | Hitung flat read-only di form Kredit; **tidak persist** sampai Setuju |
| 12a | Tanggal JT jadwal | Hari anniversary dari JT pertama; **clamp / pukul mundur ke akhir bulan** jika hari tidak ada (bukan pukul maju). Contoh: 29 Feb 2028 → 28 Feb 2029; 31 Jan 2026 → 28 Feb → 31 Mar → 30 Apr |
| 12b | Alokasi ke jadwal | Di **auto debet/EOD** (bukan saat setor): **pokok → bunga → denda**; OVERDUE→DUE; no FUTURE; partial OK |
| 12c | Teller Phase 4A | Cash → saldo **per kontrak**; alur nasabah→kontrak→nominal+tanggal; lihat saldo. EOD & reversal+otor menyusul |
| 13 | Pembulatan Rupiah | Half-up ke Rupiah terdekat; koreksi pokok di baris terakhir (§13.4) |
| 14 | Admin / provisi | Tidak mengubah rumus angsuran flat §13 |
| 15 | Relasi agunan | Wajib pilih **satu** kredit; **1 kredit : banyak agunan** (bukan N:N) |
| 16 | Dropping vs agunan | Dropping **tanpa** wajib agunan; agunan boleh nanti |
| 17 | Cabang | Satu pusat MVP |
| 18 | Repo / auth / UI | Monorepo; **session cookie**; React+Vite+Ant Design; brand **MotoKredit**; IA §7 |
| 19 | Validasi field | Hard-wajib **menyusul** setelah UI |
| 20 | Landing | Dashboard notebook kosong (+ popup otor Phase 3); slot Laporan/Notifikasi/Bantuan/Log = Segera hadir |
| 21 | Relasi nasabah–kredit | **1 nasabah : banyak kredit**; setiap kredit wajib tepat satu nasabah |
| 22 | HAK OTORISASI vs menu | Terpisah. Menu = lihat. Hak = kandidat tukang otor. Cabut hak diblok jika masih ada `MENUNGGU` atas nama user |
| 23 | Popup & multi-pending | Realtime Dashboard; X = tutup; multi = stack list → double-click detail; ganti assignee → popup pindah + block API lama |
| 24 | Assignee nonaktif/hapus | Request menggantung; pengaju ganti tukang otor |

### 12.5 Masih bisa dibahas nanti (bukan blocker)

- Formula **pelunasan dipercepat**  
- OpenAPI / pecah dokumen phase (opsional)  
- Hard-validasi field & hard-block LTV > 90%  
- Maker–checker / larangan self-authorize  
- Multi-cabang & nomor kontrak per cabang  
- Pengaturan menu awal favorit  
- Validasi keras / slip print teller  
- Overlimit teller  
- (Dulu N:N) apakah suatu saat perlu satu agunan untuk banyak kredit — **bukan MVP**  
- Jenis otorisasi tambahan (reversal setoran, …) — **diskusi berikutnya**  
- Auto debet / EOD penuh (wajib dengan pembukuan/neraca)  

---

### 12.6 Otorisasi dropping kredit (katalog penuh MVP — v0.12)

Menu **Otorisasi** (di bawah **Proses Pinjam**, §7) + **popup Dashboard** + **HAK OTORISASI** (Setting / User).  
Fokus MVP = **dropping saja**. Bukan modul Audit Trail. Snapshot/histori putusan **wajib**.  
**Visual pixel UI = belakangan**; bagian ini mengunci **flow & aturan**.

#### 0. Dua sumbu akses (terpisah — `TERKUNCI`)

| Sumbu | Disetel oleh SA | Fungsi |
|-------|-----------------|--------|
| **Menu** `OTORISASI` | Checklist menu user | Buka layar **Inbox** + **Outbox** + histori putusan |
| **HAK OTORISASI** jenis `DROPPING_KREDIT` | Checklist hak (bukan menu) | Muncul di **dropdown tukang otor** saat Ajukan Dropping; syarat agar boleh dipilih sebagai assignee |

Aturan:

- Punya menu **tanpa** hak → bisa lihat Inbox/Outbox (kosong untuk putusan), **tidak** muncul sebagai kandidat otor.  
- Punya hak **tanpa** menu → bisa dipilih sebagai assignee; menerima **popup di Dashboard**; Setuju/Tolak dari popup. Inbox penuh butuh menu.  
- **Putusan Setuju/Tolak** (API): hanya jika `assignee_user_id` = user login **dan** request `MENUNGGU` **dan** (arah) user masih punya HAK jenis itu.  
- **Self-authorize boleh** jika pengaju punya HAK OTORISASI.  
- **Cabut hak:** SA tidak boleh mencabut HAK jenis X dari user U jika masih ada `otorisasi_requests` status `MENUNGGU` dengan `assignee_user_id = U` dan `jenis = X`. Pesan UI contoh: “Masih ada permintaan otorisasi menunggu atas nama user ini. Selesaikan atau ganti tukang otor terlebih dahulu.”

#### A. Saat Ajukan Dropping — pilih tukang otor

| Field / aturan | Keterangan | Status |
|----------------|------------|--------|
| Dropdown tukang otor | **Wajib** tepat **1** orang | `TERKUNCI` |
| Isi dropdown | Semua user aktif yang punya **HAK OTORISASI** `DROPPING_KREDIT` | `TERKUNCI` |
| Online (session aktif sekarang) | Tampil; **bg putih** (arah visual) | `MVP` |
| Offline (kandidat, tidak ada session aktif) | Tetap tampil; **warna beda (arah: merah)** = offline | `MVP` |
| Bukan kandidat | **Tidak** muncul di dropdown | `TERKUNCI` |
| Setelah pilih + submit | Buat `otorisasi_requests` + set `assignee_user_id` + status kredit `MENUNGGU_OTORISASI_DROPPING` | `TERKUNCI` |
| Ganti assignee halfway | Boleh selama `MENUNGGU`; lihat §12.6 G | `TERKUNCI` |

#### B. Inbox & Outbox (menu Otorisasi)

Kedua tab **selalu ada** di menu Otorisasi (untuk user yang punya menu). Isi difilter per peran:

| Tab | Isi | Siapa melihat item |
|-----|-----|-------------------|
| **Inbox** | Request yang **ditunjuk ke saya** (`assignee_user_id` = saya) | Tukang otor — filter default `MENUNGGU`; boleh lihat histori DISETUJUI/DITOLAK milik saya |
| **Outbox** | Request yang **saya ajukan** (`user_pengaju_id` = saya) | Pengaju — pantau status + assignee |

Kolom list (ringkas, sama arah untuk Inbox/Outbox):

| Kolom UI | Sumber | Status |
|----------|--------|--------|
| No. Referensi Internal | Kredit | `MVP` |
| Nama Nasabah | Nasabah | `MVP` |
| NIK (ringkas) | Nasabah | `MVP` |
| Merk / Tipe kendaraan | Agunan (opsional) | `MVP` |
| Plafon / Tenor / Angsuran | Kredit | `MVP` |
| LTV (%) | Kredit | `MVP` |
| Diajukan oleh | Request | `MVP` |
| Tukang otor (assignee) | Request | `MVP` |
| Waktu ajukan | Request | `MVP` |
| Status request | `MENUNGGU` \| `DISETUJUI` \| `DITOLAK` | `TERKUNCI` |
| Aksi | Buka detail | `MVP` |

Pesan Inbox kosong (contoh): “Tidak ada permintaan otorisasi di inbox Anda.”  
Pesan Outbox kosong (contoh): “Belum ada pengajuan otorisasi dari Anda.”

#### C. Popup Dashboard & multi-pending

| Aturan | Keterangan | Status |
|--------|------------|--------|
| Kapan muncul | Assignee **online** saat request dibuat/ diganti ke dia → popup **langsung realtime**. Assignee offline → popup **setelah login** (semua pending miliknya) | `TERKUNCI` |
| Isi popup | Ringkas detail yang akan diotor (sama sumber §12.6 D) + Setuju / Tolak / **X** | `MVP` |
| Tombol **X** | Tutup **tanpa** putusan; status tetap `MENUNGGU`; buka lagi via **Inbox** atau **relogin** | `TERKUNCI` |
| Multi-pending | **Satu window stack**: tampilkan **list** semua pending assignee → user **double-click / pilih** satu → buka detail putusan satu-per-satu | `TERKUNCI` |
| Transport realtime | Arah: WebSocket atau polling pendek (pilih saat coding) — wajib efek “langsung” di Dashboard | `MVP` |

#### D. Layar / panel detail putusan — data di-review (read-only untuk otor)

| Blok | Field yang ditampilkan | Status |
|------|------------------------|--------|
| Nasabah | Nama lengkap, NIK, No. HP, alamat domisili ringkas | `MVP` |
| Kendaraan / agunan | Jika ter-link: ringkas multi; jika belum: “Belum ada agunan” (bukan penghalang Setuju) | `MVP` |
| Parameter kredit | Produk, harga, DP, plafon, tenor, bunga flat % p.a., angsuran sistem, biaya, tanggal mulai | `MVP` |
| LTV (%) | Read-only jika ada agunan; peringatan > 90% | `MVP` |
| Rekening pencairan | Bank, no. rek, nama pemilik | `MVP` |
| Checklist pra-dropping | Status centang saat ajukan / update terakhir | `MVP` |
| Keterangan kredit | Dari form kredit (**data terbaru**) | `MVP` |
| Meta | No. ref internal, cabang, AO, pengaju, assignee, waktu ajukan | `MVP` |
| Nomor kontrak | Kosong sampai Setuju | `TERKUNCI` |

Otor **tidak** mengedit data kredit di sini. Koreksi = pengaju edit selama `MENUNGGU`, atau setelah Tolak = buat kredit baru.

#### E. Aksi putusan

| Field / aksi | Aturan | Status |
|--------------|--------|--------|
| Setuju | Catatan **opsional**. Hanya assignee. Backend tolak jika bukan assignee / sudah diganti / sudah putus | `TERKUNCI` |
| Tolak | Catatan **wajib** (max ~500). Hanya assignee | `TERKUNCI` |
| X / tutup | Tanpa putusan | `TERKUNCI` |
| Konfirmasi | Dialog ID sebelum simpan putusan | `MVP` |

Pesan validasi Tolak tanpa catatan: “Catatan otorisasi wajib diisi jika menolak dropping.”  
Pesan jika bukan assignee lagi: “Anda bukan tukang otor untuk permintaan ini (mungkin diganti). Tidak dapat memutus.”

#### F. Snapshot fields — WAJIB saat putusan

Setiap Setuju **atau** Tolak menulis satu baris `otorisasi_snapshots` (immutable). Minimal:

| Field snapshot | Keterangan | Status |
|----------------|------------|--------|
| `request_id` | Link request | `MVP` |
| `loan_contract_id` / No. Ref Internal | Identitas kredit | `MVP` |
| `nomor_kontrak` | Tolak: kosong. Setuju: `XXXX/KRD/YYYY` digenerate dalam transaksi yang sama | `TERKUNCI` |
| Nasabah / kendaraan / plafon / tenor / bunga / angsuran / LTV / checklist | Salinan **saat putusan** (setelah edit terakhir) | `MVP` |
| `user_pengaju_id` + nama | — | `MVP` |
| `user_otorisasi_id` + nama | Assignee yang memutus | `MVP` |
| `waktu_putusan` | Timestamp | `MVP` |
| `keputusan` | `SETUJU` \| `TOLAK` | `TERKUNCI` |
| `catatan_otorisasi` | Wajib terisi jika TOLAK | `TERKUNCI` |

Histori: dari Inbox/Outbox (Detail Putusan / Histori) atau pantau Dropping di Kredit (read-only).

#### G. Edit selama `MENUNGGU` & ganti assignee

| Skenario | Aturan | Status |
|----------|--------|--------|
| Edit data kredit | Boleh. Request tetap `MENUNGGU`. Detail otor = **data terbaru** | `TERKUNCI` |
| Ganti assignee A→B | Boleh. `assignee_user_id` = B. Hanya B boleh Setuju/Tolak | `TERKUNCI` |
| Efek ke A | Popup A **hilang realtime**; jika A masih buka form lama → API Setuju/Tolak **403/block** | `TERKUNCI` |
| Efek ke B | Popup muncul realtime jika B online; jika offline → saat login | `TERKUNCI` |
| Setelah Setuju atau Tolak | Data kredit **kunci**; tidak edit; tidak ganti assignee; tidak ajukan ulang pada kredit itu | `TERKUNCI` |

#### H. Efek putusan

| Putusan | Efek | Status |
|---------|------|--------|
| **Setuju** | Satu transaksi: (1) generate no. kontrak `XXXX/KRD/YYYY` (sequence global tahun); (2) generate seluruh jadwal flat; denda=0; (3) status kredit → **`ACTIVE`** (UI: Setuju/Aktif); (4) request → `DISETUJUI`; (5) snapshot + no. kontrak; (6) hilang dari Inbox menunggu. Bukan bagian: payment, Collection, GL `LOAN_DISBURSED` | `TERKUNCI` |
| **Tolak** | (1) status kredit → **`DITOLAK`** (UI: Tolak) — **terminal**; (2) no. kontrak tidak digenerate; (3) jadwal tidak ada; (4) request → `DITOLAK`; (5) snapshot; (6) hilang dari Inbox menunggu; (7) **tidak** edit / **tidak** Ajukan Dropping ulang; (8) pengaju buat **kredit draft baru**; nasabah lama boleh dipakai ulang (**1 nasabah : banyak kredit**); (9) No. Ref Internal kredit ditolak **tidak** di-recycle; kredit baru yang Setuju memakai **sequence nomor kontrak berikutnya** | `TERKUNCI` |

Satu kredit hanya **satu** request `MENUNGGU` pada satu waktu. Pesan ajukan ganda: “Masih ada permintaan otorisasi yang menunggu.”

#### I. Assignee nonaktif / dihapus

Request **menggantung** (`MENUNGGU`). Tidak ada auto-reassign. Pengaju **mengganti tukang otor** lewat edit. Biarkan gantung sampai diganti atau (opsional operasional) SA bantu lewat ganti assignee jika punya akses edit — MVP: tanggung jawab pengaju.

#### J. Jenis otorisasi lain — DITUNDA / menyusul

| Jenis | Status | Keterangan |
|-------|--------|------------|
| Dropping kredit | `MVP` / `TERKUNCI` | Satu-satunya **aktif** sekarang; HAK = `DROPPING_KREDIT` |
| Reversal setoran teller | `DITUNDA` / note | Phase 4B; butuh otorisasi; saldo boleh negatif; detail = diskusi berikutnya |
| Overlimit teller | `DITUNDA` | Setelah teller basic + menu SA |
| Auto debet / EOD | `DITUNDA` | Bukan jenis otor; job sistem — sesi + pembukuan |
| Koreksi / override angsuran | `DITUNDA` | — |
| Perubahan data kontrak aktif | `DITUNDA` | — |
| Write-off / pelunasan khusus | `DITUNDA` | — |
| Maker–checker / larangan self-authorize | `DITUNDA` | Self-authorize **tetap boleh** MVP |

---

### 12.7 Jadwal angsuran (katalog setelah Setuju)

Layar menu **Kredit → Jadwal Angsuran**.  
**Generate** = side-effect **Setuju** (akhir Phase 3). **Lihat jadwal** = menu Jadwal. **Setoran** = menu **Teller** (§12.8) — bukan dari layar ini.

#### A. Header kontrak (read-only)

| Field | Sumber | Aturan | Status |
|-------|--------|--------|--------|
| Nomor kontrak | `loan_contracts` | `XXXX/KRD/YYYY` — hanya muncul setelah Setuju | `TERKUNCI` |
| Nama nasabah | Nasabah | — | `MVP` |
| NIK | Nasabah | — | `MVP` |
| Merk / tipe kendaraan | Agunan | Ringkas dari agunan ter-link (boleh kosong / multi) | `MVP` |
| Plafon | Kredit | Currency | `MVP` |
| Tenor (bulan) | Kredit | `n` baris jadwal | `MVP` |
| Suku bunga flat % p.a. | Kredit | — | `MVP` |
| Angsuran / bulan | Hitung sistem §13 | Sama untuk semua baris kecuali koreksi baris terakhir (pembulatan pokok) | `MVP` |
| Status kredit | Kredit | Harus `ACTIVE` untuk jadwal penuh | `MVP` |
| Tanggal Mulai / JT pertama | Kredit | Acuan baris 1 | `MVP` |

Pesan UI jika dibuka sebelum Setuju (contoh): “Jadwal angsuran belum tersedia. Menunggu otorisasi dropping disetujui.”

#### B. Baris jadwal (`installment_schedules`)

| Field | Tipe | Aturan | Status |
|-------|------|--------|--------|
| No. angsuran | Integer 1…n | Urut | `TERKUNCI` |
| Tanggal jatuh tempo | Date | Dari aturan §12.7 C | `TERKUNCI` |
| Pokok | Currency | Flat §13 + pembulatan §13.4; baris terakhir boleh disesuaikan agar Σ pokok = plafon | `TERKUNCI` |
| Bunga | Currency | Flat §13 + pembulatan §13.4 | `TERKUNCI` |
| Total | Currency | `pokok + bunga` (setelah pembulatan komponen) | `TERKUNCI` |
| Denda | Currency | Saat generate = **0**. Dihitung ulang nanti jika overdue (§13.2) — Phase 4+ | `TERKUNCI` |
| Status baris | Enum | `FUTURE` \| `DUE` \| `PARTIAL` \| `PAID` \| `OVERDUE` | `TERKUNCI` |

Label UI status baris (Bahasa Indonesia): Akan datang | Jatuh tempo | Sebagian | Lunas | Terlambat.

#### C. Aturan generate tanggal & status awal

| Aturan | Isi | Status |
|--------|-----|--------|
| Sumber tanggal | Field kredit **Tanggal Mulai / Jatuh Tempo pertama** wajib terisi sebelum Ajukan Dropping | `TERKUNCI` |
| Hari acuan (`D`) | Ambil **hari kalender** dari Tanggal Mulai / JT pertama (contoh: 31 dari 31 Jan; 29 dari 29 Feb). Acuan **tetap** untuk seluruh tenor — tidak “nyangkut” ke hari clamp setelah Februari | `TERKUNCI` |
| Baris 1 | `tgl_jatuh_tempo = Tanggal Mulai / JT pertama` | `TERKUNCI` |
| Baris k (2…n) | Bulan target = bulan JT pertama + `(k − 1)`. Coba pasang hari `D` di bulan itu. Jika hari `D` **tidak ada** di bulan target → **clamp / pukul mundur** ke **hari terakhir** bulan itu. **Bukan** pukul maju ke bulan berikutnya | `TERKUNCI` |
| Denda awal | Semua baris **0** | `TERKUNCI` |
| Status awal | Jika `tgl_jatuh_tempo > hari_ini` → `FUTURE`; jika `tgl_jatuh_tempo ≤ hari_ini` → `DUE`. **Belum** `PAID` / `PARTIAL`. `OVERDUE` muncul kemudian saat hari berjalan & belum lunas (Phase 4) | `TERKUNCI` |
| Persist | Hanya saat **Setuju**; preview form Kredit tidak menulis tabel ini | `TERKUNCI` |
| Idempoten | Setuju dua kali / regenerate ulang untuk kontrak yang sama **tidak** diizinkan di MVP | `MVP` |

**Contoh clamp (hari acuan tetap):**

| Mulai / JT pertama | Baris berikutnya (urutan) | Catatan |
|--------------------|---------------------------|---------|
| **29 Feb 2028** | … → **28 Feb 2029** (dst.) | 2029 bukan tahun kabisat → tidak ada 29 → clamp ke 28 |
| **31 Jan 2026** | **28 Feb 2026** → **31 Mar 2026** → **30 Apr 2026** → … | Feb tidak punya 31 → 28; Mar punya 31 → 31; Apr tidak punya 31 → 30 |

Pseudocode arah implementasi:

```
D = day(tanggal_mulai_jt_pertama)
untuk k = 1..n:
  target = tanggal_mulai_jt_pertama + (k-1) bulan  // geser bulan/tahun saja
  jika D > last_day(bulan target):
    tgl_jt[k] = last_day(bulan target)   // clamp / pukul mundur
  else:
    tgl_jt[k] = date(tahun, bulan, D)
```

#### D. Di luar katalog ini (cross-ref singkat)

| Topik | Phase | Catatan |
|-------|-------|---------|
| Penerimaan / setoran teller | 4A | §5.8 A + §12.8 |
| Auto debet / EOD | 4B+ | §5.8 B — wajib + pembukuan |
| Recalc denda harian / saat auto debet | 4B+ | §13.2–13.3 |
| Collection JTO/DPD/PTP | 5 | §5.9 |
| Event `LOAN_DISBURSED` → jurnal | 6 | §5.10; bukan syarat Setuju |

---

### 12.8 Teller — setoran cash & saldo kontrak (katalog Phase 4A — v0.14)

Menu **Teller** (sidebar level utama, §7). **Bukan** submenu Proses Pinjam / Jadwal.

#### A. Ruang lingkup 4A vs menyusul

| Fitur | Status | Catatan |
|-------|--------|---------|
| Setoran **cash** | `MVP` / `TERKUNCI` arah | Isi **saldo kontrak** |
| Lihat saldo kontrak + histori setoran | `MVP` | — |
| Transfer / bank | `DITUNDA` | Sesi pembukuan / neraca |
| Auto debet / EOD | `DITUNDA` | §5.8 B; wajib masuk pembukuan |
| Reversal setoran + otorisasi | `DITUNDA` | Setelah 4A; saldo boleh negatif |
| Overlimit teller | `DITUNDA` | Setelah 4A + menu SA |
| Validasi keras / slip print | `DITUNDA` | Catat: paket validasi teller nanti |
| Pelunasan dipercepat | `DITUNDA` | Menu berikutnya |

#### B. Alur setoran (UI)

```
Pilih nasabah
  → dropdown kontrak milik nasabah (arah: ACTIVE)
  → pilih tepat 1 kontrak
  → isi nominal (berapa pun) + tanggal setor
  → simpan → teller_deposits POSTED + naikkan contract_balances.saldo_berjalan
```

| Field / langkah | Aturan | Status |
|-----------------|--------|--------|
| Nasabah | Lookup wajib dulu | `TERKUNCI` |
| Kontrak | Dropdown dari kredit nasabah; bound saldo ke kontrak ini | `TERKUNCI` |
| Nominal | > 0; berapa pun boleh | `MVP` |
| Tanggal setor | Date | `MVP` |
| Cara bayar | **CASH** saja di 4A | `TERKUNCI` |
| User teller | Dari session login | `MVP` |
| COA / jurnal | Placeholder event `TELLER_DEPOSIT` | `MVP` arah |

#### C. Saldo kontrak

| Aturan | Isi | Status |
|--------|-----|--------|
| Granularitas | **1 saldo per `loan_contract`** | `TERKUNCI` |
| Naik | Setoran POSTED | `TERKUNCI` |
| Turun (nanti) | Auto debet / EOD | `DITUNDA` |
| Turun (nanti) | Reversal disetujui | `DITUNDA` — boleh jadi **negatif** |
| Bukan | Saldo global per nasabah | `TERKUNCI` |

#### D. Pesan UI (contoh Bahasa Indonesia)

- Saldo: “Saldo kontrak: Rp …”  
- Sukses setor: “Setoran berhasil. Saldo kontrak diperbarui.”  
- Tanpa kontrak aktif: “Nasabah ini belum memiliki kontrak aktif.”

---

## 13. Rumus flat & denda (terkunci v0.6; pembulatan v0.9)

Notasi:

- `P` = plafon (nominal pengajuan)  
- `n` = tenor (bulan)  
- `r` = suku bunga flat **per tahun** (contoh `0,10` untuk 10%)  
- Satu baris jadwal = satu bulan angsuran  

### 13.1 Angsuran flat (setara contoh Excel)

```
pokok_per_bulan   = P / n
bunga_per_bulan   = (P × r) / 12
angsuran_per_bulan = pokok_per_bulan + bunga_per_bulan
```

Setara: total bunga kontrak = `P × r × (n / 12)`, lalu `bunga_per_bulan = total_bunga / n`.

**Contoh (dari Anda):** `P = 12.000.000`, `n = 12`, `r = 10%`

| Komponen | Hitung | Hasil |
|----------|--------|-------|
| Pokok / bulan | 12.000.000 / 12 | **1.000.000** |
| Bunga / bulan | 12.000.000 × 10% / 12 | **100.000** |
| Angsuran / bulan | 1.000.000 + 100.000 | **1.100.000** |

Setiap baris jadwal punya: tanggal jatuh tempo, `pokok`, `bunga`, `total = pokok + bunga`, `denda` (awal 0).

Admin/provisi **tidak** masuk rumus di atas (keputusan §0 no.33).

### 13.2 Denda keterlambatan

Untuk **setiap baris** angsuran yang lewat jatuh tempo dan **belum lunas**:

```
hari_telat = jumlah hari kalender setelah tanggal jatuh tempo sampai (hari bayar atau hari ini)
dasar_denda = pokok_baris + bunga_baris          // total angsuran baris itu
denda_baris = dasar_denda × 0,5% × hari_telat
            = dasar_denda × 0,005 × hari_telat
```

**Contoh:** angsuran baris = 1.100.000 (pokok+bunga), telat **5 hari**  
→ denda = 1.100.000 × 0,5% × 5 = 1.100.000 × 2,5% = **27.500**

Perilaku:

- Denda dihitung **per baris** jadwal (bukan digabung semua tenor dulu).  
- Selama baris belum dibayar, `hari_telat` (dan denda) **terus naik tiap hari**.  
- Setelah baris lunas, denda baris itu berhenti bertambah (nilai denda yang sudah terbentuk tetap ditagihkan / mengikuti alokasi bayar).  
- Beberapa baris bisa overdue bersamaan → masing-masing punya denda sendiri.  
- Saat **generate** jadwal (Setuju): denda semua baris = **0** (recalc baru di Phase 4+).

### 13.3 Kapan dihitung / di-generate

| Event | Efek | Phase |
|-------|------|-------|
| Otorisasi dropping **Setuju** | Nomor kontrak + status `ACTIVE` + generate seluruh baris jadwal (pokok/bunga/tanggal/denda=0/status FUTURE\|DUE) | 3 |
| Preview di form Kredit | Hitung tampilan saja; **tidak** tulis `installment_schedules` | 3 |
| Setoran teller cash | Naikkan **saldo kontrak**; **tidak** potong jadwal | 4A |
| Auto debet / EOD | Potong saldo → baris OVERDUE lalu DUE; per baris pokok→bunga→denda; partial OK; **jangan** FUTURE | 4B+ / pembukuan |
| Tiap hari / saat auto debet | Hitung ulang denda baris overdue yang belum lunas | 4B+ |
| Reversal setoran (setelah otor) | Kurangi saldo (boleh negatif) | 4B |
| `LOAN_DISBURSED` / `TELLER_DEPOSIT` / `AUTO_DEBIT` → jurnal | Arah accounting | 6 |

### 13.4 Pembulatan Rupiah (`TERKUNCI` v0.9)

| Aturan | Isi |
|--------|-----|
| Metode | **Half-up** ke **Rupiah terdekat** (0 desimal) |
| Berlaku untuk | `pokok_per_bulan`, `bunga_per_bulan`, `angsuran_per_bulan`, `denda_baris` |
| Koreksi tenor | Setelah bulatkan pokok baris 1…(n−1), **baris terakhir** `pokok_n = P − Σ pokok_1..(n−1)` agar Σ pokok = plafon tepat |
| Bunga | Setiap baris memakai bunga bulanan yang sama setelah pembulatan (tidak wajib Σ bunga = total teoritis kontrak di MVP; boleh revisi nanti) |

---

## 14. Sanity check draft v0.14 (siap handoff dokumen)

Ringkasan uji konsistensi **dokumen** sebelum coding. **Verdict: v0.14 koheren** untuk otorisasi + jadwal clamp + **teller setoran→saldo kontrak (4A)** — EOD/auto debet & reversal+otor **ditunda tertulis** — **coding belum mulai** sampai diminta.

### 14.1 Yang sudah koheren

| Area | Cek |
|------|-----|
| Lingkup | Putusan luar → nasabah → kredit → dropping + otorisasi (assignee) → jadwal → bayar → collection → accounting. Agunan paralel/boleh nanti. |
| Produk | Kendaraan + flat p.a. + tenor bulan. |
| Nasabah | Perorangan, wizard 4 step; **1 nasabah : banyak kredit**. |
| Agunan | §12.3; **1 kredit : banyak agunan**; tanpa GPS; bukan syarat dropping. |
| Otorisasi | HAK OTORISASI ≠ menu; 1 assignee; popup + Inbox/Outbox; Tolak → `DITOLAK` terminal + kredit baru; Setuju → `ACTIVE` + jadwal + no. kontrak; edit/ganti assignee selama `MENUNGGU`. |
| Jadwal tanggal | Hari anniversary JT pertama + **clamp akhir bulan** (§12.7 C). |
| Teller 4A | Cash → **saldo kontrak**; nasabah→kontrak→nominal+tanggal; bukan alokasi langsung ke jadwal. |
| Auto debet | Note: OVERDUE→DUE; pokok→bunga→denda; partial; no FUTURE; **sesi + pembukuan**. |
| Nomor kontrak | Global per tahun `XXXX/KRD/YYYY` saat Setuju saja; kredit ditolak tidak memakai nomor kontrak; sequence next untuk kredit baru. |
| Stack / UI | Satu pusat; monorepo; session cookie; Ant Design; MotoKredit; §7; Dashboard + popup otor. |
| Phase | 1 foundation (+ hak otor) → 2 nasabah → 3 kredit+otorisasi+agunan → 4–6. |

### 14.2 Utang ringan (non-blocker)

| No | Temuan | Saran |
|----|--------|-------|
| 1 | Step 1 vs Step 2 alamat / HP-email dobel | Satukan sumber di UI nanti |
| 2 | ~~N:N agunan / “1 nasabah = 1 kredit”~~ | **Selesai v0.11** |
| 3 | ~~IA mockup vs §7 lama~~ | **Selesai v0.11** |
| 4 | ~~Antrian terbuka semua pemegang menu; Tolak→DRAFT~~ | **Selesai v0.12** → assignee + `DITOLAK` |
| 5 | Denda 0,5%/hari agresif | Tetap; bisa parameter master |
| 6 | Self-authorize diizinkan | Maker–checker = DITUNDA |
| 7 | Hard-validasi field | Fase setelah UI |
| 8 | Pelunasan dipercepat | Sengaja belum |
| 9 | Pixel popup / warna dropdown | Flow dikunci; polish UI belakangan |
| 10 | WebSocket vs polling popup | Pilih saat coding Phase 3 |
| 11 | ~~Tanggal JT “hari sama / EOM” ambigu vs pukul maju~~ | **Selesai v0.13** → clamp / pukul mundur ke akhir bulan |
| 12 | Katalog payment UI penuh | ~~Diganti~~ **§12.8** setoran 4A; EOD/reversal menyusul |
| 13 | Jenis otorisasi di luar dropping | Diskusi berikutnya (reversal setoran dulu) |

### 14.3 Happy-path yang harus jalan (smoke ujung-ke-ujung)

```
SA login → Dashboard kosong → buat user + aktifkan menu + beri HAK OTORISASI DROPPING_KREDIT
→ [Phase 2] input nasabah Perorangan
→ [Phase 3] input kredit (wajib pilih nasabah; isi P/n/r + Tanggal Mulai/JT pertama)
     → preview jadwal flat (tidak persist)
→ checklist → Ajukan Dropping + pilih 1 tukang otor   ← TANPA wajib agunan
→ assignee (online) dapat popup / (offline) setelah login
→ assignee Setuju
→ nomor kontrak XXXX/KRD/YYYY + ACTIVE + jadwal n baris + snapshot
→ (sebelum atau sesudah drop) input agunan: pilih **satu** kredit + §12.3 + foto
→ overview kredit: nasabah + daftar agunan (+ LTV jika ada)
→ (cabang uji) Tolak wajib catatan → DITOLAK (kunci) → buat kredit draft baru (nasabah lama OK)
→ (cabang uji) ganti assignee halfway → popup pindah; API assignee lama diblok
→ [Phase 4A] Teller: setoran cash → saldo kontrak (lihat saldo)
→ [Phase 4B / pembukuan] auto debet EOD + reversal+otor (menyusul)
→ [Phase 5] Collection JTO/DPD/PTP
→ [Phase 6] Pembukuan jurnal LOAN_DISBURSED & TELLER_DEPOSIT / AUTO_DEBIT
```

### 14.4 Rekomendasi untuk agent berikutnya

1. Sumber kebenaran: **dokumen ini (v0.14)** + overview sync. PDF/chat / antrian-otor lama / “bayar langsung ke jadwal” = diabaikan.  
2. **Jangan code** sampai user minta scaffold Phase 1 eksplisit.  
3. Phase 1: §7–§8 — login, session, SA, menu, **HAK OTORISASI**, master, Dashboard.  
4. Phase 2: **Nasabah saja**.  
5. Phase 3: Kredit + Otorisasi (assignee, popup, Inbox/Outbox) + Agunan.  
6. Phase 4A: Teller setoran cash + saldo kontrak — **bukan** EOD, **bukan** payment langsung ke jadwal.  
7. Jangan bangun KPI home / fitur Laporan / GPS / hard-validasi / EOD di Phase 4A.  
8. Jangan buat file MD menu terpisah — detail tetap di blueprint §7 / §12.8.

---

## Riwayat revisi

| Versi | Tanggal | Catatan |
|-------|---------|---------|
| 0.1 | 2026-09-17 | Draft awal end-to-end + accounting |
| 0.2 | 2026-09-17 | Redraft MVP: tanpa analisa & RBAC; otorisasi; collection & accounting |
| 0.3 | 2026-09-17 | **Rewire:** SA = user master semua menu (tidak bisa nonaktif/hapus); buang menu Laporan + home dashboard angka; accounting tanpa laporan PDF; Audit Trail paling akhir; snapshot otorisasi tetap; Collection tetap layar kerja |
| 0.4 | 2026-09-18 | **Field form:** wizard nasabah Step 1–4 (Perorangan, potongan MVP); kredit = kontrak kendaraan + flat; otorisasi = hanya dropping |
| 0.5 | 2026-09-18 | Kunci open items: no. kontrak pola; bunga % p.a.; angsuran sistem; alamat 2 step; checklist; menu terpisah |
| 0.6 | 2026-09-18 | Nomor kontrak saat **dropping berhasil**; rumus flat Excel; denda **0,5%/hari** per baris — §13 |
| 0.6.1 | 2026-09-18 | Sanity check §14 + generate PDF handoff |
| 0.7 | 2026-09-18 | **Agunan penuh:** §12.3 Segment 2–6 (spesifikasi, foto+GPS, dokumen, valuasi, catatan); LTV warning **> 90%**; batalkan “field kendaraan tidak diperinci” |
| 0.8 | 2026-09-18 | **Otorisasi dropping penuh:** §5.6 alur UI + status request; **§12.6** antrian/detail/aksi/snapshot/efek; Tolak → `DRAFT_INPUT` + ajukan ulang; catatan wajib Tolak; antrian hanya menu Otorisasi; jenis lain DITUNDA; sync §6/§7/Phase 3/§9/§14 |
| 0.9 | 2026-09-18 | **Efek Setuju + jadwal:** status langsung `ACTIVE` (UI Aktif; tanpa DROPPED/DISBURSED); **§12.7** katalog jadwal; preview flat MVP tidak persist; denda generate=0; satu MENUNGGU; snapshot no. kontrak; pembulatan half-up §13.4; admin/provisi tidak ubah flat; `LOAN_DISBURSED`=Phase 6; Phase 3 vs 4 dipertegas; sync §0/§5/§6/§7/§8/§9/§14 |
| 0.10 | 2026-09-22 | **Revisi ruang lingkup agunan & fondasi:** dropping = nasabah+kredit saja; agunan §12.3 baru; N:N multi-link; tanpa GPS; satu pusat; monorepo; sync §0–§14 |
| 0.11 | 2026-09-22 | **IA mockup MotoKredit + koherensi sebelum coding:** §7 rewrite; session cookie + Ant Design; Dashboard kosong; Phase 2 = Nasabah; Phase 3 = Kredit+Otorisasi+Agunan; **1 nasabah : banyak kredit**; **1 kredit : banyak agunan** (bukan N:N); satu MD tersegmentasi; coding belum; sync overview |
| 0.12 | 2026-09-23 | **Otorisasi assignee model:** HAK OTORISASI terpisah dari menu; pilih 1 tukang otor; popup Dashboard realtime + Inbox/Outbox; multi-pending stack; edit/ganti assignee selama MENUNGGU; Tolak → `DITOLAK` terminal + kredit draft baru (nasabah lama OK); Setuju → `ACTIVE`; cabut hak diblok jika masih nyangkut; sync §0/§5.2/§5.6/§6/§7/§8/§12.2/§12.4/§12.6/§14 + overview |
| 0.13 | 2026-09-23 | **Jadwal tanggal + catatan alokasi:** §12.7 C = hari anniversary + **clamp / pukul mundur ke akhir bulan** (contoh 29 Feb 2028→28 Feb 2029; 31 Jan→28 Feb→31 Mar→30 Apr); §0 no.31a–31b + §5.8 + §13.3: alokasi bayar **pokok → bunga → denda** (ganti arah lama denda→bunga→pokok); sync overview |
| 0.14 | 2026-09-23 | **Teller setoran→saldo kontrak:** Phase **4A** cash + lihat saldo (§5.8 A + §12.8); saldo **per kontrak**; alur nasabah→kontrak→nominal+tanggal; auto debet/EOD **DITUNDA** (note OVERDUE→DUE, no FUTURE, partial, pokok→bunga→denda) wajib + pembukuan; reversal boleh negatif + perlu otor (diskusi); COA placeholder; pelunasan dipercepat ditunda; sync overview |