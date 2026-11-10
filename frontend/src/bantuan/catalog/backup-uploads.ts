import type { HelpGuide } from '../types'

/** Guide #52 — Backup Uploads (`/backup/uploads`). */
export const BACKUP_UPLOADS_GUIDE: HelpGuide = {
  id: 'backup-uploads',
  order: 52,
  title: 'Backup Uploads',
  route: '/backup/uploads',
  menuCode: 'BACKUP_UPLOADS',
  summary:
    'Unduh zip file unggahan (nasabah, agunan, avatar, perusahaan) ke peramban. Hanya manual; tidak dibuat otomatis saat Start of Day atau End of Day.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /backup/uploads. Dibutuhkan menu BACKUP_UPLOADS (atau akun SA). Judul: Backup Uploads. Crumb: Dashboard → Backup & Restore (/backup) → Backup Uploads.',
        },
        {
          type: 'ul',
          items: [
            'Hanya tersedia saat lisensi UNLOCKED. Trial / LOCKED / PRE_TRIAL: Alert “Tidak dapat digunakan dalam mode trial”.',
            'Satu unduhan zip berisi folder unggahan nasabah, agunan, avatar, dan perusahaan (company).',
            'Folder audit tidak disertakan.',
            'Cadangan uploads hanya manual lewat peramban; tidak dibuat otomatis saat Start of Day atau End of Day.',
            'Database tidak ikut di dalam zip — untuk dump SQL gunakan Backup Database.',
          ],
        },
      ],
    },
    {
      id: 'unduh',
      title: 'Unduh zip uploads',
      blocks: [
        {
          type: 'p',
          text: 'Panel “Isi arsip zip” menjelaskan isi unduhan. Tombol unduh ada di actions halaman.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Unduh zip uploads',
              'Tombol primary. GET /api/backup/uploads. Loading saat unduh. Nama berkas pola xentrix-uploads-YYYYMMDD-HHMMSS.zip.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            [
              'Cadangan uploads berhasil diunduh ({filename}).',
              'Sukses unduh zip.',
            ],
            [
              'Gagal mengunduh cadangan uploads.',
              'Fallback gagal unduh; atau pesan server.',
            ],
            [
              'Tidak dapat digunakan dalam mode trial',
              'Lisensi bukan UNLOCKED (Alert atau 403 gerbang API).',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Simpan zip di tempat aman. Untuk mengembalikan file unggahan, gunakan menu Restore Uploads dengan zip hasil unduhan ini (atau zip setara yang berisi folder nasabah / agunan / avatar / company).',
        },
      ],
    },
  ],
}
