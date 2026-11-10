import type { HelpGuide } from '../types'

/** Guide #4 — Aktifkan Menu (`/setting/menu`). */
export const AKTIFKAN_MENU_GUIDE: HelpGuide = {
  id: 'aktifkan-menu',
  order: 4,
  title: 'Aktifkan Menu',
  route: '/setting/menu',
  menuCode: 'SETTING_MENU',
  summary:
    'Pilih pengguna lalu centang menu sidebar yang boleh diakses. Menu, hak otorisasi, dan limit diatur terpisah.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route daftar: /setting/menu. Route pengaturan per user: /setting/menu/{id}.',
        },
        {
          type: 'p',
          text: 'Di sidebar dan hub Setting, item “Aktifkan Menu” muncul jika Anda punya menu SETTING_USER. Membuka halaman diizinkan jika Anda punya SETTING_USER atau SETTING_MENU (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Alur kerja: pilih user di daftar → centang menu → Simpan Menu. Deskripsi halaman menegaskan: DASHBOARD selalu tersedia; menu, hak, dan limit adalah tiga sumbu terpisah.',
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
            'Aksi — tautan Atur Menu (membuka checklist user tersebut)',
          ],
        },
        {
          type: 'p',
          text: 'Pagination 10 baris per halaman.',
        },
      ],
    },
    {
      id: 'checklist',
      title: 'Halaman checklist menu',
      blocks: [
        {
          type: 'p',
          text: 'Judul menampilkan username yang sedang diatur. Badge di dalam panel: nama lengkap (@username).',
        },
        {
          type: 'ul',
          items: [
            'Dashboard selalu tersedia untuk login dan tidak muncul sebagai kotak centang di sini.',
            'Parent grup (misalnya Transaksi) bersifat bantu centang massal: mencentang parent mengaktifkan semua child; child tetap bisa dipilih satu per satu. Parent yang sebagian tercentang tampil indeterminate.',
            'Yang disimpan ke database adalah kode menu child, bukan label parent.',
          ],
        },
      ],
    },
    {
      id: 'grup-menu',
      title: 'Isi checklist per grup',
      blocks: [
        {
          type: 'table',
          headers: ['Grup (parent)', 'Menu yang bisa dicentang'],
          rows: [
            [
              'Setting',
              'Pengaturan Sistem; Pengguna & Akses; Aktifkan Menu; Hak Otorisasi; Limit Transaksi; Penomoran; Kolom Laporan',
            ],
            ['Master', 'Master Operasional; Master Pembukuan; Master Transaksi; Master Kredit'],
            [
              'Transaksi',
              'Setoran; Penarikan; Pemindahbukuan; Pendapatan; Biaya; Kas Kasanah; Ledger Lokal; Reversal',
            ],
            [
              'Admin Kredit',
              'Nasabah; Kredit; Dropping; Agunan; Jadwal Angsuran; Pelunasan Dipercepat; Manual Debet Angsuran',
            ],
            [
              'Otorisasi',
              'Inbox Otorisasi; Outbox Otorisasi (Otorisasi Pending tidak ditampilkan di checklist)',
            ],
            ['Pembukuan', 'Rincian ABA; Inventaris; BDD'],
            [
              'Pelaporan',
              'Jurnal; Buku Besar; Angsuran; Nominatif Kredit; Nasabah; Agunan; Transaksi; Neraca; Laba Rugi; Inventaris; BDD',
            ],
            ['Audit', 'Log Interface; Log Database; Log Backend'],
            [
              'Backup & Restore',
              'Backup Database; Restore Database; Backup Uploads; Restore Uploads',
            ],
            [
              'Lainnya',
              'End of Day / Start of Day; Notifikasi (header); Bantuan',
            ],
          ],
        },
      ],
    },
    {
      id: 'otorisasi-pending',
      title: 'Otorisasi Pending (otomatis)',
      blocks: [
        {
          type: 'p',
          text: 'Untuk grup Otorisasi, centang Inbox dan/atau Outbox. Menu Otorisasi Pending ditambahkan otomatis oleh sistem jika salah satu atau keduanya aktif.',
        },
        {
          type: 'ul',
          items: [
            'Pending tidak muncul sebagai kotak centang dan tidak perlu (serta tidak bisa) diatur manual di halaman ini.',
            'Jika Inbox dan Outbox keduanya tidak dicentang, Pending ikut dihapus dari daftar menu user.',
          ],
        },
      ],
    },
    {
      id: 'efek-setting-user',
      title: 'Efek grant Setting yang terkait',
      blocks: [
        {
          type: 'p',
          text: 'Jika user mendapat menu Pengguna & Akses (SETTING_USER), sidebar menampilkan sekaligus: Pengguna & Akses, Aktifkan Menu, Hak Otorisasi, Limit Transaksi, dan Keamanan.',
        },
        {
          type: 'p',
          text: 'Keamanan tidak punya kotak centang sendiri di checklist ini; tampilan menu Keamanan mengikuti grant SETTING_USER di atas. Kode Aktifkan Menu, Hak Otorisasi, dan Limit Transaksi tetap tersedia sebagai child di grup Setting.',
        },
      ],
    },
    {
      id: 'bantuan-notifikasi',
      title: 'Bantuan dan Notifikasi di checklist',
      blocks: [
        {
          type: 'ul',
          items: [
            'Bantuan — ada di grup Lainnya. Di sidebar aplikasi, menu Bantuan selalu terlihat untuk setiap pengguna yang sudah login.',
            'Notifikasi (header) — ada di grup Lainnya sebagai opsi checklist.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: Pastikan efek centang Notifikasi (header) di lingkungan live (apakah mengubah ikon/header). Untuk Bantuan, sidebar selalu tampil meski grant dicentang atau tidak.',
        },
      ],
    },
    {
      id: 'simpan',
      title: 'Simpan Menu',
      blocks: [
        {
          type: 'ol',
          items: [
            'Centang menu yang diinginkan.',
            'Tekan Simpan Menu — seluruh set menu user diganti sesuai centangan saat itu.',
            'Jika yang diubah adalah akun Anda sendiri, sesi di-refresh agar sidebar langsung mengikuti.',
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
