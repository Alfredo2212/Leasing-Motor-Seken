import type { HelpGuide } from '../types'

/** Guide #34 — Transaksi BDD (Biaya Dibayar Dimuka, amor flat). */
export const BDD_GUIDE: HelpGuide = {
  id: 'bdd',
  order: 34,
  title: 'BDD',
  route: '/pembukuan/bdd',
  menuCode: 'PEMBUKUAN_BDD',
  summary:
    'Catat Biaya Dibayar Dimuka dengan amortisasi flat: form Pair 1/2, preview jadwal (watermark PREVIEW), simpan dalam limit atau lewat otor limit BDD. Tanpa lookup nomor dan tanpa penyelesaian.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pembukuan/bdd. Dibutuhkan menu PEMBUKUAN_BDD (atau akun SA). Judul: Transaksi BDD. Teks: Catat Biaya Dibayar Dimuka dengan amortisasi flat. Limit BDD Anda: kosong (semua wajib otor) — atau Rp {limitBdd}.',
        },
        {
          type: 'ul',
          items: [
            'Form tunggal create saja — tidak ada tab jenis, tidak ada input nomor / Cari, tidak ada mode pengaturan / Penyelesaian (beda Inventaris).',
            'Gate induk: Master Pembukuan → BDD. Pesan gate di bawah.',
            'Hak kandidat otor: OTOR_TRANSAKSI + jenis limit BDD (bukan INVENTARIS / setoran).',
            'Bukan halaman Master Pembukuan BDD dan bukan Laporan BDD.',
          ],
        },
      ],
    },
    {
      id: 'gate-coa',
      title: 'Gate COA induk',
      blocks: [
        {
          type: 'table',
          headers: ['Kondisi', 'Teks alert'],
          rows: [
            [
              'Induk BDD belum lengkap (master.lengkap = false), atau API opsi mengembalikan COA Belum diatur',
              'COA Belum diatur — atur induk BDD di Master Pembukuan → BDD sebelum transaksi. (warning; form create dinonaktifkan)',
            ],
            [
              'Induk lengkap',
              'COA BDD siap — Pair 1 Debet di bawah induk Master; Pair 1 Kredit / Pair 2 bebas (kecuali Master Transaksi). (success)',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat selain teks exact COA Belum diatur: toast pesan server / Gagal memuat data BDD.',
        },
      ],
    },
    {
      id: 'form',
      title: 'Form transaksi (AmorFlatTransaksiForm)',
      blocks: [
        {
          type: 'p',
          text: 'Props halaman: mode create (default), minNominal default 1 (bukan ≥ 2 Inventaris). Tanpa field Keterangan penyelesaian / tombol Penyelesaian / Lihat Jadwal.',
        },
        {
          type: 'table',
          headers: ['Field / kontrol', 'Arti'],
          rows: [
            [
              'Keterangan',
              'Wajib. Maks 1000. Placeholder Uraian transaksi. Keterangan wajib diisi / Keterangan maksimal 1000 karakter.',
            ],
            [
              'Nominal',
              'Wajib bilangan bulat ≥ 1 (minNominal=1). Tanpa extra penyisihan Rp1. Pesan: Nominal wajib diisi / Nominal harus bilangan bulat rupiah > 0. Placeholder Nominal (Rp). Server tipikal: Nominal wajib diisi. / Nominal harus lebih dari 0. / Nominal harus bilangan bulat (tanpa sen).',
            ],
            [
              'Jangka waktu (bulan)',
              'Wajib 1–600. Jangka waktu wajib diisi / Jangka waktu 1–600 bulan.',
            ],
            [
              'Amor mulai',
              'Wajib. AKHIR_BULAN_INI = Akhir bulan ini. AKHIR_BULAN_BERIKUTNYA = Akhir bulan berikutnya. Default Akhir bulan ini. Extra: Setiap jatuh tempo = akhir bulan. Basis bulan mengikuti pilihan di atas. Amor mulai wajib dipilih. Placeholder Pilih basis bulan.',
            ],
            ['Mode amortisasi', 'Terkunci teks Amor flat (bukan select).'],
            [
              'Pair 1 Debet',
              'Wajib. Hanya leaf di bawah induk Master BDD. Extra: Hanya leaf di bawah induk Master untuk jenis ini. Placeholder Memuat… / Tidak ada leaf — periksa Master / Pilih COA leaf. Pair 1 Debet wajib dipilih.',
            ],
            [
              'Pair 1 Kredit',
              'Wajib. Leaf bebas tanpa COA Master Transaksi (Titipan Nasabah, Kas Kasanah/Khasanah, Kas Teller). Extra: Leaf bebas — tanpa COA Master Transaksi (Titipan Nasabah, Kas Kasanah/Khasanah, Kas Teller). Pair 1 Kredit wajib dipilih.',
            ],
            [
              'Pair 2 Debet',
              'Wajib. Leaf bebas (sama aturan). Divider: Pair 2 — amor (EOD per JT). Pair 2 Debet wajib dipilih.',
            ],
            [
              'Pair 2 Kredit',
              'Wajib. Leaf bebas (boleh ≠ Pair 1 Debet). Extra: Leaf bebas (boleh berbeda dari Pair 1 Debet) — tanpa COA Master Transaksi (Titipan Nasabah, Kas). Pair 2 Kredit wajib dipilih.',
            ],
            ['Preview Jadwal', 'Validasi form lalu dry-run estimasi jadwal.'],
            ['Simpan', 'Create: dalam limit → POST langsung; overlimit / limit null → window otor.'],
          ],
        },
        {
          type: 'p',
          text: 'Divider Pair 1: Pair 1 (saat otorisasi). Total jadwal BDD = nominal penuh (penyisihan aset aktif = 0; beda Inventaris).',
        },
      ],
    },
    {
      id: 'preview',
      title: 'Modal preview jadwal',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Preview Jadwal BDD. Mode preview (default) — watermark PREVIEW + tag PREVIEW. Subtitle: Estimasi jadwal amortisasi flat — belum resmi sampai otorisasi dan jurnal Pair 1.',
        },
        {
          type: 'ul',
          items: [
            'Ringkasan: Tanggal Set, Amor Mulai (Akhir bulan ini / Akhir bulan berikutnya), Jangka Waktu, Mode (Amor flat), Pair 1/2 Debet & Kredit, Keterangan; KPI Nominal, Total Jadwal, Σ Baris, Jumlah Bulan. Tag Seimbang / Tidak seimbang.',
            'Kolom tabel: No., Tanggal Jatuh Tempo, Nominal (Rp). Judul tabel: Tabel Jadwal Amortisasi (Estimasi). Empty: Belum ada baris jadwal.',
            'Catatan footer (tanpa penyisihan): Setiap JT = akhir bulan. Pair 1 di-jurnal saat otorisasi disetujui; Pair 2 di-jurnal EOD per baris jadwal. Footer total harus sama dengan nominal.',
            'Gagal fetch: toast Gagal memuat preview / pesan server; modal ditutup. Empty data di modal: Preview tidak tersedia — Isi form lalu klik Preview Jadwal untuk melihat estimasi amortisasi flat.',
          ],
        },
      ],
    },
    {
      id: 'simpan-otor',
      title: 'Simpan dan window otor',
      blocks: [
        {
          type: 'p',
          text: 'needsOtor: limitBdd null → semua wajib otor; selain itu hanya jika nominal > limit. Limit dari user.limits.limitBdd. Kandidat: listKandidat(OTOR_TRANSAKSI, nominal, BDD).',
        },
        {
          type: 'table',
          headers: ['Hasil create', 'Pesan tipikal (res.message)'],
          rows: [
            ['Dalam limit (POST langsung)', 'BDD berhasil dicatat.'],
            ['REMOTE', 'Permintaan otorisasi BDD berhasil dikirim.'],
            ['MEJA Setuju', 'Otorisasi langsung berhasil (Setuju). BDD AKTIF.'],
          ],
        },
        {
          type: 'p',
          text: 'Sukses UI = toast res.message. Fallback error: Gagal menyimpan BDD. Server overlimit tanpa assignee: Nominal melebihi limit transaksi. Pilih tukang otor.',
        },
        {
          type: 'p',
          text: 'Judul modal: Window otor — BDD. Nominal: Rp …',
        },
        {
          type: 'ul',
          items: [
            'Info (ada kandidat): Nominal melebihi limit transaksi. Pilih tukang otor.',
            'Peringatan (kosong): Tidak ada tukang otor dengan limit BDD mencukupi. (kata BDD — beda Inventaris)',
            'Error load: Gagal memuat kandidat otor (atau pesan server).',
          ],
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Label: {fullName} ({username}). Placeholder kosong: Tidak ada tukang otor dengan limit mencukupi. Ada kandidat: User ber-hak otorisasi transaksi + limit BDD ≥ nominal. Validasi: Pilih assignee.',
            ],
            [
              'Minta Otorisasi',
              'Jalur REMOTE — assignee tanpa password. Disabled jika kandidat kosong.',
            ],
            [
              'Password login assignee',
              'Untuk otor meja. Server: Password tukang otor wajib diisi. / Password tukang otor salah.',
            ],
            [
              'Setuju',
              'Jalur MEJA — assignee + password → langsung AKTIF jika lolos. Disabled jika kandidat kosong. Blok judul: Otorisasi langsung.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Server kandidat tidak valid: User bukan kandidat otorisasi transaksi dengan limit BDD mencukupi. / User assignee tidak ditemukan.',
        },
      ],
    },
  ],
}
