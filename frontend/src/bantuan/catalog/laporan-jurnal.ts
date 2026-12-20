import type { HelpGuide } from '../types'

/** Guide #35 — Laporan Jurnal (jurnal AUTO per periode). */
export const LAPORAN_JURNAL_GUIDE: HelpGuide = {
  id: 'laporan-jurnal',
  order: 35,
  title: 'Laporan Jurnal',
  route: '/pelaporan/jurnal',
  menuCode: 'LAPORAN_JURNAL',
  summary:
    'Daftar baris jurnal otomatis per rentang tanggal sistem: filter dari–sampai, Muat, tabel dens, export Excel/PDF. Path lama /pembukuan/jurnal dan /stub/jurnal dialihkan ke sini.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/jurnal. Dibutuhkan menu LAPORAN_JURNAL (atau akun SA). Judul: Laporan Jurnal. Teks: Daftar jurnal AUTO (tidak ada input manual). Filter default = tanggal sistem (dari–sampai hari yang sama). Urut terbaru di atas.',
        },
        {
          type: 'ul',
          items: [
            'Alert info: Jurnal dibuat otomatis dari mapping Master Transaksi / Master Kredit + nominal transaksi.',
            'Redirect path lama: /pembukuan/jurnal, /stub/jurnal, dan /stub/laporan → /pelaporan/jurnal.',
            'Bukan Laporan Buku Besar. Visibilitas/urutan kolom mengikuti preferensi Setting → Kolom Laporan (kode JURNAL).',
          ],
        },
      ],
    },
    {
      id: 'filter',
      title: 'Filter dan Muat',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Range tanggal',
              'RangePicker format DD/MM/YYYY, allowClear false. Default: tanggal sistem–tanggal sistem (dari getTanggalSistem).',
            ],
            ['Muat', 'Ambil jurnal untuk from–to (YYYY-MM-DD). Loading pada tombol.'],
            ['Export', 'Dropdown kanan atas: Export Excel / Export PDF.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Validasi klien: Tanggal dari tidak boleh setelah tanggal sampai.',
            'Gagal muat: Gagal memuat jurnal, atau pesan server.',
            'Tidak ada kotak cari / filter COA / expand baris / modal detail di halaman ini.',
          ],
        },
      ],
    },
    {
      id: 'tabel',
      title: 'Tabel baris jurnal',
      blocks: [
        {
          type: 'p',
          text: 'Satu JournalEntry dipecah jadi beberapa baris (satu per journal line, urut lineNo). Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data.',
        },
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['noTransaksi — No. Transaksi', 'kodeTransaksi, atau —.'],
            ['tanggal — Tanggal', 'businessDate DD/MM/YYYY.'],
            [
              'waktu — Waktu',
              'createdAt sebagai HH:MM:SS:cs (centisecond) zona Asia/Jakarta.',
            ],
            ['user — User', 'createdByUsername, atau SISTEM.'],
            [
              'otor — Otor',
              'Jika user = SISTEM → -; selain itu authorizedByUsername atau -.',
            ],
            ['coa — COA', '{kode} — {nama}; warna dari preferensi warna COA level 5 bila ada.'],
            ['cabang — Cabang', 'Tag kode cabang baris jurnal, atau —.'],
            ['debet — Debet', 'Rp jika side D; selainnya —.'],
            ['kredit — Kredit', 'Rp jika side C/K; selainnya —.'],
            ['keteranganSistem — Keterangan Sistem', 'Teks clamped, atau kosong.'],
            ['keteranganUser — Keterangan User', 'Teks clamped, atau kosong.'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog).',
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
            ['Export Excel sukses', 'Excel Jurnal berhasil diunduh'],
            ['Export PDF sukses', 'PDF Jurnal berhasil diunduh'],
            ['Gagal Excel', 'Gagal export Excel, atau pesan error'],
            ['Gagal PDF', 'Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'p',
          text: 'Sebelum export, prefs Kolom Laporan di-reload; kolom export mengikuti resolveExport. Tidak ada syarat “muat dulu” terpisah — memakai rows yang sedang tampil (boleh 0 baris).',
        },
      ],
    },
  ],
}
