import type { HelpGuide } from '../types'

/** Guide #32 — Rincian ABA (Tabungan / Giro / Deposito). */
export const RINCIAN_ABA_GUIDE: HelpGuide = {
  id: 'rincian-aba',
  order: 32,
  title: 'Rincian ABA',
  route: '/pembukuan/rincian-aba',
  menuCode: 'PEMBUKUAN_RINCIAN_ABA',
  summary:
    'Rincian rekening ABA per tab Tabungan, Giro, dan Deposito: filter, expand leaf, ubah bunga/deposito, perpanjang, export Excel/PDF. Pembukaan rekening lewat Ledger Lokal — tidak ada tombol tambah di sini.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pembukuan/rincian-aba. Dibutuhkan menu PEMBUKUAN_RINCIAN_ABA (atau akun SA). Judul: Rincian ABA. Teks: Rincian rekening ABA per jenis: Tabungan, Giro, dan Deposito.',
        },
        {
          type: 'ul',
          items: [
            'Tiga tab: Tabungan, Giro, Deposito. Query ?tab=tabungan|giro|deposito disimpan di URL; default Tabungan.',
            'Induk COA berasal dari Master Transaksi → Non Tunai (bukan Master Pembukuan Inventaris). Jika induk belum ada: alert Induk {Tabungan|Giro|Deposito} belum diatur.',
            'Tidak ada tombol buka rekening / tambah penempatan di halaman ini. Pembukaan lewat Transaksi Ledger Lokal.',
            'Cap cabang kartu = Cabang baris Debet saat buka/penempatan (bukan home user). Filter 001 hanya baris 001; 000 = semua di scope. Kolom Cabang selalu tampil di expand baris.',
            'Leaf COA hanya tampil jika setelah filter Cabang/Status/Cari masih ada minimal 1 baris rekening. Leaf dengan Baris 0 disembunyikan.',
            'Saldo COA mengikuti tag cabang: satu 00X = saldo jurnal tag itu; mode 000 = jumlah saldo tag dalam scope. Nominal AKTIF Tabungan/Giro memakai slice yang sama.',
          ],
        },
      ],
    },
    {
      id: 'tab-tabungan',
      title: 'Tab Tabungan',
      blocks: [
        {
          type: 'p',
          text: 'Induk belum: alert Induk Tabungan belum diatur — Atur COA induk Tabungan di Master Transaksi → Non Tunai sebelum Rincian ABA Tabungan dapat ditampilkan. Tabel kosong: Induk Tabungan belum dikonfigurasi. Export nonaktif.',
        },
        {
          type: 'p',
          text: 'Induk siap: Induk: {label} · Rekening dibuka/ditutup lewat Transaksi Ledger Lokal (tidak ada tombol tambah di sini).',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Status',
              'SEMUA = Status: Semua. AKTIF = Status: Aktif. NONAKTIF = Status: Nonaktif. Default SEMUA.',
            ],
            ['Cari', 'Placeholder Cari norek / COA. Cocok kode/nama COA atau nomor rekening baris.'],
            ['Muat ulang', 'Muat ulang tree Tabungan. Gagal: Gagal memuat Rincian ABA Tabungan, atau pesan server.'],
            ['Export', 'Dropdown Export Excel / Export PDF. Disabled jika induk belum diatur.'],
          ],
        },
        {
          type: 'p',
          text: 'Ringkasan filter: {n} COA · {m} baris sesuai filter; jika status ≠ SEMUA atau ada cari, ditambah (export mengikuti filter aktif). Tidak ada filter Balance di Tabungan.',
        },
        {
          type: 'table',
          headers: ['Kolom leaf', 'Arti'],
          rows: [
            ['COA', 'Kode + nama leaf.'],
            [
              'Saldo COA',
              'Rp saldo jurnal leaf pada tag cabang filter. Mode 000 = jumlah tag dalam scope.',
            ],
            [
              'Baris',
              'Jumlah rekening di leaf setelah filter. Leaf tanpa baris tidak ditampilkan. Jika ada AKTIF: {total} (ada aktif).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Kolom baris (expand)', 'Arti'],
          rows: [
            ['Nomor Rekening', 'Norek.'],
            ['Cabang', 'kodeCabang kartu (selalu tampil).'],
            [
              'Nominal',
              'Rp. Rekening AKTIF Tabungan/Giro menampilkan saldo COA slice cabang filter (sama dengan Saldo COA). NONAKTIF tetap nominal histori.',
            ],
            ['Bunga (% p.a.)', 'Angka id-ID, maks. 4 desimal.'],
            ['Tanggal Buka', 'DD/MM/YYYY, atau —.'],
            ['Keterangan Sistem', 'Teks, atau kosong.'],
            ['Keterangan User', 'Teks, atau kosong.'],
            ['Status', 'Tag AKTIF (processing) atau NONAKTIF.'],
            ['Aksi', 'Hanya AKTIF: tautan Bunga → modal Ubah Bunga. NONAKTIF tanpa tombol.'],
          ],
        },
        {
          type: 'p',
          text: 'Kosong (induk siap): Tidak ada leaf/rekening yang cocok filter. / Pembukaan rekening dilakukan lewat Transaksi Ledger Lokal. Pagination leaf 20 + pemilih ukuran.',
        },
        {
          type: 'table',
          headers: ['Export', 'Pesan'],
          rows: [
            ['Induk belum (klik menu)', 'Induk Tabungan belum diatur'],
            [
              'Excel sukses',
              'Excel Rincian ABA Tabungan berhasil diunduh — atau Excel diunduh (tidak ada baris sesuai filter) jika 0 baris',
            ],
            [
              'PDF sukses',
              'PDF Rincian ABA Tabungan berhasil diunduh — atau PDF diunduh (tidak ada baris sesuai filter)',
            ],
            ['Gagal Excel / PDF', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
      ],
    },
    {
      id: 'tab-giro',
      title: 'Tab Giro',
      blocks: [
        {
          type: 'p',
          text: 'Pola sama Tabungan (demand-deposit). Alert induk: Induk Giro belum diatur (+ deskripsi Master Transaksi → Non Tunai). Empty induk: Induk Giro belum dikonfigurasi. Gagal muat: Gagal memuat Rincian ABA Giro. Export: Induk Giro belum diatur / Excel|PDF Rincian ABA Giro berhasil diunduh / Excel|PDF diunduh (tidak ada baris sesuai filter). Tidak ada filter Balance.',
        },
        {
          type: 'p',
          text: 'Kolom leaf dan baris sama Tabungan, termasuk Saldo COA / Nominal AKTIF per tag cabang dan penyembunyian leaf tanpa baris. Aksi Bunga hanya rekening AKTIF → modal Ubah Bunga yang sama.',
        },
      ],
    },
    {
      id: 'modal-bunga',
      title: 'Modal Ubah Bunga (Tabungan / Giro)',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Ubah Bunga. Teks: Rekening {norek} · hanya bunga (% p.a.) yang dapat diubah. Tombol Simpan / Batal. Jika baris bukan AKTIF saat dibuka lewat jalur lain: Hanya rekening AKTIF yang bunganya dapat diubah.',
        },
        {
          type: 'table',
          headers: ['Field', 'Arti'],
          rows: [
            [
              'Bunga (% p.a.)',
              'Wajib, min 0, step 0.01, addon % p.a. Validasi: Bunga wajib diisi / Bunga tidak boleh negatif.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Sukses: toast res.message (server: Bunga Rincian ABA berhasil diperbarui.). Lalu reload tree sesuai jenis (GIRO → Giro, selainnya Tabungan). Error: pesan server (mis. Edit bunga hanya untuk Tabungan atau Giro. / Hanya rekening aktif yang dapat diubah bunganya. / Bunga wajib diisi / Bunga tidak boleh negatif).',
        },
      ],
    },
    {
      id: 'tab-deposito',
      title: 'Tab Deposito',
      blocks: [
        {
          type: 'p',
          text: 'Induk belum: Induk Deposito belum diatur — Atur COA induk Deposito di Master Transaksi → Non Tunai…. Empty: Induk Deposito belum dikonfigurasi. Gagal muat: Gagal memuat Rincian ABA Deposito.',
        },
        {
          type: 'p',
          text: 'Induk siap: Induk: {label} · Penempatan Deposito dibuat lewat Transaksi Ledger Lokal — Debet pada leaf Deposito (tidak ada tombol tambah di sini). Pencairan lewat Kredit pada leaf yang sama.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            ['Status', 'Sama Tabungan: Semua / Aktif / Nonaktif.'],
            [
              'Balance',
              'Hanya di tab Deposito. SEMUA = Balance: Semua. BALANCE = Balance. TIDAK_BALANCE = Tidak Balance. Balance = jumlah nominal AKTIF slice cabang vs saldo COA slice yang sama.',
            ],
            ['Cari', 'Cari norek / COA.'],
            ['Muat ulang', 'Reload tree Deposito.'],
            ['Export', 'Excel/PDF; disabled jika induk belum. Warning: Induk Deposito belum diatur.'],
          ],
        },
        {
          type: 'table',
          headers: ['Kolom leaf', 'Arti'],
          rows: [
            ['COA', 'Kode + nama.'],
            [
              'Saldo COA',
              'Rp saldo jurnal leaf pada tag cabang filter. Mode 000 = jumlah tag dalam scope.',
            ],
            [
              'Balance',
              'Tag Balance! (success) jika jumlah nominal AKTIF slice = saldo COA slice; jika tidak, tag error berisi (selisih absolut id-ID).',
            ],
            [
              'Baris',
              '{total} atau {total} ({n} aktif). Leaf tanpa baris setelah filter tidak ditampilkan.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Kolom baris', 'Arti'],
          rows: [
            ['No Rek', 'Norek.'],
            ['Cabang', 'kodeCabang kartu (selalu tampil).'],
            ['Nominal', 'Rp.'],
            ['Bunga (% p.a.)', 'Angka.'],
            ['Jangka Waktu (bln)', 'Angka, atau —.'],
            ['Tgl Buka', 'DD/MM/YYYY.'],
            ['Jatuh Tempo', 'DD/MM/YYYY.'],
            ['Ket Sistem / Ket User', 'Teks clamped.'],
            ['Status', 'AKTIF / NONAKTIF.'],
            [
              'Aksi',
              'AKTIF: Edit → modal Ubah Deposito. NONAKTIF: Riwayat → modal Riwayat Deposito (Nonaktif) view-only.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Kosong (induk siap): Tidak ada leaf/penempatan yang cocok filter. / Penempatan Deposito dilakukan lewat Transaksi Ledger Lokal. Export sukses: Excel|PDF Rincian ABA Deposito berhasil diunduh atau … (tidak ada baris sesuai filter).',
        },
      ],
    },
    {
      id: 'modal-deposito',
      title: 'Modal Ubah / Riwayat Deposito',
      blocks: [
        {
          type: 'p',
          text: 'Judul AKTIF: Ubah Deposito. Judul NONAKTIF: Riwayat Deposito (Nonaktif). View-only: footer hanya Tutup; field disabled/readOnly; tanpa blok Perpanjang.',
        },
        {
          type: 'p',
          text: 'Teks AKTIF: Nominal penempatan tetap {Rp} (tidak diubah di sini). Jatuh tempo dihitung ulang dari tanggal buka + jangka waktu (kecuali sudah ada perpanjangan). NONAKTIF: Penempatan nonaktif — hanya lihat. Nominal {Rp}.',
        },
        {
          type: 'table',
          headers: ['Field', 'Arti'],
          rows: [
            [
              'Nomor Rekening',
              'Wajib (edit). Maks 64. Placeholder Nomor rekening deposito. Validasi: Nomor rekening wajib diisi / Nomor rekening maksimal 64 karakter.',
            ],
            [
              'Bunga (% p.a.)',
              'Wajib, min 0. Bunga wajib diisi / Bunga tidak boleh negatif.',
            ],
            [
              'Jangka Waktu (bulan)',
              'Wajib, min 1, bilangan bulat. Jangka waktu wajib diisi / Jangka waktu minimal 1 bulan. Addon bln.',
            ],
            [
              'Tanggal Buka',
              'Wajib DD/MM/YYYY. Tanggal buka wajib diisi.',
            ],
            [
              'Jatuh Tempo',
              'Read-only. Jika ada riwayat perpanjangan: tampil JTO baris; jika tidak: preview tanggal buka + jangka.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Simpan (AKTIF saja): sukses toast res.message (server: Deposito Rincian ABA berhasil diperbarui.), tutup modal, reload tree. Error: pesan server (mis. Deposito nonaktif tidak dapat diubah. / Edit Deposito hanya untuk jenis Deposito.).',
        },
        {
          type: 'table',
          headers: ['Perpanjang (AKTIF)', 'Arti'],
          rows: [
            [
              'Judul blok',
              'Perpanjang ke {nextUrutan}x · {bunga}% jika bunga diisi.',
            ],
            [
              'Petunjuk',
              'JKW mengikuti tenor awal ({n} bln). Tombol aktif jika tanggal sistem ≥ JTO ({tanggal}).',
            ],
            [
              'Bunga perpanjangan',
              'InputNumber min 0, placeholder Bunga perpanjangan, addon % p.a.',
            ],
            [
              'Perpanjang',
              'Disabled jika loading, saving, !canPerpanjang, atau bunga null. Klien: Bunga perpanjangan wajib diisi / Bunga tidak boleh negatif / Perpanjangan hanya dapat dilakukan jika tanggal sistem sudah mencapai atau melewati jatuh tempo.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Sukses perpanjang: toast res.message (server: Perpanjangan Deposito ke-{n} berhasil.), update form/state, reload tree. Server lain: Tanggal jatuh tempo Deposito belum tersedia. / Jangka waktu Deposito belum tersedia.',
        },
        {
          type: 'p',
          text: 'Riwayat: Memuat riwayat perpanjangan… / Belum ada riwayat perpanjangan. / atau baris Perpanjangan {urutan} · JTO awal · JTO baru · bunga%. Gagal muat riwayat: Gagal memuat riwayat perpanjangan, atau pesan server.',
        },
      ],
    },
  ],
}
