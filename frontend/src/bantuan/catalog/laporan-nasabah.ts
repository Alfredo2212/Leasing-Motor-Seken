import type { HelpGuide } from '../types'

/** Guide #39 — Laporan Nasabah (console CIF + detail/mutasi). Bukan guide Nasabah proses. */
export const LAPORAN_NASABAH_GUIDE: HelpGuide = {
  id: 'laporan-nasabah',
  order: 39,
  title: 'Laporan Nasabah',
  route: '/pelaporan/nasabah',
  menuCode: 'LAPORAN_NASABAH',
  summary:
    'Console nasabah Complete per CIF: filter cari/status aktif, export Excel/PDF. Detail: identitas, daftar rekening kredit, mutasi titipan per norek + export data nasabah / mutasi.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/nasabah. Dibutuhkan menu LAPORAN_NASABAH (atau akun SA). Judul: Laporan Nasabah. Teks: Console per nasabah (CIF) dengan status debitur Complete. Klik baris atau Detail untuk melihat ringkasan nasabah.',
        },
        {
          type: 'ul',
          items: [
            'Detail: /pelaporan/nasabah/:debiturId.',
            'Bukan menu Nasabah proses (/proses/nasabah) — di sini hanya laporan read-only.',
            'Kolom mengikuti Setting → Kolom Laporan (kode NASABAH). Kolom no dan aksi terkunci; aksi tidak ikut export.',
          ],
        },
      ],
    },
    {
      id: 'list',
      title: 'List — filter, kolom, export',
      blocks: [
        {
          type: 'table',
          headers: ['Alert posisi', 'Teks exact (pola)'],
          rows: [
            ['Message (ada tanggal)', 'Posisi per tanggal sistem: {DD/MM/YYYY}'],
            ['Message (loading)', 'Memuat tanggal sistem…'],
            ['Message (kosong)', 'Tanggal sistem belum tersedia'],
            [
              'Description',
              '{n} nasabah sesuai filter. Nasabah tanpa kredit dan yang tidak aktif tetap ditampilkan.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Cari',
              'Placeholder CIF / NIK / nama / HP. Enter = Terapkan.',
            ],
            [
              'Status aktif',
              'true → Aktif; false → Tidak aktif; kosong/null → Semua. Placeholder Semua. Default null.',
            ],
            ['Terapkan', 'listLaporanNasabah.'],
            ['Reset', 'resetFields lalu load { aktif: null }.'],
            ['Export', 'Export Excel / Export PDF (prefs dimuat ulang).'],
          ],
        },
        {
          type: 'p',
          text: 'Gagal: toast (fallback Gagal memuat laporan nasabah) + alert Gagal memuat data + Coba lagi. Empty: Tidak ada nasabah sesuai filter; error: Data tidak dapat ditampilkan. Navigasi: klik baris atau tombol Detail.',
        },
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['no — No.', 'Index 1-based (locked).'],
            ['cif — CIF', 'Atau —.'],
            ['namaLengkap — Nama', 'Ellipsis.'],
            ['nik — NIK', 'Atau —.'],
            ['nomorHandphone — HP', 'Atau —.'],
            ['jumlahRekening — Jml rekening', 'Angka id-ID.'],
            ['outstandingTotal — Outstanding', 'Rp.'],
            [
              'aktif — Status aktif',
              'Tag Aktif (hijau) / Tidak aktif.',
            ],
            ['aksi — Aksi', 'Link Detail (locked, tidak export).'],
          ],
        },
        {
          type: 'p',
          text: 'Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey debiturId.',
        },
        {
          type: 'table',
          headers: ['Export console', 'Pesan'],
          rows: [
            ['0 baris', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel laporan nasabah berhasil diunduh'],
            ['PDF sukses', 'PDF laporan nasabah berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog NASABAH).',
        },
      ],
    },
    {
      id: 'detail',
      title: 'Detail — identitas dan rekening',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Laporan Nasabah — Detail. Teks: Ringkasan identitas, daftar rekening kredit, dan mutasi gabungan milik satu CIF. Tag: Aktif / Tidak aktif + status mentah bila ada. Tombol Export Data Nasabah (Excel/PDF). Alert: Posisi per tanggal sistem: {t} — Data identitas dan rekening mengikuti kondisi terkini di database. Filter mutasi default = tanggal sistem.',
        },
        {
          type: 'table',
          headers: ['Error / loading', 'Teks'],
          rows: [
            ['ID invalid', 'ID nasabah tidak valid.'],
            [
              'Judul alert (pola)',
              'Nasabah draft tidak ditampilkan | Nasabah tidak ditemukan | Akses ditolak | Gagal memuat detail',
            ],
            ['Fallback toast', 'Gagal memuat detail nasabah'],
            ['Loading', 'Memuat detail nasabah…'],
            ['Aksi', 'Coba lagi + Kembali'],
          ],
        },
        {
          type: 'table',
          headers: ['Blok Data Nasabah', 'Field'],
          rows: [
            [
              'Field',
              'CIF; Nama; NIK; No. Handphone; Alamat; Status aktif (Aktif/Tidak aktif · status).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Rekening Kredit', 'Arti'],
          rows: [
            [
              'Kosong',
              'Belum ada rekening kredit — Nasabah ini belum memiliki rekening kredit (bukan draft). Mutasi juga akan kosong.',
            ],
            [
              'Kolom',
              'No. Rekening Kredit; Nomor Kontrak; Produk (nama + kode); Status (Aktif/Lunas/Menunggu Otorisasi/Ditolak).',
            ],
            [
              'Hint',
              'Daftar norek saja — detail penuh rekening ada di Nominatif Kredit.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Export data nasabah', 'Pesan'],
          rows: [
            ['Excel', 'Excel data nasabah berhasil diunduh'],
            ['PDF', 'PDF data nasabah berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
      ],
    },
    {
      id: 'detail-mutasi',
      title: 'Detail — mutasi',
      blocks: [
        {
          type: 'p',
          text: 'Section Mutasi + Export Mutasi. Hint: Mutasi saldo titipan per nomor rekening kredit (satu norek). Hanya arus yang menyentuh titipan: pencairan, biaya via titipan, setoran/penarikan, transfer, pendapatan/biaya titipan, pelunasan, auto debet, manual debet, reversal terkait. PPKA tidak masuk. Kolom Saldo = posisi setelah tiap transaksi (histori penuh). Default rentang = tanggal sistem; default norek = rekening paling awal (loanContractId terkecil yang punya norek).',
        },
        {
          type: 'table',
          headers: ['Filter mutasi', 'Arti'],
          rows: [
            [
              'Tanggal',
              'RangePicker DD/MM/YYYY, allowClear false, wajib. Validasi FE: Rentang tanggal wajib diisi / Tanggal dari tidak boleh setelah tanggal sampai.',
            ],
            [
              'No. Rekening',
              'Select wajib, placeholder Pilih nomor rekening. Validasi: Nomor rekening wajib dipilih. Opsi unik dari rekeningKredit.',
            ],
            ['Terapkan', 'getLaporanNasabahMutasi.'],
            [
              'Reset',
              'Kembali ke tanggal sistem–tanggal sistem + norek default; muat ulang bila norek ada.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Meta: Periode {from} – {to} · {n} baris.',
            'Error mutasi: alert Gagal memuat mutasi + Coba lagi; toast fallback Gagal memuat mutasi.',
            'Empty: Tidak ada mutasi pada rentang / filter ini; loading: Memuat mutasi…',
            'Pagination mutasi: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data.',
          ],
        },
        {
          type: 'table',
          headers: ['Kolom mutasi', 'Arti'],
          rows: [
            ['Tanggal', 'DD/MM/YYYY.'],
            [
              'Waktu',
              'HH:MM:SS:cs Asia/Jakarta; baris SALDO_AWAL → —.',
            ],
            ['No. Transaksi', 'noBukti clamped; SALDO_AWAL → —.'],
            ['Keterangan Sistem / User', 'Clamped; User SALDO_AWAL → —.'],
            ['Debet / Kredit / Nominal', 'Rp; SALDO_AWAL → —.'],
            ['Saldo', 'Rp running histori, atau —.'],
          ],
        },
        {
          type: 'table',
          headers: ['Export mutasi', 'Pesan'],
          rows: [
            [
              'Disabled',
              'Tombol nonaktif jika belum ada mutasiMeta (belum sukses muat).',
            ],
            ['0 baris', 'Tidak ada mutasi untuk diekspor'],
            ['Excel sukses', 'Excel mutasi berhasil diunduh'],
            ['PDF sukses', 'PDF mutasi berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'p',
          text: 'Footer: Kembali + link console laporan nasabah.',
        },
      ],
    },
  ],
}
