import type { HelpGuide } from '../types'

/** Guide #21 — Reversal Transaksi (`/transaksi/reversal`). */
export const TRANSAKSI_REVERSAL_GUIDE: HelpGuide = {
  id: 'transaksi-reversal',
  order: 21,
  title: 'Reversal Transaksi',
  route: '/transaksi/reversal',
  menuCode: 'TRANSAKSI_REVERSAL',
  summary:
    'Batalkan efek jurnal transaksi POSTED milik Anda hari ini: lookup kode 16 digit, isi alasan, lalu post (otor OTOR_REVERSAL jika overlimit).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/reversal. Dibutuhkan menu TRANSAKSI_REVERSAL (atau akun SA). Path stub lama dialihkan ke halaman ini.',
        },
        {
          type: 'p',
          text: 'Fungsi menu: membuat transaksi Reversal (kode XX = 14) yang membalik sisi jurnal transaksi sumber. Setelah POSTED, efek saldo/titipan sumber dibatalkan. Bukan edit transaksi lama — sumber tetap ada, ditambah jurnal lawan.',
        },
        {
          type: 'p',
          text: 'Teks sekunder: Masukkan kode transaksi penuh (16 digit). Hanya transaksi POSTED tanggal sistem hari ini milik Anda. Reversal Inventaris/BDD memakai jenis + identifier dan belum tersedia di lookup kode halaman ini. Reversal (kode 14) tidak dapat di-reversal lagi. Overlimit → window otor OTOR_REVERSAL. Limit reversal Anda: nilai atau “kosong (semua wajib otor)”.',
        },
        {
          type: 'ul',
          items: [
            'Limit: limitReversal (dibandingkan nominal transaksi sumber). Null = semua wajib otor.',
            'Hak otorisasi kandidat: OTOR_REVERSAL (bukan OTOR_TRANSAKSI).',
            'Tidak ada histori tabel di halaman ini — alur = cari → preview → konfirmasi.',
          ],
        },
      ],
    },
    {
      id: 'lookup',
      title: 'Cari kode transaksi',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Input kode',
              'Hanya digit, maks 16. Placeholder: Kode transaksi (16 digit). Enter = Cari.',
            ],
            ['Tombol Cari', 'Lookup API; loading saat request.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Kode kosong: Masukkan kode transaksi.',
            'Lookup gagal: toast error (fallback Gagal lookup transaksi).',
            'Setelah lookup: detail ditampilkan; field Alasan di-reset.',
            'Jika tidak eligible: toast warning + alert kuning memakai ineligibleReason.',
          ],
        },
      ],
    },
    {
      id: 'eligible',
      title: 'Kapan eligible vs ineligible',
      blocks: [
        {
          type: 'p',
          text: 'Lookup bisa sukses menemukan transaksi tetapi eligible = false. Alasan umum (teks exact dari server):',
        },
        {
          type: 'table',
          headers: ['ineligibleReason / error', 'Arti'],
          rows: [
            [
              'Hanya transaksi milik Anda yang dapat di-reversal.',
              'userTransaksi ≠ user login',
            ],
            [
              'Transaksi sudah di-reversal atau status tidak eligible.',
              'Status sumber bukan POSTED',
            ],
            [
              'Reversal hanya untuk transaksi tanggal sistem hari ini.',
              'Tanggal transaksi ≠ tanggal sistem',
            ],
            [
              'Transaksi tidak punya kode; tidak dapat di-reversal.',
              'Kode kosong di sumber',
            ],
            [
              'Transaksi ini sudah di-reversal atau masih menunggu otorisasi reversal.',
              'Sudah ada reversal POSTED / MENUNGGU untuk sumber yang sama',
            ],
            [
              'Baris Ledger Lokal sumber tidak lengkap; tidak bisa mirror jurnal.',
              'Sumber Ledger tanpa lines',
            ],
            [
              'Baris Ledger Lokal sumber harus punya Debet dan Kredit; tidak bisa mirror jurnal.',
              'Lines tidak punya kedua sisi',
            ],
            [
              'Baris Ledger Lokal sumber tidak seimbang (Σ Debet ≠ Σ Kredit); tidak bisa mirror jurnal.',
              'Lines sumber tidak klop',
            ],
            [
              'Snapshot COA transaksi sumber tidak lengkap; tidak bisa mirror jurnal.',
              'coaDebit/coaCredit hilang (transaksi 2-sisi)',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Error throw (bukan sekadar ineligible)', 'Kapan'],
          rows: [
            [
              'Transaksi Reversal (kode 14) tidak dapat di-reversal lagi.',
              'Kode yang dicari sendiri adalah reversal',
            ],
            [
              'Jenis transaksi (XX=…) tidak dapat di-reversal.',
              'Jenis XX di luar daftar sumber reversible',
            ],
            [
              'Transaksi dengan kode tersebut tidak ditemukan. Pastikan kode benar dan transaksi sudah POSTED.',
              'Kode tidak ada',
            ],
          ],
        },
      ],
    },
    {
      id: 'preview',
      title: 'Detail transaksi sumber',
      blocks: [
        {
          type: 'p',
          text: 'Judul Descriptions: Detail transaksi sumber. Field yang ditampilkan:',
        },
        {
          type: 'table',
          headers: ['Label', 'Isi'],
          rows: [
            ['Kode', 'kodeTransaksi penuh'],
            ['Jenis', 'txnCode — txnLabel'],
            ['Tanggal', 'tanggalTransaksi'],
            ['Status', 'status sumber'],
            ['Nominal', 'Rupiah'],
            ['Channel / metode', 'atau -'],
            ['No. rekening', 'atau -'],
            ['Rekening sumber / tujuan', 'untuk transfer dll., atau -'],
            ['Nasabah', 'CIF — nama'],
            ['Kontrak', 'nomor kontrak atau -'],
            [
              'Jurnal sumber (multi)',
              'Jika ada lines: Multi-line (n baris) — semua baris akan di-reversal (sisi dibalik)',
            ],
            [
              'COA Debit / Kredit',
              'Jika bukan multi-line: id Debet / Kredit',
            ],
            ['Keterangan transaksi', 'Keterangan sumber'],
            ['ID user', 'userTransaksiId'],
          ],
        },
        {
          type: 'p',
          text: 'Jika multi-line (Ledger Lokal): tabel baris # · Sisi (Debet/Kredit) · COA ID · Nominal · Keterangan. Reversal akan membalik setiap sisi (Debet↔Kredit) dengan nominal sama.',
        },
      ],
    },
    {
      id: 'alasan',
      title: 'Field Alasan reversal',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'Alasan reversal (required)'],
            [
              'Kontrol',
              'TextArea 3 baris maks 1000. Disabled jika tidak eligible.',
            ],
            [
              'Placeholder (multi-line)',
              'Alasan wajib — diterapkan sebagai keterangan user pada setiap baris jurnal reversal',
            ],
            [
              'Placeholder (2-sisi)',
              'Alasan wajib diisi (menjadi keterangan transaksi di jurnal reversal)',
            ],
            [
              'Arti di jurnal',
              'Disimpan di record reversal; dipakai sebagai keterangan user pada jurnal lawan (bukan menyalin keterangan sumber mentah saja).',
            ],
            [
              'Validasi FE kosong',
              'Alasan reversal wajib diisi.',
            ],
            [
              'Validasi server',
              'Alasan reversal wajib diisi.',
            ],
          ],
        },
      ],
    },
    {
      id: 'submit',
      title: 'Tombol Konfirmasi reversal',
      blocks: [
        {
          type: 'p',
          text: 'Tombol: Konfirmasi reversal (disabled jika tidak eligible). Urutan:',
        },
        {
          type: 'ol',
          items: [
            'Alasan wajib (trim).',
            'Detail harus eligible.',
            'Jika needsOtor(limitReversal, nominal) → modal otor; else create langsung.',
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan tipikal'],
          rows: [
            [
              'POSTED dalam limit',
              'Reversal berhasil. Efek transaksi sumber dibatalkan. + Kode bukti: {kodeReversal} (jika ada)',
            ],
            [
              'POSTED otor meja',
              'Otorisasi langsung berhasil (Setuju). Reversal POSTED. + Kode bukti jika ada',
            ],
            [
              'MENUNGGU remote',
              'Permintaan otorisasi reversal berhasil dikirim. Efek belum diterapkan. + Kode bukti pending jika ada',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah sukses: detail, alasan, dan input kode dikosongkan. Fallback: Gagal reversal.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Reversal overlimit',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Window otor — Reversal overlimit. Kandidat: listKandidat(OTOR_REVERSAL, nominal) — tanpa limitJenis SETORAN/BIAYA; hak khusus reversal. Info: Nominal melebihi limit reversal. Pilih tukang otor.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Ringkasan',
              'Nominal · Kode sumber · (opsional) n baris jurnal jika multi-line',
            ],
            [
              'Tukang otor',
              'Wajib. Placeholder: User ber-HAK OTOR_REVERSAL + limit ≥ nominal. Validasi: Pilih assignee.',
            ],
            ['Minta Otorisasi', 'REMOTE → MENUNGGU (efek belum diterapkan)'],
            ['Password login assignee', 'Untuk MEJA'],
            ['Setuju', 'MEJA + password → POSTED'],
          ],
        },
      ],
    },
    {
      id: 'pesan-error',
      title: 'Pesan error / gate lain',
      blocks: [
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            ['Masukkan kode transaksi.', 'Cari tanpa kode'],
            ['Alasan reversal wajib diisi.', 'Konfirmasi tanpa alasan'],
            [
              'Transaksi tidak eligible untuk reversal. / Transaksi tidak eligible.',
              'Fallback jika ineligibleReason kosong',
            ],
            ['Tidak eligible', 'Fallback alert tanpa reason'],
            [
              'Tidak ada tukang otor dengan limit mencukupi.',
              'Kandidat OTOR_REVERSAL kosong',
            ],
            [
              'User bukan kandidat otorisasi OTOR_REVERSAL dengan limit mencukupi.',
              'Assignee tidak valid (server)',
            ],
            ['Gagal lookup transaksi / Gagal reversal', 'Fallback UI'],
          ],
        },
      ],
    },
  ],
}
