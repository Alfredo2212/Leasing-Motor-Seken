import type { HelpGuide } from '../types'

/** Guide #33 — Transaksi Inventaris (Berwujud / Tidak Berwujud). */
export const INVENTARIS_GUIDE: HelpGuide = {
  id: 'inventaris',
  order: 33,
  title: 'Inventaris',
  route: '/pembukuan/inventaris',
  menuCode: 'PEMBUKUAN_INVENTARIS',
  summary:
    'Catat inventaris berwujud/tidak berwujud (amor flat), preview jadwal, simpan dengan/atau tanpa otor limit Inventaris, atau mode pengaturan by nomor AKTIF lalu Penyelesaian tanpa otor.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pembukuan/inventaris. Dibutuhkan menu PEMBUKUAN_INVENTARIS (atau akun SA). Judul: Transaksi Inventaris. Bukan menu Master Pembukuan Inventaris (/master/pembukuan/inventaris) dan bukan Laporan Inventaris.',
        },
        {
          type: 'p',
          text: 'Teks: Catat inventaris berwujud / tidak berwujud dengan amortisasi flat. Limit Inventaris Anda: kosong (semua wajib otor) — atau Rp {limitInventaris}.',
        },
        {
          type: 'ul',
          items: [
            'Tab: BERWUJUD = Berwujud. TIDAK_BERWUJUD = Tidak Berwujud. Ganti tab mengosongkan nomor/mode pengaturan dan memuat ulang opsi COA.',
            'Nomor inventaris kosong = buat baru. Isi nomor AKTIF + Cari = mode pengaturan / penyelesaian.',
            'Gate induk: Master Pembukuan → Inventaris (induk per jenis). Pesan gate di bawah.',
            'Hak kandidat otor: OTOR_TRANSAKSI + jenis limit INVENTARIS (bukan limit setoran).',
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
              'Induk jenis aktif belum lengkap, atau API opsi mengembalikan COA Belum diatur',
              'COA Belum diatur — atur induk {Berwujud|Tidak Berwujud} di Master Pembukuan → Inventaris sebelum transaksi. (warning; form create dinonaktifkan)',
            ],
            [
              'Induk lengkap',
              'COA {Berwujud|Tidak Berwujud} siap — Pair 1 Debet di bawah induk Master; Pair 1 Kredit / Pair 2 bebas (kecuali Master Transaksi). (success)',
            ],
            [
              'Mode pengaturan (override)',
              'Mode pengaturan — data terkunci. Isi keterangan penyelesaian lalu klik Penyelesaian. (info)',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat opsi selain teks exact COA Belum diatur: toast pesan server / Gagal memuat opsi COA.',
        },
      ],
    },
    {
      id: 'nomor',
      title: 'Nomor inventaris (lookup)',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Nomor inventaris',
              'Placeholder: INV00001 — kosong = buat baru. Hapus isi saat mode pengaturan → kembali mode buat baru.',
            ],
            ['Cari', 'Lookup by nomor + jenis tab aktif. Enter di input juga memicu cari.'],
            [
              'Petunjuk',
              'Isi nomor AKTIF untuk mode pengaturan / penyelesaian',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Sukses: Inventaris {nomor} dimuat (mode pengaturan). Form terisi terkunci.',
            'Kosong lalu Cari: hanya clear mode pengaturan (tanpa error).',
            'Gagal: Gagal memuat inventaris, atau pesan server (Nomor inventaris tidak ditemukan. / Nomor inventaris ini berjenis {…}, tidak sesuai tab {…} yang aktif. / Hanya inventaris berstatus AKTIF yang dapat diatur/diselesaikan. Status saat ini: {status}.).',
          ],
        },
      ],
    },
    {
      id: 'form',
      title: 'Form transaksi (AmorFlatTransaksiForm)',
      blocks: [
        {
          type: 'table',
          headers: ['Field / kontrol', 'Arti'],
          rows: [
            [
              'Keterangan',
              'Wajib (create). Maks 1000. Placeholder Uraian transaksi. Keterangan wajib diisi / Keterangan maksimal 1000 karakter.',
            ],
            [
              'Nominal',
              'Wajib bilangan bulat ≥ 2. Extra: Jadwal amortisasi = nominal − Rp1. Rp1 residual = penyisihan aset aktif. Pesan: Nominal wajib diisi / Nominal harus bilangan bulat rupiah ≥ 2 (Rp1 disisihkan sebagai penyisihan aset aktif). Placeholder Nominal (Rp).',
            ],
            [
              'Jangka waktu (bulan)',
              'Wajib 1–600. Jangka waktu wajib diisi / Jangka waktu 1–600 bulan.',
            ],
            [
              'Amor mulai',
              'Wajib. AKHIR_BULAN_INI = Akhir bulan ini. AKHIR_BULAN_BERIKUTNYA = Akhir bulan berikutnya. Default Akhir bulan ini. Extra: Setiap jatuh tempo = akhir bulan. … Amor mulai wajib dipilih. Placeholder Pilih basis bulan.',
            ],
            ['Mode amortisasi', 'Terkunci teks Amor flat (bukan select).'],
            [
              'Pair 1 Debet',
              'Wajib. Hanya leaf di bawah induk Master jenis tab. Extra: Hanya leaf di bawah induk Master untuk jenis ini. Placeholder Memuat… / Tidak ada leaf — periksa Master / Pilih COA leaf.',
            ],
            [
              'Pair 1 Kredit',
              'Wajib. Leaf bebas tanpa COA Master Transaksi (Titipan Nasabah, Kas Kasanah/Khasanah, Kas Teller). Pair 1 Kredit wajib dipilih.',
            ],
            [
              'Pair 2 Debet',
              'Wajib. Leaf bebas (sama aturan). Pair 2 Debet wajib dipilih. Divider: Pair 2 — amor (EOD per JT).',
            ],
            [
              'Pair 2 Kredit',
              'Wajib. Leaf bebas (boleh ≠ Pair 1 Debet). Pair 2 Kredit wajib dipilih.',
            ],
            [
              'Keterangan penyelesaian',
              'Hanya mode pengaturan. Wajib. Maks 1000. Placeholder Contoh: Dijual / Rusak / Hapus buku — uraikan alasan. Extra: Alasan penyelesaian … dipakai di jurnal penyelesaian saja. Keterangan penyelesaian wajib diisi / … maksimal 1000 karakter.',
            ],
            ['Preview Jadwal', 'Mode create — validasi form lalu preview estimasi.'],
            ['Lihat Jadwal', 'Mode pengaturan — jadwal tersimpan (live), tanpa watermark PREVIEW.'],
            ['Simpan', 'Mode create saja.'],
            ['Penyelesaian', 'Mode pengaturan saja (danger).'],
          ],
        },
        {
          type: 'p',
          text: 'Divider Pair 1: Pair 1 (saat otorisasi). Saat Simpan di mode pengaturan: Mode pengaturan — simpan/otorisasi dinonaktifkan. Gunakan Penyelesaian.',
        },
      ],
    },
    {
      id: 'preview',
      title: 'Modal preview / jadwal',
      blocks: [
        {
          type: 'p',
          text: 'Create: judul Preview Jadwal Inventaris — {Berwujud|Tidak Berwujud}, mode preview (watermark PREVIEW). Pengaturan: Jadwal Inventaris {nomor} — {jenis}, mode live (tag TERSIMPAN).',
        },
        {
          type: 'ul',
          items: [
            'Subtitle preview: Estimasi jadwal amortisasi flat — belum resmi sampai otorisasi dan jurnal Pair 1.',
            'Subtitle live: Jadwal amortisasi flat tersimpan. Pair 2 di-jurnal EOD per baris (POSTED).',
            'Ringkasan: Tanggal Set, Amor Mulai, Jangka Waktu, Mode, Pair 1/2 Debet & Kredit, Keterangan; KPI Nominal, Total Jadwal, Residual buku / Sudah Diamor, Sisa atau Jumlah Bulan.',
            'Kolom tabel: No., Tanggal Jatuh Tempo, Nominal (Rp); live menambah Status (POSTED/PENDING), Posted At, Jurnal bila ada.',
            'Gagal preview create: Gagal memuat preview, atau pesan server. Empty preview: Preview tidak tersedia.',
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
          text: 'needsOtor: limitInventaris null → semua wajib otor; selain itu hanya jika nominal > limit. Limit dari user.limits.limitInventaris. Kandidat: listKandidat(OTOR_TRANSAKSI, nominal, INVENTARIS).',
        },
        {
          type: 'table',
          headers: ['Hasil create', 'Pesan tipikal (res.message)'],
          rows: [
            [
              'Dalam limit (POST langsung)',
              'Inventaris berhasil dicatat. Nomor: {nomor}.',
            ],
            [
              'REMOTE',
              'Permintaan otorisasi Inventaris berhasil dikirim.',
            ],
            [
              'MEJA Setuju',
              'Otorisasi langsung berhasil (Setuju). Inventaris AKTIF. Nomor: {nomor}.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Fallback error UI: Gagal menyimpan Inventaris. Server overlimit tanpa assignee: Nominal melebihi limit transaksi. Pilih tukang otor.',
        },
        {
          type: 'p',
          text: 'Judul modal: Window otor — Inventaris {Berwujud|Tidak Berwujud}. Nominal: Rp …',
        },
        {
          type: 'ul',
          items: [
            'Info (ada kandidat): Nominal melebihi limit transaksi. Pilih tukang otor.',
            'Peringatan (kosong): Tidak ada tukang otor dengan limit Inventaris mencukupi.',
            'Error load: Gagal memuat kandidat otor (atau pesan server).',
          ],
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Label: {fullName} ({username}). Placeholder kosong: Tidak ada tukang otor dengan limit mencukupi. Ada kandidat: User ber-hak otorisasi transaksi + limit Inventaris ≥ nominal. Validasi: Pilih assignee.',
            ],
            [
              'Minta Otorisasi',
              'Jalur REMOTE — assignee tanpa password. Disabled jika kandidat kosong atau mode pengaturan.',
            ],
            [
              'Password login assignee',
              'Untuk otor meja. Server: Password tukang otor wajib diisi. / Password tukang otor salah.',
            ],
            [
              'Setuju',
              'Jalur MEJA — assignee + password → langsung AKTIF jika lolos. Disabled jika kandidat kosong.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Server kandidat tidak valid: User bukan kandidat otorisasi transaksi dengan limit Inventaris mencukupi. / User assignee tidak ditemukan.',
        },
      ],
    },
    {
      id: 'penyelesaian',
      title: 'Penyelesaian',
      blocks: [
        {
          type: 'p',
          text: 'Hanya mode pengaturan. Tanpa otorisasi. Konfirmasi modal: judul Konfirmasi penyelesaian inventaris. Isi: Nomor {nomor} — {jenis}. Nominal {Rp}. Keterangan penyelesaian: {teks}. Jurnal penyelesaian akan diposting dengan tanggal sistem bisnis. Status menjadi SELESAI (tanpa otorisasi). Sisa jadwal PENDING dibatalkan. Tindakan ini tidak dapat diulang. Tombol Ya, selesaikan (danger) / Batal.',
        },
        {
          type: 'p',
          text: 'Sukses: toast res.message (server: Inventaris {nomor} berhasil diselesaikan. Status SELESAI. Baris jadwal dibatalkan: {n}.). Form di-reset. Gagal: Gagal menyelesaikan inventaris, atau pesan server (sudah SELESAI / bukan AKTIF / tidak punya jadwal / dll.).',
        },
      ],
    },
  ],
}
