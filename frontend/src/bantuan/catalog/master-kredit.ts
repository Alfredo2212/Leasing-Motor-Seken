import type { HelpGuide } from '../types'

/** Guide #13 — Master Kredit (`/master/kredit`). */
export const MASTER_KREDIT_GUIDE: HelpGuide = {
  id: 'master-kredit',
  order: 13,
  title: 'Master Kredit',
  route: '/master/kredit',
  menuCode: 'MASTER_KREDIT',
  summary:
    'Produk kredit, auto debet, JTO, kolektibilitas/PPKA, pelunasan dipercepat, jenis biaya, dan peringatan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route grup: /master/kredit. Index mengalihkan ke /master/kredit/produk. Dibutuhkan menu MASTER_KREDIT (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi grup: produk, parameter kredit, dan mapping biaya. Breadcrumb: Dashboard → Master → Master Kredit.',
        },
        {
          type: 'ul',
          items: [
            'Produk — /master/kredit/produk',
            'Auto Debet — /master/kredit/auto-debet',
            'Jadwal Kredit — /master/kredit/jadwal-kredit',
            'Kolektibilitas — /master/kredit/kolektibilitas',
            'Pelunasan Dipercepat — /master/kredit/pelunasan',
            'Biaya Kredit — /master/kredit/biaya',
            'Peringatan Kredit — /master/kredit/peringatan-kredit',
          ],
        },
        {
          type: 'note',
          text: 'Pindah tab tidak menyimpan otomatis. Setiap tab punya tombol Simpan sendiri (atau Simpan di modal).',
        },
      ],
    },
    {
      id: 'tab-produk',
      title: 'Tab Produk',
      blocks: [
        {
          type: 'p',
          text: 'Alert info di halaman: COA pokok = arah drop (Dr aset / Cr titipan). Bayar & pelunasan memakai reverse. Bunga & denda = arah pembayaran. Penalty di menu Pelunasan Dipercepat.',
        },
        {
          type: 'p',
          text: 'Artinya: pasangan Debet/Kredit pokok diisi untuk jurnal saat dropping. Saat bayar angsuran atau pelunasan pokok, sistem membalik sisi Debet/Kredit itu. Bunga dan denda memakai arah pembayaran (bukan reverse dari drop). Mapping penalty hanya di tab Pelunasan Dipercepat.',
        },
        {
          type: 'p',
          text: 'Tombol Tambah Produk membuka modal. Tabel daftar: Kode, Nama, Biaya (jumlah baris biaya), COA (Lengkap jika pokok+bunga+denda masing-masing punya Debet & Kredit; selain itu Belum lengkap), Pelunasan (Siap / Belum), Aktif (Ya / Tidak), Aksi Edit. Pagination 10 baris per halaman. Tidak ada hapus produk di UI.',
        },
      ],
    },
    {
      id: 'produk-form',
      title: 'Form Tambah / Edit Produk',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            ['Kode', 'Wajib. Maksimal 32 karakter. Harus unik (server menolak kode yang sudah dipakai).'],
            ['Nama', 'Wajib. Maksimal 128 karakter.'],
            ['Keterangan', 'Opsional. TextArea, maksimal 255.'],
            [
              'Suku bunga flat default',
              'Opsional. InputNumber ≥ 0, step 0,01, addon % p.a. Tooltip: % per tahun (p.a.). Extra: boleh di-override saat drop kredit. Disimpan null jika dikosongkan.',
            ],
            [
              'Aktif',
              'Switch Aktif / Nonaktif. Default Aktif saat tambah. Produk nonaktif tidak dipakai untuk kredit baru (histori lama tetap).',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Blok COA (semua Select leaf searchable, format “kode — nama”, boleh dikosongkan di form). Leaf Khasanah (Kas Kasanah) tidak muncul dan ditolak server:',
        },
        {
          type: 'table',
          headers: ['Blok', 'Field', 'Keterangan'],
          rows: [
            [
              'COA Pokok (arah drop)',
              'Debet / Kredit',
              'Arah jurnal dropping. Lengkap hanya jika keduanya terisi. Bayar/pelunasan pokok memakai reverse.',
            ],
            [
              'COA Bunga (arah pembayaran)',
              'Debet / Kredit',
              'Arah jurnal pembayaran bunga. Lengkap jika keduanya terisi.',
            ],
            [
              'COA Denda (arah pembayaran)',
              'Debet / Kredit',
              'Arah jurnal pembayaran denda. Lengkap jika keduanya terisi.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Bagian Biaya kredit (subset katalog global): daftar dinamis. Per baris wajib pilih Jenis biaya + Nominal default (≥ 0). Tombol Tambah biaya menambah baris; Hapus menghapus baris. Opsi jenis = katalog Biaya Kredit yang aktif. Saat Edit, jenis yang sudah terikat tapi sudah nonaktif tetap muncul dengan sufiks “ (nonaktif)”. Jenis tidak boleh duplikat pada satu produk (validasi server).',
        },
        {
          type: 'ul',
          items: [
            'Tombol modal: Simpan / Batal (destroyOnClose — tutup tanpa simpan membuang isian).',
            'Jika validasi form gagal: “Lengkapi field yang wajib diisi.”',
            'Kolom Pelunasan “Siap” = mode bunga + mode penalty + penalty % + COA penalty Debet & Kredit + COA pokok/bunga/denda produk sudah lengkap (lihat tab Pelunasan Dipercepat).',
          ],
        },
      ],
    },
    {
      id: 'tab-auto-debet',
      title: 'Tab Auto Debet',
      blocks: [
        {
          type: 'p',
          text: 'Mengatur parameter denda harian yang di-snapshot ke kontrak saat kredit disetujui. Perubahan setelah itu tidak mengubah kontrak yang sudah disetujui. Pesan sukses server: pengaturan berlaku untuk kredit yang disetujui setelah ini.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              '% Thresh denda (per hari)',
              'Wajib. InputNumber ≥ 0, step 0,1. Persentase harian terhadap dasar denda (lihat Mode denda). Rumus: dasar × thresh% (dibulatkan), dikali jumlah hari yang di-accrue.',
            ],
            ['Mode denda', 'Wajib. Dropdown tiga opsi di bawah.'],
          ],
        },
        {
          type: 'p',
          text: 'Catatan di halaman: Urutan pemotongan P/B/D diatur di Pengaturan Kolektibilitas (bukan di tab ini). Tombol Simpan.',
        },
      ],
    },
    {
      id: 'auto-debet-mode',
      title: 'Opsi Mode denda (Auto Debet)',
      blocks: [
        {
          type: 'table',
          headers: ['Label di dropdown', 'Arti operasional'],
          rows: [
            [
              'Denda tergantung sisa pokok + bunga',
              'Dasar denda = sisa pokok + sisa bunga angsuran. Generate denda berhenti jika sisa pokok + sisa bunga sudah 0.',
            ],
            [
              'Denda full sampai pokok/bunga 0',
              'Dasar denda = pokok jadwal + bunga jadwal (full, bukan sisa). Generate berhenti jika salah satu dari sisa pokok atau sisa bunga sudah 0.',
            ],
            [
              'Denda full sampai pokok & bunga 0',
              'Dasar denda = pokok jadwal + bunga jadwal (full). Generate berhenti hanya jika sisa pokok dan sisa bunga keduanya sudah 0.',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Accrue denda dijalankan pada EOD untuk angsuran yang jatuh tempo / tunggak; jumlah hari yang di-accrue juga dipengaruhi Mode JTO di tab Jadwal Kredit dan hari libur di Master Operasional.',
        },
      ],
    },
    {
      id: 'tab-jadwal-kredit',
      title: 'Tab Jadwal Kredit',
      blocks: [
        {
          type: 'p',
          text: 'Field tunggal Mode JTO (wajib). Mengatur bagaimana hari libur memengaruhi hitungan hari tunggak dan accrue denda pada EOD.',
        },
        {
          type: 'table',
          headers: ['Label di dropdown', 'Arti operasional'],
          rows: [
            [
              'Hitung tunggak di hari libur',
              'Pada hari libur, hari tunggak tetap naik (+1) dan denda bisa di-accrue (jika mode denda belum stop). Kode seed default: HITUNG_LIBUR_NORMAL.',
            ],
            [
              'Wadah hari tunggak libur',
              'Pada hari libur, hari tunggak tidak naik; yang naik adalah wadah “hari tunggak libur”. Saat hari kerja berikutnya, wadah itu digabung: hari tunggak = 1 + isi wadah, lalu wadah dikosongkan, dan denda di-accrue untuk total hari itu.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Catatan UI: Default seed HITUNG_LIBUR_NORMAL. Ganti mode diblok jika masih ada hari tunggak libur.',
            'Pesan blokir server: “Masih ada hari tunggak libur tidak dapat melakukan pergantian mode JTO, silahkan coba lagi setelah eod hari kerja”.',
            'Tombol Simpan. Pesan sukses: Pengaturan JTO disimpan.',
          ],
        },
      ],
    },
    {
      id: 'tab-kolektibilitas',
      title: 'Tab Kolektibilitas',
      blocks: [
        {
          type: 'p',
          text: 'Dua blok terpisah: (1) tabel band hari KOL1–5 + urutan potong + PPKA %, (2) mapping COA PPKA. Masing-masing punya tombol Simpan sendiri.',
        },
        {
          type: 'p',
          text: 'Teks pembuka: 5 baris tetap KOL1–5. Band hari harus MECE menutup 0…∞ (KOL5 = ∞). Tidak bisa tambah/hapus baris. Mapping COA PPKA 3 leaf juga diatur di halaman ini.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Keterangan'],
          rows: [
            ['KOL', 'Tetap 1–5. Tidak bisa ditambah/dihapus.'],
            ['Hari min', 'InputNumber ≥ 0. KOL1 wajib mulai dari 0.'],
            [
              'Hari max',
              'KOL1–4: InputNumber ≥ hari min. KOL5: tampilan tetap ∞ (≥ hari min), nilai dikirim null.',
            ],
            [
              'PPKA %',
              'InputNumber ≥ 0, step 0,1; placeholder “isi SA”; boleh kosong di form. Persentase pencadangan untuk band KOL tersebut.',
            ],
            [
              'Urutan potong',
              'Dropdown urutan pemotongan saat auto debet / pembayaran: P = Pokok, B = Bunga, D = Denda. Opsi: P-B-D, P-D-B, B-P-D, B-D-P, D-P-B, D-B-P.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Aturan MECE (validasi saat Simpan tabel KOL): KOL1 hari min harus 0; tiap band (kecuali KOL5) hari max ≥ hari min; band berikutnya hari min harus tepat hari max sebelumnya + 1; KOL5 hari max harus ∞ (null). Jika ada celah/tumpang tindih: “Maaf kombinasi hari kolek tidak dapat menyisakan jumlah hari yang kosong”.',
        },
        {
          type: 'p',
          text: 'Tombol Simpan (tabel KOL). Pesan sukses server: pengaturan berlaku segera untuk semua kontrak.',
        },
      ],
    },
    {
      id: 'kolektibilitas-ppka',
      title: 'Mapping PPKA (global)',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Mapping PPKA (global). Alert hijau jika ketiga leaf lengkap — gate dropping boleh lanjut. Alert kuning jika belum — Ajukan Dropping ditolak: COA Belum diatur.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA Aset Pencadangan PPKA',
              'Select leaf searchable, placeholder Pilih leaf. Boleh kosong sementara di form.',
            ],
            ['COA Beban Pencadangan PPKA', 'Select leaf searchable. Boleh kosong sementara.'],
            ['COA Pendapatan Pemulihan PPKA', 'Select leaf searchable. Boleh kosong sementara.'],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan PPKA. Catatan: Boleh kosong sementara; gate drop wajib ketiga leaf.',
        },
      ],
    },
    {
      id: 'tab-pelunasan',
      title: 'Tab Pelunasan Dipercepat',
      blocks: [
        {
          type: 'p',
          text: 'Alert: Pengaturan per produk: mode bunga, mode penalty, penalty %, dan pasangan COA penalty. COA pokok/bunga/denda diambil dari Master Produk (pelunasan pokok = reverse).',
        },
        {
          type: 'p',
          text: 'Alur: pilih Produk dulu → form di bawah aktif → Simpan hanya untuk produk terpilih. Ganti produk tanpa Simpan membuang perubahan form yang belum disimpan.',
        },
        {
          type: 'table',
          headers: ['Kontrol / status', 'Keterangan'],
          rows: [
            [
              'Produk',
              'Dropdown wajib. Label “kode — nama”; jika belum lengkap ditambah “ (belum lengkap)”. Placeholder: Pilih produk. Saat load, produk pertama dipilih otomatis jika ada.',
            ],
            [
              'Status ringkas',
              'Tiga teks di bawah dropdown: Pokok: OK/belum, Bunga: OK/belum, Denda: OK/belum — mengikuti kelengkapan pasangan COA di tab Produk.',
            ],
          ],
        },
      ],
    },
    {
      id: 'pelunasan-mode-bunga',
      title: 'Dropdown Mode bunga',
      blocks: [
        {
          type: 'p',
          text: 'Label field: Mode bunga. Wajib. Menentukan berapa komponen bunga yang dihitung saat pelunasan dipercepat (dari angsuran belum lunas), relatif terhadap tanggal sistem dan JTO.',
        },
        {
          type: 'table',
          headers: ['Label di dropdown', 'Arti perhitungan'],
          rows: [
            [
              'Mode 1 — bunga sampai JTO terakhir yang sudah lewat',
              'Default. Ambil cutoff = angsuran belum lunas dengan JTO ≤ tanggal sistem (terakhir yang lewat/hari ini). Bunga dihitung penuh hanya untuk angsuran dengan JTO ≤ cutoff. Angsuran setelah cutoff: bunga 0. Jika belum ada JTO yang lewat: seluruh bunga 0.',
            ],
            [
              'Mode 2 — bunga sampai akhir kontrak',
              'Semua angsuran belum lunas dihitung bunga penuh (sisa bunga / bunga jadwal). Tidak peduli JTO sudah lewat atau belum.',
            ],
            [
              'Mode 3 — bunga proporsional (periode berjalan)',
              'Sampai cutoff (JTO lewat): bunga penuh. Untuk angsuran berikutnya (periode berjalan): bunga = bunga jadwal × n/N, dengan n = hari sejak cutoff sampai tanggal sistem (dikurangi 1, minimal 0) dan N = jarak hari cutoff ke JTO angsuran berikutnya. Angsuran setelah periode berjalan: bunga 0. Jika belum ada JTO lewat: seluruh bunga 0.',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Di layar transaksi pelunasan, nominal bunga hasil mode ini bisa di-override ke bawah (0 sampai maksimal mode); dasar penalty tidak ikut berubah.',
        },
      ],
    },
    {
      id: 'pelunasan-mode-penalty',
      title: 'Dropdown Mode penalty',
      blocks: [
        {
          type: 'p',
          text: 'Label field: Mode penalty. Wajib. Extra di UI: Dasar penalty = pokok saja (bukan pokok + bunga). Mode menentukan mana sisa pokok yang dijumlahkan.',
        },
        {
          type: 'table',
          headers: ['Label di dropdown', 'Arti perhitungan'],
          rows: [
            [
              'Sisa Pokok — Σ sisa pokok angsuran belum lunas',
              'Dasar penalty = jumlah sisa pokok semua angsuran yang statusnya belum lunas (tanpa filter JTO).',
            ],
            [
              'Sisa Pokok Ef. — Σ sisa pokok angsuran dengan JTO setelah tanggal sistem',
              'Dasar penalty = jumlah sisa pokok hanya angsuran belum lunas yang JTO-nya setelah tanggal sistem (masa depan). Default form jika produk belum punya nilai: opsi ini.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Nominal penalty = dasar × (Penalty % default) / 100 (dibulatkan rupiah). Total pelunasan = pokok + bunga (hasil mode bunga) + penalty + denda tertunggak.',
        },
      ],
    },
    {
      id: 'pelunasan-field-lain',
      title: 'Field lain Pelunasan Dipercepat',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Penalty % default',
              'Wajib, ≥ 0, step 0,1. Extra: Label UI: penalty (bukan fee). Boleh di-override di layar pelunasan transaksi. Default form 0 jika produk belum punya nilai.',
            ],
            [
              'COA Penalty — Debet',
              'Select leaf searchable, boleh dikosongkan. Wajib terisi (bersama Kredit) agar status pelunasan produk “Siap/lengkap”.',
            ],
            [
              'COA Penalty — Kredit',
              'Select leaf searchable, boleh dikosongkan. Pasangan Debet untuk jurnal penalty.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Tombol Simpan — menyimpan hanya produk terpilih. Jika produk belum dipilih: “Pilih produk terlebih dahulu.”',
            'Status lengkap pelunasan produk membutuhkan: Mode bunga, Mode penalty, Penalty % default, COA Penalty Debet & Kredit, serta COA pokok/bunga/denda di tab Produk sudah lengkap.',
          ],
        },
      ],
    },
    {
      id: 'tab-biaya',
      title: 'Tab Biaya Kredit',
      blocks: [
        {
          type: 'p',
          text: 'Paragraf halaman: Katalog jenis biaya global (Pair 1/2). Subset + nominal default per produk diatur di Master Kredit → Produk. Mapping COA PPKA ada di Kolektabilitas. Jenis nonaktif tidak bisa dipilih ke depan; kontrak lama tetap utuh.',
        },
        {
          type: 'p',
          text: 'Tabel Jenis biaya: Nama biaya (subteks “Sudah pernah dipakai” jika usedFlag), Mode (Amor / Langsung), Mapping (tag Lengkap / Belum), Status (Aktif / Nonaktif), Aksi Ubah / Nonaktifkan atau Aktifkan. Tombol + Tambah biaya. Tidak ada hapus di UI (hanya nonaktifkan).',
        },
        {
          type: 'table',
          headers: ['Field modal', 'Keterangan'],
          rows: [
            [
              'Nama biaya',
              'Wajib, maks. 128. Placeholder: Contoh: Provisi. Harus unik antar jenis.',
            ],
            [
              'Pair 1 Debet / Pair 1 Kredit',
              'Select leaf; opsi bertanda “ (amor)” jika flag amortisasi COA aktif. Boleh kosong di form; Mapping Lengkap membutuhkan pasangan yang sesuai mode.',
            ],
            [
              'Mode (otomatis)',
              'Teks “Mode: Amortisasi (Pair 2 wajib)” jika tepat satu sisi Pair 1 leaf berflag amor. Selain itu “Mode: Langsung” dan Pair 2 disembunyikan serta dikosongkan saat simpan. Kedua sisi Pair 1 berflag amor ditolak server.',
            ],
            [
              'Pair 2 Debet / Pair 2 Kredit',
              'Hanya tampil saat mode Amortisasi; keduanya wajib. Dipakai untuk pasangan jurnal amortisasi tingkat kedua.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Nonaktifkan — konfirmasi: Ke depan tidak bisa dipilih di form kredit/produk. Data histori tetap aman.',
            'Aktifkan — konfirmasi aktifkan kembali.',
            'Simpan / Batal di modal.',
          ],
        },
      ],
    },
    {
      id: 'tab-peringatan',
      title: 'Tab Peringatan Kredit',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Peringatan agunan ganda',
              'Switch Aktif / Nonaktif (default Aktif). Jika Aktif: sebelum simpan agunan, sistem bisa menampilkan peringatan bila nomor rangka+mesin+BPKB sama dengan agunan pada kredit ACTIVE lain. Jika Nonaktif: cek ganda tidak dijalankan; simpan agunan tanpa pertanyaan ganda. Peringatan tidak menolak simpan.',
            ],
            [
              'Peringatan KOL grup',
              'Switch Aktif / Nonaktif (default Aktif). Jika Aktif: sebelum dropping, sistem bisa memperingatkan bila debitur punya kontrak ACTIVE lain dengan KOL CIF > 1 (lancar). Jika Nonaktif / KOL lain lancar: tanpa pertanyaan. Peringatan tidak menolak dropping.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Catatan UI: Peringatan ini bisa dimatikan; kalau mati, simpan agunan dan dropping berjalan tanpa pertanyaan. Tombol Simpan. Pesan sukses: Pengaturan peringatan kredit disimpan.',
        },
      ],
    },
  ],
}
