import type { HelpGuide } from '../types'

/** Guide #2 — Pengaturan Sistem (`/setting/sistem`). */
export const PENGATURAN_SISTEM_GUIDE: HelpGuide = {
  id: 'pengaturan-sistem',
  order: 2,
  title: 'Pengaturan Sistem',
  route: '/setting/sistem',
  menuCode: 'SETTING_SISTEM',
  summary:
    'Atur identitas merek, logo, warna, latar login, dan data kop surat perusahaan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /setting/sistem. Dibutuhkan menu SETTING_SISTEM (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Halaman berupa satu form panjang (bukan tab). Dari atas ke bawah: preview sidebar & kop surat, panel Identitas, panel Branding, panel Kontak & Kop Surat, lalu tombol Simpan / Muat ulang.',
        },
        {
          type: 'p',
          text: 'Logo dan gambar latar disimpan lokal di folder data/uploads/company pada server — tidak memakai CDN atau koneksi internet khusus.',
        },
      ],
    },
    {
      id: 'preview',
      title: 'Preview',
      blocks: [
        {
          type: 'p',
          text: 'Dua kotak preview di bagian atas mengikuti isian form secara langsung:',
        },
        {
          type: 'ul',
          items: [
            'Preview sidebar — warna sidebar, logo (atau ikon default), nama sistem, tagline, dan aksen warna utama.',
            'Preview kop surat — jika kop aktif: logo, nama PDF, alamat, serta baris telepon · email perusahaan. Jika kop nonaktif: teks “Kop surat nonaktif” dan keterangan bahwa ekspor PDF/Excel tidak menampilkan kop.',
          ],
        },
      ],
    },
    {
      id: 'identitas',
      title: 'Identitas',
      blocks: [
        {
          type: 'p',
          text: 'Nama sistem tampil di sidebar, halaman login, judul browser, dan copyright. Nama PDF dipakai sebagai nama perusahaan pada letterhead. Tagline tampil di bawah nama di sidebar/login.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Nama sistem',
              'Maksimal 100 karakter. Kosongkan untuk memakai default: MotoKredit.',
            ],
            [
              'Nama PDF / kop surat',
              'Maksimal 100 karakter. Nama perusahaan pada letterhead PDF & Excel. Di preview, jika kosong dipakai Nama sistem (atau default-nya).',
            ],
            [
              'Tagline',
              'Opsional, maksimal 80 karakter. Kosongkan untuk tagline default: “Solusi Pembiayaan Motor Bekas”.',
            ],
          ],
        },
      ],
    },
    {
      id: 'branding',
      title: 'Branding',
      blocks: [
        {
          type: 'p',
          text: 'Warna utama untuk aksen aplikasi. Warna sidebar juga dipakai sebagai tint overlay halaman login. Logo dipakai di UI dan kop surat. Latar login mengisi seluruh halaman login.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Warna utama',
              'Format #RRGGBB (pemilih warna atau ketik hex). Default #1967D2. Jika dikosongkan saat keluar dari kolom, nilai kembali ke default.',
            ],
            [
              'Warna sidebar / login',
              'Format #RRGGBB. Default #001A3A. Dipakai di gradien menu sidebar dan overlay semi-transparan halaman login.',
            ],
            [
              'Logo',
              'JPG, PNG, atau WebP. Maksimal 2MB. Jika belum diunggah, dipakai ikon default MotoKredit.',
            ],
            [
              'Latar halaman login',
              'JPG, PNG, atau WebP. Maksimal 5MB. Jika belum diunggah, tampilan login memakai latar bawaan.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Upload dan hapus file:',
        },
        {
          type: 'ul',
          items: [
            'Unggah logo / Unggah latar — langsung dikirim ke server saat file dipilih (tidak menunggu tombol Simpan).',
            'Hapus — muncul hanya jika file sudah ada; langsung menghapus file di server.',
            'Setelah berhasil, preview dan tampilan aplikasi diperbarui.',
          ],
        },
        {
          type: 'note',
          text: 'Format yang ditolak atau ukuran melebihi batas akan memunculkan pesan error dan tidak diunggah.',
        },
      ],
    },
    {
      id: 'kontak-kop',
      title: 'Kontak & Kop Surat',
      blocks: [
        {
          type: 'p',
          text: 'Data kontak tampil pada letterhead PDF/Excel bila kop surat aktif. Email IT disimpan terpisah untuk kontak dukungan teknis.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Kop surat PDF & Excel',
              'Sakelar Aktif / Nonaktif. Jika nonaktif, semua ekspor PDF dan Excel tidak menampilkan kop surat. Default: Aktif.',
            ],
            ['Alamat', 'Maksimal 300 karakter. Tampil di letterhead.'],
            ['Telepon', 'Maksimal 100 karakter. Tampil di letterhead.'],
            [
              'Email perusahaan',
              'Maksimal 100 karakter, harus format email valid. Tampil di letterhead bersama telepon.',
            ],
            [
              'Email IT / dukungan',
              'Maksimal 100 karakter, harus format email valid. Tidak ditampilkan di preview kop surat pada halaman ini.',
            ],
          ],
        },
      ],
    },
    {
      id: 'simpan',
      title: 'Simpan & Muat ulang',
      blocks: [
        {
          type: 'ul',
          items: [
            'Simpan — menyimpan Identitas, warna, sakelar kop surat, dan kontak. Tidak mengunggah ulang logo atau latar login.',
            'Muat ulang — mengambil ulang data dari server. Perubahan teks/warna yang belum disimpan akan hilang.',
          ],
        },
        {
          type: 'note',
          text: 'Warna harus format #RRGGBB. Jika tidak valid, penyimpanan dibatalkan dan muncul pesan error.',
        },
      ],
    },
  ],
}
