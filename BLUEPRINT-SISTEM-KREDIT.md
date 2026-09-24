# Blueprint MVP — Sistem Perusahaan Pemberi Pinjaman (PT Pembiayaan)

> **Status:** Draft **v0.21** — sumber kebenaran proyek (**fokus MVP, bisa jalan dulu**)  
> **Tanggal:** 24 September 2026  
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
| 11 | Otorisasi | **Ada di MVP**. Jenis aktif: **`DROPPING_KREDIT`**, **`OTOR_TELLER`** (overlimit setoran), **`OTOR_REVERSAL`** (overlimit reversal). Wajib **snapshot/histori**. Alur bersama: window pilih tukang otor (kompak) + **Minta Otorisasi** dan/atau **otor langsung di meja** + popup/Inbox di sisi assignee. Katalog → **§5.6 + §12.6 + §12.8** |
| 11a | Otorisasi — tiga putusan | Di **login tukang otor** (popup/Inbox): selalu **3 tombol** — **Setuju** / **Tolak** / **Revisi**. Setiap aksi putusan minta **password login** tukang otor. **Setuju** → keterangan **opsional**. **Tolak** & **Revisi** → keterangan **wajib**. Di window pengaju (teller/dropping): untuk otor segera hanya tombol **Setuju** (+ password assignee); Tolak/Revisi **tidak** di window itu |
| 11b | Otorisasi — efek putusan (umum) | **Setuju** / **Tolak** = **terminal** untuk request itu (setoran: posting selesai atau batal finish; dropping Tolak → kredit `DITOLAK` terkunci). **Revisi** = form pengaju **tetap terbuka** (data lama); tampil **Keterangan Otorisasi** terakhir saja; boleh edit & ajukan ulang. Tutup window otor setelah Setuju/Tolak → window input posting/drop **ikut tutup**. Tutup setelah Revisi → window input **tetap buka** |
| 11c | Otorisasi — window pilih tukang otor | Layout kompak (jangan terlalu besar) agar bisa **disejajarkan kiri–kanan** dengan window input posting / drop kredit (cek ulang data saat otor di meja). Isi: **Dropdown** assignee → tombol **Minta Otorisasi** → blok **Otorisasi langsung** (password + **Setuju**) → **Status** (Disetujui/Ditolak/Revisi) → **Keterangan** (baca). Boleh hanya otor langsung, hanya minta remote, atau keduanya |
| 11d | Otorisasi — Minta Otorisasi vs langsung | **Minta Otorisasi** = pilih nama + tekan kirim → buat request `MENUNGGU` → popup Dashboard assignee. **Otor langsung** = pilih assignee di dropdown + isi **password login** assignee + **Setuju** → disetujui di meja; keterangan **kosong**; popup assignee (jika ada) **hilang**. Race: putusan **assignee menang** → window pengaju tampil status, tombol Setuju **diblok**; window pengaju **tidak** auto-tutup |
| 11e | Otorisasi — kandidat dropdown | **Dropping:** user aktif ber-**HAK** `DROPPING_KREDIT` (tanpa cek limit). **Setoran / reversal overlimit:** HAK `OTOR_TELLER` / `OTOR_REVERSAL` **dan** limit jenis terkait ≥ nominal. Limit kurang → **tidak muncul**. Nol kandidat → dropdown kosong. Online = putih; offline = merah (tetap bisa dipilih). Self-authorize **boleh** jika lolos filter (overlimit praktis jarang/mustahil karena limit pengaju kurang) |
| 11f | Otorisasi — cabut / edit sebelum putusan | Pengaju tutup window otor **sebelum** putusan → request & popup assignee **hilang**; form input tetap buka → edit → pilih otor lagi. **Bukan** ganti assignee sambil request hidup. Setelah Revisi / cabut: tombol Minta Otorisasi & Setuju langsung **aktif lagi** setelah data diubah (filter HAK/limit diulang) |
| 11g | Otorisasi — menu vs hak vs limit | **Menu** (navigasi), **HAK OTORISASI** (boleh jadi tukang otor per jenis), **Setting Limit User** (limit teller + limit reversal) = **tiga sumbu terpisah**. Menu **`TELLER_SETORAN`** / **`TELLER_REVERSAL`** = boleh input masing-masing (bisa diaktifkan terpisah). Limit = gate nominal / filter kandidat otor. Dropping **tidak** memakai limit |
| 11h | Otorisasi — cabut hak & assignee nonaktif | SA **tidak boleh** cabut HAK jenis X dari user jika masih ada `MENUNGGU` ditunjuk ke user itu. Assignee nonaktif: request boleh gantung; pengaju cabut (tutup window) / ajukan ulang dengan assignee lain. Tidak ada otor otomatis |
| 11i | Otorisasi — detail di sisi tukang otor | Pixel/layout lengkap 3-tombol **akan diperjelas lagi**. Yang sudah pasti: **semua detail input** (setoran / reversal teller **atau** data drop kredit) harus **jelas terbaca** agar otor bisa cek ulang sebelum putusan |
| 11j | Otorisasi — Keterangan Otorisasi (UI draft) | Format tampil (hanya **putusan terakhir**): `Keterangan Otorisasi : {Nama} {Aksi} {teks}` — contoh: `Alfredo Revisi Tidak menggunakan sepatu`. Setelah setoran Setuju: “Disetujui oleh…” + keterangan di **detail histori setoran** saja |
| 12 | Akses | **Menu-based** (tanpa RBAC) + **HAK OTORISASI** (`DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`) + **Setting Limit User** (limit teller, limit reversal; SA juga diisi). SA punya semua menu + semua hak; **tidak boleh** nonaktif/hapus |
| 13 | Collection | **Ada di MVP** — layar kerja JTO / DPD / PTP (bukan laporan PDF) |
| 14 | Accounting | **Arah MVP ada** (COA / jurnal / GL) — **tanpa laporan keuangan / generate PDF** untuk sekarang |
| 15 | Menu Laporan & home dashboard angka | **Fitur** laporan + **KPI/angka di home** = **ditunda** (termasuk PDF laporan). **Slot sidebar** Laporan / Notifikasi / Log Aktivitas / Bantuan **boleh tampil** ala mockup sebagai **“Segera hadir”** (bukan fitur jalan) |
| 16 | Audit Trail (modul) | **Paling akhir** — ditunda. Snapshot otorisasi **tetap ada**. Slot menu Log Aktivitas = Segera hadir dulu |
| 17 | Integrasi eksternal | **Tidak di MVP:** OCR, Dukcapil, credit bureau/SLIK, WhatsApp API, payment gateway, Bank API, native mobile, **GPS / geolocation** (foto agunan = upload biasa tanpa metadata lokasi) |
| 18 | Jenis nasabah MVP | **Perorangan saja**. Badan Usaha = **di luar MVP** |
| 19 | Form nasabah | Wizard gaya origination **Step 1–4** (lihat §12). Potongan field MVP vs ditunda sudah disepakati |
| 20 | Form kredit | **Input kontrak kendaraan** pasca-putusan (bukan aplikasi bank umum). Bunga **selalu flat**, tidak bisa diganti. Fasilitas kredit umum (Multiguna/Modal Kerja/Investasi) **tidak dipakai** |
| 21 | Master wilayah | **Menyusul**. MVP: alamat bertingkat sebagai input (teks / dropdown sederhana), belum master BPS penuh |
| 22 | Nomor kontrak | Pola **`XXXX/{KODE}/YYYY`** (contoh `0001/KRD/2026`). `XXXX` = sequence **global per tahun** (bukan per cabang); `{KODE}` = kode tengah dari **SA → Pengaturan Penomoran** (default seed `KRD`; **hanya** bagian tengah yang bisa diubah SA); `YYYY` = tahun kalender server saat Setuju. Digenerate **hanya** saat **Setuju**. Kredit **`DITOLAK`** tidak mendapat nomor kontrak; kredit draft **baru** yang kemudian Setuju memakai **sequence berikutnya**. No. Referensi Internal kredit ditolak tetap unik & tidak di-recycle. **Kunci edit `{KODE}`:** begitu **sudah pernah** ada ≥1 nomor kontrak ter-generate, kode tengah **tidak bisa diubah lagi** |
| 22a | Rekening kredit | Nomor **rekening kredit internal** pola **`{PREFIX}{YYYYY}`** (contoh `012345`). `{PREFIX}` = **hanya digit** `0–9` (leading zero **boleh**; **tidak** dibatasi panjang) dari **SA → Pengaturan Penomoran** (seed default `01`); huruf/spasi/simbol **ditolak**; `{YYYYY}` = sequence **global seumur hidup** 5 digit (`00001`, `00002`, …) — **tidak** bisa diubah SA. Digenerate **bersamaan** nomor kontrak saat **Setuju**. **1 kredit : 1 rekening kredit**. Kredit `DITOLAK` **tidak** mendapat rekening. **Kunci edit `{PREFIX}`:** sama seperti kode tengah — terkunci setelah ≥1 rekening kredit pernah digenerate |
| 22b | Pengaturan Penomoran (SA) | Menu **Setting → Penomoran** (`SETTING_PENOMORAN`). SA mengatur: (1) **kode tengah** nomor kontrak; (2) **prefix** rekening kredit. Sequence `XXXX` / `YYYYY` sistem — bukan input SA. Field terkunci menampilkan alasan (sudah ada nomor terpakai) |
| 23 | Alamat nasabah | Tetap **2 step** (Step 1 ringkas + Step 2 lengkap); field hierarki kota/kabupaten/kecamatan/kelurahan sesuai §12.1 |
| 24 | Checklist pra-dropping | Sesuai usulan §12.2 D (3 checkbox operasional). Dipakai sebagai gate UX **Ajukan Dropping** bila diaktifkan; **simpan draft** selalu longgar. **Validasi field keras = menyusul** setelah UI selesai (§0 no.35) |
| 25 | Urutan kerja input | **Wajib di awal:** **Nasabah** → **Kredit** (saat input kredit: **pilih nasabah mana**). Lalu **Dropping/otorisasi**. **Agunan boleh nanti** (sebelum atau sesudah drop), tapi saat input: **pilih kredit mana**. Overview kredit menampilkan nasabah + daftar agunan |
| 26 | Field / relasi agunan | Katalog **§12.3**. **Bukan** syarat dropping. Kardinalitas: **1 kredit : banyak agunan** (setiap agunan milik tepat satu kredit — **bukan** N:N). Agunan tidak boleh tanpa kredit |
| 27 | Rumus flat | Lihat **§13**. Pokok = plafon/tenor; bunga/bulan = plafon × (% p.a.) / 12 |
| 28 | Denda | **% per hari** (`thresh_denda`, seed **0,5%**) dari **dasar** sesuai **mode denda** (3 opsi SA); tiap EOD **akumulasi** (tambah delta 1 hari): `denda += round(dasar × thresh/100)` — **bukan** timpa `× hari_telat`. Dasar dihitung **setelah** auto debet. Hari JTO: denda **0** (auto debet boleh). Accrue mulai setelah EOD hari JTO. Stop generate sesuai mode; sisa denda tetap bisa dipotong. Snapshot `%` + mode di rekening saat Setuju. **Snapshot angsuran post-EOD** (per baris) untuk preview backdate. Lihat **§13.2–13.3 + §5.8 B** |
| 29 | LTV (Loan-to-Value) | Hitung bila ada agunan ter-link: `Plafon / Σ Nilai Taksasi agunan × 100%` (arah). **Peringatan** jika > 90% — **bukan** hard-block. Tanpa agunan → LTV kosong/tidak dihitung. Hard-validasi menyusul |
| 30 | Status setelah Setuju / Tolak | **Setuju** → status kredit **`ACTIVE`** (label UI: **Setuju** / **Aktif** operasional). **Tolak** → status kredit **`DITOLAK`** (label UI: **Tolak**) — terminal untuk kredit itu. **Tidak** memakai `DROPPED` / `DISBURSED`. “Pencairan/dropping” = momen Setuju + event accounting Phase 6 |
| 31 | Preview jadwal di form Kredit | **MVP:** preview hitung flat (pokok/bunga/total + tanggal dari JT pertama) — **read-only, tidak persist**. Baris `installment_schedules` nyata hanya saat **Setuju** |
| 31a | Tanggal jatuh tempo jadwal | **Hari anniversary** dari Tanggal Mulai / JT pertama + **clamp ke akhir bulan** (bukan pukul maju). Hari acuan tetap dari tanggal mulai; jika hari itu tidak ada di bulan target → **hari terakhir bulan itu**. Contoh & algoritma → **§12.7 C** |
| 31b | Alokasi ke jadwal (auto debet) | Bukan saat setor teller. Auto debet = **satu langkah di dalam EOD** (bukan menu/job terpisah; **tidak ada** auto debet manual). Sumber = **saldo titipan**. Prioritas baris: **OVERDUE → DUE tanggal sistem**. **Jangan** potong `FUTURE`. Urutan komponen per baris = **snapshot** kombinasi P/B/D saat Setuju (bukan hardcode P→B→D). Saldo kurang → `PARTIAL`. Katalog → **§5.8 B** |
| 32 | Pembulatan Rupiah | **Half-up ke Rupiah terdekat** untuk pokok, bunga, angsuran, denda. Selisih sisa tenor diluruskan di **baris terakhir** (pokok). Lihat **§13.4** |
| 33 | Admin / provisi | Field form tetap ada; **tidak mengubah** rumus angsuran flat §13 (biaya terpisah dari angsuran) |
| 34 | Accounting `LOAN_DISBURSED` | Arah **Phase 6** saja. Phase 3/4: opsional stub/catatan event — **jangan** bangun GL penuh |
| 35 | Validasi field (wajib/opsional) | **Untuk sekarang: jangan hard-wajibkan field** di form (nasabah / kredit / agunan / dll.). Fokus UI & alur dulu; **aturan validasi wajib** = fase setelah UI selesai |
| 36 | Cabang / organisasi | MVP = **satu pusat saja**. Seed satu entitas pusat bila perlu. Master multi-cabang + isolasi data antar cabang = **update berikutnya** |
| 37 | Foto agunan | Upload gambar biasa (jenis/slot bebas — admin yang input). **Tanpa GPS**. Jumlah/slot wajib = menyusul bersama paket validasi (§0 no.35) |
| 38 | Brand & shell UI | Brand **MotoKredit**. Login + shell mengikuti **mockup** (Ant Design). Setelah login: **Dashboard notebook kosong** (welcome banner saja; **tanpa** KPI/chart/tabel). Pengaturan “menu awal favorit” = menyusul |
| 39 | Seed SA (dev) | Username **`admin`** / password **`Admin@123`** (ganti di production). SA = semua menu assignable; tidak bisa nonaktif/hapus |
| 40 | IA / struktur menu | Sidebar **mengikuti mockup** (§7). Mapping label mockup → modul bisnis **terkunci di §7** (satu dokumen, tersegmentasi — **bukan** MD menu terpisah) |
| 41 | Kardinalitas inti | **1 nasabah : banyak kredit**. **1 kredit : banyak agunan**. **1 kredit : 1 rekening kredit** (setiap rekening milik tepat satu kredit). (Setiap kredit wajib tepat satu nasabah; setiap agunan wajib tepat satu kredit.) |
| 42 | Teller MVP (Phase 4A) | Setoran **TUNAI** atau **TRANSFER** (pilihan teller) + lihat **saldo titipan** + **reversal setoran**. Grup **Teller** di sidebar: submenu **Setoran** + **Reversal** (`menu_code` terpisah). Mapping COA bank/kas nyata = sesi pembukuan. Auto debet = langkah EOD (Phase **4B** + pembukuan). Katalog → **§5.8 + §12.8** |
| 42a | Saldo titipan | **Per kontrak kredit** (`loan_contract` = 1 rekening kredit), bukan per data nasabah. **Nama UI/dokumen:** **saldo titipan** (bukan “saldo nasabah” / “saldo kontrak”). Setoran naikkan saldo titipan rekening yang dipilih |
| 42b | Alur setoran | Lookup **nomor rekening kredit** → tampil ringkas nasabah/kontrak → isi **nominal** + **metode pembayaran** (`TUNAI` \| `TRANSFER`, **wajib**) + **keterangan** (**wajib**) + **tanggal setor** = **auto tanggal sistem** (read-only; = tanggal bisnis, bukan kalender server mentah — lihat §0 no.43). Jika **tidak overlimit** → POST langsung (saldo titipan naik). Jika **overlimit** (atau limit kosong) → window otor (§0 no.11c–11d); saldo naik **saat Setuju**. Validasi keras / slip print = **nanti**. **Reversal** juga mengacu setoran pada **rekening kredit** yang sama |
| 42c | Overlimit & limit user | **Setting Limit User** (SA): per user isi **limit teller** + **limit reversal** (SA juga diisi). Limit **kosong** + punya menu terkait → boleh input, **semua wajib otor**. Nominal ≤ limit → POST/reverse tanpa otor. Nominal > limit → wajib otor. Kandidat: HAK `OTOR_TELLER`/`OTOR_REVERSAL` + limit jenis ≥ nominal |
| 42d | Reversal setoran | **Hanya** batalkan setoran `POSTED`. List = setoran **milik user login**, `tanggal_setor` = **tanggal sistem** hari ini, belum pernah `REVERSED`. Reverse **penuh** saja; **alasan wajib**. Dalam `limit_reversal` → langsung; overlimit/limit kosong → window otor (`OTOR_REVERSAL`) — pola Setuju/Tolak/Revisi sama overlimit. Satu setoran **sekali** reverse. Saldo titipan boleh **negatif**. Tidak diblok meski dana sudah terpakai auto debet. Katalog → **§5.8 C + §12.8 E** |
| 42e | COA teller | Event setoran/reversal arah pakai **COA placeholder** dulu; pemetaan COA tunai vs transfer bank nyata saat diskusi pembukuan/neraca (metode sudah tercatat di setoran sejak 4A) |
| 42f | Pelunasan dipercepat | **Ditunda** (menu berikutnya) |
| 43 | Tanggal sistem & EOD | Operasional memakai **tanggal sistem** (bisnis), **bukan** ikut kalender server mentah. **EOD selalu manual** oleh user (tidak ada jam terjadwal / auto-scheduler). Satu proses EOD = tutup **satu** tanggal sistem; sukses → tanggal sistem **+1**. Gagal / belum EOD → tanggal **tetap**; user **wajib** EOD tanggal tertunda dulu sebelum transaksi lain. Boleh **beberapa kali EOD berurutan** di hari kalender yang sama (contoh Jumat tutup 25→26, 26→27, 27→28 untuk lewati sabtu-minggu). **Hari libur** master = sesi EOD berikutnya (bukan Phase 4B aturan auto debet). Auto debet = **salah satu langkah** di dalam EOD. Katalog → **§5.8 B** |
| 44 | Pengaturan Auto Debet (SA) | Menu **Master → Parameter → Pengaturan Auto Debet**. Global untuk kontrak **baru**: (1) urutan alokasi P/B/D (dropdown semua kombinasi), (2) `% thresh_denda`, (3) mode denda (3 opsi). Saat **Setuju** dropping: **freeze/snapshot** urutan + `%` + mode ke **rekening kredit / kontrak**. Ubah setting tengah jalan **tidak** mengubah kontrak lama. **Tidak ada** mode auto/manual auto debet (semua lewat EOD). Katalog → **§12.10** |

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
3. **Otorisasi** — HAK OTORISASI (SA) + Setting Limit User + window pilih otor (minta / langsung) + password + Setuju/Tolak/Revisi + Inbox/Outbox + snapshot (bukan RBAC; bukan modul audit trail penuh)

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
| Master data dasar | **Satu pusat** (seed); produk, parameter, bank/kas; **Pengaturan Penomoran** (kode tengah kontrak + prefix rekening). Multi-cabang = belakangan |
| User & menu | User bawaan **Security Administrator** (semua menu + semua HAK OTORISASI); alokasi **menu**, **hak otorisasi**, dan **limit user** ke user lain; SA tidak bisa nonaktif/hapus |
| Nasabah | Input & lihat data nasabah **Perorangan** (wizard Step 1–4; field longgar — validasi keras menyusul) |
| Kredit/kontrak | Input kontrak **kendaraan + flat** yang sudah disetujui luar sistem + **Keterangan**; **wajib link nasabah** |
| Kendaraan/agunan | Rekam data §12.3; **wajib terkait tepat satu kredit**; **1 kredit : banyak agunan**; **bukan** gate dropping; boleh diinput **nanti** setelah kredit ada |
| Otorisasi | Submenu **Otorisasi** (Inbox/Outbox) + **HAK** (`DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`) + **Limit User** + window pilih otor (kompak) + popup + **Setuju/Tolak/Revisi** + password + snapshot |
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
- **Penomoran** — dikelola di **Setting → Penomoran** (bukan Master): kode tengah nomor kontrak + prefix rekening kredit (lihat §0 no.22–22b; katalog §12.9)

Multi-cabang = update berikutnya (§0 no.36).

### 5.1a Pengaturan Penomoran (SA)

Layar **Setting → Penomoran** (`SETTING_PENOMORAN`) — hanya SA / user ber-menu ini.

| Parameter | Format hasil | Bisa diubah SA? | Kunci |
|-----------|--------------|-----------------|-------|
| Kode tengah nomor kontrak | `XXXX/{KODE}/YYYY` | **Ya** — hanya `{KODE}` | Terkunci setelah ≥1 nomor kontrak pernah digenerate |
| Prefix rekening kredit | `{PREFIX}{YYYYY}` | **Ya** — hanya `{PREFIX}` (**digit `0–9` saja**; leading zero boleh; tanpa batas panjang) | Terkunci setelah ≥1 rekening kredit pernah digenerate |
| Sequence `XXXX` | 4 digit per tahun | **Tidak** (sistem) | — |
| Sequence `YYYYY` | 5 digit global | **Tidak** (sistem) | — |

Seed default (dev): kode tengah = `KRD` (tetap bebas teks); prefix rekening = `01` (boleh diganti SA sebelum nomor pertama terpakai — tetap **hanya digit**).
UI: field terkunci = read-only + pesan Bahasa Indonesia, mis. “Tidak dapat diubah karena sudah ada nomor yang terpakai.” Input prefix non-digit → ditolak + pesan validasi Bahasa Indonesia.

### 5.2 User & akses berbasis menu (bukan RBAC) + hak otorisasi + limit

- Saat sistem siap pakai: ada **1 user bawaan = Security Administrator** (`admin` / `Admin@123` di dev — §0 no.39)  
- SA memiliki **semua menu assignable** aktif + **semua HAK OTORISASI** + boleh mengatur **limit** semua user (termasuk diri sendiri)  
- SA membuat user lain dan:
  - **Mengaktifkan menu** (checklist) per user — navigasi / melihat layar  
  - **Memberi HAK OTORISASI** per jenis (checklist terpisah) — siapa boleh **dipilih** sebagai tukang otor  
  - **Setting Limit User** — isi **limit teller** dan **limit reversal** per user (termasuk SA)  
- Jenis HAK MVP: `DROPPING_KREDIT` | `OTOR_TELLER` | `OTOR_REVERSAL`  
- Rekomendasi UI: form User (profil + checklist **menu** + checklist **hak otorisasi** + **limit**); atau layar Setting terpisah untuk limit — asal SA yang mengatur  
- SA **tidak boleh dinonaktifkan** dan **tidak boleh dihapus**  
- Tidak ada role/permission klasik  
- **Menu Otorisasi** ≠ hak memutus. Menu = Inbox / Outbox / buka detail. **Memutus** hanya assignee request `MENUNGGU` (+ password) **atau** otor langsung di window pengaju dengan password assignee  
- Setelah login: landing **Dashboard** (notebook kosong + **popup otor** bila ada pending sebagai assignee)

**Limit vs menu Teller**

| Kondisi | Efek |
|---------|------|
| Punya menu `TELLER_SETORAN` | Boleh masuk layar & input setoran |
| Punya menu `TELLER_REVERSAL` | Boleh masuk layar reversal (terpisah dari setoran) |
| Limit teller **kosong** | Input setoran boleh; **setiap** nominal wajib otor |
| Limit teller terisi; nominal ≤ limit | **POST langsung** (tanpa otor) |
| Limit teller terisi; nominal > limit | Wajib otor (`OTOR_TELLER` + filter limit kandidat) |
| Limit reversal **kosong** | Input reverse boleh; **setiap** nominal wajib otor |
| Limit reversal terisi; nominal ≤ limit | **Reverse langsung** (tanpa otor) |
| Limit reversal terisi; nominal > limit | Wajib otor (`OTOR_REVERSAL` + filter limit kandidat) |

**Cabut HAK OTORISASI:** diblok jika masih ada request `MENUNGGU` dengan `assignee_user_id` = user tersebut (untuk jenis yang dicabut). Selesaikan atau pengaju cabut request (tutup window otor) dulu.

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
- Nomor kontrak **`XXXX/{KODE}/YYYY`** — **kosong sampai dropping otorisasi berhasil**; `{KODE}` dari Pengaturan Penomoran; sequence **global per tahun**  
- **Rekening kredit** **`{PREFIX}{YYYYY}`** — **kosong sampai Setuju**; 1:1 dengan kontrak; `{PREFIX}` dari Penomoran; `YYYYY` sequence global  
- Harga kendaraan, DP, plafon, tenor (**bulan**), suku bunga **flat % per tahun**, angsuran **hitung sistem** (§13)  
- Biaya admin/provisi (jika dipakai)  
- Rekening **pencairan** (bank nasabah — **beda** dari rekening kredit internal)  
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

### 5.6 Otorisasi (MVP) — model bersama + dropping + overlimit teller/reversal

Ini **bukan** modul Audit Trail; audit trail penuh = paling akhir.  
Jenis aktif: **`DROPPING_KREDIT`**, **`OTOR_TELLER`**, **`OTOR_REVERSAL`**.

#### Prinsip bersama (terkunci v0.15 / v0.16)

1. **Window pilih tukang otor** (kompak, bisa disejajarkan kiri–kanan dengan form input) — dipakai dropping, setoran overlimit, **dan** reversal overlimit.  
2. Dua jalur di window yang sama: **Minta Otorisasi** (remote) dan/atau **Otorisasi langsung** (password assignee + Setuju di meja).  
3. Di **login tukang otor**: **Setuju / Tolak / Revisi** + password login diri; detail data transaksi **harus jelas** (layout pixel diperjelas kemudian — §0 no.11i).  
4. Di window pengaju: otor segera = **hanya Setuju** (+ password); tanpa Tolak/Revisi.  
5. **Password** = password **login** user (bukan PIN terpisah).  
6. Snapshot/histori putusan **wajib**.  
7. Menu **Otorisasi** = Inbox + Outbox + akses detail (bukan antrian terbuka semua orang).

#### Layout window pilih tukang otor (flow, bukan pixel)

```
[ Dropdown assignee ]     ← filter HAK (+ limit untuk teller/reversal)
[ Minta Otorisasi ]       ← buat MENUNGGU + popup Dashboard assignee

Otorisasi langsung
[ password login assignee ]  [ Setuju ]

Status:     (kosong | Disetujui | Ditolak | Revisi)
Keterangan: (teks dari otor jika ada; otor langsung Setuju → keterangan kosong)
```

**Catatan UX:** window **jangan terlalu besar** — pengaju harus bisa melihat form posting / drop kredit di samping untuk cek ulang saat otor di meja.

#### Putusan & tutup window

| Event | Window otor pengaju | Window input (posting / drop) |
|-------|---------------------|-------------------------------|
| Assignee Setuju/Tolak (remote) | Tetap buka; label status; **Setuju diblok** | Belum tutup |
| Setuju langsung di meja | Label Disetujui; Setuju diblok; keterangan kosong | Belum tutup |
| Pengaju **tutup** otor setelah Setuju/Tolak | Tutup | **Ikut tutup** |
| **Revisi** | Label + keterangan wajib | **Tetap buka** |
| Tutup otor setelah Revisi | Tutup | **Tetap buka** (edit ulang) |
| Tutup otor **sebelum** putusan | Tutup; request/popup hilang | Tetap buka |
| Race bersamaan | **Assignee menang** | Window pengaju tampil status; tidak auto-tutup |

Setelah Revisi / cabut: Minta Otorisasi & Setuju langsung **aktif lagi** setelah data diubah.

**Keterangan Otorisasi** (draft, hanya terakhir):  
`Keterangan Otorisasi : {Nama} {Aksi} {teks}`  
Contoh: `Alfredo Revisi Tidak menggunakan sepatu`.

#### A. Dropping kredit

- Kandidat = HAK `DROPPING_KREDIT` saja (**tanpa** limit). Self-authorize **boleh**.  
- Online putih / offline merah.  
- **Setuju** → no. kontrak + jadwal + `ACTIVE` (sama v0.12).  
- **Tolak** → kredit `DITOLAK` terminal; buat kredit draft baru (nasabah lama OK).  
- **Revisi** → request selesai sebagai revisi; status kredit kembali **editable** (`DRAFT_INPUT`); tampil Keterangan Otorisasi; ajukan ulang = request baru.

```
[Kredit] DRAFT_INPUT → Ajukan Dropping → window pilih tukang otor
        → (Minta Otorisasi dan/atau Setuju langsung)
        → MENUNGGU_OTORISASI_DROPPING jika remote pending
                    │
         ┌──────────┼──────────┐
         ▼          ▼          ▼
      SETUJU      TOLAK      REVISI
   ACTIVE+jadwal  DITOLAK    DRAFT_INPUT
   +kontrak       terminal   + keterangan otor
```

#### B. Setoran overlimit (`OTOR_TELLER`)

```
Isi form setoran
  ├─ tidak overlimit → POST langsung (saldo naik sekarang)
  └─ overlimit / limit kosong → window pilih tukang otor
        → Setuju (langsung atau remote) → POST + saldo naik
        → Tolak → finish, tidak posting
        → Revisi → form tetap; Keterangan Otorisasi; input ulang
```

Kandidat = HAK `OTOR_TELLER` **dan** limit teller ≥ nominal.  
Histori “Disetujui oleh…” setelah sukses → **detail histori setoran** saja.

#### C. Reversal setoran (`OTOR_REVERSAL`) — terkunci v0.16

Hanya membatalkan setoran yang sudah **`POSTED`**. Bukan input nominal baru.

```
Menu Teller → Reversal
  → list setoran eligible:
       status POSTED
       + user_teller = user login
       + tanggal_setor = tanggal sistem server hari ini
       + belum REVERSED / tidak ada reverse MENUNGGU
  → pilih 1 + isi alasan (wajib) — reverse penuh (nominal = nominal setoran)
  ├─ nominal ≤ limit_reversal (limit terisi) → langsung REVERSED + saldo turun
  └─ overlimit ATAU limit_reversal kosong
        → window pilih tukang otor (sama §5.6)
        → Setuju → REVERSED + saldo turun
        → Tolak → finish; setoran tetap POSTED
        → Revisi → form/pilihan tetap; Keterangan Otorisasi; ajukan ulang
```

Kandidat = HAK `OTOR_REVERSAL` **dan** limit reversal ≥ nominal.  
Lewat hari (`tanggal_setor` ≠ **tanggal sistem** hari ini) → **tidak muncul** di list; tidak bisa reverse.  
Satu setoran **sekali** reverse saja. Saldo boleh **negatif**.

**Katalog penuh → §12.6** (dropping + window bersama). **Teller setoran/overlimit/reversal → §12.8.**

### 5.7 Jadwal angsuran (flat)

- Generate jadwal **saat otorisasi dropping Setuju** (satu transaksi dengan nomor kontrak + **rekening kredit** + status `ACTIVE`)  
- Sumber tanggal: field kredit **“Tanggal Mulai / Jatuh Tempo pertama”** → baris 1 = tanggal itu; baris berikutnya = +1 bulan kalender dengan **hari anniversary + clamp ke akhir bulan** (lihat §12.7 C) — **bukan** pukul maju ke bulan berikutnya  
- Setiap baris: no. angsuran, tanggal jatuh tempo, pokok, bunga, total, **denda awal = 0**, status awal `FUTURE` atau `DUE`  
- Rumus pokok/bunga/denda → **§13**; pembulatan → **§13.4**  
- Status angsuran: `FUTURE | DUE | PARTIAL | PAID | OVERDUE`  
- **Phase 3:** generate saja (side-effect Setuju). **Lihat jadwal** = menu Jadwal. **Setoran** = Phase **4A** (Teller). **Auto debet** = langkah EOD Phase **4B** (+ pembukuan)  
- Katalog field lengkap → **§12.7**

### 5.8 Payment / Teller (setoran → saldo titipan → reversal → auto debet di EOD)

Pemisahan tegas:

| Lapisan | Siapa | Kapan | Efek |
|---------|-------|-------|------|
| **A. Setoran teller** | Menu **Teller → Setoran** | Phase **4A** | Tunai / transfer masuk → **naikkan saldo titipan** |
| **B. Auto debet (di dalam EOD)** | Langkah proses **EOD** (user jalankan EOD manual) | Phase **4B** (+ pembukuan) | Potong **saldo titipan** → baris jadwal; accrue denda; snapshot angsuran |
| **C. Reversal setoran** | Menu **Teller → Reversal** + otor bila overlimit | Phase **4A** | Batalkan `POSTED` tanggal sistem hari ini → **kurangi saldo titipan** (boleh **negatif**) |

#### A. Setoran (tunai/transfer) + lihat saldo titipan (Phase 4A — `TERKUNCI` arah)

- Metode: **`TUNAI`** atau **`TRANSFER`** (pilihan teller, **wajib**). Mapping COA bank/kas nyata = sesi pembukuan.  
- Submenu **Setoran** (`TELLER_SETORAN`) — **bukan** lewat Jadwal Angsuran.  
- **Saldo titipan** = bound ke `loan_contract` (= **1 rekening kredit**).  
- Alur UI: lookup **nomor rekening kredit** → konfirmasi ringkas (nasabah / no. kontrak) → **nominal** + **metode pembayaran** + **keterangan** (**wajib**) + **tanggal setor** auto **tanggal sistem** (read-only).  
  - Tidak overlimit → simpan → `POSTED` + saldo titipan naik **sekarang**.  
  - Overlimit / limit kosong → window otor (§5.6); saldo naik **saat Setuju**.  
- Lihat **saldo titipan berjalan** + histori setoran (ringkas; detail histori tampil info otor jika ada).  
- Pembayaran **tidak dihapus**; koreksi lewat **reversal** (lapisan C) — tetap mengacu **rekening kredit**.  
- **Validasi keras / slip print** = **nanti**.  
- COA: placeholder `TELLER_DEPOSIT`. Katalog → **§12.8**.

#### B. Auto debet di dalam EOD + denda — draft **v0.21** (`TERKUNCI` aturan; UI EOD penuh menyusul)

> **Bukan** Phase 4A. **Tidak ada** auto debet manual / jadwal jam. Auto debet **hanya** berjalan sebagai **satu fungsi/langkah** saat user menjalankan proses **EOD**.  
> EOD kelak punya banyak langkah lain; **hari libur** + orkestrasi EOD penuh = **sesi dokumen berikutnya**. Phase 4B mengunci **aturan auto debet + denda + parameter + snapshot** + konsep tanggal sistem minimal di bawah.

##### B1. Tanggal sistem & cara EOD dijalankan

| Aturan | Isi |
|--------|-----|
| Tanggal operasional | **Tanggal sistem** (bisnis), terpisah dari kalender OS/server |
| Pemicu EOD | **Selalu manual** oleh user — **tidak** ada setting jam / cron auto |
| Satu EOD | Menutup **satu** tanggal sistem `D` |
| Sukses | Tanggal sistem menjadi `D + 1` hari kalender |
| Gagal / belum dijalankan | Tanggal sistem **tetap `D`**; user **wajib** EOD untuk `D` dulu sebelum transaksi operasional lain |
| Multi-close | Di hari kalender yang sama, user boleh EOD berulang (contoh Jumat: tutup 25→26, 26→27, 27→28) agar siap hari kerja berikutnya |
| Hari libur | Master hari libur = **belum** di Phase 4B; dibahas bersama sesi EOD penuh |
| Catch-up otomatis | **Tidak** — tidak ada lompat tanggal tanpa EOD per tanggal |

##### B2. Urutan langkah di satu EOD (tanggal `D` yang ditutup)

```
EOD tutup tanggal D:
  (1) AUTO DEBET         — potong saldo titipan → baris eligible memakai denda **yang sudah ada** di pagi/awal D
  (2) ACCRUE DENDA       — **tambah** delta 1 hari ke denda_baris (bukan timpa); dasar = sisa setelah langkah (1) — lihat §13.2
  (3) SNAPSHOT ANGSURAN  — simpan state tiap baris jadwal setelah (1)+(2) (lihat §13.2 E)
  (4) MAJU TANGGAL SISTEM — D → D+1
  (… langkah EOD lain menyusul di sesi EOD)
```

**Contoh JTO 28 Feb 2026:**  
- Siang 28 Feb (tanggal sistem = 28 Feb): denda baris = **0**; auto debet **boleh** (potong P/B sesuai urutan snapshot).  
- EOD tutup 28 Feb: (1) auto debet dengan denda masih 0 → (2) accrue denda +1 hari (persiapan 1 Mar) → (3) snapshot angsuran → (4) tanggal sistem = 1 Mar.  
- 1 Mar: denda sudah terisi; EOD berikutnya **menambah** delta lagi (akumulasi), bukan menimpa total.

##### B3. Aturan auto debet

- Sumber dana = **saldo titipan** rekening kredit.  
- Prioritas baris: **OVERDUE** dulu → **DUE** pada tanggal sistem `D`. **Jangan** potong `FUTURE`.  
- Urutan komponen dalam satu baris = **snapshot** di kontrak/rekening (salah satu dari 6 kombinasi P/B/D). Seed default arah: **P → B → D** (boleh diubah SA sebelum drop berikutnya).  
- Sisa saldo titipan → baris eligible berikutnya.  
- Saldo tidak cukup → **potong sebagian** (`PARTIAL`).  
- Jika **P sisa = 0 dan B sisa = 0** tetapi masih ada **sisa denda**: generate denda baru **stop**; auto debet **tetap** boleh melunasi sisa denda sesuai urutan alokasi.  
- Event arah: `AUTO_DEBIT` → jurnal (Phase 6+).

##### B4. Parameter global vs snapshot

| Item | Global (Master → Parameter → Pengaturan Auto Debet) | Snapshot saat Setuju |
|------|------------------------------------------------------|----------------------|
| Urutan alokasi P/B/D | Dropdown **satu** pilihan untuk setting aktif | **Freeze** ke rekening/kontrak |
| `% thresh_denda` | Angka (seed **0,5**) | **Freeze** |
| Mode denda (3 opsi) | Dropdown **satu** pilihan | **Freeze** |
| Mode auto/manual auto debet | — | **Tidak ada** (selalu lewat EOD) |
| Jam EOD | — | **Tidak ada** |

Ubah pengaturan di Master **hanya** memengaruhi dropping/**Setuju berikutnya**. Kontrak lama tetap memakai snapshot masing-masing.

##### B5. Tiga mode denda (nama UI)

| Kode | Nama UI | Dasar denda saat masih accrue | Kapan stop generate (nilai denda tidak naik lagi) |
|------|---------|-------------------------------|--------------------------------------------------|
| `SISA_PB` | **Denda tergantung sisa pokok + bunga** | `sisa_P + sisa_B` (contoh sisa 22.500 + 1.000 → dasar 23.500) | `sisa_P + sisa_B = 0` |
| `FULL_SAMPAI_SALAH_SATU_NOL` | **Denda full sampai pokok/bunga 0** | **P awal baris + B awal baris** (tetap, mis. 1.000.000 + B_awal) | **P sisa = 0 ATAU B sisa = 0** |
| `FULL_SAMPAI_KEDUANYA_NOL` | **Denda full sampai pokok & bunga 0** | **P awal + B awal** baris | **P sisa = 0 DAN B sisa = 0** |

Rumus akumulasi tiap EOD (selama belum stop): lihat **§13.2**.

#### C. Reversal setoran (Phase 4A — `TERKUNCI` v0.16)

- Submenu **Reversal** (`TELLER_REVERSAL`) — **aktifkan terpisah** dari Setoran.  
- **Hanya** cancel setoran `POSTED` (bukan hapus baris histori).  
- List eligible saat buka menu:  
  - `user_teller_id` = user login  
  - `tanggal_setor` = **tanggal sistem** hari ini  
  - status `POSTED`  
  - belum pernah di-reverse / tidak ada request reverse `MENUNGGU`  
- **Reverse penuh** saja (nominal = nominal setoran asli).  
- **Alasan wajib**.  
- Gate limit sama setoran: dalam `limit_reversal` → langsung; overlimit / limit kosong → window otor `OTOR_REVERSAL` (pola Setuju/Tolak/Revisi sama §5.6 B).  
- **Setuju** (atau langsung dalam limit) → deposit `REVERSED` + **saldo titipan turun** (boleh negatif) + event `TELLER_DEPOSIT_REVERSED` (COA placeholder).  
- **Tolak** → finish; deposit tetap `POSTED`.  
- **Revisi** → form tetap; Keterangan Otorisasi; boleh ubah alasan & ajukan ulang.  
- Satu setoran **sekali** reverse. Lewat tanggal sistem → tidak bisa.  
- **Tidak diblok** meskipun dana sudah terpakai auto debet.

#### D. Di luar sekarang

- Pelunasan dipercepat — ditunda (§0 no.42f).  
- Alokasi langsung setoran ke jadwal tanpa saldo titipan — **bukan** model MVP (usang).  
- Auto debet lepas dari EOD / tombol manual — **ditolak**.  
- Master hari libur + langkah EOD non–auto-debet — **sesi EOD berikutnya**.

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
- `AUTO_DEBIT` — dihasilkan langkah auto debet di dalam EOD (Phase 4B+); jurnal Phase 6  
- `PAYMENT_RECEIVED` — arah legacy/alias alokasi jadwal; di MVP diganti alur setoran→**saldo titipan**→auto debet  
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
auth_access/   users, user_menus, user_hak_otorisasi, user_limits
               (tanpa roles/permissions; tanpa audit_logs di MVP awal)
               flag/proteksi: user Security Administrator tidak bisa nonaktif/hapus
               user_hak_otorisasi: (user_id, jenis_otorisasi)
                 — DROPPING_KREDIT | OTOR_TELLER | OTOR_REVERSAL
               user_limits: (user_id; limit_teller; limit_reversal)
                 — kosong = selalu otor untuk jenis terkait; SA juga diisi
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
                  tanggal_mulai_jt_pertama untuk generate;
                  last_otor_keterangan ringkas opsional setelah Revisi)

installment_schedules
                 (loan_contract_id; no_angsuran; tgl_jatuh_tempo; pokok; bunga; total;
                  denda; status FUTURE|DUE|PARTIAL|PAID|OVERDUE — generate penuh saat Setuju)

otorisasi/     otorisasi_requests
                 (jenis=DROPPING_KREDIT | OTOR_TELLER | OTOR_REVERSAL;
                  status MENUNGGU|DISETUJUI|DITOLAK|REVISI|DIBATALKAN;
                  link loan_contract dan/atau teller_deposit;
                  user_pengaju_id; assignee_user_id;
                  waktu ajukan; jalur: REMOTE dan/atau MEJA)
               otorisasi_snapshots
                 (salinan putusan + keputusan SETUJU|TOLAK|REVISI;
                  user pengaju, user otorisasi, waktu, catatan;
                  untuk setoran: nominal, metode, keterangan, kontrak, nasabah ringkas)

payment/       contract_balances
                 (loan_contract_id UNIQUE; saldo_titipan / saldo_berjalan — boleh negatif setelah reversal;
                  snapshot saat Setuju: urutan_alokasi_pbd, thresh_denda_pct, mode_denda)
               teller_deposits
                 (loan_contract_id; debtor_id; nominal; tanggal_setor=auto tanggal sistem;
                  metode_pembayaran TUNAI|TRANSFER wajib; keterangan wajib;
                  user_teller_id; status DRAFT|MENUNGGU_OTOR|POSTED|DITOLAK|REVERSED;
                  otor_disetujui_oleh + catatan otor opsional untuk histori)
               teller_deposit_reversals
                 (deposit_id UNIQUE untuk reverse sukses — satu setoran sekali;
                  nominal = nominal deposit (penuh); alasan wajib;
                  user_pengaju_id; status DRAFT|MENUNGGU_OTOR|POSTED|DITOLAK|DIBATALKAN;
                  efek Setuju/langsung: deposit → REVERSED; saldo turun — boleh negatif;
                  link otorisasi_requests jenis OTOR_REVERSAL)
               auto_debit_runs / auto_debit_allocations  — Phase 4B (langkah EOD)
                 (potong saldo_titipan → installment; urutan = snapshot P/B/D; OVERDUE lalu DUE;
                  accrue denda §13.2; no FUTURE)
               installment_eod_snapshots                 — Phase 4B (langkah EOD)
                 (eod_run_id; loan_contract_id; installment_id; tanggal_sistem_ditutup;
                  salinan sisa_P, sisa_B, denda, status, hari_telat, … — setelah auto debet + accrue;
                  tujuan: preview backdate angsuran bila dibutuhkan — §13.2 E)
               system_business_date / eod_runs             — arah EOD (tanggal sistem; tutup manual per tanggal)

collection/    collection_notes, promises_to_pay

accounting/    chart_of_accounts, accounting_events, journal_rules,
               journal_entries, journal_lines, general_ledger
```

**Belum di MVP:** `audit_logs` (modul), skema reporting/PDF, `credit_analysis`, role/permission, multi-cabang, GPS metadata foto, tabel N:N `loan_collateral_links` (diganti FK langsung di agunan).

---

## 7. Struktur menu & IA (mockup MotoKredit) — v0.17

Semua detail menu **ada di dokumen ini** (bukan file MD terpisah). Overview hanya meringkas.

### 7.1 Prinsip

- **Dashboard** = notebook kosong (welcome + quote); area KPI/chart/tabel mockup = **tidak dibangun**. Popup otorisasi pending di Dashboard (lihat §5.6 / §12.6).  
- **Menu-based access:** item hanya jalan jika diaktifkan untuk user (kecuali Dashboard sebagai landing semua user login).  
- **HAK OTORISASI** + **Limit User:** terpisah dari menu — diatur di Setting / User (§5.2).  
- Slot **Laporan / Notifikasi / Bantuan / Log Aktivitas** = **“Segera hadir”** dulu.  
- Setelah login → **Dashboard** (default; + popup otor bila ada pending assignee).

### 7.2 Pohon sidebar (label mockup)

```
DASHBOARD              ← notebook kosong (landing default)
SETTING
  ├── User             ← buat/edit user + checklist menu + HAK OTORISASI + limit teller/reversal
  ├── Aktifkan Menu    ← boleh alias ke layar User (tab/fokus checklist menu)
  ├── Limit User       ← boleh tab/alias di User: limit_teller + limit_reversal (SA juga)
  └── Penomoran        ← kode tengah no. kontrak + prefix rekening kredit (§0 no.22–22b)
MASTER
  ├── Pusat            ← seed satu entitas (read/edit ringan)
  ├── Produk
  ├── Parameter        ← bunga default + **Pengaturan Auto Debet** (§12.10)
  └── Bank & Kas
TELLER
  ├── Setoran              ← TUNAI/TRANSFER + keterangan + **saldo titipan** + overlimit otor — Phase 4A (`TELLER_SETORAN`)
  └── Reversal             ← cancel POSTED tanggal sistem hari ini + otor overlimit — Phase 4A (`TELLER_REVERSAL`)
PROSES PINJAM
  ├── Nasabah          ← Phase 2
  ├── Kredit           ← Phase 3 (wajib pilih nasabah)
  ├── Dropping         ← ajukan / pantau + window otor — Phase 3
  ├── Otorisasi        ← Inbox + Outbox + detail putusan — Phase 3
                          (popup otor di Dashboard; 3 tombol Setuju/Tolak/Revisi)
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
| Setting / User | User admin | 1 | `SETTING_USER` | + checklist menu + **HAK OTORISASI** + limit |
| Setting / Aktifkan Menu | Alokasi menu | 1 | `SETTING_MENU` | Boleh sama layar dengan User (tab menu) |
| Setting / Limit User | Limit teller/reversal | 1 | `SETTING_LIMIT_USER` | Boleh tab di User; SA juga diisi |
| Setting / Penomoran | Kode tengah kontrak + prefix rekening | 1 | `SETTING_PENOMORAN` | Terkunci setelah nomor pertama terpakai (§12.9) |
| Master / Pusat | Org unit | 1 | `MASTER_PUSAT` | Seed satu pusat |
| Master / Produk | Produk | 1 | `MASTER_PRODUK` | |
| Master / Parameter | Parameter + **Pengaturan Auto Debet** | 1 / 4B | `MASTER_PARAMETER` | Seed bunga; layar **Pengaturan Auto Debet** (urutan P/B/D, thresh denda, mode denda) — §12.10 |
| Master / Bank & Kas | Bank + kas | 1 | `MASTER_BANK_KAS` | |
| Teller / Setoran | Setoran tunai/transfer + **saldo titipan** via rekening kredit | 4A | `TELLER_SETORAN` | Lookup **no. rekening kredit**; metode TUNAI\|TRANSFER + keterangan wajib; tanggal auto **tanggal sistem**; bukan lewat Jadwal. Bisa aktif terpisah dari Reversal |
| Teller / Reversal | Reverse setoran POSTED tanggal sistem hari ini | 4A | `TELLER_REVERSAL` | Hanya milik user login; alasan wajib; overlimit → `OTOR_REVERSAL`; saldo titipan |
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
| **1** | Foundation | Monorepo Spring+React+AntD; login mockup; session cookie; seed SA; User + menu + **HAK OTORISASI** (`DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`) + **Limit User** + **Penomoran** (`SETTING_PENOMORAN`); Master pusat/produk/parameter/bank-kas; shell + **Dashboard kosong** (+ hook popup otor); slot Segera hadir | SA tidak bisa dihapus/nonaktif; user tanpa menu X tidak buka X; limit tersimpan; penomoran seed + kunci edit setelah terpakai; landing = Dashboard kosong |
| **2** | Nasabah | CRUD nasabah Perorangan wizard §12.1 (**tanpa** agunan/kredit) | Simpan & cari nasabah |
| **3** | Kredit + Otorisasi + Agunan | Input kredit **wajib pilih nasabah**; preview jadwal; Ajukan Dropping + **window pilih tukang otor** (Minta Otorisasi / otor langsung + password); popup/Inbox **Setuju/Tolak/Revisi**; Setuju → no. kontrak + **rekening kredit** + jadwal + `ACTIVE`; Tolak → `DITOLAK`; Revisi → draft + Keterangan Otorisasi. **Agunan:** CRUD §12.3 | Setuju/Tolak/Revisi + password; window kompak; drop tanpa agunan OK; nomor + rekening terbentuk |
| **4A** | Teller + overlimit + reversal | Submenu **Setoran** (`TELLER_SETORAN`): lookup **rekening kredit** + nominal + metode **TUNAI\|TRANSFER** + keterangan wajib + tanggal auto **tanggal sistem** + **saldo titipan** + overlimit `OTOR_TELLER`. Submenu **Reversal** (`TELLER_REVERSAL`): list POSTED tanggal sistem hari ini milik login → reverse penuh + alasan; overlimit `OTOR_REVERSAL`. COA placeholder. | Setoran/reversal dalam limit → langsung; overlimit → Setuju baru efek saldo titipan |
| **4B** | Auto debet + denda (di EOD) | **Pengaturan Auto Debet** (Master→Parameter); snapshot urutan/thresh/mode saat Setuju; langkah **auto debet** + **accrue denda (akumulasi)** + **snapshot angsuran** di dalam EOD; konsep tanggal sistem + EOD manual (multi-close). Hari libur & langkah EOD lain = sesi berikutnya. Jurnal penuh Phase 6. | FUTURE tidak dipotong; JTO hari-H denda 0 lalu accrue setelah EOD; denda **tambah** delta (bukan timpa × hari_telat); snapshot post-EOD untuk preview backdate; snapshot kontrak tidak ikut ubah setting global |
| **5** | Collection | Layar JTO, DPD, PTP | Daftar & PTP sesuai data |
| **6** | Accounting (Pembukuan) | Event `LOAN_DISBURSED`, `TELLER_DEPOSIT`, `AUTO_DEBIT`, … → jurnal → GL (**tanpa PDF**). COA tunai vs transfer **nyata** (metode sudah ada di setoran 4A) | Jurnal terbentuk pada happy path |
| **Kemudian** | Validasi field + multi-cabang + **EOD penuh** (hari libur, langkah non–auto-debet) | Hard-wajib field; cabang tambahan; master hari libur | Menyusul |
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
- Detail pixel panel 3-tombol di login tukang otor (data transaksi **wajib jelas** — §0 no.11i; diperjelas kemudian)  
- Payment langsung alokasi ke jadwal tanpa saldo titipan (model usang)  
- Auto debet lepas EOD / manual (ditolak v0.20)  
- Master hari libur + langkah EOD non–auto-debet (sesi EOD berikutnya)  
- Mapping jurnal `AUTO_DEBIT` penuh (Phase 6)  
- Validasi keras / slip print teller  
- Collection detail alokasi (Phase 5)  
- Mapping jurnal `LOAN_DISBURSED` penuh (Phase 6)  
- Multi-cabang & nomor kontrak per cabang  
- Pengaturan “menu awal favorit” per user  

**Sudah dikunci v0.20:** **Auto debet + denda + EOD minimal** — auto debet = langkah di dalam EOD (tanpa manual/jam); saldo **titipan**; urutan P/B/D + thresh + mode denda di Master→Parameter→Pengaturan Auto Debet + **snapshot** saat Setuju; 3 mode denda; JTO hari-H denda 0; tanggal sistem + EOD manual multi-close; hari libur menyusul. **Unlock** hardcode P→B→D (jadi configurable + freeze). *(Rumus denda “timpa × hari_telat” diganti v0.21 → akumulasi delta.)*

**Sudah dikunci v0.21:** **Denda = akumulasi harian (bukan timpa)** — `denda_baris += round(dasar × thresh/100)` tiap EOD setelah auto debet; dasar dari sisa aktual (mode `SISA_PB`) atau P/B awal (mode full). **Snapshot angsuran post-EOD** per baris (`installment_eod_snapshots`) agar bisa **preview backdate** jadwal bila dibutuhkan.

**Sudah dikunci v0.19:** **Prefix rekening kredit = digit saja** — di SA → Penomoran, `{PREFIX}` hanya `0–9` (leading zero boleh; tanpa batas panjang); seed `01`; contoh nomor `012345`; `{KODE}` kontrak tetap bebas teks.

**Sudah dikunci v0.18:** **Form setoran teller** — field: rekening kredit + nominal + metode **`TUNAI`\|`TRANSFER`** (wajib) + **keterangan wajib** + tanggal setor **auto hari server** (read-only); alur limit/overlimit **sama**; COA bank/kas nyata tetap Phase 6.

**Sudah dikunci v0.17:** **Penomoran SA** + **rekening kredit** — Setting → Penomoran (`SETTING_PENOMORAN`); kontrak `XXXX/{KODE}/YYYY`; rekening `{PREFIX}{YYYYY}` 1:1; generate saat Setuju; teller lookup rekening; kunci edit setelah nomor pertama terpakai.

**Sudah dikunci v0.16:** **Reversal setoran** — submenu `TELLER_REVERSAL` (terpisah dari Setoran); list POSTED milik login + `tanggal_setor` = hari server; reverse penuh + alasan wajib; gate `limit_reversal` + HAK `OTOR_REVERSAL`; pola otor sama overlimit; sekali reverse; saldo boleh negatif; Phase 4A (EOD tetap 4B).

**Sudah dikunci v0.15:** otorisasi bersama — window pilih tukang otor (Minta Otorisasi + otor langsung + password login); 3 tombol Setuju/Tolak/Revisi; HAK `OTOR_TELLER`/`OTOR_REVERSAL` + Setting Limit User; overlimit setoran; dropping + Revisi; race assignee menang; window kompak sejajar form.

**Sudah dikunci v0.14:** Teller Phase 4A = setoran cash → **saldo** (per kontrak / rekening kredit); auto debet/EOD ditunda; COA placeholder. *(Lookup teller di-update v0.17: nomor rekening kredit.)*

**Sudah dikunci v0.13:** tanggal JT jadwal = hari anniversary + **clamp / pukul mundur ke akhir bulan** (contoh 29 Feb→28 Feb; 31 Jan→28 Feb→31 Mar→30 Apr). *(Alokasi P→B→D hardcode diganti v0.20 → snapshot kombinasi P/B/D.)*

**Sudah dikunci v0.12:** otorisasi = penunjukan 1 assignee + HAK OTORISASI (terpisah dari menu) + popup/Inbox/Outbox; Tolak → `DITOLAK` terminal + kredit draft baru; Setuju → `ACTIVE`; edit/ganti assignee selama `MENUNGGU`.

**Sudah dikunci v0.11:** IA mockup §7; session cookie + Ant Design + MotoKredit; Dashboard kosong; Phase 2 = Nasabah; Phase 3 = Kredit+Otorisasi+Agunan; kardinalitas **1 nasabah : banyak kredit**, **1 kredit : banyak agunan** (bukan N:N); dropping tanpa agunan; satu pusat; monorepo; tanpa GPS; validasi longgar.

**Sudah dirinci:** field nasabah (§12.1), kredit (§12.2), agunan (§12.3), otorisasi (§5.6 + §12.6), jadwal (§5.7 + §12.7), teller setoran + reversal (§5.8 + §12.8), penomoran (§12.9), **pengaturan auto debet (§12.10)**, rumus (§13), menu (§7).

---

## 10. Rencana pecah dokumen (kemudian — opsional)

> **Sekarang:** tetap **satu** `BLUEPRINT-SISTEM-KREDIT.md` (tersegmentasi) + `OVERVIEW-MVP-STATUS.md`.  
> **Jangan** buat MD menu terpisah selama belum perlu.

Arah pecah *nanti* (jika dokumen terlalu panjang): overview / phase files / appendices — **setelah** Phase 1–2 stabil.

---

## 11. Langkah kerja segera

1. Baca §14 sanity check (**v0.21**).
2. Sync `OVERVIEW-MVP-STATUS.md` ke v0.21.
3. **Coding Phase 1 hanya setelah diminta eksplisit** — scaffold ikut §7–§8 (termasuk seed HAK OTORISASI + Limit User + Penomoran).  
4. Phase 2 = **Nasabah saja**.  
5. Phase 3 = Kredit + Otorisasi (window otor + Setuju/Tolak/Revisi + password) + Agunan; Setuju → no. kontrak + rekening kredit.  
6. Phase 4A = Teller **Setoran** (lookup rekening + metode + keterangan) + **Reversal** + overlimit otor.  
7. Phase 4B = Pengaturan Auto Debet + aturan auto debet/denda di EOD (tanggal sistem).  
8. Jangan hard-wajibkan field; jangan bangun KPI home / fitur Laporan.

---

## 12. Katalog field form (draft v0.21)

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
| Nomor kontrak | Pola `XXXX/{KODE}/YYYY` — **global per tahun**; `{KODE}` dari Penomoran; keluar saat **Setuju** |
| Rekening kredit | Pola `{PREFIX}{YYYYY}` — `{PREFIX}` **digit saja**; 1:1 dengan kontrak; keluar saat **Setuju**; teller pakai nomor ini |
| Penomoran SA | Setting → Penomoran; `{PREFIX}` hanya digit; kunci edit setelah nomor pertama terpakai (§12.9) |
| Status setelah Setuju | Langsung **`ACTIVE`** (UI: **Aktif**); tanpa `DROPPED`/`DISBURSED` |
| Preview jadwal | Di form Kredit: hitung flat **read-only, tidak persist**; baris nyata saat Setuju |
| Tanggal JT | Hari anniversary + **clamp akhir bulan** (§12.7 C); bukan pukul maju |
| Teller 4A | Lookup **rekening kredit** → setoran **TUNAI/TRANSFER** + keterangan wajib + tanggal auto → **saldo**; **Reversal** POSTED hari ini; overlimit → window otor (§12.8) |
| Auto debet / EOD | **v0.21 aturan** — langkah EOD; accrue denda akumulasi; snapshot angsuran post-EOD; snapshot P/B/D kontrak; 3 mode denda; saldo titipan; tanggal sistem; hari libur menyusul |
| Jadwal angsuran | Katalog **§12.7**; generate = side-effect Setuju (akhir Phase 3); lihat di menu Jadwal (bukan teller) |
| Menu input | Di bawah **Proses Pinjam** (§7): Nasabah / Kredit / Agunan terpisah. Kredit: **wajib pilih nasabah**. Agunan: **wajib pilih satu kredit** (boleh nanti) |
| Dropping | Syarat: **nasabah + data kredit** (+ checklist operasional). **Agunan bukan syarat** |
| Otorisasi | Dropping + overlimit teller + overlimit reversal; window bersama + 3 tombol; katalog → **§12.6 / §12.8** |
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
| Nomor Kontrak / No. Kredit | Read-only | Pola **`XXXX/{KODE}/YYYY`** — `{KODE}` dari Penomoran; sequence **global per tahun**. **Belum ada** saat draft / menunggu otorisasi. Diisi otomatis saat **otorisasi dropping disetujui** | `TERKUNCI` |
| Nomor Rekening Kredit | Read-only | Pola **`{PREFIX}{YYYYY}`** — `{PREFIX}` dari Penomoran (**digit `0–9` saja**; seed `01`; contoh `012345`); `YYYYY` sequence global 5 digit. **Belum ada** sampai Setuju. **1 kredit : 1 rekening**. Dipakai teller setoran/reversal | `TERKUNCI` |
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

> **Beda konsep:** **rekening pencairan** = rekening **bank nasabah** tujuan transfer pencairan. **Rekening kredit** = nomor **internal** sistem (§0 no.22a) — dibentuk saat Setuju, dipakai teller.

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Bank Tujuan | Dropdown | Master bank | `MVP` |
| Nomor Rekening | Text | Rekening **bank** pencairan (bukan rekening kredit internal) | `MVP` |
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
| Gate **Ajukan Dropping** | UX rule | Tombol **Ajukan Dropping**: butuh nasabah ter-link + checklist (bila dipakai) + **window pilih tukang otor** (HAK `DROPPING_KREDIT`). **Tidak** butuh agunan. **Simpan draft** longgar. Hard-validasi field lain = menyusul (§0 no.35) | `TERKUNCI` |

#### E. Alur setelah simpan

```
Simpan DRAFT_INPUT  (tanpa nomor kontrak / rekening kredit; wajib arah: link nasabah; preview jadwal flat — tidak persist)
    → Ajukan Dropping (nasabah + checklist operasional; **agunan tidak wajib**)
      → window pilih tukang otor (HAK DROPPING_KREDIT; kompak, sejajar form)
      → Minta Otorisasi dan/atau otor langsung (password + Setuju)
      → satu request MENUNGGU saja per kredit (jika remote)
      → MENUNGGU_OTORISASI_DROPPING
      → popup ke assignee jika Minta Otorisasi (realtime jika online)
    → Sebelum putusan: tutup window otor = cabut request; form tetap → edit → pilih otor lagi
    → Assignee: Setuju / Tolak / Revisi (+ password + snapshot)  ← detail §12.6
    → Jika Setuju (satu transaksi):
         • generate nomor kontrak XXXX/{KODE}/YYYY (global per tahun; {KODE} dari Penomoran)
         • generate rekening kredit {PREFIX}{YYYYY} (YYYYY next global; 1:1 kontrak)
         • generate seluruh jadwal flat (§12.7 + §13); denda baris = 0
         • status kredit → ACTIVE (UI: Setuju / Aktif)
         • request → DISETUJUI; snapshot diisi nomor kontrak + rekening kredit
         • hilang dari Inbox menunggu
         • LOAN_DISBURSED = arah Phase 6 (bukan GL di Phase 3)
    → Jika Tolak:
         • status kredit → DITOLAK (UI: Tolak) — terminal
         • nomor kontrak & rekening kredit **tidak** digenerate; jadwal tidak terbentuk
         • kredit terkunci: tidak edit, tidak Ajukan Dropping ulang
         • buat kredit draft BARU (nasabah lama boleh dipakai ulang)
         • No. Referensi Internal kredit ditolak tidak di-recycle
         • snapshot penolakan tetap tersimpan
    → Jika Revisi:
         • request → REVISI; kredit kembali DRAFT_INPUT (editable)
         • tampil Keterangan Otorisasi (putusan terakhir saja)
         • ajukan ulang = request otor baru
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
| 1 | Nomor kontrak | Pola **`XXXX/{KODE}/YYYY`**; `{KODE}` dari Penomoran; **global per tahun**; keluar saat **Setuju** |
| 1a | Rekening kredit | Pola **`{PREFIX}{YYYYY}`**; `{PREFIX}` **digit saja**; 1:1 kontrak; keluar saat **Setuju**; teller lookup pakai nomor ini |
| 1b | Pengaturan Penomoran | SA: ubah hanya `{KODE}` (bebas) & `{PREFIX}` (**digit saja**); terkunci setelah nomor pertama terpakai (§12.9) |
| 2 | Bunga | Flat; input **% per tahun**; tenor **bulan** (6, 7, 8, …) |
| 3 | Angsuran | Hitung sistem (§13); override dinamis setelah MVP |
| 4 | Alamat | Tetap **2 step**, field lengkap sesuai §12.1 |
| 5 | Field agunan | Katalog **§12.3** (info kendaraan, STNK, BPKB, taksasi, keterangan, foto). Tanpa GPS |
| 6 | Checklist | §12.2 D sebagai gate UX dropping; field lain longgar |
| 7 | Urutan kerja | **Nasabah → Kredit** (wajib) di awal → dropping. **Agunan boleh nanti**, wajib pilih satu kredit |
| 8 | Otorisasi Tolak | Status kredit → **`DITOLAK`** (UI: Tolak); terkunci total; **buat kredit draft baru** (nasabah lama OK); snapshot penolakan tetap; No. Ref Internal tidak di-recycle; no. kontrak hanya saat Setuju (sequence next untuk kredit baru) |
| 9 | Catatan otorisasi | **Setuju** opsional; **Tolak** & **Revisi** wajib. Otor langsung di meja → keterangan kosong |
| 10 | Otorisasi — window & putusan | Window pilih tukang otor (Minta Otorisasi / otor langsung + password). Sisi assignee: Setuju/Tolak/**Revisi** + password. Self-authorize boleh. Cabut = tutup window sebelum putusan |
| 11 | Status setelah Setuju | Langsung **`ACTIVE`** (UI: **Setuju** / **Aktif**); tanpa `DROPPED`/`DISBURSED` |
| 12 | Preview jadwal | Hitung flat read-only di form Kredit; **tidak persist** sampai Setuju |
| 12a | Tanggal JT jadwal | Hari anniversary dari JT pertama; **clamp / pukul mundur ke akhir bulan** jika hari tidak ada (bukan pukul maju). Contoh: 29 Feb 2028 → 28 Feb 2029; 31 Jan 2026 → 28 Feb → 31 Mar → 30 Apr |
| 12b | Alokasi ke jadwal | Di **auto debet (langkah EOD)** (bukan saat setor): urutan = **snapshot** P/B/D; OVERDUE→DUE; no FUTURE; partial OK |
| 12c | Teller Phase 4A | Lookup **rekening kredit** → **TUNAI/TRANSFER** + keterangan wajib + tanggal auto → saldo **per kontrak**; overlimit → otor `OTOR_TELLER` + limit; **reversal** submenu terpisah (§12.8 E); EOD menyusul |
| 13 | Pembulatan Rupiah | Half-up ke Rupiah terdekat; koreksi pokok di baris terakhir (§13.4) |
| 14 | Admin / provisi | Tidak mengubah rumus angsuran flat §13 |
| 15 | Relasi agunan | Wajib pilih **satu** kredit; **1 kredit : banyak agunan** (bukan N:N) |
| 16 | Dropping vs agunan | Dropping **tanpa** wajib agunan; agunan boleh nanti |
| 17 | Cabang | Satu pusat MVP |
| 18 | Repo / auth / UI | Monorepo; **session cookie**; React+Vite+Ant Design; brand **MotoKredit**; IA §7 |
| 19 | Validasi field | Hard-wajib **menyusul** setelah UI |
| 20 | Landing | Dashboard notebook kosong (+ popup otor); slot Laporan/Notifikasi/Bantuan/Log = Segera hadir |
| 21 | Relasi nasabah–kredit | **1 nasabah : banyak kredit**; setiap kredit wajib tepat satu nasabah |
| 22 | HAK vs menu vs limit | Terpisah. Menu = lihat. Hak = kandidat otor. Limit = gate teller/reversal. Dropping tanpa limit |
| 23 | Popup & race | Realtime Dashboard; race = assignee menang; window pengaju tampil status, Setuju diblok |
| 24 | Cabut / Revisi | Tutup window sebelum putusan → request hilang. Revisi → form tetap; keterangan terakhir saja |

### 12.5 Masih bisa dibahas nanti (bukan blocker)

- Formula **pelunasan dipercepat**  
- OpenAPI / pecah dokumen phase (opsional)  
- Hard-validasi field & hard-block LTV > 90%  
- Maker–checker / larangan self-authorize  
- Multi-cabang & nomor kontrak per cabang  
- Pengaturan menu awal favorit  
- Validasi keras / slip print teller  
- (Dulu N:N) apakah suatu saat perlu satu agunan untuk banyak kredit — **bukan MVP**  
- Pixel panel 3-tombol assignee (data wajib jelas) — diperjelas kemudian  
- Auto debet lepas EOD / manual (ditolak)  
- Master hari libur + langkah EOD lain (sesi berikutnya)  

---

### 12.6 Otorisasi — katalog penuh (v0.16)

Menu **Otorisasi** (Proses Pinjam, §7) + **popup Dashboard** + **HAK OTORISASI** + **Limit User** (Setting).  
Jenis aktif: **dropping** + **overlimit teller** + **overlimit reversal**.  
Bukan modul Audit Trail. Snapshot/histori putusan **wajib**.  
**Pixel UI panel assignee diperjelas kemudian** — yang pasti: **semua detail input** (kredit/setoran/reversal) harus terbaca jelas oleh otor (§0 no.11i).

#### 0. Tiga sumbu akses (`TERKUNCI`)

| Sumbu | Disetel SA | Fungsi |
|-------|------------|--------|
| **Menu** `OTORISASI` | Checklist menu | Inbox + Outbox + histori |
| **HAK OTORISASI** | Checklist per jenis | `DROPPING_KREDIT` \| `OTOR_TELLER` \| `OTOR_REVERSAL` — syarat kandidat dropdown |
| **Limit User** | `limit_teller`, `limit_reversal` | Gate nominal + filter kandidat teller/reversal. **Dropping tidak memakai limit.** SA juga diisi |

Aturan:

- Putusan remote: assignee + request `MENUNGGU` + password login assignee.  
- Putusan meja: password login assignee di window pengaju + tombol **Setuju** saja.  
- **Self-authorize boleh** jika lolos filter HAK (+ limit bila relevan).  
- **Cabut hak:** diblok jika masih ada `MENUNGGU` untuk jenis itu atas nama user.

#### A. Window pilih tukang otor (pengaju — dropping, teller, reversal)

**UX:** window **kompak** — bisa disejajarkan kiri–kanan dengan form input posting / drop / reverse agar data bisa dicek saat otor di meja.

| Elemen | Aturan | Status |
|--------|--------|--------|
| Dropdown assignee | Filter per jenis (lihat A1/A2) | `TERKUNCI` |
| Online / offline | Putih / merah; offline tetap bisa dipilih | `MVP` |
| **Minta Otorisasi** | Setelah pilih nama + tekan → `MENUNGGU` + popup Dashboard assignee | `TERKUNCI` |
| Otorisasi langsung | Password login assignee + **Setuju** → disetujui di meja; keterangan **kosong**; popup assignee hilang jika ada | `TERKUNCI` |
| Status | Label: Disetujui / Ditolak / Revisi | `TERKUNCI` |
| Keterangan | Baca teks dari otor (jika ada) | `TERKUNCI` |
| Tombol di window ini | **Hanya Setuju** (langsung). Tolak/Revisi **tidak** di sini | `TERKUNCI` |
| Jalur | Boleh hanya langsung, hanya remote, atau keduanya | `TERKUNCI` |

**A1 — Dropping:** kandidat = HAK `DROPPING_KREDIT` (tanpa limit).  
**A2 — Setoran overlimit:** kandidat = HAK `OTOR_TELLER` **dan** `limit_teller ≥ nominal`. Limit kurang → tidak muncul. Nol kandidat → dropdown kosong.  
**A3 — Reversal overlimit:** kandidat = HAK `OTOR_REVERSAL` **dan** `limit_reversal ≥ nominal`. Limit kurang → tidak muncul. Nol kandidat → dropdown kosong.

#### B. Tutup window & race

| Skenario | Efek | Status |
|----------|------|--------|
| Tutup sebelum putusan | Request & popup assignee **hilang**; form input tetap | `TERKUNCI` |
| Tutup setelah Setuju/Tolak | Window input **ikut tutup** | `TERKUNCI` |
| Tutup setelah Revisi | Window input **tetap buka** | `TERKUNCI` |
| Race meja vs assignee | **Assignee menang**; window pengaju tampil status; Setuju diblok; tidak auto-tutup | `TERKUNCI` |
| Setelah Revisi / cabut | Minta Otorisasi & Setuju langsung aktif lagi setelah data diubah | `TERKUNCI` |

#### C. Inbox / Outbox / popup Dashboard

Sama arah v0.12: Inbox = ditunjuk ke saya; Outbox = saya ajukan; popup realtime; multi-pending = stack list → buka satu-satu; **X** = tutup tanpa putusan (tetap `MENUNGGU` jika remote masih hidup).

#### D. Panel putusan di login tukang otor

| Aturan | Status |
|--------|--------|
| Tombol: **Setuju** / **Tolak** / **Revisi** | `TERKUNCI` |
| Setiap aksi → minta **password login** diri | `TERKUNCI` |
| Setuju: keterangan **opsional**. Tolak & Revisi: keterangan **wajib** | `TERKUNCI` |
| Tampilkan **semua detail input** transaksi (kredit lengkap / setoran lengkap / reversal + setoran asal) — read-only; layout pixel **diperjelas kemudian** | `TERKUNCI` arah |
| Otor tidak mengedit data di panel ini | `TERKUNCI` |

#### E. Keterangan Otorisasi (UI draft)

Hanya **putusan terakhir**:  
`Keterangan Otorisasi : {Nama} {Aksi} {teks}`  
Contoh: `Alfredo Revisi Tidak menggunakan sepatu`.

Setelah setoran / reversal Setuju: info otor di **detail histori** terkait saja.

#### F. Snapshot — WAJIB saat putusan

Tulis `otorisasi_snapshots` untuk Setuju / Tolak / Revisi (immutable). Minimal: request, identitas transaksi, pengaju, otor, waktu, `keputusan` (`SETUJU`\|`TOLAK`\|`REVISI`), catatan (wajib jika TOLAK/REVISI).

#### G. Efek putusan — dropping

| Putusan | Efek | Status |
|---------|------|--------|
| **Setuju** | No. kontrak + **rekening kredit** + jadwal + `ACTIVE`; request `DISETUJUI`; snapshot | `TERKUNCI` |
| **Tolak** | Kredit `DITOLAK` terminal; buat kredit draft baru; snapshot | `TERKUNCI` |
| **Revisi** | Request `REVISI`; kredit kembali `DRAFT_INPUT` (editable); tampil Keterangan Otorisasi; ajukan ulang = request baru | `TERKUNCI` |

#### H. Efek putusan — setoran overlimit

| Putusan | Efek | Status |
|---------|------|--------|
| **Setuju** | `POSTED` + **saldo titipan** naik **saat itu**; histori “Disetujui oleh…” | `TERKUNCI` |
| **Tolak** | Tidak posting; finish | `TERKUNCI` |
| **Revisi** | Form setoran tetap; Keterangan Otorisasi; input ulang | `TERKUNCI` |
| Tanpa overlimit | POST langsung; tanpa window otor | `TERKUNCI` |
| Limit teller kosong | Semua nominal wajib otor | `TERKUNCI` |

#### H2. Efek putusan — reversal overlimit

| Putusan | Efek | Status |
|---------|------|--------|
| **Setuju** | Deposit → `REVERSED`; **saldo titipan** turun **saat itu** (boleh negatif) | `TERKUNCI` |
| **Tolak** | Finish; deposit tetap `POSTED` | `TERKUNCI` |
| **Revisi** | Form/pilihan reverse tetap; Keterangan Otorisasi; boleh ubah alasan & ajukan ulang | `TERKUNCI` |
| Tanpa overlimit | Reverse langsung; tanpa window otor | `TERKUNCI` |
| Limit reversal kosong | Semua nominal wajib otor | `TERKUNCI` |

#### I. Status request

`MENUNGGU` | `DISETUJUI` | `DITOLAK` | `REVISI` | `DIBATALKAN` (pengaju tutup sebelum putusan)

#### J. Jenis lain

| Jenis | Status | Keterangan |
|-------|--------|------------|
| Dropping kredit | `TERKUNCI` | HAK `DROPPING_KREDIT`; tanpa limit |
| Overlimit teller | `TERKUNCI` | HAK `OTOR_TELLER` + limit teller |
| Reversal setoran | `TERKUNCI` | HAK `OTOR_REVERSAL` + limit reversal; §5.8 C / §12.8 E |
| Auto debet / EOD | `TERKUNCI` aturan v0.21 | Bukan jenis otor; langkah EOD |
| Koreksi kontrak / write-off | `DITUNDA` | — |

---

### 12.7 Jadwal angsuran (katalog setelah Setuju)

Layar menu **Kredit → Jadwal Angsuran**.  
**Generate** = side-effect **Setuju** (akhir Phase 3). **Lihat jadwal** = menu Jadwal. **Setoran** = menu **Teller** (§12.8) — bukan dari layar ini.

#### A. Header kontrak (read-only)

| Field | Sumber | Aturan | Status |
|-------|--------|--------|--------|
| Nomor kontrak | `loan_contracts` | `XXXX/{KODE}/YYYY` — hanya muncul setelah Setuju | `TERKUNCI` |
| Nomor rekening kredit | `loan_contracts` | `{PREFIX}{YYYYY}` — hanya muncul setelah Setuju; 1:1 | `TERKUNCI` |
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
| Auto debet / EOD | 4B+ | §5.8 B — langkah EOD + snapshot |
| Accrue denda di EOD | 4B+ | §13.2–13.3 (akumulasi + snapshot angsuran) |
| Pengaturan Auto Debet | 4B | §12.10 |
| Collection JTO/DPD/PTP | 5 | §5.9 |
| Event `LOAN_DISBURSED` → jurnal | 6 | §5.10; bukan syarat Setuju |

---

### 12.8 Teller — setoran, saldo, overlimit & reversal (katalog Phase 4A — v0.18)

Grup sidebar **Teller** (§7): submenu **Setoran** (`TELLER_SETORAN`) + **Reversal** (`TELLER_REVERSAL`) — **bisa diaktifkan terpisah**. Bukan submenu Proses Pinjam / Jadwal.

#### A. Ruang lingkup 4A vs menyusul

| Fitur | Status | Catatan |
|-------|--------|---------|
| Setoran **TUNAI** / **TRANSFER** | `TERKUNCI` | Isi **saldo titipan**; metode wajib dipilih teller |
| Lookup **nomor rekening kredit** | `TERKUNCI` | Kunci pencarian teller (bukan dropdown nasabah→kontrak) |
| Keterangan setoran | `TERKUNCI` | **Wajib** diisi teller |
| Tanggal setor | `TERKUNCI` | **Auto** tanggal sistem hari ini (read-only) |
| Lihat saldo titipan + histori (detail otor jika ada) | `MVP` | Label UI: **Saldo titipan** |
| Overlimit setoran + window otor | `TERKUNCI` | §5.6 / §12.6; HAK `OTOR_TELLER` + limit |
| **Reversal** setoran | `TERKUNCI` | §5.8 C; submenu terpisah; HAK `OTOR_REVERSAL` + limit |
| Mapping COA tunai vs bank | `DITUNDA` | Phase 6 pembukuan (metode sudah tercatat di 4A) |
| Auto debet (langkah EOD) + denda | `TERKUNCI` aturan | §5.8 B / §12.10 / §13.2 — UI EOD penuh + hari libur menyusul |
| Validasi keras / slip print | `DITUNDA` | — |
| Pelunasan dipercepat | `DITUNDA` | — |

#### B. Alur setoran (UI)

```
Lookup nomor rekening kredit → konfirmasi ringkas (nasabah / no. kontrak)
  → nominal + metode (TUNAI|TRANSFER) + keterangan (wajib)
  → tanggal setor = auto tanggal sistem (read-only)
  ├─ nominal ≤ limit teller (limit terisi) → POST langsung + saldo titipan naik
  └─ overlimit ATAU limit kosong
        → window pilih tukang otor (kompak, sejajar form)
        → Setuju → POSTED + saldo titipan naik
        → Tolak → finish tanpa posting
        → Revisi → form tetap + Keterangan Otorisasi
```

| Field / langkah | Aturan | Status |
|-----------------|--------|--------|
| Nomor rekening kredit | Lookup / ketik — hanya `ACTIVE` | `TERKUNCI` |
| Ringkas nasabah / kontrak | Read-only setelah ketemu | `MVP` |
| Nominal | > 0 | `TERKUNCI` |
| Metode pembayaran | **`TUNAI`** atau **`TRANSFER`** — wajib | `TERKUNCI` |
| Keterangan | Teks bebas — **wajib** | `TERKUNCI` |
| Tanggal setor | Auto **tanggal sistem** hari ini; **tidak** diedit teller | `TERKUNCI` |
| Gate limit | §5.2 / §0 no.42c — alur **sama** (dalam limit langsung; overlimit → otor) | `TERKUNCI` |
| Detail di sisi otor | Tampilkan juga metode + keterangan setoran (selain nominal/rekening) | `TERKUNCI` |
| COA | Placeholder `TELLER_DEPOSIT` | `MVP` arah |

#### C. Saldo titipan (= saldo rekening kredit / kontrak)

| Aturan | Isi | Status |
|--------|-----|--------|
| Nama | **Saldo titipan** (UI & dokumen). Bukan “saldo nasabah” / “saldo kontrak” | `TERKUNCI` v0.20 |
| Granularitas | **1 saldo titipan per `loan_contract`** (= 1 rekening kredit) | `TERKUNCI` |
| Naik | Setoran POSTED (langsung atau setelah Setuju otor) | `TERKUNCI` |
| Turun | Reversal sukses (boleh negatif); auto debet di EOD | `TERKUNCI` |

#### D. Pesan UI setoran (contoh Bahasa Indonesia)

- Saldo: “Saldo titipan: Rp …”  
- Tidak ketemu: “Nomor rekening kredit tidak ditemukan atau belum aktif.”  
- Metode kosong: “Metode pembayaran wajib dipilih.”  
- Keterangan kosong: “Keterangan wajib diisi.”  
- Sukses setor: “Setoran berhasil. Saldo titipan diperbarui.”  
- Overlimit: “Nominal melebihi limit teller. Pilih tukang otor.”  
- Tanpa kandidat otor: “Tidak ada tukang otor dengan limit mencukupi.”  
- Keterangan Otorisasi (draft): “Keterangan Otorisasi : {Nama} {Aksi} {teks}”

#### E. Reversal setoran (UI — `TERKUNCI` v0.16 / lookup v0.17; tanggal sistem v0.20)

```
Teller → Reversal
  → list: POSTED + user login + tanggal_setor = tanggal sistem hari ini + belum REVERSED
  → tampil nomor rekening kredit (+ ringkas) per baris
  → pilih 1 + alasan (wajib) — reverse penuh
  ├─ nominal ≤ limit_reversal (limit terisi) → langsung REVERSED + saldo titipan turun
  └─ overlimit ATAU limit_reversal kosong
        → window pilih tukang otor
        → Setuju → REVERSED + saldo titipan turun
        → Tolak → finish; tetap POSTED
        → Revisi → form tetap + Keterangan Otorisasi
```

| Aturan | Isi | Status |
|--------|-----|--------|
| Menu | `TELLER_REVERSAL` — aktif terpisah dari Setoran | `TERKUNCI` |
| Eligible | `POSTED`; `user_teller_id` = login; `tanggal_setor` = **tanggal sistem** hari ini | `TERKUNCI` |
| Identitas | List menampilkan **nomor rekening kredit** (+ nasabah/kontrak ringkas) | `TERKUNCI` |
| Lewat tanggal sistem | Tidak muncul / tidak bisa reverse | `TERKUNCI` |
| Nominal | **Penuh** (= nominal setoran); partial **tidak** | `TERKUNCI` |
| Alasan | **Wajib** | `TERKUNCI` |
| Frekuensi | Satu setoran **sekali** reverse | `TERKUNCI` |
| Gate limit | Sama pola setoran; HAK `OTOR_REVERSAL` + `limit_reversal` | `TERKUNCI` |
| Saldo titipan | Turun saat sukses; **boleh negatif**; tidak diblok meski sudah auto debet | `TERKUNCI` |
| COA | Placeholder `TELLER_DEPOSIT_REVERSED` | `MVP` arah |

**Pesan UI reversal (contoh Bahasa Indonesia):**

- List kosong: “Tidak ada setoran tanggal sistem hari ini yang dapat di-reversal.”  
- Alasan kosong: “Alasan reversal wajib diisi.”  
- Sukses: “Reversal berhasil. Saldo titipan diperbarui.”  
- Overlimit: “Nominal melebihi limit reversal. Pilih tukang otor.”  
- Sudah reverse: “Setoran ini sudah di-reversal.”  
- Lewat hari: “Reversal hanya untuk setoran tanggal sistem hari ini.”

---

### 12.9 Pengaturan Penomoran (SA) — katalog v0.19

Menu **Setting → Penomoran** (`SETTING_PENOMORAN`). Hanya mengatur **template** nomor; sequence dipegang sistem.

#### A. Field layar

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Kode tengah nomor kontrak | Text | Isi `{KODE}` pada pola `XXXX/{KODE}/YYYY`. Default seed `KRD`. **Hanya** bagian tengah yang editable; **tetap bebas** teks | `TERKUNCI` |
| Preview nomor kontrak | Read-only | Contoh: `0001/{KODE}/2026` | `MVP` |
| Prefix rekening kredit | Text / numeric | Isi `{PREFIX}` pada pola `{PREFIX}{YYYYY}`. **Hanya digit** `0–9` (contoh seed `01`; leading zero **boleh**). **Tidak** limit panjang. Huruf/spasi/simbol → ditolak + pesan Bahasa Indonesia | `TERKUNCI` |
| Preview rekening kredit | Read-only | Contoh: `012345` | `MVP` |
| Sequence kontrak / rekening | Hidden / info | `XXXX` per tahun & `YYYYY` global — **bukan** input SA | `TERKUNCI` |

#### B. Aturan kunci edit

| Kondisi | Efek |
|---------|------|
| Belum pernah ada nomor kontrak digenerate | Kode tengah **boleh** diubah |
| ≥1 nomor kontrak sudah pernah digenerate | Kode tengah **read-only**; pesan: “Tidak dapat diubah karena sudah ada nomor kontrak yang terpakai.” |
| Belum pernah ada rekening kredit digenerate | Prefix **boleh** diubah |
| ≥1 rekening kredit sudah pernah digenerate | Prefix **read-only**; pesan: “Tidak dapat diubah karena sudah ada rekening kredit yang terpakai.” |

> Catatan: kredit `DITOLAK` **tidak** mengunci (tidak generate nomor). Yang mengunci = pernah **Setuju** minimal sekali untuk jenis nomor terkait.

#### C. Saat Setuju dropping

Satu transaksi atomik:

1. Ambil `{KODE}` & `{PREFIX}` aktif dari parameter penomoran  
2. `XXXX` = next sequence tahun berjalan → nomor kontrak `XXXX/{KODE}/YYYY`  
3. `YYYYY` = next sequence global → rekening kredit `{PREFIX}{YYYYY}`  
4. Ambil setting aktif **Pengaturan Auto Debet** → **snapshot** ke kontrak/rekening: `urutan_alokasi_pbd`, `thresh_denda_pct`, `mode_denda` (§12.10)  
5. Persist nomor + snapshot + generate jadwal + status `ACTIVE`

---

### 12.10 Pengaturan Auto Debet (SA) — katalog v0.21

Menu **Master → Parameter → Pengaturan Auto Debet** (bagian dari `MASTER_PARAMETER` / sub-layar Parameter).

> Hanya **mengatur default** untuk kontrak baru. **Tidak** menjalankan auto debet. Auto debet hanya lewat **EOD** (§5.8 B).

#### A. Field layar (dropdown + simpan — satu pilihan global)

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| Urutan alokasi | Dropdown | **Enam** kombinasi: `P-B-D`, `P-D-B`, `B-P-D`, `B-D-P`, `D-P-B`, `D-B-P`. Seed default **`P-B-D`** | `TERKUNCI` |
| % thresh denda | Number | Persen per hari. Seed **`0,5`**. Dipakai di rumus §13.2 | `TERKUNCI` |
| Mode denda | Dropdown | Tiga opsi di bawah (pilih **satu** untuk setting aktif) | `TERKUNCI` |

**Opsi mode denda (label UI):**

1. **Denda tergantung sisa pokok + bunga** (`SISA_PB`)  
2. **Denda full sampai pokok/bunga 0** (`FULL_SAMPAI_SALAH_SATU_NOL`) — stop jika **P=0 atau B=0**  
3. **Denda full sampai pokok & bunga 0** (`FULL_SAMPAI_KEDUANYA_NOL`) — stop hanya jika **P=0 dan B=0**

#### B. Snapshot & perubahan tengah jalan

| Aturan | Isi |
|--------|-----|
| Saat Setuju | Copy ketiga field ke **rekening kredit / kontrak** |
| Ubah setting Master | **Tidak** mengubah kontrak `ACTIVE` yang sudah ada |
| Dropping berikutnya | Mengikuti setting Master yang baru |
| Yang di-freeze | Urutan P/B/D + `% thresh` + mode denda |
| Yang **tidak** ada | Mode auto/manual auto debet; jam EOD (EOD selalu manual user) |

#### C. Pesan UI (contoh)

- Sukses simpan: “Pengaturan auto debet disimpan. Berlaku untuk kredit yang disetujui setelah ini.”  
- Info: “Kontrak yang sudah aktif tetap memakai pengaturan yang di-snapshot saat Setuju.”

---

## 13. Rumus flat & denda (flat v0.6; pembulatan v0.9; denda v0.21)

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

### 13.2 Denda keterlambatan (v0.21)

Untuk **setiap baris** angsuran. Dipakai **`thresh_denda`** dan **`mode_denda`** dari **snapshot** kontrak (bukan setting Master saat ini).

#### A. Kapan denda masih 0 vs mulai naik

| Tanggal sistem | Baris JTO = 28 Feb 2026 (contoh) | Denda |
|----------------|----------------------------------|-------|
| 28 Feb (hari JTO) | Belum lewat untuk accrue | **0** — auto debet **boleh** potong P/B |
| Setelah EOD tutup 28 Feb → sistem = 1 Mar | Accrue pertama | `hari_telat = 1` → **tambah** delta 1 hari |
| 2 Mar (setelah EOD 1 Mar) | Belum bayar | `hari_telat = 2` → **tambah** delta lagi (akumulasi) |

```
hari_telat = max(0, tanggal_sistem − tanggal_jatuh_tempo)
```

Pada **hari JTO** (`tanggal_sistem = JTO`): `hari_telat = 0` → denda **0**.  
EOD yang menutup hari JTO men-**accrue** denda **+1 hari** (persiapan hari berikutnya) sebelum tanggal sistem maju (§5.8 B2).  
`hari_telat` dipakai untuk status/display & syarat boleh accrue (`≥ 1`); **bukan** pengali total di rumus denda.

#### B. Dasar denda menurut mode (snapshot)

Dasar dihitung dari state baris **setelah** langkah auto debet EOD yang sama.

| Mode | Dasar selama masih accrue | Stop naik (freeze nilai denda; tidak +delta lagi) |
|------|---------------------------|--------------------------------------------------|
| `SISA_PB` — Denda tergantung sisa pokok + bunga | `sisa_P + sisa_B` | `sisa_P + sisa_B = 0` |
| `FULL_SAMPAI_SALAH_SATU_NOL` — Denda full sampai pokok/bunga 0 | **`P_awal + B_awal`** baris (tetap) | `sisa_P = 0` **atau** `sisa_B = 0` |
| `FULL_SAMPAI_KEDUANYA_NOL` — Denda full sampai pokok & bunga 0 | **`P_awal + B_awal`** baris (tetap) | `sisa_P = 0` **dan** `sisa_B = 0` |

`P_awal` / `B_awal` = pokok & bunga baris saat **generate jadwal** (Setuju), bukan sisa.

#### C. Rumus akumulasi (tambah delta) tiap EOD

Selama **belum** stop:

```
delta_denda = round_half_up( dasar_denda × (thresh_denda / 100) )
denda_baris = denda_baris + delta_denda
```

- **Akumulasi** = nilai `denda` di **baris yang sama** ditambah delta 1 hari (bukan baris jadwal baru; **bukan** diganti/timpa oleh `dasar × thresh × hari_telat`).  
- Sisa denda setelah auto debet **tetap**; EOD hanya menambah delta di atas sisa itu.  
- Mode full dengan dasar tetap: hasil jangka panjang setara “+X per hari”; mode `SISA_PB` harus akumulasi karena dasar bisa berubah setelah pembayaran.

**Contoh Mode `SISA_PB`** (ilustrasi angka bulat; thresh sedemikian hingga delta = 10% dasar):

| Langkah EOD | sisa_P | sisa_B | denda | Keterangan |
|-------------|--------|--------|-------|------------|
| Accrue #1 (dasar 10.000) | 5.000 | 5.000 | **1.000** | +1000 |
| Auto debet potong 5.000 (urutan P→B→D) | **0** | 5.000 | **1.000** | denda belum terpotong |
| Accrue #2 (dasar 5.000) | 0 | 5.000 | **1.500** | +500 di atas sisa denda |

*(Mode full, dasar tetap, tanpa potong denda: 0 → 10 → 20 … sama seperti “+10/hari”, tetap lewat **tambah**, bukan timpa.)*

Setelah **stop** sesuai mode: `denda_baris` **tidak naik** lagi; sisa denda **tetap ditagihkan** lewat auto debet.

#### D. Perilaku lain

- Denda **per baris** (bukan digabung semua tenor).  
- Beberapa baris overdue → masing-masing punya denda sendiri.  
- Saat **generate** jadwal (Setuju): denda semua baris = **0**.  
- Pembulatan → **§13.4**.

#### E. Snapshot angsuran post-EOD (preview backdate)

**Note:** Setelah auto debet + accrue denda di satu EOD, sistem **wajib** menyimpan **snapshot tiap baris** jadwal angsuran yang relevan (`installment_eod_snapshots`) terikat `eod_run` + `tanggal_sistem` yang ditutup.

Tujuan: bisa **preview / lihat kembali** posisi angsuran (sisa P/B/D, status, hari telat, …) pada tanggal bisnis masa lalu (**backdate view**) bila dibutuhkan — tanpa harus “menghitung ulang” dari nol atau mengandalkan state live saja.

- Snapshot = **salinan state setelah langkah (1)+(2)** EOD (§5.8 B2), **sebelum** maju tanggal.  
- Tidak mengganti baris live `installment_schedules`; baris live tetap sumber operasional hari berjalan.  
- UI preview backdate = arah Phase 4B+ (detail layar menyusul); **aturan simpan snapshot terkunci** di sini.

### 13.3 Kapan dihitung / di-generate

| Event | Efek | Phase |
|-------|------|-------|
| Otorisasi dropping **Setuju** | Nomor kontrak + **rekening kredit** + **snapshot** auto debet + status `ACTIVE` + generate seluruh baris jadwal (pokok/bunga/tanggal/denda=0/status FUTURE\|DUE) | 3 |
| Preview di form Kredit | Hitung tampilan saja; **tidak** tulis `installment_schedules` | 3 |
| Setoran teller (TUNAI/TRANSFER) | Naikkan **saldo titipan** (lookup no. rekening); **tidak** potong jadwal | 4A |
| **EOD** tutup tanggal `D` | (1) **Auto debet** saldo titipan → OVERDUE lalu DUE; urutan = snapshot P/B/D; partial OK; **jangan** FUTURE → (2) **Accrue denda** (+delta 1 hari, §13.2 C) → (3) **Snapshot angsuran** (§13.2 E) → (4) tanggal sistem `D → D+1` | 4B+ |
| Reversal setoran | Kurangi saldo titipan (boleh negatif) | 4A |
| `LOAN_DISBURSED` / `TELLER_DEPOSIT` / `AUTO_DEBIT` → jurnal | Arah accounting | 6 |
| Master hari libur / langkah EOD lain | Sesi EOD berikutnya | Kemudian |

### 13.4 Pembulatan Rupiah (`TERKUNCI` v0.9)

| Aturan | Isi |
|--------|-----|
| Metode | **Half-up** ke **Rupiah terdekat** (0 desimal) |
| Berlaku untuk | `pokok_per_bulan`, `bunga_per_bulan`, `angsuran_per_bulan`, `denda_baris` |
| Koreksi tenor | Setelah bulatkan pokok baris 1…(n−1), **baris terakhir** `pokok_n = P − Σ pokok_1..(n−1)` agar Σ pokok = plafon tepat |
| Bunga | Setiap baris memakai bunga bulanan yang sama setelah pembulatan (tidak wajib Σ bunga = total teoritis kontrak di MVP; boleh revisi nanti) |

---

## 14. Sanity check draft v0.21 (siap handoff dokumen)

Ringkasan uji konsistensi **dokumen** sebelum coding. **Verdict: v0.21 koheren** untuk otorisasi + limit + reversal + penomoran + rekening + setoran + **aturan auto debet/denda/EOD minimal** + **saldo titipan** + **denda akumulasi** + **snapshot angsuran post-EOD** — UI EOD penuh & hari libur **menyusul tertulis** — **coding belum mulai** sampai diminta.

### 14.1 Yang sudah koheren

| Area | Cek |
|------|-----|
| Lingkup | Putusan luar → nasabah → kredit → dropping + otorisasi → jadwal → teller/**saldo titipan**/reversal → EOD(auto debet+denda) → collection → accounting. Agunan paralel/boleh nanti. |
| Produk | Kendaraan + flat p.a. + tenor bulan. |
| Nasabah | Perorangan, wizard 4 step; **1 nasabah : banyak kredit**. |
| Agunan | §12.3; **1 kredit : banyak agunan**; tanpa GPS; bukan syarat dropping. |
| Otorisasi | Window pilih tukang otor; Setuju/Tolak/**Revisi**; HAK ≠ menu; Limit User; dropping tanpa limit. |
| Jadwal tanggal | Hari anniversary JT pertama + **clamp akhir bulan** (§12.7 C). |
| Penomoran | `{KODE}` bebas + `{PREFIX}` **digit saja** (seed `01`); kunci setelah nomor pertama. |
| Teller 4A | Lookup rekening → TUNAI/TRANSFER + keterangan + tanggal **sistem** → **saldo titipan**; Reversal tanggal sistem. |
| Auto debet / denda | Langkah **di dalam EOD** (tanpa manual/jam); snapshot urutan P/B/D + thresh + 3 mode; JTO denda 0; **accrue akumulasi** (bukan timpa); snapshot angsuran post-EOD (preview backdate); §5.8 B / §12.10 / §13.2. |
| Tanggal sistem | EOD manual; multi-close; gagal = tanggal tetap; hari libur menyusul. |
| Stack / UI | Satu pusat; monorepo; session cookie; Ant Design; MotoKredit; §7. |
| Phase | 1→2→3→4A→4B (auto debet+denda+EOD minimal)→5→6; EOD penuh/hari libur kemudian. |

### 14.2 Utang ringan (non-blocker)

| No | Temuan | Saran |
|----|--------|-------|
| 1 | Pixel panel 3-tombol di login tukang otor | Diperjelas kemudian (§0 no.11i) |
| 2 | UI proses EOD + master hari libur + langkah EOD non–auto-debet | Sesi EOD berikutnya |
| 3 | Jurnal `AUTO_DEBIT` / pembukuan penuh | Phase 6 |
| 4 | Hard-validasi field | Fase setelah UI |
| 5 | WebSocket vs polling popup | Pilih saat coding Phase 3 |
| 6 | Self-authorize diizinkan | Maker–checker = DITUNDA |

### 14.3 Happy-path yang harus jalan (smoke ujung-ke-ujung)

```
SA login → Setting Penomoran + Master Parameter → Pengaturan Auto Debet
→ buat user + menu + HAK + Limit User
→ [Phase 2] nasabah
→ [Phase 3] kredit → Dropping → Setuju
   → ACTIVE + no. kontrak + rekening + jadwal + snapshot auto debet
→ [Phase 4A] Teller setoran → saldo titipan naik; reversal OK
→ [Phase 4B] EOD tutup tanggal D
   → auto debet (snapshot P/B/D) → accrue denda (+delta) → snapshot angsuran → tanggal sistem D+1
```

### 14.4 Rekomendasi untuk agent berikutnya

1. Sumber kebenaran: **dokumen ini (v0.21)** + overview sync.  
2. **Jangan code** sampai user minta scaffold Phase 1 eksplisit.  
3. Phase 1–4A tetap seperti sebelumnya; Phase 4B ikut §5.8 B / §12.10 / §13.2.  
4. Jangan bangun KPI home / fitur Laporan / GPS / hard-validasi.  
5. Jangan buat file MD menu terpisah.  
6. Sesi berikutnya (bila diminta): EOD penuh + hari libur — **bukan** mengunci ulang aturan auto debet tanpa diskusi.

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
| 0.13 | 2026-09-23 | **Jadwal tanggal + catatan alokasi:** §12.7 C = hari anniversary + **clamp / pukul mundur ke akhir bulan**; alokasi bayar **pokok → bunga → denda** (kemudian diganti snapshot v0.20); sync overview |
| 0.14 | 2026-09-23 | **Teller setoran→saldo:** Phase **4A**; auto debet/EOD note; sync overview |
| 0.15 | 2026-09-23 | **Otorisasi v2 + limit + overlimit**; sync overview |
| 0.16 | 2026-09-23 | **Reversal setoran terkunci** Phase 4A; sync overview |
| 0.17 | 2026-09-23 | **Penomoran + rekening kredit**; sync overview |
| 0.18 | 2026-09-23 | **Form setoran teller** TUNAI/TRANSFER + keterangan; sync overview |
| 0.19 | 2026-09-24 | **Prefix rekening kredit = digit saja**; sync overview |
| 0.20 | 2026-09-24 | **Auto debet + denda + EOD minimal:** auto debet = langkah EOD (tanpa manual/jam); **saldo titipan**; Master→Parameter→Pengaturan Auto Debet (urutan P/B/D, thresh, 3 mode) + **snapshot** saat Setuju; denda JTO=0 lalu accrue; recalc timpa *(dikoreksi v0.21)*; tanggal sistem + EOD manual multi-close; hari libur menyusul; unlock hardcode P→B→D; §0/§5.8 B/§7/§8/§12.8–12.10/§13.2–13.3/§14 + overview |
| 0.21 | 2026-09-24 | **Koreksi denda + snapshot angsuran:** rumus denda = **akumulasi** `denda += round(dasar × thresh/100)` (bukan timpa `× hari_telat`); dasar setelah auto debet; contoh Mode `SISA_PB`; langkah EOD + **snapshot angsuran post-EOD** (`installment_eod_snapshots`) untuk **preview backdate**; §0 no.28 / §5.8 B2 / §6 / §8 / §13.2–13.3 / §14 + overview |