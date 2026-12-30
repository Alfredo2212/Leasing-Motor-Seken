import type { HelpGuide } from '../types'

/** Guide #62 — Master Kredit > Surat PK (`/master/kredit/surat-pk`). */
export const MAPPING_SURAT_PK_GUIDE: HelpGuide = {
  id: 'mapping-surat-pk',
  order: 62,
  title: 'Pengaturan Surat PK',
  route: '/master/kredit/surat-pk',
  menuCode: 'MASTER_KREDIT',
  addonModule: 'SURAT_PK',
  summary:
    'Tentukan sumber data untuk isian Surat PK yang punya beberapa kemungkinan sumber. Pengaturan berlaku untuk semua cabang.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /master/kredit/surat-pk. Dibutuhkan menu MASTER_KREDIT atau akun SA. Buka Master > Master Kredit, lalu pilih tab Surat PK. Tab ini tersedia karena modul add-on Surat PK aktif.',
        },
        {
          type: 'p',
          text: 'Hanya isian yang sumbernya dapat dipilih yang tampil di sini. Isian lain, seperti Nama dan No. KTP, punya sumber tetap. Di bagian atas tertulis siapa yang terakhir mengubah pengaturan dan kapan.',
        },
        {
          type: 'note',
          text: 'Perubahan langsung berlaku untuk semua Surat PK, termasuk yang sudah pernah disimpan atau dicetak. Isian yang sudah diubah staf pada suatu Surat PK tetap dipertahankan.',
        },
      ],
    },
    {
      id: 'mengatur',
      title: 'Mengubah pengaturan',
      blocks: [
        {
          type: 'ol',
          items: [
            'Pilih sumber pada kolom Sumber data.',
            'Bila memilih Konstanta teks, isi teks tetap yang dipakai di semua Surat PK (maks. 200 karakter).',
            'Tekan Simpan, atau Batal untuk membuang perubahan.',
          ],
        },
        {
          type: 'ul',
          items: [
            'Isi manual membuat isian kosong dan diisi staf pada setiap Surat PK.',
            'Kembalikan ke bawaan mengembalikan satu baris ke pengaturan awal dari paket add-on. Tekan Simpan setelahnya.',
            'Baris yang memakai pengaturan bawaan ikut berubah bila paket add-on diperbarui. Baris yang Anda ubah tetap dipertahankan.',
            'Bila pengguna lain lebih dulu menyimpan, tekan Muat ulang lalu ulangi perubahan.',
          ],
        },
      ],
    },
    {
      id: 'pilihan',
      title: 'Pilihan sumber data',
      blocks: [
        {
          type: 'p',
          text: 'Setiap baris juga menyediakan pilihan Isi manual.',
        },
        {
          type: 'table',
          headers: ['Isian', 'Pilihan otomatis', 'Catatan'],
          rows: [
            ['ID_COS', 'No. referensi kredit, No. kontrak, No. rekening kredit, CIF', 'No. kontrak dan no. rekening kredit baru terisi setelah dropping disetujui.'],
            ['Bertempat', 'Konstanta teks, Nama cabang', 'Sebelum dropping, Nama cabang memakai cabang pembuat kredit.'],
            ['Hari dan tanggal', 'Tanggal sistem', 'Mengikuti isian Tanggal pada Surat PK.'],
            ['Tanggal jatuh tempo', 'Tanggal Mulai / JT Pertama', 'Mengisi hari, bulan, dan tahun sekaligus.'],
            ['No. Telp & HP', 'HP; Telepon rumah; HP, jika kosong telepon rumah', 'Dari data Nasabah.'],
            ['Alamat Sekarang', 'Rumus salin Alamat KTP, Alamat domisili jika beda', 'Bila domisili sama dengan KTP, rumus salin Alamat KTP dipertahankan.'],
            ['Pekerjaan / Usaha', 'Status pekerjaan, Bidang usaha, Status pekerjaan + bidang usaha', 'Contoh gabungan: Wirausaha - Perdagangan.'],
            ['Jumlah Penghasilan', 'Total penghasilan, Penghasilan pokok', 'Dari data Nasabah.'],
            ['Nama BPKB', 'Atas nama BPKB, Pemilik BPKB', 'Dari agunan yang dipakai.'],
            ['Administrasi, Pokok, Bunga, Uang sewa / bulan', 'Tidak ada', 'Selalu diisi staf pada layar Surat PK.'],
            ['Adm', 'Nama user pengunduh, Nama user penyimpan', 'Nama user penyimpan kosong sebelum Surat PK disimpan.'],
          ],
        },
      ],
    },
  ],
}
