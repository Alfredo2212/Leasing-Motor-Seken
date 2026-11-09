import type { HelpGuide } from '../types'

/** Guide #44 — Laporan Inventaris (list + prefs + modal jadwal). Bukan proses /pembukuan/inventaris. */
export const LAPORAN_INVENTARIS_GUIDE: HelpGuide = {
  id: 'laporan-inventaris',
  order: 44,
  title: 'Laporan Inventaris',
  route: '/pelaporan/inventaris',
  menuCode: 'LAPORAN_INVENTARIS',
  summary:
    'List dokumen inventaris as-of posisi tanggal (tab Berwujud / Tidak Berwujud): filter status/user/cari, kolom prefs INVENTARIS, export Excel/PDF, modal Jadwal amortisasi flat tersimpan. Bukan menu proses Inventaris.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/inventaris. Dibutuhkan menu LAPORAN_INVENTARIS (atau akun SA). Judul: Laporan Inventaris. Teks: Satu baris = satu dokumen inventaris pada posisi tanggal. Menampilkan inventaris dengan tanggal set ≤ posisi; akumulasi, sisa nilai, dan progress dihitung as-of posisi tersebut. Klik Jadwal untuk melihat jadwal amortisasi tersimpan.',
        },
        {
          type: 'ul',
          items: [
            'Bukan menu Inventaris proses (/pembukuan/inventaris) — di sini hanya laporan read-only.',
            'Tidak ada halaman detail route terpisah; rincian jadwal lewat modal.',
            'Kolom mengikuti Setting → Kolom Laporan (kode INVENTARIS). Kolom no dan aksi terkunci; aksi tidak ikut export.',
          ],
        },
      ],
    },
    {
      id: 'tab-alert-filter',
      title: 'Tab, alert, filter',
      blocks: [
        {
          type: 'table',
          headers: ['Tab', 'Value API jenis'],
          rows: [
            ['Berwujud', 'BERWUJUD (default)'],
            ['Tidak Berwujud', 'TIDAK_BERWUJUD'],
          ],
        },
        {
          type: 'p',
          text: 'Ganti tab langsung memuat ulang list dengan jenis baru (filter form tetap).',
        },
        {
          type: 'table',
          headers: ['Alert posisi (info)', 'Teks exact (pola)'],
          rows: [
            ['Message (loading)', 'Memuat tanggal sistem…'],
            ['Message (kosong)', 'Tanggal sistem belum tersedia'],
            [
              'Message (ada data tanggal)',
              'Tanggal sistem: {DD/MM/YYYY} · Tab: {Berwujud|Tidak Berwujud} · Posisi: {DD/MM/YYYY}',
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
              'Select searchable allowClear. Placeholder Semua user. Opsi dari listUsers (ALL) + merge user dari hasil list.',
            ],
            [
              'Cari',
              'Placeholder No. inventaris / keterangan. Enter = submit Cari.',
            ],
            ['Cari (tombol)', 'listLaporanInventaris dengan filter + jenis tab aktif.'],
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
            'Bootstrap: gagal tanggal sistem → toast Gagal memuat tanggal sistem; gagal listUsers diabaikan (fallback merge dari items).',
            'Gagal list: toast (fallback Gagal memuat laporan inventaris) + alert Gagal memuat data + Coba lagi.',
            'Empty: Tidak ada dokumen inventaris sesuai filter; error: Data tidak dapat ditampilkan.',
          ],
        },
      ],
    },
    {
      id: 'kolom',
      title: 'Kolom tabel (prefs INVENTARIS)',
      blocks: [
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['no — No', 'Index 1-based halaman (locked, exportable).'],
            ['nomorInventaris — No Inventaris', 'Atau —.'],
            ['tanggalSet — Tanggal Set', 'DD/MM/YYYY.'],
            ['keterangan — Keterangan', 'Ellipsis; atau —.'],
            ['nilaiPengadaan — Nilai Pengadaan', 'Rp (field nominal).'],
            ['susut — Susut', 'Rp nominal baris amor pertama; atau —.'],
            ['susutAkhir — Susut Akhir', 'Rp baris amor terakhir; atau —.'],
            ['tenor — Tenor', '{n} bln.'],
            ['modeAmor — Mode Amor', 'Tag Flat (selalu).'],
            [
              'amorMulai — Amor Mulai',
              'amorMulaiLabel, fallback kode amorMulai, atau —.',
            ],
            ['jtoAwal — JTO Awal', 'DD/MM/YYYY atau —.'],
            ['jtoAkhir — JTO Akhir', 'DD/MM/YYYY atau —.'],
            [
              'pair1Debet / pair1Kredit / pair2Debet / pair2Kredit',
              'COA {kode}—{nama}; fallback kode/nama/COA #id/—.',
            ],
            [
              'status — Status',
              'Tag AKTIF (success) / SELESAI (default) / status mentah.',
            ],
            [
              'progress — Progress',
              'bulan ke-{bulanKe} / {jangkaWaktuBulan}.',
            ],
            ['akumulasi — Akumulasi', 'Rp sudahDiamor as-of posisi.'],
            ['sisaNilai — Sisa Nilai', 'Rp sisa as-of posisi.'],
            [
              'user — User',
              '{nama} ({username}) / nama / username / #id / —.',
            ],
            ['otor — Otor', 'otorUsername trim, atau -.'],
            [
              'aksi — Aksi',
              'Link Jadwal (locked, tidak export) → buka modal jadwal.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey id.',
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog INVENTARIS).',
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
            ['Excel sukses', 'Excel laporan inventaris berhasil diunduh'],
            ['PDF sukses', 'PDF laporan inventaris berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'p',
          text: 'Meta export: tanggalSistem, posisi, jenis tab, statusLabel, userLabel, q. Kolom export dari resolveExport(prefs terbaru); aksi tidak ikut.',
        },
      ],
    },
    {
      id: 'modal-jadwal',
      title: 'Modal Jadwal (AmorFlatPreviewModal)',
      blocks: [
        {
          type: 'p',
          text: 'Trigger: link Jadwal per baris. Mode selalu live (tag TERSIMPAN). Judul: Jadwal Amortisasi — {nomor|—} ({Berwujud|Tidak Berwujud}). Penyisihan aset aktif = Rp1 (residual buku).',
        },
        {
          type: 'ul',
          items: [
            'Subtitle live: Jadwal amortisasi flat tersimpan. Pair 2 di-jurnal EOD per baris (POSTED).',
            'Gagal fetch: toast (fallback Gagal memuat jadwal amortisasi) + Alert di modal Gagal memuat jadwal (description = pesan). Modal tetap terbuka.',
            'Kosong data tanpa error: Jadwal tidak tersedia — Jadwal amortisasi tersimpan tidak ditemukan untuk dokumen ini.',
            'Ringkasan field: Tanggal Set, Amor Mulai (Akhir bulan ini / Akhir bulan berikutnya / kode), Jangka Waktu, Mode (Amor flat), Pair 1/2 Debet & Kredit, Keterangan.',
            'KPI: Nominal, Total Jadwal, Residual buku (Penyisihan aset aktif), Sisa · bln ke-n/m.',
            'Tabel: No., Tanggal Jatuh Tempo, Nominal (Rp), Status (POSTED/PENDING), Posted At, Jurnal. Empty: Belum ada baris jadwal. Summary Total / Nominal transaksi / Penyisihan aset aktif.',
            'Catatan footer live+penyisihan: Setiap JT = akhir bulan. Status POSTED = Pair 2 sudah di-jurnal EOD; PENDING menunggu EOD. Total jadwal = nominal − Rp1 (penyisihan aset aktif).',
            'Tutup: onCancel modal (footer null).',
          ],
        },
      ],
    },
  ],
}
