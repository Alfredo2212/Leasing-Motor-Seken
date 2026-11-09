import type { HelpGuide } from '../types'

/** Guide #7 — Keamanan (`/setting/keamanan`). */
export const KEAMANAN_GUIDE: HelpGuide = {
  id: 'keamanan',
  order: 7,
  title: 'Keamanan',
  route: '/setting/keamanan',
  menuCode: 'SETTING_USER',
  summary:
    'Atur waktu session autokick. Menu Keamanan mengikuti grant Pengguna & Akses.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /setting/keamanan. Membuka /setting/keamanan mengalihkan ke tab Sesi di /setting/keamanan/sesi.',
        },
        {
          type: 'p',
          text: 'Tidak ada kode menu terpisah untuk Keamanan. Di sidebar dan hub Setting, item “Keamanan” muncul jika Anda punya menu SETTING_USER (atau akun SA). Akses halaman memakai grant yang sama.',
        },
        {
          type: 'p',
          text: 'Deskripsi grup: pengaturan keamanan sesi dan autentikasi. Saat ini hanya ada satu tab: Sesi.',
        },
      ],
    },
    {
      id: 'tab-sesi',
      title: 'Tab Sesi',
      blocks: [
        {
          type: 'p',
          text: 'Tab “Sesi” mengatur waktu idle sesi login untuk seluruh perusahaan.',
        },
        {
          type: 'note',
          text: 'Alert di halaman: Jika tidak ada aktivitas selama waktu yang ditentukan, sesi pengguna akan diakhiri otomatis tanpa peringatan dan dialihkan ke halaman login. Perubahan berlaku pada aktivitas berikutnya untuk sesi yang sedang berjalan.',
        },
      ],
    },
    {
      id: 'field-autokick',
      title: 'Waktu Session Autokick',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Waktu Session Autokick',
              'Wajib diisi, bilangan bulat minimal 1 menit. Satuan: menit (contoh: 15). Default sistem jika belum diubah: 15 menit.',
            ],
          ],
        },
      ],
    },
    {
      id: 'simpan',
      title: 'Simpan',
      blocks: [
        {
          type: 'ol',
          items: [
            'Isi Waktu Session Autokick.',
            'Tekan Simpan — nilai disimpan dan diterapkan pada sesi (untuk sesi yang sedang berjalan: pada aktivitas berikutnya).',
            'Tombol Muat ulang mengambil kembali nilai tersimpan dari server tanpa menyimpan isian lokal.',
          ],
        },
      ],
    },
  ],
}
