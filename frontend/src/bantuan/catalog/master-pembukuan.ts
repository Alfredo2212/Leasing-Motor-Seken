import type { HelpGuide } from '../types'

/** Guide #11 — Master Pembukuan (`/master/pembukuan`). */
export const MASTER_PEMBUKUAN_GUIDE: HelpGuide = {
  id: 'master-pembukuan',
  order: 11,
  title: 'Master Pembukuan',
  route: '/master/pembukuan',
  menuCode: 'MASTER_PEMBUKUAN',
  summary:
    'Chart of Accounts, warna tampilan COA, serta induk COA Inventaris dan BDD.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route grup: /master/pembukuan. Index mengalihkan ke /master/pembukuan/coa. Dibutuhkan menu MASTER_PEMBUKUAN (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi grup: struktur akun buku besar, warna COA, dan mapping induk Inventaris / BDD.',
        },
        {
          type: 'ul',
          items: [
            'Chart of Accounts — /master/pembukuan/coa',
            'Warna COA — /master/pembukuan/warna-coa',
            'Inventaris — /master/pembukuan/inventaris',
            'BDD — /master/pembukuan/bdd',
          ],
        },
      ],
    },
    {
      id: 'tab-coa',
      title: 'Tab Chart of Accounts',
      blocks: [
        {
          type: 'p',
          text: 'Workspace dua panel: daftar pohon di kiri, Detail Akun di kanan. Warna baris mengikuti palet Warna COA (root × level).',
        },
        {
          type: 'p',
          text: 'Tips di bawah daftar: Root (level 1) terkunci. Buat akun berurutan hingga leaf level 5. Nonaktif hanya untuk akun yang belum terpakai; akun nonaktif tidak bisa dipilih di mapping.',
        },
        {
          type: 'ul',
          items: [
            'Level 1–4 = Akun Header; level 5 = Akun Detail (leaf).',
            'Export COA — dropdown: Export Excel (.xlsx) / Export PDF (.pdf).',
            'Tambah Akun — aktif jika ada akun terpilih, level di bawah 5, dan status Aktif. Shortcut Enter di area pohon (bukan di dalam kontrol form) membuka alur yang sama.',
            'Expand Semua / Collapse — bentangkan atau ciutkan node yang punya anak terlihat.',
          ],
        },
      ],
    },
    {
      id: 'coa-filter',
      title: 'Filter & daftar COA',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Cari',
              'Placeholder: Cari kode akun, nama akun, atau kata kunci… Mencocokkan kode, nama, keterangan (tanpa huruf besar/kecil). Ancestor dari hasil tetap ditampilkan.',
            ],
            ['Level', 'Semua Level, atau Level 1–5.'],
            ['Tipe', 'Semua Tipe / Akun Header / Akun Detail.'],
            ['Status', 'Semua Status / Aktif / Nonaktif.'],
          ],
        },
        {
          type: 'p',
          text: 'Kolom tabel: Kode / Nama Akun, Tipe, Level, Status (Aktif / Nonaktif). Klik baris untuk memilih.',
        },
      ],
    },
    {
      id: 'coa-detail',
      title: 'Detail Akun',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Detail Akun. Subteks menampilkan Path (rantai kode). Badge opsional: Terkunci, tipe akun, Terpakai, Amortisasi, Laba / Rugi Tahun Berjalan, Laba / Rugi Tahun Lalu.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            ['Kode Akun', 'Hanya tampilan.'],
            ['Nama Akun', 'Wajib; maks. 128. Dikunci pada root.'],
            ['Tipe Akun', 'Hanya tampilan (Akun Header / Akun Detail).'],
            ['Parent Akun', 'Hanya tampilan; root = — (root).'],
            ['Mata Uang', 'Hanya tampilan: IDR - Rupiah.'],
            ['Level', 'Hanya tampilan.'],
            [
              'Status',
              'Switch Aktif / Nonaktif. Root selalu aktif. Akun Terpakai tidak dapat dinonaktifkan.',
            ],
            ['Keterangan', 'Teks bebas, maks. 255.'],
            [
              'Amortisasi (mewarisi ke semua anak)',
              'Checkbox hanya di level 2–4 (bukan root terkunci / bukan leaf). Leaf menampilkan catatan jika mewarisi dari induk.',
            ],
            [
              'Laba / Rugi Tahun Berjalan',
              'Checkbox hanya di leaf level 5, dan hanya jika flag ini belum dipegang akun lain (atau akun ini yang memegang). Saling meniadakan dengan Tahun Lalu.',
            ],
            [
              'Laba / Rugi Tahun Lalu',
              'Sama seperti di atas untuk flag tahun lalu; saling meniadakan dengan Tahun Berjalan.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Simpan — menyimpan nama, keterangan, flag yang diizinkan, dan status.',
            'Batal — mengembalikan isian ke nilai akun terpilih tanpa reload server.',
            'Hapus — dikonfirmasi “Hapus COA?”. Diblokir jika Terkunci atau Terpakai. Tidak dapat dibatalkan setelah sukses.',
          ],
        },
      ],
    },
    {
      id: 'coa-tambah-anak',
      title: 'Modal Tambah Akun Anak',
      blocks: [
        {
          type: 'ol',
          items: [
            'Pilih induk Header aktif (bukan leaf level 5).',
            'Tekan Tambah Akun — sistem mengusulkan kode anak.',
            'Isi Nama akun (wajib), lalu Tambah.',
          ],
        },
        {
          type: 'p',
          text: 'Peringatan jika belum pilih induk, induk leaf, atau induk nonaktif. Setelah sukses, pohon di-expand di induk dan akun baru dipilih.',
        },
      ],
    },
    {
      id: 'tab-warna-coa',
      title: 'Tab Warna COA',
      blocks: [
        {
          type: 'p',
          text: 'Atur warna tampilan pohon Chart of Accounts per root dan level. Perubahan berlaku untuk semua pengguna setelah disimpan. Warna dipakai di Master COA serta Laporan Neraca dan Laporan Laba Rugi (layar; export PDF/Excel tetap monokrom).',
        },
        {
          type: 'table',
          headers: ['Root', 'Kode'],
          rows: [
            ['ASET', '100000'],
            ['KEWAJIBAN', '200000'],
            ['EKUITAS', '300000'],
            ['PENDAPATAN', '400000'],
            ['BEBAN', '500000'],
          ],
        },
        {
          type: 'p',
          text: 'Kolom level: Level 1–4 dan Level 5 (Leaf). Setiap sel = ColorPicker hex (tanpa alpha).',
        },
        {
          type: 'ul',
          items: [
            'Simpan — menyimpan seluruh matriks root × level.',
            'Reset default — konfirmasi “Kembalikan warna default?” lalu menyimpan default sistem untuk semua pengguna.',
          ],
        },
      ],
    },
    {
      id: 'tab-inventaris',
      title: 'Tab Inventaris',
      blocks: [
        {
          type: 'p',
          text: 'Pilih induk COA L2–L4 untuk Inventaris Berwujud dan Tidak Berwujud. Saat transaksi, pilihan Debet Pair 1 terbatas pada leaf di bawah induk yang sesuai. Mode amortisasi: Amor flat.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau jika keduanya lengkap; kuning jika belum — transaksi jenis yang belum diatur ditolak: COA Belum diatur.',
            'Alert info: COA Berwujud dan Tidak Berwujud tidak boleh overlap (bukan induk/turunan satu sama lain, dan pohon leaf-nya tidak boleh beririsan).',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA Inventaris Berwujud (induk L2–L4)',
              'Select searchable, boleh dikosongkan. Extra: simpan parsial diizinkan; transaksi Berwujud hanya aktif setelah induk ini terisi.',
            ],
            [
              'COA Inventaris Tidak Berwujud (induk L2–L4)',
              'Select searchable. Extra: anak leaf (turunan L5) dipilih saat transaksi Inventaris.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan kedua field (boleh masih kosong sebagian).',
        },
      ],
    },
    {
      id: 'tab-bdd',
      title: 'Tab BDD',
      blocks: [
        {
          type: 'p',
          text: 'Pilih induk COA L2–L4 untuk BDD. Saat transaksi, pilihan Debet Pair 1 terbatas pada leaf di bawah induk ini. Mode amortisasi: Amor flat.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau jika lengkap; kuning jika belum — transaksi BDD ditolak: COA Belum diatur.',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA BDD (induk L2–L4)',
              'Select searchable, boleh dikosongkan. Extra: anak leaf (turunan L5) dipilih saat transaksi BDD.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan induk BDD.',
        },
      ],
    },
  ],
}
