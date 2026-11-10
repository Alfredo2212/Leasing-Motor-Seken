import type { HelpGuide } from '../types'

/** Guide #51 — Restore Database (`/backup/restore-database`). */
export const RESTORE_DATABASE_GUIDE: HelpGuide = {
  id: 'restore-database',
  order: 51,
  title: 'Restore Database',
  route: '/backup/restore-database',
  menuCode: 'BACKUP_RESTORE_DATABASE',
  summary:
    'Unggah dump SQL penuh untuk mengganti seluruh database (termasuk lisensi dan tanggal sistem), dengan konfirmasi centang + ketik RESTORE, lalu logout paksa ke halaman login.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /backup/restore-database. Dibutuhkan menu BACKUP_RESTORE_DATABASE (atau akun SA). Judul: Restore Database. Crumb: Dashboard → Backup & Restore (/backup) → Restore Database.',
        },
        {
          type: 'ul',
          items: [
            'Hanya tersedia saat lisensi UNLOCKED. Trial / LOCKED / PRE_TRIAL: Alert “Tidak dapat digunakan dalam mode trial”.',
            'Seluruh database diganti sesuai dump, termasuk status lisensi dan hari kerja. File unggahan (nasabah, agunan, avatar, perusahaan) tidak diubah.',
            'Restore diizinkan saat hari OPEN maupun CLOSED (status hari mengikuti isi dump).',
            'Bukan one-click dari daftar cadangan otomatis di Backup Database — wajib unggah file .sql di halaman ini.',
            'Setelah sukses: semua sesi berakhir; pengguna diarahkan ke /login dengan pesan sukses dari server.',
          ],
        },
      ],
    },
    {
      id: 'peringatan',
      title: 'Peringatan di halaman',
      blocks: [
        {
          type: 'table',
          headers: ['Alert', 'Teks'],
          rows: [
            [
              'Message (error)',
              'Restore akan mengganti data, lisensi, dan tanggal sistem',
            ],
            [
              'Description',
              'Seluruh database akan diganti sesuai file dump, termasuk status lisensi dan hari kerja. Restore diizinkan saat hari OPEN maupun CLOSED. Tindakan ini tidak dapat dibatalkan. Setelah berhasil, semua sesi berakhir dan Anda harus login kembali.',
            ],
          ],
        },
      ],
    },
    {
      id: 'unggah',
      title: 'Unggah dump SQL',
      blocks: [
        {
          type: 'p',
          text: 'Panel “Unggah dump SQL”: Pilih file .sql hasil Backup Database. File unggahan tidak diubah. Restore tetap lewat unggah di halaman ini, bukan dari daftar cadangan otomatis.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Upload.Dragger',
              'accept .sql. Maks. 1 file. Teks: Klik atau tarik file .sql ke sini. Hint: Hanya dump PostgreSQL penuh (.sql).',
            ],
            [
              'Restore database',
              'Tombol primary danger. Disabled jika belum ada file valid, sedang proses, atau lisensi terkunci. Membuka modal konfirmasi.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan validasi file', 'Kapan'],
          rows: [
            [
              'File dump SQL wajib diunggah untuk restore database.',
              'Belum ada file saat buka konfirmasi / submit.',
            ],
            [
              'File restore harus berformat .sql. Unggah dump PostgreSQL yang valid.',
              'Ekstensi / nama file bukan .sql.',
            ],
            [
              'File dump SQL kosong. Unggah file .sql yang valid.',
              'Ukuran file 0 atau tidak valid.',
            ],
          ],
        },
      ],
    },
    {
      id: 'konfirmasi',
      title: 'Modal konfirmasi',
      blocks: [
        {
          type: 'p',
          text: 'Judul modal: Konfirmasi restore database. Pesan: Seluruh database akan diganti dengan isi file dump, termasuk lisensi dan hari kerja. Setelah berhasil, sesi berakhir dan Anda harus login kembali. Nama file terpilih ditampilkan bila ada.',
        },
        {
          type: 'ul',
          items: [
            'Checkbox: Saya memahami seluruh data database akan diganti.',
            'Input: Ketik RESTORE (placeholder RESTORE). Hint: Huruf harus persis RESTORE, tanpa spasi.',
            'Tombol: Batal | Restore database (danger). Tombol OK aktif hanya jika centang + teks persis RESTORE.',
            'Peringatan jika belum lengkap: Centang persetujuan dan ketik persis RESTORE untuk melanjutkan.',
            'maskClosable false; tutup dinonaktifkan saat restore berjalan.',
          ],
        },
        {
          type: 'table',
          headers: ['Setelah API', 'Perilaku'],
          rows: [
            [
              'Sukses',
              'Logout paksa + toast message dari server + navigate /login (replace).',
            ],
            [
              '403 mode trial',
              'Halaman terkunci (Alert trial); modal ditutup.',
            ],
            [
              'Gagal lain',
              'Toast error (pesan server atau “Restore gagal.”); modal tetap bisa dipakai ulang.',
            ],
          ],
        },
      ],
    },
  ],
}
