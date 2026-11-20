import type { HelpGuide } from '../types'

/** Guide #5 — Hak Otorisasi (`/setting/hak`). */
export const HAK_OTORISASI_GUIDE: HelpGuide = {
  id: 'hak-otorisasi',
  order: 5,
  title: 'Hak Otorisasi',
  route: '/setting/hak',
  menuCode: 'SETTING_HAK',
  summary:
    'Pilih pengguna lalu tetapkan hak memutus jenis otorisasi. Terpisah dari menu Inbox/Outbox.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route daftar: /setting/hak. Route pengaturan per user: /setting/hak/{id}.',
        },
        {
          type: 'p',
          text: 'Di sidebar dan hub Setting, item “Hak Otorisasi” muncul jika Anda punya menu SETTING_USER. Membuka halaman diizinkan jika Anda punya SETTING_USER atau SETTING_HAK (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Alur kerja: pilih user di daftar → centang hak → Simpan HAK. Deskripsi halaman: hak memutus otorisasi — terpisah dari menu Otorisasi.',
        },
      ],
    },
    {
      id: 'daftar-user',
      title: 'Daftar pengguna',
      blocks: [
        {
          type: 'p',
          text: 'Tabel menampilkan semua pengguna dengan kolom:',
        },
        {
          type: 'ul',
          items: [
            'Username',
            'Nama',
            'SA — Ya / Tidak',
            'Aktif — Aktif / Nonaktif',
            'Aksi — tautan Atur Hak (membuka checklist hak user tersebut)',
          ],
        },
        {
          type: 'p',
          text: 'Pagination 10 baris per halaman.',
        },
      ],
    },
    {
      id: 'checklist-hak',
      title: 'Halaman checklist hak',
      blocks: [
        {
          type: 'p',
          text: 'Judul menampilkan username yang sedang diatur. Badge di dalam panel: nama lengkap (@username). Petunjuk di halaman: centang hak otorisasi yang dimiliki user ini.',
        },
        {
          type: 'p',
          text: 'Daftar hak diambil dari katalog sistem (lima jenis). Centang yang berlaku untuk user tersebut.',
        },
        {
          type: 'table',
          headers: ['Kode', 'Label di layar', 'Digunakan untuk'],
          rows: [
            [
              'DROPPING_KREDIT',
              'Otorisasi Dropping Kredit',
              'Memutus pengajuan dropping kredit.',
            ],
            [
              'OTOR_TRANSAKSI',
              'Otorisasi Transaksi',
              'Memutus otorisasi transaksi (jenis transaksi mengikuti detail pengajuan, misalnya setoran atau penarikan).',
            ],
            [
              'OTOR_REVERSAL',
              'Otorisasi Reversal',
              'Memutus pengajuan reversal transaksi.',
            ],
            [
              'OTOR_PELUNASAN_DIPERCEPAT',
              'Otorisasi Pelunasan Dipercepat',
              'Memutus pengajuan pelunasan dipercepat.',
            ],
            [
              'PENGKINIAN_DATA',
              'Pengkinian Data',
              'Memutus pengajuan pengkinian data (misalnya data debitur atau agunan).',
            ],
            [
              'OTOR_PERSEDIAAN',
              'Otorisasi Persediaan',
              'Memutus pengkinian Persediaan dan convert Kendaraan menjadi Agunan.',
            ],
          ],
        },
      ],
    },
    {
      id: 'simpan',
      title: 'Simpan HAK',
      blocks: [
        {
          type: 'ol',
          items: [
            'Centang hak yang diinginkan.',
            'Tekan Simpan HAK — seluruh set hak user diganti sesuai centangan saat itu.',
            'Jika yang diubah adalah akun Anda sendiri, sesi di-refresh agar hak aktif langsung mengikuti.',
          ],
        },
        {
          type: 'p',
          text: 'Tombol Batal atau Kembali mengembalikan ke daftar pengguna tanpa menyimpan.',
        },
      ],
    },
  ],
}
