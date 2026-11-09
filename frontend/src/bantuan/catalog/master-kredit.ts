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
          text: 'Deskripsi grup: produk, parameter kredit, dan mapping biaya.',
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
      ],
    },
    {
      id: 'tab-produk',
      title: 'Tab Produk',
      blocks: [
        {
          type: 'p',
          text: 'Alert info: COA pokok = arah drop (Dr aset / Cr titipan). Bayar & pelunasan memakai reverse. Bunga & denda = arah pembayaran. Penalty di menu Pelunasan Dipercepat.',
        },
        {
          type: 'p',
          text: 'Tombol Tambah Produk membuka modal. Tabel kolom: Kode, Nama, Biaya (jumlah baris), COA (Lengkap / Belum lengkap untuk pokok+bunga+denda), Pelunasan (Siap / Belum), Aktif (Ya / Tidak), Aksi Edit. Pagination 10 baris.',
        },
        {
          type: 'table',
          headers: ['Field modal', 'Keterangan'],
          rows: [
            ['Kode', 'Wajib, maks. 32.'],
            ['Nama', 'Wajib, maks. 128.'],
            ['Keterangan', 'Opsional, maks. 255.'],
            [
              'Suku bunga flat default',
              'Angka ≥ 0, step 0,01, addon % p.a. Tooltip: % per tahun (p.a.). Extra: boleh di-override saat drop kredit.',
            ],
            ['Aktif', 'Switch Aktif / Nonaktif (default Aktif saat tambah).'],
            ['COA Pokok (arah drop) — Debet / Kredit', 'Select leaf, boleh dikosongkan.'],
            ['COA Bunga (arah pembayaran) — Debet / Kredit', 'Select leaf, boleh dikosongkan.'],
            ['COA Denda (arah pembayaran) — Debet / Kredit', 'Select leaf, boleh dikosongkan.'],
          ],
        },
        {
          type: 'p',
          text: 'Bagian Biaya kredit (subset katalog global): daftar baris Jenis biaya + Nominal default (≥ 0). Tombol Tambah biaya / Hapus per baris. Jenis diambil dari katalog Biaya Kredit yang aktif; saat edit, jenis nonaktif yang sudah terikat tetap muncul bertanda (nonaktif).',
        },
        {
          type: 'ul',
          items: [
            'Simpan / Batal di modal.',
            'Kolom Pelunasan “Siap” mengikuti kelengkapan pengaturan di tab Pelunasan Dipercepat plus COA pokok/bunga/denda produk.',
          ],
        },
      ],
    },
    {
      id: 'tab-auto-debet',
      title: 'Tab Auto Debet',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              '% Thresh denda (per hari)',
              'Wajib, angka ≥ 0, step 0,1.',
            ],
            [
              'Mode denda',
              'Wajib. Opsi: Denda tergantung sisa pokok + bunga; Denda full sampai pokok/bunga 0; Denda full sampai pokok & bunga 0.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Catatan: Urutan pemotongan P/B/D diatur di Pengaturan Kolektibilitas. Tombol Simpan. Pesan sukses server: pengaturan berlaku untuk kredit yang disetujui setelah ini.',
        },
      ],
    },
    {
      id: 'tab-jadwal-kredit',
      title: 'Tab Jadwal Kredit',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Mode JTO',
              'Wajib. Opsi: Hitung tunggak di hari libur; Wadah hari tunggak libur.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Catatan UI: Default seed: HITUNG_LIBUR_NORMAL. Ganti mode diblok jika masih ada hari tunggak libur. Pesan server saat diblok: “Masih ada hari tunggak libur tidak dapat melakukan pergantian mode JTO, silahkan coba lagi setelah eod hari kerja”. Tombol Simpan.',
        },
      ],
    },
    {
      id: 'tab-kolektibilitas',
      title: 'Tab Kolektibilitas',
      blocks: [
        {
          type: 'p',
          text: '5 baris tetap KOL1–5. Band hari harus MECE menutup 0…∞ (KOL5 = ∞). Tidak bisa tambah/hapus baris. Mapping COA PPKA 3 leaf juga diatur di halaman ini.',
        },
        {
          type: 'table',
          headers: ['Kolom tabel', 'Keterangan'],
          rows: [
            ['KOL', '1–5, tetap.'],
            ['Hari min', 'InputNumber ≥ 0.'],
            [
              'Hari max',
              'InputNumber ≥ 0 untuk KOL1–4. KOL5 tetap ∞ (≥ hari min), tidak diedit.',
            ],
            ['PPKA %', 'InputNumber ≥ 0, step 0,1; placeholder “isi SA”; boleh kosong.'],
            [
              'Urutan potong',
              'Select: P-B-D, P-D-B, B-P-D, B-D-P, D-P-B, D-B-P.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan tabel KOL (terpisah dari mapping PPKA). Pesan sukses server: pengaturan berlaku segera untuk semua kontrak.',
        },
        {
          type: 'p',
          text: 'Judul: Mapping PPKA (fix). Alert hijau jika lengkap — gate dropping boleh lanjut; kuning jika belum — Ajukan Dropping ditolak: COA Belum diatur.',
        },
        {
          type: 'table',
          headers: ['Field PPKA', 'Keterangan'],
          rows: [
            ['COA Aset Pencadangan PPKA', 'Select leaf, boleh kosong sementara.'],
            ['COA Beban Pencadangan PPKA', 'Select leaf, boleh kosong sementara.'],
            ['COA Pendapatan Pemulihan PPKA', 'Select leaf, boleh kosong sementara.'],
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
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Produk',
              'Select wajib. Label bisa bertanda (belum lengkap). Di bawahnya status ringkas Pokok / Bunga / Denda: OK atau belum.',
            ],
            [
              'Mode bunga',
              'Wajib. Mode 1 — bunga sampai JTO terakhir yang sudah lewat; Mode 2 — bunga sampai akhir kontrak; Mode 3 — bunga proporsional (periode berjalan).',
            ],
            [
              'Mode penalty',
              'Wajib. Sisa Pokok — Σ sisa pokok angsuran belum lunas; atau Sisa Pokok Ef. — Σ sisa pokok angsuran dengan JTO setelah tanggal sistem. Extra: dasar penalty = pokok saja (bukan pokok + bunga).',
            ],
            [
              'Penalty % default',
              'Wajib, ≥ 0, step 0,1. Extra: label UI penalty (bukan fee); boleh di-override di layar pelunasan.',
            ],
            ['COA Penalty — Debet', 'Select leaf, boleh dikosongkan.'],
            ['COA Penalty — Kredit', 'Select leaf, boleh dikosongkan.'],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan pengaturan pelunasan produk terpilih saja. Status “Siap/lengkap” di daftar produk membutuhkan mode, penalty %, COA penalty, serta COA pokok/bunga/denda produk sudah terisi.',
        },
      ],
    },
    {
      id: 'tab-biaya',
      title: 'Tab Biaya Kredit',
      blocks: [
        {
          type: 'p',
          text: 'Katalog jenis biaya global (Pair 1/2). Subset + nominal default per produk diatur di Master Kredit → Produk. Mapping COA PPKA ada di Kolektabilitas. Jenis nonaktif tidak bisa dipilih ke depan; kontrak lama tetap utuh.',
        },
        {
          type: 'p',
          text: 'Tabel Jenis biaya: Nama biaya (+ “Sudah pernah dipakai” jika used), Mode (Amor / Langsung), Mapping (Lengkap / Belum), Status (Aktif / Nonaktif), Aksi Ubah / Nonaktifkan / Aktifkan. Tombol + Tambah biaya.',
        },
        {
          type: 'table',
          headers: ['Field modal', 'Keterangan'],
          rows: [
            ['Nama biaya', 'Wajib, maks. 128. Placeholder contoh: Provisi.'],
            ['Pair 1 Debet / Pair 1 Kredit', 'Select leaf; opsi bertanda (amor) jika flag amortisasi COA aktif.'],
            [
              'Mode',
              'Otomatis: Amortisasi (Pair 2 wajib) jika tepat satu sisi Pair 1 berflag amor; selain itu Langsung (Pair 2 disembunyikan/dikosongkan).',
            ],
            ['Pair 2 Debet / Pair 2 Kredit', 'Wajib hanya saat mode Amortisasi.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Nonaktifkan — konfirmasi: ke depan tidak bisa dipilih di form kredit/produk; data histori tetap aman.',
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
              'Switch Aktif / Nonaktif. Default awal form: Aktif.',
            ],
            [
              'Peringatan KOL grup',
              'Switch Aktif / Nonaktif. Default awal form: Aktif.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Catatan: Peringatan ini bisa dimatikan; kalau mati, simpan agunan dan dropping berjalan tanpa pertanyaan. Tombol Simpan.',
        },
      ],
    },
  ],
}
