import type { HelpGuide } from '../types'

/** Guide #6 — Limit Transaksi (`/setting/limit`). */
export const LIMIT_TRANSAKSI_GUIDE: HelpGuide = {
  id: 'limit-transaksi',
  order: 6,
  title: 'Limit Transaksi',
  route: '/setting/limit',
  menuCode: 'SETTING_LIMIT_USER',
  summary:
    'Pilih pengguna lalu atur batas nominal per jenis transaksi. Kosong = wajib otorisasi.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route daftar: /setting/limit. Route pengaturan per user: /setting/limit/{id}.',
        },
        {
          type: 'p',
          text: 'Di sidebar dan hub Setting, item “Limit Transaksi” muncul jika Anda punya menu SETTING_USER. Membuka halaman diizinkan jika Anda punya SETTING_USER atau SETTING_LIMIT_USER (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Alur kerja: pilih user di daftar → isi batas nominal → Simpan Limit. Deskripsi halaman edit: kosong (null) = belum diisi — nominal transaksi jenis itu wajib otorisasi. Hak otorisasi diatur terpisah di menu Hak Otorisasi.',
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
            'Limit Setoran — nilai tersimpan, atau — jika kosong',
            'Aksi — tautan Atur Limit (membuka form limit user tersebut)',
          ],
        },
        {
          type: 'p',
          text: 'Pagination 10 baris per halaman.',
        },
      ],
    },
    {
      id: 'form-limit',
      title: 'Halaman form limit',
      blocks: [
        {
          type: 'p',
          text: 'Judul menampilkan username yang sedang diatur. Badge di dalam panel: nama lengkap (@username). Tombol Kembali mengembalikan ke daftar tanpa menyimpan.',
        },
        {
          type: 'p',
          text: 'Jika ada lebih dari satu cabang, pilih cabang lewat dropdown. Hanya limit cabang yang dipilih yang tampil. Opsi 000 menyalin isian ke semua cabang konkret (001, 002, dan seterusnya). Satu cabang saja tidak menampilkan dropdown.',
        },
        {
          type: 'p',
          text: 'Setiap field berupa angka (minimal 0). Placeholder “Kosong = null”. Field kosong disimpan sebagai null.',
        },
      ],
    },
    {
      id: 'field-limit',
      title: 'Field limit',
      blocks: [
        {
          type: 'table',
          headers: ['Label di layar', 'Digunakan untuk'],
          rows: [
            ['Limit Setoran', 'Batas nominal transaksi setoran.'],
            ['Limit Penarikan', 'Batas nominal transaksi penarikan.'],
            ['Limit Pemindahbukuan', 'Batas nominal transaksi pemindahbukuan.'],
            ['Limit Pendapatan', 'Batas nominal transaksi pendapatan.'],
            ['Limit Biaya', 'Batas nominal transaksi biaya.'],
            ['Limit Kas Kasanah', 'Batas nominal transaksi kas kasanah.'],
            ['Limit Ledger', 'Batas nominal transaksi ledger lokal.'],
            ['Limit Reversal', 'Batas nominal transaksi reversal.'],
            ['Limit Transaksi Inventaris', 'Batas nominal transaksi inventaris.'],
            ['Limit Transaksi BDD', 'Batas nominal transaksi BDD.'],
          ],
        },
      ],
    },
    {
      id: 'arti-nilai',
      title: 'Arti nilai kosong dan terisi',
      blocks: [
        {
          type: 'ul',
          items: [
            'Kosong (null) — transaksi jenis itu selalu membutuhkan otorisasi.',
            'Terisi — otorisasi dibutuhkan hanya jika nominal melebihi nilai limit.',
            'Nilai negatif ditolak oleh sistem.',
          ],
        },
      ],
    },
    {
      id: 'simpan',
      title: 'Simpan Limit',
      blocks: [
        {
          type: 'ol',
          items: [
            'Isi field yang diinginkan (atau kosongkan untuk null).',
            'Tekan Simpan Limit — seluruh set limit user diganti sesuai isian saat itu.',
            'Jika yang diubah adalah akun Anda sendiri, sesi di-refresh agar limit aktif langsung mengikuti.',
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
