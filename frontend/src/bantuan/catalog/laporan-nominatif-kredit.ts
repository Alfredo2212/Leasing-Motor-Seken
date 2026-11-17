import type { HelpGuide } from '../types'

/** Guide #38 — Laporan Nominatif Kredit (console + detail rekening). */
export const LAPORAN_NOMINATIF_KREDIT_GUIDE: HelpGuide = {
  id: 'laporan-nominatif-kredit',
  order: 38,
  title: 'Laporan Nominatif Kredit',
  route: '/pelaporan/nominatif-kredit',
  menuCode: 'LAPORAN_NOMINATIF_KREDIT',
  summary:
    'Console buku awal hari pada tanggal posisi: pemilih Posisi (default tanggal sistem), filter status/KOL/produk, export Excel/PDF. Detail per loanContractId?posisi=: identitas, KPI saldo, ringkasan jadwal, jadwal berjalan (+ riwayat), agunan bila tersimpan pada posisi itu.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/nominatif-kredit. Dibutuhkan menu LAPORAN_NOMINATIF_KREDIT (atau akun SA). Judul: Laporan Nominatif Kredit. Teks: Buku awal hari pada tanggal posisi yang dipilih. Hanya kontrak yang aktif pada tutup buku sebelumnya yang ditampilkan.',
        },
        {
          type: 'ul',
          items: [
            'Detail: /pelaporan/nominatif-kredit/:loanContractId?posisi=YYYY-MM-DD. Tanpa query, permintaan detail memakai tanggal sistem.',
            'Hanya tombol Detail (bukan klik baris) yang membuka detail. Link membawa posisi yang sedang dimuat.',
            'Kolom mengikuti Setting → Kolom Laporan (kode NOMINATIF_KREDIT). Kolom no dan aksi terkunci; aksi tidak ikut export.',
            'Bukan menu Kredit proses (/proses/kredit) — di sini hanya laporan/console read-only.',
            'Posisi membaca snapshot tutup buku sehari sebelumnya. Mengubah tanggal memuat ulang daftar lewat ?posisi=YYYY-MM-DD; filter lain tetap.',
          ],
        },
      ],
    },
    {
      id: 'list-alert-filter',
      title: 'List — alert dan filter',
      blocks: [
        {
          type: 'table',
          headers: ['Alert posisi', 'Teks exact (pola)'],
          rows: [
            [
              'Message (ada posisi)',
              'Posisi awal hari {DD/MM/YYYY}. Angka setelah tutup buku {DD/MM/YYYY}.',
            ],
            ['Message (loading)', 'Memuat posisi…'],
            ['Message (kosong)', 'Tanggal sistem belum tersedia'],
            [
              'Description',
              '{n} rekening sesuai filter. Sisa Pokok Efektif = sisa pokok yang belum dibayar dengan jatuh tempo setelah tanggal posisi.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Posisi',
              'DatePicker label Posisi, format DD/MM/YYYY, default tanggal sistem. Tanggal setelah tanggal sistem tidak bisa dipilih. Mengubah tanggal menulis ?posisi=YYYY-MM-DD dan memuat ulang daftar. Tidak ikut Reset.',
            ],
            [
              'Cari',
              'Placeholder Norek / kontrak / CIF / nama / no ref. Enter = Terapkan.',
            ],
            [
              'Status',
              'Multiple. ACTIVE → Aktif; PAID_OFF → Lunas; MENUNGGU_OTORISASI_DROPPING → Menunggu Otorisasi; DITOLAK → Ditolak. Default: [Aktif]. Placeholder Aktif.',
            ],
            ['KOL', 'Multiple 1–5, label KOL {n}, placeholder Semua.'],
            ['KOL CIF', 'Multiple 1–5, label KOL CIF {n}, placeholder Semua.'],
            [
              'Produk',
              'Select dari Master Produk (listProduk). Label {kode} — {nama}. Placeholder Semua produk. Gagal muat produk diabaikan (filter opsional).',
            ],
            ['Tgl mulai', 'RangePicker DD/MM/YYYY → tglMulaiFrom / tglMulaiTo.'],
            [
              'Hanya sisa pokok > 0',
              'Checkbox outstandingOnly. Default tidak dicentang.',
            ],
            ['Terapkan', 'Submit → listNominatifKredit dengan posisi yang sedang aktif.'],
            [
              'Reset',
              'resetFields lalu muat ulang dengan status [ACTIVE], outstandingOnly false. Posisi di URL tidak diubah.',
            ],
            [
              'Export',
              'Dropdown Export Excel / Export PDF memakai posisi yang sudah dimuat. Nama berkas nominatif-kredit-{YYYY-MM-DD}. Prefs kolom dimuat ulang sebelum export. Header Posisi per memakai tanggal posisi.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat: toast pesan error (fallback Gagal memuat nominatif kredit) + alert Gagal memuat data + tombol Coba lagi. Empty: Tidak ada rekening sesuai filter; jika error: Data tidak dapat ditampilkan.',
        },
      ],
    },
    {
      id: 'list-kolom-export',
      title: 'List — kolom dan export',
      blocks: [
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['no — No.', 'Index 1-based di halaman (locked).'],
            ['nomorRekeningKredit — No. Rekening', 'Atau —.'],
            ['nomorKontrak — No. Kontrak', 'Atau —.'],
            ['noReferensiInternal — No. Ref', 'Ellipsis.'],
            ['nasabah — Nasabah', 'CIF + nama (title gabungan).'],
            ['produk — Produk', 'productKode (title nama/kode).'],
            ['plafon — Plafon', 'Rp.'],
            ['sisaPokokEff — Sisa Pokok Ef.', 'Rp.'],
            ['sisaPokok — Sisa Pokok', 'Rp.'],
            ['sisaBunga — Sisa Bunga', 'Rp.'],
            ['denda — Denda', 'Rp.'],
            [
              'saldoTitipan — Titipan',
              'Rp, atau — bila null (termasuk Excel dan PDF).',
            ],
            ['kolSaatIni — KOL', 'Angka atau —.'],
            ['kolCif — KOL CIF', 'Angka atau —.'],
            ['maxHariTunggak — Tunggak', '{n} hr.'],
            ['tenorBulan — Tenor', '{n} bln atau —.'],
            ['tanggalMulai — Tgl Mulai', 'DD/MM/YYYY atau —.'],
            [
              'status — Status',
              'Tag: Aktif / Lunas / Menunggu Otorisasi / Ditolak (atau teks mentah).',
            ],
            [
              'aksi — Aksi',
              'Link Detail → /pelaporan/nominatif-kredit/{loanContractId}?posisi={YYYY-MM-DD} (locked, tidak export).',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Pagination: defaultPageSize 20, showSizeChanger, opsi 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey loanContractId.',
        },
        {
          type: 'table',
          headers: ['Export console', 'Pesan'],
          rows: [
            ['0 baris', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel nominatif berhasil diunduh'],
            ['PDF sukses', 'PDF nominatif berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog NOMINATIF_KREDIT).',
        },
      ],
    },
    {
      id: 'detail',
      title: 'Detail rekening',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Nominatif Kredit — Detail Rekening. Teks: Satu rekening/kontrak kredit. Mutasi rekening ada di Laporan Nasabah. Tag header: Status, KOL, KOL CIF bila ada. Query posisi (YYYY-MM-DD) dikirim ke detail; bila tidak ada, API memakai tanggal sistem. Alert message: Posisi awal hari {DD/MM/YYYY}. Angka setelah tutup buku {DD/MM/YYYY}. Deskripsi: Sisa Pokok Efektif = sisa pokok yang belum dibayar dengan jatuh tempo setelah tanggal posisi. Kembali dan link console mempertahankan query posisi.',
        },
        {
          type: 'table',
          headers: ['Error / loading', 'Teks'],
          rows: [
            ['ID invalid', 'ID kredit tidak valid. Judul alert mengikuti classify (bila pesan mengandung draft / tidak ditemukan / akses).'],
            [
              'Judul alert (pola)',
              'Kredit draft tidak ditampilkan | Kredit tidak ditemukan | Akses ditolak | Gagal memuat detail',
            ],
            ['Fallback toast', 'Gagal memuat detail nominatif'],
            ['Loading', 'Memuat detail nominatif…'],
            ['Aksi', 'Coba lagi (jika ID valid) + Kembali ke console'],
          ],
        },
        {
          type: 'table',
          headers: ['Blok / field', 'Arti'],
          rows: [
            [
              'Identitas Rekening & Nasabah',
              'No. Rekening Kredit; Nomor Kontrak; No. Referensi; Nama Nasabah (+ CIF); NIK; Status / KOL / KOL CIF.',
            ],
            [
              'KPI',
              'Sisa Pokok Ef.; Sisa Pokok; Sisa Bunga; Denda; Saldo Titipan; PPKA Tercatat — Rp. Saldo Titipan dan PPKA null ditampilkan sebagai —.',
            ],
            [
              'Informasi Kredit',
              'Produk (+ kode); Harga Kendaraan; Uang Muka; Plafon Kredit; Jangka Waktu {n} Bulan; Suku Bunga {n}% ({metode|FLAT}); Tanggal Mulai / Pengajuan / Target Pencairan; Tujuan Penggunaan; Max Hari Tunggak; LTV %.',
            ],
            [
              'Ringkasan Jadwal Angsuran',
              'Total Angsuran; Lunas; Belum Jatuh Tempo; Jatuh Tempo; Tunggak; Sebagian; Angsuran Pokok/Bunga/Total / Bulan; Total Kewajiban Angsuran. Hint: Jadwal hidup ada di bawah; menu Jadwal Angsuran = snapshot kontrak.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Footer: Kembali + link console nominatif. Keduanya mempertahankan ?posisi= bila query itu ada.',
        },
      ],
    },
    {
      id: 'detail-jadwal-agunan',
      title: 'Detail — jadwal berjalan, agunan, export',
      blocks: [
        {
          type: 'p',
          text: 'Section Jadwal Angsuran Berjalan + dropdown Export Jadwal Berjalan (Excel/PDF). Alert posisi: teks ringkas dari server (posisi.ringkas) atau Tidak ada angsuran aktif — semua angsuran sudah lunas. Kosong jadwal: Belum ada jadwal angsuran — Jadwal akan muncul setelah kredit memiliki installment schedule.',
        },
        {
          type: 'table',
          headers: ['Kolom jadwal berjalan', 'Arti'],
          rows: [
            ['No.', 'noAngsuran.'],
            ['Tgl Jatuh Tempo', 'DD/MM/YYYY.'],
            ['Pokok / Bunga / Total', 'Rp.'],
            ['Sisa Pokok / Sisa Bunga / Denda', 'Rp.'],
            ['Hari Tunggak', 'Angka (default 0).'],
            [
              'Status',
              'BEFOREDUE → Belum Jatuh Tempo; DUE → Jatuh Tempo; OVERDUE → Tunggak; PARTIAL → Sebagian; PAID → Lunas.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Expand baris: tabel riwayat. Kosong: Belum ada riwayat pembayaran untuk angsuran ini. Kolom riwayat: Tanggal; Sumber (AUTO_DEBET → Auto Debet; MANUAL_DEBET → Manual Debet; PELUNASAN_DIPERCEPAT → Pelunasan Dipercepat); Potong Pokok / Bunga / Denda / Total; Titipan sblm/sdh; Status sblm→sdh; Keterangan.',
        },
        {
          type: 'table',
          headers: ['Agunan Complete', 'Arti'],
          rows: [
            [
              'Tidak tersimpan',
              'agunanTersedia false → alert info Agunan tidak tersimpan pada posisi ini. Tabel agunan disembunyikan.',
            ],
            [
              'Kosong (tersimpan)',
              'agunanTersedia true dan daftar kosong → Tidak ada agunan complete — Hanya agunan berstatus Complete yang ditampilkan. Agunan draft tidak termasuk.',
            ],
            [
              'Kolom',
              'Jenis; Merk / Tipe; Tahun; No. Polisi; No. Mesin; No. Rangka; Nilai Taksasi (Rp).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Export detail', 'Pesan'],
          rows: [
            ['Excel detail', 'Excel detail nominatif berhasil diunduh'],
            ['PDF detail', 'PDF detail nominatif berhasil diunduh'],
            ['Excel jadwal berjalan', 'Excel jadwal angsuran berjalan berhasil diunduh'],
            ['PDF jadwal berjalan', 'PDF jadwal angsuran berjalan berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: teks exact posisi.ringkas dari server (bukan hardcoded di FE) — isi panduan hanya pola alert di atas.',
        },
      ],
    },
  ],
}
