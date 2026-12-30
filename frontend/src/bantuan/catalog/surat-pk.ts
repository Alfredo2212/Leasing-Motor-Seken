import type { HelpGuide } from '../types'

/** Guide #61 — Surat PK (`/pengajuan/surat-pk`). Hanya tampil saat modul add-on aktif. */
export const SURAT_PK_GUIDE: HelpGuide = {
  id: 'surat-pk',
  order: 61,
  title: 'Surat PK',
  route: '/pengajuan/surat-pk',
  menuCode: 'PENGAJUAN_SURAT_PK',
  addonModule: 'SURAT_PK',
  summary:
    'Siapkan surat perjanjian kredit dari data kredit yang sudah ada: periksa kelengkapan, lengkapi atau ubah isian, simpan, lalu unduh file Excel untuk dicetak.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pengajuan/surat-pk. Dibutuhkan menu PENGAJUAN_SURAT_PK (Pengajuan Kredit / Surat PK) atau akun SA. Menu ini tersedia karena modul add-on Surat PK aktif di instalasi Anda.',
        },
        {
          type: 'p',
          text: 'Surat PK mengambil data dari Nasabah, Kredit, dan Agunan, lalu menuliskannya ke sheet Inputan pada template Excel. Sheet surat lainnya membaca isian dari sheet Inputan.',
        },
        {
          type: 'note',
          text: 'Perubahan di Surat PK hanya berlaku untuk surat kredit itu. Data Nasabah, Kredit, dan Agunan tidak ikut berubah.',
        },
      ],
    },
    {
      id: 'akses',
      title: 'Hak akses',
      blocks: [
        {
          type: 'ul',
          items: [
            'Anda dapat melihat dan mengunduh Surat PK untuk kredit dalam cakupan cabang Anda, sama seperti di menu Kredit.',
            'Mengubah dan menyimpan hanya bisa untuk kredit dari cabang home Anda. Surat PK kredit cabang lain tampil baca-saja. Akun SA dikecualikan.',
            'Menu Nasabah, Kredit, atau Agunan tidak diperlukan untuk memakai Surat PK.',
          ],
        },
      ],
    },
    {
      id: 'alur',
      title: 'Langkah pemakaian',
      blocks: [
        {
          type: 'ol',
          items: [
            'Buka Pengajuan Kredit > Surat PK.',
            'Cari kredit dengan no. referensi, CIF, nama, atau no. kontrak, lalu tekan Pilih atau dobel-klik barisnya.',
            'Bila kredit memiliki lebih dari satu agunan lengkap, pilih satu agunan di bagian DATA KENDARAAN.',
            'Periksa Kelengkapan data, lalu isi atau ubah isian yang perlu.',
            'Tekan Simpan.',
            'Tekan Unduh Excel, buka file di Microsoft Excel desktop, periksa isinya, lalu cetak.',
          ],
        },
        {
          type: 'p',
          text: 'Yang dapat dipilih adalah kredit berstatus Draft, Menunggu otorisasi, atau Aktif dengan data nasabah lengkap. Surat PK tetap dapat diubah setelah kredit Aktif. Siapa yang terakhir menyimpan dan kapan tercatat di bagian atas halaman.',
        },
      ],
    },
    {
      id: 'kelengkapan',
      title: 'Kelengkapan data',
      blocks: [
        {
          type: 'p',
          text: 'Isian dikelompokkan menjadi Header, DATA PENYEWA, DATA KENDARAAN, dan DATA PENDUKUNG LAINNYA. Klik nama bagian di ringkasan Kelengkapan data untuk melompat ke bagian itu. Di bawah setiap isian tertulis sumber datanya, dan petunjuk pengisian bila masih kosong.',
        },
        {
          type: 'table',
          headers: ['Status', 'Arti'],
          rows: [
            ['Terisi (hijau)', 'Isian sudah ada nilainya.'],
            ['Kosong (kuning)', 'Isian belum ada nilainya.'],
            ['Diubah (biru)', 'Nilai otomatis diganti oleh staf. Nilai aslinya tetap ditampilkan.'],
            ['Rumus (abu-abu)', 'Nilai dihitung otomatis, misalnya Total Harga Sewa Beli.'],
            ['Opsional (abu-abu)', 'Boleh dikosongkan dan tidak dihitung dalam kelengkapan.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Data istri/suami dihitung hanya bila nasabah tercatat Kawin. Data penjamin selalu opsional.',
            'Tanda "-" dari data sumber dianggap kosong. Bila suatu isian memang tidak berlaku, ketik "-" agar dianggap terisi.',
            'Angka 0 dianggap terisi.',
          ],
        },
      ],
    },
    {
      id: 'mengisi',
      title: 'Mengisi dan mengubah',
      blocks: [
        {
          type: 'ul',
          items: [
            'Ketik langsung pada isian. Perubahan baru tersimpan setelah Anda menekan Simpan.',
            'Kembalikan mengembalikan isian otomatis ke nilai terkini dari data sumber. Kosongkan menghapus isian manual.',
            'Isian otomatis boleh sengaja dikosongkan, kecuali Tanggal yang wajib diisi.',
            'Tanggal mengikuti tanggal sistem. Bila Tanggal diubah, Hari dan tanggal yang diisi otomatis ikut berubah.',
            'Hari jatuh tempo diisi 1 sampai 31. Tulis Bulan jatuh tempo dengan nama bulan, misalnya Juni, dan Tahun jatuh tempo dengan empat angka.',
            'Pokok Piutang Sewa Beli, Bunga Piutang Sewa Beli, Administrasi, dan Uang sewa / bulan diisi manual.',
            'Muat ulang membaca ulang data sumber dan mempertahankan perubahan yang belum disimpan.',
          ],
        },
        {
          type: 'note',
          text: 'Total Harga Sewa Beli = OTR - Uang muka + Administrasi + Bunga. Pokok Piutang Sewa Beli tidak masuk rumus ini. Bila Bunga atau Administrasi masih kosong, total tetap dihitung tetapi belum lengkap.',
        },
        {
          type: 'p',
          text: 'Simpan sebelum berpindah lewat menu samping, karena perubahan yang belum disimpan akan hilang.',
        },
      ],
    },
    {
      id: 'agunan',
      title: 'Agunan',
      blocks: [
        {
          type: 'table',
          headers: ['Jumlah agunan lengkap', 'Data kendaraan'],
          rows: [
            ['0', 'Kosong dan dapat diisi manual. Isian ini tidak dipakai lagi setelah agunan ditambahkan.'],
            ['1', 'Terisi otomatis dari agunan itu.'],
            ['2 atau lebih', 'Pilih satu agunan. Sebelum dipilih, data kendaraan kosong dan terkunci.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Satu unduhan memuat satu kendaraan. Untuk kendaraan lain, ganti agunan, simpan, lalu unduh lagi.',
            'Pilihan agunan tersimpan saat Simpan dan dipertahankan bila agunan bertambah.',
            'Isian kendaraan disimpan per agunan. Harga, uang muka, jangka waktu, dan angka sewa beli berlaku per kredit.',
            'Bila agunan terpilih dipindahkan ke kredit lain, pilihan dikosongkan dan Anda diberi tahu. Bila tersisa satu agunan, agunan itu dipakai otomatis.',
          ],
        },
      ],
    },
    {
      id: 'salin',
      title: 'Salin dari Surat PK sebelumnya',
      blocks: [
        {
          type: 'p',
          text: 'Tombol Salin dari Surat PK sebelumnya muncul di bagian DATA PENYEWA bila nasabah yang sama punya Surat PK tersimpan pada kredit lain dalam cakupan cabang Anda, termasuk kredit yang sudah lunas. Yang disalin hanya data pasangan dan jumlah tanggungan yang terisi, dari Surat PK yang terakhir disimpan.',
        },
        {
          type: 'p',
          text: 'Hasil salinan hanya mengisi form. Periksa isinya, lalu tekan Simpan.',
        },
      ],
    },
    {
      id: 'perubahan-data',
      title: 'Bila data sumber berubah',
      blocks: [
        {
          type: 'ul',
          items: [
            'Isian yang tidak diubah selalu mengikuti data terbaru dan pengaturan Master Kredit terbaru, termasuk saat dicetak ulang.',
            'Isian yang sudah diubah tetap memakai nilai yang Anda simpan. Bila nilai aslinya berganti, muncul penanda Nilai asli berubah sejak disimpan.',
            'Bila nasabah pada draft kredit diganti, seluruh isian DATA PENYEWA yang tersimpan dihapus, termasuk data pasangan dan tanggungan.',
            'Bila pengguna lain lebih dulu menyimpan Surat PK yang sama, simpanan Anda ditolak. Muat ulang lalu ulangi perubahan.',
            'Menghapus draft kredit ikut menghapus data Surat PK dan riwayat unduhannya.',
          ],
        },
      ],
    },
    {
      id: 'unduh',
      title: 'Unduh dan cetak',
      blocks: [
        {
          type: 'ul',
          items: [
            'File Excel memakai data yang sudah disimpan. Bila ada perubahan, pilih Simpan & Unduh.',
            'Bila masih ada data kosong, daftarnya ditampilkan. Tekan Tetap Unduh bila ingin melanjutkan.',
            'Di Excel, teks dan tanggal yang kosong ditulis "-", sedangkan angka yang kosong dibiarkan kosong.',
            'File berisi semua sheet template. Namanya Surat-PK-{nama nasabah}-{no. referensi}.xlsx.',
            'Isian tambahan di sheet lain diketik langsung di Excel. Perubahan di Excel tidak tersimpan di aplikasi.',
            'Riwayat unduhan di bagian bawah halaman mencatat siapa yang mengunduh dan kapan, hingga 20 unduhan terakhir.',
          ],
        },
        {
          type: 'note',
          text: 'Selalu periksa isi setiap sheet sebelum dicetak dan ditandatangani.',
        },
      ],
    },
  ],
}
