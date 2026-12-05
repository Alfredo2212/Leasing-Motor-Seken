import type { HelpGuide } from '../types'

/** Guide — Setting Lisensi (`/setting/lisensi`). */
export const LISENSI_GUIDE: HelpGuide = {
  id: 'lisensi',
  order: 55,
  title: 'Lisensi',
  route: '/setting/lisensi',
  menuCode: 'SETTING_LISENSI',
  summary:
    'Redeem token CORE / EDGE / BRANCH. Unlock CORE pertama kali memicu factory wipe (transaksi hilang; master cabang & RAK tetap).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /setting/lisensi. Dibutuhkan menu SETTING_LISENSI (atau akun SA). Tab: CORE, EDGE, BRANCH.',
        },
        {
          type: 'ul',
          items: [
            'CORE — buka kunci aplikasi (UNLOCKED). Redeem pertama memicu factory wipe operasional.',
            'EDGE — aktifkan modul Edge (butuh CORE sudah UNLOCKED).',
            'BRANCH — tambah slot cabang di Master Operasional → Cabang (kode auto, NONAKTIF, data kosong). Isi nama, pengurus, no SK pengurus, telp kantor, dan alamat, lalu aktifkan.',
          ],
        },
      ],
    },
    {
      id: 'factory-wipe',
      title: 'Factory wipe saat unlock CORE',
      blocks: [
        {
          type: 'p',
          text: 'Setelah token CORE diterima pertama kali, sistem menghapus transaksi, jurnal, kontrak, debitur, agunan, dan persediaan trx, lalu mereset tanggal sistem ke hari server.',
        },
        {
          type: 'ul',
          items: [
            'Tetap: users, license_state, COA (termasuk flag RAK), master_cabang, titik Kehadiran, mapping master, grant menu/hak.',
            'Tidak menghapus master cabang / RAK secara tidak sengaja (Cabang §9.10).',
            'Toast arah: reset transaksi/jurnal/agunan; sesi pengguna tetap.',
          ],
        },
      ],
    },
    {
      id: 'branch',
      title: 'Tab BRANCH',
      blocks: [
        {
          type: 'p',
          text: 'Status menampilkan jumlah slot dan seat berikutnya. Setelah redeem sukses: “Lisensi Cabang berhasil. Slot … ditambahkan (NONAKTIF). Isi data di Master Operasional → Cabang.”',
        },
      ],
    },
  ],
}
