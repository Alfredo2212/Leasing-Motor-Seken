# Blueprint MVP — Xentrix CORE

> **Status:** Draft **v0.49** — sumber kebenaran **Xentrix CORE** (**fokus MVP, bisa jalan dulu**)  
> **Tanggal:** 20 November 2026 (Persediaan spek terkunci v0.1; pointer Cabang **v0.23** + EDGE **v0.19** Kehadiran sync / Laporan Collector; domain kredit inti dari v0.28)  
> **Kedalaman:** Blueprint ringkas + katalog field + **IA/menu (tersegmentasi di dokumen ini)** + rumus flat/denda + JTO/libur/kolek + pelunasan + **COA / neraca** + **Master Teller / Master Kredit mapping** + **PPKA (pencadangan)** + **amortisasi biaya kredit** + sanity check handoff + **catatan keluarga produk / lisensi**  
> **Referensi:** PDF *Usulan Rancangan Aplikasi Kredit* (referensi saja; dokumen ini yang mengikat)  
> **Bentuk dokumen:** **satu file `.md` ini** (segment jelas) — jangan pecah menu ke file MD baru kecuali nanti disepakati  
> **Nama produk UI:** **Xentrix CORE** (tab/browser kantor). Branding perusahaan buyer tetap dari Pengaturan Sistem.  
> **Platform:** **Web** (React responsive). Bukan native mobile app. Akses lewat browser di HP boleh; native app = nanti, di luar MVP.  
> **Companion modul:** `BLUEPRINT-EDGE-XENTRIX.md` (Xentrix EDGE) · `BLUEPRINT-CABANG-XENTRIX.md` (seat cabang) · `BLUEPRINT-HQ-XENTRIX.md` (Xentrix HQ) · `BLUEPRINT-PERSEDIAAN-XENTRIX.md` (Persediaan — spek terkunci v0.1)  
> **Playbook coding:** `PLAYBOOK-IMPLEMENTASI-XENTRIX.md` (urutan phase; conflict → Cabang/runtime; Flyway **V106+** only)  
> **Nama file lama:** `BLUEPRINT-SISTEM-KREDIT.md` (diganti → dokumen ini).

---

## 0. Keputusan yang sudah dikunci

> **Naming hak/master (conflict → ikuti Cabang/runtime):** menu mapping = **`MASTER_TRANSAKSI`**; hak overlimit transaksi = **`OTOR_TRANSAKSI`**. Teks **Master Teller** / `MASTER_TELLER` / `OTOR_TELLER` di dokumen ini = **historis** — Cabang §2 no.24 / §14 + Playbook §0.2. **Collection** permukaan hidup = Laporan Angsuran (`/pelaporan/angsuran`; redirect `/collection/*`) — Cabang §19.9.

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
| 11 | Otorisasi | **Ada di MVP**. Jenis aktif: **`DROPPING_KREDIT`**, **`OTOR_TELLER`** (overlimit setoran), **`OTOR_REVERSAL`** (overlimit reversal), **`OTOR_PELUNASAN_DIPERCEPAT`** (pelunasan dipercepat — **selalu** wajib otor, tanpa limit). Wajib **snapshot/histori**. Alur bersama: window pilih tukang otor (kompak) + **Minta Otorisasi** dan/atau **otor langsung di meja** + popup/Inbox di sisi assignee. Katalog → **§5.6 + §12.6 + §12.8**. **Naming runtime/Cabang:** hak overlimit transaksi = **`OTOR_TRANSAKSI`** — teks `OTOR_TELLER` di sini = historis (Cabang §14 + Playbook §0.2) |
| 11a | Otorisasi — tiga putusan | Di **login tukang otor** (popup/Inbox): selalu **3 tombol** — **Setuju** / **Tolak** / **Revisi**. Setiap aksi putusan minta **password login** tukang otor. **Setuju** → keterangan **opsional**. **Tolak** & **Revisi** → keterangan **wajib**. Di window pengaju (teller/dropping): untuk otor segera hanya tombol **Setuju** (+ password assignee); Tolak/Revisi **tidak** di window itu |
| 11b | Otorisasi — efek putusan (umum) | **Setuju** / **Tolak** = **terminal** untuk request itu (setoran: posting selesai atau batal finish; dropping Tolak → kredit `DITOLAK` terkunci). **Revisi** = form pengaju **tetap terbuka** (data lama); tampil **Keterangan Otorisasi** terakhir saja; boleh edit & ajukan ulang. Tutup window otor setelah Setuju/Tolak → window input posting/drop **ikut tutup**. Tutup setelah Revisi → window input **tetap buka** |
| 11c | Otorisasi — window pilih tukang otor | Layout kompak (jangan terlalu besar) agar bisa **disejajarkan kiri–kanan** dengan window input posting / drop kredit (cek ulang data saat otor di meja). Isi: **Dropdown** assignee → tombol **Minta Otorisasi** → blok **Otorisasi langsung** (password + **Setuju**) → **Status** (Disetujui/Ditolak/Revisi) → **Keterangan** (baca). Boleh hanya otor langsung, hanya minta remote, atau keduanya |
| 11d | Otorisasi — Minta Otorisasi vs langsung | **Minta Otorisasi** = pilih nama + tekan kirim → buat request `MENUNGGU` → popup Dashboard assignee. **Otor langsung** = pilih assignee di dropdown + isi **password login** assignee + **Setuju** → disetujui di meja; keterangan **kosong**; popup assignee (jika ada) **hilang**. Race: putusan **assignee menang** → window pengaju tampil status, tombol Setuju **diblok**; window pengaju **tidak** auto-tutup |
| 11e | Otorisasi — kandidat dropdown | **Dropping / pelunasan dipercepat:** user aktif ber-**HAK** `DROPPING_KREDIT` / `OTOR_PELUNASAN_DIPERCEPAT` (tanpa cek limit). **Setoran / reversal overlimit:** HAK `OTOR_TELLER` / `OTOR_REVERSAL` **dan** limit jenis terkait ≥ nominal. Limit kurang → **tidak muncul**. Nol kandidat → dropdown kosong. Online = putih; offline = merah (tetap bisa dipilih). Self-authorize **boleh** jika lolos filter (overlimit praktis jarang/mustahil karena limit pengaju kurang) |
| 11f | Otorisasi — cabut / edit sebelum putusan | Pengaju tutup window otor **sebelum** putusan → request & popup assignee **hilang**; form input tetap buka → edit → pilih otor lagi. **Bukan** ganti assignee sambil request hidup. Setelah Revisi / cabut: tombol Minta Otorisasi & Setuju langsung **aktif lagi** setelah data diubah (filter HAK/limit diulang) |
| 11g | Otorisasi — menu vs hak vs limit | **Menu** (navigasi), **HAK OTORISASI** (boleh jadi tukang otor per jenis), **Setting Limit User** (limit teller + limit reversal) = **tiga sumbu terpisah**. Menu **`TELLER_SETORAN`** / **`TELLER_REVERSAL`** / **`TELLER_PELUNASAN_DIPERCEPAT`** = boleh input masing-masing (bisa diaktifkan terpisah). Limit = gate nominal / filter kandidat otor. Dropping & **pelunasan dipercepat tidak** memakai limit |
| 11h | Otorisasi — cabut hak & assignee nonaktif | SA **tidak boleh** cabut HAK jenis X dari user jika masih ada `MENUNGGU` ditunjuk ke user itu. Assignee nonaktif: request boleh gantung; pengaju cabut (tutup window) / ajukan ulang dengan assignee lain. Tidak ada otor otomatis |
| 11i | Otorisasi — detail di sisi tukang otor | Pixel/layout lengkap 3-tombol **akan diperjelas lagi**. Yang sudah pasti: **semua detail input** (setoran / reversal teller **atau** data drop kredit) harus **jelas terbaca** agar otor bisa cek ulang sebelum putusan |
| 11j | Otorisasi — Keterangan Otorisasi (UI draft) | Format tampil (hanya **putusan terakhir**): `Keterangan Otorisasi : {Nama} {Aksi} {teks}` — contoh: `Alfredo Revisi Tidak menggunakan sepatu`. Setelah setoran Setuju: “Disetujui oleh…” + keterangan di **detail histori setoran** saja |
| 12 | Akses | **Menu-based** (tanpa RBAC) + **HAK OTORISASI** (`DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT`) + **Setting Limit User** (limit teller, limit reversal; SA juga diisi). SA punya semua menu + semua hak; **tidak boleh** nonaktif/hapus. **Coding:** pakai **`OTOR_TRANSAKSI`** (bukan `OTOR_TELLER`) — Cabang §14 + Playbook §0.2 |
| 13 | Collection | **Ada di MVP** — layar kerja **JTO / Kolek** saja (bukan laporan PDF). **Tanpa PTP** — bayar langsung di Teller. Engine hari tunggak + kolek = **Phase 4B**; layar Collection = **Phase 5**. Peringatan nasabah bermasalah = **nanti**. **Permukaan runtime/Cabang:** = Laporan Angsuran `/pelaporan/angsuran` (redirect `/collection/*`) — Cabang §19.9 |
| 14 | Accounting | **Arah MVP ada** (COA / jurnal / GL) — **tanpa laporan keuangan / generate PDF** untuk sekarang. **COA master** = §0 no.50 + **§5.10 / §12.13**. **Mapping Dr/Cr** = **Master Teller** (§0 no.51 / §12.14) + **Master Kredit** (§0 no.52 / §12.15). **Jurnal otomatis** dari mapping + nominal transaksi (§0 no.51b) |
| 15 | Menu Laporan & home dashboard angka | **Fitur** laporan + **KPI/angka di home** = **ditunda** (termasuk PDF laporan). **Slot sidebar** Laporan / Notifikasi / Log Aktivitas / Bantuan **boleh tampil** ala mockup sebagai **“Segera hadir”** (bukan fitur jalan) |
| 16 | Audit Trail (modul) | **Paling akhir** — ditunda. Snapshot otorisasi **tetap ada**. Slot menu Log Aktivitas = Segera hadir dulu |
| 17 | Integrasi eksternal | **Tidak di MVP:** OCR, Dukcapil, credit bureau/SLIK, WhatsApp API, payment gateway, Bank API, native mobile, **GPS / geolocation** (foto agunan = upload biasa tanpa metadata lokasi) |
| 18 | Jenis nasabah MVP | **Perorangan saja**. Badan Usaha = **di luar MVP** |
| 19 | Form nasabah | Wizard gaya origination **Step 1–4** (lihat §12). Potongan field MVP vs ditunda sudah disepakati |
| 20 | Form kredit | **Input kontrak kendaraan** pasca-putusan (bukan aplikasi bank umum). Bunga **selalu flat**, tidak bisa diganti. Fasilitas kredit umum (Multiguna/Modal Kerja/Investasi) **tidak dipakai** |
| 21 | Master wilayah | **Menyusul**. MVP: alamat bertingkat sebagai input (teks / dropdown sederhana), belum master BPS penuh |
| 22 | Nomor kontrak | **Multi-cabang (Cabang §5; runtime PHASE 11):** pola **`XXXX/{KODE}/{KODE_CABANG}/YYYY`** (contoh pusat `0001/KRD/001/2026`). `{KODE_CABANG}` = home pengaju Dropping saat Setuju (`001` pusat). `{KODE}` = kode tengah dari **SA → Pengaturan Penomoran** (seed `KRD`); `YYYY` = tahun kalender server saat Setuju. Digenerate **hanya** saat **Setuju**. Kredit **`DITOLAK`** tidak mendapat nomor kontrak. **Kunci edit `{KODE}`:** setelah ≥1 nomor kontrak ter-generate. Histori lama di-backfill sisip `001` (PHASE 11.2). Detail → `BLUEPRINT-CABANG-XENTRIX.md` §5 |
| 22a | Rekening kredit | **Multi-cabang (Cabang §5; runtime PHASE 11):** pola **`{KODE_CABANG}{PREFIX}{YYYYY}`** (contoh `0010100001`). `{KODE_CABANG}` = home pengaju; `{PREFIX}` dari Penomoran (**boleh kosong**, **sama semua cabang**); `{YYYYY}` = sequence 5 digit **global**. Digenerate bersamaan nomor kontrak saat **Setuju**. **1 kredit : 1 rekening kredit**. Kredit `DITOLAK` **tidak** mendapat rekening. **Kunci edit `{PREFIX}`:** setelah ≥1 rekening ter-generate. Histori lama prepend `001` (PHASE 11.2). Detail → `BLUEPRINT-CABANG-XENTRIX.md` §5 |
| 22b | Pengaturan Penomoran (SA) | Menu **Setting → Penomoran** (`SETTING_PENOMORAN`). SA mengatur: (1) **kode tengah** nomor kontrak; (2) **prefix** rekening kredit (**boleh kosong**). **Kode cabang bukan di sini** — dari home pengaju / Master Cabang. Sequence `XXXX` / `YYYYY` sistem (global lintas cabang). Preview menampilkan slot `{KODE_CABANG}` (contoh `001`). Field terkunci menampilkan alasan (sudah ada nomor terpakai) |
| 23 | Alamat nasabah | Tetap **2 step** (Step 1 ringkas + Step 2 lengkap); field hierarki kota/kabupaten/kecamatan/kelurahan sesuai §12.1 |
| 24 | Checklist pra-dropping | Sesuai usulan §12.2 D (3 checkbox operasional). Dipakai sebagai gate UX **Ajukan Dropping** bila diaktifkan; **simpan draft** selalu longgar. **Validasi field keras = menyusul** setelah UI selesai (§0 no.35) |
| 25 | Urutan kerja input | **Wajib di awal:** **Nasabah** → **Kredit** (saat input kredit: **pilih nasabah mana**). Lalu **Dropping/otorisasi**. **Agunan boleh nanti** (sebelum atau sesudah drop), tapi saat input: **pilih kredit mana**. Overview kredit menampilkan nasabah + daftar agunan |
| 26 | Field / relasi agunan | Katalog **§12.3**. **Bukan** syarat dropping. Kardinalitas: **1 kredit : banyak agunan** (setiap agunan milik tepat satu kredit — **bukan** N:N). Agunan tidak boleh tanpa kredit |
| 27 | Rumus flat | Lihat **§13**. Pokok = plafon/tenor; bunga/bulan = plafon × (% p.a.) / 12 |
| 28 | Denda | **% per hari** (`thresh_denda`, seed **0,5%**) dari **dasar** sesuai **mode denda** (3 opsi SA); tiap EOD **akumulasi** (tambah delta): `denda += n × round(dasar × thresh/100)` — **bukan** timpa. `n` biasanya **1**; saat **pour** mode wadah libur `n = 1 + hari_tunggak_libur`. Dasar **setelah** auto debet. Hari JTO (`hari_tunggak = 0`): denda **0** (auto debet boleh). Stop generate sesuai mode; sisa denda tetap bisa dipotong. Snapshot **`%` + mode** di rekening saat Setuju (**bukan** urutan P/B/D). Snapshot angsuran post-EOD. Lihat **§13.2–13.3 + §5.8 B** |
| 29 | LTV (Loan-to-Value) | Hitung bila ada agunan ter-link: `Plafon / Σ Nilai Taksasi agunan × 100%` (arah). **Peringatan** jika > 90% — **bukan** hard-block. Tanpa agunan → LTV kosong/tidak dihitung. Hard-validasi menyusul |
| 30 | Status setelah Setuju / Tolak | **Setuju** → status kredit **`ACTIVE`** (label UI: **Setuju** / **Aktif** operasional). **Tolak** → status kredit **`DITOLAK`** (label UI: **Tolak**) — terminal untuk kredit itu. **Tidak** memakai `DROPPED` / `DISBURSED`. “Pencairan/dropping” = momen Setuju + event accounting Phase 6 |
| 31 | Preview jadwal di form Kredit | **MVP:** preview hitung flat (pokok/bunga/total + tanggal dari JT pertama) — **read-only, tidak persist**. Baris `installment_schedules` nyata hanya saat **Setuju** |
| 31a | Tanggal jatuh tempo jadwal | **Hari anniversary** dari Tanggal Mulai / JT pertama + **clamp ke akhir bulan** (bukan pukul maju). Hari acuan tetap dari tanggal mulai; jika hari itu tidak ada di bulan target → **hari terakhir bulan itu**. Contoh & algoritma → **§12.7 C** |
| 31b | Alokasi ke jadwal (auto debet) | Bukan saat setor teller. Auto debet = **satu langkah di dalam EOD**. Sumber = **saldo titipan**. Prioritas baris: **OVERDUE → DUE**. **Jangan** potong `BEFOREDUE`. Urutan komponen P/B/D = **master kolek global** menurut **KOL kontrak saat ini** (bukan snapshot Setuju; ubah master → EOD berikutnya langsung memakai). Saldo kurang → `PARTIAL`. Katalog → **§5.8 B + §12.12** |
| 32 | Pembulatan Rupiah | **Half-up ke Rupiah terdekat** untuk pokok, bunga, angsuran, denda. Selisih sisa tenor diluruskan di **baris terakhir** (pokok). Lihat **§13.4** |
| 33 | Admin / provisi | Field form tetap ada; **tidak mengubah** rumus angsuran flat §13 (biaya terpisah dari angsuran) |
| 34 | Accounting `LOAN_DISBURSED` | Arah **Phase 6** saja. Phase 3/4: opsional stub/catatan event — **jangan** bangun GL penuh |
| 35 | Validasi field (wajib/opsional) | **Untuk sekarang: jangan hard-wajibkan field** di form (nasabah / kredit / agunan / dll.). Fokus UI & alur dulu; **aturan validasi wajib** = fase setelah UI selesai |
| 36 | Cabang / organisasi | MVP runtime sekarang = **satu pusat (`001`)**. Multi-cabang = fitur CORE berlisensi `BRANCH-…` (sekali pakai; nonaktif ≠ refund). Domain terkunci Cabang **v0.23**: Lisensi BRANCH **murni redeem**; **Master Operasional → Cabang**; **COA satu pohon** + tag `kode_cabang`; RAK; **§13.1–§13.12**; **§16 CIF**; **§17 Master Laporan** (+ **`LAPORAN_COLLECTOR`** TERBATAS); **§18 filter UI mode `000`**; **§19.0–§19.12 pixel** (COA + Inv/BDD/ABA + batch laporan/list + Kehadiran CORE + **Collector**); sync Kehadiran Edge → EDGE **§2.14**. Manual Debet **wipe**. Coding **setelah** EDGE. Detail → `BLUEPRINT-CABANG-XENTRIX.md`. Bukan SKU “Xentrix BRANCH” |
| 36a | Persediaan (Pembukuan) | **Spek terkunci v0.1** — belum coding. Menu **Pembukuan → Persediaan** (`PEMBUKUAN_PERSEDIAAN`): tab **Kendaraan** / **Lainnya**; create langsung + Dr/Cr (tanpa limit/otor); pengkinian & convert wajib hak **`OTOR_PERSEDIAAN`**; COA set di create saja (pengkinian harga Δ ke leaf sama, **tanpa** pilih COA ulang); Kendaraan → Agunan **one-way** (wajib kontrak + nilai taksasi + Dr keluar user); laporan `LAPORAN_PERSEDIAAN` + ML TERBATAS `PERSEDIAAN`. Track mirip Inventaris; beda = tanpa Pair2/amor, boleh edit, hak khusus, convert Agunan. Detail → `BLUEPRINT-PERSEDIAAN-XENTRIX.md` |
| 37 | Foto agunan | Upload gambar biasa (jenis/slot bebas — admin yang input). **Tanpa GPS**. Jumlah/slot wajib = menyusul bersama paket validasi (§0 no.35) |
| 38 | Brand & shell UI | Nama produk default **Xentrix CORE**. Login + shell mengikuti **mockup** (Ant Design). Setelah login: **Dashboard notebook kosong** (welcome banner saja; **tanpa** KPI/chart/tabel). Pengaturan “menu awal favorit” = menyusul. Nama perusahaan buyer = Pengaturan Sistem |
| 39 | Seed SA (dev) | Username **`admin`** / password **`Admin@123`** (ganti di production). SA = semua menu assignable; tidak bisa nonaktif/hapus |
| 40 | IA / struktur menu | Sidebar **mengikuti mockup** (§7). Mapping label mockup → modul bisnis **terkunci di §7** (satu dokumen, tersegmentasi — **bukan** MD menu terpisah) |
| 41 | Kardinalitas inti | **1 nasabah : banyak kredit**. **1 kredit : banyak agunan**. **1 kredit : 1 rekening kredit** (setiap rekening milik tepat satu kredit). (Setiap kredit wajib tepat satu nasabah; setiap agunan wajib tepat satu kredit.) |
| 42 | Teller MVP (Phase 4A) | Setoran **TUNAI** atau **TRANSFER** (pilihan teller) + lihat **saldo titipan** + **reversal setoran** + **pelunasan dipercepat** (submenu terpisah). Grup **Teller** di sidebar: submenu **Setoran** + **Reversal** + **Pelunasan Dipercepat** (`menu_code` terpisah). Mapping COA bank/kas nyata = sesi pembukuan. Auto debet = langkah EOD (Phase **4B** + pembukuan). Katalog → **§5.8 + §12.8** |
| 42a | Saldo titipan | **Per kontrak kredit** (`loan_contract` = 1 rekening kredit), bukan per data nasabah. **Nama UI/dokumen:** **saldo titipan** (bukan “saldo nasabah” / “saldo kontrak”). Setoran naikkan saldo titipan rekening yang dipilih |
| 42b | Alur setoran | Lookup **nomor rekening kredit** → tampil ringkas nasabah/kontrak → isi **nominal** + **metode pembayaran** (`TUNAI` \| `TRANSFER`, **wajib**) + **keterangan** (**wajib**) + **tanggal setor** = **auto tanggal sistem** (read-only; = tanggal bisnis, bukan kalender server mentah — lihat §0 no.43). Jika **tidak overlimit** → POST langsung (saldo titipan naik). Jika **overlimit** (atau limit kosong) → window otor (§0 no.11c–11d); saldo naik **saat Setuju**. Validasi keras / slip print = **nanti**. **Reversal** juga mengacu setoran pada **rekening kredit** yang sama |
| 42c | Overlimit & limit user | **Setting Limit User** (SA): per user isi **limit teller** + **limit reversal** (SA juga diisi). Limit **kosong** + punya menu terkait → boleh input, **semua wajib otor**. Nominal ≤ limit → POST/reverse tanpa otor. Nominal > limit → wajib otor. Kandidat: HAK `OTOR_TELLER`/`OTOR_REVERSAL` + limit jenis ≥ nominal |
| 42d | Reversal setoran | **Hanya** batalkan setoran `POSTED`. List = setoran **milik user login**, `tanggal_setor` = **tanggal sistem** hari ini, belum pernah `REVERSED`. Reverse **penuh** saja; **alasan wajib**. Dalam `limit_reversal` → langsung; overlimit/limit kosong → window otor (`OTOR_REVERSAL`) — pola Setuju/Tolak/Revisi sama overlimit. Satu setoran **sekali** reverse. Saldo titipan boleh **negatif**. Tidak diblok meski dana sudah terpakai auto debet. Katalog → **§5.8 C + §12.8 E** |
| 42e | COA teller | Mapping Debet/Kredit = **Master Teller** (**per user**). Jenis fix: **Setoran TUNAI**, **Setoran TRANSFER**, **Pelunasan** (Pokok / Bunga / Penalty / Denda — masing-masing pasangan Dr/Cr). **Reversal = mirror otomatis** (tukar Dr↔Cr) dari mapping Setoran sesuai metode asal (`TUNAI`\|`TRANSFER`) — **tanpa** baris setting terpisah. Hanya leaf. Belum lengkap → blok **"COA Belum diatur"**. Katalog → **§12.14** |
| 42f | Pelunasan dipercepat | **Terkunci rumus v0.24** — menu **Teller → Pelunasan Dipercepat** (`TELLER_PELUNASAN_DIPERCEPAT`). Mode bunga (3 opsi) + **penalty %** default di **Master → Parameter** (**global**, kontrak lama & baru ikut setting aktif). UI: lookup norek → jadwal penuh → hitung otomatis → tombol Lunaskan → **selalu** window otor (`OTOR_PELUNASAN_DIPERCEPAT`, tanpa limit). Setuju → potong titipan **langsung**, semua baris belum `PAID` → `PAID`, kontrak → `PAID_OFF` (**tanpa** tunggu EOD) + **sesuaikan/muntahkan PPKA segera** (§5.11 / §13.6). **Tidak ada** reversal pelunasan. Katalog → **§5.8 D + §12.8 F + §13.5** |
| 42g | Pelunasan — rumus ringkas | **Angsuran** = pokok + bunga (tanpa denda). **Dasar penalty** = Σ sisa angsuran terhitung (pokok+bunga per mode). **Total bayar** = `dasar + penalty + Σ denda` (`penalty = round(dasar × pct/100)`). Label UI: **penalty**. Default **1%**; di layar **boleh diubah** → auto-recalc. Mode 3: `n = max(0, tgl_sistem − tgl_jto_cutoff − 1)` (contoh 15→26 = **10**); `N = tgl_jto_berikutnya − tgl_jto_cutoff`; bunga periode = `round(bunga × n/N)`. Syarat: `saldo_titipan ≥ total`. Sisa titipan setelah lunas **tetap di rekening**. Setelah `PAID_OFF`: **tolak semua uang masuk** ke titipan; **izinkan semua uang keluar** (§0 no.42i / Cabang §13.11) |
| 42h | Manual Debet Angsuran | **WIPE (direncanakan)** — menu/API/kode `MANUAL_DEBET_ANGSURAN` **dihapus** dari produk. Potong angsuran JTO = **hanya** Auto Debet di EOD. Lunas penuh natural = closeout EOD (§0 no.43a). Early = Pelunasan dipercepat. Histori alokasi `sumber=MANUAL_DEBET` **tetap** dilabel di laporan (data lama). Coding wipe **setelah** EDGE / bersama langkah EOD 1b — **jangan bump `app.version` hanya karena spek** |
| 42i | `PAID_OFF` + titipan | Setelah kontrak `PAID_OFF`: **larang semua arus yang menaikkan** `saldo_titipan` norek itu (Setoran; PB sebagai **tujuan**; channel lain uang masuk). **Izinkan semua arus yang menurunkan** titipan (Penarikan; PB sebagai **sumber**; Biaya/Pendapatan TITIPAN yang memotong; dll.). `saldo_berjalan` = baki pokok (bukan titipan) → 0 saat closeout. Detail → Cabang §13.11; sync §5.8 B2/D |
| 43 | Tanggal sistem & EOD | Operasional memakai **tanggal sistem** (bisnis). **EOD selalu manual**. Satu proses EOD = tutup **satu** tanggal sistem; sukses → `D+1`. Gagal → tanggal tetap. Multi-close boleh (contoh Jumat tutup beruntun). **Note UI (bahas sesi EOD):** satu klik EOD di Jumat bisa **auto jalankan beruntun** Jumat–Sabtu–Minggu dengan progress **satu hari per satu hari** + rinci jelas — **belum** dikunci detail UI. Aturan **hari libur + hari tunggak + mode JTO** = **§5.8 B / §12.11** (Phase 4B). Auto debet = langkah di dalam EOD |
| 43a | EOD — closeout lunas alami | Setelah auto debet: jika **semua** baris jadwal `PAID` → `PAID_OFF` + `saldo_berjalan=0` + muntah PPKA + Pair 2 sisa amor (**tanpa** penalty). **Titipan boleh sisa**. Urutan: `(1) auto debet` → **`(1b) closeout`** → `(2) amortisasi…`. Menggantikan peran closeout yang tadinya hanya di Manual Debet. Cabang: tag closeout = cabang kontrak; gate tag + neraca per cabang/konsolidasi → Cabang **§13.11–§13.12** |
| 43b | EOD — tag cabang + gate neraca | Coding Cabang: tiap jurnal EOD/loan bertag **cabang kontrak**; Inv/BDD bertag **home pengaju**. Pra-pipeline: RAK/COA lalu **Gate A** (ada baris jurnal tanpa tag di mana pun → gagal; pesan N + earliest `business_date`). Pasca-pipeline: **Gate B** neraca per cabang + **Gate C** konsolidasi (+ eliminasi RAK). Trx **tidak** diblok hanya karena tag kosong. SOD 1 Jan pour L/R **per tag**. Detail → Cabang §13.12. **Jangan** bump `app.version` hanya karena spek |
| 44 | Pengaturan Auto Debet (SA) | Menu **Master → Parameter → Pengaturan Auto Debet**. Global untuk kontrak **baru**: (1) `% thresh_denda`, (2) mode denda (3 opsi). **Urutan P/B/D pindah ke master kolek** (§0 no.47) — **bukan** lagi di sini. Saat **Setuju**: **freeze/snapshot** hanya `%` + mode ke rekening/kontrak. Ubah thresh/mode Master **tidak** mengubah kontrak lama. Katalog → **§12.10** |
| 45 | Pengaturan JTO (SA) | Menu **Master → Parameter → Pengaturan JTO**. **Global** (nasabah lama & baru ikut setting aktif). Dua mode saling eksklusif: **`HITUNG_LIBUR_NORMAL`** vs **`WADAH_TUNGGAK_LIBUR`**. Ganti mode **diblok** jika masih ada baris `hari_tunggak_libur > 0` (pesan §12.11). Katalog → **§12.11** |
| 46 | Master hari libur (SA) | Tiga lapisan: (1) **libur fix** mingguan (mis. Sabtu+Minggu / Sabtu saja / Jumat+Sabtu+Minggu); (2) **libur tambahan** per tanggal kalender; (3) **hari masuk override** (tanggal yang biasanya libur fix jadi hari kerja). Dipakai untuk mode JTO + accrue. Katalog → **§12.11** |
| 47 | Kolektibilitas (KOL 1–5) | Master **global** (lama & baru). **5 baris tetap** (tidak bisa hapus). Band hari tunggak **MECE** menutup `0…∞`; simpan ditolak jika ada gap/overlap. Per KOL: batas hari + **PPKA %** + **urutan pemotongan P/B/D**. **KOL kontrak** = dari **MAX `hari_tunggak`** antar baris angsuran (bukan dari `hari_tunggak_libur`). Urutan potong auto debet = KOL kontrak **saat langkah auto debet** (langsung ikut master). **% PPKA** dipakai engine §5.11 / §13.6 (**terkunci v0.27**). Katalog → **§12.12** |
| 48 | Hari tunggak | Field per baris: **`hari_tunggak`** (real) + **`hari_tunggak_libur`** (wadah). Bukan lagi nama `hari_telat`. +1 setelah EOD (aturan mode/libur §5.8 B5). Status waktu backend: **`BEFOREDUE` \| `DUE` \| `OVERDUE`** (+ `PARTIAL` \| `PAID` pelunasan) — **tidak** wajib di UI Collection. Lihat **§5.8 B5 + §13.2** |
| 49 | Histori Pengaturan | **Note saja** — banyak setting; sebagian kelak per-nasabah vs global. Modul histori pengaturan = **bahas terakhir**. Master kolek & Pengaturan JTO saat ini = **global langsung** |
| 50 | COA — struktur & seed | Kode **6 digit**. **5 root terkunci** (kode + nama): `100000 ASET`, `200000 KEWAJIBAN`, `300000 MODAL`, `400000 PENDAPATAN`, `500000 BEBAN`. Seed **hanya** 5 root; L2–L5 dibuat user di **Master → Chart of Account**. Hierarki **selalu 5 level**; buat **berurutan** (tidak loncat). **Hanya level 5 (leaf, `…01`–`…99`)** postable & boleh dipilih di Master Teller / Master Kredit. Katalog → **§5.10 + §12.13** |
| 50a | COA — hapus & edit | COA yang **sudah pernah terpakai** (jurnal **atau** mapping Master) → **tidak bisa hapus** dan **tidak ada nonaktif** (permanen). Belum terpakai → **boleh hapus**. Setelah create: **kode** tidak bisa diubah; **nama + keterangan** boleh diedit kapan saja (termasuk setelah terpakai) |
| 50b | COA — amortisasi | Di **parent** (bukan leaf): checkbox **Amortisasi**. Jika dicentang → **semua anak** mewarisi flag. **Tidak** ada checkbox amortisasi di Master Kredit — mode amor biaya = **ditentukan COA** yang dipilih. Flow hitung biaya → **§0 no.54 / §5.12 / §12.15 H / §13.7** (`TERKUNCI` v0.28) |
| 50c | COA — Dr/Cr & mapping | **Tidak** ada aturan “root 1 selalu Debet / 2–4 Kredit / 5 Debet” di jurnal. Sisi Debet/Kredit = **Master mapping** (Master Teller, Master Kredit, …). Contoh dropping: sumber dana (leaf Aset, mis. kas khasanah) **Kredit**; lawan **kredit yang diberikan** (leaf Aset piutang) **Debet** — pasangan dipilih di Master Kredit |
| 50d | COA — pengakuan bunga & biaya | Bunga yang terbayar → **Pendapatan** (leaf di bawah `400000`) via mapping pelunasan / auto debet. **Tidak** ada bunga ditangguhkan di MVP. **Biaya kredit** (provisi/admin/… dinamis) = pasangan Dr/Cr di **Master Kredit** (§0 no.52) — bukan seed leaf wajib |
| 50e | Neraca EOD “klop” | Syarat lulus arah: **`Σ Aset = Σ Kewajiban + Σ Modal`** (Modal mencakup efek laba berjalan dari pendapatan−beban sesuai aturan closing yang dipakai layar neraca). Detail layar cek neraca di EOD = Phase 6 / sesi EOD. Leaf PPKA **tidak** di-seed — user buat di Master COA lalu mapping di **Master Kredit** (§0 no.52e); jurnal PPKA memengaruhi Aset (contra) + P/L |
| 50f | COA — hak & menu | CRUD struktur COA **hanya** lewat menu **Master → Chart of Account** (`MASTER_COA`). Bukan di Setting User. Pembukuan → COA (mockup lama) = **alias lihat** / redirect ke Master, atau diganti fokus Jurnal/GL di Phase 6 |
| 50g | Master mapping | **Master Teller** (`MASTER_TELLER`) + **Master Kredit** (`MASTER_KREDIT`) — mapping biaya v0.26 + **PPKA 3 leaf v0.27** + **amortisasi biaya v0.28**. Katalog → **§12.14 / §12.15**. **Naming runtime/Cabang:** menu = **`MASTER_TRANSAKSI`** — teks Master Teller / `MASTER_TELLER` di CORE = **usang** (historis); conflict → Cabang §2 no.24 + Playbook §0.2 |
| 51 | Master Teller — ruang lingkup | Menu **Master → Master Teller**. **Per user:** pilih user dulu → set pasangan **COA Debet + COA Kredit** (leaf saja) per jenis transaksi. UI = **satu tabel kompak** (§12.14 C). Tidak ada seed leaf; user bentuk COA di `MASTER_COA` lalu pilih di sini |
| 51a | Master Teller — baris mapping | **Wajib terisi (fix):** (1) Setoran Tunai Dr+Cr · (2) Setoran Transfer Dr+Cr · (3–6) Pelunasan Dipercepat: **Pokok**, **Bunga**, **Penalty**, **Denda** — masing-masing Dr+Cr. **Reversal:** bukan baris setting — **mirror** mapping Setoran (metode sama dengan setoran yang di-reverse) |
| 51b | Auto jurnal (umum) | **Ya — otomatis.** Saat transaksi sukses (setoran POST / reversal / pelunasan Setuju / biaya drop, …): sistem baca mapping Master → buat jurnal **Dr = nominal, Cr = nominal** pada leaf yang dipilih. Operator **tidak** isi jurnal manual. Nominal = dari input/hitung transaksi. Sisi Dr/Cr **bebas** (siapa pilih leaf mana = kebijakan user) |
| 51c | Gate COA belum diatur | Jika mapping yang dibutuhkan **kosong / tidak lengkap** untuk user (teller), jenis biaya (kredit), atau **3 leaf PPKA** → **blok** transaksi / EOD terkait. Pesan UI: **“COA Belum diatur”** (boleh tambah konteks singkat) |
| 51d | Saldo titipan vs COA | Operasional: nasabah hanya **saldo titipan** per norek. Semua uang nasabah “sangkut” di situ. COA **titipan** = leaf yang user pilih di sisi mapping (biasanya Kredit setoran / Debet reversal) — **bukan** akun terpisah per nasabah |
| 51e | Siapa boleh ubah Master Teller | User ber-menu `MASTER_TELLER` (arah: SA). Mengubah mapping user lain **boleh**. Mapping yang sudah pernah dipakai jurnal → COA leaf tetap “terpakai” (aturan hapus COA §0 no.50a) |
| 52 | Master Kredit — ruang lingkup | Menu **Master → Master Kredit**. **Satu set global** (bukan per user / per produk). v0.26 = jenis biaya dinamis + Dr/Cr. **v0.27** = + **blok mapping PPKA fix (3 leaf)**. **v0.28** = + **Pair 2 amortisasi** bila Pair 1 menyentuh leaf amor. **Ditunda:** sumber dana dropping (multi-pilih kas/giro/… di form); lawan “kredit yang diberikan” / hybrid aset |
| 52a | Master Kredit — jenis biaya | Daftar **bisa ditambah**: nama bebas (contoh Provisi / Administrasi / Transaksi / …) + **Pair 1: COA Debet + COA Kredit** (leaf). **Tanpa** checkbox amortisasi di baris biaya. Jika **persis satu** sisi Pair 1 = leaf `is_amortisasi` → wajib isi **Pair 2** (Dr+Cr pengakuan per step). Jika **nol** sisi amor → Pair 2 **tidak** muncul (biaya langsung diakui). Jika **keduanya** amor → **tolak simpan**. Hapus hanya jika jenis **belum pernah** dipakai. Nama boleh diedit. Katalog → **§12.15** |
| 52b | Master Kredit — jurnal biaya | Saat **Setuju dropping**: tiap jenis biaya form dengan nominal **> 0** → jurnal **Pair 1** penuh. Mapping Pair 1 (atau Pair 2 jika mode amor) kosong → **blok**: **“COA Belum diatur”**. Jika Pair 1 mengurangi **saldo titipan** rekening kredit (sisi yang mapping ke leaf titipan / Cr titipan) dan `saldo_titipan < nominal` → **blok drop** + peringatan saldo tidak cukup. Step Pair 2 **tidak** di tanggal drop — mulai JTO baris 1 (bulan depan) |
| 52c | Master Kredit — UI | Tabel global biaya (Pair 1; Pair 2 muncul kondisional) + **blok Mapping PPKA (fix)** di layar yang sama (§12.15). Kompak satu layar |
| 52d | Master Kredit — ditunda (non-fix) | (1) Pilih sumber dana dropping (kas khasanah / kas teller / giro / multi COA). (2) Mapping fix “kredit yang diberikan” / piutang vs hybrid. (3) Mapping `AUTO_DEBIT` P/B/D — Phase 6 / sesi menyusul |
| 52e | Master Kredit — mapping PPKA (Opsi A) | **Tiga dropdown leaf fix** (bukan jenis biaya dinamis): (1) **COA Aset Pencadangan PPKA** · (2) **COA Beban Pencadangan PPKA** · (3) **COA Pendapatan Pemulihan PPKA**. Ketiganya wajib sebelum drop Setuju / EOD PPKA. Engine: target naik → Dr (2) / Cr (1); target turun → Dr (1) / Cr (3). Katalog → **§12.15 G** |
| 52f | Master Kredit — mapping live | Engine amortisasi / peubahan mode **selalu baca Master Kredit terbaru** (bukan snapshot Setuju untuk COA Pair 1/2). Jika di tengah tenor jenis biaya **berhenti mode amor** sementara `sisa_belum_diamor > 0` → **akui sisa sekaligus** (satu jurnal) agar `Σ jurnal amors + sisa = nominal_awal` tepat. Pelunasan dipercepat: sisa belum diamor diakui sekaligus saat Setuju + jurnal Pair 2 |
| 53 | PPKA (pencadangan) | **Terkunci v0.27** — dibentuk saat **Setuju drop**; dihitung ulang tiap **EOD** (setelah auto debet + update KOL); jurnal **hanya jika delta ≠ 0**; pelunasan dipercepat Setuju → sesuaikan **segera**. Gate COA: **“COA Belum diatur”**. KOL 3–5 tanpa Σ taksasi → EOD gagal: **“Tidak dapat generate PPKA, harga taksasi kendaraan tidak ditemukan”**. Satu kontrak gagal → **seluruh EOD gagal**. Rumus → **§13.6**; flow → **§5.11** |
| 54 | Amortisasi biaya kredit | **Terkunci v0.28** — mode dari **flag COA** saja; Pair 1 (drop) + Pair 2 (per JTO); max **1 tingkat**; trigger = **tanggal JTO baris jadwal** di EOD (**bukan** lunas pembayaran / bakidebet); libur: jurnal tetap bertanggal JTO (multi-close Jumat tetap membentuk jurnal Sabtu); pembagi = **tenor**; half-up; step terakhir = sisa; mulai amor = JTO baris 1 (bulan depan). Rumus → **§13.7**; flow → **§5.12**; UI → **§12.15 H** |
| 55 | Keluarga produk Xentrix | **CORE** (dokumen ini, ber-trial) · **EDGE** (modul lapangan, berlisensi, tanpa trial) · **Lisensi tambah cabang** (seat di CORE) · **Xentrix HQ** (internal issue key). Satu folder deploy; boundary modul + entitlement. Aturan bisnis kredit **sama** |
| 56 | Menu Lisensi | **Pengaturan → Lisensi** tab **CORE \| EDGE \| BRANCH**. CORE juga tetap bisa di alur EOD/unlock existing. EDGE & BRANCH: tab nampak, input **disabled** sampai CORE **UNLOCKED**. Prefix `CORE-` / `EDGE-` / `BRANCH-`. **Tab BRANCH = murni redeem** (nama/aktif cabang di **Master Operasional → Cabang** — Cabang v0.4). Penerbitan & DB tracking vendor → HQ |
| 57 | Gate tanpa Lisensi EDGE | Menu/API terkait Edge di CORE **di-hide / ditolak** (daftar di blueprint EDGE §0.0). **Checklist Kredit** & **Scoring** tetap CORE (tidak di-gate EDGE) |

### Catatan ruang lingkup “laporan” & slot mockup

Untuk sekarang yang penting sistem **bisa jalan** (transaksi operasional).

- **Fitur ditunda:** generate **PDF laporan**, **KPI/angka di home**, modul **Audit Trail** penuh.  
- **Slot UI mockup** (Laporan, Notifikasi, Log Aktivitas, Bantuan): boleh ada di sidebar → isi **“Segera hadir”**.  
- **Tetap ada (fitur):** layar operasional Collection (JTO/Kolek) dan layar kerja accounting (COA/jurnal/GL) tanpa “laporan PDF”. **Tanpa PTP.**  
- **Dashboard:** shell + welcome saja (notebook kosong) — **bukan** dashboard angka.

---

## 1. Visi MVP (sempit)

Sistem web untuk **mencatat dan menjalankan** kredit yang sudah diputus di luar sistem:

1. Input **nasabah** + **data kredit/kontrak** (wajib link nasabah) → **dropping + otorisasi**  
2. Input **agunan kendaraan** (rekam data + foto) — **boleh nanti / sebelum/sesudah drop**, wajib terkait **tepat satu** kredit; **1 kredit : banyak agunan**  
3. **Otorisasi** dropping + **snapshot/histori**  
4. **Jadwal angsuran flat** → **pembayaran + alokasi** → **reversal**  
5. **Collection** — layar JTO / Kolek (bayar = Teller; tanpa PTP)  
6. **Accounting** — event → jurnal → GL (bertahap; **tanpa laporan PDF**)  

**Ditunda:** modul Audit Trail (paling akhir), **fitur** Laporan/PDF, home dashboard **angka**, multi-cabang, hard-validasi field, GPS. Slot menu mockup terkait boleh “Segera hadir”.

### Tiga mesin (versi MVP)

1. **Loan Engine** — pokok, bunga flat, angsuran, outstanding, jatuh tempo, **hari tunggak / kolek**, alokasi bayar, reversal  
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
         └──► COLLECTION — JTO / Kolek (bayar = Teller)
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
| Otorisasi | Submenu **Otorisasi** (Inbox/Outbox) + **HAK** (`DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT`) + **Limit User** + window pilih otor (kompak) + popup + **Setuju/Tolak/Revisi** + password + snapshot |
| Jadwal | Generate & lihat angsuran **flat** |
| Payment | Penerimaan (setoran), reversal, **pelunasan dipercepat** |
| Collection | Layar kerja **JTO, Kolek** (pantau tunggak; tanpa PTP) |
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
| Brand UI | **Xentrix CORE** |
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
- **Chart of Account (COA)** — pohon akun 5 level; seed 5 root; CRUD di **Master → Chart of Account** (§5.10 / §12.13)  
- **Master Teller** — mapping COA Debet/Kredit **per user** untuk setoran / pelunasan (§12.14)  
- **Master Kredit** — mapping COA Debet/Kredit **global** untuk jenis biaya kredit dinamis + Pair 2 amortisasi + PPKA (§12.15)  
- **Penomoran** — dikelola di **Setting → Penomoran** (bukan Master): kode tengah nomor kontrak + prefix rekening kredit (lihat §0 no.22–22b; katalog §12.9)

Multi-cabang = update berikutnya (§0 no.36).

**Ditunda di Master Kredit:** sumber dana dropping (multi COA) + lawan piutang/hybrid — §0 no.52d.

### 5.1a Pengaturan Penomoran (SA)

Layar **Setting → Penomoran** (`SETTING_PENOMORAN`) — hanya SA / user ber-menu ini.

| Parameter | Format hasil | Bisa diubah SA? | Kunci |
|-----------|--------------|-----------------|-------|
| Kode tengah nomor kontrak | `XXXX/{KODE}/{KODE_CABANG}/YYYY` | **Ya** — hanya `{KODE}` | Terkunci setelah ≥1 nomor kontrak pernah digenerate |
| Prefix rekening kredit | `{KODE_CABANG}{PREFIX}{YYYYY}` | **Ya** — hanya `{PREFIX}` (**digit `0–9` atau kosong**; leading zero boleh) | Terkunci setelah ≥1 rekening kredit pernah digenerate |
| Sequence `XXXX` | 4 digit per tahun (global lintas cabang) | **Tidak** (sistem) | — |
| Sequence `YYYYY` | 5 digit global (lintas cabang) | **Tidak** (sistem) | — |

Seed default (dev): kode tengah = `KRD` (tetap bebas teks); prefix rekening = `01` (boleh diganti SA sebelum nomor pertama terpakai — digit atau kosong). Preview menampilkan slot `{KODE_CABANG}` (contoh `001`).
UI: field terkunci = read-only + pesan Bahasa Indonesia, mis. “Tidak dapat diubah karena sudah ada nomor yang terpakai.” Input prefix non-digit → ditolak + pesan validasi Bahasa Indonesia.

### 5.2 User & akses berbasis menu (bukan RBAC) + hak otorisasi + limit

- Saat sistem siap pakai: ada **1 user bawaan = Security Administrator** (`admin` / `Admin@123` di dev — §0 no.39)  
- SA memiliki **semua menu assignable** aktif + **semua HAK OTORISASI** + boleh mengatur **limit** semua user (termasuk diri sendiri)  
- SA membuat user lain dan:
  - **Mengaktifkan menu** (checklist) per user — navigasi / melihat layar  
  - **Memberi HAK OTORISASI** per jenis (checklist terpisah) — siapa boleh **dipilih** sebagai tukang otor  
  - **Setting Limit User** — isi **limit teller** dan **limit reversal** per user (termasuk SA)  
- Jenis HAK MVP: `DROPPING_KREDIT` | `OTOR_TELLER` | `OTOR_REVERSAL` | `OTOR_PELUNASAN_DIPERCEPAT`  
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
| Punya menu `TELLER_PELUNASAN_DIPERCEPAT` | Boleh masuk layar pelunasan dipercepat (terpisah) |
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

### 5.6 Otorisasi (MVP) — model bersama + dropping + overlimit teller/reversal + pelunasan

Ini **bukan** modul Audit Trail; audit trail penuh = paling akhir.  
Jenis aktif: **`DROPPING_KREDIT`**, **`OTOR_TELLER`**, **`OTOR_REVERSAL`**, **`OTOR_PELUNASAN_DIPERCEPAT`**.

#### Prinsip bersama (terkunci v0.15 / v0.16 / v0.23)

1. **Window pilih tukang otor** (kompak, bisa disejajarkan kiri–kanan dengan form input) — dipakai dropping, setoran overlimit, reversal overlimit, **dan** pelunasan dipercepat.  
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

#### D. Pelunasan dipercepat (`OTOR_PELUNASAN_DIPERCEPAT`) — v0.24

**Selalu wajib otor** (tanpa gate limit — pola seperti dropping).

```
Teller → Pelunasan Dipercepat
  → lookup norek ACTIVE → tampil jadwal penuh + hitung total (mode Master + penalty)
  → tombol Lunaskan → window pilih tukang otor (selalu)
        → Setuju → potong titipan + baris → PAID + kontrak PAID_OFF
        → Tolak → finish; tidak ada perubahan
        → Revisi → form tetap; Keterangan Otorisasi; boleh ubah penalty / ajukan ulang
```

Kandidat = HAK `OTOR_PELUNASAN_DIPERCEPAT` saja (tanpa cek limit).  
Detail di sisi otor: norek, ringkas nasabah/kontrak, mode bunga aktif, % penalty, rincian dasar/penalty/denda/total, saldo titipan.  
Katalog → **§5.8 D + §12.8 F + §13.5**.

**Katalog penuh → §12.6** (dropping + window bersama). **Teller setoran/overlimit/reversal/pelunasan → §12.8.**

### 5.7 Jadwal angsuran (flat)

- Generate jadwal **saat otorisasi dropping Setuju** (satu transaksi dengan nomor kontrak + **rekening kredit** + status `ACTIVE`)  
- Sumber tanggal: field kredit **“Tanggal Mulai / Jatuh Tempo pertama”** → baris 1 = tanggal itu; baris berikutnya = +1 bulan kalender dengan **hari anniversary + clamp ke akhir bulan** (lihat §12.7 C) — **bukan** pukul maju ke bulan berikutnya  
- Setiap baris: no. angsuran, tanggal jatuh tempo, pokok, bunga, total, **denda awal = 0**, **`hari_tunggak = 0`**, **`hari_tunggak_libur = 0`**, status awal `BEFOREDUE` atau `DUE`  
- Rumus pokok/bunga/denda → **§13**; pembulatan → **§13.4**  
- Status angsuran (backend): `BEFOREDUE | DUE | OVERDUE | PARTIAL | PAID` — label waktu **tidak wajib** di UI Collection  
- **Phase 3:** generate saja (side-effect Setuju). **Lihat jadwal** = menu Jadwal. **Setoran** = Phase **4A** (Teller). **Auto debet + hari tunggak + kolek** = langkah EOD Phase **4B**  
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
- COA: mapping **Master Teller** (per user; TUNAI/TRANSFER). Gate **“COA Belum diatur”**. Katalog → **§12.8 + §12.14**.

#### B. Auto debet di dalam EOD + hari tunggak + denda + kolek + PPKA — draft **v0.22** + PPKA **v0.27** (`TERKUNCI` aturan; UI EOD multi-close menyusul)

> **Bukan** Phase 4A. **Tidak ada** auto debet manual / jadwal jam. Auto debet **hanya** berjalan sebagai **satu fungsi/langkah** saat user menjalankan proses **EOD**.
> Phase 4B mengunci: **tanggal sistem**, **auto debet**, **hari libur**, **Pengaturan JTO**, **hari tunggak / pour**, **accrue denda**, **assignment KOL**, **snapshot angsuran**.
> **PPKA** = langkah EOD setelah update KOL (**v0.27** / §5.11). **UI EOD beruntun (1 klik → multi tanggal)** = note sesi EOD — lihat §0 no.43.

##### B1. Tanggal sistem & cara EOD dijalankan

| Aturan | Isi |
|--------|-----|
| Tanggal operasional | **Tanggal sistem** (bisnis), terpisah dari kalender OS/server |
| Pemicu EOD | **Selalu manual** oleh user — **tidak** ada setting jam / cron auto |
| Satu EOD | Menutup **satu** tanggal sistem `D` |
| Sukses | Tanggal sistem menjadi `D + 1` hari kalender |
| Gagal / belum dijalankan | Tanggal sistem **tetap `D`**; user **wajib** EOD untuk `D` dulu sebelum transaksi operasional lain |
| Multi-close | Di hari kalender yang sama, user boleh EOD berulang. **Note UI (nanti):** 1 klik di Jumat bisa auto-EOD Jumat+Sabtu+Minggu dengan progress per hari |
| Hari libur | Master **§12.11** — memengaruhi **+1 hari tunggak** vs **hari tunggak libur** menurut mode JTO |
| Catch-up otomatis | **Tidak** — tidak ada lompat tanggal tanpa EOD per tanggal |

##### B2. Urutan langkah di satu EOD (tanggal `D` yang ditutup)

```
EOD tutup tanggal D:
  (0a) GATE konfigurasi — RAK lengkap + COA PPKA/mapping (Cabang §3.1 / runtime)
  (0b) GATE A tag — ada baris jurnal tanpa kode_cabang (semua tanggal)? → gagal segera
        (Cabang §13.12 / §0 no.43b); pesan: N + earliest business_date
  (1) AUTO DEBET
        — potong saldo titipan → baris eligible
        — urutan P/B/D = master kolek untuk **KOL kontrak saat ini**
          (KOL dari MAX hari_tunggak **sebelum** langkah 2; belum pour/accrue hari ini)
        — memakai denda **yang sudah ada** di baris
        — Cabang: jurnal tag **cabang kontrak**
  (1b) CLOSEOUT LUNAS ALAMI — §0 no.43a / Cabang §13.11
        — per kontrak ACTIVE: jika **semua** baris jadwal = `PAID`
            → `PAID_OFF` + `saldo_berjalan=0` + muntah PPKA + Pair 2 sisa amor
        — **tidak** syaratkan / nolkan `saldo_titipan` (sisa boleh ditarik kemudian)
        — **bukan** early payoff (tanpa penalty); early = menu Pelunasan
        — Cabang: jurnal tag **cabang kontrak**
  (2) AMORTISASI BIAYA KREDIT — §5.12 / §13.7
        — **tidak** tergantung pembayaran / bakidebet / status PAID baris
        — untuk tiap kontrak ACTIVE + jenis biaya mode amor dengan sisa > 0:
            · jika mapping Master **masih** mode amor **dan** D = tgl_jto baris ke-k
              yang belum pernah dapat step amor → jurnal Pair 2 (nominal step k)
            · jika mapping Master **sudah non-amor** tapi sisa > 0
              → jurnal **sisa sekaligus** (penutup) agar total = nominal_awal
        — JTO jatuh hari libur: jurnal tetap bertanggal **D = tgl_jto**
          (multi-close Jumat+Sabtu+Minggu: EOD Sabtu tetap buat jurnal tanggal Sabtu)
        — kontrak yang baru `PAID_OFF` di (1b): sisa amor sudah diakui di (1b) → skip di sini
        — Cabang: jurnal tag **cabang kontrak**; Inv/BDD Pair2 = **home pengaju**
  (3) HARI TUNGGAK + DENDA
        — per baris (row-by-row): +1 tunggak / +1 tunggak libur / pour + accrue
          menurut mode JTO + apakah D hari libur — §5.8 B5 / §13.2
        — jika baris jadi PAID di (1) dan masih di wadah libur → skip pour;
          reset hari_tunggak_libur=0; hari_tunggak tetap 0; denda tidak realisasi
        — kontrak `PAID_OFF` di (1b): skip (tidak ada baris belum lunas)
  (4) UPDATE STATUS WAKTU + KOL KONTRAK
        — BEFOREDUE / DUE / OVERDUE (§5.8 B6)
        — KOL kontrak = band MECE dari MAX(hari_tunggak) antar baris belum lunas
        — kontrak `PAID_OFF`: refresh KOL CIF seperti setelah keluar ACTIVE
  (5) PPKA (pencadangan) — §5.11 / §13.6
        — hitung target vs saldo_ppka_tercatat per kontrak ACTIVE
        — jurnal AUTO hanya jika |delta| > 0 (setelah round half-up)
        — kontrak sudah muntah PPKA di (1b): tidak ikut hitung ACTIVE
        — gate: mapping 3 leaf PPKA kosong → EOD **gagal** (“COA Belum diatur”)
        — gate: KOL 3–5 tanpa Σ nilai taksasi → EOD **gagal**
          (**“Tidak dapat generate PPKA, harga taksasi kendaraan tidak ditemukan”**)
        — satu kontrak gagal → **seluruh EOD gagal**; tanggal sistem **tidak** maju
        — Cabang: jurnal tag **cabang kontrak**
  (6) SNAPSHOT ANGSURAN  — state tiap baris setelah (1)…(5) (§13.2 E)
  (0c) GATE B — neraca per kode_cabang (Cabang §13.12)
  (0d) GATE C — neraca konsolidasi + eliminasi RAK
  (7) MAJU TANGGAL SISTEM — D → D+1
```

**Contoh JTO 28 Feb 2026 (hari kerja, mode apa pun):**  
- Siang 28 Feb: `hari_tunggak = 0`; denda = **0**; status waktu `DUE`; auto debet **boleh**.  
- EOD tutup 28 Feb: (1) auto debet → (1b) closeout bila semua PAID → (2) amortisasi biaya bila JTO baris = 28 Feb → (3) `hari_tunggak = 1` + accrue **1×** delta → (4) `OVERDUE` + KOL → (5) PPKA → (6) snapshot → (7) sistem = 1 Mar.

##### B3. Aturan auto debet

- Sumber dana = **saldo titipan** rekening kredit.  
- Prioritas baris: **OVERDUE** dulu → **DUE** pada tanggal sistem `D`. **Jangan** potong `BEFOREDUE`.  
- Urutan komponen dalam satu baris = **urutan pemotongan KOL kontrak** dari **master kolek global** (§12.12) — **bukan** snapshot Setuju.  
- Saat kontrak pindah KOL (setelah langkah 2–3 EOD sebelumnya / EOD ini setelah update), **EOD berikutnya** memakai urutan KOL baru. Di **EOD yang sama**, langkah (1) masih memakai KOL **sebelum** update tunggak hari itu.  
- Sisa saldo titipan → baris eligible berikutnya.  
- Saldo tidak cukup → **potong sebagian** (`PARTIAL`).  
- Jika **P sisa = 0 dan B sisa = 0** tetapi masih ada **sisa denda**: generate denda baru **stop**; auto debet **tetap** boleh melunasi sisa denda sesuai urutan.  
- Event arah: `AUTO_DEBIT` → jurnal (Phase 6+).

##### B4. Parameter: apa yang di-snapshot vs global langsung

| Item | Di mana | Perilaku |
|------|---------|----------|
| `% thresh_denda` + mode denda | Master → Pengaturan Auto Debet | **Snapshot** saat Setuju; kontrak lama tidak ikut ubah Master |
| Urutan alokasi P/B/D | **Master kolek** (per KOL) | **Global langsung** — EOD memakai setting aktif menurut KOL kontrak |
| Mode JTO (2 opsi) | Master → Pengaturan JTO | **Global langsung**; ganti mode **diblok** jika ada `hari_tunggak_libur > 0` |
| Band KOL + PPKA % | Master kolek | **Global langsung**; % dipakai engine PPKA tiap EOD (§5.11 / §13.6) |
| Hari libur | Master hari libur | Global; memengaruhi EOD berikutnya |

##### B5. Hari tunggak, hari libur, mode JTO (`TERKUNCI` v0.22)

**Field per baris angsuran:**

| Field | Arti |
|-------|------|
| `hari_tunggak` | Hari tunggak **real** — dasar KOL & display |
| `hari_tunggak_libur` | Wadah sementara (hanya mode `WADAH_TUNGGAK_LIBUR`) |

**Kapan +1 (setelah EOD menutup tanggal `D`, per baris belum `PAID` yang sudah lewat/jatuh tempo untuk accrue):**

Aturan inti: **perhitungan +1 terjadi di EOD tanggal terkait** (termasuk EOD hari JTO → `hari_tunggak` atau wadah menjadi 1 untuk dipakai keesokan harinya).

| Kondisi baris saat langkah (2) | Efek |
|--------------------------------|------|
| Belum jatuh tempo untuk accrue (masih `BEFOREDUE` / belum hari JTO selesai) | Tidak + tunggak |
| `hari_tunggak > 0` (sudah tunggak real) | **Selalu** `hari_tunggak += 1` (abaikan apakah `D` libur). Accrue denda **1×** delta (jika belum stop mode) |
| `hari_tunggak = 0` **dan** `D` **bukan** libur (hari kerja) **dan** baris eligible accrue (hari JTO / sudah due) | Lihat mode: |
| → mode `HITUNG_LIBUR_NORMAL` | `hari_tunggak += 1`; accrue **1×** delta |
| → mode `WADAH_TUNGGAK_LIBUR` **tanpa** sisa wadah (`hari_tunggak_libur = 0`) | `hari_tunggak += 1`; accrue **1×** delta |
| → mode `WADAH_TUNGGAK_LIBUR` **dengan** `hari_tunggak_libur > 0` (**hari kerja pertama / pour**) | **Pour:** `hari_tunggak = 1 + hari_tunggak_libur`; `hari_tunggak_libur = 0`; accrue **`n ×` delta** dengan `n = 1 + libur_sebelum_reset` (akumulasi, bukan overwrite). Biasanya denda lama = 0 |
| `hari_tunggak = 0` **dan** `D` **adalah** libur | Lihat mode: |
| → `HITUNG_LIBUR_NORMAL` | `hari_tunggak += 1`; accrue **1×** delta (libur dihitung seperti hari biasa) |
| → `WADAH_TUNGGAK_LIBUR` | `hari_tunggak` **tetap 0**; `hari_tunggak_libur += 1`; **tidak** accrue denda |
| Setelah auto debet baris **`PAID`** dan masih `hari_tunggak_libur > 0` | **Skip pour**; `hari_tunggak_libur = 0`; `hari_tunggak` tetap **0**; **denda tidak realisasi** |

**Mode `WADAH_TUNGGAK_LIBUR` hanya relevan sementara `hari_tunggak == 0`** (kasus tipikal: tanggal JTO jatuh libur, atau masih dalam rangkaian libur setelah JTO). Setelah `hari_tunggak > 0`, EOD libur berikutnya = +1 real saja.

**Contoh row-by-row** (EOD di hari libur yang juga JTO baris 2):  
- Baris 1: `hari_tunggak = 31` → menjadi **32** (real).  
- Baris 2: `hari_tunggak = 0` → tetap **0**, `hari_tunggak_libur = 1`.

**Contoh pour** (JTO 25–26 libur, 27 kerja; mode wadah):  
- EOD 25: libur=1, tunggak=0, denda=0  
- EOD 26: libur=2, tunggak=0, denda=0  
- Pagi 27: tunggak masih 0  
- EOD 27: auto debet dulu (KOL masih dari tunggak 0) → pour `tunggak = 1+2 = 3`, libur=0, denda += **3×** delta  

**Ganti mode JTO di SA:** jika masih ada baris mana pun `hari_tunggak_libur > 0` → **tolak simpan** dengan pesan:  
「Masih ada hari tunggak libur tidak dapat melakukan pergantian mode JTO, silahkan coba lagi setelah eod hari kerja」

##### B6. Status waktu baris (backend only)

| Status | Kapan |
|--------|-------|
| `BEFOREDUE` | `tgl_jatuh_tempo > tanggal_sistem` |
| `DUE` | Awal hari JTO (`tgl_jatuh_tempo = tanggal_sistem`) dan belum lunas / belum overdue |
| `OVERDUE` | Setelah EOD: `hari_tunggak ≥ 1` dan belum `PAID` |
| `PARTIAL` | Ada pembayaran sebagian (P/B/D belum nol semua sesuai aturan lunas baris) |
| `PAID` | Baris lunas |

`BEFOREDUE` / `DUE` / `OVERDUE` **tidak wajib** ditampilkan di frontend Collection; **hari tunggak** + **KOL** sudah cukup untuk UI. Enum tetap di backend untuk prioritas auto debet & query.

##### B7. Tiga mode denda (nama UI) — tidak berubah

| Kode | Nama UI | Dasar denda saat masih accrue | Kapan stop generate (nilai denda tidak naik lagi) |
|------|---------|-------------------------------|--------------------------------------------------|
| `SISA_PB` | **Denda tergantung sisa pokok + bunga** | `sisa_P + sisa_B` | `sisa_P + sisa_B = 0` |
| `FULL_SAMPAI_SALAH_SATU_NOL` | **Denda full sampai pokok/bunga 0** | **P awal baris + B awal baris** (tetap) | **P sisa = 0 ATAU B sisa = 0** |
| `FULL_SAMPAI_KEDUANYA_NOL` | **Denda full sampai pokok & bunga 0** | **P awal + B awal** baris | **P sisa = 0 DAN B sisa = 0** |

Rumus akumulasi tiap EOD: **§13.2**.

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
- **Setuju** (atau langsung dalam limit) → deposit `REVERSED` + **saldo titipan turun** (boleh negatif) + event `TELLER_DEPOSIT_REVERSED` (**mirror** mapping Master Teller setoran asal).  
- **Tolak** → finish; deposit tetap `POSTED`.  
- **Revisi** → form tetap; Keterangan Otorisasi; boleh ubah alasan & ajukan ulang.  
- Satu setoran **sekali** reverse. Lewat tanggal sistem → tidak bisa.  
- **Tidak diblok** meskipun dana sudah terpakai auto debet.

#### D. Pelunasan dipercepat (`TERKUNCI` rumus v0.24 — pixel UI menyusul)

Menu **Teller → Pelunasan Dipercepat** (`TELLER_PELUNASAN_DIPERCEPAT`) — notebook Dashboard / layar kerja: input **nomor rekening kredit** → di bawahnya jadwal penuh + mode + total + tombol **Lunaskan**.

**Master (global — lama & baru):**  
**Master → Parameter → Pengaturan Pelunasan Dipercepat** (nama arah):  
1. **Mode bunga pelunasan** — tepat **satu** mode aktif dari 3 opsi (§13.5). Ubah Master → transaksi berikutnya ikut (bukan snapshot per kontrak).  
2. **Penalty %** default (seed **1%**) — boleh diubah SA. Di layar pelunasan: field **penalty %** prefill default, **boleh diubah** per transaksi → auto-recalc.

**Syarat & efek Setuju:**  
- Kontrak `ACTIVE`; tanggal = **tanggal sistem**.  
- Hanya baris **belum `PAID`** (termasuk `PARTIAL` — sisa komponen ikut mode).  
- `saldo_titipan ≥ total_pelunasan`.  
- **Selalu** otor (`OTOR_PELUNASAN_DIPERCEPAT`).  
- Setuju → **langsung** (tanpa EOD): potong titipan = total; semua baris eligible → `PAID`; kontrak → `PAID_OFF`; **PPKA**: target = 0 → muntahkan sisa `saldo_ppka_tercatat` segera (jurnal pemulihan jika > 0) — §5.11.  
- Sisa titipan (jika lebih) **tetap di rekening** — **NOTE** penanganan/refund nanti.  
- **Tidak ada** reversal pelunasan dipercepat.  
- Setelah `PAID_OFF`: **uang masuk** ke titipan (Setoran; PB tujuan; pelunasan ulang; dll.) **ditolak** — pesan arah: **“Kredit sudah lunas”**. **Uang keluar** dari titipan (Penarikan; PB sumber; dll.) **diizinkan** (§0 no.42i). Request otor setoran yang masih `MENUNGGU` di norek sama **boleh ada sebelum** pelunasan.

**Rumus / mode → §13.5.** Katalog UI → **§12.8 F**.

#### E. Di luar sekarang

- Alokasi langsung setoran ke jadwal tanpa saldo titipan — **bukan** model MVP (usang).  
- Auto debet lepas dari EOD / tombol manual — **ditolak**.  
- **UI** EOD multi-close beruntun (1 klik + progress per hari) — note sesi EOD (§0 no.43); **aturan** hari libur/tunggak sudah di §5.8 B5.  
- Histori Pengaturan — note terakhir (§0 no.49).  
- Peringatan nasabah bermasalah — nanti.  
- Sisa titipan setelah `PAID_OFF`: **boleh ditarik / dipindah keluar** (§0 no.42i); bukan refund otomatis.  
- Pixel UI pelunasan (layout jadwal / breakdown) — diperjelas kemudian.  
- Reversal pelunasan dipercepat — **tidak ada**.

### 5.9 Collection (layar kerja, bukan laporan PDF) — arah v0.22

- **Phase 5** — layar operasional (engine tunggak/kolek = **Phase 4B**).  
- **JTO** — pantau jatuh tempo / hari tunggak; scope inti: pastikan **hari tunggak** + **KOL kontrak** + denda konsisten dengan EOD. **Detail flow UI JTO = menyusul**.  
- **Kolek** — tampilan **per kontrak**; KOL = band dari **MAX `hari_tunggak`** antar baris jadwal/laporan angsuran. Drill-down → jadwal angsuran (nanti disebut laporan angsuran setelah berjalan).  
- **PTP** — **tidak ada** di MVP. Nasabah yang mau bayar → langsung **Teller** (setoran / pelunasan). Collection hanya pantau JTO/Kolek.  
- Bukan generate PDF / aging report (itu slot Laporan, ditunda).  
- Peringatan nasabah bermasalah = **fitur tambahan nanti**.

Layar **JTO** dan **Kolek** **tetap tampil** di menu Collection.

### 5.10 Accounting (tanpa laporan PDF) — COA v0.25 + mapping v0.26 + PPKA v0.27

```
Transaksi → Accounting Event → Journal Rule (Master mapping) → Journal Entry (AUTO) → GL
```

**Auto jurnal (§0 no.51b):** sistem **membuat jurnal sendiri** saat transaksi sukses. Tidak ada input jurnal manual oleh teller/kredit.  
Input yang dibutuhkan: (1) **pasangan leaf Dr/Cr** dari Master Teller / Master Kredit; (2) **nominal** dari transaksi (atau komponen hitung pelunasan/biaya/PPKA).

Contoh setoran Rp 1.000.000 (mapping user = Debet Kas Teller 1, Kredit Titipan Nasabah):

```
Dr  111101  Kas Teller 1           1.000.000
Cr  2xxxxx  Titipan Nasabah        1.000.000
```

+ operasional: **saldo titipan** norek +1.000.000 (bukan akun terpisah per nasabah).

Event arah (dibangun penuh di **Phase 6**):

- `TELLER_DEPOSIT` — mapping **Master Teller** user login + metode `TUNAI`\|`TRANSFER`  
- `TELLER_DEPOSIT_REVERSED` — **mirror** pasangan setoran asal (Dr↔Cr), nominal sama  
- `EARLY_PAYOFF` / pelunasan — **4 pasangan** (Pokok / Bunga / Penalty / Denda) × nominal komponen masing-masing + event **`PPKA_ADJUST`** jika perlu muntahkan  
- `LOAN_FEE` / biaya drop — mapping **Master Kredit** Pair 1 (nominal penuh); step Pair 2 = `LOAN_FEE_AMORT` (arah) per JTO (§5.12)  
- `LOAN_DISBURSED` — **ditunda** mapping sumber dana + piutang (§0 no.52d)  
- `PPKA_FORM` / `PPKA_ADJUST` — mapping **3 leaf PPKA** Master Kredit (§0 no.52e / §5.11)  
- `AUTO_DEBIT` — potong titipan → pokok / bunga / denda (**mapping menyusul** Phase 6)  
- `PAYMENT_RECEIVED` — arah legacy; MVP = setoran→**saldo titipan**→auto debet  
- `PAYMENT_REVERSED`  

#### A. Pohon COA (TERKUNCI arah)

| Level | Pola kode (6 digit) | Peran | Boleh dipilih di mapping? |
|-------|---------------------|-------|---------------------------|
| 1 (root) | `X00000` | Header terkunci | **Tidak** |
| 2 | `XX0000` | Header | **Tidak** |
| 3 | `XXX000` | Header | **Tidak** |
| 4 | `XXXX00` | Header (boleh centang **Amortisasi**) | **Tidak** |
| 5 (leaf) | `XXXXYY` (`YY` = `01`…`99`) | **Postable** | **Ya** |

**Root seed (kode + nama terkunci — tidak boleh ubah/hapus):**

```
100000  ASET
200000  KEWAJIBAN
300000  MODAL
400000  PENDAPATAN
500000  BEBAN
```

Contoh isi user (bukan seed wajib):

```
100000  ASET
 └── 110000  KAS
      └── 111000  KAS TELLER
           └── 111100  KAS TELLER
                ├── 111101  KAS TELLER 1     ← leaf
                └── 111102  KAS TELLER 2     ← leaf
```

- Seed **hanya** 5 root; L2–L5 dibuat sendiri di Master COA.  
- Buat **berurutan** (parent harus ada dulu).  
- **Tidak** ada COA default lain (kas teller, bank, titipan, piutang, PPKA, …) — user bentuk di Master COA + mapping di Master Teller / Master Kredit (**3 leaf PPKA** = §12.15 G).  
- Bunga terbayar → pendapatan (`4…`); **tanpa** bunga ditangguhkan. Biaya kredit = **Master Kredit** (jenis dinamis).

#### B. Aturan data

| Aturan | Isi |
|--------|-----|
| Hapus | Hanya jika **belum pernah** dipakai jurnal **atau** mapping Master |
| Nonaktif | **Tidak ada** — yang terpakai permanen; yang belum → hapus saja |
| Edit kode | **Tidak** setelah create |
| Edit nama / keterangan | **Boleh** kapan saja |
| Amortisasi | Checkbox di **parent**; anak mewarisi; **flow biaya kredit terkunci v0.28** (§5.12 / §12.15 H) |
| Dr/Cr di jurnal | Dari **Master mapping**, bukan sifat root |

#### C. Neraca EOD

Arah cek klop: **`Σ Aset = Σ Kewajiban + Σ Modal`**. Gagal → EOD ditolak / tanggal sistem tidak maju (detail gate EOD Phase 6). Jurnal PPKA (contra aset + beban/pendapatan) ikut neraca.

#### D. UI Master → Chart of Account (arah)

Layout **dua panel**:

- **Kiri:** pohon Ant Design Tree (expand/collapse) + cari kode/nama.  
- **Kanan:** detail node + form (kode, nama, level, parent path, keterangan, ☐ Amortisasi bila parent).  

Badge: **Terkunci** (root) · **Header** (L2–L4) · **Leaf** (L5) · **Terpakai** (tidak bisa hapus).  
Aksi: **Tambah Anak** (hanya jika level parent &lt; 5) · **Simpan** · **Hapus** (disabled + pesan jika terpakai).  
Path breadcrumb: `100000 → 110000 → … → 111101`.  
Kode anak: usulan otomatis slot `01`…`99` kosong di bawah parent L4.  

Katalog field → **§12.13**.

Tidak termasuk di MVP sekarang: neraca/laba-rugi/arus kas sebagai **laporan PDF**, trial balance cetak. Layar GL/jurnal operasional + **cek neraca di EOD** (bukan PDF) = arah Phase 6.

### 5.11 PPKA — pencadangan kredit (`TERKUNCI` v0.27)

> Engine pencadangan per rekening/kontrak. **%** dari Master Kolek (§12.12). **COA** dari Master Kredit blok fix 3 leaf (§12.15 G). Rumus angka → **§13.6**.

#### A. Definisi

| Istilah | Arti |
|---------|------|
| `baki_debet` | Sisa **pokok** outstanding kontrak (bukan plafon setelah angsuran; bunga/denda tidak masuk basis PPKA) |
| `saldo_ppka_tercatat` | Saldo pencadangan yang sudah dibukukan untuk kontrak itu (disimpan & di-update tiap jurnal PPKA) |
| `target_ppka` | Cadangan yang **seharusnya** ada menurut KOL + baki (+ taksasi KOL 3–5) |
| `delta` | `target_ppka − saldo_ppka_tercatat` (setelah pembulatan half-up pada target) |
| `Σ nilai_taksasi` | Jumlah **nilai taksasi** semua agunan linked ke kredit itu |

#### B. Kapan dihitung / dijurnal

| Momen | Perilaku |
|-------|----------|
| **Setuju dropping** | Bentuk PPKA awal: `target = round_half_up(plafon × %KOL1 / 100)` (KOL awal = 1). Jurnal **tambah** jika target > 0. Mapping 3 leaf kosong → **blok Setuju**: **“COA Belum diatur”** |
| **Tiap EOD** (langkah 5, setelah auto debet + amortisasi biaya + update KOL) | Hitung ulang semua kontrak `ACTIVE`. Jurnal **hanya jika** `|delta| > 0`. `delta = 0` → **tidak** buat jurnal |
| **Pelunasan dipercepat Setuju** | Langsung (tanpa EOD): `target = 0` → muntahkan sisa `saldo_ppka_tercatat` jika > 0 |
| Setoran teller ke titipan | **Tidak** hitung PPKA (pokok belum potong) |

#### C. Arah jurnal (Opsi A — 3 leaf)

| Situasi | Debet | Kredit | Nominal |
|---------|-------|--------|---------|
| `delta > 0` (tambah cadangan) | Beban Pencadangan PPKA | Aset Pencadangan PPKA | `delta` |
| `delta < 0` (pemulihan / muntahkan) | Aset Pencadangan PPKA | Pendapatan Pemulihan PPKA | `\|delta\|` |

Setelah jurnal sukses: `saldo_ppka_tercatat ← target_ppka`.

#### D. Gate & pesan (Bahasa Indonesia)

| Kondisi | Efek | Pesan |
|---------|------|-------|
| 3 leaf PPKA belum lengkap | Blok **Setuju drop** / **EOD** (tanggal tidak maju) | **“COA Belum diatur”** |
| Kontrak KOL **3 / 4 / 5** tanpa data taksasi (tidak ada agunan linked **atau** semua `nilai_taksasi` null/kosong) | **Seluruh EOD gagal** | **“Tidak dapat generate PPKA, harga taksasi kendaraan tidak ditemukan”** |
| Satu kontrak gagal hitung PPKA | **Seluruh EOD gagal** — selesaikan dulu | (pesan di atas / COA) |

> Agunan tetap **boleh nanti** saat drop (KOL1). Begitu kontrak masuk KOL ≥ 3, taksasi wajib ada sebelum EOD bisa jalan.

#### E. Ringkas rumus target

- **KOL 1–2:** `target = round_half_up(baki_debet × %PPKA_KOL / 100)`  
- **KOL 3–5:** jika `Σ nilai_taksasi × 80% ≥ baki_debet` → `target = 0` (muntahkan semua); else `target = round_half_up((baki_debet − Σ nilai_taksasi × 80%) × %PPKA_KOL / 100)`  
- **`PAID_OFF`:** `target = 0`

Detail + contoh angka → **§13.6**.

### 5.12 Amortisasi biaya kredit (`TERKUNCI` v0.28)

> Mode amortisasi **hanya** dari flag COA (parent → anak). Master Kredit **tidak** punya checkbox amortisasi. Mapping & UI → **§12.15 H**. Rumus → **§13.7**.

#### A. Pair mapping

| Pair | Kapan | Isi | Aturan COA |
|------|-------|-----|------------|
| **Pair 1** | **Setuju drop** — nominal penuh | COA Debet + COA Kredit | **0** sisi amor = biaya langsung (selesai). **Persis 1** sisi leaf `is_amortisasi` = mode amor → wajib Pair 2. **2** sisi amor = **tolak** |
| **Pair 2** | Tiap **EOD** saat `D = tgl_jto` baris ke-k (step k) | COA Debet + COA Kredit pengakuan per step | Max **1 tingkat**. Boleh memakai **ulang** leaf amor yang sama dari Pair 1 (contoh Pair 1: X–Y, Pair 2: Y–Z dengan Y = amor). Sisi lain Pair 2 = **non-amor**. **Tidak** boleh leaf amor **baru/berbeda** |

Contoh arah (user bebas Dr/Cr):

| Kasus | Pair 1 (drop) | Pair 2 (per JTO) |
|-------|---------------|------------------|
| Pendapatan ditangguhkan (provisi) | Dr (non-amor, mis. beban/titipan) · Cr **Biaya Provisi Amor** | Dr **Biaya Provisi Amor** · Cr Pendapatan Provisi |
| Beban ditangguhkan | Dr **Biaya XXX Amor** · Cr Titipan (non-amor) | Dr Beban · Cr **Biaya XXX Amor** |

#### B. Trigger & jadwal

| Aturan | Isi |
|--------|-----|
| Pemicu step | **Tanggal JTO** baris jadwal angsuran (`tgl_jto` baris k) lewat **EOD** tanggal itu — **bukan** lunas pembayaran / clear pokok-bunga-denda / pengurangan bakidebet |
| Mulai | Jurnal Pair 1 saat **Setuju drop** (hari ini). Step Pair 2 **pertama** = JTO **baris 1** (jadwal / amortisasi mulai **bulan depan**) — **tidak** ada step amor di tanggal drop |
| Jumlah step | = **tenor** (`n` bulan) — satu step per baris jadwal |
| Hari libur | Jika JTO = Sabtu libur: jurnal amor **tetap** tanggal Sabtu. Multi-close Jumat→Sabtu→Minggu di hari Jumat: EOD Sabtu tetap membentuk jurnal bertanggal Sabtu |
| Independen | Beberapa jenis biaya di kontrak yang sama boleh campur amor / non-amor; COA **tidak** saling terkait |

#### C. Mapping live & peubahan Master

- Engine **selalu baca Master Kredit terbaru** (COA Pair 1/2 + apakah masih mode amor).  
- Jika di tengah jalan jenis biaya **berhenti mode amor** (`sisa_belum_diamor > 0`): pada EOD berikutnya → **satu jurnal penutup** = sisa, supaya `Σ step + penutup = nominal_awal` (tepat, termasuk setelah half-up).  
- **Pelunasan dipercepat Setuju:** sisa belum diamor diakui **sekaligus** + jurnal Pair 2 (live) di momen yang sama (bersama muntahkan PPKA).

#### D. Gate saldo titipan

Jika Pair 1 pada Setuju drop **mengurangi** saldo titipan rekening kredit itu dan `saldo_titipan < nominal_biaya` → **blok** Setuju/drop. Pesan arah: **“Saldo titipan tidak mencukupi untuk biaya kredit.”** (+ boleh sebut jenis/nominal).

#### E. Penyimpanan arah (implementasi)

Per jenis biaya per kontrak: `nominal_awal`, `tenor`, `jumlah_step_sudah`, `sisa_belum_diamor`, `baris_jto_terakhir_amor` (anti dobel). COA step = live Master saat EOD.

### 5.13 Ditunda — Audit Trail & Laporan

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
                 — DROPPING_KREDIT | OTOR_TELLER | OTOR_REVERSAL | OTOR_PELUNASAN_DIPERCEPAT
               user_limits: (user_id; limit_teller; limit_reversal)
                 — kosong = selalu otor untuk jenis terkait; SA juga diisi
               cabut hak diblok jika masih ada otorisasi_requests MENUNGGU
                 dengan assignee_user_id = user & jenis sama

master/        organization_unit / pusat (seed satu pusat — bukan multi-cabang MVP),
               products, parameters, banks, cash_accounts,
               chart_of_accounts         — Phase 6 (§12.13): kode 6 digit; level 1..5;
                                           parent_id; nama; keterangan; is_root_locked;
                                           is_amortisasi (parent); used_flag (setelah jurnal/mapping);
                                           seed hanya 5 root ASET/KEWAJIBAN/MODAL/PENDAPATAN/BEBAN
               holiday_settings          — Phase 4B (§12.11): libur fix mingguan + libur tambahan + override masuk
               jto_settings              — Phase 4B (§12.11): mode HITUNG_LIBUR_NORMAL | WADAH_TUNGGAK_LIBUR (global)
               kolektibilitas_bands      — Phase 4B (§12.12): KOL1..KOL5 tetap; hari_min/hari_max MECE;
                                           ppka_pct; urutan_pemotongan P/B/D per KOL (global)
               master_teller_coa_maps    — Phase 6 (§12.14): per user; mapping_code; coa_debit/credit leaf
               master_kredit_coa_maps    — Phase 6 (§12.15): jenis biaya dinamis + Pair 1 Dr/Cr
                                           + Pair 2 Dr/Cr (nullable; wajib jika mode amor)
               master_kredit_ppka_coa    — Phase 6 / v0.27 (§12.15 G): singleton global;
               loan_fee_amort_states     — Phase 6 / v0.28 (§5.12): per kontrak × jenis biaya;
                                           nominal_awal; tenor; step_sudah; sisa; last_jto_row
                                           coa_aset_pencadangan_id; coa_beban_pencadangan_id;
                                           coa_pendapatan_pemulihan_id (ketiga leaf)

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
                  kol_saat_ini 1..5 — dari MAX hari_tunggak; update di EOD;
                  saldo_ppka_tercatat — saldo pencadangan dibukukan (update tiap jurnal PPKA);
                  last_otor_keterangan ringkas opsional setelah Revisi)

installment_schedules
                 (loan_contract_id; no_angsuran; tgl_jatuh_tempo; pokok; bunga; total;
                  denda; hari_tunggak; hari_tunggak_libur;
                  status BEFOREDUE|DUE|OVERDUE|PARTIAL|PAID — generate penuh saat Setuju)

otorisasi/     otorisasi_requests
                 (jenis=DROPPING_KREDIT | OTOR_TELLER | OTOR_REVERSAL | OTOR_PELUNASAN_DIPERCEPAT;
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
                  snapshot saat Setuju: thresh_denda_pct, mode_denda
                  — **tanpa** urutan_alokasi_pbd; urutan potong dari master kolek)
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
                 (potong saldo_titipan → installment; urutan = master kolek by KOL kontrak;
                  OVERDUE lalu DUE; accrue/pour §13.2; no BEFOREDUE)
               installment_eod_snapshots                 — Phase 4B (langkah EOD)
                 (eod_run_id; loan_contract_id; installment_id; tanggal_sistem_ditutup;
                  salinan sisa_P, sisa_B, denda, status, hari_tunggak, hari_tunggak_libur, …
                  — setelah auto debet + tunggak/denda; tujuan: preview backdate — §13.2 E)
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
  ├── Parameter        ← bunga default + **Pengaturan Auto Debet** (§12.10) + JTO + Hari Libur + Kolek
  │                      + **Pengaturan Pelunasan Dipercepat** (§12.8 F / §13.5) — mode bunga + penalty % default
  │                      + **Pengaturan JTO** + **Hari Libur** (§12.11)
  │                      + **Kolektibilitas** (§12.12)
  ├── Bank & Kas
  ├── Chart of Account ← pohon COA 5 level; seed 5 root; CRUD (§12.13) — Phase 6
  ├── Master Teller    ← mapping COA Dr/Cr **per user** (setoran + pelunasan) — §12.14
  └── Master Kredit    ← mapping COA Dr/Cr **global** (jenis biaya dinamis) — §12.15
TELLER
  ├── Setoran              ← TUNAI/TRANSFER + keterangan + **saldo titipan** + overlimit otor — Phase 4A (`TELLER_SETORAN`)
  ├── Reversal             ← cancel POSTED tanggal sistem hari ini + otor overlimit — Phase 4A (`TELLER_REVERSAL`)
  └── Pelunasan Dipercepat ← lookup norek + hitung (mode Master + penalty) + otor selalu — Phase 4A arah (`TELLER_PELUNASAN_DIPERCEPAT`)
PROSES PINJAM
  ├── Nasabah          ← Phase 2
  ├── Kredit           ← Phase 3 (wajib pilih nasabah)
  ├── Dropping         ← ajukan / pantau + window otor — Phase 3
  ├── Otorisasi        ← Inbox + Outbox + detail putusan — Phase 3
                          (popup otor di Dashboard; 3 tombol Setuju/Tolak/Revisi)
  ├── Agunan           ← Phase 3 (setelah kredit ada; bukan syarat drop)
  └── Jadwal Angsuran  ← lihat jadwal ACTIVE (generate Setuju; bukan layar teller)
PEMBUKUAN
  ├── COA              ← alias/redirect ke Master → Chart of Account (struktur) — Phase 6
  ├── Jurnal
  └── GL               ← Phase 6
COLLECTION             ← JTO / Kolek — Phase 5 (engine 4B); tanpa PTP
  ├── JTO
  └── Kolek
LAPORAN                ← Segera hadir (fitur ditunda)
NOTIFIKASI             ← Segera hadir
BANTUAN                ← Segera hadir
LOG AKTIVITAS          ← Segera hadir (Audit Trail ditunda)
```

> **Collection** tidak ada di mockup asli — **tetap dimasukkan** ke sidebar MVP karena modul ada di scope (§0 no.13). Posisi: setingkat grup utama (di bawah Pembukuan / sebelum slot Laporan).  
> **Permukaan hidup (Cabang/runtime):** = **Laporan Angsuran** (`/pelaporan/angsuran`; `LAPORAN_ANGSURAN`; redirect `/collection/*`) — Cabang §19.8–§19.9. Jangan coding dual Collection terpisah jika sudah redirect.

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
| Master / Parameter | Parameter + Auto Debet + **JTO** + **Hari Libur** + **Kolek** | 1 / 4B | `MASTER_PARAMETER` | Seed bunga; Auto Debet (thresh+mode); Pengaturan JTO; Hari Libur; Kolektibilitas KOL1–5 — §12.10–12.12 |
| Master / Bank & Kas | Bank + kas | 1 | `MASTER_BANK_KAS` | |
| Master / Chart of Account | Pohon COA 5 level | 6 | `MASTER_COA` | Seed 5 root; hanya leaf postable; §12.13 |
| Master / Master Teller | Mapping COA teller **per user** | 6 | `MASTER_TELLER` | Setoran TUNAI/TRANSFER + pelunasan P/B/Penalty/Denda; reversal = mirror; §12.14 |
| Master / Master Kredit | Mapping COA biaya kredit **global** | 6 | `MASTER_KREDIT` | Jenis biaya dinamis + Dr/Cr; sumber dana drop ditunda; §12.15 |
| Teller / Setoran | Setoran tunai/transfer + **saldo titipan** via rekening kredit | 4A | `TELLER_SETORAN` | Lookup **no. rekening kredit**; metode TUNAI\|TRANSFER + keterangan wajib; tanggal auto **tanggal sistem**; bukan lewat Jadwal. Bisa aktif terpisah dari Reversal |
| Teller / Reversal | Reverse setoran POSTED tanggal sistem hari ini | 4A | `TELLER_REVERSAL` | Hanya milik user login; alasan wajib; overlimit → `OTOR_REVERSAL`; saldo titipan |
| Teller / Pelunasan Dipercepat | Hitung + lunaskan sisa angsuran (mode Master + penalty) | 4A arah | `TELLER_PELUNASAN_DIPERCEPAT` | Lookup norek; **selalu** otor `OTOR_PELUNASAN_DIPERCEPAT`; Setuju → `PAID_OFF` langsung; §12.8 F / §13.5 |
| Proses Pinjam / Nasabah | Nasabah | 2 | `NASABAH` | |
| Proses Pinjam / Kredit | Kredit | 3 | `KREDIT` | Wajib pilih nasabah |
| Proses Pinjam / Dropping | Ajukan dropping | 3 | `DROPPING` | |
| Proses Pinjam / Otorisasi | Otorisasi dropping | 3 | `OTORISASI` | Inbox (assignee) + Outbox (pengaju); putusan hanya jika assignee |
| Proses Pinjam / Agunan | Agunan | 3 | `AGUNAN` | Wajib pilih **satu** kredit; 1 kredit : banyak agunan |
| Proses Pinjam / Jadwal | Jadwal angsuran | 3–4 | `JADWAL` | Generate di Setuju; lihat jadwal — **bukan** layar setor teller |
| Pembukuan / COA | Alias struktur COA | 6 | `PEMBUKUAN_COA` | Redirect/alias ke `MASTER_COA` |
| Pembukuan / Jurnal · GL | Accounting | 6 | `PEMBUKUAN_*` | Jurnal + GL + cek neraca EOD |
| Collection /* | Collection | 5 | `COLLECTION_JTO` / `COLLECTION_KOLEK` | JTO / Kolek — layar kerja (tanpa PTP). **Runtime:** permukaan = `/pelaporan/angsuran` (`LAPORAN_ANGSURAN`) — Cabang §19.9 |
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
| **1** | Foundation | Monorepo Spring+React+AntD; login mockup; session cookie; seed SA; User + menu + **HAK OTORISASI** (`DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT`) + **Limit User** + **Penomoran** (`SETTING_PENOMORAN`); Master pusat/produk/parameter/bank-kas; shell + **Dashboard kosong** (+ hook popup otor); slot Segera hadir | SA tidak bisa dihapus/nonaktif; user tanpa menu X tidak buka X; limit tersimpan; penomoran seed + kunci edit setelah terpakai; landing = Dashboard kosong |
| **2** | Nasabah | CRUD nasabah Perorangan wizard §12.1 (**tanpa** agunan/kredit) | Simpan & cari nasabah |
| **3** | Kredit + Otorisasi + Agunan | Input kredit **wajib pilih nasabah**; preview jadwal; Ajukan Dropping + **window pilih tukang otor** (Minta Otorisasi / otor langsung + password); popup/Inbox **Setuju/Tolak/Revisi**; Setuju → no. kontrak + **rekening kredit** + jadwal + `ACTIVE`; Tolak → `DITOLAK`; Revisi → draft + Keterangan Otorisasi. **Agunan:** CRUD §12.3 | Setuju/Tolak/Revisi + password; window kompak; drop tanpa agunan OK; nomor + rekening terbentuk |
| **4A** | Teller + overlimit + reversal + pelunasan | Submenu **Setoran** (`TELLER_SETORAN`): lookup **rekening kredit** + nominal + metode **TUNAI\|TRANSFER** + keterangan wajib + tanggal auto **tanggal sistem** + **saldo titipan** + overlimit `OTOR_TELLER`. Submenu **Reversal** (`TELLER_REVERSAL`): list POSTED tanggal sistem hari ini milik login → reverse penuh + alasan; overlimit `OTOR_REVERSAL`. Submenu **Pelunasan Dipercepat** (`TELLER_PELUNASAN_DIPERCEPAT`): hitung + **selalu** otor `OTOR_PELUNASAN_DIPERCEPAT` → `PAID_OFF` langsung (§12.8 F / §13.5). Mapping COA = Master Teller (Phase 6); gate **“COA Belum diatur”**. | Setoran/reversal dalam limit → langsung; overlimit → Setuju baru efek saldo titipan; pelunasan → Setuju potong titipan + lunas |
| **4B** | Auto debet + tunggak + denda + kolek + PPKA (di EOD) | Pengaturan Auto Debet (thresh+mode + snapshot Setuju); **Pengaturan JTO**; **Hari Libur**; **Master Kolek** (band MECE + PPKA% + urutan potong); langkah EOD: auto debet (urutan dari KOL) → tunggak/pour/denda → update KOL → **PPKA** → snapshot → maju tanggal | BEFOREDUE tidak dipotong; JTO hari-H tunggak 0 lalu +1 di EOD; mode wadah libur; denda akumulasi n×delta; KOL dari MAX hari_tunggak; urutan potong global dari kolek; PPKA §5.11/§13.6 |
| **5** | Collection | Layar JTO / Kolek (tanpa PTP; bayar = Teller) | List kontrak + KOL + hari tunggak sesuai data 4B |
| **6** | Accounting (Pembukuan) | **Master → Chart of Account**; **Master Teller** + **Master Kredit** (biaya + **PPKA 3 leaf**); Event → **jurnal otomatis** → GL (**tanpa PDF**); cek neraca EOD `Aset = Kewajiban + Modal`. Sumber dana drop & `AUTO_DEBIT` mapping menyusul | Seed 5 root; leaf di mapping; gate **“COA Belum diatur”**; jurnal happy path setoran/reversal/pelunasan/biaya/**PPKA**; neraca klop |
| **Kemudian** | Validasi field + multi-cabang + **UI EOD penuh** (multi-close beruntun) | Hard-wajib field; cabang tambahan; UI progress EOD | Menyusul |
| **Terakhir** | Audit Trail + Laporan/PDF + KPI | Isi slot yang selama ini Segera hadir | Menyusul |

### Definition of Done per phase

- [ ] Scope phase terpenuhi (atau dipotong tertulis)  
- [ ] Smoke checklist lulus  
- [ ] Tidak regresi kritis phase sebelumnya  
- [ ] UI berbahasa Indonesia  
- [ ] Mengikuti IA §7 (mockup) tanpa membangun area KPI home

---

## 9. Yang sengaja belum dirinci

- Wireframe pixel-perfect di luar mockup yang sudah ada  
- OpenAPI  
- Spesifikasi generate PDF laporan (fase akhir)  
- Master wilayah penuh (BPS/Kemendagri)  
- Field Badan Usaha (di luar MVP)  
- Hard-block / hard-wajib field (termasuk LTV > 90%) — fase validasi setelah UI  
- Maker–checker / larangan self-authorize (self-authorize **tetap boleh** di MVP)  
- Detail pixel panel 3-tombol di login tukang otor (data transaksi **wajib jelas** — §0 no.11i; diperjelas kemudian)  
- Payment langsung alokasi ke jadwal tanpa saldo titipan (model usang)  
- Auto debet lepas EOD / jam otomatis (ditolak v0.20). **Manual Debet Angsuran = wipe** (§0 no.42h)  
- **UI** EOD multi-close beruntun + progress per hari (aturan libur/tunggak sudah v0.22; UI note §0 no.43)  
- Histori Pengaturan (§0 no.49)  
- Mapping jurnal `AUTO_DEBIT` penuh + sumber dana dropping / piutang hybrid (§0 no.52d)  
- Validasi keras / slip print teller  
- Detail flow UI layar Collection JTO (Phase 5 — menyusul)  
- Multi-cabang & nomor kontrak per cabang (domain Cabang v0.23; coding setelah EDGE)  
- Pengaturan “menu awal favorit” per user  
- Peringatan nasabah bermasalah (fitur tambahan)  
- Pixel UI breakdown pelunasan (layout jadwal) — diperjelas kemudian  

**Terkunci v0.49 (20 Nov 2026):** Pointer Cabang **v0.23** (§19.12 Laporan Collector TERBATAS) + EDGE **v0.19** (§2.14 sync Kehadiran multi-cabang). **Versi app tidak di-bump.**

**Terkunci v0.48 (20 Nov 2026):** Persediaan spek **v0.1** — `BLUEPRINT-PERSEDIAAN-XENTRIX.md` + §0 no.36a; Cabang §17.3 TERBATAS `PERSEDIAAN`. **Versi app tidak di-bump.**

**Terkunci v0.47 (20 Nov 2026):** Pointer Cabang **v0.22** — §19.8–§19.10 batch Nominatif/Angsuran/Agunan/Transaksi + list Kredit/Dropping/Agunan + Kehadiran CORE. **Versi app tidak di-bump.**

**Terkunci v0.46 (20 Nov 2026):** Pointer Cabang **v0.21** — §19.5–§19.7 Inventaris/BDD/ABA; dimensi home pembuat; ABA non-home view-only. **Versi app tidak di-bump.**

**Terkunci v0.45 (20 Nov 2026):** Pointer Cabang **v0.20** — §18 mode semua = `000` (UI/URL/export); kontrol selalu tampil; §19.0 pola operasional. **Versi app tidak di-bump.**

**Terkunci v0.44 (19 Nov 2026):** Pointer Cabang **v0.19** — §19.2–§19.4 pixel Neraca / LR / BB (+ §19.1 Jurnal). **Versi app tidak di-bump.**

**Terkunci v0.43 (19 Nov 2026):** Pointer Cabang **v0.18** — §19.1 pixel Laporan Jurnal (Cabang + Reset + URL + export meta/filename). **Versi app tidak di-bump.**

**Terkunci v0.42 (19 Nov 2026):** Pointer Cabang **v0.17** — §18 kerangka filter UI cabang / Keseluruhan (satu-atau-semua; RAK eliminasi bila tampil; URL sync). **Versi app tidak di-bump.**

**Terkunci v0.41 (19 Nov 2026):** Pointer Cabang **v0.16** — §16 CIF company-wide + §17 Master Laporan (scope operasional/laporan TERBATAS; SA only; Kehadiran = titik absen). **Versi app tidak di-bump.**

**Terkunci v0.40 (19 Nov 2026):** Pointer Cabang **v0.15** §13.12 — EOD Gate A (tag) / B (neraca per cabang) / C (konsolidasi); tag jurnal EOD; SOD pour per tag (§0 no.43b; B2). **Versi app tidak di-bump.**

**Terkunci v0.39 (18 Nov 2026):** **Wipe Manual Debet** (§0 no.42h); **EOD closeout lunas alami** (§0 no.43a / B2 langkah 1b); **`PAID_OFF` titipan** — tolak uang masuk / izinkan uang keluar (§0 no.42i). Companion: Cabang **v0.14** §13.11.

**Sudah dikunci v0.28:** **Amortisasi biaya kredit** — mode dari flag COA saja; Pair 1 (drop) + Pair 2 (per JTO); max 1 tingkat (boleh ulang leaf amor Y: X–Y / Y–Z); trigger = tanggal JTO di EOD (**bukan** lunas bayar); libur tetap jurnal bertanggal JTO; mulai amor bulan depan; half-up + step terakhir = sisa; mapping **live**; stop amor / pelunasan → akui sisa; gate titipan. Katalog §5.12 / §12.15 H / §13.7.

**Sudah dikunci v0.27:** **PPKA (pencadangan)** — bentuk saat Setuju drop; EOD langkah (5) setelah KOL; `target` vs `saldo_ppka_tercatat`; jurnal hanya delta ≠ 0; KOL1–2 = baki×%; KOL3–5 = (baki−ΣT×80%)×% atau muntahkan jika haircut ≥ baki; pelunasan muntahkan segera; Master Kredit **3 leaf fix** (Opsi A); gate **“COA Belum diatur”** + pesan taksasi; seluruh EOD gagal jika satu kontrak gagal. Katalog §5.11 / §12.15 G / §13.6.

**Sudah dikunci v0.26:** **Master Teller** (per user; setoran TUNAI/TRANSFER + pelunasan P/B/Penalty/Denda; reversal = mirror; auto jurnal; gate “COA Belum diatur”) + **Master Kredit** (global; jenis biaya dinamis + Dr/Cr; sumber dana drop ditunda; **+ PPKA mapping di v0.27**). Katalog §12.14 / §12.15.

**Sudah dikunci v0.25:** **COA / Chart of Account** — 5 root terkunci (`ASET`…`BEBAN`); 5 level wajib; hanya leaf postable; seed hanya root; hapus hanya jika belum terpakai; UI tree 2 panel; Dr/Cr di Master mapping (bukan sifat root); neraca `A=K+M`; amortisasi = flag saja; menu `MASTER_COA`.

**Sudah dikunci v0.24:** **Pelunasan dipercepat rumus penuh** — `n = max(0, tgl_sistem − tgl_jto − 1)` (**10** pada contoh 15→26); `N = tgl_jto_berikutnya − tgl_jto_cutoff`; mode 1/2/3 + penalty; menu/HAK/alur Setuju `PAID_OFF`. Pixel UI & sisa titipan tetap note.

**Sudah dikunci v0.23:** **Pelunasan dipercepat (arah)** — menu Teller; Master global mode bunga (3) + penalty % default; label **penalty**; UI override %; selalu otor `OTOR_PELUNASAN_DIPERCEPAT`; Setuju langsung `PAID_OFF` + potong titipan; tanpa reversal; blok interaksi titipan setelah lunas. Rumus §13.5; katalog §12.8 F. Coding belum.

**Sudah dikunci v0.22:** **JTO + hari libur + hari tunggak + kolek** — `hari_tunggak` / `hari_tunggak_libur`; 2 mode JTO global; master hari libur (fix/tambahan/override); KOL1–5 MECE + PPKA% + urutan potong **sumber kebenaran auto debet**; Auto Debet snapshot hanya thresh/mode; status `BEFOREDUE|DUE|OVERDUE`; EOD: auto debet → tunggak/pour/denda → KOL; blok ganti mode jika masih wadah libur. **PPKA flow** dikunci v0.27.

**Sudah dikunci v0.21:** **Denda = akumulasi harian (bukan timpa)** — `denda_baris += round(dasar × thresh/100)` tiap EOD setelah auto debet; dasar dari sisa aktual (mode `SISA_PB`) atau P/B awal (mode full). **Snapshot angsuran post-EOD** per baris (`installment_eod_snapshots`) agar bisa **preview backdate** jadwal bila dibutuhkan. *(Urutan P/B/D snapshot diganti v0.22 → master kolek.)*

**Sudah dikunci v0.20:** **Auto debet + denda + EOD minimal** — auto debet = langkah di dalam EOD (tanpa manual/jam); saldo **titipan**; thresh + mode denda di Master→Parameter→Pengaturan Auto Debet + **snapshot** saat Setuju; 3 mode denda; JTO hari-H denda 0; tanggal sistem + EOD manual multi-close. *(Urutan P/B/D di Auto Debet diganti v0.22 → kolek; hari libur dikunci v0.22.)*

**Sudah dikunci v0.19:** **Prefix rekening kredit = digit saja** — di SA → Penomoran, `{PREFIX}` hanya `0–9` (leading zero boleh; tanpa batas panjang); seed `01`; contoh nomor `012345`; `{KODE}` kontrak tetap bebas teks.

**Sudah dikunci v0.18:** **Form setoran teller** — field: rekening kredit + nominal + metode **`TUNAI`\|`TRANSFER`** (wajib) + **keterangan wajib** + tanggal setor **auto hari server** (read-only); alur limit/overlimit **sama**; COA bank/kas nyata tetap Phase 6.

**Sudah dikunci v0.17:** **Penomoran SA** + **rekening kredit** — Setting → Penomoran (`SETTING_PENOMORAN`); kontrak `XXXX/{KODE}/YYYY`; rekening `{PREFIX}{YYYYY}` 1:1; generate saat Setuju; teller lookup rekening; kunci edit setelah nomor pertama terpakai.

**Sudah dikunci v0.16:** **Reversal setoran** — submenu `TELLER_REVERSAL` (terpisah dari Setoran); list POSTED milik login + `tanggal_setor` = hari server; reverse penuh + alasan wajib; gate `limit_reversal` + HAK `OTOR_REVERSAL`; pola otor sama overlimit; sekali reverse; saldo boleh negatif; Phase 4A (EOD tetap 4B).

**Sudah dikunci v0.15:** otorisasi bersama — window pilih tukang otor (Minta Otorisasi + otor langsung + password login); 3 tombol Setuju/Tolak/Revisi; HAK `OTOR_TELLER`/`OTOR_REVERSAL` + Setting Limit User; overlimit setoran; dropping + Revisi; race assignee menang; window kompak sejajar form.

**Sudah dikunci v0.14:** Teller Phase 4A = setoran cash → **saldo** (per kontrak / rekening kredit); auto debet/EOD ditunda; COA placeholder. *(Lookup teller di-update v0.17: nomor rekening kredit.)*

**Sudah dikunci v0.13:** tanggal JT jadwal = hari anniversary + **clamp / pukul mundur ke akhir bulan** (contoh 29 Feb→28 Feb; 31 Jan→28 Feb→31 Mar→30 Apr). *(Alokasi P→B→D hardcode diganti v0.20 → snapshot kombinasi P/B/D.)*

**Sudah dikunci v0.12:** otorisasi = penunjukan 1 assignee + HAK OTORISASI (terpisah dari menu) + popup/Inbox/Outbox; Tolak → `DITOLAK` terminal + kredit draft baru; Setuju → `ACTIVE`; edit/ganti assignee selama `MENUNGGU`.

**Sudah dikunci v0.11:** IA mockup §7; session cookie + Ant Design + MotoKredit; Dashboard kosong; Phase 2 = Nasabah; Phase 3 = Kredit+Otorisasi+Agunan; kardinalitas **1 nasabah : banyak kredit**, **1 kredit : banyak agunan** (bukan N:N); dropping tanpa agunan; satu pusat; monorepo; tanpa GPS; validasi longgar.

**Sudah dirinci:** field nasabah (§12.1), kredit (§12.2), agunan (§12.3), otorisasi (§5.6 + §12.6), jadwal (§5.7 + §12.7), teller setoran + reversal (§5.8 + §12.8), penomoran (§12.9), **auto debet (§12.10)**, **JTO+hari libur (§12.11)**, **kolek (§12.12)**, **COA (§12.13)**, rumus (§13), menu (§7).

---

## 10. Rencana pecah dokumen (kemudian — opsional)

> **Sekarang:** **satu** `BLUEPRINT-CORE-XENTRIX.md` (tersegmentasi) + companion EDGE/Cabang/HQ. Overview status bila ada = peta saja.  
> **Jangan** buat MD menu terpisah selama belum perlu.

Arah pecah *nanti* (jika dokumen terlalu panjang): overview / phase files / appendices — **setelah** Phase 1–2 stabil.

---

## 11. Langkah kerja segera

1. Baca §14 sanity check (**v0.22**).
2. Sync `OVERVIEW-MVP-STATUS.md` ke v0.22.
3. **Coding Phase 1 hanya setelah diminta eksplisit** — scaffold ikut §7–§8 (termasuk seed HAK OTORISASI + Limit User + Penomoran).  
4. Phase 2 = **Nasabah saja**.  
5. Phase 3 = Kredit + Otorisasi (window otor + Setuju/Tolak/Revisi + password) + Agunan; Setuju → no. kontrak + rekening kredit.  
6. Phase 4A = Teller **Setoran** (lookup rekening + metode + keterangan) + **Reversal** + overlimit otor.  
7. Phase 4B = Auto Debet (thresh+mode) + JTO/libur + kolek + aturan EOD (tunggak/denda).  
8. Jangan hard-wajibkan field; jangan bangun KPI home / fitur Laporan.

---

## 12. Katalog field form (draft v0.22)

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
| Auto debet / EOD | **v0.22 aturan** — langkah EOD; hari tunggak + mode JTO + hari libur; kolek MECE; urutan potong dari KOL; snapshot thresh/mode denda; accrue/pour; snapshot angsuran post-EOD |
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
| Alamat Identitas (KTP) | Form hierarki | Provinsi → Kab/Kota → Kecamatan → Kelurahan → Kode Pos; RT; RW; Alamat Lengkap. Master wilayah nasional offline di Postgres (`wilayah`, Flyway V70 / `scripts/import-wilayah.sh`; bukan wilayah.id) | `MVP` |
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
| 12b | Alokasi ke jadwal | Di **auto debet (langkah EOD)** (bukan saat setor): urutan = **master kolek** by KOL; OVERDUE→DUE; no BEFOREDUE; partial OK |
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
- Pixel UI pelunasan + penanganan sisa titipan setelah lunas  

---

### 12.6 Otorisasi — katalog penuh (v0.16 / +pelunasan v0.23)

Menu **Otorisasi** (Proses Pinjam, §7) + **popup Dashboard** + **HAK OTORISASI** + **Limit User** (Setting).  
Jenis aktif: **dropping** + **overlimit teller** + **overlimit reversal** + **pelunasan dipercepat**.  
Bukan modul Audit Trail. Snapshot/histori putusan **wajib**.  
**Pixel UI panel assignee diperjelas kemudian** — yang pasti: **semua detail input** (kredit/setoran/reversal/pelunasan) harus terbaca jelas oleh otor (§0 no.11i).

#### 0. Tiga sumbu akses (`TERKUNCI`)

| Sumbu | Disetel SA | Fungsi |
|-------|------------|--------|
| **Menu** `OTORISASI` | Checklist menu | Inbox + Outbox + histori |
| **HAK OTORISASI** | Checklist per jenis | `DROPPING_KREDIT` \| `OTOR_TELLER` \| `OTOR_REVERSAL` \| `OTOR_PELUNASAN_DIPERCEPAT` — syarat kandidat dropdown |
| **Limit User** | `limit_teller`, `limit_reversal` | Gate nominal + filter kandidat teller/reversal. **Dropping & pelunasan dipercepat tidak memakai limit.** SA juga diisi |

Aturan:

- Putusan remote: assignee + request `MENUNGGU` + password login assignee.  
- Putusan meja: password login assignee di window pengaju + tombol **Setuju** saja.  
- **Self-authorize boleh** jika lolos filter HAK (+ limit bila relevan).  
- **Cabut hak:** diblok jika masih ada `MENUNGGU` untuk jenis itu atas nama user.

#### A. Window pilih tukang otor (pengaju — dropping, teller, reversal, pelunasan)

**UX:** window **kompak** — bisa disejajarkan kiri–kanan dengan form input posting / drop / reverse / pelunasan agar data bisa dicek saat otor di meja.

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
**A4 — Pelunasan dipercepat:** kandidat = HAK `OTOR_PELUNASAN_DIPERCEPAT` (tanpa limit). **Selalu** window otor (tidak ada jalur “langsung tanpa otor”).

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
| Pelunasan dipercepat | `TERKUNCI` v0.24 | HAK `OTOR_PELUNASAN_DIPERCEPAT` tanpa limit; selalu otor; §5.8 D / §12.8 F |
| Auto debet / EOD | `TERKUNCI` aturan v0.22 | Bukan jenis otor; langkah EOD + tunggak + kolek |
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
| Denda | Currency | Saat generate = **0**. Accrue di EOD (§13.2) — Phase 4B | `TERKUNCI` |
| Hari tunggak | Integer | Generate = **0**. Update di EOD (§5.8 B5) | `TERKUNCI` |
| Hari tunggak libur | Integer | Generate = **0**. Wadah mode `WADAH_TUNGGAK_LIBUR` saja | `TERKUNCI` |
| Status baris | Enum | `BEFOREDUE` \| `DUE` \| `OVERDUE` \| `PARTIAL` \| `PAID` | `TERKUNCI` |

Label UI status waktu (opsional; Collection boleh tidak tampilkan): Belum jatuh tempo | Jatuh tempo | Terlambat. Pelunasan: Sebagian | Lunas.

#### C. Aturan generate tanggal & status awal

| Aturan | Isi | Status |
|--------|-----|--------|
| Sumber tanggal | Field kredit **Tanggal Mulai / Jatuh Tempo pertama** wajib terisi sebelum Ajukan Dropping | `TERKUNCI` |
| Hari acuan (`D`) | Ambil **hari kalender** dari Tanggal Mulai / JT pertama (contoh: 31 dari 31 Jan; 29 dari 29 Feb). Acuan **tetap** untuk seluruh tenor — tidak “nyangkut” ke hari clamp setelah Februari | `TERKUNCI` |
| Baris 1 | `tgl_jatuh_tempo = Tanggal Mulai / JT pertama` | `TERKUNCI` |
| Baris k (2…n) | Bulan target = bulan JT pertama + `(k − 1)`. Coba pasang hari `D` di bulan itu. Jika hari `D` **tidak ada** di bulan target → **clamp / pukul mundur** ke **hari terakhir** bulan itu. **Bukan** pukul maju ke bulan berikutnya | `TERKUNCI` |
| Denda awal | Semua baris **0** | `TERKUNCI` |
| Status awal | Jika `tgl_jatuh_tempo > tanggal_sistem` → `BEFOREDUE`; jika `tgl_jatuh_tempo = tanggal_sistem` → `DUE`. **Belum** `PAID` / `PARTIAL`. `OVERDUE` setelah EOD jika `hari_tunggak ≥ 1` (§5.8 B6) | `TERKUNCI` |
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
| Auto debet / EOD | 4B+ | §5.8 B — langkah EOD + tunggak + kolek + snapshot |
| Accrue denda / pour di EOD | 4B+ | §13.2–13.3 (akumulasi + wadah libur) |
| Pengaturan Auto Debet | 4B | §12.10 (thresh + mode saja) |
| Pengaturan JTO + Hari Libur | 4B | §12.11 |
| Master Kolektibilitas | 4B | §12.12 |
| Collection JTO/Kolek (tanpa PTP) | 5 | §5.9 |
| Event `LOAN_DISBURSED` → jurnal | 6 | §5.10; bukan syarat Setuju |

---

### 12.8 Teller — setoran, saldo, overlimit, reversal & pelunasan (katalog Phase 4A — v0.18 / +pelunasan v0.23)

Grup sidebar **Teller** (§7): submenu **Setoran** (`TELLER_SETORAN`) + **Reversal** (`TELLER_REVERSAL`) + **Pelunasan Dipercepat** (`TELLER_PELUNASAN_DIPERCEPAT`) — **bisa diaktifkan terpisah**. Bukan submenu Proses Pinjam / Jadwal.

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
| Mapping COA tunai vs bank | `TERKUNCI` v0.26 | **Master Teller** per user (§12.14); metode tetap tercatat di 4A |
| Auto debet (langkah EOD) + tunggak + denda + kolek | `TERKUNCI` aturan | §5.8 B / §12.10–12.12 / §13.2 — UI EOD multi-close menyusul |
| Validasi keras / slip print | `DITUNDA` | — |
| Pelunasan dipercepat | `TERKUNCI` rumus v0.24 | §5.8 D / §12.8 F / §13.5 — pixel UI menyusul; coding belum |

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
| COA | Mapping **Master Teller** `SETORAN_TUNAI` / `SETORAN_TRANSFER` (per user login) | `TERKUNCI` v0.26 |

#### C. Saldo titipan (= saldo rekening kredit / kontrak)

| Aturan | Isi | Status |
|--------|-----|--------|
| Nama | **Saldo titipan** (UI & dokumen). Bukan “saldo nasabah” / “saldo kontrak” | `TERKUNCI` v0.20 |
| Granularitas | **1 saldo titipan per `loan_contract`** (= 1 rekening kredit) | `TERKUNCI` |
| Naik | Setoran POSTED (langsung atau setelah Setuju otor) | `TERKUNCI` |
| Turun | Reversal sukses (boleh negatif); auto debet di EOD; **pelunasan dipercepat** saat Setuju | `TERKUNCI` / pelunasan `ARAH` |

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
| COA | Mirror mapping setoran asal (Dr↔Cr) | `TERKUNCI` v0.26 |

**Pesan UI reversal (contoh Bahasa Indonesia):**

- List kosong: “Tidak ada setoran tanggal sistem hari ini yang dapat di-reversal.”  
- Alasan kosong: “Alasan reversal wajib diisi.”  
- Sukses: “Reversal berhasil. Saldo titipan diperbarui.”  
- Overlimit: “Nominal melebihi limit reversal. Pilih tukang otor.”  
- Sudah reverse: “Setoran ini sudah di-reversal.”  
- Lewat hari: “Reversal hanya untuk setoran tanggal sistem hari ini.”

#### F. Pelunasan dipercepat (katalog `TERKUNCI` rumus v0.24)

Grup **Teller** → submenu **Pelunasan Dipercepat** (`TELLER_PELUNASAN_DIPERCEPAT`) — aktif terpisah dari Setoran/Reversal.

##### F1. Master — Pengaturan Pelunasan Dipercepat

Menu **Master → Parameter → Pengaturan Pelunasan Dipercepat** (arah; bagian Parameter).

| Field | Aturan | Status |
|-------|--------|--------|
| Mode bunga pelunasan | Tepat **satu** dari 3 opsi (§13.5 A/B/C). **Global** — kontrak **lama & baru** ikut setting aktif (bukan snapshot Setuju dropping) | `TERKUNCI` |
| Penalty % default | Angka ≥ 0; seed **1**. Label UI: **penalty** (bukan fee) | `TERKUNCI` |

##### F2. Alur UI (gambar besar — pixel menyusul)

```
Lookup nomor rekening kredit (ACTIVE)
  → ringkas nasabah/kontrak + saldo titipan
  → tabel jadwal penuh (baris belum PAID + yang sudah PAID read-only)
  → mode bunga = dari Master (tampil, tidak pilih per transaksi)
  → input Penalty % (default Master; boleh ubah) → auto-recalc
  → breakdown: dasar angsuran | penalty | Σ denda | TOTAL
  → tombol Lunaskan (disabled jika saldo < total atau bukan ACTIVE)
  → window otor SELALU (OTOR_PELUNASAN_DIPERCEPAT)
        → Setuju → potong titipan + PAID semua eligible + PAID_OFF
        → Tolak → finish
        → Revisi → form tetap + Keterangan Otorisasi
```

Tanggal pelunasan = **tanggal sistem** (read-only).

##### F3. Aturan bisnis

| Aturan | Isi | Status |
|--------|-----|--------|
| Menu | `TELLER_PELUNASAN_DIPERCEPAT` | `TERKUNCI` |
| HAK otor | `OTOR_PELUNASAN_DIPERCEPAT` — selalu wajib; tanpa limit | `TERKUNCI` |
| Baris dihitung | Status ≠ `PAID` saja; `PARTIAL` = sisa komponen menurut mode | `TERKUNCI` |
| Syarat saldo | `saldo_titipan ≥ total_pelunasan` | `TERKUNCI` |
| Efek Setuju | Potong titipan **sekarang**; baris → `PAID`; kontrak → `PAID_OFF`; **PPKA muntahkan segera** (target 0); **tidak** tunggu EOD | `TERKUNCI` |
| Sisa titipan | Biarkan di rekening — **NOTE** refund/jurnal nanti | `NOTE` |
| Setelah lunas | Uang **masuk** titipan → gagal (**“Kredit sudah lunas”**); uang **keluar** titipan → **boleh** (§0 no.42i) | `TERKUNCI` v0.39 |
| Otor lain MENUNGGU | Boleh ada sebelum pelunasan; setelah lunas interaksi titipan baru gagal | `TERKUNCI` |
| Reversal pelunasan | **Tidak ada** | `TERKUNCI` |
| Rumus | §13.5 (`n`/`N` terkunci v0.24) | `TERKUNCI` |

##### F4. Pesan UI (contoh Bahasa Indonesia)

- Saldo kurang: “Saldo titipan tidak mencukupi untuk pelunasan dipercepat.”  
- Sukses: “Pelunasan dipercepat berhasil. Kredit lunas.”  
- Setelah lunas (uang masuk / pelunasan ulang): **“Kredit sudah lunas”**; uang keluar titipan tetap boleh (§0 no.42i)  
- Belum pilih otor / tanpa kandidat: “Pilih tukang otor pelunasan dipercepat.” / “Tidak ada tukang otor dengan hak pelunasan dipercepat.”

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
4. Ambil setting aktif **Pengaturan Auto Debet** → **snapshot** ke kontrak/rekening: `thresh_denda_pct`, `mode_denda` (§12.10) — **tanpa** urutan P/B/D  
5. Persist nomor + snapshot + generate jadwal (`hari_tunggak=0`, `hari_tunggak_libur=0`) + status `ACTIVE` + **KOL awal = 1** (MAX tunggak 0)  
6. **Bentuk PPKA awal** (§5.11) — gate 3 leaf mapping; jurnal jika target > 0

---

### 12.10 Pengaturan Auto Debet (SA) — katalog v0.22

Menu **Master → Parameter → Pengaturan Auto Debet** (bagian dari `MASTER_PARAMETER` / sub-layar Parameter).

> Hanya **mengatur default denda** untuk kontrak baru. **Tidak** menjalankan auto debet. Auto debet hanya lewat **EOD** (§5.8 B).  
> **Urutan P/B/D** → **Master Kolektibilitas** (§12.12) — bukan di layar ini.

#### A. Field layar

| Field | Tipe UI | Aturan | Status |
|-------|---------|--------|--------|
| % thresh denda | Number | Persen per hari. Seed **`0,5`**. Dipakai di rumus §13.2 | `TERKUNCI` |
| Mode denda | Dropdown | Tiga opsi di bawah (pilih **satu** untuk setting aktif) | `TERKUNCI` |

**Opsi mode denda (label UI):**

1. **Denda tergantung sisa pokok + bunga** (`SISA_PB`)  
2. **Denda full sampai pokok/bunga 0** (`FULL_SAMPAI_SALAH_SATU_NOL`) — stop jika **P=0 atau B=0**  
3. **Denda full sampai pokok & bunga 0** (`FULL_SAMPAI_KEDUANYA_NOL`) — stop hanya jika **P=0 dan B=0**

#### B. Snapshot & perubahan tengah jalan

| Aturan | Isi |
|--------|-----|
| Saat Setuju | Copy **thresh + mode** ke **rekening kredit / kontrak** |
| Ubah setting Master | **Tidak** mengubah kontrak `ACTIVE` yang sudah ada |
| Dropping berikutnya | Mengikuti setting Master yang baru |
| Yang di-freeze | `% thresh` + mode denda |
| Yang **tidak** ada di sini | Urutan P/B/D (→ kolek); mode auto/manual; jam EOD |

#### C. Pesan UI (contoh)

- Sukses simpan: “Pengaturan auto debet disimpan. Berlaku untuk kredit yang disetujui setelah ini.”  
- Info: “Urutan pemotongan pokok/bunga/denda diatur di Master Kolektibilitas.”  
- Info: “Kontrak yang sudah aktif tetap memakai thresh/mode yang di-snapshot saat Setuju.”

---

### 12.11 Pengaturan JTO & Hari Libur (SA) — katalog v0.22

Menu **Master → Parameter** — sub-layar **Pengaturan JTO** + **Hari Libur**. **Global** (langsung memengaruhi semua kontrak).

#### A. Pengaturan JTO — mode

| Field | Tipe | Aturan | Status |
|-------|------|--------|--------|
| Mode JTO | Radio / dropdown **satu** pilihan | `HITUNG_LIBUR_NORMAL` **atau** `WADAH_TUNGGAK_LIBUR` | `TERKUNCI` |

| Kode | Nama UI (arah) | Perilaku ringkas |
|------|----------------|------------------|
| `HITUNG_LIBUR_NORMAL` | Hitung tunggak di hari libur | EOD di tanggal libur: `hari_tunggak += 1` + denda 1× (jika eligible) |
| `WADAH_TUNGGAK_LIBUR` | Wadah hari tunggak libur | Selama `hari_tunggak = 0` dan EOD libur: isi `hari_tunggak_libur`; denda belum. Hari kerja pertama: **pour** + denda `n×` — §5.8 B5 |

**Ganti mode:** jika ∃ baris `hari_tunggak_libur > 0` → **tolak** dengan pesan:  
「Masih ada hari tunggak libur tidak dapat melakukan pergantian mode JTO, silahkan coba lagi setelah eod hari kerja」

#### B. Master hari libur — tiga lapisan

| Lapisan | Isi | Contoh |
|---------|-----|--------|
| **Libur fix** | Pola mingguan tetap | Sabtu+Minggu; atau Sabtu saja; atau Jumat+Sabtu+Minggu |
| **Libur tambahan** | Tanggal kalender nominal | 01-03-2026, 03-09-2026 = libur |
| **Hari masuk override** | Tanggal yang biasanya libur fix → **hari kerja** | 08-08-2026 (Sabtu) tetap masuk |

**Resolusi apakah tanggal `D` libur:**

```
jika D ada di hari_masuk_override → BUKAN libur
else jika D cocok libur_fix ATAU D ada di libur_tambahan → LIBUR
else → BUKAN libur
```

#### C. Pesan UI (contoh)

- Sukses mode JTO: “Pengaturan JTO disimpan.”  
- Blok ganti mode: pesan di atas (Bahasa Indonesia).  
- Sukses hari libur: “Pengaturan hari libur disimpan.”

---

### 12.12 Master Kolektibilitas (KOL 1–5) — katalog v0.22

Menu **Master → Parameter → Kolektibilitas** (atau sub-layar Parameter). **Global langsung** (nasabah lama & baru).

#### A. Struktur — 5 baris tetap

| Field per KOL | Aturan | Status |
|---------------|--------|--------|
| Nomor KOL | **1…5 tetap** — **tidak** bisa hapus/tambah baris | `TERKUNCI` |
| Batas hari (min–max atau IF/ELIF) | Band **MECE**: setiap bilangan `0…∞` tepat satu KOL | `TERKUNCI` |
| PPKA % | Persen pencadangan per KOL — dipakai engine §5.11 / §13.6 (**global langsung**) | `TERKUNCI` |
| Urutan pemotongan | Salah satu 6 kombinasi `P-B-D` … `D-B-P` — **sumber kebenaran** auto debet untuk kontrak di KOL ini | `TERKUNCI` |

**Seed default (MECE):**

| KOL | Hari tunggak (real) | PPKA % (seed arah) | Urutan potong (seed) |
|-----|---------------------|--------------------|----------------------|
| 1 | 0 – 30 | (isi SA) | `P-B-D` |
| 2 | 31 – 90 | (isi SA) | `P-B-D` |
| 3 | 91 – 180 | (isi SA) | `P-B-D` |
| 4 | 181 – 360 | (isi SA) | `P-B-D` |
| 5 | ≥ 361 | (isi SA) | `P-B-D` |

Evaluasi: **IF / ELIF / ELSE** berurutan (mis. cek KOL1 dulu, lalu 2, …) — yang penting hasilnya **saling eksklusif & menutup 0…∞**.

#### B. Validasi simpan

Jika kombinasi batas menyisakan **gap** atau **overlap**:

> 「Maaf kombinasi hari kolek tidak dapat menyisakan jumlah hari yang kosong」  
> (arah: tolak juga jika overlap — pesan boleh diperjelas saat UI)

#### C. Assignment KOL kontrak

```
hari_max = MAX(hari_tunggak) atas baris angsuran kontrak yang relevan
           (abaikan hari_tunggak_libur; baris PAID tidak menentukan)
KOL_kontrak = band MECE yang memuat hari_max
```

- Dihitung/di-update di **langkah (3) EOD** (§5.8 B2).  
- UI Collection: **per kontrak** (+ drill ke jadwal / laporan angsuran).  
- Auto debet langkah (1) memakai **KOL sebelum** update tunggak EOD yang sama.

#### D. Pesan UI (contoh)

- Sukses: “Pengaturan kolektibilitas disimpan. Berlaku segera untuk semua kontrak.”  
- Gap/overlap: pesan validasi di atas.

---

### 12.13 Master → Chart of Account (COA) — katalog v0.25

Menu **Master → Chart of Account** (`MASTER_COA`). Satu-satunya tempat **CRUD struktur** COA.

#### A. Field per akun

| Field | Aturan | Status |
|-------|--------|--------|
| Kode | **6 digit**; unik; setelah create **tidak** bisa diubah | `TERKUNCI` |
| Nama | Wajib isi arah; root **nama terkunci**; non-root boleh edit kapan saja | `TERKUNCI` aturan |
| Keterangan | Deskripsi fungsi akun; boleh edit kapan saja | `TERKUNCI` arah |
| Level | 1…5; root = 1; leaf = 5 | `TERKUNCI` |
| Parent | Wajib untuk level ≥ 2; harus level = current−1 | `TERKUNCI` |
| Is header / leaf | Level 1–4 = header (tidak postable); level 5 = leaf (postable) | `TERKUNCI` |
| ☐ Amortisasi | Hanya di **parent** (arah: level 2–4); jika true → semua anak mewarisi | `TERKUNCI` flag; flow biaya = **§5.12 / §12.15 H** v0.28 |
| Terpakai | Set `true` permanen saat pertama kali masuk jurnal **atau** mapping Master | `TERKUNCI` |

#### B. Root seed (wajib ada)

| Kode | Nama | Keterangan (arah) |
|------|------|-------------------|
| `100000` | ASET | Harta perusahaan (kas, bank, piutang, …) — isi L2–L5 oleh user |
| `200000` | KEWAJIBAN | Kewajiban / titipan / hutang — isi oleh user |
| `300000` | MODAL | Ekuitas pemilik — isi oleh user |
| `400000` | PENDAPATAN | Pendapatan bunga, denda, penalty, … — isi oleh user |
| `500000` | BEBAN | Beban operasional & terkait — isi oleh user |

Root: **tidak** bisa hapus, **tidak** bisa ubah kode/nama, **tidak** centang amortisasi di root bila membingungkan — amortisasi mulai parent di bawah root.

#### C. UI (dua panel)

| Elemen | Perilaku | Status |
|--------|----------|--------|
| Panel kiri — Tree | Expand/collapse; klik = pilih; cari kode/nama | `TERKUNCI` arah |
| Panel kanan — Detail | Form field di atas; path breadcrumb parent | `TERKUNCI` arah |
| Tambah Anak | Aktif jika level parent &lt; 5; kode usulan slot kosong `01`…`99` di bawah L4 | `TERKUNCI` |
| Hapus | Disabled jika terpakai — pesan: **“COA sudah pernah dipakai, tidak dapat dihapus”** | `TERKUNCI` |
| Badge | Terkunci / Header / Leaf / Terpakai | `TERKUNCI` arah |
| Picker di Master lain | Hanya tampilkan **leaf** (level 5) | `TERKUNCI` |

#### D. Contoh pembuatan (bukan seed)

```
100000 ASET
  110000 KAS
    111000 KAS TELLER
      111100 KAS TELLER
        111101 KAS TELLER 1
        111102 KAS TELLER 2
```

Mapping Debet/Kredit **bukan** di layar ini → **Master Teller** (§12.14) / **Master Kredit** (§12.15).

#### E. Pesan UI (Bahasa Indonesia — arah)

- Sukses tambah: “COA berhasil ditambahkan.”  
- Loncat level: “Buat akun induk terlebih dahulu secara berurutan.”  
- Hapus terpakai: “COA sudah pernah dipakai, tidak dapat dihapus.”  
- Slot `YY` penuh: “Nomor anak 01–99 pada induk ini sudah penuh.”

#### F. Belum di layar ini

- Saldo berjalan per COA (itu GL / neraca Phase 6)  
- (Flow amortisasi biaya kredit → **Master Kredit** §12.15 H / engine §5.12 — bukan di layar COA)  

---

### 12.14 Master → Master Teller — katalog v0.26

> **Naming (Cabang/runtime):** menu = **`MASTER_TRANSAKSI`**. Teks **Master Teller** / `MASTER_TELLER` di § ini = **usang** (historis spek). Hak overlimit terkait transaksi = **`OTOR_TRANSAKSI`** (bukan `OTOR_TELLER`). Conflict → Cabang §2 no.24 / §14 + Playbook §0.2. Isi mapping di bawah tetap acuan domain sampai diganti sesi spek terpisah.

Menu **Master → Master Teller** (`MASTER_TELLER`). Mapping COA **per user** untuk transaksi teller.

#### A. Model

| Aturan | Isi | Status |
|--------|-----|--------|
| Granularitas | **Per user** — pilih user → edit mapping user itu | `TERKUNCI` |
| Picker COA | Hanya **leaf** level 5 | `TERKUNCI` |
| Sisi Dr/Cr | User pilih bebas (tidak dipaksa root Aset = Debet, dll.) | `TERKUNCI` |
| Reversal | **Bukan** baris setting. Saat reverse: ambil mapping Setoran metode asal → **tukar Dr↔Cr**, nominal sama | `TERKUNCI` |
| Gate | Mapping dibutuhkan kosong → blok + **“COA Belum diatur”** | `TERKUNCI` |
| Auto jurnal | Ya — saat POST setoran / Setuju pelunasan / reverse sukses (§0 no.51b) | `TERKUNCI` |

#### B. Baris mapping (fix)

| Kode internal (arah) | Label UI | COA Debet | COA Kredit | Keterangan |
|----------------------|----------|-----------|------------|------------|
| `SETORAN_TUNAI` | Setoran Tunai | wajib leaf | wajib leaf | Dipakai saat metode `TUNAI` |
| `SETORAN_TRANSFER` | Setoran Transfer | wajib leaf | wajib leaf | Dipakai saat metode `TRANSFER` |
| `PELUNASAN_POKOK` | Pelunasan — Pokok | wajib leaf | wajib leaf | Nominal = komponen pokok |
| `PELUNASAN_BUNGA` | Pelunasan — Bunga | wajib leaf | wajib leaf | Nominal = komponen bunga |
| `PELUNASAN_PENALTY` | Pelunasan — Penalty | wajib leaf | wajib leaf | Nominal = komponen penalty |
| `PELUNASAN_DENDA` | Pelunasan — Denda | wajib leaf | wajib leaf | Nominal = Σ denda |

**Bukan baris:** Reversal — mirror dari `SETORAN_TUNAI` atau `SETORAN_TRANSFER` sesuai setoran asal.

#### C. UI (rekomendasi kompak — terkunci arah)

Satu layar, tanpa tab per jenis:

```
Master Teller
─────────────────────────────────────────────
User:  [ ▼ pilih user ………………… ]

Jenis transaksi              COA Debet          COA Kredit
─────────────────────────────────────────────────────────────
Setoran Tunai                [ leaf ▼ ]         [ leaf ▼ ]
Setoran Transfer             [ leaf ▼ ]         [ leaf ▼ ]
Pelunasan — Pokok            [ leaf ▼ ]         [ leaf ▼ ]
Pelunasan — Bunga            [ leaf ▼ ]         [ leaf ▼ ]
Pelunasan — Penalty          [ leaf ▼ ]         [ leaf ▼ ]
Pelunasan — Denda            [ leaf ▼ ]         [ leaf ▼ ]

ⓘ Reversal memakai mirror otomatis (Debet↔Kredit)
  dari mapping Setoran sesuai metode transaksi asal.

                              [ Batalkan ]  [ Simpan ]
```

- Ganti user di dropdown → load mapping user itu (simpan dulu jika dirty, atau konfirmasi).  
- Badge kecil per baris: **Lengkap** / **Belum** (salah satu Dr/Cr kosong).  
- Tombol Simpan: validasi semua 6 baris terisi **atau** boleh simpan parsial? → **boleh simpan parsial** (draft mapping), tetapi **transaksi** tetap di-gate per jenis yang dipakai.  

#### D. Gate transaksi (pesan)

| Transaksi | Mapping wajib (user login) | Pesan jika kosong |
|-----------|----------------------------|-------------------|
| Setoran TUNAI | `SETORAN_TUNAI` Dr+Cr | **“COA Belum diatur”** |
| Setoran TRANSFER | `SETORAN_TRANSFER` Dr+Cr | sama |
| Reversal | mapping Setoran metode asal lengkap | sama |
| Pelunasan Setuju | keempat `PELUNASAN_*` lengkap (komponen nominal 0 boleh skip jurnal baris itu, tapi mapping tetap wajib agar konsisten) | sama |

**Keputusan komponen 0:** jika nominal komponen = 0 → **tidak** buat baris jurnal untuk komponen itu; mapping tetap harus ada agar layar pelunasan bisa dibuka/Setuju tanpa kejutan. *(Alternatif longgar = hanya cek komponen > 0 — ditolak; wajib lengkap 4 pasangan.)*

#### E. Field data (arah tabel)

| Field | Keterangan |
|-------|------------|
| `user_id` | FK user |
| `mapping_code` | enum baris §12.14 B |
| `coa_debit_id` | FK leaf COA; nullable sampai diisi |
| `coa_credit_id` | FK leaf COA; nullable sampai diisi |
| `updated_at` / `updated_by` | audit ringan |

Unique `(user_id, mapping_code)`.

#### F. Belum di layar ini

- Copy mapping antar user (nice-to-have)  
- Mapping `AUTO_DEBIT`  
- Sumber dana di luar teller  

---

### 12.15 Master → Master Kredit — katalog v0.26 + PPKA v0.27 + amortisasi v0.28

Menu **Master → Master Kredit** (`MASTER_KREDIT`). Mapping COA **global** untuk **jenis biaya kredit** (dinamis + Pair 2 amortisasi) + **blok Mapping PPKA fix (3 leaf)**.

#### A. Model

| Aturan | Isi | Status |
|--------|-----|--------|
| Granularitas | **Satu set global** (bukan per user / per produk) | `TERKUNCI` |
| Isi | (1) Daftar jenis biaya: nama + Pair 1 Dr/Cr (+ Pair 2 jika mode amor); (2) **Mapping PPKA** 3 leaf fix | `TERKUNCI` v0.28 |
| Tambah | User boleh **Tambah biaya** — nama bebas | `TERKUNCI` |
| Hapus | Hanya jika jenis **belum pernah** dipakai di kredit/transaksi | `TERKUNCI` |
| Seed | **Tidak** wajib seed jenis; contoh Provisi/Admin/Transaksi = user buat sendiri | `TERKUNCI` |
| Mode amor | **Tanpa** checkbox di baris biaya — ditentukan **flag COA** Pair 1 | `TERKUNCI` v0.28 |
| Auto jurnal Pair 1 | Saat **Setuju dropping**, tiap biaya form nominal **> 0** → jurnal Pair 1 penuh | `TERKUNCI` |
| Auto jurnal Pair 2 | EOD tanggal = JTO baris ke-k → step amortisasi (§5.12) | `TERKUNCI` v0.28 |
| Mapping | **Live** — EOD/pelunasan baca Master terbaru (§0 no.52f) | `TERKUNCI` v0.28 |
| Gate biaya | Mapping Pair 1 (dan Pair 2 jika amor) kosong → **“COA Belum diatur”** | `TERKUNCI` |
| Gate titipan | Pair 1 kurangi titipan & saldo kurang → blok + **“Saldo titipan tidak mencukupi untuk biaya kredit.”** | `TERKUNCI` v0.28 |
| Gate PPKA | Ketiga leaf PPKA kosong/parsial → blok Setuju drop / EOD: **“COA Belum diatur”** | `TERKUNCI` v0.27 |

#### B. Field per jenis biaya

| Field | Aturan | Status |
|-------|--------|--------|
| Nama | Wajib; unik (case-insensitive arah) | `TERKUNCI` |
| Pair 1 — COA Debet | Leaf; wajib | `TERKUNCI` |
| Pair 1 — COA Kredit | Leaf; wajib | `TERKUNCI` |
| Pair 2 — COA Debet | Leaf; **wajib jika** Pair 1 punya persis 1 sisi amor | `TERKUNCI` v0.28 |
| Pair 2 — COA Kredit | Leaf; **wajib jika** mode amor | `TERKUNCI` v0.28 |
| Validasi Pair 1 | 0 amor OK; 1 amor → tampil Pair 2; 2 amor → **tolak simpan** | `TERKUNCI` v0.28 |
| Validasi Pair 2 | Max 1 tingkat: boleh **ulang** leaf amor yang sama dari Pair 1; sisi lain **non-amor**; tolak leaf amor **berbeda** | `TERKUNCI` v0.28 |
| Terpakai | `true` permanen setelah pertama kali masuk jurnal **atau** tersimpan di form kredit ter-post | `TERKUNCI` arah |

#### C. UI (kompak — terkunci arah)

```
Master Kredit (global)
─────────────────────────────────────────────────────────────────────────
Nama biaya     Pair 1 Debet      Pair 1 Kredit     Aksi
─────────────────────────────────────────────────────────────────────────
Provisi        [ leaf ▼ ]        [ leaf ▼ amor ]   [Hapus]
  └─ Pair 2 (pengakuan per JTO) — muncul karena Pair 1 Kredit = amortisasi
               Debet [ Biaya Provisi Amor ▼ ]   Kredit [ Pendapatan Provisi ▼ ]
Administrasi   [ leaf ▼ ]        [ leaf ▼ ]        [Hapus]
               (tanpa Pair 2 — kedua sisi non-amor)
[+ Tambah biaya]

── Mapping PPKA (fix) ──────────────────────────────────────────────────
COA Aset Pencadangan PPKA        [ leaf ▼ ]
COA Beban Pencadangan PPKA       [ leaf ▼ ]
COA Pendapatan Pemulihan PPKA    [ leaf ▼ ]

ⓘ Sumber dana dropping (kas/giro/…) & piutang kredit
  belum diatur di sini — sesi berikutnya.

                              [ Batalkan ]  [ Simpan ]
```

#### D. Relasi ke form kredit

- Form kredit / dropping memakai daftar jenis dari Master Kredit (pilih jenis + isi nominal).  
- Field admin/provisi lama (§0 no.33) → **arah:** diganti/diperluas jadi baris dinamis dari master ini (detail binding form = saat coding Phase 3/6; rumus angsuran tetap tidak berubah).  
- Nominal 0 / jenis tidak dipilih → tidak jurnal.  
- **Setuju drop** juga gate **3 leaf PPKA** lengkap + membentuk PPKA awal (§5.11) + jurnal Pair 1 biaya + cek saldo titipan bila applicable.

#### E. Ditunda (bukan di layar fix)

| Item | Catatan |
|------|---------|
| Sumber dana dropping | Multi-pilih leaf (kas khasanah / teller / giro / …) di form — sesi nanti |
| Lawan kredit diberikan / piutang | Bisa hybrid aset — sesi nanti |
| `AUTO_DEBIT` P/B/D | Phase 6 menyusul |

#### F. Pesan UI

- Sukses simpan: “Master Kredit berhasil disimpan.”  
- Hapus terpakai: “Jenis biaya sudah pernah dipakai, tidak dapat dihapus.”  
- Gate COA: **“COA Belum diatur”**  
- Pair 1 dua sisi amor: “Hanya satu COA amortisasi yang diizinkan per jenis biaya.” (arah)  
- Pair 2 leaf amor berbeda: “Amortisasi maksimal satu tingkat.” (arah)  
- Saldo titipan kurang: **“Saldo titipan tidak mencukupi untuk biaya kredit.”**

#### G. Mapping PPKA — Opsi A (`TERKUNCI` v0.27)

| Field | Arti | Status |
|-------|------|--------|
| COA Aset Pencadangan PPKA | Leaf (biasanya di bawah Aset; saldo normal **Kredit** = contra) | `TERKUNCI` |
| COA Beban Pencadangan PPKA | Leaf di bawah Beban — dipakai saat **tambah** cadangan | `TERKUNCI` |
| COA Pendapatan Pemulihan PPKA | Leaf di bawah Pendapatan — dipakai saat **kurangi**/muntahkan | `TERKUNCI` |

**Jurnal engine (bukan dipilih user per transaksi):**

| Arah | Debet | Kredit |
|------|-------|--------|
| Tambah (`delta > 0`) | Beban Pencadangan | Aset Pencadangan |
| Kurangi (`delta < 0`) | Aset Pencadangan | Pendapatan Pemulihan |

Simpan Master Kredit: ketiga leaf PPKA **boleh** masih kosong (draft), tetapi **Setuju drop** dan **EOD** wajib lengkap. Leaf yang dipilih → flag terpakai COA permanen saat pertama jurnal/mapping tersimpan (ikuti aturan §0 no.50a).

#### H. Amortisasi biaya — Pair 1 / Pair 2 (`TERKUNCI` v0.28)

Flow engine → **§5.12**. Rumus → **§13.7**.

| Topik | Aturan |
|-------|--------|
| Siapa menguasai mode | **Flag COA** saja (parent Master COA) |
| Pair 1 | Jurnal penuh saat Setuju drop |
| Pair 2 | Muncul di UI hanya jika Pair 1 punya 1 sisi amor; jurnal per JTO |
| Contoh X–Y / Y–Z | Pair 1: X (non) + Y (amor); Pair 2: Y (amor sama) + Z (non) |
| Live Master | Ubah mapping → EOD berikutnya ikut; stop amor → akui sisa sekaligus (total tetap `nominal_awal`) |
| Bukan trigger | Lunas pembayaran baris / clear P+B+D / bakidebet — **jangan** dipakai |
---

## 13. Rumus flat & denda (flat v0.6; pembulatan v0.9; denda v0.22)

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

### 13.2 Denda keterlambatan & hari tunggak (v0.22)

Untuk **setiap baris** angsuran. Dipakai **`thresh_denda`** dan **`mode_denda`** dari **snapshot** kontrak (bukan setting Master saat ini).  
Field: **`hari_tunggak`**, **`hari_tunggak_libur`** (bukan `hari_telat`).

#### A. Kapan denda masih 0 vs mulai naik

| Situasi | `hari_tunggak` | Denda |
|---------|----------------|-------|
| Hari JTO (sebelum EOD) | 0 | **0** — auto debet **boleh** |
| EOD hari JTO (hari kerja / mode normal) | → 1 | Accrue **1×** delta |
| EOD libur + mode `WADAH_TUNGGAK_LIBUR` + tunggak masih 0 | tetap 0; libur +1 | **Tidak** accrue |
| EOD pour (hari kerja pertama setelah wadah) | → `1 + libur` | Accrue **`n ×` delta**, `n = 1 + libur` (lalu libur reset 0) |
| EOD berikutnya selama tunggak > 0 | +1 | Accrue **1×** delta (meski tanggal libur) |

```
# Bukan rumus denda:
# denda ≠ dasar × thresh × hari_tunggak   (timpa — DITOLAK)

# Yang dipakai: akumulasi per EOD
delta = round_half_up( dasar × thresh/100 )
denda_baris += n * delta    # n=1 biasa; n=1+libur saat pour
```

`hari_tunggak` dipakai untuk **KOL**, status `OVERDUE`, display; **bukan** pengali total overwrite.

Detail cabang mode/libur / skip pour jika PAID → **§5.8 B5**.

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
denda_baris = denda_baris + (n × delta_denda)
```

- **Akumulasi** = nilai `denda` di **baris yang sama** ditambah (bukan baris jadwal baru; **bukan** diganti oleh `dasar × thresh × hari_tunggak`).  
- Saat pour: `n = 1 + hari_tunggak_libur` (sebelum reset); denda lama biasanya **0** karena wadah hanya terisi saat `hari_tunggak` masih 0.  
- Sisa denda setelah auto debet **tetap**; EOD hanya menambah di atas sisa itu.  

**Contoh Mode `SISA_PB`** (ilustrasi angka bulat; thresh sedemikian hingga delta = 10% dasar):

| Langkah EOD | sisa_P | sisa_B | denda | Keterangan |
|-------------|--------|--------|-------|------------|
| Accrue #1 (dasar 10.000, n=1) | 5.000 | 5.000 | **1.000** | +1000 |
| Auto debet potong 5.000 (urutan dari KOL) | **0** | 5.000 | **1.000** | denda belum terpotong |
| Accrue #2 (dasar 5.000, n=1) | 0 | 5.000 | **1.500** | +500 di atas sisa denda |

Setelah **stop** sesuai mode: `denda_baris` **tidak naik** lagi; sisa denda **tetap ditagihkan** lewat auto debet.

#### D. Perilaku lain

- Denda **per baris** (bukan digabung semua tenor).  
- Beberapa baris overdue → masing-masing punya denda / `hari_tunggak` sendiri.  
- Saat **generate** jadwal (Setuju): denda = **0**; `hari_tunggak` = **0**; `hari_tunggak_libur` = **0**.  
- Pembulatan → **§13.4**.

#### E. Snapshot angsuran post-EOD (preview backdate)

**Note:** Setelah auto debet + update tunggak/denda di satu EOD, sistem **wajib** menyimpan **snapshot tiap baris** (`installment_eod_snapshots`) terikat `eod_run` + `tanggal_sistem` yang ditutup.

Tujuan: **preview / backdate view** posisi angsuran (sisa P/B/D, status, `hari_tunggak`, `hari_tunggak_libur`, …).

- Snapshot = **salinan state setelah langkah (1)+(2)+(3)+(4) PPKA** EOD (§5.8 B2), **sebelum** maju tanggal.  
- Tidak mengganti baris live `installment_schedules`.  
- UI preview backdate = arah Phase 4B+; **aturan simpan snapshot terkunci**.

### 13.3 Kapan dihitung / di-generate

| Event | Efek | Phase |
|-------|------|-------|
| Otorisasi dropping **Setuju** | Nomor kontrak + **rekening kredit** + **snapshot** thresh/mode denda + status `ACTIVE` + generate jadwal (denda=0, tunggak=0, status BEFOREDUE\|DUE) + KOL=1 + **bentuk PPKA awal** (§5.11) | 3 / 6 |
| Preview di form Kredit | Hitung tampilan saja; **tidak** tulis `installment_schedules` | 3 |
| Setoran teller (TUNAI/TRANSFER) | Naikkan **saldo titipan**; **tidak** potong jadwal; **tidak** hitung PPKA | 4A |
| **EOD** tutup tanggal `D` | (1) auto debet → (2) tunggak/pour/denda → (3) status + KOL → (4) **PPKA** → (5) snapshot → (6) `D→D+1` | 4B+ |
| Reversal setoran | Kurangi saldo titipan (boleh negatif) | 4A |
| Pelunasan dipercepat **Setuju** | `PAID_OFF` + potong titipan + **muntahkan PPKA segera** | 4A / 6 |
| `LOAN_DISBURSED` / `TELLER_DEPOSIT` / `AUTO_DEBIT` / `PPKA_*` → jurnal | Arah accounting | 6 |
| PPKA (pencadangan) | Engine §5.11; rumus §13.6 | `TERKUNCI` v0.27 |

### 13.4 Pembulatan Rupiah (`TERKUNCI` v0.9)

| Aturan | Isi |
|--------|-----|
| Metode | **Half-up** ke **Rupiah terdekat** (0 desimal) |
| Berlaku untuk | `pokok_per_bulan`, `bunga_per_bulan`, `angsuran_per_bulan`, `denda_baris`, **`target_ppka`**, nominal jurnal PPKA |
| Koreksi tenor | Setelah bulatkan pokok baris 1…(n−1), **baris terakhir** `pokok_n = P − Σ pokok_1..(n−1)` agar Σ pokok = plafon tepat |
| Bunga | Setiap baris memakai bunga bulanan yang sama setelah pembulatan (tidak wajib Σ bunga = total teoritis kontrak di MVP; boleh revisi nanti) |

### 13.5 Pelunasan dipercepat — rumus (`TERKUNCI` v0.24)

**Definisi:**  
- **Angsuran** (untuk dasar) = **pokok + bunga** saja (**tanpa** denda).  
- **Dasar penalty** = Σ (pokok_sisa + bunga_terhitung) atas baris belum `PAID`, menurut **mode** Master aktif.  
- **Penalty** = `round_half_up(dasar × penalty_pct / 100)` — `%` dari input layar (default Master, seed 1).  
- **Total pelunasan** = `dasar + penalty + Σ denda_sisa`.  
- Pembulatan komponen → **§13.4**.

**Cutoff baris “JTO terakhir yang sudah lewat”:** baris dengan tanggal JTO ≤ **tanggal sistem**, status waktu `DUE`/`OVERDUE`/`PARTIAL` (bukan `BEFOREDUE`). Jika pelunasan pada hari JTO **sebelum EOD**, baris itu = cutoff (sudah “lewat” untuk hari itu).

#### A. Mode 1 — bunga sampai JTO terakhir yang sudah lewat

| Baris | Pokok | Bunga |
|-------|-------|-------|
| Cutoff & sebelumnya (belum PAID) | sisa penuh | sisa penuh |
| Setelah cutoff (`BEFOREDUE` seterusnya) | sisa penuh | **0** (exclude bunga) |

Lalu `dasar + penalty + Σ denda`.

#### B. Mode 2 — bunga sampai akhir kontrak

Semua baris belum `PAID`: pokok sisa + bunga sisa **penuh** (jadwal utuh).  
Lalu `dasar + penalty + Σ denda`.

#### C. Mode 3 — bunga proporsional (periode berjalan) (`TERKUNCI` v0.24)

Contoh: JTO cutoff **15 Mar 2026**, pelunasan **26 Mar 2026** (keduanya **sebelum EOD** hari itu).

| Baris | Pokok | Bunga |
|-------|-------|-------|
| Cutoff & sebelumnya | sisa penuh | sisa penuh (Maret = full) |
| **Periode berjalan berikutnya** (baris JTO berikutnya, mis. 15 Apr) | sisa penuh | **proporsional** `round_half_up(bunga_baris × n / N)` |
| Setelah periode berjalan | sisa penuh | **0** |

| Simbol | Rumus terkunci | Contoh 15→26 Mar |
|--------|----------------|------------------|
| **`n`** | `max(0, tanggal_sistem − tanggal_jto_cutoff − 1)` | `26 − 15 − 1 = **10**` |
| **`N`** | `tanggal_jto_berikutnya − tanggal_jto_cutoff` | `15 Apr − 15 Mar = **31**` |

Catatan: `n = 10` = hari di antara / EOD **setelah** hari JTO (EOD-16…EOD-25). Bukan `26−15=11`.  
Jika pelunasan **pada** hari JTO cutoff: `n = 0` → Mode 3 setara Mode 1 untuk bunga periode berjalan.  
Jika tidak ada baris JTO berikutnya (tenor habis di cutoff): tidak ada baris proporsional — hanya cutoff & sebelumnya.

#### D. Cross-check cepat

- Mode 1 = Mode 3 dengan `n = 0` (bunga periode berjalan = 0).  
- Mode 2 = semua bunga penuh, tidak peduli gap hari.  
- Denda **selalu** ditambah di luar dasar penalty (tidak kena × penalty%).

### 13.6 PPKA — rumus pencadangan (`TERKUNCI` v0.27)

Flow operasional → **§5.11**. Mapping COA → **§12.15 G**. % per KOL → **§12.12**.

#### A. Variabel

| Simbol | Arti |
|--------|------|
| `baki` | Sisa pokok outstanding (`baki_debet`) |
| `pct` | `ppka_pct` Master Kolek untuk **KOL kontrak saat ini** (%) |
| `ΣT` | Σ `nilai_taksasi` semua agunan linked kredit |
| `haircut` | `ΣT × 0,80` |
| `saldo` | `saldo_ppka_tercatat` (saldo dibukukan) |
| `target` | Cadangan yang seharusnya ada (setelah **half-up** ke Rupiah) |
| `delta` | `target − saldo` |

#### B. Hitung `target`

**Saat Setuju drop (KOL = 1):**  
`target = round_half_up(plafon × pct_KOL1 / 100)`

**Saat EOD / pelunasan (kontrak ACTIVE):**

```
jika KOL ∈ {1, 2}:
    target = round_half_up(baki × pct / 100)

jika KOL ∈ {3, 4, 5}:
    jika tidak ada ΣT yang valid (tanpa agunan / semua nilai_taksasi null-kosong):
        GAGAL → pesan taksasi (§5.11 D)  // seluruh EOD gagal
    else jika haircut ≥ baki:
        target = 0                          // muntahkan semua
    else:
        target = round_half_up((baki − haircut) × pct / 100)

jika PAID_OFF (pelunasan Setuju):
    target = 0
```

#### C. Jurnal dari `delta`

```
delta = target − saldo
jika delta == 0:  tidak buat jurnal
jika delta > 0:   Dr Beban Pencadangan | Cr Aset Pencadangan | nominal = delta
jika delta < 0:   Dr Aset Pencadangan | Cr Pendapatan Pemulihan | nominal = |delta|
lalu: saldo ← target
```

#### D. Contoh angka (ilustrasi)

Asumsi: KOL1=1%, KOL2=2%, KOL3=5%. Plafon awal 100.000.000.

| Momen | KOL | baki | Catatan | target | saldo sebelum | delta | Jurnal |
|-------|-----|------|---------|--------|---------------|-------|--------|
| Setuju drop | 1 | 100jt | plafon | 1.000.000 | 0 | +1.000.000 | Cr Aset / Dr Beban 1jt |
| EOD setelah bayar (pokok −2jt) | 1 | 98jt | | 980.000 | 1.000.000 | −20.000 | Dr Aset / Cr Pemulihan 20rb |
| EOD KOL2 | 2 | 97jt | | 1.940.000 | 980.000 | +960.000 | Cr Aset / Dr Beban 960rb |
| EOD KOL3, `haircut < baki` | 3 | 90jt | mis. ΣT×80% = 40jt → selisih 50jt × 5% | 2.500.000 | 1.940.000 | +560.000 | Cr Aset / Dr Beban 560rb |
| EOD KOL3, `haircut ≥ baki` | 3 | 90jt | ΣT×80% ≥ 90jt | 0 | (apa pun) | −saldo | muntahkan semua via pemulihan |
| EOD kembali KOL1 | 1 | 50jt | | 500.000 | (mis. 2.500.000) | −2.000.000 | Dr Aset / Cr Pemulihan 2jt |
| Pelunasan Setuju | — | 0 | PAID_OFF | 0 | sisa | −sisa | muntahkan segera |

> Selalu bandingkan ke **`saldo_ppka_tercatat` total**, bukan ke “tranche” jurnal terakhir.

#### E. Pembulatan

Ikuti **§13.4** half-up ke Rupiah penuh pada `target` (dan nominal jurnal = `|delta|` setelah itu).

### 13.7 Amortisasi biaya kredit — rumus (`TERKUNCI` v0.28)

Flow → **§5.12**. Mapping → **§12.15 H**.

#### A. Variabel

| Simbol | Arti |
|--------|------|
| `F` | `nominal_awal` biaya pada kontrak (saat Setuju drop) |
| `n` | Tenor kontrak (bulan) = jumlah step |
| `k` | Indeks step 1…n (mengikuti baris jadwal ke-k) |
| `step_k` | Nominal jurnal Pair 2 pada step k |
| `sudah` | `Σ step_1…step_{k−1}` (setelah half-up masing-masing) |
| `sisa` | `F − sudah` |

#### B. Nominal per step

```
jika k < n:
    step_k = round_half_up(F / n)
jika k = n:          // atau jurnal penutup (stop amor / pelunasan)
    step_k = F − Σ step_1…step_{n−1}
             // = sisa agar total tepat F (boleh beda dari round(F/n))
```

**Contoh:** `F = 1.000.000`, `n = 12`  
`round_half_up(1.000.000/12) = 83.333` → 11× = 916.663 → step ke-12 = **83.337**.

#### C. Kapan dihitung

| Momen | Nominal |
|-------|---------|
| Setuju drop | Pair 1 = **F** penuh (bukan step) |
| EOD `D = tgl_jto` baris k (masih mode amor) | Pair 2 = `step_k` |
| Master jadi non-amor / pelunasan Setuju | Pair 2 = **sisa** sekaligus |

#### D. Pembulatan

Half-up ke Rupiah penuh (§13.4). **Invariant:** `Σ semua jurnal Pair 2 (step + penutup) = F` tepat.

---

## 14. Sanity check draft v0.28 (siap handoff dokumen)

Ringkasan uji konsistensi **dokumen** sebelum coding. **Verdict: v0.28 koheren** untuk otorisasi + limit + reversal + penomoran + rekening + setoran + auto debet + JTO/libur/kolek + pelunasan + **COA master** + **Master Teller / Master Kredit** + **PPKA** + **amortisasi biaya kredit** — **sumber dana drop / AUTO_DEBIT mapping / UI EOD multi-close / detail UI Collection JTO** menyusul — **coding belum mulai** sampai diminta.

### 14.1 Yang sudah koheren

| Area | Cek |
|------|-----|
| Lingkup | Putusan luar → nasabah → kredit → dropping + otorisasi → jadwal → teller/**saldo titipan**/reversal/**pelunasan** → EOD(auto debet+**amortisasi biaya**+tunggak+denda+kolek+**PPKA**) → collection → accounting. Agunan paralel/boleh nanti. |
| Produk | Kendaraan + flat p.a. + tenor bulan. |
| Nasabah | Perorangan, wizard 4 step; **1 nasabah : banyak kredit**. |
| Agunan | §12.3; **1 kredit : banyak agunan**; tanpa GPS; bukan syarat dropping; **Σ taksasi** dipakai PPKA KOL 3–5. |
| Otorisasi | Window pilih tukang otor; Setuju/Tolak/**Revisi**; HAK ≠ menu; Limit User; dropping & **pelunasan** tanpa limit. |
| Jadwal tanggal | Hari anniversary JT pertama + **clamp akhir bulan** (§12.7 C). |
| Penomoran | `{KODE}` bebas + `{PREFIX}` **digit saja** (seed `01`); kunci setelah nomor pertama. |
| Teller 4A | Lookup rekening → TUNAI/TRANSFER + keterangan + tanggal **sistem** → **saldo titipan**; Reversal tanggal sistem; **Pelunasan dipercepat** + muntahkan PPKA + sisa amor. |
| Auto debet / tunggak / denda / kolek | EOD: auto debet (urutan **KOL**) → **amortisasi biaya (JTO)** → tunggak/pour/denda → update KOL; mode JTO + hari libur; snapshot thresh/mode saja; §5.8 B / §12.10–12.12 / §13.2. |
| **Amortisasi biaya** | §5.12 / §12.15 H / §13.7; Pair 1+2; trigger JTO; live Master; max 1 tingkat |
| **PPKA** | §5.11 / §13.6; mapping 3 leaf Master Kredit; EOD langkah (5); gate COA + taksasi KOL3–5; jurnal hanya delta ≠ 0 |
| Pelunasan | Master global mode+penalty; selalu otor; Setuju → `PAID_OFF` langsung + PPKA + sisa amor; rumus `n`/`N` **terkunci** §13.5 |
| COA + mapping | Struktur §12.13; **Master Teller** per user §12.14; **Master Kredit** biaya + Pair 2 amor + **PPKA** §12.15; auto jurnal; gate **“COA Belum diatur”** |
| Tanggal sistem | EOD manual; multi-close; gagal = tanggal tetap; aturan libur terkunci; UI beruntun menyusul. |
| Stack / UI | Satu pusat; monorepo; session cookie; Ant Design; MotoKredit; §7. |
| Phase | 1→2→3→4A→4B (EOD+amor+tunggak+kolek+PPKA)→5 Collection→6; sumber dana drop & UI EOD menyusul. |

### 14.2 Utang ringan (non-blocker)

| No | Temuan | Saran |
|----|--------|-------|
| 1 | Pixel panel 3-tombol di login tukang otor | Diperjelas kemudian (§0 no.11i) |
| 2 | UI EOD multi-close beruntun (1 klik + progress per hari) | Sesi EOD (§0 no.43) |
| 3a | Sumber dana dropping + piutang/hybrid + `AUTO_DEBIT` mapping | §0 no.52d — sesi berikutnya |
| 4 | Detail flow UI layar Collection JTO | Menyusul Phase 5 |
| 5 | Histori Pengaturan | Note terakhir (§0 no.49) |
| 6 | Binding form kredit ↔ jenis biaya Master Kredit (pixel) | Saat coding Phase 3/6 |
| 7 | Hard-validasi field | Fase setelah UI |
| 8 | WebSocket vs polling popup | Pilih saat coding Phase 3 |
| 9 | Self-authorize diizinkan | Maker–checker = DITUNDA |
| 10 | Sisa titipan setelah `PAID_OFF` | NOTE — refund/jurnal nanti |
| 11 | Pixel UI pelunasan | Diperjelas kemudian (§12.8 F) |

### 14.3 Happy-path yang harus jalan (smoke ujung-ke-ujung)

```
SA login → Setting Penomoran + Master Parameter
   → Pengaturan Auto Debet + Pengaturan JTO + Hari Libur + Kolektibilitas
   → Pengaturan Pelunasan Dipercepat (mode + penalty %)
→ buat user + menu + HAK + Limit User
→ Master COA (flag amortisasi parent) + Master Teller + Master Kredit (biaya ± Pair 2 + PPKA)
→ [Phase 2] nasabah
→ [Phase 3] kredit → Dropping → Setuju
   → ACTIVE + no. kontrak + rekening + jadwal + snapshot thresh/mode + KOL=1
   → PPKA awal + jurnal Pair 1 biaya (amor mulai JTO baris 1)
→ [Phase 4A] Teller setoran → saldo titipan naik; reversal OK
→ [Phase 4A] Pelunasan dipercepat (bila saldo cukup) → otor → PAID_OFF + muntahkan PPKA + sisa amor
→ [Phase 4B] EOD tutup tanggal D
   → auto debet → amortisasi biaya (jika D=JTO) → tunggak/pour/denda → update KOL → PPKA → snapshot → D+1
```

### 14.4 Rekomendasi untuk agent berikutnya

1. Sumber kebenaran: **dokumen ini (v0.28)** + overview sync.  
2. **Jangan code** sampai user minta scaffold Phase 1 eksplisit.  
3. Phase 1–4A tetap; Phase 4B ikut §5.8 B / §12.10–12.12 / §13.2 + **PPKA §5.11/§13.6** + **amortisasi §5.12/§13.7**; Phase 6 COA + mapping ikut §5.10 / §12.13–12.15.  
4. Sesi dokumen berikutnya: **sumber dana dropping / piutang hybrid / `AUTO_DEBIT` mapping** — atau UI Collection JTO.  
5. Coding Phase 1 (saat diminta): seed HAK pelunasan + menu terkait + slot menu `MASTER_TELLER` / `MASTER_KREDIT`; **jangan** bangun pohon COA penuh di Phase 1 (seed root COA = Phase 6 / saat `MASTER_COA`).  
6. Jangan bangun KPI home / fitur Laporan / GPS / hard-validasi.  
7. Jangan buat file MD menu terpisah.  
8. **Jangan** mengaitkan amortisasi biaya ke lunas pembayaran baris — trigger = **JTO** saja.  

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
| 0.20 | 2026-09-24 | **Auto debet + denda + EOD minimal:** auto debet = langkah EOD; **saldo titipan**; Auto Debet (urutan P/B/D, thresh, 3 mode) + snapshot; tanggal sistem + multi-close; *(urutan → kolek di v0.22; hari libur dikunci v0.22)* |
| 0.21 | 2026-09-24 | **Koreksi denda + snapshot angsuran:** akumulasi `denda += delta` (bukan timpa × hari_telat); snapshot angsuran post-EOD; sync overview |
| 0.22 | 2026-09-25 | **JTO + hari libur + hari tunggak + kolek:** `hari_tunggak`/`hari_tunggak_libur`; 2 mode JTO global; master hari libur; KOL1–5 MECE + PPKA% + urutan potong = sumber auto debet; Auto Debet snapshot hanya thresh+mode; `BEFOREDUE`; EOD auto debet→tunggak/pour→KOL; blok ganti mode jika wadah libur; §0/§5.8–5.9/§6–§9/§12.7/§12.10–12.12/§13/§14 + overview. **PPKA flow** & UI Collection JTO menyusul |
| 0.23 | 2026-09-25 | **Pelunasan dipercepat (arah/note):** menu Teller `TELLER_PELUNASAN_DIPERCEPAT`; HAK `OTOR_PELUNASAN_DIPERCEPAT` (selalu otor, tanpa limit); Master global mode bunga 1/2/3 + penalty % default; label **penalty**; UI override %; rumus §13.5; Setuju langsung `PAID_OFF` + potong titipan; blok “Kredit sudah lunas”; tanpa reversal; OPEN `n` 10 vs 11; sync §0/§5/§7/§8/§9/§12.6/§12.8 F/§13.5/§14 + overview |
| 0.24 | 2026-09-25 | **Kunci rumus pelunasan:** `n = max(0, tgl_sistem − tgl_jto − 1)` (contoh 15→26 = **10**); `N = tgl_jto_berikutnya − tgl_jto_cutoff`; §13.5 `TERKUNCI`; sync overview |
| 0.25 | 2026-09-25 | **COA / Chart of Account:** root `100000 ASET`…`500000 BEBAN` terkunci; 5 level wajib; hanya leaf postable; seed hanya root; hapus hanya belum terpakai; nama+ket boleh edit; amortisasi = flag parent; Dr/Cr di Master mapping (bukan sifat root); neraca `A=K+M`; UI tree 2 panel; menu `MASTER_COA`; §0 no.50–50g / §5.10 / §7 / §12.13 / §14 + overview. **Master Teller/Kredit** menyusul |
| 0.26 | 2026-09-25 | **Master Teller + Master Kredit:** Teller **per user** (Setoran TUNAI/TRANSFER + Pelunasan Pokok/Bunga/Penalty/Denda; Reversal = mirror); Kredit **global** jenis biaya dinamis + Dr/Cr; auto jurnal; gate **“COA Belum diatur”**; sumber dana drop / piutang hybrid ditunda; menu `MASTER_TELLER` / `MASTER_KREDIT`; §0 no.51–52d / §5.10 / §7 / §12.14–12.15 / §14 + overview |
| 0.27 | 2026-09-25 | **PPKA (pencadangan) terkunci:** bentuk saat Setuju drop; EOD langkah (4) setelah KOL; `target` vs `saldo_ppka_tercatat`; jurnal hanya delta ≠ 0; KOL1–2 = baki×%; KOL3–5 = (baki−ΣT×80%)×% atau target 0 jika haircut ≥ baki; Σ taksasi semua agunan; pelunasan muntahkan segera; Master Kredit **3 leaf fix** (Opsi A); gate COA generik + pesan taksasi; EOD gagal global; half-up; §0 no.52e–53 / §5.8 B / §5.11 / §12.12 / §12.15 G / §13.6 / §14 + overview |
| 0.28 | 2026-09-25 | **Amortisasi biaya kredit terkunci:** mode dari flag COA saja (tanpa checkbox Master Kredit); Pair 1 drop + Pair 2 per JTO; max 1 tingkat (X–Y / Y–Z); trigger = tanggal JTO EOD (**bukan** lunas bayar); libur tetap jurnal bertanggal JTO; mulai amor bulan depan; half-up + step terakhir = sisa; mapping **live** (stop amor → akui sisa; total = F); pelunasan akui sisa; gate titipan; EOD langkah (2) amor lalu renumber PPKA jadi (5); §0 no.50b/52a–52f/54 / §5.8 B2 / §5.12 / §12.13 / §12.15 H / §13.7 / §14 + overview |
| 0.29 | 2026-11-17 | **Rename produk:** file `BLUEPRINT-CORE-XENTRIX.md` (ex Sistem Kredit); UI **Xentrix CORE**; §0 no.36/55–57 keluarga produk + menu Lisensi CORE\|EDGE\|BRANCH + gate EDGE; companion EDGE/Cabang/HQ. Domain kredit v0.28 **tidak** diubah |
| 0.30 | 2026-11-17 | **Pointer Cabang v0.2:** §0 no.22/22a/22b/36 mengarah ke pola penomoran + COA/RAK multi-cabang di `BLUEPRINT-CABANG-XENTRIX.md`. Runtime MVP tetap satu pusat sampai coding cabang; **versi app tidak di-bump** |
| 0.31 | 2026-11-18 | **Pointer Cabang v0.3:** §0 no.36 → user home cabang + Kehadiran multi-titik + Denah nearest + inventaris dampak CORE; transaksi/jurnal RAK detail tetap ditunda di companion Cabang |
| 0.32 | 2026-11-18 | **Pointer Cabang v0.4:** §0 no.22b/36/56 — Lisensi BRANCH murni redeem; Master Operasional → Cabang untuk nama/aktif/nonaktif |
| 0.33 | 2026-11-18 | **Pointer Cabang v0.5:** §0 no.36 — COA satu pohon + tag jurnal `kode_cabang`; RAK leaf per unit; resolve transaksi per menu di companion Cabang §13 |
| 0.34 | 2026-11-18 | **Pointer Cabang v0.6:** §0 no.36 — §13.1 Setoran + §13.2 Penarikan terkunci (Master Transaksi; home × norek; RAK 4 baris lintas) |
| 0.35 | 2026-11-18 | **Pointer Cabang v0.7:** §0 no.36 — §13.3 Pemindahbukuan terkunci (tag norek sumber×tujuan; created_by = user posting) |
| 0.36 | 2026-11-18 | **Pointer Cabang v0.8:** §0 no.36 — §13.4 Pendapatan + §13.5 Biaya (rezim tunai/home vs titipan seperti PB) |
| 0.37 | 2026-11-18 | **Pointer Cabang v0.9:** §0 no.36 — §13.6 Ledger Lokal (M:M + RAK auto net-per-cabang) |
| 0.38 | 2026-11-18 | **Pointer Cabang v0.10:** §0 no.36 — §13.7 Reversal (mirror penuh tag+RAK; pengaju asal; semua jenis) |
| 0.39 | 2026-11-18 | **Wipe Manual Debet** (§0 no.42h) + **EOD closeout lunas alami** (§0 no.43a / B2 `1b`) + **PAID_OFF titipan** masuk tolak / keluar boleh (§0 no.42i). Pointer Cabang **v0.14** §13.11. **Versi app tidak di-bump** |
| 0.40 | 2026-11-19 | **Pointer Cabang v0.15** §13.12 + §0 no.43b + B2 gate A/B/C: tag EOD wajib diisi coding; Gate A null tag di mana pun; neraca per cabang + konsolidasi; SOD pour per tag. **Versi app tidak di-bump** |
| 0.41 | 2026-11-19 | **Pointer Cabang v0.16** §16 CIF + §17 Master Laporan (scope/filter; BEBAS nasabah; TERBATAS termasuk Kehadiran). §0 no.36 sync. **Versi app tidak di-bump** |
| 0.42 | 2026-11-19 | **Pointer Cabang v0.17** §18 kerangka filter UI (Keseluruhan/Semua Cabang; `000` atas; RAK eliminasi bila tampil). §0 no.36 sync. **Versi app tidak di-bump** |
| 0.43 | 2026-11-19 | **Pointer Cabang v0.18** §19.1 pixel Laporan Jurnal. §0 no.36 sync. **Versi app tidak di-bump** |
| 0.44 | 2026-11-19 | **Pointer Cabang v0.19** §19.2–§19.4 pixel Neraca / LR / BB. §0 no.36 sync. **Versi app tidak di-bump** |
| 0.45 | 2026-11-20 | **Pointer Cabang v0.20** §18/`000` + §19.0 pola operasional. §0 no.36 sync. **Versi app tidak di-bump** |
| 0.46 | 2026-11-20 | **Pointer Cabang v0.21** §19.5–§19.7 Inventaris/BDD/Rincian ABA. §0 no.36 sync. **Versi app tidak di-bump** |
| 0.47 | 2026-11-20 | **Pointer Cabang v0.22** §19.8–§19.10 batch laporan/list + Kehadiran CORE. §0 no.36 sync. **Versi app tidak di-bump** |
| 0.48 | 2026-11-20 | **Persediaan spek terkunci v0.1** — companion `BLUEPRINT-PERSEDIAAN-XENTRIX.md`; §0 no.36a; Cabang §17.3 TERBATAS + `PERSEDIAAN`. **Versi app tidak di-bump** |
| 0.49 | 2026-11-20 | **Pointer Cabang v0.23** §19.12 Laporan Collector TERBATAS + EDGE **v0.19** §2.14 sync Kehadiran multi-cabang. §0 no.36 sync. **Versi app tidak di-bump** |