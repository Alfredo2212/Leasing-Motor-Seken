import type { HelpGuide } from '../types'

/** Guide #19 — Transaksi Kas Kasanah (`/transaksi/kas-kasanah`). */
export const TRANSAKSI_KAS_KASANAH_GUIDE: HelpGuide = {
  id: 'transaksi-kas-kasanah',
  order: 19,
  title: 'Transaksi Kas Kasanah',
  route: '/transaksi/kas-kasanah',
  menuCode: 'TRANSAKSI_KAS_KASANAH',
  summary:
    'Mutasi kas antara Kas Kasanah dan Kas Teller lewat pecahan denominasi: Penerimaan (ambil dari vault) atau Pengembalian (setor ke vault).',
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
          text: 'Fungsi menu: memindahkan uang tunai antara Kas Kasanah home cabang user login dan Kas Teller milik user login. Input nominal dihapus — Nominal = label total pecahan yang diisi. Tidak ada nomor rekening nasabah dan tidak ada COA bank — Kas Kasanah memakai leaf COA yang dicentang Khasanah; Kas Teller dari Master Transaksi → tab Kas.',
        },
        {
          type: 'p',
          text: 'Teks sekunder halaman: Mutasi antara Kas Kasanah cabang Anda dan Kas Teller. Nominal dihitung dari pecahan. Penerimaan: Dr Kas Teller / Cr Kas Kasanah. Pengembalian: sebaliknya. Limit Kas Kasanah Anda: nilai rupiah atau “kosong (semua wajib otor)”.',
        },
        {
          type: 'ul',
          items: [
            'Dua tombol aksi (nama tetap): Penerimaan dan Pengembalian.',
            'Isi qty pecahan; Nominal tampil sebagai label total.',
            'Tabel referensi vault home cabang di bawah tombol (tidak bisa lihat cabang lain).',
            'Limit: limitKasKasanah. Null = semua wajib otor. Kandidat otor: OTOR_TRANSAKSI + KAS_KASANAH.',
            'Histori Kas Kasanah hari ini (user login) tetap nominal saja — tidak diubah.',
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
      id: 'form-denominasi',
      title: 'Input denominasi & keterangan',
      blocks: [
        {
          type: 'p',
          text: 'Tabel pecahan global dengan input qty per baris. Nominal = Σ (qty × pecahan) ditampilkan sebagai label (bukan input). Keterangan tetap wajib.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Qty pecahan',
              'InputNumber integer ≥ 0. Penerimaan: vault harus punya qty cukup; jika kurang → warning merah “Jumlah denominasi tidak valid” dan baris pecahan itu merah.',
            ],
            [
              'Nominal (label)',
              'Total otomatis dari pecahan. Tombol disabled jika total ≤ 0.',
            ],
            [
              'Keterangan',
              'Wajib. TextArea 2 baris maks 1000. Extra: Keterangan transaksi (input Anda). Keterangan sistem dibuat otomatis di jurnal.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Pengembalian: cek saldo rupiah Kas Teller saja; pecahan yang diisi masuk ke vault cabang (pecahan teller tidak dicek).',
            'Jika saldo vault = 0 dan qty semua 0: sah untuk state vault; transaksi baru tetap butuh qty > 0.',
            'Jika saldo vault > 0 tetapi total denominasi vault ≠ saldo: blok transaksi sampai Set Denominasi di Master Transaksi klop.',
            'Pending otor Kas Kasanah MENUNGGU di cabang home = hard block transaksi baru di cabang itu.',
          ],
        },
      ],
    },
    {
      id: 'referensi-vault',
      title: 'Tabel referensi vault home',
      blocks: [
        {
          type: 'p',
          text: 'Di bawah tombol Penerimaan/Pengembalian: tabel kecil “Referensi vault cabang XXX” — qty Kas Kasanah home cabang user login. Tidak menampilkan vault cabang lain. Kolom: Pecahan, Qty vault, Nilai (+ total).',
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
            'Validasi form (keterangan) + qty pecahan (nominal label > 0).',
            'Penerimaan: cek pecahan vault cukup; Pengembalian: cek saldo Kas Teller cukup.',
            'Jika overlimit (limit null atau nominal > limitKasKasanah) → modal otor dengan jenis yang dipilih.',
            'Jika dalam limit → create dengan jenis + items denominasi + keterangan (nominal dihitung server dari pecahan).',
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
