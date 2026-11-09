import type { HelpGuide } from '../types'

/** Guide #8 — Penomoran (`/setting/penomoran`). */
export const PENOMORAN_GUIDE: HelpGuide = {
  id: 'penomoran',
  order: 8,
  title: 'Penomoran',
  route: '/setting/penomoran',
  menuCode: 'SETTING_PENOMORAN',
  summary:
    'Atur kode tengah nomor kontrak dan prefix rekening kredit sebelum nomor dipakai.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /setting/penomoran. Dibutuhkan menu SETTING_PENOMORAN (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi halaman: atur kode tengah nomor kontrak dan prefix rekening kredit. Sequence digenerate sistem saat Setuju (aktivasi/dropping).',
        },
      ],
    },
    {
      id: 'field-kontrak',
      title: 'Kode tengah nomor kontrak',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Kode tengah nomor kontrak',
              'Wajib diisi, maksimal 32 karakter. Contoh pola nomor: 0001/{KODE}/tahun.',
            ],
            [
              'Preview nomor kontrak',
              'Tampilan contoh 0001/{kode}/{tahun berjalan}. Mengikuti isian form secara langsung; hanya preview, tidak menyimpan nomor.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Setelah ada nomor kontrak yang pernah terbit, field dikunci dan tidak dapat diubah.',
            'Pesan kunci: “Tidak dapat diubah karena sudah ada nomor kontrak yang terpakai.”',
          ],
        },
      ],
    },
    {
      id: 'field-rekening',
      title: 'Prefix rekening kredit',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Prefix rekening kredit',
              'Wajib diisi, maksimal 32 karakter, hanya digit 0–9. Contoh pola: {PREFIX}00001.',
            ],
            [
              'Preview rekening kredit',
              'Tampilan contoh {prefix}00001. Mengikuti isian form secara langsung; hanya preview.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Setelah ada rekening kredit yang pernah terbit, field dikunci dan tidak dapat diubah.',
            'Pesan kunci: “Tidak dapat diubah karena sudah ada rekening kredit yang terpakai.”',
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
            'Isi kode tengah dan/atau prefix (jika belum terkunci).',
            'Tekan Simpan — nilai tersimpan untuk nomor berikutnya yang digenerate sistem.',
            'Tombol Muat ulang mengambil kembali pengaturan dari server.',
          ],
        },
        {
          type: 'p',
          text: 'Jika field terkunci, mengubahnya lewat API juga ditolak dengan pesan yang sama.',
        },
      ],
    },
  ],
}
