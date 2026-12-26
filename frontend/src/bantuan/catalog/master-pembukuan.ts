import type { HelpGuide } from '../types'

/** Guide #11 — Master Pembukuan (`/master/pembukuan`). */
export const MASTER_PEMBUKUAN_GUIDE: HelpGuide = {
  id: 'master-pembukuan',
  order: 11,
  title: 'Master Pembukuan',
  route: '/master/pembukuan',
  menuCode: 'MASTER_PEMBUKUAN',
  summary:
    'Chart of Accounts (termasuk RAK), warna COA, mapping Inventaris/BDD/Persediaan.',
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
          text: 'Deskripsi grup: struktur akun buku besar (satu pohon + tag cabang di jurnal), warna COA, dan mapping induk Inventaris / BDD / Persediaan.',
        },
        {
          type: 'ul',
          items: [
            'Chart of Accounts — /master/pembukuan/coa',
            'Warna COA — /master/pembukuan/warna-coa',
            'Inventaris — /master/pembukuan/inventaris',
            'BDD — /master/pembukuan/bdd',
            'Persediaan — /master/pembukuan/persediaan',
          ],
        },
        {
          type: 'note',
          text: 'Path lama /master/coa dialihkan ke /master/pembukuan/coa. Factory wipe tidak menghapus COA / flag RAK.',
        },
      ],
    },
    {
      id: 'coa-rak',
      title: 'RAK di Chart of Accounts',
      blocks: [
        {
          type: 'p',
          text: 'Leaf RAK = akun detail (level 5) dengan flag RAK + binding `kode_cabang`. Per cabang wajib tepat satu RAK aktiva (kode 1xxxxx) dan satu RAK passiva (2xxxxx) agar Gate RAK / EOD lolos.',
        },
        {
          type: 'ul',
          items: [
            'RAK dipakai sistem saat jurnal lintas cabang (auto sisip), bukan dipilih operator di setiap transaksi biasa.',
            'Lintas cabang memakai RAK cabang lawan: Debet selalu RAK aktiva (1xxxxx), Kredit selalu RAK passiva (2xxxxx). Cabang tidak menjurnal RAK miliknya sendiri.',
            'Gate: RAK belum lengkap → transaksi/EOD yang butuh posting ditolak (pesan Bahasa Indonesia).',
            'Neraca satu cabang menyembunyikan RAK milik cabang itu. Neraca konsolidasi mengeliminasi RAK antar cabang.',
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
          text: 'Workspace dua panel: pohon akun di kiri, Detail Akun di kanan. Warna teks/ikon baris mengikuti palet tab Warna COA (digit pertama kode → root × level akun).',
        },
        {
          type: 'p',
          text: 'Tips di bawah daftar: Root (level 1) terkunci. Buat akun berurutan hingga leaf level 5. Nonaktif hanya untuk akun yang belum terpakai; akun nonaktif tidak bisa dipilih di mapping.',
        },
        {
          type: 'table',
          headers: ['Aturan struktur', 'Keterangan'],
          rows: [
            ['Level 1', 'Root (ASET/KEWAJIBAN/EKUITAS/PENDAPATAN/BEBAN). Terkunci: tidak dihapus, nama tidak diubah, selalu Aktif.'],
            ['Level 2–4', 'Akun Header. Boleh punya anak. Boleh set flag Amortisasi (mewarisi ke semua anak).'],
            ['Level 5', 'Akun Detail (leaf). Tidak boleh punya anak. Dipilih di mapping transaksi / produk.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Export COA — dropdown: Export Excel (.xlsx) / Export PDF (.pdf).',
            'Tambah Akun — aktif jika ada akun terpilih, level 1–4, dan status Aktif. Shortcut Enter di area pohon (bukan di dalam input/tombol) membuka alur yang sama.',
            'Expand Semua / Collapse — bentangkan atau ciutkan semua node yang punya anak terlihat filter.',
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
          headers: ['Kontrol', 'Opsi / perilaku'],
          rows: [
            [
              'Cari',
              'Placeholder: Cari kode akun, nama akun, atau kata kunci… Mencocokkan kode + nama + keterangan (abaikan huruf besar/kecil). Ancestor dari hasil tetap ditampilkan agar pohon utuh.',
            ],
            [
              'Level',
              'Dropdown: Semua Level, Level 1, Level 2, Level 3, Level 4, Level 5.',
            ],
            [
              'Tipe',
              'Dropdown: Semua Tipe, Akun Header (level < 5), Akun Detail (level ≥ 5).',
            ],
            [
              'Status',
              'Dropdown: Semua Status, Aktif, Nonaktif.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Kolom tabel: Kode / Nama Akun (dengan ikon folder/file + expand), Tipe (tag Akun Header / Akun Detail), Level, Status (Aktif / Nonaktif + titik warna). Klik baris memilih akun. Kosong filter: “Tidak ada akun yang cocok dengan filter.” Saat load: “Memuat…”.',
        },
      ],
    },
    {
      id: 'coa-detail',
      title: 'Detail Akun — field',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Detail Akun. Subteks Path: rantai kode induk→anak (atau “Pilih akun di daftar untuk melihat detail”). Kosong: “Belum ada akun dipilih.”',
        },
        {
          type: 'p',
          text: 'Badge opsional di atas form: Terkunci, Akun Header/Detail, Terpakai, Amortisasi, Laba / Rugi Tahun Berjalan, Laba / Rugi Tahun Lalu, RAK, Khasanah.',
        },
        {
          type: 'table',
          headers: ['Field', 'Bisa diubah?', 'Keterangan'],
          rows: [
            ['Kode Akun', 'Tidak', 'Di-generate sistem saat tambah anak; tidak diedit.'],
            ['Nama Akun', 'Ya (kecuali root)', 'Wajib. Maks. 128. Root: disabled.'],
            ['Tipe Akun', 'Tidak', 'Akun Header atau Akun Detail menurut level.'],
            ['Parent Akun', 'Tidak', '“kode — nama” induk, atau “— (root)”.'],
            ['Mata Uang', 'Tidak', 'Selalu “IDR - Rupiah”.'],
            ['Level', 'Tidak', '1–5.'],
            [
              'Status',
              'Ya (syarat)',
              'Switch Aktif / Nonaktif. Root selalu aktif. Jika Terpakai: switch dikunci + hint “Akun terpakai tidak dapat dinonaktifkan.”',
            ],
            ['Keterangan', 'Ya', 'TextArea, maks. 255.'],
            [
              'Amortisasi (mewarisi ke semua anak)',
              'Ya di L2–L4',
              'Checkbox hanya level 2–4. Leaf menampilkan catatan jika mewarisi flag dari induk (tidak diedit di leaf).',
            ],
            [
              'Laba / Rugi Tahun Berjalan',
              'Ya di leaf (eksklusif)',
              'Hanya level 5. Muncul jika akun ini yang memegang flag, atau belum ada leaf lain yang memegang. Centang meniadakan Tahun Lalu.',
            ],
            [
              'Laba / Rugi Tahun Lalu',
              'Ya di leaf (eksklusif)',
              'Sama; centang meniadakan Tahun Berjalan. Hanya satu leaf global per flag.',
            ],
            [
              'Allow Negative Saldo',
              'Ya di leaf',
              'Jika dicentang, transaksi pada akun ini tetap bisa diposting menjadi jurnal meski saldo 0 atau tidak cukup. Tombol posting tidak dinonaktifkan oleh peringatan saldo tidak cukup.',
            ],
            [
              'Khasanah',
              'Ya di leaf (eksklusif)',
              'Hanya level 5. Tepat satu leaf untuk semua cabang (seed: 111101 KAS KHASANAH). Tidak boleh bersamaan dengan RAK atau Laba / Rugi. Setelah akun dijurnal, centang terkunci.',
            ],
          ],
        },
      ],
    },
    {
      id: 'coa-aksi',
      title: 'Detail Akun — aksi',
      blocks: [
        {
          type: 'ul',
          items: [
            'Simpan — menyimpan nama, keterangan, amortisasi (jika boleh), flag laba/rugi, RAK, dan Khasanah (jika leaf), status (jika boleh).',
            'Batal — mengembalikan isian ke nilai akun terpilih tanpa reload server.',
            'Hapus — konfirmasi “Hapus COA?” + nama akun; okText Hapus (danger). Diblokir jika Terkunci (“Root COA terkunci dan tidak dapat dihapus.”) atau Terpakai (“COA sudah pernah dipakai, tidak dapat dihapus”). Tidak dapat dibatalkan setelah sukses.',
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
            'Pilih induk Header aktif (bukan leaf, bukan nonaktif).',
            'Tekan Tambah Akun — sistem meminta kode usulan anak.',
            'Modal menampilkan Induk, Kode usulan (tidak diedit), Nama akun (wajib, maks. 128, placeholder “Masukkan nama akun anak”).',
            'Tombol Tambah / Batal. Enter di field nama juga submit.',
          ],
        },
        {
          type: 'ul',
          items: [
            'Peringatan: “Pilih akun induk terlebih dahulu.” / “Leaf (level 5) tidak dapat memiliki anak.” / “Tidak dapat menambah anak di bawah COA yang nonaktif.” / “Nama akun wajib diisi.”',
            'Setelah sukses: pohon di-expand di induk, akun baru dipilih otomatis.',
          ],
        },
      ],
    },
    {
      id: 'tab-warna-coa',
      title: 'Tab Warna COA',
      blocks: [
        {
          type: 'p',
          text: 'Teks halaman: Atur warna tampilan pohon Chart of Accounts per root dan level. Perubahan berlaku untuk semua pengguna setelah disimpan. Warna dipakai di Master COA serta Laporan Neraca dan Laporan Laba Rugi (layar; export PDF/Excel tetap monokrom).',
        },
        {
          type: 'table',
          headers: ['Root (label)', 'Kode root'],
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
          text: 'Kolom: Root | Level 1 | Level 2 | Level 3 | Level 4 | Level 5 (Leaf). Setiap sel = ColorPicker hex (tanpa alpha), menampilkan teks hex. Matriks 5 root × 5 level = 25 warna.',
        },
        {
          type: 'ul',
          items: [
            'Simpan — menyimpan seluruh matriks.',
            'Reset default — konfirmasi “Kembalikan warna default?” dengan isi: Semua warna root × level akan dikembalikan ke default sistem dan langsung disimpan untuk semua pengguna. okText: Ya, reset.',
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
          text: 'Teks: Pilih induk COA L2–L4 untuk Inventaris Berwujud dan Tidak Berwujud. Saat transaksi, pilihan Debet Pair 1 terbatas pada leaf di bawah induk yang sesuai. Mode amortisasi: Amor flat.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau: COA Inventaris lengkap — Berwujud dan Tidak Berwujud sudah diatur.',
            'Alert kuning: COA Inventaris belum lengkap — isi induk per jenis. Transaksi jenis yang belum diatur akan ditolak: COA Belum diatur.',
            'Alert info: COA Berwujud dan Tidak Berwujud tidak boleh overlap (bukan induk/turunan satu sama lain, dan pohon leaf-nya tidak boleh beririsan). Pesan server jika overlap: “COA Inventaris Berwujud dan Tidak Berwujud tidak boleh overlap.”',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA Inventaris Berwujud (induk L2–L4)',
              'Select searchable induk L2–L4, format “kode — nama (Llevel)”. Placeholder: Pilih induk L2–L4. allowClear. Extra: Simpan parsial diizinkan; transaksi Berwujud hanya aktif setelah induk ini terisi.',
            ],
            [
              'COA Inventaris Tidak Berwujud (induk L2–L4)',
              'Sama. Extra: Anak leaf (turunan L5) dipilih saat transaksi Inventaris.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan kedua field. Status “lengkap” hanya jika keduanya terisi dan tidak overlap.',
        },
      ],
    },
    {
      id: 'tab-bdd',
      title: 'Tab BDD',
      blocks: [
        {
          type: 'p',
          text: 'Teks: Pilih induk COA L2–L4 untuk BDD. Saat transaksi, pilihan Debet Pair 1 terbatas pada leaf di bawah induk ini. Mode amortisasi: Amor flat.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau: COA BDD lengkap — transaksi BDD memakai leaf di bawah induk yang dipilih.',
            'Alert kuning: COA BDD belum diatur — transaksi BDD akan ditolak: COA Belum diatur.',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA BDD (induk L2–L4)',
              'Select searchable induk L2–L4. Placeholder: Pilih induk L2–L4. allowClear. Extra: Anak leaf (turunan L5) dipilih saat transaksi BDD.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan. Status lengkap = induk terisi.',
        },
      ],
    },
    {
      id: 'tab-persediaan',
      title: 'Tab Persediaan (master mapping)',
      blocks: [
        {
          type: 'p',
          text: 'Route: /master/pembukuan/persediaan. Atur induk COA untuk Persediaan Kendaraan / Lainnya. Transaksi create di Pembukuan → Persediaan memilih leaf di bawah induk; pengkinian harga memakai COA yang sama tanpa pilih ulang.',
        },
        {
          type: 'ul',
          items: [
            'Hak otor edit/convert: OTOR_PERSEDIAAN.',
            'Laporan: /pelaporan/persediaan; Master Laporan TERBATAS kunci PERSEDIAAN.',
            'Guide transaksi: lihat Panduan Persediaan di katalog (menu PEMBUKUAN_PERSEDIAAN).',
          ],
        },
      ],
    },
  ],
}
