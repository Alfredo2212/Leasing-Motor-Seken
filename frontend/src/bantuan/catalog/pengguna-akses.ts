import type { HelpGuide } from '../types'

/** Guide #3 — Pengguna & Akses (`/setting/users`). */
export const PENGGUNA_AKSES_GUIDE: HelpGuide = {
  id: 'pengguna-akses',
  order: 3,
  title: 'Pengguna & Akses',
  route: '/setting/users',
  menuCode: 'SETTING_USER',
  summary:
    'Kelola daftar pengguna, profil, status akun, password sementara, dan ekspor daftar.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /setting/users. Dibutuhkan menu SETTING_USER (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Halaman terdiri dari toolbar filter, tabel daftar pengguna, dan drawer Tambah/Edit Pengguna. Role di kolom/filter adalah teks keterangan bebas (bukan daftar role sistem yang mengatur menu atau hak).',
        },
      ],
    },
    {
      id: 'toolbar',
      title: 'Pencarian, filter, dan ekspor',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Cari',
              'Mencari nama, username, email, atau NIK. Tekan Enter untuk menjalankan pencarian. Tombol clear mengosongkan teks.',
            ],
            [
              'Filter Role',
              'Pilihan “Semua Role” plus role yang sudah muncul di data. Daftar role diisi dari field Role (keterangan) pengguna.',
            ],
            [
              'Filter Status',
              'Semua Status, Aktif, Nonaktif, atau Terkunci.',
            ],
            [
              'Export',
              'Excel (.xlsx) atau PDF (.pdf). Isi file mengikuti pencarian dan filter yang aktif. Nama unduhan: daftar-pengguna.xlsx atau daftar-pengguna.pdf.',
            ],
            ['Tambah Pengguna', 'Membuka drawer kosong untuk membuat akun baru.'],
          ],
        },
      ],
    },
    {
      id: 'tabel',
      title: 'Tabel daftar pengguna',
      blocks: [
        {
          type: 'p',
          text: 'Kolom yang ditampilkan:',
        },
        {
          type: 'ul',
          items: [
            'No — nomor urut mengikuti halaman tabel.',
            'Nama Lengkap — disertai avatar (jika ada).',
            'Username',
            'Role — tag berwarna dari teks Role (keterangan); kosong ditampilkan sebagai —.',
            'Status — Aktif, Nonaktif, atau Terkunci.',
            'Terakhir Login — format DD/MM/YYYY HH:mm; kosong = —.',
            'Aksi — ikon Edit dan menu ⋮.',
          ],
        },
        {
          type: 'p',
          text: 'Pagination default 10 baris per halaman, dapat diubah, dengan keterangan “Menampilkan … dari … pengguna”.',
        },
      ],
    },
    {
      id: 'aksi-baris',
      title: 'Aksi per baris',
      blocks: [
        {
          type: 'table',
          headers: ['Aksi', 'Kapan muncul', 'Perilaku'],
          rows: [
            ['Edit', 'Selalu', 'Membuka drawer dengan data pengguna terisi.'],
            [
              'Aktifkan',
              'Status Nonaktif, dan bukan akun SA',
              'Mengubah status menjadi Aktif.',
            ],
            [
              'Nonaktifkan',
              'Status Aktif, dan bukan akun SA',
              'Mengubah status menjadi Nonaktif.',
            ],
            [
              'Kunci Akun',
              'Status Aktif, dan bukan akun SA',
              'Mengubah status menjadi Terkunci.',
            ],
            [
              'Buka Kunci',
              'Status Terkunci, dan bukan akun SA',
              'Mengaktifkan kembali akun. Password sementara diset sama dengan username; pengguna wajib mengganti password setelah login.',
            ],
            [
              'Reset Password',
              'Selalu (termasuk SA)',
              'Password sementara = username; wajib ganti setelah login. Jika akun sedang Terkunci, status ikut diaktifkan kembali.',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Setelah Buka Kunci atau Reset Password dari filter Status = Terkunci, filter otomatis kembali ke Semua Status agar baris yang baru aktif tetap terlihat di tabel.',
        },
      ],
    },
    {
      id: 'drawer-pribadi',
      title: 'Drawer — Data Pribadi',
      blocks: [
        {
          type: 'p',
          text: 'Judul drawer: “Tambah Pengguna” atau “Edit Pengguna”. Bagian atas drawer berisi foto profil.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Foto',
              'Unggah JPG atau PNG. File dipilih di drawer dan diunggah ke server setelah Simpan profil berhasil.',
            ],
            ['Nama Lengkap', 'Wajib diisi.'],
            [
              'NIK / Employee ID',
              'Opsional. Jika diisi harus unik di seluruh pengguna; jika bentrok, penyimpanan ditolak.',
            ],
            ['Email', 'Opsional.'],
            ['No. HP', 'Opsional.'],
            ['Jabatan', 'Opsional. Contoh: Credit Analyst.'],
            ['Departemen', 'Opsional. Contoh: Kredit.'],
            [
              'Role (keterangan)',
              'Teks bebas untuk label di tabel dan filter. Contoh: Marketing, Teller.',
            ],
          ],
        },
      ],
    },
    {
      id: 'drawer-login',
      title: 'Drawer — Data Login',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Username',
              'Wajib. Harus unik. Bisa diubah saat edit (asal tidak bentrok dengan username lain).',
            ],
            [
              'Password (akun baru)',
              'Tidak diisi manual. Sistem membuat password sementara sama dengan username. Pengguna wajib mengganti password setelah login pertama.',
            ],
            [
              'Password (saat edit)',
              'Tidak diubah dari drawer. Gunakan aksi Reset Password di menu baris.',
            ],
            [
              'Status Akun',
              'Aktif / Nonaktif / Terkunci. Untuk akun Security Administrator (SA), pilihan status dinonaktifkan dan tidak dapat diubah dari drawer.',
            ],
            [
              'Tanggal Mulai Akses',
              'Opsional. Format tampilan DD/MM/YYYY; disimpan sebagai tanggal.',
            ],
            [
              'Tanggal Berakhir Akses',
              'Opsional. Format tampilan DD/MM/YYYY; disimpan sebagai tanggal.',
            ],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: Efek tepat Tanggal Mulai/Berakhir Akses terhadap login (misalnya ditolak di luar rentang) mengikuti aturan backend keamanan — pastikan wording ini cukup untuk operator, atau diperjelas setelah dicek di lingkungan live.',
        },
      ],
    },
    {
      id: 'drawer-catatan',
      title: 'Drawer — Catatan',
      blocks: [
        {
          type: 'p',
          text: 'Field Catatan: teks bebas untuk catatan internal tentang pengguna tersebut.',
        },
      ],
    },
    {
      id: 'simpan-drawer',
      title: 'Simpan drawer',
      blocks: [
        {
          type: 'ol',
          items: [
            'Tekan Simpan di footer drawer.',
            'Sistem memvalidasi field wajib dan aturan unik (username, NIK bila diisi).',
            'Akun dibuat atau diperbarui.',
            'Jika ada foto yang dipilih, foto diunggah setelah data tersimpan.',
            'Drawer ditutup dan tabel dimuat ulang.',
          ],
        },
        {
          type: 'p',
          text: 'Tombol Batal menutup drawer tanpa menyimpan.',
        },
      ],
    },
  ],
}
