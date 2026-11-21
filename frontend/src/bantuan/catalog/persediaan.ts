import type { HelpGuide } from '../types'

/** Guide — Pembukuan Persediaan (`/pembukuan/persediaan`). */
export const PERSEDIAAN_GUIDE: HelpGuide = {
  id: 'persediaan',
  order: 56,
  title: 'Persediaan',
  route: '/pembukuan/persediaan',
  menuCode: 'PEMBUKUAN_PERSEDIAAN',
  summary:
    'Catat persediaan Kendaraan/Lainnya, pengkinian harga, dan convert Kendaraan → Agunan (otor OTOR_PERSEDIAAN).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pembukuan/persediaan. Menu PEMBUKUAN_PERSEDIAAN (atau SA). Mapping induk COA di Master Pembukuan → Persediaan.',
        },
        {
          type: 'ul',
          items: [
            'Create: langsung (tanpa otor); pilih leaf Debet/Kredit; jurnal Pair.',
            'Pengkinian harga: Δ ke COA yang sama; butuh otor OTOR_PERSEDIAAN bila di luar limit.',
            'Convert Kendaraan → Agunan: wajib kontrak + taksasi + otor OTOR_PERSEDIAAN.',
            'Tag jurnal mengikuti aturan Cabang (home pengaju / konteks trx).',
          ],
        },
      ],
    },
    {
      id: 'laporan',
      title: 'Laporan',
      blocks: [
        {
          type: 'p',
          text: 'Laporan Persediaan: /pelaporan/persediaan (menu LAPORAN_PERSEDIAAN). Scope TERBATAS di Master Laporan kunci PERSEDIAAN.',
        },
      ],
    },
  ],
}
