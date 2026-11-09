import type { HelpGuide } from '../types'

/** Guide #45 — Laporan BDD (list + prefs + modal jadwal). Bukan proses /pembukuan/bdd. */
export const LAPORAN_BDD_GUIDE: HelpGuide = {
  id: 'laporan-bdd',
  order: 45,
  title: 'Laporan BDD',
  route: '/pelaporan/bdd',
  menuCode: 'LAPORAN_BDD',
  summary:
    'List dokumen Biaya Dibayar Di Muka as-of posisi tanggal: filter status/user/cari, kolom prefs BDD, export Excel/PDF, modal Jadwal amortisasi. Identitas dokumen: keterangan + user + tanggal set. Bukan menu proses BDD.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/bdd. Dibutuhkan menu LAPORAN_BDD (atau akun SA). Judul: Laporan BDD. Teks: Satu baris = satu dokumen Biaya Dibayar Di Muka pada posisi tanggal. Menampilkan dokumen dengan tanggal set ≤ posisi; akumulasi, sisa nilai, dan progress dihitung as-of posisi tersebut. Identitas dokumen: keterangan + user + tanggal set. Klik Jadwal untuk melihat jadwal amortisasi tersimpan.',
        },
        {
          type: 'ul',
          items: [
            'Bukan menu BDD proses (/pembukuan/bdd) — di sini hanya laporan read-only.',
            'Tidak ada halaman detail route terpisah; tidak ada kolom No Inventaris.',
            'Kolom mengikuti Setting → Kolom Laporan (kode BDD). Kolom no dan aksi terkunci; aksi tidak ikut export.',
          ],
        },
      ],
    },
    {
      id: 'alert-filter',
      title: 'Alert dan filter',
      blocks: [
        {
          type: 'table',
          headers: ['Alert posisi (info)', 'Teks exact (pola)'],
          rows: [
            ['Message (loading)', 'Memuat tanggal sistem…'],
            ['Message (kosong)', 'Tanggal sistem belum tersedia'],
            [
              'Message (ada tanggal)',
              'Tanggal sistem: {DD/MM/YYYY} · Posisi: {DD/MM/YYYY}',
            ],
            [
              'Description',
              '{n} dokumen ({Aktif|Selesai|Semua}) sesuai filter posisi tanggal — bukan hanya yang dibuat di tanggal tersebut.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Posisi Tanggal',
              'DatePicker DD/MM/YYYY, allowClear false, wajib. Rules: Posisi tanggal wajib diisi. Default = tanggal sistem.',
            ],
            [
              'Status',
              'AKTIF → Aktif (default); SELESAI → Selesai; SEMUA → Semua (param API di-omit).',
            ],
            [
              'User',
              'Select searchable allowClear. Placeholder Semua user. Opsi listUsers (ALL) + merge dari items.',
            ],
            [
              'Cari',
              'Placeholder Keterangan. Enter = submit Cari.',
            ],
            ['Cari (tombol)', 'listLaporanBdd.'],
            [
              'Reset',
              'Posisi = tanggal sistem, status AKTIF, user/q kosong, lalu load. Gagal tanggal: Gagal memuat tanggal sistem.',
            ],
            ['Export', 'Export Excel / Export PDF (prefs dimuat ulang).'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Bootstrap gagal tanggal: toast Gagal memuat tanggal sistem.',
            'Gagal list: toast (fallback Gagal memuat laporan BDD) + alert Gagal memuat data + Coba lagi.',
            'Empty: Tidak ada dokumen BDD sesuai filter; error: Data tidak dapat ditampilkan.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: filter UI hanya AKTIF/SELESAI/SEMUA, tetapi tag status di tabel juga mengenal MENUNGGU_OTOR dan DITOLAK (muncul bila API mengembalikan status itu, mis. filter Semua).',
        },
      ],
    },
    {
      id: 'kolom',
      title: 'Kolom tabel (prefs BDD)',
      blocks: [
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['no — No', 'Index 1-based (locked, exportable).'],
            ['tanggalSet — Tanggal Set', 'DD/MM/YYYY (fixed left).'],
            ['keterangan — Keterangan', 'Ellipsis; atau —.'],
            ['nilaiPengadaan — Nilai Pengadaan', 'Rp (nominal).'],
            ['susut — Susut', 'Rp baris amor pertama; atau —.'],
            ['susutAkhir — Susut Akhir', 'Rp baris amor terakhir; atau —.'],
            ['tenor — Tenor', '{n} bln.'],
            ['modeAmor — Mode Amor', 'Tag Flat (selalu).'],
            [
              'amorMulai — Amor Mulai',
              'amorMulaiLabel, fallback kode, atau —.',
            ],
            ['jtoAwal — JTO Awal', 'DD/MM/YYYY atau —.'],
            ['jtoAkhir — JTO Akhir', 'DD/MM/YYYY atau —.'],
            [
              'pair1Debet / pair1Kredit / pair2Debet / pair2Kredit',
              'COA {kode}—{nama}; fallback kode/nama/COA #id/—.',
            ],
            [
              'status — Status',
              'Tag AKTIF / SELESAI / MENUNGGU_OTOR / DITOLAK / mentah.',
            ],
            [
              'progress — Progress',
              'bulan ke-{bulanKe} / {jangkaWaktuBulan}.',
            ],
            ['akumulasi — Akumulasi', 'Rp sudahDiamor.'],
            ['sisaNilai — Sisa Nilai', 'Rp sisa.'],
            [
              'user — User',
              '{nama} ({username}) / nama / username / #id / —.',
            ],
            ['otor — Otor', 'otorUsername trim, atau -.'],
            [
              'aksi — Aksi',
              'Link Jadwal (locked, tidak export) → modal jadwal.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey id.',
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog BDD).',
        },
      ],
    },
    {
      id: 'export',
      title: 'Export Excel / PDF',
      blocks: [
        {
          type: 'table',
          headers: ['Aksi', 'Pesan'],
          rows: [
            ['0 baris', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel laporan BDD berhasil diunduh'],
            ['PDF sukses', 'PDF laporan BDD berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'p',
          text: 'Meta export: tanggalSistem, posisi, statusLabel, userLabel, q. Prefs di-reload; aksi tidak ikut export.',
        },
      ],
    },
    {
      id: 'modal-jadwal',
      title: 'Modal Jadwal (AmorFlatPreviewModal)',
      blocks: [
        {
          type: 'p',
          text: 'Trigger: link Jadwal. Judul tetap: Jadwal Amortisasi BDD. Mode: live (TERSIMPAN) kecuali status dokumen MENUNGGU_OTOR → mode preview (watermark PREVIEW). Penyisihan aset aktif = 0 (Σ jadwal harus = nominal).',
        },
        {
          type: 'ul',
          items: [
            'Subtitle preview: Estimasi jadwal amortisasi flat — belum resmi sampai otorisasi dan jurnal Pair 1.',
            'Subtitle live: Jadwal amortisasi flat tersimpan. Pair 2 di-jurnal EOD per baris (POSTED).',
            'Gagal fetch: toast (fallback Gagal memuat jadwal amortisasi) + Alert Gagal memuat jadwal; modal tetap terbuka.',
            'Kosong tanpa error — preview: Preview tidak tersedia (copy form transaksi). Live: Jadwal tidak tersedia — Jadwal amortisasi tersimpan tidak ditemukan untuk dokumen ini.',
            'Ringkasan: Tanggal Set, Amor Mulai, Jangka Waktu, Mode, Pair 1/2 Debet & Kredit, Keterangan.',
            'KPI live tanpa residual: Nominal, Total Jadwal, Sudah Diamor, Sisa · bln ke-n/m.',
            'Tabel live: No., Tanggal Jatuh Tempo, Nominal (Rp), Status POSTED/PENDING, Posted At, Jurnal. Empty: Belum ada baris jadwal.',
            'Catatan footer live tanpa penyisihan: Setiap JT = akhir bulan. Status POSTED = Pair 2 sudah di-jurnal EOD; PENDING menunggu EOD. Total jadwal harus sama dengan nominal.',
            'Tutup: onCancel (footer null).',
          ],
        },
      ],
    },
  ],
}
