import type { HelpGuide } from '../types'

/** Guide #1 — Dashboard (`/`). */
export const DASHBOARD_GUIDE: HelpGuide = {
  id: 'dashboard',
  order: 1,
  title: 'Dashboard',
  route: '/',
  menuCode: null,
  summary:
    'Beranda setelah login: profil, catatan pribadi, statistik bulanan, dan chat bersama.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /. Akses: semua pengguna yang sudah login. Menu Dashboard selalu ada di sidebar.',
        },
        {
          type: 'p',
          text: 'Dari atas ke bawah berisi: banner selamat datang, Profil Saya, Catatan Pribadi, Statistik Bulanan, dan Chat Bersama.',
        },
      ],
    },
    {
      id: 'banner',
      title: 'Banner selamat datang',
      blocks: [
        {
          type: 'p',
          text: 'Menampilkan sapaan nama Anda, tanggal dan jam WIB, serta waktu login terakhir (jika ada). Tiga label di sisi kanan hanya hiasan dan tidak bisa diklik.',
        },
      ],
    },
    {
      id: 'profil',
      title: 'Profil Saya',
      blocks: [
        {
          type: 'p',
          text: 'Mengelola data pribadi Anda. Field yang bisa diubah sama dengan bagian profil di Setting → Pengguna & Akses.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            ['Nama Lengkap', 'Dapat diubah (wajib)'],
            ['NIK / Employee ID', 'Dapat diubah'],
            ['Email', 'Dapat diubah'],
            ['No. HP', 'Dapat diubah'],
            ['Jabatan', 'Dapat diubah'],
            ['Departemen', 'Dapat diubah'],
            ['Username', 'Hanya tampilan'],
            ['Role (keterangan)', 'Hanya tampilan'],
            ['Status Akun', 'Hanya tampilan (Aktif / Nonaktif / Terkunci)'],
            ['Akses Mulai', 'Hanya tampilan'],
            ['Akses Berakhir', 'Hanya tampilan'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Simpan profil — menyimpan perubahan field di atas. NIK harus unik; dikosongkan berarti NIK dihapus.',
            'Ganti foto — unggah JPG atau PNG, maksimal 2MB. Foto langsung diganti tanpa menekan Simpan profil.',
            'Jika Akses Berakhir terisi, lonceng notifikasi memberi peringatan mulai 10 hari sebelum tanggal itu agar Anda dapat menghubungi Administrator untuk perpanjangan.',
          ],
        },
      ],
    },
    {
      id: 'catatan',
      title: 'Catatan Pribadi',
      blocks: [
        {
          type: 'p',
          text: 'Catatan kalender hanya untuk Anda; pengguna lain tidak dapat melihatnya.',
        },
        {
          type: 'p',
          text: 'Kalender:',
        },
        {
          type: 'ul',
          items: [
            'Titik merah = hari libur (mengikuti pengaturan hari libur di Master Operasional).',
            'Titik biru = tanggal tersebut punya catatan.',
            'Ganti bulan untuk memuat catatan bulan yang dipilih.',
          ],
        },
        {
          type: 'p',
          text: 'Catatan Tanggal:',
        },
        {
          type: 'ol',
          items: [
            'Pilih tanggal di kalender.',
            'Tulis catatan (maksimal 20.000 karakter).',
            'Tekan Simpan catatan tanggal.',
          ],
        },
        {
          type: 'note',
          text: 'Mengosongkan isi lalu menyimpan akan menghapus catatan tanggal tersebut. Jika tanggal terpilih adalah hari libur, muncul keterangan · Libur.',
        },
      ],
    },
    {
      id: 'statistik',
      title: 'Statistik Bulanan',
      blocks: [
        {
          type: 'p',
          text: 'Ringkasan aktivitas pribadi Anda untuk satu bulan — bukan angka seluruh perusahaan. Kartu hanya muncul sesuai menu yang Anda miliki. Tanpa menu terkait, bagian ini kosong.',
        },
        {
          type: 'p',
          text: 'Pilih bulan di kanan atas. Bulan mendatang tidak bisa dipilih. Periode memakai zona waktu Asia/Jakarta.',
        },
        {
          type: 'p',
          text: 'Otorisasi — muncul jika Anda punya menu Inbox dan/atau Outbox Otorisasi:',
        },
        {
          type: 'table',
          headers: ['Kartu', 'Arti', 'Angka yang ditampilkan'],
          rows: [
            [
              'Inbox Otorisasi',
              'Putusan yang Anda buat sebagai penerima tugas',
              'Disetujui, Ditolak, Revisi',
            ],
            [
              'Outbox Otorisasi',
              'Putusan atas pengajuan yang Anda buat',
              'Disetujui, Ditolak, Revisi',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Hitungan berdasarkan tanggal putusan di bulan yang dipilih. Pengajuan yang masih menunggu tidak dihitung.',
        },
        {
          type: 'p',
          text: 'Transaksi dan Pelunasan — muncul per menu yang Anda miliki (Setoran, Penarikan, Pemindahbukuan, Pendapatan, Biaya, Kas Kasanah, Ledger Lokal, Reversal, Pelunasan Dipercepat):',
        },
        {
          type: 'table',
          headers: ['Jenis kartu', 'Angka', 'Dasar hitungan'],
          rows: [
            [
              'Transaksi biasa (Setoran s.d. Ledger Lokal)',
              'Sukses, Direversal',
              'Transaksi yang Anda buat di bulan itu',
            ],
            [
              'Reversal Transaksi',
              'Menunggu, Sukses, Ditolak, Revisi, Dibatalkan',
              'Pengajuan reversal Anda di bulan itu',
            ],
            [
              'Pelunasan Dipercepat',
              'Sama seperti Reversal',
              'Pengajuan pelunasan Anda di bulan itu',
            ],
          ],
        },
      ],
    },
    {
      id: 'chat',
      title: 'Chat Bersama',
      blocks: [
        {
          type: 'p',
          text: 'Ruang chat umum untuk semua pengguna yang login.',
        },
        {
          type: 'ul',
          items: [
            'Menampilkan pesan 30 hari terakhir.',
            'Status Terhubung / Menghubungkan… menandakan koneksi realtime.',
            'Tulis pesan (maksimal 2.000 karakter), lalu Kirim.',
            'Enter mengirim; Shift+Enter membuat baris baru.',
            'Tombol Hapus hanya ada pada pesan Anda sendiri. Setelah dihapus, pesan hilang dari tampilan semua orang dan tidak bisa dikembalikan.',
          ],
        },
      ],
    },
  ],
}
