import type { HelpGuide } from '../types'

/** Guide — Pembukuan Persediaan (`/pembukuan/persediaan`). */
export const PERSEDIAAN_GUIDE: HelpGuide = {
  id: 'persediaan',
  order: 56,
  title: 'Persediaan',
  route: '/pembukuan/persediaan',
  menuCode: 'PEMBUKUAN_PERSEDIAAN',
  summary:
    'Catat persediaan Kendaraan/Lainnya. Kendaraan: pengkinian dan Jadikan Agunan. Lainnya: posting tambah/jual stok. Otor OTOR_PERSEDIAAN.',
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
            'Lainnya: double-click posting tambah/jual. Nama dan keterangan terkunci. Dalam Limit Persediaan langsung posting; di atas limit OTOR_PERSEDIAAN.',
            'Kendaraan: pengkinian dan Jadikan Agunan tetap OTOR_PERSEDIAAN. Jadikan Agunan mendebet rekening titipan kontrak yang dipilih sebesar harga buku, dan mengkredit leaf persediaan. Nilai taksasi masuk ke Agunan. Saldo titipan harus cukup.',
            'Motor yang menunggu jual Ledger Lokal tidak bisa dikinikan atau dijadikan agunan sampai permintaan itu disetujui atau ditolak. Setelah posting final statusnya TERJUAL.',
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
