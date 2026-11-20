# Blueprint MVP — Xentrix EDGE

> **Status:** Draft **v0.19** — sumber kebenaran modul **Xentrix EDGE** + **§2.14 sync Kehadiran multi-cabang** + pointer Cabang **Laporan Collector**  
> **Tanggal:** 20 November 2026  
> **Kedalaman:** Blueprint ringkas + **Lisensi EDGE** + topologi Core/Edge + BAP + Foto Agunan / Model AI + Laporan BAP / Master Pengajuan Kr + **Master Lainnya** + User Edge (Menu Core|Edge) / login / gate wajah + Absensi / Kehadiran + Denah Lokasi + Debt Collector + **Otorisasi Web Edge (§5 terkunci)** + **§6 Lab / simulasi / Cloudflare / multi-cabang**  
> **Referensi:** Companion dari `BLUEPRINT-CORE-XENTRIX.md` (sistem induk **Xentrix CORE**)  
> **Bentuk dokumen:** **satu file `.md` ini** (segment jelas) — jangan pecah menu ke file MD baru kecuali nanti disepakati  
> **Nama produk UI:** **Xentrix EDGE** (PWA / web lapangan). Induk kantor = **Xentrix CORE**.  
> **Platform Edge:** **Web** (React responsive) — dipakai di HP / desktop lewat browser. Bukan native mobile app kecuali disepakati nanti.  
> **Induk:** Satu **ekosistem Xentrix**, **dua zona** (CORE offline + EDGE online). Bukan merek terpisah.  
> **SKU / lisensi:** EDGE = **satu paket berbayar** (tidak dipecah BAP/Absensi/Collector/Otorisasi). **Tanpa trial** — hanya CORE yang punya trial.  
> **Dokumen terkait:** `BLUEPRINT-CABANG-XENTRIX.md` (Cabang **v0.23** — §7–§8 + Laporan Collector §19.12) · `BLUEPRINT-HQ-XENTRIX.md` (Xentrix HQ = issue key internal).  
> **Playbook coding:** `PLAYBOOK-IMPLEMENTASI-XENTRIX.md` (Section 2–8 EDGE dulu; lalu Cabang; HQ akhir).  
> **Nama file lama:** `BLUEPRINT-HP-XENTRIX.md` (diganti → dokumen ini).  
> **PDF:** bila ada `BLUEPRINT-HP-XENTRIX.pdf` = artefak lama; **sumber kebenaran = file `.md` ini**.

---

## 0. Keputusan yang sudah dikunci


| No  | Topik                             | Keputusan                                                                                                                                                                                                                                                                                                                                                                |
| --- | --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| 1   | Hubungan ke sistem induk          | **Satu ekosistem Xentrix, dua zona:** **CORE** (kantor, offline) + **EDGE** (lapangan, online). Bukan “satu DB publik”                                                                                                                                                                                                                                                   |
| 2   | Bahasa dokumen & UI               | **Bahasa Indonesia penuh**                                                                                                                                                                                                                                                                                                                                               |
| 3   | Kedalaman dokumen                 | **Blueprint ringkas** — detail per modul dibahas satu per satu                                                                                                                                                                                                                                                                                                           |
| 4   | Stack (arah)                      | Mengikuti induk di masing-masing zona: **Backend** Java + Spring Boot (Maven) · **DB** PostgreSQL · **UI** React + Vite + Ant Design · **Auth** session cookie **per zona** (akun Edge ≠ otomatis = sesi Core)                                                                                                                                                           |
| 5   | Bentuk dokumen                    | **Satu file blueprint ini** (tersegmentasi)                                                                                                                                                                                                                                                                                                                              |
| 6   | Sumber kebenaran modul EDGE       | **Dokumen ini (versi header)** · bentrok dengan chat lama / nama “HP Xentrix” = diabaikan                                                                                                                                                                                                                                                                                |
| 69  | Nama produk                       | Kantor = **Xentrix CORE**. Lapangan/PWA = **Xentrix EDGE**. Bukan “HP Xentrix” / MotoKredit sebagai nama produk modul                                                                                                                                                                                                                                                     |
| 70  | Lisensi EDGE                      | **Berbayar, tanpa trial.** Input **hanya di CORE** (`Pengaturan → Lisensi` tab **EDGE**). Prefix token **`EDGE-`**. Syarat: **CORE sudah UNLOCKED**. Satu CORE ↔ **satu** Edge (satu URL). Jumlah user Edge **tidak** dibatasi lisensi. Detail → **§0.3**                                                                                                              |
| 71  | Paket fitur EDGE                  | **Satu paket** — BAP + Absensi/Kehadiran + Denah (Core) + Collector + Otorisasi Web Edge + sync terkait. **Tidak** dijual per-submodul                                                                                                                                                                                                                                   |
| 72  | Gate UI/API tanpa Lisensi EDGE    | Menu/fitur terkait Edge di CORE **di-hide** (bukan abu-abu). API terkait **ditolak**. Checklist Kredit & Scoring **tetap CORE** (tidak di-gate EDGE). Daftar hide → **§0.3**                                                                                                                                                                                              |
| 73  | VPS tanpa Lisensi EDGE            | VPS Edge **boleh** dipasang kapan saja. Tanpa lisensi di CORE: job push/pull **mati**; fitur CORE terkait Edge tidak tampil. Cukup gate di CORE + sync off (MVP)                                                                                                                                                                                                          |
| 74  | Modularisasi deploy               | **Satu folder** paket Xentrix di PC kantor; modul dipisah boundary kode/lisensi agar tidak tabrakan. Custom per-company **bukan** jalur utama                                                                                                                                                                                                                            |
| 7   | Topologi deploy                   | **Core** = PC server kantor (**tidak** diekspos ke internet publik). **Edge** = **VPS terpisah** (budget; beban ringan, concurrent ≈ **≤ 5** user). **Cloudflare** = pintu depan Edge (DNS / HTTPS / WAF / rate limit) — **bukan** cPanel shared hosting                                                                                                                 |
| 8   | Hosting Edge                      | **VPS** (Docker atau proses app langsung). Stack Spring/React/Postgres **tidak** mengandalkan cPanel                                                                                                                                                                                                                                                                     |
| 9   | Sync Core ↔ Edge                  | Data lapangan (mis. BAP + foto) masuk **Edge dulu**, lalu **Core pull** terjadwal / manual. Core **tidak** membuka port publik ke internet                                                                                                                                                                                                                               |
| 10  | Keamanan zona                     | Edge hanya menyimpan **data staging / field** yang diperlukan. Core tetap sumber kebenaran kredit, teller, GL, nasabah penuh                                                                                                                                                                                                                                             |
| 11  | Urutan draft modul                | Domain BAP sudah terkunci. **Implementasi runtime Edge:** User/login/push → Absensi (wajah) → BAP Edge → pull Core → … Denah / DC / Otorisasi Web                                                                                                                                                                                                                        |
| 12  | Skala Edge MVP                    | Optimasi untuk concurrent rendah (≤ 5). Jangan over-engineer cluster / microservices                                                                                                                                                                                                                                                                                     |
| 13  | BAP — zona isi                    | Isi & upload hanya di **Edge**; paket **independen** (tidak wajib link kredit/agunan di MVP)                                                                                                                                                                                                                                                                             |
| 14  | BAP — submit Edge                 | **Online-only**; **tidak ada DRAFT**; setelah post **tidak bisa edit** di Edge (koreksi = BAP baru / **nonaktif** di Core)                                                                                                                                                                                                                                               |
| 15  | BAP — validasi Edge               | Hanya **Nama Debitur** wajib; field lain & foto boleh kosong                                                                                                                                                                                                                                                                                                             |
| 16  | BAP — foto Edge                   | Satu batch multi-upload; hard max **250 KB**/file setelah normalize **JPEG**; jumlah file **tidak dibatasi**; HEIC ditolak atau dikonversi (lihat §1.6)                                                                                                                                                                                                                  |
| 17  | BAP — jam Edge                    | Timestamp = **jam server Edge**; target zona tampilan **WIB**; VPS wajib NTP (lihat §1.3.1)                                                                                                                                                                                                                                                                              |
| 18  | BAP — transfer                    | **Core pull** outbound HTTPS ke Edge (inbound Core tetap tertutup); firewall allowlist domain Edge                                                                                                                                                                                                                                                                       |
| 19  | BAP — jadwal pull                 | Default **setiap 5 menit** + **Tarik sekarang** di **Pengaturan → Jadwal Otomatisasi** (user yang punya menu)                                                                                                                                                                                                                                                            |
| 20  | BAP — antrian sync                | **Satu worker serial** — job selesai dulu baru job berikut (BAP + job sync lain nanti)                                                                                                                                                                                                                                                                                   |
| 21  | BAP — retry                       | Auto-retry gagal **maks 2×**; lalu tunggu **Tarik sekarang**; tetap `IMPORT_FAILED` sampai sukses                                                                                                                                                                                                                                                                        |
| 22  | BAP — gagal file                  | **Gagal satu = gagal seluruh batch**; retry mengulang **semua** file                                                                                                                                                                                                                                                                                                     |
| 23  | BAP — auth pull MVP               | **API key** + URL Edge di Pengaturan Core; mTLS opsional nanti                                                                                                                                                                                                                                                                                                           |
| 24  | BAP — menu Core                   | **Pengajuan Kredit → BAP** (`PENGAJUAN_BAP`, `/pengajuan/bap`); tab **Laporan BAP** | **Foto Agunan** (pola Master Pembukuan)                                                                                                                                                                                                                                            |
| 25  | Foto Agunan — AI                  | Model di **Pengaturan → Model AI → tab Foto Agunan**; training hanya hari bisnis **CLOSED** (setelah EOD, sebelum SOD)                                                                                                                                                                                                                                                   |
| 26  | Foto Agunan — cek ulang           | Jadwal **Cek Ulang Model AI Foto Agunan**: default tiap **10 menit**, jendela **Y = 3 hari kerja**; max **3** upaya lalu **FINAL**                                                                                                                                                                                                                                       |
| 27  | Laporan BAP — Core                | Tab teks saja (§1.5 tanpa Taksasi Bank); create/edit; **tanpa delete** → **nonaktif** (cascade Foto Agunan); PDF + nomor saat cetak pertama — detail **§1.10**                                                                                                                                                                                                           |
| 28  | Master Pengajuan Kr               | Child **Master** (tabs ala Master Pembukuan); tab = setting cetak **Laporan BAP** (grup mapping MECE + kota + Disetujui). **Tidak** lagi memuat setting Collector (pindah ke Master Lainnya — §4.3)                                                                                                                                                                     |
| 29  | User Edge — sumber                | User dibuat/dikelola di **Core** (Pengaturan user); Edge **tidak** create user sendiri                                                                                                                                                                                                                                                                                   |
| 30  | User Edge — kredensial            | Username + **password hash sama Core**; Core **push** ke Edge (bukan Edge pull ke Core)                                                                                                                                                                                                                                                                                  |
| 31  | User Edge — Akses Edge            | Toggle per user di Core, **default ON**; OFF = kill-switch (HP hilang / cabut akses) → Edge tolak login                                                                                                                                                                                                                                                                  |
| 31a | User Edge — menu per modul        | Pengaturan user: **2 tab — Menu Core \| Menu Edge**. Menu Edge: `EDGE_ABSENSI` · `EDGE_BAP` · `EDGE_COLLECTOR` · `EDGE_OTORISASI` · … (**default OFF**). Tanpa grant → tab/API Edge ditolak. Push `edge_menu_codes` bersama user — §0.2 / §4.4                                                                                                                                 |
| 67  | Otorisasi Web Edge                | Semua jenis otor Core boleh lewat Edge. Dual jalur Core/Edge; HAK+limit sama; Edge = antrian pending saja (history Core). Queue otor **async terpisah** dari job sync lain. Poll ~10 dtk hanya saat pending aktif. Race: Core menang. Email SMTP dari Core; deep link = **gate verifikasi wajah** dulu baru Otorisasi — §5 |
| 68  | Otorisasi Email                   | **Master → Master Lainnya → Otorisasi Email**: master ON/OFF + 4 child (request/status × Core/Edge). Tanpa Menu Edge otor → email Edge auto off. SMTP teknis di Pengaturan — §5 |
| 32  | User Edge — push kapan            | **Jadwal** + **manual run** di Jadwal Otomatisasi; **segera** saat ganti/reset password, toggle Akses Edge, **ubah menu Edge**, user nonaktif/aktif                                                                                                                                                                                                                      |
| 57  | DC — assignment                   | **Tidak ada** assign per petugas. Pool bersama: siapa pun ber-menu **Collector** di Edge melihat **semua yang lolos filter Master Collector** (yang di-push)                                                                                                                                                                                                             |
| 58  | DC — sumber pool                  | Filter di **Master → Master Lainnya → tab Collector** (blok Pool): `hari tunggak >= X` + checkbox KOL **L / DPK / KL / D / M**. Default: **X=1**, KOL **DPK · KL · D · M** (tanpa L). CIF masuk pool jika **≥1 norek** lolos filter. Core **push** ke Edge — §4.3                                                                                                      |
| 59  | DC — MVP scope                    | Semua slice Collector **terkunci**: (1) feedback + Laporan Collector · (1b) Gmap · (2) Angsuran JTO · (3) **Pantau** (Cek Setoran / Cek NPL) — §4                                                                                                                                                                                                                      |
| 60  | DC — unit kerja                   | **Per CIF / nasabah** (bukan per norek). Label pilih: `Nama - NOREK1 NOREK2…` = semua norek **aktif** (belum lunas / belum tutup). Cari by nama / potongan norek                                                                                                                                                                                                         |
| 61  | DC — feedback                     | Jenis: **Telepon · Kunjungan · SP** (SP = flag/hitung saja, tanpa nomor surat). Keterangan **wajib** max **500**; tanggal = **auto submit** (jam Edge); **tanpa** janji bayar. Foto **opsional 1× ≤100 KB** (satu paket dengan feedback). Online-only; tidak edit setelah kirim; Core pull. Edge setelah pull: hapus synced, **retain latest** saja (+ fotonya jika ada) |
| 62  | DC — Laporan Collector            | **Pelaporan → Laporan Collector**: list 1 row/CIF (≥1 feedback); kolom count Telepon/Kunjungan/SP; filter; double-click → semua feedback CIF **sort descending**. Excel list (ikut filter); PDF list = semua feedback row-per-row (ikut filter); PDF detail = semua feedback CIF itu. Immutable setelah pull                                                             |
| 63  | DC — Pantau (ex-bell)             | Edge: icon **Pantau** (`AlertOutlined`, tanpa badge). Radio **Cek NPL** \| **Cek Setoran** (satu aktif; default **Cek NPL** jika keduanya ON). Setting di Master Lainnya. Kedua OFF → Pantau **hilang**. List bersama semua Collector; **snapshot push**; grain **per norek** — §4.8 |
| 64  | DC — Gmap di Edge                 | Setelah CIF dipilih: tombol **Gmap** (+ icon pin jika ada). Dropdown titik Denah **aktif** yang punya **lat/lng** (DOMISILI · TEMPAT TINGGAL · TEMPAT KERJA · tambahan). Foto opsional (push ≤25 KB). Tap **label** → pin Google Maps; tap **gambar** → popup ~80% layar (tanpa zoom). Tanpa lat/lng → abaikan baris. Tanpa PNG Static / tanpa Google API di Edge — §4.5 G |
| 65  | DC — Angsuran di Edge             | Setelah CIF dipilih: tombol **Angsuran**. Satu layar scroll: header Nama · No HP · Alamat (DOMISILI, fallback KTP) → per **norek lolos filter pool** section + tabel kolom sama tab **JTO** Laporan Angsuran Core. Data **snapshot push** Core→Edge. Read-only; tanpa export Edge MVP — §4.7 |
| 66  | Master Lainnya                    | Child **Master → Master Lainnya**; tab **Collector** (pool + Cek Setoran + Cek NPL) + tab **Otorisasi Email**. Setting Collector **di sini** (bukan Master Pengajuan Kr) — §4.3 / §4.8 / §5 |
| 33  | Edge — login                      | **Sekali per HP/browser**; cache kredensial/sesi login **permanen** sampai logout / clear data / kill-switch                                                                                                                                                                                                                                                             |
| 34  | Edge — gate fitur                 | Bukan absen masuk. Tiap **buka aplikasi**: **verifikasi wajah sukses sekali** → unlock menu yang **di-grant** di Core (`EDGE_`*); tanpa grant = tab tidak muncul                                                                                                                                                                                                         |
| 35  | Edge — wajah                      | Embedding & verify di **VPS Edge**; stack MVP **face-api.js** (threshold longgar); enroll jika belum; **re-enroll hanya reset SA di Core**                                                                                                                                                                                                                               |
| 36  | Edge — batas hari                 | Kalender **WIB**; lewat **00:00** = hari baru (absensi & wajib verifikasi wajah ulang jika sesi UI masih terbuka)                                                                                                                                                                                                                                                        |
| 37  | Absensi — gate vs aksi            | Verify wajah unlock menu; **Absen masuk/pulang** = aksi terpisah setelah unlock                                                                                                                                                                                                                                                                                          |
| 38  | Absensi — masuk/pulang            | Masuk **sekali**/hari; lalu tombol jadi Pulang; pulang **boleh berkali** (replace jam); wajib punya keduanya untuk “lengkap”                                                                                                                                                                                                                                             |
| 39  | Absensi — lokasi                  | Hanya saat masuk/pulang (bukan BAP): GPS dalam **radius** titik Kehadiran dari Core; Leaflet. **Multi-cabang (Cabang v0.3):** boleh di **titik mana pun** dalam radius; catat cabang titik match; jam kepatuhan = jam titik absen. Override “1 kantor MVP” → `BLUEPRINT-CABANG-XENTRIX.md` §7                                                                                                                                                                                                  |
| 40  | Absensi — syarat record           | Face verify sesi OK **dan** lokasi dalam radius → baru catat timestamp (jam server Edge)                                                                                                                                                                                                                                                                                 |
| 41  | Core — Master Kehadiran           | **Master → Master Operasional → Kehadiran**: default jam **08:00–17:00** + titik + radius **100 m**. **Multi-cabang (Cabang v0.3):** setting **per cabang** (jam+lat/lng+radius); push **semua** titik ke Edge. Detail → `BLUEPRINT-CABANG-XENTRIX.md` §7                                                                                                                                                                                                                             |
| 42  | Core — kalender dashboard         | User hanya lihat **milik sendiri**; tampil `HH:mm - HH:mm`; warna hanya **hari kerja lewat** (skip **hari ini**); libur tanpa warna                                                                                                                                                                                                                                      |
| 43  | Core — warna kehadiran            | Hijau = OK · Merah = bermasalah tanpa appeal · Kuning = bermasalah + ada appeal                                                                                                                                                                                                                                                                                          |
| 44  | Core — appeal                     | Hanya double-click sel **merah** milik sendiri; teks saja (tidak ubah jam); notes pribadi tetap terpisah                                                                                                                                                                                                                                                                 |
| 45  | Core — Laporan Kehadiran          | **Pelaporan → Laporan Kehadiran**; row-by-row; filter default **hari kerja** (+ opsi hari kalender); Excel sesuai filter; kolom keterangan OK / appeal / BERMASALAH                                                                                                                                                                                                      |
| 46  | Nasabah — lat/lng + foto lokasi   | Master Nasabah: tiap alamat KTP / domisili / kantor boleh punya **lat,lng** + **foto lokasi**; upload Core hard max **250 KB**/foto. Edit alamat teks/koordinat/foto **hanya di Nasabah**                                                                                                                                                                                |
| 47  | Denah — menu Core                 | **Pengajuan Kredit → Denah Lokasi** (`PENGAJUAN_DENAH`, `/pengajuan/denah`). **Tidak** ada UI Denah di Edge                                                                                                                                                                                                                                                              |
| 48  | Denah — data                      | Tabel utilitas **terpisah** dari form alamat Nasabah. List nasabah → double-click → detail denah debitur                                                                                                                                                                                                                                                                 |
| 49  | Denah — slot tetap                | Overlay read-only dari Nasabah: **DOMISILI** · **TEMPAT TINGGAL** (= alamat KTP) · **TEMPAT KERJA** (= `alamatKantor`). Teks/lat/lng/foto tidak diedit di Denah                                                                                                                                                                                                          |
| 50  | Denah — alamat tambahan           | Nama **teks bebas**; tambah / edit / **nonaktif** (bukan hapus keras); jumlah tidak dibatasi — untuk DC                                                                                                                                                                                                                                                                  |
| 51  | Denah — aktif/nonaktif            | Flag aktif hanya di Denah (termasuk 3 slot tetap). Nonaktif → skip PDF & skip push Edge/DC. **Tidak** mengubah master Nasabah                                                                                                                                                                                                                                            |
| 52  | Denah — Origin A                  | Titik dari **Master Operasional → Kehadiran**. **Multi-cabang (Cabang v0.3):** Origin = titik Kehadiran **terdekat** ke destination (tie-break kode cabang lebih kecil). Belum ada koordinat sama sekali → Generate Map ditolak. Detail → `BLUEPRINT-CABANG-XENTRIX.md` §8                                                                                                                                                                                                                   |
| 53  | Denah — Google API                | Hanya di **Core** (outbound HTTPS): **Routes API** (polyline) + **Maps Static API** (PNG). Bukan Maps JS / Geocoding / Places di browser. Key milik perusahaan di **Pengaturan**                                                                                                                                                                                         |
| 54  | Denah — Generate Map              | Per nasabah; butuh lat/lng titik + Origin A; skip yang sudah punya map; [x] buang map; lat/lng berubah → **auto-clear** map                                                                                                                                                                                                                                              |
| 55  | Denah — Print PDF                 | Multipage; 1 halaman/alamat **aktif** yang punya **foto atau map**; vertikal foto atas + map bawah; kop branding jika aktif; judul **DENAH LOKASI DEB A/N …**                                                                                                                                                                                                            |
| 56  | Denah — push Edge                 | Core → Edge: label + lat/lng + foto lokasi; foto di-compress ≤ **25 KB** saat push; **PNG Google tidak** di-push; nonaktif tidak ikut                                                                                                                                                                                                                                    |


---

## 0.0 Keluarga produk & Lisensi EDGE (terkunci)

### A. SKU Xentrix (ringkas)


| Produk / add-on | Nama UI | Blueprint | Trial? | Cara aktif |
| --- | --- | --- | --- | --- |
| Inti kantor | **Xentrix CORE** | `BLUEPRINT-CORE-XENTRIX.md` | **Ya** (yang ada sekarang) | **Lisensi CORE** (`CORE-…`) |
| Modul lapangan (satu paket) | **Xentrix EDGE** | **Dokumen ini** | **Tidak** | **Lisensi EDGE** (`EDGE-…`) di CORE |
| Seat cabang | (fitur di dalam CORE) | `BLUEPRINT-CABANG-XENTRIX.md` | **Tidak** | **Lisensi tambah cabang** (`BRANCH-…`), sekali pakai |
| Issue key internal vendor | **Xentrix HQ** | `BLUEPRINT-HQ-XENTRIX.md` | — | Tool internal PT Xentrix (bukan buyer) |

Aturan bisnis kredit **sama** di semua customer. Yang dipisah = **modul / entitlement**, bukan fork per perusahaan.

### B. Menu Lisensi di CORE

- Path: **Pengaturan → Lisensi**
- Tab: **CORE** · **EDGE** · **BRANCH**
- Tab **CORE**: status + input (juga tetap bisa dari alur EOD / unlock yang sudah ada)
- Tab **EDGE** & **BRANCH**: **selalu nampak**, tetapi **tidak bisa diklik/diisi** sampai CORE = **UNLOCKED**
- Input Lisensi EDGE **hanya di CORE** (bukan di VPS)

### C. Perilaku tanpa / dengan Lisensi EDGE


| Kondisi | Perilaku |
| --- | --- |
| CORE belum UNLOCKED | Tab EDGE/BRANCH terlihat, disabled; tidak menerima kode |
| CORE UNLOCKED, belum Lisensi EDGE | Semua menu/fitur terkait Edge di CORE **di-hide**; API terkait **ditolak**; job push/pull Edge **tidak jalan** |
| Lisensi EDGE aktif | Menu terkait Edge muncul sesuai **grant menu user**; sync boleh jalan; VPS memakai URL yang disimpan di CORE |
| Ganti URL VPS (migrasi) | **Tidak** butuh lisensi baru — ubah setting URL/API key di CORE |

**Satu CORE ↔ satu Edge** (satu URL Edge tersimpan). Jumlah orang/user di Edge **tidak** dibatasi lisensi (tetap di-gate grant `EDGE_*` + Akses Edge).

### D. Yang di-hide di CORE tanpa Lisensi EDGE

**Hide + tolak API** (bukan abu-abu). Termasuk semua yang mendukung PWA Edge:

| Area CORE | Gate EDGE? |
| --- | --- |
| Pengajuan Kredit → **BAP** (Laporan BAP + Foto Agunan) | **Ya** |
| Pengajuan Kredit → **Denah Lokasi** | **Ya** |
| Master → **Master Pengajuan Kr** (setting cetak BAP) | **Ya** |
| Master Lainnya → tab **Collector** (+ Pantau / Cek Setoran / Cek NPL) | **Ya** |
| Master Lainnya → bagian **Otorisasi Email** khusus Edge | **Ya** |
| Master Operasional → **Kehadiran** + Pelaporan **Kehadiran** | **Ya** |
| Pengaturan user → tab **Menu Edge** / toggle **Akses Edge** | **Ya** |
| Jadwal Otomatisasi → job **push/pull Edge** | **Ya** |
| Pengaturan → URL Edge / API key / **Model AI Foto Agunan** | **Ya** |
| Pengajuan Kredit → **Checklist Kredit** | **Tidak** (tetap CORE) |
| Pengajuan Kredit → **Scoring** | **Tidak** (tetap CORE) |

Parent **Pengajuan Kredit** tetap muncul jika user punya Checklist/Scoring (atau child CORE lain); child Edge hanya muncul setelah Lisensi EDGE + grant menu.

### E. Prefix token (arah claims)

| Jenis | Prefix | Catatan |
| --- | --- | --- |
| Lisensi CORE | `CORE-` | Unlock mesin / trial → UNLOCKED (perilaku existing + rename jenis) |
| Lisensi EDGE | `EDGE-` | Entitlement modul lapangan; terikat MID CORE yang sama |
| Lisensi tambah cabang | `BRANCH-` | Sekali pakai; detail di blueprint Cabang |

Penerbitan & penyimpanan histori issue (perusahaan, jenis, MID, cabang ke berapa, siapa issue) = **Xentrix HQ** + DB internal vendor — detail `BLUEPRINT-HQ-XENTRIX.md`.

### F. Urutan kerja dokumen → coding (disepakati)

1. MD **EDGE** (dokumen ini) — domain modul + **§2.14** sync Kehadiran multi-cabang (v0.19)  
2. MD **Cabang** — domain **v0.23** (termasuk Laporan Collector §19.12)  
3. MD **Xentrix HQ** — domain **v0.3** (lisensi + package delta/full) — `BLUEPRINT-HQ-XENTRIX.md`  
4. Baru **coding EDGE** → smoke + uji manual  
5. Coding Cabang → uji  
6. Coding HQ → uji  

---

## 0.1 Topologi & zona kepercayaan

```text
HP / laptop petugas
        │  HTTPS
        ▼
   Cloudflare          ← domain, TLS, WAF, rate limit, DDoS shield
        │
        ▼
   Edge (VPS)          ← webapp Xentrix EDGE + API + DB staging + file upload
        │
        │  bridge / sync (sempit, diaudit) — Core pull; bukan SQL publik ke Core
        ▼
   Core (PC kantor)    ← Xentrix CORE penuh (kredit, teller, GL, …) — LAN / offline publik
```

### A. Core (PC kantor)

- Menjalankan sistem induk **Xentrix CORE**.
- **Tidak** jadi origin publik Cloudflare (**inbound** publik ditutup).
- Tidak ada port-forward RDP/SSH/app ke internet (admin jarak jauh = VPN / saluran terpisah bila nanti dibutuhkan).
- **Outbound HTTPS** ke hostname Edge (via Cloudflare) **diperlukan** agar pull jalan — biasanya firewall allowlist domain Edge:443 saja.
- Menerima hasil BAP (dan modul Edge lain) hanya lewat **import/sync** yang dikontrol (pull sebagai **HTTP client**).

### B. Edge (VPS budget)

- Menjalankan webapp modul lapangan: Absensi (wajah), BAP, data titik dari Denah (push), Debt Collector, Otorisasi Web. **UI Denah / cetak PDF hanya di Core.**
- DB + storage file **terpisah** dari Core.
- Di belakang Cloudflare; origin dikunci sebisa mungkin (hanya traffic dari Cloudflare / tunnel).
- Spesifikasi cukup kecil: concurrent ≤ 5, upload foto BAP adalah beban utama.
- Memiliki **jam sistem sendiri** (jam VPS) — lihat §1.3.1.

### C. Cloudflare

- Front door Edge saja.
- **Bukan** tempat “install Spring Boot lewat cPanel”.
- Manfaat MVP: HTTPS, sembunyikan IP origin, WAF dasar, rate limit login/upload.

### D. Bridge / sync (terkunci — detail §1.7)


| Arah            | Isi                                                                                                                                                                                                                  | Catatan                                                                       |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------- |
| **Core → Edge** | **Push user** (username, hash, flag Akses Edge, **kode menu Edge**, `home_branch` meta, …) — §0.2; **titik Kehadiran** semua cabang aktif — §2.14; **titik Denah Lokasi** aktif (label + lat/lng + foto ≤25 KB) — §3; **pool debitur Collector** (filter Master) — §4 | Wajib untuk login Edge; kredit lookup **tidak** wajib BAP MVP                 |
| **Edge → Core** | Paket BAP complete (field + file + sha256 + meta); absensi (+ `kode_cabang` titik); **feedback Collector**                                                                                                                                   | Core **pull** terjadwal + **manual run**; worker **serial**; auth **API key** |


Asumsi ops: Core punya jalur **outbound** ke Edge; bukan air-gap penuh. Jika Core benar-benar tanpa internet → model pull ini tidak berlaku (perlu jembatan lain).

### E. Yang sengaja tidak dilakukan

- Satu Postgres yang sama untuk Core + Edge di internet.
- Membuka Core langsung ke publik “asal pakai Cloudflare”.
- Shared hosting cPanel untuk API + upload dokumen sensitif.

---

## 0.2 User Edge — akun, push, login, gate wajah (terkunci)

Fondasi semua modul lapangan (Absensi, BAP, …). **Sesi Core ≠ sesi Edge** (keputusan §0 no.4); yang di-share hanya **identitas + hash** lewat push.

### A. Sumber kebenaran & flag


| Item                   | Keputusan                                                                                                                                                                                                                                          |
| ---------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Create / edit user     | Hanya di **Core** (Pengaturan user yang sudah ada)                                                                                                                                                                                                 |
| Flag **Akses Edge**    | Per user; **default ON**                                                                                                                                                                                                                           |
| Kill-switch            | Set **Akses Edge = OFF** (mis. HP hilang dilaporkan) → push segera → Edge **tolak login** + invalidasi sesi Edge user itu                                                                                                                          |
| User nonaktif di Core  | Setara cabut akses Edge → push segera                                                                                                                                                                                                              |
| Password               | Sama dengan Core; Edge menyimpan **hash yang sama** (encoder kompatibel, arah: BCrypt seperti Core)                                                                                                                                                |
| Edge create user?      | **Tidak** — hanya upsert dari push Core                                                                                                                                                                                                            |
| **Menu per user** | Pengaturan user pakai **2 tab**: **Menu Core** (semua menu Core) · **Menu Edge** (`EDGE_ABSENSI` · `EDGE_BAP` · `EDGE_COLLECTOR` · `EDGE_OTORISASI` · …) — **default OFF** kecuali di-grant. Tanpa grant → tab tidak tampil / API Edge tolak |


### B. Push User Core → Edge

Arah: Core = **klien HTTPS outbound** ke Edge (kanal sama URL + API key dengan pull BAP). Bukan unduhan file Excel; “export” = **job push API**.

#### Payload minimal (per user)

- `core_user_id` (kunci idempoten upsert)
- `username`, `password_hash`
- `full_name` (+ `jabatan` / `roleLabel` bila ada — untuk tampilan)
- `edge_access` (bool) / status aktif
- `edge_menu_codes` (array string — hak tab/modul Edge; kosong = tidak ada menu setelah face unlock)
- `home_branch` (`kode_cabang` home user di Core — **metadata saja**; Edge **tidak** memakai untuk validasi absen / filter UI / hak menu)
- `updated_at` (opsional; Edge boleh skip jika sudah setara)

Edge: **upsert** by `core_user_id`. Jika `edge_access=false` atau nonaktif → jangan izinkan login; request terautentikasi cek flag tiap kali. Setelah face unlock, UI hanya menampilkan menu yang ada di `edge_menu_codes`; API modul cek grant yang sama.

#### Pemicu push


| Pemicu                           | Perilaku                                                                                                                                 |
| -------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| **Jadwal**                       | Job **Push User ke Edge** di **Pengaturan → Jadwal Otomatisasi** (interval editable) — reconcile semua user eligible / delta             |
| **Manual run**                   | Tombol jalankan **sekali** pada job yang sama di Jadwal Otomatisasi (pola identik “Tarik sekarang” BAP — **bukan** menu Master terpisah) |
| **Event — segera**               | Ganti password / reset password sementara; toggle **Akses Edge**; **ubah menu Edge**; user nonaktif / aktifkan kembali                   |
| Create user baru (Akses Edge ON) | Cukup tertangkap jadwal **atau** ikut push segera (implementasi: boleh segera agar tidak menunggu interval)                              |


Antrian job sync modul lapangan (BAP, Absensi, Denah, Collector, Push User, …): **satu worker serial** (§0 no.20).  
**Pengecualian:** sinkron **Otorisasi Web** memakai **queue async terpisah** — tidak saling blokir dengan antrian sync di atas (§5).

#### Job terkait di Jadwal Otomatisasi (arah daftar)


| Job                            | Arah          | Keterangan                                                  |
| ------------------------------ | ------------- | ----------------------------------------------------------- |
| Push User ke Edge              | Core → Edge   | Akun + hash + flag akses + **menu Edge** + `home_branch` (meta) |
| Push Kehadiran ke Edge         | Core → Edge   | **Semua** titik Kehadiran aktif (per `kode_cabang`) — §2.14 |
| Tarik BAP                      | Core ← Edge   | Sudah §1.7                                                  |
| Import Absensi                 | Core ← Edge   | §2 / §2.14 — default interval **5 menit** + manual run; bawa `kode_cabang` titik match |
| Push Denah Lokasi ke Edge      | Core → Edge   | Titik aktif (label + lat/lng + foto compress ≤25 KB) — §3; **company-wide** |
| Push Pool Collector ke Edge    | Core → Edge   | Debitur lolos filter Master Collector (+ meta ringkas) — §4 |
| Push Snapshot Angsuran Collector | Core → Edge | Snapshot baris JTO untuk norek pool — §4.7 (boleh digabung worker dengan Push Pool) |
| Push Snapshot Pantau Collector | Core → Edge   | Snapshot list Cek Setoran + Cek NPL (+ flag ON/OFF) — §4.8  |
| Tarik Feedback Collector       | Core ← Edge   | Hasil kunjungan / feedback dari Edge — §4                   |
| Cek Ulang Model AI Foto Agunan | internal Core | Sudah §1.11                                                 |


Setiap job punya **interval** + **jalankan sekarang**.

### C. Login Edge (terkunci)

```text
[HP] Buka Edge pertama kali
        → form login (username / password)
        → Edge cek user lokal + edge_access + hash
        → sukses: simpan sesi/login cache di HP/browser
        → SELANJUTNYA: tidak minta login lagi (permanen)
```


| Aturan                         | Keputusan                                                                                                     |
| ------------------------------ | ------------------------------------------------------------------------------------------------------------- |
| Frekuensi login                | **Sekali** per HP/browser (selama cache belum hilang)                                                         |
| Cache login                    | **Permanen** — bukan reset 00:00                                                                              |
| Hapus cache / wajib login lagi | Logout eksplisit · clear data browser · **kill-switch** (Akses Edge OFF) · user dihapus/nonaktif setelah push |
| Login “non-blocking / easy”    | Hanya pintu masuk identitas; **bukan** yang membuka menu BAP                                                  |
| Online                         | Login butuh Edge online (validasi ke VPS)                                                                     |


### D. Gate fitur = verifikasi wajah (bukan absen masuk)

**Koreksi dari draft awal:** menu BAP / fitur lain **tidak** menunggu absen masuk. Yang membuka semua fitur = **verifikasi wajah sukses sekali per pembukaan aplikasi**.

```text
[HP] Buka aplikasi (sudah pernah login → skip form login)
        │
        ▼
[UI Absensi / gate] Cek wajah terdaftar di Edge?
        ├─ Belum → Enroll wajah (capture → embedding disimpan di VPS)
        └─ Sudah → Verifikasi wajah (capture → cocokkan embedding di VPS)
        │
        ▼
Verifikasi SUKSES (sekali di sesi buka app ini)
        ├─ Unlock: hanya menu Edge yang di-grant (`EDGE_ABSENSI`, `EDGE_BAP`, `EDGE_COLLECTOR`, …)
        └─ Gagal / batal → menu selain alur wajah tetap terkunci
```


| Aturan               | Keputusan                                                                                                     |
| -------------------- | ------------------------------------------------------------------------------------------------------------- |
| Di mana embedding    | **VPS Edge** (enroll + verify server-side)                                                                    |
| Kapan verifikasi     | Setiap **buka aplikasi** (cold start / buka ulang) — **satu kali sukses** cukup untuk sesi itu                |
| Absen masuk/pulang   | Hanya boleh setelah verifikasi wajah sesi ini sukses (alur detail §2)                                         |
| BAP & menu lain      | Sama — terkunci sampai verifikasi wajah sesi sukses                                                           |
| Lewat **00:00 WIB**  | Hari kalender baru: jika app masih terbuka → **wajib verifikasi ulang**; siklus absensi hari baru (detail §2) |
| Absen masuk ≠ unlock | Absensi adalah **fitur** setelah gate wajah; bukan gerbang menu                                               |


### E. Ringkas

```text
CORE user (+ Akses Edge)
  → push (jadwal / manual / event segera)
EDGE login sekali (cache permanen)
  → tiap buka app: face verify @ VPS
  → unlock Absensi + BAP + …
CORE Akses Edge OFF → push segera → Edge matiin login user itu
```

### F. Open terkait User/Login (implementasi)

1. Interval default job Push User (usul: **5 menit**, bisa diubah).
2. Kode menu / field UI toggle **Akses Edge** + UI SA **reset wajah** (implementasi).
3. Re-enroll = **hanya reset dari Core/SA** — terkunci (§2 / §0 no.35).

---

## 1. BAP

### 1.1 Tujuan

**Berita Acara Pemeriksaan (BAP)** diisi / difoto dari **webapp Edge di HP**, disimpan sebagai **batch independen** di Edge, lalu **di-pull ke Core**. Di Core, paket dipakai untuk:

- merakit **laporan BAP** (field ketikan Edge + foto sebagai lampiran — **tanpa OCR/autofill** dari BPKB/STNK di MVP);
- menyiapkan **Foto Agunan** di Core (klasifikasi Model AI / Mentah; detail §1.11).

Paket BAP **tidak memblokir** proses kredit/agunan lain di Core (tidak wajib attach kredit/agunan di MVP).

### 1.2 Aktor


| Aktor                   | Zona              | Peran                                                                                                                       |
| ----------------------- | ----------------- | --------------------------------------------------------------------------------------------------------------------------- |
| Petugas lapangan        | Edge              | Login sekali → tiap buka app verifikasi wajah → (opsional) absen → isi BAP → unggah foto → kirim → daftar **milik sendiri** |
| Operator / admin kantor | Core              | User + Akses Edge; jadwal push/pull; edit BAP; unduh; (nanti) training model AI                                             |
| SA                      | Core (+ ops Edge) | Parameter, kill-switch, monitor sync, jam/NTP VPS                                                                           |


Akun Edge = **mirror push dari Core** — lihat **§0.2** (terkunci).

### 1.3 Prinsip data (Edge terkunci)


| Zona     | Menyimpan (BAP MVP)                                                                                           | Tidak menyimpan (MVP)                                         |
| -------- | ------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| **Edge** | Header BAP + field form, file foto batch, status batch/sync, user pengirim; riwayat baris untuk “daftar saya” | Link wajib ke kredit/agunan; teller; GL; master nasabah penuh |
| **Core** | Salinan BAP + file setelah pull + checksum match; hasil edit kantor; output unduhan                           | — (Core = sumber kebenaran setelah import)                    |


**Kardinalitas:** satu petugas boleh banyak BAP. Satu BAP = **satu batch** (satu Nama Debitur + satu timestamp submit). Tidak ada link kredit/agunan di Edge.

**Identitas batch (tampil):** `Nama Debitur` + timestamp waktu upload/submit (jam Edge).

#### 1.3.1 Jam / timestamp Edge

- Edge (VPS) punya **jam sistem sendiri**, terpisah dari PC Core.
- Semua `submitted_at` / “waktu upload” = waktu **server Edge** saat batch di-mark complete — **bukan** jam HP petugas.
- **Target operasional:** zona **WIB (Asia/Jakarta)**. VPS harus **NTP sync**; timezone OS diset `Asia/Jakarta` **atau** simpan UTC di DB + tampilkan WIB di UI (pilih satu saat implementasi; yang penting konsisten).
- Jika jam VPS salah (NTP mati), timestamp BAP ikut salah — monitoring ops menyusul.

### 1.4 Alur Edge (terkunci) + transfer (ringkas)

```text
[HP] Login Edge (sekali; cache permanen) — §0.2
        │
        ▼
[HP] Buka app → verifikasi wajah @ VPS (sekali per buka) → unlock menu
        │
        ├─ Buka form BAP (tanpa cari kredit)
        ├─ Isi field (wajib: Nama Debitur saja)
        ├─ Multi-select foto → compress JPEG ≤ 250 KB → upload ke batch
        │     (batal mid-upload = buang batch tidak complete)
        └─ Kirim: tunggu semua upload selesai → mark batch COMPLETE / SUBMITTED
        │
        ▼
[Edge] Batch pullable: field + files + sha256 · daftar “saya” = Nama Debitur + waktu
        │
        ▼
[Core] Pull terjadwal / Tarik sekarang (antrian, tidak overlap) — hanya batch complete
        │
        ▼
[Core] Simpan salinan · verifikasi checksum file Edge ↔ Core
        │
        ▼
[Edge] Hapus file yang sudah match · status IMPORTED (baris DB daftar saya tetap)
```

#### Langkah UI Edge (HP) — terkunci

1. **Login** sekali (cache permanen) + **verifikasi wajah** tiap buka app — §0.2 (tanpa itu tab BAP terkunci).
2. **Form BAP** — field §1.5 (satu layar).
3. **Foto** — di bawah field; satu area multi-select/upload; opsional.
4. **Kirim** — online only; validasi Nama Debitur; tunggu upload selesai; mark complete.
5. **Bukti / daftar saya** — Nama Debitur + waktu upload; **hanya BAP milik user pengirim** (aturan visibility lebih luas = nanti).
6. **Tidak ada edit** setelah post. Koreksi lapangan = **submit BAP baru**. Kantor **nonaktifkan** yang salah di Core setelah pull (jika belum dicetak — §1.10).

#### Status batch Edge (terkunci)


| Status                 | Arti                                                                                          |
| ---------------------- | --------------------------------------------------------------------------------------------- |
| *(in-progress upload)* | Belum complete — **tidak** boleh di-pull Core                                                 |
| `SUBMITTED`            | Batch complete; menunggu / siap di-pull                                                       |
| `IMPORTED`             | Sudah masuk Core; file Edge dihapus setelah checksum match                                    |
| `IMPORT_FAILED`        | Gagal sync setelah upaya; file Edge **tetap**; auto-retry ≤ 2× lalu tunggu **Tarik sekarang** |


Tidak ada `DRAFT`. `DITOLAK_KANTOR` tidak dipakai di Edge MVP (kantor edit / nonaktif di Core).

### 1.5 Katalog field BAP (Edge — terkunci)

Hanya **Nama Debitur** wajib. Lainnya boleh kosong (`''` / null) — petugas boleh lanjut isi di kantor setelah pull.


| Kelompok    | Field                                                                                                                                                                                                                       |
| ----------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Identitas   | **Nama Debitur** *(wajib)*                                                                                                                                                                                                  |
| Unit        | Jenis Kendaraan, Merk, Type, Tahun Pembuatan, Nomor Polisi, Nomor Mesin, Nomor Rangka, Warna                                                                                                                                |
| STNK        | Nomor STNK, Tanggal Berlaku STNK **mulai**, Tanggal Berlaku STNK **akhir**                                                                                                                                                  |
| BPKB        | BPKB Atas Nama, BPKB Nomor, BPKB Tanggal Dikeluarkan, Pemilik                                                                                                                                                               |
| Taksasi     | Nilai Taksasi Harga Pasar, Nilai Taksasi Internet, Nilai Taksasi Showroom, Nama Showroom, Nilai Taksasi Penjual *(nilai = angka Rp)*. **Tidak ada** field / hitungan **Taksasi Bank** (×90% dll.) di Edge, Core, maupun PDF |
| Lain        | Keterangan Lainnya                                                                                                                                                                                                          |
| Meta sistem | Id BAP Edge, `submitted_at` (jam Edge), `submitted_by` (user Edge) — bukan input form                                                                                                                                       |


### 1.6 Foto / dokumen Edge (terkunci)


| Aturan           | Keputusan                                                                                                                    |
| ---------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| Bentuk           | **Satu pool** foto per BAP (satu batch). Tidak ada slot terpisah motor/BPKB/STNK di Edge — klasifikasi di Core (ML / manual) |
| Wajib?           | **Opsional** (0 foto boleh Submit)                                                                                           |
| Jumlah           | **Tidak dibatasi** (UI boleh tampilkan jumlah + total MB sebagai info)                                                       |
| Tipe terima      | Gambar saja. Praktis HP: JPEG; iPhone gallery sering **HEIC**                                                                |
| Normalize        | Client: resize + encode **JPEG**; **hard max 250 KB**/file. Tolak file yang tidak bisa ≤ 250 KB                              |
| HEIC             | Konversi client bila memungkinkan; jika tidak → pesan ID: minta ambil dari kamera / ubah ke JPG                              |
| PDF / video      | Ditolak di Edge BAP MVP                                                                                                      |
| Batal mid-upload | **Discard** batch tidak complete — tidak pullable                                                                            |
| Storage          | Di luar path publik; unduh hanya terautentikasi; catat **sha256** + ukuran per file di SQL (`bap_id` ↔ files)                |


### 1.7 Sync / transfer Edge → Core (terkunci)

#### Jaringan

- Core bertindak sebagai **klien HTTPS** ke Edge (lewat Cloudflare).
- **Inbound** ke Core tetap tidak dibuka ke publik.
- Ops: allowlist firewall outbound Core → hostname Edge (port 443).

#### Pemicu


| Pemicu       | Aturan                                                                                                              |
| ------------ | ------------------------------------------------------------------------------------------------------------------- |
| Terjadwal    | Default **setiap 5 menit** (nilai X bisa diubah di UI)                                                              |
| Manual       | Tombol **Tarik sekarang** di **Pengaturan → Jadwal Otomatisasi**                                                    |
| Akses tombol | User Core yang punya menu Jadwal Otomatisasi                                                                        |
| Antrian      | **Satu worker serial** global untuk job sync: jangan overlap; antre sampai job aktif selesai lalu proses berikutnya |


#### Isi paket pull (per batch)

- Field form BAP  
- File gambar batch  
- `sha256` + ukuran per file  
- `bap_edge_id`  
- Petugas Edge (`submitted_by`)  
- `submitted_at` (jam Edge)

Urutan tarik batch: **FIFO** by `submitted_at`.  
Hanya status Edge `SUBMITTED` (batch complete).

#### Verifikasi & retensi file Edge

1. Core simpan salinan file.
2. Bandingkan **sha256** Edge ↔ Core per file.
3. Jika **semua** file match → Edge hapus file fisik; status Edge → `IMPORTED`; **baris DB** daftar saya tetap.
4. Jika **satu file pun** gagal → **gagal seluruh batch** (tidak partial commit); tidak hapus file Edge; status/`IMPORT_FAILED` + retry.

#### Retry


| Tahap               | Aturan                                                                                                             |
| ------------------- | ------------------------------------------------------------------------------------------------------------------ |
| Otomatis            | Maks **2** percobaan ulang setelah gagal pertama (total upaya mengikuti implementasi job; intinya cap **2 retry**) |
| Manual              | **Tarik sekarang** boleh mencoba lagi setelah cap auto habis                                                       |
| Setelah tetap gagal | Biarkan `IMPORT_FAILED` (tidak dihapus diam-diam); operator tindak lanjut / coba lagi nanti                        |


#### Idempotensi & identitas di Core

- Pull ulang paket sama **tidak menduplikasi** baris Core (`bap_edge_id` unik).  
- Tampil Core: **Nama Debitur** + `submitted_at` Edge + id internal / `bap_edge_id`.

#### Auth & konfigurasi (MVP)

- **URL Edge** + **API key** disimpan di Pengaturan Core (dekat Jadwal Otomatisasi / koneksi Edge).  
- Edge memvalidasi API key pada endpoint pull.  
- mTLS / Cloudflare Access = peningkatan nanti bila dibutuhkan.

#### UI Core terkait transfer (bukan form BAP)

- **Pengaturan → Jadwal Otomatisasi** — interval pull BAP default 5 menit (editable), status worker/antrian, **Tarik sekarang**, job **Cek Ulang Model AI Foto Agunan** (§1.11), (arah) log gagal singkat.

### 1.8 Di luar lingkup BAP MVP (sementara)

- OCR / autofill dari foto BPKB/STNK
- Native camera app (cukup browser)
- GPS wajib
- Link wajib ke kredit/agunan
- Edit BAP di Edge setelah submit
- Push-back edit Core → Edge
- Mass reclassify seluruh history saat model baru (hanya Mentah + jendela post-train — §1.11)

### 1.9 Open BAP — sisa

**Terkunci:** Edge (§1.3–1.6), transfer (§1.7), **Laporan BAP / Master Pengajuan Kr** (§1.10), **Foto Agunan / Model AI** (§1.11), **User Edge / login / gate wajah** (§0.2).

Masih open:

1. **Visibility daftar Edge** — MVP milik sendiri; SA/lihat semua = nanti.
2. Kode menu **Master Pengajuan Kr** / **Model AI** / field **Akses Edge** di UI user Core (menyusul implementasi).

### 1.10 Core — Laporan BAP & Master Pengajuan Kr (terkunci)

#### A. Menu operasional BAP


| Item                         | Keputusan                                                                                                                                                       |
| ---------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Parent sidebar               | **Pengajuan Kredit** *(label tetap — jangan rename ke “Pengajuan Kr”)*                                                                                          |
| Menu / route                 | **BAP** · `PENGAJUAN_BAP` · `/pengajuan/bap`                                                                                                                    |
| Tabs (pola Master Pembukuan) | **Laporan BAP** | **Foto Agunan**                                                                                                                               |
| Identitas paket              | Satu **ID Core bersama** untuk pasangan **Laporan BAP + Foto Agunan** (pull Edge membuat keduanya; create Core membuat shell Foto Agunan kosong dengan ID sama) |
| Laporan BAP                  | **Teks saja** — katalog field **sama §1.5** (tanpa Taksasi Bank); **bukan** tempat kelola foto                                                                  |
| Foto Agunan                  | Kelola foto / AI / PDF foto — **§1.11**                                                                                                                         |
| Visibility list              | Semua user ber-menu BAP melihat semua record (aktif); tampilkan submitter Edge atau user Core                                                                   |
| Link kredit/agunan           | Tidak wajib MVP                                                                                                                                                 |


#### B. Master → Pengajuan Kr


| Item                | Keputusan                                                                                             |
| ------------------- | ----------------------------------------------------------------------------------------------------- |
| Lokasi              | Child di bawah **Master** (bukan di bawah Pengajuan Kredit)                                           |
| Pola UI             | **Tabs** seperti Master Pembukuan; MVP = setting **Laporan BAP** saja                                 |
| Isi tab Laporan BAP | CRUD **grup mapping cetak** (multi-cabang siap)                                                       |
| Setting Collector   | **Tidak di sini** — pindah ke **Master → Master Lainnya → tab Collector** (§4.3 / §4.8)              |


##### Grup mapping (MECE)

Satu grup berisi:


| Field           | Aturan                                                                                 |
| --------------- | -------------------------------------------------------------------------------------- |
| Nama grup       | Free text                                                                              |
| **Kota**        | Satu string per grup (untuk baris `{Kota}, {tanggal}` di PDF)                          |
| Anggota user    | Multi-select user Core; **MECE** — satu user **hanya** boleh satu grup (enforce FE+BE) |
| Disetujui kiri  | Satu user terpilih                                                                     |
| Disetujui kanan | Satu user terpilih                                                                     |


Saat cetak PDF Laporan BAP:

- Cari grup yang berisi **user login** → isi Disetujui kiri/kanan + kota otomatis (**tanpa** modal override).  
- User login **tidak** di grup mana pun → Disetujui kiri/kanan **kosong**; kota **kosong**.  
- **Petugas Pemeriksa** = selalu **user yang login** saat menekan Cetak (nama + jabatan; jika jabatan kosong → `roleLabel`).  
- Label di bawah nama Disetujui: **jabatan dulu**, fallback `**roleLabel`**.

#### C. Tab Laporan BAP — list & detail

##### List (keseluruhan)


| Aspek             | Keputusan                                                                                                                         |
| ----------------- | --------------------------------------------------------------------------------------------------------------------------------- |
| 1 baris           | 1 paket BAP (ID bersama)                                                                                                          |
| Kolom             | Nomor BAP · Nama Debitur · Waktu submit · Submitter · No. Polisi · Merk/Type · Aksi (Detail)                                      |
| Nomor BAP di list | Ada **hanya setelah cetak PDF pertama**; sebelum itu teks `**Belum dicetak`** (boleh difilter)                                    |
| Filter            | Cari (nama / nomor BAP / nopol) · rentang tanggal · submitter · status aktif/nonaktif · (opsional) filter nomor / “Belum dicetak” |
| Nonaktif          | Default **disembunyikan**; filter **Tampilkan nonaktif** untuk show                                                               |
| Pagination        | Default **20**; `showSizeChanger` **10/20/50/100**; `showTotal` `{a}–{b} dari {total} data` (sama untuk tab Foto Agunan)          |
| Export di list    | **Excel saja** — isi baris list yang tampil/terfilter; **bukan** PDF Laporan BAP / PDF Foto Agunan                                |
| Navigasi          | Tombol/link **Detail** + **double-click** baris → halaman detail (pola Nominatif)                                                 |


##### Detail (halaman)

- Edit semua field teks §1.5 (+ meta read-only).  
- **Cetak PDF Laporan BAP** hanya dari sini.  
- Create di Core: Nama Debitur wajib; buat shell **Foto Agunan kosong** ID sama.  
- **Tidak ada delete** — hanya **nonaktif / aktifkan kembali** (toggle hide/show).

##### Nonaktif


| Aturan        | Keputusan                                                                                                                                 |
| ------------- | ----------------------------------------------------------------------------------------------------------------------------------------- |
| Cascade       | Nonaktif Laporan BAP → Foto Agunan pasangan **ikut nonaktif** (ID sama)                                                                   |
| Blok          | **Tidak boleh** nonaktif jika **sudah pernah cetak PDF Laporan BAP** (nomor sudah terbit — jaga agar nomor tidak “hilang” lewat nonaktif) |
| Tujuan        | Koreksi kesalahan / data ganda **sebelum** cetak                                                                                          |
| Aktifkan lagi | **Boleh** — sekadar show kembali; nomor (jika ada) tetap                                                                                  |


#### D. Penomoran BAP


| Aturan            | Keputusan                                                                                                                           |
| ----------------- | ----------------------------------------------------------------------------------------------------------------------------------- |
| Format            | `XXXX/BAP/YYYY` (XXXX = 4 digit zero-pad)                                                                                           |
| Kapan terbit      | **Saat cetak PDF Laporan BAP pertama kali** pada record itu                                                                         |
| Reprint           | Pakai **nomor yang sama**; field boleh diedit dulu → PDF terbaru                                                                    |
| Counter           | **Global Core** (satu urutan untuk semua)                                                                                           |
| Tahun             | `YYYY` = tahun kalender **cetak pertama**                                                                                           |
| Ganti tahun       | Counter **reset** (`XXXX` mulai lagi dari awal); nomor pertama tahun baru = `0001/BAP/{tahunBaru}`                                  |
| Pengunci nonaktif | Hanya cetak **PDF Laporan BAP** yang mengunci nonaktif — cetak **PDF Foto Agunan** **tidak** menerbitkan nomor / **tidak** mengunci |


#### E. PDF Laporan BAP (layout)

Urutan halaman (A4):

1. **KOP surat** dari Pengaturan Sistem jika `kopSuratAktif` — **bukan** logo contoh pihak ketiga. Jika kop nonaktif → tanpa kop.
2. Judul `**BERITA ACARA PENELITIAN KENDARAAN**` + **nomor BAP** (terbit di langkah cetak ini jika belum ada).
3. `**Nama Debitur : …**`
4. Teks intro (template): *YANG BERTANDATANGAN DI BAWAH INI, PETUGAS BAS YANG MELAKUKAN PEMERIKSAAN KENDARAAN DENGAN HASIL-HASIL PENELITIAN SEBAGAI BERIKUT:*
5. Blok field mengikuti contoh: **I. DATA PEMOHON** + **II. URAIAN JAMINAN** bernomor (atau layout rapi setara jika teknis menyulitkan). **Tanpa** baris Taksasi Bank.
6. Penutup: *Demikianlah hasil penilaian kami sebagai berita acara penilaian barang agunan.*
7. `**{Kota}, {tanggal cetak}**` — kota dari mapping; tanggal = **tanggal cetak** (bukan submit Edge).
8. Tanda tangan dua kolom: **Petugas Pemeriksa** (kiri) · **Disetujui,** (kanan) — nama + jabatan/`roleLabel` di bawah.

#### F. Ringkas alur Laporan BAP

```text
[Edge pull / Create Core]
        → 1 ID: Laporan BAP (teks) + Foto Agunan (foto / shell kosong)
        │
[List] filter + Excel export baris · default sembunyikan nonaktif
        │ double-click / Detail
        ▼
[Detail] edit field §1.5
        ├─ Cetak PDF Laporan BAP
        │     → assign XXXX/BAP/YYYY jika belum ada
        │     → KOP? · judul · field · kota/tgl cetak · TTD (login + mapping)
        │     → flag sudah_cetak → blok nonaktif
        └─ Nonaktif (hanya jika belum cetak) → cascade Foto Agunan
```

### 1.11 Core — Foto Agunan & Model AI (terkunci)

Produk **Foto Agunan** berdiri sendiri di dalam menu BAP (tab), meskipun foto datang dari batch BAP/Edge.

#### A. Pengaturan → Model AI → tab Foto Agunan

Pola tab grup seperti Master Pembukuan (COA / Inventaris / …).


| Fitur                               | Aturan                                                                                                |
| ----------------------------------- | ----------------------------------------------------------------------------------------------------- |
| Label / folder                      | User **Tambah** folder; nama bebas (contoh: Tampak Depan, Tampak Belakang, Mesin dan Rangka, Docs)    |
| Data latih di Model AI              | Per folder: unggah banyak gambar training (disimpan di Core)                                          |
| Ubah struktur folder tanpa Train    | Model **lama tetap dipakai**; folder baru di setting belum berlaku ke klasifikasi sampai Train sukses |
| Setelah Train sukses                | Model **baru mengganti** model lama; pull/cek ulang berikutnya memakai model baru                     |
| Folder mana yang ikut **Cetak PDF** | Di setting Model AI: pilih folder yang ditampilkan di PDF (mis. exclude Docs)                         |
| Split train/test                    | **80/20** hardcoded                                                                                   |
| Akses menu                          | Pengaturan Model AI (menu terpisah dari `PENGAJUAN_BAP` — kode menu menyusul implementasi)            |


##### Tombol Training Model — sumber data

Saat Train ditekan, pilih salah satu:

1. **Train dengan data di folder Model AI dan Foto Agunan**
2. **Train dengan data di folder Model AI saja**
3. **Train dengan data di folder Foto Agunan saja**

Jika opsi melibatkan **Foto Agunan**, UI minta **Z = lookback data latih (hari kerja)** — **berbeda** dari **Y** di Jadwal Otomatisasi.

Sampling dari Foto Agunan per folder label:

1. Ambil gambar dalam **Z hari kerja** ke belakang (kalender **Master Operasional → Hari Libur**).
2. **Exclude** gambar ber-flag hard-override (bisa merusak latih).
3. Cap **maks 500** gambar terbaru per folder (jika < 500, pakai semua yang ada).

##### Gate waktu training (wajib FE + BE)

- Training **hanya** boleh saat status hari bisnis Core = **CLOSED** (setelah **EOD**, sebelum **SOD**).  
- Blok saat `OPEN` atau selama EOD busy — latih PyTorch membebani server. Engine: PyTorch CPU di image Docker Core; Java memanggil skrip di mesin yang sama. Bukan di Edge dan bukan di Xentrix HQ.  
- Pesan ID (arah): *Training Model AI hanya boleh setelah EOD dan sebelum SOD (hari CLOSED).*

##### Saat training berjalan

- Pull dari Edge / batch baru: **biarkan Mentah** — **jangan** klasifikasi.  
- Catat `train_start` dan `train_finish`.  
- Setelah selesai: antre klasifikasi **satu per satu** untuk batch yang masuk pada rentang **[train_start, train_finish]** memakai **model baru**.  
- Job train + klasifikasi backlog + pull + cek ulang memakai **worker serial** yang sama (jangan overlap berat).

#### B. Tab BAP → Foto Agunan (UI operasional)

1. **Daftar baris** per paket (ID sama dengan Laporan BAP): Nama Debitur + waktu, dll. Filter + pagination **sama pola** §1.10.C (default 20; sembunyikan nonaktif).
2. Status nonaktif mengikuti pasangan Laporan BAP (§1.10) — tidak ada delete terpisah di sini untuk “buang paket”.
3. Klik / Detail baris → isi folder foto:
  - **Ada model aktif:** folder hasil klasifikasi model (tanpa tampilan raw berdampingan).  
  - **Belum ada model:** satu folder datar **Mentah**.
4. Pull baru / create dari Laporan BAP: jika model ada → klasifikasi otomatis ke folder; jika tidak → **Mentah**. Create Core tanpa foto = shell kosong.
5. **Hard override:** pindahkan gambar ke folder lain → gambar tidak diubah AI lagi; **seluruh batch debitur → FINAL** (user sudah mengedit).
6. CRUD foto di tab ini: tambah / hapus / pindah **file** (fleksibel) — beda dari nonaktif **paket**.
7. Batch yang sudah diklasifikasi model lama **tidak** di-mass-reclassify saat model baru (hindari beban server). Hanya **Mentah** + backlog jendela training yang diproses model baru.
8. **Cetak PDF Foto Agunan** dari detail — **tidak** menerbitkan nomor BAP / **tidak** mengunci nonaktif.

##### Status klasifikasi batch (Foto Agunan)


| Status / konsep | Arti                                                                                                             |
| --------------- | ---------------------------------------------------------------------------------------------------------------- |
| `MENTAH`        | Belum terklasifikasi (atau tidak ada model)                                                                      |
| Upaya cek ulang | 0…3 — tiap job cek ulang yang menyentuh batch Mentah menaikkan counter                                           |
| `FINAL`         | Stop selamanya: sukses klasifikasi **atau** upaya ≥ **3** masih Mentah **atau** ada **hard override** pada batch |


State machine (terkunci):

```text
Mentah (attempts 0)
  → classify sukses → folder model + FINAL
  → gagal / tetap Mentah → attempts++
  → attempts ≥ 3 → FINAL (tetap Mentah atau partial)
  → hard override apa pun → FINAL segera
```

Sudah terklasifikasi model lama: **tidak** dijalankan ulang oleh cek ulang / model baru.

#### C. Jadwal Otomatisasi — Cek Ulang Model AI Foto Agunan


| Parameter                | Default | Arti                                                            |
| ------------------------ | ------- | --------------------------------------------------------------- |
| Interval **X** menit     | **10**  | Seberapa sering job jalan                                       |
| Jendela **Y** hari kerja | **3**   | Hanya batch Mentah (belum FINAL) dalam Y hari kerja ke belakang |


- Hitung hari kerja via **Master Operasional → Hari Libur**.  
- Target: batch **Mentah** / belum FINAL dalam jendela Y — **bukan** reclassify folder yang sudah FINAL.  
- Max **3** upaya per batch lalu FINAL.  
- **Y (cek ulang) ≠ Z (lookback latih).**

#### D. Cetak PDF Foto Agunan


| Kondisi              | Isi PDF                                                                                                                                                                                     |
| -------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Ada model / folder   | Kop surat (mengikuti setting kop / tanpa kop) → judul `FOTO AGUNAN DEB A/N {Nama Debitur}` → garis → per folder (yang diizinkan di Model AI): heading nama folder → grid gambar **3 kolom** |
| Mentah (tanpa model) | Kop + judul sama → **tanpa** heading folder → semua gambar di grid 3 kolom                                                                                                                  |


Ini **bukan** PDF Laporan BAP (field teks) — produk cetak terpisah.

#### E. Ringkas alur Foto Agunan

```text
[Model AI] buat folder + isi gambar latih → Train (CLOSED only; sumber ± Z)
        │
        ▼
[Pull / create] foto batch → model? classify : Mentah
        │
        ├─ selama Train: Mentah only
        └─ setelah Train: classify backlog [start..finish]
        │
[Cek ulang tiap X mnt] Mentah dalam Y hari kerja · max 3 · lalu FINAL
        │
[User] override folder → FINAL batch
        │
[Cetak PDF] sesuai folder allowed / atau Mentah flat
```

---

## 2. Absensi (terkunci)

### 2.1 Tujuan & prasyarat

Absensi lapangan di **Edge** (face + lokasi + timestamp), di-pull ke **Core** untuk kalender pribadi, appeal, dan **Laporan Kehadiran**.

Prasyarat (§0.2): login cache permanen; tiap buka app **verifikasi wajah** → unlock shell. **Absen masuk bukan** gerbang unlock menu.

### 2.2 Shell Edge & Face ID multi-fungsi


| Item                          | Keputusan                                                                                                               |
| ----------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| Tab default / home            | **Absensi**                                                                                                             |
| Tab lain (BAP, …)             | Muncul di shell; **disabled** sampai verifikasi wajah sesi sukses                                                       |
| Face stack MVP                | **face-api.js** (gratis, self-host); threshold **longgar** agar absen tidak frustrasi; UI profesional saat implementasi |
| Embedding                     | Disimpan & diverifikasi di **VPS Edge**                                                                                 |
| Enroll                        | Jika belum terdaftar → daftar wajah dulu, lalu verify                                                                   |
| Re-enroll / reset wajah       | **Hanya SA di Core** (bukan user self-service)                                                                          |
| Verify gagal                  | Pesan coba lagi — **tanpa** lock sementara                                                                              |
| Verify sukses (1× / buka app) | Unlock **semua** fitur: aksi absen + BAP + menu lain                                                                    |
| Lewat 00:00 WIB               | Hari baru → wajib verify ulang jika app masih terbuka                                                                   |


```text
[Buka app] login cache?
        ├─ tidak → form login
        └─ ya → Absensi (home)
                │
                ├─ belum enroll → enroll @ VPS
                └─ verify wajah @ VPS
                        │
                        ▼ sukses
                unlock tab Absensi-aksi + BAP + …
```

### 2.3 Absen masuk / pulang (Edge)


| Aturan                                   | Keputusan                                                                                 |
| ---------------------------------------- | ----------------------------------------------------------------------------------------- |
| Online                                   | Wajib online ke Edge                                                                      |
| Syarat record                            | (1) `session_face_ok` **dan** (2) **lokasi dalam radius** salah satu titik Kehadiran aktif |
| BAP / tab lain                           | **Tidak** cek lokasi                                                                      |
| Timestamp                                | Jam **server Edge** (WIB tampilan); setelah sukses **baca ulang dari SQL** → tampil di UI |
| Masuk                                    | **Sekali** per tanggal WIB; tidak replace                                                 |
| Setelah masuk                            | Tombol **Absen masuk** → **Absen pulang**                                                 |
| Pulang                                   | Boleh **berkali-kali** — setiap sukses **replace** `pulang_at` (mis. batal pulang)        |
| Titik masuk vs pulang                    | **Boleh beda** cabang/titik; catat `kode_cabang` **per aksi** (§2.14)                      |
| Hari baru (00:00)                        | Siklus baru; butuh masuk lagi                                                             |
| GPS mati / izin ditolak / di luar radius | Absen **ditolak**; pesan error ID yang sesuai                                             |
| Peta UI                                  | Peta **kecil** (Leaflet): **multi** titik Kehadiran aktif + posisi user (+ highlight match) |


#### State UI per hari (setelah face unlock)


| State                     | Tombol                 | Tampilan jam (contoh) |
| ------------------------- | ---------------------- | --------------------- |
| Belum masuk               | Absen masuk            | `- -`                 |
| Sudah masuk, belum pulang | Absen pulang           | `08:00 - -`           |
| Sudah pulang              | Absen pulang (replace) | `08:00 - 17:00`       |


### 2.4 Cek lokasi (hanya absen)


| Item           | Keputusan                                                                                           |
| -------------- | --------------------------------------------------------------------------------------------------- |
| Peta           | **Leaflet** (OSM / tile gratis) — bukan Google Maps berbayar                                        |
| Sumber setting | Core **Master Operasional → Kehadiran** → push ke Edge saat berubah (+ boleh ikut reconcile jadwal) |
| Titik          | **Per cabang** (jam + lat/lng + radius) — Cabang §7; detail payload **§2.14** |
| Default        | Jam kerja **08:00–17:00**; radius **100 m** (editable **per cabang**)             |
| Absen sukses   | Face OK **dan** jarak ≤ radius **salah satu** titik Kehadiran **aktif** → catat + `kode_cabang` titik match |
| Overlap 2+     | Ambil **titik terdekat**; jarak sama → **kode cabang lebih kecil** (Cabang §7) |
| Nonaktif       | Titik cabang **NONAKTIF** / tidak di-push → absen di situ **ditolak** |


### 2.5 Data Edge (staging) — minimal

**Wajah:** `core_user_id`, embedding, `enrolled_at`.

**Absensi:** satu baris per `core_user_id` + `tanggal` (WIB):

- `masuk_at` (nullable sampai masuk)
- `pulang_at` (nullable; di-update tiap pulang)
- `kode_cabang_masuk` (nullable sampai masuk — titik match saat masuk)
- `kode_cabang_pulang` (nullable; di-update tiap pulang — titik match saat pulang; **boleh ≠** `kode_cabang_masuk`)
- meta sync (`SUBMITTED` / `IMPORTED` / `IMPORT_FAILED` — pola selaras BAP)
- lat/lng saat aksi masuk/pulang (audit; boleh tampil Core)

### 2.6 Transfer → Core


| Item             | Keputusan                                            |
| ---------------- | ---------------------------------------------------- |
| Job              | **Import Absensi** di Jadwal Otomatisasi             |
| Default interval | **5 menit** + **jalankan sekarang**                  |
| Antrian          | Worker **serial** global (§0 no.20)                  |
| Arah             | Core pull outbound HTTPS + API key (sama kanal Edge) |


### 2.7 Core — Master Operasional → Kehadiran

Tab/grup di bawah **Master Operasional** (setara Hari Libur). Multi-cabang: **bukan** jam global tunggal — setting **per unit** (Cabang §7).


| Setting           | Isi                                                                     |
| ----------------- | ----------------------------------------------------------------------- |
| UI                | Dropdown **cabang** (unit aktif ber-nama) → edit jam + titik + radius untuk unit itu |
| **Jam Kerja**     | Per cabang: jam masuk – jam pulang (default 08:00–17:00)         |
| **Lokasi kantor** | Per cabang: koordinat (Leaflet) + radius (default 100 m) |
| Push              | Setiap perubahan → push ke Edge: **semua** titik aktif (§2.14) |


Kode menu tepat = menyusul implementasi.

### 2.8 Core — Kalender dashboard (per user)

Perluasan kalender notes yang sudah ada:


| Aturan                       | Keputusan                                                                   |
| ---------------------------- | --------------------------------------------------------------------------- |
| Visibility                   | Setiap user **hanya** absensi **milik sendiri**                             |
| Sel tanggal                  | Diperbesar; cantumkan jam `HH:mm - HH:mm` (atau `- -` / `HH:mm - -`)        |
| Hari libur                   | **Tanpa** warna kehadiran (absen tetap boleh terjadi & tetap masuk laporan) |
| **Hari ini**                 | **Selalu skip warna** (hindari merah otomatis sebelum pulang)               |
| Hari kerja **sudah lewat**   | Warna menurut status (§2.9)                                                 |
| Double-click **bukan merah** | Hanya **Notes** pribadi (perilaku existing)                                 |
| Double-click **merah**       | Dua opsi: **Notes** · **Appeal absensi** (input keterangan saja)            |
| Notes vs Appeal              | **Terpisah**; notes tidak masuk kolom keterangan Laporan Kehadiran          |


### 2.9 Status kepatuhan & warna (hari kerja, bukan hari ini)

Bandingkan ke **jam kerja titik tempat absen** (bukan jam home user; bukan satu jam global):

- **Masuk** → jam masuk **titik** `kode_cabang_masuk`
- **Pulang** → jam pulang **titik** `kode_cabang_pulang` (boleh beda cabang dengan masuk)


| Kondisi                                       | Status                      | Warna kalender           | Keterangan di Laporan                   |
| --------------------------------------------- | --------------------------- | ------------------------ | --------------------------------------- |
| Masuk ≤ jam masuk titik masuk **dan** pulang ≥ jam pulang titik pulang | OK                          | **Hijau**                | **OK** (hijau bold)                     |
| Datang setelah jam masuk titik masuk          | Bermasalah                  | Merah / Kuning*          | appeal atau **BERMASALAH**              |
| Pulang sebelum jam pulang titik pulang        | Bermasalah                  | Merah / Kuning*          | sama                                    |
| Pulang setelah jam pulang titik pulang (lembur) | Tetap **OK**              | Hijau                    | OK                                      |
| Sudah masuk, belum pulang                     | Bermasalah                  | Merah / Kuning*          | tampil `HH:mm - -`                      |
| Tidak absen sama sekali                       | Bermasalah                  | Merah / Kuning*          | tampil `- -`                            |
| Ada **appeal**                                | Masih bermasalah secara jam | **Kuning** (bukan merah) | **teks appeal** (bukan kata BERMASALAH) |
| Bermasalah tanpa appeal                       | —                           | **Merah**                | **BERMASALAH** (merah bold)             |


Merah jika belum appeal; kuning setelah user mengisi appeal dari kalender sendiri. Filter Cabang di **Laporan Kehadiran** CORE = dimensi **titik absen** — Cabang **§19.10**.

### 2.10 Core — Pelaporan → Laporan Kehadiran


| Item                | Keputusan                                                                      |
| ------------------- | ------------------------------------------------------------------------------ |
| Siapa lihat semua   | User yang punya menu **Laporan Kehadiran** (bukan lewat kalender orang lain)   |
| Bentuk              | Rekapan **row-by-row** (user × tanggal + jam + keterangan + …)                 |
| Filter mode tanggal | Default **hari kerja**; opsi **hari kalender** (semua tanggal, termasuk libur) |
| Filter lain         | (arah) rentang tanggal, user, status keterangan — detail UI implementasi       |
| Filter **Cabang**   | Lapisan Cabang CORE = **§19.10** (dimensi **titik absen**; ML `KEHADIRAN` TERBATAS; pola §18/`000`) |
| Export              | **Excel** sesuai filter aktif (pola export laporan lain)                       |
| Kolom keterangan    | OK hijau bold · teks appeal · BERMASALAH merah bold                            |
| Hari ini di laporan | Boleh tampil apa adanya (pewarnaan skip hanya di kalender)                     |


### 2.11 Ringkas alur

```text
CORE: Kehadiran per cabang (jam + titik + radius) → push SEMUA titik aktif ke Edge (§2.14)
EDGE: verify wajah → unlock
      → absen masuk/pulang: face sesi OK + GPS dalam radius salah satu titik
      → resolve match (nearest / kode kecil) → catat + kode_cabang per aksi
CORE: Import Absensi (5 mnt / manual) — bawa kode_cabang_masuk/pulang
      → kalender sendiri (H/M/K vs jam TITIK match; skip hari ini; libur netral)
      → appeal hanya dari sel merah milik sendiri
      → Laporan Kehadiran (filter Cabang §19.10 + Excel)
SA: reset wajah user bila perlu
```

### 2.12 Di luar lingkup MVP Absensi

- Multi-shift terjadwal per user (bukan multi-titik any-office yang sudah dikunci §2.14)  
- GPS wajib untuk BAP  
- Self re-enroll wajah  
- Appeal mengubah jam absen  
- Koreksi jam di Edge setelah tercatat (kecuali replace pulang)  
- Google Maps berbayar di Edge

### 2.13 Open Absensi (implementasi / non-blocker)

1. Kode menu **Kehadiran**, **Laporan Kehadiran**, UI SA reset wajah.
2. Nilai numerik threshold face-api.js (kunci “longgar” di uji lapangan).
3. Provider tile Leaflet pasti (arah OSM).

### 2.14 Sync Kehadiran × multi-cabang — terkunci v0.19

Melengkapi Cabang §7 + pointer §0 no.39/41. **1 CORE ↔ 1 Edge** tetap; multi-cabang lewat Core (bukan 1 Edge per cabang).

#### A. Push Kehadiran Core → Edge

| Item | Keputusan |
| --- | --- |
| Isi | **Semua** titik Kehadiran unit **AKTIF** yang punya koordinat (bukan hanya home user) |
| Payload per titik (minimal) | `kode_cabang` · `jam_masuk` · `jam_pulang` · `lat` · `lng` · `radius_m` · `updated_at` (opsional) |
| Unit NONAKTIF / tanpa koordinat | **Tidak** di-push (atau dihapus dari cache Edge pada reconcile) |
| Pemicu | Saat ubah Master Kehadiran; reconcile jadwal; boleh digabung worker serial dengan Push User |
| Edge cache | Upsert by `kode_cabang`; titik hilang dari payload → hapus / nonaktifkan lokal |

#### B. Absen di Edge (any-office)

| Item | Keputusan |
| --- | --- |
| Validasi | GPS dalam radius **salah satu** titik cache aktif |
| Overlap | Nearest; tie → kode cabang lebih kecil |
| Catat | `kode_cabang_masuk` / `kode_cabang_pulang` **per aksi**; masuk≠pulang **boleh** |
| `home_branch` | **Tidak** membatasi lokasi absen (hanya meta push user) |

#### C. Import Absensi Edge → Core

| Item | Keputusan |
| --- | --- |
| Job | **Import Absensi** (5 menit + manual) — bawa field cabang titik |
| Warna/kepatuhan Core | §2.9 — jam **titik match** per aksi |
| Laporan Kehadiran filter Cabang | Cabang **§19.10** (dimensi titik absen) |

#### D. Modul Edge lain × cabang (confirm)

| Modul | Perilaku |
| --- | --- |
| Collector pool / feedback / Gmap / Angsuran / Pantau | **Company-wide** di Edge (filter = Master Collector tunggak/KOL, bukan cabang) |
| Denah push | Titik nasabah aktif **company-wide**; Origin nearest = **hitung di Core** saja (Cabang §8) |
| BAP / Otorisasi Web | Tanpa filter cabang di Edge; hak/limit otor dicek di Core (home pengaju) |
| Laporan Collector **CORE** | TERBATAS + filter Cabang — Cabang **§19.12** (bukan filter di Edge) |

---

## 3. Denah Lokasi (terkunci)

### 3.1 Tujuan & zona

**Denah Lokasi** = utilitas Core untuk kelola **titik alamat per nasabah** (koordinat + foto + peta arah dari kantor), **cetak PDF**, dan **push titik aktif ke Edge** untuk Debt Collector.


| Zona     | Peran                                                                                                              |
| -------- | ------------------------------------------------------------------------------------------------------------------ |
| **Core** | UI Denah + Generate Map (Google) + Print PDF + simpan artefak map + push ke Edge                                   |
| **Edge** | **Tidak** ada menu Denah. Menerima push: label + lat/lng + foto lokasi (compress). Dipakai DC / kunjungan lapangan |


Titik absensi kantor (§2.4 / Master Kehadiran) = kandidat **Origin A** route — **bukan** alamat nasabah. Multi-cabang: Origin = titik Kehadiran **terdekat** ke destination (`BLUEPRINT-CABANG-XENTRIX.md` §8).

### 3.2 Delta Master Nasabah (prasyarat data)

Form Nasabah (existing) ditambah per alamat relevan:


| Alamat Nasabah | Field baru (arah)                                         |
| -------------- | --------------------------------------------------------- |
| KTP            | `ktp_lat`, `ktp_lng`, foto lokasi KTP (opsional)          |
| Domisili       | `dom_lat`, `dom_lng`, foto lokasi domisili (opsional)     |
| Kantor         | `kantor_lat`, `kantor_lng`, foto lokasi kantor (opsional) |



| Aturan                     | Keputusan                                                                                                                 |
| -------------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| Format koordinat           | Lat/lng desimal (contoh placeholder UI: `-6.200000, 106.816666`). **Jangan** simpan `0,0` sebagai kosong — pakai **null** |
| Upload foto di Core        | Hard max **250 KB**/file (JPEG/PNG; arah normalisasi mirip BAP)                                                           |
| Edit teks / lat/lng / foto | **Hanya di menu Nasabah**                                                                                                 |
| Denah                      | Hanya **menampilkan** salinan untuk 3 slot tetap — tidak edit di sini                                                     |


Alamat “ortu / lain-lain” **tidak** ditambah di master Nasabah — hanya lewat **alamat tambahan** di Denah (§3.4).

### 3.3 Menu & alur UI Core


| Item         | Keputusan                                                 |
| ------------ | --------------------------------------------------------- |
| Parent       | **Pengajuan Kredit**                                      |
| Menu         | **Denah Lokasi** · `PENGAJUAN_DENAH` · `/pengajuan/denah` |
| List         | Row per **nasabah** (bukan per alamat)                    |
| Masuk detail | **Double-click** baris nasabah                            |
| Edge         | Tidak ada layar setara                                    |


```text
[Core] Pengajuan Kredit → Denah Lokasi
        → pilih nasabah → double-click
        → detail denah debitur:
              [A] 3 slot tetap (show dari Nasabah) + aktif/nonaktif + status map
              [B] alamat tambahan (CRUD soft) + aktif/nonaktif + status map
              → Generate Map (per nasabah; skip yang sudah)
              → Print Denah Lokasi (PDF)
```

### 3.4 Model data Denah (tabel utilitas)

Tabel sendiri (nama arah: `denah_lokasi_titik` / setara) — **bukan** mengganti kolom alamat di `debitur`.

#### A. Slot tetap (sumber Nasabah)


| Label tampilan / PDF | Sumber master Nasabah                  | Catatan            |
| -------------------- | -------------------------------------- | ------------------ |
| **DOMISILI**         | Alamat + lat/lng + foto **domisili**   | Show-only di Denah |
| **TEMPAT TINGGAL**   | Alamat + lat/lng + foto **KTP**        | Show-only di Denah |
| **TEMPAT KERJA**     | `alamatKantor` + lat/lng + foto kantor | Show-only di Denah |


Di Denah, tiap slot tetap punya **overlay** per debitur: `aktif` (default ON), artefak map (jika ada), `map_generated_at`. Nonaktif di sini **tidak** mengubah data Nasabah.

#### B. Alamat tambahan


| Field (arah) | Keputusan                                  |
| ------------ | ------------------------------------------ |
| Nama / label | **Teks bebas** (mis. “Rumah orang tua”)    |
| Alamat teks  | Opsional (untuk tampilan/PDF)              |
| `lat`, `lng` | Wajib untuk Generate Map                   |
| Foto lokasi  | Opsional; upload Core ≤ 250 KB             |
| `aktif`      | Default ON; nonaktif = soft (bukan delete) |
| Edit         | Boleh setelah create                       |
| Hapus keras  | **Tidak** — pakai nonaktif                 |


Jumlah tambahan: **tidak dibatasi**.

#### C. Artefak map

- Satu **PNG** tersimpan per titik (slot tetap atau tambahan) setelah Generate sukses.
- Flag / `map_generated_at` untuk skip regenerate.
- **[x] buang map** → hapus file + clear flag (baris alamat tetap).
- **Lat/lng berubah** (edit Nasabah untuk slot tetap, atau edit tambahan) → map lama **otomatis di-clear** (hindari peta palsu).

### 3.5 Origin A & Google Cloud (Core)


| Item            | Keputusan                                                                                                                        |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| Origin A        | Lat/lng **Master Operasional → Kehadiran**. Multi-cabang: **nearest** ke destination (tie-break kode cabang lebih kecil) — Cabang §8 |
| Belum di-set    | Tombol **Generate Map** ditolak; pesan ID: *Silakan isi koordinat perusahaan di Master Operasional → Kehadiran terlebih dahulu.* |
| Destination B   | Lat/lng titik denah yang digenerate                                                                                              |
| Siapa punya GCP | **Perusahaan** (project + billing sendiri)                                                                                       |
| Config          | API key di **Pengaturan** Core (Maps Static + Routes; boleh satu key multi-API atau key terpisah)                                |
| Jaringan        | Core **outbound HTTPS** ke Google — **bukan** buka inbound Core ke publik                                                        |
| Produk Google   | **Routes API** (`computeRoutes`, DRIVE) + **Maps Static API** — roh sama referensi PoC lama                                      |
| Tidak dipakai   | Maps JavaScript SDK di browser · Places · Geocoding · Street View untuk cetak                                                    |


#### Generate Map (per nasabah)

1. Cek Origin A Kehadiran → jika kosong, tolak + pesan.
2. Untuk tiap titik **aktif** debitur itu yang punya **lat/lng** dan **belum** punya map → panggil Routes (polyline; gagal → garis lurus A→B) → Static Map PNG (marker A hijau, B merah, path biru; center B; arah zoom 16, size ~640×400) → simpan.
3. Titik yang sudah punya map → **skip**.
4. Titik tanpa lat/lng → skip (tidak error keras seluruh batch; boleh ringkas di hasil).

Generate **tidak** mensyaratkan foto. Foto dan map **independen**.

### 3.6 Print Denah Lokasi (PDF)


| Aturan            | Keputusan                                                                                                                                     |
| ----------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Pemicu            | Tombol **Print Denah Lokasi** di detail nasabah (Core)                                                                                        |
| Syarat halaman    | Titik **aktif** **dan** punya **minimal salah satu**: foto lokasi **atau** map PNG                                                            |
| Nonaktif          | Tidak masuk PDF (dan tidak push Edge)                                                                                                         |
| Urutan halaman    | (1) DOMISILI (2) TEMPAT TINGGAL (3) TEMPAT KERJA — jika lolos syarat — lalu alamat tambahan aktif (arah: urutan buat / id)                    |
| Kop surat         | Ikuti branding perusahaan jika kop aktif                                                                                                      |
| Judul             | **DENAH LOKASI DEB A/N {nama}** (+ label jenis alamat per halaman)                                                                            |
| Layout isi        | **Vertikal**: foto lokasi **atas**, Google map **bawah**; dua gambar sebesar mungkin **satu halaman** (jangan overflow ke halaman berikutnya) |
| Missing           | Foto kosong → area foto kosong; map belum digenerate → area map kosong; tetap cetak halaman jika syarat § di atas terpenuhi                   |
| Google saat print | Ideal: pakai PNG yang **sudah** digenerate; tidak wajib panggil Google lagi saat print                                                        |


### 3.7 Push ke Edge


| Item          | Keputusan                                                                                                                   |
| ------------- | --------------------------------------------------------------------------------------------------------------------------- |
| Job           | **Push Denah Lokasi ke Edge** di Jadwal Otomatisasi (interval + jalankan sekarang); masuk worker **serial** global          |
| Isi           | Per titik **aktif**: label, lat/lng, foto lokasi (jika ada), id/ref debitur                                                 |
| Foto          | Core simpan sampai **250 KB**; saat push ke Edge **compress ≤ 25 KB**/foto (kualitas rendah OK asal lokasi masih kelihatan) |
| Tidak dikirim | PNG hasil Google Static Map                                                                                                 |
| Nonaktif      | Tidak ikut push                                                                                                             |
| UI Edge       | Tidak ada menu Denah; data dipakai **Collector → Gmap** (§4.5 G)                                                            |


### 3.8 Ringkas alur

```text
Nasabah (Core): isi/edit alamat + lat/lng + foto (≤250 KB)
        │
        ▼
Denah Lokasi (Core): show 3 slot + kelola tambahan + aktif/nonaktif
        │
        ├─ Generate Map ──► Origin A = Kehadiran
        │                    Routes + Static Map @ Core → simpan PNG
        │                    (skip sudah ada; clear jika lat/lng berubah)
        │
        ├─ Print PDF ──► halaman aktif yang punya foto atau map
        │                 (vertikal; kop + judul A/N)
        │
        └─ Push Edge ──► label + lat/lng + foto ≤25 KB (tanpa PNG map)
```

### 3.9 Di luar lingkup MVP Denah

- Multi-cabang Origin A → sudah dikunci di `BLUEPRINT-CABANG-XENTRIX.md` §8 (nearest + tie-break)
- UI Denah / Generate Map / Print di Edge
- Geocoding otomatis dari teks alamat (tanpa lat/lng)  
- Maps JavaScript interaktif untuk cetak  
- Hapus keras alamat tambahan  
- Push PNG Google ke Edge

### 3.10 Open Denah (implementasi / non-blocker)

1. Kode menu `PENGAJUAN_DENAH` + field lat/lng/foto di form Nasabah (implementasi).
2. Interval default job **Push Denah Lokasi** (usul selaras 5 menit).
3. Detail pixel layout PDF / stempel koordinat di PNG — **file contoh** boleh menyusul.
4. Nama tabel/kolom SQL pasti saat implementasi.

---

## 4. Debt Collector *(MVP — Slice 1–3 + Gmap + Pantau terkunci)*

> **Status bagian:** **Slice 1–3** + **Gmap** + **Pantau** **terkunci**.  
> **Urutan:** (1) feedback + Laporan Collector → **Gmap (v0.12)** → **Angsuran (v0.13)** → **Pantau (v0.14)**.  
> **Bekal terkunci:** user + face gate + Menu Edge (§0.2), Master Lainnya Collector (§4.3), Denah (§3 / §4.5 G), snapshot angsuran (§4.7), snapshot Pantau (§4.8).  
> **Menu:** grant tab di **Menu Core \| Menu Edge** (§4.4); Collector = pool bersama (tanpa assign petugas).

### 4.1 Tujuan & zona

**Collector (Edge)** = modul lapangan untuk pool debitur eligible (filter Core), **pilih CIF**, catat **feedback** (**Telepon / Kunjungan / SP**) dengan **latest** sebagai konteks di Edge, buka **Gmap**, buka **Angsuran**, dan buka **Pantau** (Cek Setoran / Cek NPL). Hasil feedback di-**pull** ke Core → **Pelaporan → Laporan Collector**.


| Aktor                             | Zona | Peran                                                                                                                          |
| --------------------------------- | ---- | ------------------------------------------------------------------------------------------------------------------------------ |
| Petugas ber-menu `EDGE_COLLECTOR` | Edge | Face unlock → Collector → cari/pilih CIF → feedback / **Gmap** / **Angsuran** / **Pantau**                                     |
| Operator / SA                     | Core | Grant Menu Edge; **Master Lainnya → Collector**; push pool + snapshot angsuran/Pantau + Denah; tarik feedback; Laporan Collector |
| Tanpa grant Collector             | Edge | Tab Collector **tidak** muncul                                                                                                 |


### 4.2 Scope MVP (semua ada; dikunci bertahap)


| #   | Slice                            | Status       | Isi MVP                                                                                                              |
| --- | -------------------------------- | ------------ | -------------------------------------------------------------------------------------------------------------------- |
| 1   | **Feedback + Laporan Collector** | **Terkunci** | Pool push → cari/pilih **CIF** → latest + form feedback → kirim → Core pull → Laporan Collector (list/detail/export) |
| 1b  | **Gmap (titik Denah)**           | **Terkunci** | Setelah CIF terpilih → **Gmap** → list titik aktif ber-lat/lng (+ foto opsional) → pin Maps / popup foto — §4.5 G   |
| 2   | **Angsuran (snapshot JTO)**      | **Terkunci** | Setelah CIF terpilih → **Angsuran** → header debitur + scroll section per norek pool + tabel kolom JTO — §4.7       |
| 3   | **Pantau (ex-bell)**             | **Terkunci** | Icon **Pantau** → radio Cek NPL / Cek Setoran; setting Master Lainnya; snapshot push — §4.8                        |

### 4.3 Tidak ada assignment — pool bersama + Master Lainnya


| Item               | Keputusan                                                                                                                          |
| ------------------ | ---------------------------------------------------------------------------------------------------------------------------------- |
| Assign per petugas | **Tidak ada**                                                                                                                      |
| Siapa melihat      | Semua user Edge ber-menu **Collector** melihat **pool yang sama**                                                                  |
| Tempat setting     | **Core → Master → Master Lainnya → tab Collector** (semua setting Collector; **bukan** di Master Pengajuan Kr)                     |
| Filter pool        | Blok **Pool** di tab itu: hari tunggak ≥ X + checkbox KOL                                                                          |
| Unit pool          | **Per CIF**: CIF masuk jika **≥1 norek** lolos filter hari tunggak + KOL                                                           |


#### Master → Master Lainnya


| Item | Keputusan |
| ---- | --------- |
| Lokasi | Child di bawah **Master** |
| Kode arah | `MASTER_LAINNYA` (nama pasti saat implementasi) |
| Pola UI | **Tabs** (ala Master Pembukuan) |
| MVP | **Tab Collector** — pool + Cek Setoran + Cek NPL; **tab Otorisasi Email** — toggle email otor (§5) |
| Tab lain | Menyusul |


#### Tab Collector — tiga blok setting (terpisah)


| Blok | Isi | Default install |
| ---- | --- | --------------- |
| **A. Pool Edge** | Hari tunggak ≥ **X** + checkbox KOL **L · DPK · KL · D · M** (≥1 KOL). Mapping L=1…M=5. Efek: **Push Pool Collector** | **X=1**; KOL **DPK · KL · D · M** (tanpa L) |
| **B. Cek Setoran** | **ON/OFF**. Jika ON: tampil setting X + KOL **tersendiri** (bukan salinan live dari blok A). List Edge: norek lolos filter B **dan** `saldo_titipan > 0` | **ON**; X/KOL sama default pool (**X=1**, DPK·KL·D·M) |
| **C. Cek NPL** | **ON/OFF**. Jika ON: **Hari tunggak ≥ X_min** + **jendela max W** hari. Tampil norek dengan `X_min ≤ hari_tunggak ≤ X_min + W` (**inklusif**). **Tanpa** filter KOL (independen band master kolek) | **ON**; **X_min=80**, **W=10** (→ 80…90) |


| Field UI (arah, blok A/B) | Keputusan |
| ------------------------- | --------- |
| **Hari tunggak … >= (X)** | Integer ≥ 0; pakai `hari_tunggak` kontrak/baris sesuai mapping EOD |
| **Kol yang tampil** | Checkbox multi L/DPK/KL/D/M; minimal ≥ 1 jika blok relevan aktif |
| Efek simpan | Push terkait (pool / snapshot Pantau) jadwal + **segera** saat ubah |


Yang tidak lolos filter **pool** **tidak** muncul di cari Collector (meski punya titik Denah). Filter Setoran/NPL **hanya** memengaruhi list **Pantau**, bukan pool cari.

### 4.4 Menu Core / Menu Edge dari Pengaturan user


| Item             | Keputusan                                                                                                    |
| ---------------- | ------------------------------------------------------------------------------------------------------------ |
| Tempat atur      | **Pengaturan user** — **2 tab**: **Menu Core** \| **Menu Edge**                                              |
| Menu Core        | Semua hak menu aplikasi Core (pola existing)                                                                 |
| Kode Menu Edge   | `EDGE_ABSENSI` · `EDGE_BAP` · `EDGE_COLLECTOR` · `EDGE_OTORISASI` (+ modul Edge lain nanti)                 |
| Default Edge     | **OFF** (grant eksplisit)                                                                                    |
| Syarat Collector | `Akses Edge ON` + `EDGE_COLLECTOR` + face unlock sesi OK; data pool/Pantau **bersama** (tanpa assign petugas) |
| Syarat Otorisasi Edge | `Akses Edge ON` + `EDGE_OTORISASI` + face unlock; tanpa grant → tab ada/tidak menurut grant; email Edge auto off — §5 |
| Push             | Ikut **Push User** (`edge_menu_codes`); ubah grant → segera                                                  |
| Catatan          | **Tidak** ada finalisasi UX “assign Collector per user” — satu pool sharing untuk semua ber-menu Collector   |


### 4.5 Slice 1 — feedback per CIF (terkunci)

#### A. Cari & pilih debitur (CIF)


| Item           | Keputusan                                                                                         |
| -------------- | ------------------------------------------------------------------------------------------------- |
| Unit aksi      | **Per CIF / nasabah** (bukan per norek)                                                           |
| Multi-norek    | Banyak norek digabung jadi **satu** debitur di UI & Laporan                                       |
| Input cari     | Kotak: ketik **nama** dan/atau potongan **norek** (collector tidak hafal CIF)                     |
| Tampilan opsi  | `Nama - NOREK1 NOREK2 NOREK3…`                                                                    |
| Norek di label | Hanya norek **aktif** = kredit **belum lunas / belum tutup** (bukan hanya yang lolos filter pool) |
| Setelah pilih  | Bisa isi **feedback**; buka **Gmap** (§4.5 G); buka **Angsuran** (§4.7). **Pantau** = pintu terpisah (bukan wajib pilih CIF dulu) — §4.8 |


#### B. Prinsip feedback (selaras BAP)


| Item                | Keputusan                                                                             |
| ------------------- | ------------------------------------------------------------------------------------- |
| Zona isi            | Hanya **Edge**                                                                        |
| Channel / jenis     | **Telepon · Kunjungan · SP** (wajib pilih satu)                                       |
| SP                  | Hanya **flag** untuk menghitung jumlah SP ke debitur; **tanpa** nomor SP / alur surat |
| Online              | **Online-only**; tidak ada DRAFT                                                      |
| Edit setelah kirim  | **Tidak** di Edge maupun Core — koreksi = feedback **baru**                           |
| Konteks di Edge     | Tampilkan **latest feedback** saja (bukan riwayat penuh); riwayat penuh di Core       |
| Timestamp / tanggal | **Auto** = jam **server Edge** saat submit (tidak ada field tanggal manual)           |
| Janji bayar         | **Tidak ada** field terpisah — tulis di keterangan jika perlu                         |
| Transfer            | Core **pull** (jadwal + Tarik sekarang); worker serial; API key bridge sama           |


```text
[HP] Face unlock → Collector
        → Cari / pilih CIF dari pool (label Nama + norek aktif)
        → Lihat latest feedback (+ foto latest jika ada)
        → (opsional) Gmap → list titik lat/lng → pin Maps / popup foto (§4.5 G)
        → (opsional) Angsuran → header + section norek pool + tabel JTO (§4.7)
        → Isi: Telepon | Kunjungan | SP + keterangan [+ foto opsional]
        → Kirim → Edge staging
        → Core Tarik Feedback Collector
        → Edge: hapus yang sudah di-pull; retain latest (+ fotonya)
```

#### C. Payload feedback


| Field                 | Wajib? | Catatan                                                                                                          |
| --------------------- | ------ | ---------------------------------------------------------------------------------------------------------------- |
| Ref debitur / **CIF** | Ya     | Unit kerja                                                                                                       |
| Jenis                 | Ya     | Telepon / Kunjungan / SP                                                                                         |
| Keterangan            | Ya     | Teks bebas, **max 500** karakter                                                                                 |
| Foto                  | Tidak  | Opsional; **max 1** file; hard max **100 KB** setelah normalize (arah JPEG); satu kesatuan dengan baris feedback |
| Tanggal kejadian      | Auto   | = `submitted_at` (jam server Edge)                                                                               |
| Submitter             | Auto   | User sesi Edge                                                                                                   |
| Id Edge idempoten     | Auto   | Untuk pull aman / anti-duplikat                                                                                  |


**Foto + latest:** foto adalah bagian paket feedback. Jika latest **tanpa** foto → Edge tidak menampilkan foto. Jika latest **dengan** foto → tampil bersama latest.

#### D. Staging Edge & retain setelah pull


| Kondisi                   | Perilaku                                                                                         |
| ------------------------- | ------------------------------------------------------------------------------------------------ |
| Baru dikirim              | Masuk antrian staging (belum di-pull); bisa >1 baris menunggu jika Core belum tarik              |
| Core pull sukses          | Semua baris antrian + file foto terkait masuk Core                                               |
| Setelah pull              | Edge **hapus** feedback (dan foto) yang sudah ter-pull **kecuali latest** per CIF                |
| Latest di Edge            | 1 feedback terbaru per CIF (+ fotonya **hanya jika** feedback itu punya foto); read-only konteks |
| Multi-submit sebelum pull | Semua masuk Core; setelah sync Edge hanya keep yang paling baru                                  |


#### E. Push pool Core → Edge (minimal Slice 1)


| Field                                                    | Catatan                                              |
| -------------------------------------------------------- | ---------------------------------------------------- |
| Id debitur + **CIF** + nama                              | Wajib                                                |
| Daftar **norek aktif** (belum lunas/tutup) untuk label   | Wajib                                                |
| Meta ringkas norek yang lolos filter (hari tunggak, KOL) | Opsional berguna; tidak pecah unit aksi per norek    |
| Titik Denah                                              | Job Denah terpisah (§3.7); **wajib** untuk **Gmap** (§4.5 G); **tidak** wajib untuk kirim feedback |


Reconcile: keluar filter → hilang dari pool; feedback yang sudah di-pull **tetap** di Core / Laporan Collector.

#### F. Core setelah pull

- Simpan baris feedback: CIF, submitter, jenis, keterangan, foto (jika ada), waktu Edge, id Edge idempoten.
- **Immutable**: tidak edit / tidak hapus setelah tersimpan.
- Tidak auto-ubah KOL / jadwal / teller di slice ini.
- Baca & export lewat **§4.6 Laporan Collector**.

#### G. Gmap / titik Denah di detail CIF (terkunci)

> **Zona:** hanya **Edge Collector** setelah CIF dipilih. **Bukan** menu Denah. Data dari **Push Denah Lokasi** (§3.7). PNG Google Static **tidak** pernah di Edge.

```text
[HP] Collector → pilih CIF
        → Tombol Gmap (+ icon pin jika ada)
        → Dropdown / sheet: titik aktif yang punya lat/lng
             (DOMISILI · TEMPAT TINGGAL · TEMPAT KERJA · alamat tambahan)
             + thumbnail foto jika ada (compress push ≤ 25 KB)
        → Tap label  → buka Google Maps pin (q=lat,lng) — navigasi lanjut di GMaps
        → Tap gambar → popup foto ~80% layar (tanpa zoom)
```


| Item | Keputusan |
| ---- | --------- |
| Pintu UI | Tombol **Gmap** (+ icon pinpoint jika tersedia; jika tidak → teks **Gmap** saja) di detail CIF |
| Sumber data | Job **Push Denah Lokasi** (§3.7): label, lat, lng, foto lokasi opsional, id/ref debitur·CIF |
| Relasi pool | Hanya CIF yang sedang dibuka di Collector; titik **bukan** dari filter KOL — dari push Denah |
| Syarat baris tampil | Titik **aktif** **dan** punya **lat/lng** valid (bukan null / jangan anggap `0,0` sebagai titik) |
| Foto tanpa lat/lng | **Abaikan** — tidak masuk dropdown (inti fitur = koordinat Maps) |
| Lat/lng tanpa foto | **Tampil** — label saja, tanpa thumbnail |
| Slot / label | Semua yang lolos syarat: **DOMISILI** · **TEMPAT TINGGAL** · **TEMPAT KERJA** · **alamat tambahan** (label teks bebas) |
| Urutan list | Sama arah PDF Denah: (1) DOMISILI (2) TEMPAT TINGGAL (3) TEMPAT KERJA lalu tambahan (urutan buat / id) |
| Hit target | **Label / teks** → Maps; **thumbnail** → popup foto; area lain row = no-op (jangan campur) |
| URL Maps | Pin saja: `https://www.google.com/maps?q={lat},{lng}` (tab/window baru). **Bukan** Directions dari GPS petugas |
| Google di Edge | **Tidak** — tanpa Routes / Static / Maps JS / Places / API key di Edge |
| Popup foto | Modal ~**80%** viewport; tutup X / tap luar; **tanpa** pinch-zoom MVP |
| Foto rusak / missing file | Label + Maps tetap; tanpa thumbnail |
| Empty state | Tidak ada titik lolos syarat → tombol **Gmap** **disabled** + pesan ID singkat (mis. *Belum ada lokasi dengan koordinat*) |
| Edit di Edge | **Tidak** — lat/lng/foto/aktif hanya Core (Nasabah / Denah) |
| Di luar lingkup | Menu Denah di Edge; kirim PNG Static Google; geocoding di Edge |


### 4.6 Laporan Collector (Core) — terkunci


| Item          | Keputusan                                                                  |
| ------------- | -------------------------------------------------------------------------- |
| Lokasi menu   | **Pelaporan → Laporan Collector**                                          |
| Agregasi list | **1 row per CIF** yang sudah punya **≥1** feedback                         |
| CIF di UI     | Boleh tampil di Core (operator); Edge tidak menonjolkan CIF di label utama |
| **Filter Cabang** | Lapisan Cabang CORE = **§19.12** — kelas **TERBATAS** ML `LAPORAN_COLLECTOR`; dimensi **cabang kontrak**; multi-kontrak → row di tiap `00X`; pola UI §18/`000`. **Edge pool tetap company-wide** (tanpa filter cabang) |


#### A. List (record row debitur)

Kolom arah (boleh disesuaikan tipis saat UI):


| Kolom              | Catatan                      |
| ------------------ | ---------------------------- |
| Nama nasabah       |                              |
| CIF                | Tampil di Core               |
| **Telepon (n)**    | Count jenis Telepon          |
| **Kunjungan (n)**  | Count jenis Kunjungan        |
| **SP (n)**         | Count jenis SP               |
| Feedback terakhir  | Ringkas jenis / cuplikan     |
| Tgl terakhir       | Dari `submitted_at` latest   |
| Submitter terakhir | User Edge yang submit latest |
| Cabang (mode `000`) | Gabung kode kontrak terkait (Cabang §19.12) |


- Filter di dalam list: **Cabang** (paling kiri, §19.12) + periode, nama/CIF, submitter, dll. — detail field non-cabang menyusul implementasi.
- **Double-click** row → detail feedback CIF itu.

#### B. Detail (satu CIF)


| Item                                   | Keputusan                                              |
| -------------------------------------- | ------------------------------------------------------ |
| Isi                                    | **Semua** feedback CIF itu dalam satu layar (timeline) |
| Sort                                   | **Descending** — latest paling atas                    |
| Foto                                   | Inline per baris feedback jika ada                     |
| Submitter / jenis / waktu / keterangan | Tampil per baris                                       |


#### C. Export


| Level      | Excel                                                                                           | PDF                                                                                               |
| ---------- | ----------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| **List**   | Export **record row list debitur** — **hanya setelah filter** dipakai (ikut hasil filter aktif) | Export **semua feedback** row-per-row untuk CIF yang lolos filter list (bukan hanya ringkas list) |
| **Detail** | — (tidak wajib MVP)                                                                             | Export **semua feedback CIF itu saja** (satu orang)                                               |


Pola Excel mengikuti laporan Core lain (header/filter-aware).

### 4.7 Slice 2 — Angsuran di detail CIF (terkunci)

> **Zona:** hanya **Edge Collector** setelah CIF dipilih. Read-only. Sumber = **snapshot push** dari Core (bukan fetch online ke Core saat buka). Mapping kolom tabel = tab **JTO** di **Pelaporan → Laporan Angsuran** Core (bukan tab Kolek; bukan jadwal penuh BEFOREDUE/PAID).

```text
[HP] Collector → pilih CIF
        → Tombol Angsuran
        → Header: Nama Debitur | No HP | Alamat (DOMISILI → fallback KTP)
        → Scroll vertikal, section terpisah per norek yang lolos filter pool:
             Norek 1
             [tabel baris JTO — kolom sama Core]
             Norek 2
             [tabel …]
        → (opsional) label as-of snapshot
```

#### A. Pintu & layout


| Item | Keputusan |
| ---- | --------- |
| Tombol | **Angsuran** (teks saja; di detail CIF bersama feedback / Gmap) |
| Unit layar | **Satu CIF** — semua norek eligible di **satu** layar, scroll ke bawah |
| Section | **Terpisah per norek** (bukan digabung satu tabel lintas norek) |
| Norek yang tampil | Hanya norek yang **lolos filter pool** Master Collector (hari tunggak ≥ X + KOL tercentang) — **bukan** semua norek aktif di label cari |
| Header debitur | **Nama** · **No HP** (field HP utama Nasabah) · **Alamat** = teks **DOMISILI**; jika kosong → fallback **alamat KTP** |
| Mode | **Read-only** — tidak edit jadwal / tidak setor dari layar ini |


#### B. Isi tabel (per norek) — parity JTO Core


| Item | Keputusan |
| ---- | --------- |
| Referensi UI Core | Tab **JTO** di **Pelaporan → Laporan Angsuran** (`CollectionJtoPage`) |
| Grain | **1 baris = 1 angsuran** (installment) milik norek itu |
| Aturan masuk baris | Sama perilaku JTO Core: radar penagihan (`DUE` / `OVERDUE`; `PARTIAL` ikut jika JTO Core mengikutkan). **Tidak** `BEFOREDUE` / **tidak** `PAID` |
| Kolom | **Semua kolom yang nampak di JTO Core** wajib ada di Edge (No. Angs., Tgl JTO, Hari Tunggak, Tgk Pokok, Tgk Bunga, Denda, Total Tgk, KOL, KOL CIF, dll. sesuai preferensi kolom JTO aktif). Identitas nama/norek di baris boleh dirapikan UI (sudah di header/section) tanpa menghilangkan angka tunggakan |
| Bukan | Tab **Kolek** (1 row/kontrak); jadwal notebook penuh; proyeksi as-of future; backdate snapshot EOD historis di Edge MVP |


#### C. Snapshot push Core → Edge


| Item | Keputusan |
| ---- | --------- |
| Mode data | **Snapshot push** (opsi A) — Edge baca salinan lokal VPS saat buka |
| Job | **Push Snapshot Angsuran Collector** di Jadwal Otomatisasi (interval + jalankan sekarang); boleh **digabung** worker dengan **Push Pool Collector**; tetap antre **serial** global |
| Isi minimal | Per CIF pool: header (nama, HP, alamat domisili/KTP); per norek lolos filter: daftar baris JTO + field kolom di atas; meta **as-of** (waktu/tanggal sistem Core saat push) |
| Reconcile | Norek/CIF keluar filter → hilang dari snapshot Edge pada push berikutnya |
| Stale | Tampilkan **as-of** bila ada; petugas paham angka bisa tertinggal sampai push berikutnya |
| Kosong | Section norek tanpa baris JTO → tabel kosong + pesan ID singkat (mis. *Tidak ada angsuran jatuh tempo/tunggak*) |
| Export Edge | **Tidak** ada Excel/PDF di Edge MVP |


### 4.8 Slice 3 — Pantau (Cek Setoran / Cek NPL) — terkunci

> Bukan inbox notifikasi ber-badge. Panel **pantau** dua mode (radio). Setting & ambang di **Master → Master Lainnya → tab Collector** (§4.3).

```text
[HP] Face unlock → Collector
        → (jika ≥1 dari Setoran/NPL ON) icon Pantau (AlertOutlined, tanpa badge)
        → Radio: Cek NPL | Cek Setoran  (satu aktif)
             default = Cek NPL jika keduanya ON
        → List per norek dari snapshot push
        → Jika Setoran OFF dan NPL OFF → icon Pantau tidak ditampilkan
```

#### A. Pintu UI Edge


| Item | Keputusan |
| ---- | --------- |
| Nama / icon | **Pantau** · Ant Design **`AlertOutlined`** (bukan Bell) |
| Badge / mark | **Tidak ada** |
| Visibility | Tampil hanya jika **Setoran ON** dan/atau **NPL ON**. Keduanya OFF → **hilang** |
| Mode | **Radio** — satu mode aktif; tidak keduanya sekaligus |
| Label radio | **Cek NPL** · **Cek Setoran** |
| Default radio | Jika keduanya ON → **Cek NPL**. Jika hanya satu ON → mode yang ON |
| Audience | **Semua** petugas ber-menu Collector melihat **list yang sama** (mirip pool bersama) |
| Syarat CIF | **Tidak** wajib pilih CIF dulu — Pantau berdiri sendiri di modul Collector |


#### B. Cek Setoran


| Item | Keputusan |
| ---- | --------- |
| Master | Blok **B** §4.3 — ON/OFF + X + KOL **tersendiri** |
| Syarat baris | Lolos filter blok B **dan** **`saldo_titipan > 0`** |
| Grain | **Per norek** |
| Kolom Edge | **Nama** · **Norek** · **Saldo titipan** |
| OFF | Tidak masuk radio (jika NPL masih ON, hanya Cek NPL); jika NPL juga OFF → Pantau hilang |


#### C. Cek NPL


| Item | Keputusan |
| ---- | --------- |
| Master | Blok **C** §4.3 — ON/OFF + **X_min** + jendela **W** |
| Definisi | Ambang **hari tunggak saja** — **independen** master band KOL; **tanpa** checkbox KOL |
| Rumus | Tampil jika `X_min ≤ hari_tunggak ≤ X_min + W` (**inklusif**; contoh 80+10 → **80…90** termasuk 90) |
| Grain | **Per norek** |
| Kolom Edge | **Nama** · **Norek** · **Hari tunggak** |
| Default | ON; X_min=**80**; W=**10** |


#### D. Snapshot push


| Item | Keputusan |
| ---- | --------- |
| Mode data | **Snapshot push** Core → Edge |
| Job | **Push Snapshot Pantau Collector** (interval + jalankan sekarang); antre serial; boleh digabung worker dengan push pool/angsuran |
| Isi | Flag ON/OFF Setoran & NPL; baris list sesuai filter aktif; meta **as-of** |
| Reconcile | Ubah master / keluar kriteria → hilang di push berikutnya |
| Edge | Read-only list; tanpa export MVP |


### 4.9 Open / blocker sisa (pasca Slice 1–3)

1. ~~Angsuran / Pantau / Gmap~~ — terkunci §4.5 G / §4.7 / §4.8.
2. Field filter exact Laporan Collector (saat implementasi).
3. Kode menu pasti `MASTER_LAINNYA` + path UI saat implementasi.
4. ~~UX assign Menu Collector per petugas~~ — **dibuang**; pool bersama (§4.3 / §4.4).

---

## 5. Otorisasi Web (terkunci)

> Jalur remote lewat **Edge** untuk memutus otorisasi yang sama dengan Core. **Bukan** mengganti otorisasi meja Core — menambah saluran: tukang otor boleh putus di **Core atau Edge**. History penuh **hanya di Core**.

### 5.1 Tujuan & zona


| Aktor | Zona | Peran |
| ----- | ---- | ----- |
| Pengaju | Core | Minta otor + pilih tukang otor (aturan HAK/limit **sama** Core existing) |
| Tukang otor | Core **atau** Edge | Setuju / Tolak / Revisi (+ password + keterangan) — form sama Core |
| Pengaju | Core saja | **Cabut Permintaan** (tidak di Edge) |
| Sistem | Core | Push/pull sync otor, SMTP email, race Core-wins |


Jenis otor MVP Edge: **semua** jenis aktif Core (`DROPPING_KREDIT`, `OTOR_TELLER`, `OTOR_REVERSAL`, `OTOR_PELUNASAN_DIPERCEPAT`, … yang ada di Core).

### 5.2 Menu Edge & gate wajah


| Item | Keputusan |
| ---- | --------- |
| Kode menu | `EDGE_OTORISASI` di tab **Menu Edge** Pengaturan user |
| Tab UI | **Otorisasi** — **selalu** tampil jika di-grant; **kosong** jika tidak ada antrian |
| Isi Edge | Hanya **pending** milik user sebagai assignee — **bukan** inbox/outbox history |
| Syarat putus | Sesi login Edge OK **dan** **verifikasi wajah** sesi hari itu OK (gate §0.2) — **tidak** boleh loncat langsung ke form otor tanpa wajah |
| Tanpa `EDGE_OTORISASI` | Tab tidak dipakai; jalur Edge untuk user itu **nonaktif**; email Edge terkait **auto off** |


### 5.3 Alur end-to-end

```text
[Core] Pengaju minta otor → pilih tukang otor (HAK/limit sama Core)
        │
        ├─ Push pending → Edge (jika jalur Edge aktif untuk assignee)
        ├─ Email tukang otor (SMTP Core; toggle Otorisasi Email)
        │     deep link = URL Edge → **gate verifikasi wajah**
        │     (bukan langsung form otor; login cache permanen → wajib wajah dulu)
        │     setelah wajah OK → buka tab Otorisasi (+ popup putusan)
        │
        ▼
Tukang otor putus di Core ATAU Edge (satu kali sukses)
        │
        ├─ Core dulu  → terapkan putusan → push hapus pending Edge
        │                → push konfirmasi sinkron Edge → email status
        ├─ Edge dulu  → catat putusan di Edge → Core cek (~10 dtk)
        │                → terapkan di Core + catatan “via Edge”
        │                → push konfirmasi Sukses/Gagal ke Edge (loading di Edge)
        │                → email status
        └─ Race: Core sudah final saat hasil Edge datang → utamakan Core;
                  Edge disregard → push “Otorisasi Gagal” (+ email: sudah di Core)
```

### 5.4 UI Edge — antrian & putusan


| Item | Keputusan |
| ---- | --------- |
| List | Pending assignee (setara roh **Otorisasi Pending** Core, tanpa history) |
| Masuk tab + ada antrian | **Popup putusan satu per satu**; boleh **(X)** tunda → tetap di list, bisa buka yang lain |
| Tombol putusan | Sama Core: **Setuju** · **Tolak** · **Revisi** |
| Password | Wajib (password login Edge = hash sama Core) |
| Keterangan | Opsional Setuju; **wajib** Tolak & Revisi |
| Setelah tekan putusan | **Loading bar** di Edge sampai Core selesai cek (~10 dtk + travel) + push konfirmasi |
| Cabut | **Tidak** di Edge — hanya pengaju di Core |


### 5.5 Sinkronisasi & queue (penting)

| Item | Keputusan |
| ---- | --------- |
| Queue | **Async terpisah** dari worker serial Jadwal Otomatisasi (BAP/Absensi/Collector/…) — **tidak** saling blokir |
| Bukan Jadwal Otomatisasi | **Tidak** ada job “Tarik sekarang otor” di Jadwal Otomatisasi |
| Kapan loop ~10 dtk | Hanya jika ada request otor **pending belum final/cancel** **dan** konfigurasi/jalur mengharuskan push ke Edge (assignee punya Edge otor + toggle relevan) |
| Loop mati | Saat otor **final** (Setuju/Tolak/Revisi) atau **Cabut** di Core |

#### Step tiap request

1. **(a)** Sinkronkan otor Core → Edge (push pending).  
2. **(b)** Pastikan request ada di Edge.  
3. **(c)** Selama belum final: Core **cek tiap ~10 detik** (status / putusan Edge).  
4. **(d)** Setelah final → **sinkronisasi akhir** 1× (Edge & Core selaras).

#### Putusan di Core (meski sudah push Edge)

1. Push #1 ke Edge → **hapus** pending di Edge.  
2. Push #2 ke Edge → **konfirmasi sinkron**.  
3. Gagal koneksi → **retry sampai sukses**.  
4. Jika sampai EOD / hari berikutnya masih gagal → pada **request otor berikutnya** ke Edge: **reconcile dulu** sisa nyangkut, **baru** push request baru.

#### Putusan di Edge

- Core (via cek 10 dtk) ambil keputusan → terapkan + meta **via Edge** (perlu delta kecil di model/UI otor Core).  
- Core tidak bisa putus lagi untuk request itu.  
- Push konfirmasi ke Edge; UI Edge lepas loading.

#### Race Core vs Edge

- Setelah pull/cek Edge = OK, jika Core **sudah** final → **utamakan Core**; hasil Edge diabaikan; push gagal ke Edge + email jelaskan sudah di Core.

### 5.6 Email (SMTP) & Otorisasi Email


| Item | Keputusan |
| ---- | --------- |
| Pengirim | **Core** (SMTP) |
| Penerima | **Tukang otor saja** (email dari **profil user**) |
| Deep link | Base **URL Edge** (Pengaturan sync yang sama dipakai pull) → masuk alur **verifikasi wajah / gate** dulu, lalu tab **Otorisasi** (bukan deep-link form otor mentah) |
| SMTP teknis | **Pengaturan → SMTP** (host/port/kredensial — implementasi) |
| Bisnis on/off | **Master → Master Lainnya → Otorisasi Email** |


#### Toggle Otorisasi Email


| Toggle | Efek |
| ------ | ---- |
| **Master ON/OFF** | Off → **semua** email otor mati (4 child ikut off) |
| Request otorisasi **Core** | Email saat minta otor (jalur meja/Core) |
| Request otorisasi **Edge** | Email saat pending di-push ke Edge |
| Status otorisasi **Core** | Email hasil putusan di Core |
| Status otorisasi **Edge** | Email hasil / konfirmasi jalur Edge |

Tanpa grant **Menu Edge** / `EDGE_OTORISASI` pada assignee → request & status **Edge** **auto off** (tidak kirim email Edge).

Isi email status: hasil + jam Core + ringkas request; jika gagal karena race Core: jelaskan otor sudah di Core.

### 5.7 Open Otorisasi Web (implementasi / non-blocker)

1. Nama field meta “via Edge” di entity/UI otor Core.  
2. Path deep-link gate wajah + query return ke Otorisasi (konvensi URL).  
3. Detail template HTML email.  
4. Kode menu `EDGE_OTORISASI` + tab Otorisasi Email di Master Lainnya (SQL/seed).

---

## 6. Lab, simulasi, Cloudflare & multi-cabang (draft terkunci arah)

> **Tujuan bagian ini:** panduan uji & infrastruktur **setelah coding**, bukan mengganti domain modul §1–§5.  
> **Urutan kerja:** lab lokal → (opsional) VPS → Cloudflare di depan Edge → VPN multi-cabang Core (terpisah).

### 6.1 Dua jalur yang tidak digabung


| Jalur | Untuk siapa | Alat | Hubungan ke Edge |
| ----- | ----------- | ---- | ---------------- |
| **A. Core multi-cabang** | User **kantor** cabang 1 & 2 pakai **Core penuh** (teller, GL, master, laporan) | VPN site-to-site (mis. **MikroTik ↔ MikroTik**) “seperti LAN” di atas internet | **Tidak** menggantikan Edge |
| **B. Edge lapangan** | Petugas **HP / lapangan** (Absensi, BAP, Collector, Otorisasi Web) | **VPS Edge** + **Cloudflare** (pintu depan) | Core **outbound** HTTPS + API key |

```text
Cabang 1                         Internet                      Cabang 2
[LAN + PC Core] ── MikroTik ═══ tunnel VPN ═══ MikroTik ── [LAN user Core]
       │
       │  outbound HTTPS (jalur B — terpisah dari VPN cabang)
       ▼
  Cloudflare ──► VPS Edge  ◄── HP petugas (internet biasa)
```

**Putusan:**
- Kedua cabang **wajib internet** agar VPN hidup; tanpa internet tunnel putus → CB2 tidak sampai Core.
- VPN = terowongan terenkripsi di atas internet; latency ≈ jalur ISP (bukan setipis kabel LAN satu gedung), biasanya cukup untuk app kantor.
- Cloudflare/VPS **tetap ada** meski CB1–CB2 sudah menyatu lewat VPN — itu jalur modul lapangan.
- Core tetap **tidak** dibuka ke internet publik; jangan port-forward Core “asal pakai Cloudflare”.

### 6.2 Peran komponen (ringkas)


| Komponen | Peran |
| -------- | ----- |
| **PC Core (kantor / lab Mac)** | Xentrix CORE penuh; inbound publik ditutup; **client** push/pull ke Edge |
| **VPS / PC lab Edge (Windows)** | Origin app Edge: API + UI + Postgres staging + wajah + upload |
| **Cloudflare** | Front door **Edge saja**: DNS, HTTPS, sembunyikan IP, WAF/rate limit dasar. **Bukan** hosting Spring. MVP: **plan Free** biasanya cukup |
| **MikroTik (opsional ops)** | VPN CB1↔CB2 untuk akses Core penuh; firewall kantor. **Bukan** syarat uji modul Edge |

### 6.3 Fase lab setelah implementasi coding


| Fase | Setup | Uji apa | MikroTik? | Cloudflare? | VPS? |
| ---- | ----- | ------- | --------- | ----------- | ---- |
| **1. Lab 2 laptop / LAN** | Core di **MacBook**; Edge di **Windows**; Wi‑Fi/LAN sama | Push user → login Edge → wajah → 1 aksi lapangan → 1 pull; otor poll ~10 dtk bila ada pending | Tidak | Tidak | Tidak |
| **2. HP di LAN** | HP satu Wi‑Fi; buka UI Edge via `http://IP-Windows:port` | Kamera + GPS nyata | Tidak | Tidak | Tidak |
| **3. VPS** | Edge pindah ke VPS; Core tetap lokal; URL = IP/hostname VPS | Outbound Core → Edge lewat internet | Tidak | Belum wajib | Ya |
| **4. Cloudflare** | Domain proxied ke **origin Edge yang sama** | DNS/TLS/WAF; Core ganti URL ke hostname | Tidak | Ya | Ya (origin) |
| **5. Dual cabang Core** | VPN MikroTik CB1↔CB2 | PC CB2 buka Core penuh | Ya | Tidak terkait | Tidak terkait |

Fase 1–2 **wajib dulu** sebelum bayar/operasi VPS & Cloudflare. Fase 5 **paralel/terpisah** dari uji Edge.

### 6.4 Lab Fase 1 — checklist 2 laptop (Mac Core + Windows Edge)

**Jaringan**
- Satu Wi‑Fi/LAN (hindari **guest AP** dengan client isolation).
- Catat IP Windows (Edge). Di Pengaturan Core: **URL Edge = `http://IP-Windows:port`** — **bukan** `localhost` (itu = Mac sendiri).
- Firewall Windows: izinkan inbound port API/UI Edge dari LAN.
- Ping Mac ↔ Windows sukses sebelum uji sync.

**Software per mesin**
- **Mac (Core):** JDK, Maven, Postgres Core, Node (UI Core), app Core up.
- **Windows (Edge):** JDK, Maven, Postgres **Edge terpisah**, Node (UI Edge), app Edge up; jam OS / NTP → target **WIB**.
- **HP (disarankan):** browser ke UI Edge; izin kamera + lokasi.

**Data lab minimal**
- 1 user Core: **Akses Edge ON** + grant menu `EDGE_*` yang diuji.
- Manual **Push User** → login Edge → gate wajah → satu submit lapangan → **Tarik sekarang** / pull di Core.
- (Opsional) 1 pending otor → cek poll ~10 dtk.

**Peringatan kamera/GPS di HP**
- Browser sering **blok getUserMedia / lokasi** pada origin `http://IP` (bukan HTTPS / bukan localhost).
- Urutan aman lab: uji wajah dulu di browser Windows (`localhost`) → HP menyusul dengan trik lab (flag Chrome *insecure origin as secure*, atau HTTPS lokal `mkcert`) → produksi memakai HTTPS Cloudflare.

### 6.5 VPS & Cloudflare (arah ops, belum pilih vendor)


| Item | Arah MVP |
| ---- | -------- |
| Kapan sewa VPS | Setelah Fase 1–2 hijau |
| Spek kasar | 1 vCPU / 1–2 GB RAM cukup (concurrent ≤ 5) |
| Isi VPS | Edge only (Docker atau proses langsung); **bukan** cPanel |
| Cloudflare | Akun + domain; DNS A/CNAME ke VPS; proxy oranye; Free plan dulu |
| Core Pengaturan | URL Edge = `https://hostname-cloudflare/...` + API key yang sama |
| Origin lock | Ideal: VPS hanya terima traffic Cloudflare / tunnel (menyusul runbook) |

### 6.6 VPN multi-cabang Core (arah, bukan runbook klik)

- **Syarat bisnis:** cabang 2 butuh **Core penuh** (bukan hanya Edge).
- **Pola:** kedua situs online → tunnel (WireGuard/IPsec di MikroTik atau alternatif ZeroTier) → subnet LAN **berbeda** per cabang (mis. `192.168.1.0/24` vs `192.168.2.0/24`) → route saling mengarah.
- Alternatif cepat beberapa PC saja: **ZeroTier** di tiap PC (tanpa wajib 2 MikroTik).
- Tidak mengubah model sync Core↔Edge di §0.1 / §1.7.

### 6.7 Open infra (non-blocker domain)


| No | Item | Status |
| -- | ---- | ------ |
| 1 | Vendor & ukuran VPS pasti | Open ops |
| 2 | Nama domain + zona Cloudflare | Open ops |
| 3 | Port pasti lab Core/Edge | Open implementasi |
| 4 | Runbook klik MikroTik / ZeroTier | Open ops (di luar modul app) |
| 5 | SPA Edge: deploy terpisah vs monorepo | Belum dikunci keras (§99) |

---

## 99. Catatan open / belum dikunci

- Kode menu **Master Pengajuan Kr** + **Master Lainnya** + **Otorisasi Email** + **Pengaturan Model AI** + **Akses Edge** + tab **Menu Core \| Menu Edge** (`EDGE_*` termasuk `EDGE_OTORISASI`) + **Kehadiran** + **Laporan Kehadiran** + **Denah Lokasi** + **Laporan Collector** + **SMTP** + SA reset wajah (implementasi).
- Interval default job sync non-otor (usul 5 menit); loop otor ~10 dtk hanya saat pending (§5) — **bukan** di Jadwal Otomatisasi.
- **§6:** arah lab 2-laptop → VPS → Cloudflare → VPN multi-cabang sudah digambar; vendor VPS/domain/port lab masih open ops.
- SPA Edge: deploy terpisah (boleh monorepo kode) — belum dikunci keras.
- Detail payload token `EDGE-` / persistensi entitlement di `license_state` (atau tabel modul) = saat coding (setelah semua MD selesai).
- Open tipis: §1.9 · §2.13 · §3.10 · §4.9 · §5.7 · §6.7.
- **HQ:** domain **v0.3** terkunci (lisensi + package delta/full).

---

## 100. Riwayat versi


| Ver      | Tanggal    | Ringkas                                                                                                                                                                                                                                                                              |
| -------- | ---------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| 0.19     | 2026-11-20 | **§2.14** sync Kehadiran multi-cabang: push semua titik; staging `kode_cabang_masuk/pulang`; overlap nearest/kode kecil; jam kepatuhan per titik aksi; `home_branch` meta-only. §2.7/§2.9 revisi. §4.6 pointer Cabang **§19.12** Laporan Collector TERBATAS. Job Push Kehadiran. |
| 0.18     | 2026-11-18 | **Pointer Cabang v0.3:** §0 no.39/41/52 — Kehadiran per cabang, absen any-office, Denah Origin = nearest; detail di `BLUEPRINT-CABANG-XENTRIX.md` §7–§8 |
| 0.17     | 2026-11-17 | **Rename** HP Xentrix → **Xentrix EDGE**; file `BLUEPRINT-EDGE-XENTRIX.md`. Kunci keluarga produk CORE/EDGE/cabang/HQ; **Lisensi EDGE** tanpa trial; menu Lisensi tab CORE\|EDGE\|BRANCH; gate **hide+API tolak**; Checklist/Scoring tetap CORE; 1 CORE↔1 Edge; §0.0 |
| 0.1      | 2026-11-16 | Outline modul besar saja                                                                                                                                                                                                                                                             |
| 0.2      | 2026-11-16 | Kunci topologi Core / Edge VPS / Cloudflare; draft alur BAP end-to-end + status + open field                                                                                                                                                                                         |
| 0.3      | 2026-11-16 | Kunci sisi Edge BAP: form field, batch foto ≤250KB JPEG, online-only, daftar milik sendiri, tanpa link kredit; arah Core-pull + hapus file setelah checksum match; jam = server Edge (target WIB/NTP)                                                                                |
| 0.4      | 2026-11-16 | Kunci transfer: Core pull outbound 5 menit + Tarik sekarang, antrian serial, retry 2×, gagal batch utuh, API key, checksum lalu hapus file Edge; draft §1.10 Core                                                                                                                    |
| 0.5      | 2026-11-16 | Kunci Core Foto Agunan / Model AI: tab BAP, train CLOSED-only, sumber latih + Z lookback, cek ulang X/Y max 3→FINAL, override→FINAL, PDF grid, backlog post-train; Laporan BAP masih open                                                                                            |
| 0.6      | 2026-11-16 | Kunci Laporan BAP + Master Pengajuan Kr: list/detail/Excel, nonaktif cascade, nomor `XXXX/BAP/YYYY` saat cetak pertama (counter global, reset per tahun), PDF KOP+TTD mapping MECE, tanpa Taksasi Bank; create Core → shell Foto Agunan                                              |
| 0.7      | 2026-11-16 | Kunci §0.2 User Edge: push user (jadwal/manual/event), kill-switch segera, login sekali cache permanen, gate fitur = verifikasi wajah per buka app (bukan absen masuk), embedding VPS, 00:00 WIB hari baru; stub §2 + job Import Absensi                                             |
| 0.8      | 2026-11-16 | Kunci §2 Absensi: face-api.js + lokasi Leaflet, masuk sekali/pulang replace, Master Kehadiran, kalender H/M/K (skip hari ini), appeal, Laporan Kehadiran + Excel, Import Absensi 5 menit                                                                                             |
| 0.9      | 2026-11-16 | Kunci §3 Denah Lokasi: menu Pengajuan Kredit, tabel utilitas + overlay 3 slot Nasabah, alamat tambahan teks bebas, Generate Map (Routes+Static) Origin=Kehadiran, Print PDF vertikal, push Edge tanpa PNG (foto ≤25 KB), delta Nasabah lat/lng+foto ≤250 KB                          |
| 0.10-pre | 2026-11-16 | Predraft §4 Collector: no-assignment pool bersama; Menu Edge di Pengaturan user; filter Master tab Collector (hari tgk ≥ X + KOL L/DPK/KL/D/M); slice pilih debitur → feedback Edge → Core pull; open §4.6                                                                           |
| 0.10     | 2026-11-16 | Perluas §4 MVP: unit per-norek + cari multi-norek, feedback kunjungan/telp + riwayat wajib, slice laporan angsuran & bell (setoran/NPL); urutan draft 1→2→3; open §4.7                                                                                                               |
| 0.11     | 2026-11-17 | Kunci §4 Slice 1: unit per-CIF; jenis Telepon/Kunjungan/SP; keterangan max 500; foto opsional 1×≤100KB; Edge retain latest saja setelah pull; Master default X=1 + DPK/KL/D/M; **Pelaporan → Laporan Collector** (list count + detail desc + Excel/PDF filter-aware); open sisa §4.8 |
| 0.12     | 2026-11-17 | Kunci **§4.5 G Gmap** di detail Collector: tombol **Gmap**; list titik Denah aktif ber-lat/lng (+ foto opsional ≤25 KB dari push); tap label → pin Maps; tap gambar → popup ~80%; tanpa PNG Static / API Google di Edge; empty = disabled + pesan ID; tutup open Maps timing |
| 0.13     | 2026-11-17 | Kunci **§4.7 Angsuran** Edge: tombol **Angsuran**; header Nama/HP/Alamat (DOMISILI→KTP); scroll section per **norek pool**; tabel kolom **JTO** Core; **snapshot push**; read-only; job Push Snapshot Angsuran; tutup open snapshot/unit |
| 0.14     | 2026-11-17 | Kunci **§4.8 Pantau** + pindah setting Collector ke **Master → Master Lainnya → tab Collector** (pool / Cek Setoran / Cek NPL terpisah); Edge **Pantau** `AlertOutlined` tanpa badge; radio Cek NPL\|Cek Setoran; default radio NPL; kedua OFF → hilang; snapshot push; Slice 3 Collector selesai |
| 0.15     | 2026-11-17 | Kunci **§5 Otorisasi Web**: dual Core/Edge; queue otor async terpisah; poll ~10 dtk saat pending; race Core-wins; email SMTP + **Otorisasi Email** Master Lainnya; deep link → **gate wajah** dulu; Menu user **Menu Core\|Menu Edge** + `EDGE_OTORISASI`; Cabut hanya pengaju Core; buang UX assign Collector |
| 0.16     | 2026-11-17 | Draft **§6 Lab/simulasi**: dua jalur VPN Core vs Edge+Cloudflare; fase lab Mac Core + Windows Edge → VPS → Cloudflare; checklist kamera HTTP; Cloudflare Free; arah MikroTik/ZeroTier multi-cabang |


