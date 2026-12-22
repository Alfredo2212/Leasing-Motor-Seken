import type { HelpGuide } from '../types'

/** Guide #9 — Kolom Laporan (`/setting/kolom-laporan`). */
export const KOLOM_LAPORAN_GUIDE: HelpGuide = {
  id: 'kolom-laporan',
  order: 9,
  title: 'Kolom Laporan',
  route: '/setting/kolom-laporan',
  menuCode: 'SETTING_KOLOM_LAPORAN',
  summary:
    'Atur kolom tampil dan urutannya pada daftar laporan; berlaku untuk seluruh perusahaan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /setting/kolom-laporan. Dibutuhkan menu SETTING_KOLOM_LAPORAN (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi halaman: atur kolom yang tampil dan urutannya pada daftar laporan (berlaku untuk seluruh perusahaan).',
        },
        {
          type: 'p',
          text: 'Pilih satu jenis laporan, sesuaikan urutan dan tampilan kolom, lalu Simpan. Pengaturan per laporan tersimpan terpisah.',
        },
      ],
    },
    {
      id: 'pilih-laporan',
      title: 'Pilih laporan',
      blocks: [
        {
          type: 'p',
          text: 'Dropdown “Pilih laporan” berisi:',
        },
        {
          type: 'ul',
          items: [
            'Laporan Jurnal',
            'Laporan Buku Besar',
            'Laporan Angsuran JTO',
            'Laporan Nominatif Kredit',
            'Laporan Nasabah',
            'Laporan Agunan',
            'Laporan Transaksi',
            'Laporan Inventaris',
            'Laporan BDD',
            'Laporan Persediaan',
            'Laporan Kas Kasanah',
          ],
        },
        {
          type: 'p',
          text: 'Default pilihan saat membuka halaman: Laporan Jurnal.',
        },
        {
          type: 'p',
          text: 'Jika ada perubahan belum disimpan lalu Anda memilih laporan lain, muncul konfirmasi “Buang perubahan?” dengan tombol Buang & lanjut / Batal.',
        },
      ],
    },
    {
      id: 'tabel-editor',
      title: 'Tabel editor kolom',
      blocks: [
        {
          type: 'table',
          headers: ['Kolom tabel', 'Keterangan'],
          rows: [
            [
              'Urutan',
              'Tombol naik / turun. Hanya untuk kolom yang tidak terkunci dan berposisi normal. Tidak bisa bertukar tempat dengan kolom terkunci.',
            ],
            [
              'Kolom',
              'Nama kolom. Jika terkunci, ada teks “(tetap)” di samping label.',
            ],
            [
              'Tampil',
              'Sakelar Ya / Tidak. Kolom terkunci tidak bisa diubah tampilannya.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol aksi di header halaman: Reset ke default dan Simpan.',
        },
      ],
    },
    {
      id: 'simpan-reset',
      title: 'Simpan dan Reset ke default',
      blocks: [
        {
          type: 'ol',
          items: [
            'Simpan — menyimpan urutan dan tampilan kolom untuk laporan yang sedang dipilih. Tombol nonaktif jika tidak ada perubahan.',
            'Reset ke default — konfirmasi “Reset ke default?” lalu menghapus preferensi tersimpan untuk laporan itu dan mengembalikan katalog default. Tombol Reset berwarna bahaya.',
          ],
        },
      ],
    },
  ],
}
