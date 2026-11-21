import type { HelpGuide } from '../types'

/** Guide #8 — Penomoran (`/setting/penomoran`). */
export const PENOMORAN_GUIDE: HelpGuide = {
  id: 'penomoran',
  order: 8,
  title: 'Penomoran',
  route: '/setting/penomoran',
  menuCode: 'SETTING_PENOMORAN',
  summary:
    'Atur kode tengah nomor kontrak dan prefix rekening kredit sebelum nomor dipakai. Kode cabang otomatis.',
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
          text: 'Deskripsi halaman: atur kode tengah nomor kontrak dan prefix rekening kredit. Kode cabang bukan diatur di sini — terbit otomatis dari home pengaju saat Setuju Dropping. Sequence digenerate sistem saat Setuju.',
        },
        {
          type: 'note',
          text: 'Pola multi-cabang: kontrak `…/{KODE}/{KODE_CABANG}/{tahun}`; rekening `{KODE_CABANG}{PREFIX}{seq}`. Setelah factory wipe, flag “pernah terbit” di-reset agar kode/prefix bisa diubah lagi sebelum nomor baru terbit.',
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
              'Wajib diisi, maksimal 32 karakter. Pola nomor: 0001/{KODE}/{KODE_CABANG}/tahun.',
            ],
            [
              'Preview nomor kontrak',
              'Contoh 0001/{kode}/001/{tahun berjalan}. Slot {KODE_CABANG} selalu tampil (contoh pusat 001). Hanya preview.',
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
              'Opsional, maksimal 32 karakter, hanya digit 0–9 atau kosong. Pola: {KODE_CABANG}{PREFIX}{YYYYY}.',
            ],
            [
              'Preview rekening kredit',
              'Contoh 001{prefix}00001. Slot {KODE_CABANG} selalu tampil. Hanya preview.',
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
            'Isi kode tengah dan/atau prefix (jika belum terkunci). Prefix boleh dikosongkan.',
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
