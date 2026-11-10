import type { HelpGuide } from '../types'

/** Guide #53 — Restore Uploads (`/backup/restore-uploads`). */
export const RESTORE_UPLOADS_GUIDE: HelpGuide = {
  id: 'restore-uploads',
  order: 53,
  title: 'Restore Uploads',
  route: '/backup/restore-uploads',
  menuCode: 'BACKUP_RESTORE_UPLOADS',
  summary:
    'Unggah zip untuk mengganti file unggahan nasabah, agunan, avatar, dan perusahaan saja. Database tidak diubah; sesi tetap aktif. Wajib konfirmasi centang + ketik RESTORE.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /backup/restore-uploads. Dibutuhkan menu BACKUP_RESTORE_UPLOADS (atau akun SA). Judul: Restore Uploads. Crumb: Dashboard → Backup & Restore (/backup) → Restore Uploads.',
        },
        {
          type: 'ul',
          items: [
            'Hanya tersedia saat lisensi UNLOCKED. Trial / LOCKED / PRE_TRIAL: Alert “Tidak dapat digunakan dalam mode trial”.',
            'Mengganti file di folder unggahan nasabah, agunan, avatar, dan perusahaan sesuai isi zip.',
            'Database tidak diubah. Anda tetap login setelah restore berhasil (tidak ada logout paksa).',
            'Tindakan tidak dapat dibatalkan. Gunakan zip hasil Backup Uploads atau arsip setara.',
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
              'Message (warning)',
              'Restore akan mengganti foto dan file unggahan',
            ],
            [
              'Description',
              'File unggahan nasabah, agunan, avatar, dan perusahaan akan diganti sesuai isi zip. Database tidak diubah. Anda tetap login setelah restore berhasil. Tindakan ini tidak dapat dibatalkan.',
            ],
          ],
        },
      ],
    },
    {
      id: 'unggah',
      title: 'Unggah zip uploads',
      blocks: [
        {
          type: 'p',
          text: 'Panel “Unggah zip uploads”: Pilih file .zip hasil Backup Uploads. Foto dan file di folder nasabah, agunan, avatar, dan perusahaan akan diganti. Database tidak diubah dan Anda tidak dipaksa logout.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Upload.Dragger',
              'accept .zip. Maks. 1 file. Teks: Klik atau tarik file .zip ke sini. Hint: Hanya arsip uploads (.zip) yang berisi folder nasabah, agunan, avatar, dan/atau company.',
            ],
            [
              'Restore uploads',
              'Tombol primary danger. Disabled jika belum ada file valid, sedang proses, atau lisensi terkunci. Membuka modal konfirmasi.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan validasi file', 'Kapan'],
          rows: [
            [
              'File zip uploads wajib diunggah untuk restore.',
              'Belum ada file saat buka konfirmasi / submit.',
            ],
            [
              'File restore uploads harus berformat .zip. Unggah arsip uploads yang valid.',
              'Ekstensi / nama file bukan .zip.',
            ],
            [
              'File zip uploads kosong. Unggah arsip uploads yang valid.',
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
          text: 'Judul modal: Konfirmasi restore uploads. Pesan: File unggahan nasabah, agunan, avatar, dan perusahaan akan diganti. Database tidak diubah. Nama file terpilih ditampilkan bila ada.',
        },
        {
          type: 'ul',
          items: [
            'Checkbox: Saya memahami file unggahan yang ada akan diganti.',
            'Input: Ketik RESTORE (placeholder RESTORE). Hint: Huruf harus persis RESTORE, tanpa spasi.',
            'Tombol: Batal | Restore uploads (danger). Tombol OK aktif hanya jika centang + teks persis RESTORE.',
            'Peringatan jika belum lengkap: Centang persetujuan dan ketik persis RESTORE untuk melanjutkan.',
          ],
        },
        {
          type: 'table',
          headers: ['Setelah API', 'Perilaku'],
          rows: [
            [
              'Sukses',
              'Toast message dari server; modal ditutup; pilihan file direset. Sesi tetap aktif.',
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
