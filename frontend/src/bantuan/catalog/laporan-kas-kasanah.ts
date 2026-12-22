import type { HelpGuide } from '../types'

/** Guide — Laporan Kas Kasanah (`/pelaporan/kas-kasanah`). */
export const LAPORAN_KAS_KASANAH_GUIDE: HelpGuide = {
  id: 'laporan-kas-kasanah',
  order: 58,
  title: 'Laporan Kas Kasanah',
  route: '/pelaporan/kas-kasanah',
  menuCode: 'LAPORAN_KAS_KASANAH',
  summary:
    'Transaksi Kas Kasanah (expand pecahan) dan posisi denominasi vault per tanggal — LIVE untuk tanggal sistem, snapshot EOD untuk hari yang sudah ditutup.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/kas-kasanah. Menu LAPORAN_KAS_KASANAH (atau SA). Kelas Master Laporan TERBATAS kunci KAS_KASANAH.',
        },
        {
          type: 'ul',
          items: [
            'Scope kosong → data kosong + pesan minta SA atur Master Laporan.',
            'Filter: CabangFilterSelect (001/000) + range tanggal. Default tanggal = tanggal sistem.',
            'List transaksi: status POSTED dan REVERSED. Expand baris menampilkan pecahan × qty transaksi itu.',
            'Kolom list mengikuti Setting → Kolom Laporan (kode KAS_KASANAH). Kolom No terkunci. Tidak ada kolom Aksi.',
            'Kolom Cabang di list dan di sheet/section Transaksi hanya saat filter 000 (di luar Kolom Laporan).',
            'Di bawah list: satu tabel posisi kecil untuk setiap tanggal dalam range (kolom tetap Pecahan / Qty / Nilai — tidak diatur Kolom Laporan).',
            'Export Excel dan PDF: dropdown Export (disabled jika scope kosong).',
          ],
        },
      ],
    },
    {
      id: 'filter-scope',
      title: 'Filter cabang & scope',
      blocks: [
        {
          type: 'ul',
          items: [
            'Filter 00X: hanya transaksi & posisi vault cabang itu, dan hanya jika cabang ada di scope user.',
            'Filter 000: transaksi cabang dalam scope; posisi = jumlah qty pecahan cabang dalam scope.',
            'User scope 001 tidak bisa melihat cabang 002.',
            'User tanpa menu tidak melihat item sidebar / hub / route (RequireMenu).',
          ],
        },
      ],
    },
    {
      id: 'posisi',
      title: 'Posisi denominasi per tanggal',
      blocks: [
        {
          type: 'table',
          headers: ['Tanggal', 'Sumber', 'Keterangan'],
          rows: [
            [
              'Sama dengan tanggal sistem (hari OPEN)',
              'LIVE',
              'Qty dari stok vault saat ini.',
            ],
            [
              'Lebih kecil dari tanggal sistem',
              'SNAPSHOT',
              'Qty dari snapshot EOD tanggal itu (beku).',
            ],
            [
              'Snapshot tidak ada / tanggal di masa depan',
              'MISSING',
              'Tanggal tetap tampil + warning: Snapshot denominasi tidak ada.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setiap blok posisi menampilkan pecahan, qty, nilai subtotal, dan total rupiah — mirip tabel referensi vault di Transaksi Kas Kasanah.',
        },
      ],
    },
    {
      id: 'export',
      title: 'Export Excel dan PDF',
      blocks: [
        {
          type: 'p',
          text: 'Tombol Export (primary) berisi Export Excel dan Export PDF. Scope kosong: tombol disabled. File memakai kop surat perusahaan (pola Laporan Transaksi). Nama file: laporan-kas-kasanah-{from}-{to}-{cabang}.xlsx|.pdf.',
        },
        {
          type: 'ul',
          items: [
            'Isi file: sheet/section Transaksi, Pecahan, Posisi (Excel 3 sheet; PDF 3 section berurutan dengan judul yang sama).',
            'Kolom sheet/section Transaksi mengikuti Kolom Laporan (kode KAS_KASANAH); kolom Cabang disisipkan di depan hanya saat filter 000.',
            'Pecahan: satu baris = satu pecahan dari satu transaksi (bukan kolom teks di baris transaksi).',
            'Posisi: SATU tabel untuk seluruh range (bukan 1 sheet per tanggal). Kolom: Tanggal, Sumber, Pecahan, Qty, Nilai, Warning.',
            'Export boleh meski 0 transaksi asalkan ada posisi harian.',
            'Tanggal MISSING tetap diekspor + warning Snapshot denominasi tidak ada.',
            '0 transaksi dan 0 posisi: toast Tidak ada data untuk diekspor.',
          ],
        },
        {
          type: 'table',
          headers: ['Export', 'Pesan'],
          rows: [
            ['0 transaksi + 0 posisi', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel laporan kas kasanah berhasil diunduh'],
            ['PDF sukses', 'PDF laporan kas kasanah berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
      ],
    },
  ],
}
