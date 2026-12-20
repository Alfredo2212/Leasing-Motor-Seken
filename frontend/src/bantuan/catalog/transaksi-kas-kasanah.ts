import type { HelpGuide } from '../types'

/** Guide #19 — Transaksi Kas Kasanah (`/transaksi/kas-kasanah`). */
export const TRANSAKSI_KAS_KASANAH_GUIDE: HelpGuide = {
  id: 'transaksi-kas-kasanah',
  order: 19,
  title: 'Transaksi Kas Kasanah',
  route: '/transaksi/kas-kasanah',
  menuCode: 'TRANSAKSI_KAS_KASANAH',
  summary:
    'Mutasi kas antara Kas Kasanah dan Kas Teller: Penerimaan (ambil dari kasanah) atau Pengembalian (setor ke kasanah).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/kas-kasanah. Dibutuhkan menu TRANSAKSI_KAS_KASANAH (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Fungsi menu: memindahkan uang tunai antara Kas Kasanah home cabang user login dan Kas Teller milik user login. Tidak ada nomor rekening nasabah dan tidak ada COA bank — Kas Kasanah memakai leaf COA yang dicentang Khasanah; Kas Teller diambil dari Master Transaksi → tab Kas.',
        },
        {
          type: 'p',
          text: 'Teks sekunder halaman: Mutasi antara Kas Kasanah cabang Anda dan Kas Teller. Kas Kasanah memakai leaf COA yang dicentang Khasanah; saldo strip = home cabang Anda. Kas Teller dari Master Transaksi. Penerimaan: Dr Kas Teller / Cr Kas Kasanah. Pengembalian: sebaliknya. Limit Kas Kasanah Anda: nilai rupiah atau “kosong (semua wajib otor)”.',
        },
        {
          type: 'ul',
          items: [
            'Dua tombol aksi (bukan satu submit generik): Penerimaan dan Pengembalian.',
            'Limit: limitKasKasanah. Null = semua wajib otor.',
            'Kandidat otor: OTOR_TRANSAKSI + KAS_KASANAH.',
            'Histori: Histori Kas Kasanah hari ini (user login).',
          ],
        },
      ],
    },
    {
      id: 'jenis-jurnal',
      title: 'Penerimaan vs Pengembalian',
      blocks: [
        {
          type: 'table',
          headers: ['Jenis tombol', 'Arti operasional', 'Jurnal', 'Uang “keluar” dari'],
          rows: [
            [
              'Penerimaan',
              'Teller mengambil kas dari Kas Kasanah ke Kas Teller (isi kas teller)',
              'Debet Kas Teller / Kredit Kas Kasanah',
              'Saldo Kas Kasanah harus cukup',
            ],
            [
              'Pengembalian',
              'Teller mengembalikan kas dari Kas Teller ke Kas Kasanah',
              'Debet Kas Kasanah / Kredit Kas Teller',
              'Saldo Kas Teller harus cukup',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Kode transaksi histori: kolom Kode XX membedakan jenis (label Jenis = Penerimaan / Pengembalian).',
        },
      ],
    },
    {
      id: 'strip-saldo',
      title: 'Strip saldo',
      blocks: [
        {
          type: 'p',
          text: 'Selalu dua strip di kanan judul:',
        },
        {
          type: 'table',
          headers: ['Strip', 'Tone merah bila', 'Memblok tombol'],
          rows: [
            [
              'Saldo Kas Teller',
              'Nominal > saldo Kas Teller',
              'Pengembalian disabled',
            ],
            [
              'Saldo Kas Kasanah',
              'Nominal > saldo Kas Kasanah home cabang teller login',
              'Penerimaan disabled',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Saldo Kas Kasanah adalah slice home cabang teller yang login, bukan saldo leaf global. Dua teller di cabang yang sama berbagi satu Khasanah cabang itu. Teller cabang lain tidak melihat atau menarik saldo cabang ini. Jika Kas Teller belum di-assign atau leaf Khasanah belum dicentang, server menolak create dengan COA Belum diatur. Gagal muat: Gagal memuat saldo kas teller / Gagal memuat saldo kas kasanah.',
        },
      ],
    },
    {
      id: 'form-fields',
      title: 'Field form',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Nominal',
              'Wajib. InputNumber min 0,01 step 1000. Validasi UI: Nominal wajib diisi. Server: Nominal harus lebih dari 0.',
            ],
            [
              'Keterangan',
              'Wajib. TextArea 2 baris maks 1000. Extra: Keterangan transaksi (input Anda). Keterangan sistem dibuat otomatis di jurnal. Validasi UI: Keterangan wajib diisi.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tidak ada field norek, bank, atau picker COA di halaman ini — Kas Kasanah otomatis dari leaf Khasanah; Kas Teller dari Master Transaksi tab Kas.',
        },
      ],
    },
    {
      id: 'alert-gate',
      title: 'Alert gate saldo',
      blocks: [
        {
          type: 'p',
          text: 'Alert muncul di atas tombol jika nominal membuat salah satu/kedua sisi tidak cukup:',
        },
        {
          type: 'table',
          headers: ['Kondisi', 'Type', 'Pesan'],
          rows: [
            [
              'Hanya Kas Kasanah kurang',
              'warning',
              'Hanya dapat transaksi pengembalian ke kas kasanah',
            ],
            [
              'Hanya Kas Teller kurang',
              'warning',
              'Hanya dapat transaksi penerimaan dari kas kasanah',
            ],
            [
              'Keduanya kurang',
              'error',
              'Tidak dapat transaksi pengembalian/penerimaan karena kas teller dan kas kasanah tidak cukup',
            ],
          ],
        },
      ],
    },
    {
      id: 'submit',
      title: 'Tombol Penerimaan / Pengembalian & alur',
      blocks: [
        {
          type: 'ol',
          items: [
            'Validasi form (nominal + keterangan).',
            'assertSaldoCukup menurut jenis tombol.',
            'Jika overlimit (limit null atau nominal > limitKasKasanah) → modal otor dengan jenis yang dipilih.',
            'Jika dalam limit → create dengan jenis + nominal + keterangan.',
          ],
        },
        {
          type: 'table',
          headers: ['Gate FE saat submit', 'Pesan'],
          rows: [
            [
              'Penerimaan, Kas Kasanah kurang',
              'Saldo kas kasanah tidak mencukupi',
            ],
            [
              'Pengembalian, Kas Teller kurang',
              'Saldo kas teller anda tidak mencukupi',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan tipikal'],
          rows: [
            [
              'POSTED dalam limit',
              'Transaksi Kas Kasanah berhasil dicatat.',
            ],
            [
              'POSTED otor meja',
              'Otorisasi langsung berhasil (Setuju). Kas Kasanah POSTED.',
            ],
            [
              'MENUNGGU remote',
              'Permintaan otorisasi Kas Kasanah berhasil dikirim.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah POSTED: histori di-refresh, nominal & keterangan dikosongkan, kedua saldo di-reload. Fallback: Gagal menyimpan Kas Kasanah.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Kas Kasanah',
      blocks: [
        {
          type: 'p',
          text: 'Judul dinamis: Window otor — Kas Kasanah Penerimaan atau Window otor — Kas Kasanah Pengembalian. Ringkasan: Nominal. Kandidat: listKandidat(OTOR_TRANSAKSI, nominal, KAS_KASANAH).',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Placeholder: User ber-hak otorisasi transaksi + limit Kas Kasanah ≥ nominal. Validasi: Pilih assignee.',
            ],
            ['Minta Otorisasi', 'REMOTE → MENUNGGU'],
            ['Password login assignee', 'Untuk MEJA'],
            ['Setuju', 'MEJA + password → POSTED'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Info: Nominal melebihi limit transaksi. Pilih tukang otor.',
            'Peringatan: Tidak ada tukang otor dengan limit mencukupi.',
          ],
        },
      ],
    },
    {
      id: 'histori',
      title: 'Histori Kas Kasanah hari ini',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Histori Kas Kasanah hari ini. Pagination 8. Selalu tampil.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Isi'],
          rows: [
            ['Tanggal', 'tanggalTransaksi'],
            ['Jenis', 'Penerimaan atau Pengembalian'],
            ['Kode XX', 'Kode jenis transaksi'],
            ['Nominal', 'Rupiah'],
            ['Status', 'Status baris'],
            ['Keterangan', 'Teks'],
          ],
        },
      ],
    },
    {
      id: 'pesan-error',
      title: 'Pesan error / gate',
      blocks: [
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            ['COA Belum diatur', 'Kas Teller user belum di-assign, atau leaf Khasanah belum dicentang di COA'],
            [
              'Saldo kas kasanah tidak mencukupi',
              'Penerimaan — FE assert / alert',
            ],
            [
              'Saldo kas kasanah tidak mencukupi. Saldo: …, nominal: ….',
              'Penerimaan — gate server',
            ],
            [
              'Saldo kas teller anda tidak mencukupi',
              'Pengembalian — FE assert',
            ],
            [
              'Saldo kas teller anda tidak mencukupi. Saldo: …, nominal: ….',
              'Pengembalian — gate server tipikal',
            ],
            ['Keterangan wajib diisi.', 'Keterangan kosong (server)'],
            ['Nominal harus lebih dari 0.', 'Nominal invalid'],
            [
              'Nominal melebihi limit transaksi. Pilih tukang otor.',
              'Overlimit tanpa assignee',
            ],
            ['Tidak ada tukang otor dengan limit mencukupi.', 'Kandidat kosong'],
            ['Gagal menyimpan Kas Kasanah', 'Fallback UI'],
          ],
        },
      ],
    },
  ],
}
