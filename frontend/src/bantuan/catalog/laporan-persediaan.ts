import type { HelpGuide } from '../types'

/** Guide — Laporan Persediaan (`/pelaporan/persediaan`). */
export const LAPORAN_PERSEDIAAN_GUIDE: HelpGuide = {
  id: 'laporan-persediaan',
  order: 57,
  title: 'Laporan Persediaan',
  route: '/pelaporan/persediaan',
  menuCode: 'LAPORAN_PERSEDIAAN',
  summary:
    'Daftar/nilai persediaan dengan filter cabang (mode 000) dan scope Master Laporan TERBATAS PERSEDIAAN.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/persediaan. Menu LAPORAN_PERSEDIAAN (atau SA). Pixel filter cabang mengikuti Cabang §18 / §19.',
        },
        {
          type: 'ul',
          items: [
            'Scope kosong → data kosong + pesan minta SA atur Master Laporan.',
            'Filter status: AKTIF (default), DIPINDAHKAN_AGUNAN, TERJUAL, SEMUA.',
            'Filter `cabang=001|000` selaras laporan operasional lain.',
            'Data master mapping tidak dihapus factory wipe; baris transaksi persediaan ikut wipe.',
          ],
        },
      ],
    },
  ],
}
