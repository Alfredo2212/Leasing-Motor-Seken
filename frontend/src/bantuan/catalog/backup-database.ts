import type { HelpGuide } from '../types'

/** Guide #50 — Backup Database (`/backup/database`). */
export const BACKUP_DATABASE_GUIDE: HelpGuide = {
  id: 'backup-database',
  order: 50,
  title: 'Backup Database',
  route: '/backup/database',
  menuCode: 'BACKUP_DATABASE',
  summary:
    'Unduh dump SQL penuh PostgreSQL ke peramban (termasuk status lisensi) dan lihat/unduh cadangan otomatis di server yang dibuat sebelum Start of Day dan End of Day.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /backup/database. Dibutuhkan menu BACKUP_DATABASE (atau akun SA). Judul: Backup Database. Crumb: Dashboard → Backup & Restore (/backup) → Backup Database. Hub /backup hanya navigasi ke empat menu backup/restore.',
        },
        {
          type: 'ul',
          items: [
            'Hanya tersedia saat lisensi UNLOCKED. Trial / LOCKED / PRE_TRIAL: Alert info “Tidak dapat digunakan dalam mode trial”; tombol dan tabel cadangan otomatis tidak tampil.',
            'Cadangan manual: dump SQL penuh diunduh lewat peramban; tidak memakai slot retensi cadangan otomatis (maks. 100 berkas di server).',
            'Cadangan otomatis: dibuat server sebelum Start of Day dan sebelum setiap End of Day (termasuk tiap hari cascade libur). Nama berkas: backup-sod-YYYYMMDD-HHMMSS.sql / backup-eod-YYYYMMDD-HHMMSS.sql.',
            'Daftar cadangan otomatis hanya untuk unduh. Pemulihan database lewat menu Restore Database (unggah file), bukan dari daftar ini.',
          ],
        },
      ],
    },
    {
      id: 'manual',
      title: 'Cadangan manual',
      blocks: [
        {
          type: 'p',
          text: 'Panel “Cadangan manual”: Dump SQL penuh PostgreSQL, termasuk status lisensi. Berkas diunduh lewat peramban dan tidak memakai slot cadangan otomatis.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Backup sekarang',
              'Tombol primary di actions halaman. GET /api/backup/database. Loading pada tombol saat unduh berjalan.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            [
              'Cadangan database berhasil diunduh ({filename}).',
              'Sukses unduh manual (nama berkas pola xentrix-database-YYYYMMDD-HHMMSS.sql).',
            ],
            [
              'Gagal mengunduh cadangan database.',
              'Fallback gagal unduh; atau pesan server.',
            ],
            [
              'Tidak dapat digunakan dalam mode trial',
              'Lisensi bukan UNLOCKED (Alert halaman atau 403 gerbang API).',
            ],
          ],
        },
      ],
    },
    {
      id: 'otomatis',
      title: 'Cadangan otomatis',
      blocks: [
        {
          type: 'p',
          text: 'Panel “Cadangan otomatis”: Berkas SQL yang dibuat server sebelum Start of Day dan sebelum setiap End of Day, paling baru di atas, hingga 100 berkas. Daftar ini hanya untuk unduh. Pemulihan database dilakukan lewat menu Restore Database.',
        },
        {
          type: 'table',
          headers: ['Kontrol / kolom', 'Arti'],
          rows: [
            [
              'Muat ulang',
              'GET /api/backup/database/auto. Loading pada tombol + tabel.',
            ],
            ['Nama berkas', 'Nama file .sql di server (backup-sod-* / backup-eod-*).'],
            [
              'Waktu',
              'lastModifiedEpochMs → tampilan DD/MM/YYYY HH:mm:ss (WIB). Tidak valid → —.',
            ],
            ['Ukuran', 'sizeBytes → B / KB / MB / GB (locale id-ID). Tidak valid → —.'],
            [
              'Unduh',
              'Link per baris. GET /api/backup/database/auto/{filename}. Loading per nama berkas; baris lain dinonaktifkan saat unduh berjalan.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan / teks kosong', 'Kapan'],
          rows: [
            [
              'Cadangan otomatis berhasil diunduh ({filename}).',
              'Sukses unduh dari daftar.',
            ],
            [
              'Gagal mengunduh cadangan otomatis.',
              'Fallback gagal unduh baris; atau pesan server.',
            ],
            [
              'Gagal memuat daftar cadangan otomatis.',
              'Fallback gagal muat daftar; atau pesan server (toast error + emptyText tabel).',
            ],
            ['Belum ada cadangan otomatis.', 'Tabel kosong tanpa error muat.'],
          ],
        },
        {
          type: 'note',
          text: 'File unggahan (nasabah, agunan, avatar, perusahaan) tidak dicadangkan otomatis. Untuk itu gunakan menu Backup Uploads.',
        },
      ],
    },
  ],
}
