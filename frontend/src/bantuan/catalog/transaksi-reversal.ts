import type { HelpGuide } from '../types'

/** Guide #21 — Reversal Transaksi (`/transaksi/reversal`). */
export const TRANSAKSI_REVERSAL_GUIDE: HelpGuide = {
  id: 'transaksi-reversal',
  order: 21,
  title: 'Reversal Transaksi',
  route: '/transaksi/reversal',
  menuCode: 'TRANSAKSI_REVERSAL',
  summary:
    'Batalkan efek jurnal dan komplemen transaksi POSTED milik Anda hari ini: cari kode 16 digit atau jenis + identifier, tinjau semua jurnal sumber, isi alasan, lalu post (otor OTOR_REVERSAL jika overlimit).',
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
          text: 'Fungsi menu: membuat transaksi Reversal (kode XX = 14) yang membalik semua jurnal sumber dan mengembalikan komplemen ke kondisi sebelum posting. Bukan edit transaksi lama — sumber tetap ada dengan status reversed, ditambah jurnal lawan.',
        },
        {
          type: 'p',
          text: 'Hanya transaksi tanggal sistem hari ini milik Anda. SA tidak mendapat pengecualian pemilik. EOD/SOD tidak di-reverse dari halaman ini. Reversal (kode 14) tidak dapat di-reversal lagi. Overlimit → window otor OTOR_REVERSAL. Limit reversal Anda: nilai atau “kosong (semua wajib otor)”.',
        },
        {
          type: 'ul',
          items: [
            'Limit: limitReversal (dibandingkan nominal limit transaksi sumber). Null = semua wajib otor.',
            'Hak otorisasi kandidat: OTOR_REVERSAL (bukan OTOR_TRANSAKSI).',
            'Tidak ada histori tabel di halaman ini — alur = cari → pilih jika ambigu → preview → konfirmasi.',
          ],
        },
      ],
    },
    {
      id: 'lookup',
      title: 'Cari transaksi sumber',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            ['Pemilih jenis', 'Teller (kode 16 digit) atau jenis non-teller.'],
            [
              'Input kode teller',
              'Hanya digit, maks 16. Placeholder: Kode transaksi (16 digit). Enter = Cari.',
            ],
            [
              'Input identifier',
              'Untuk pelunasan, dropping, persediaan, inventaris, dan BDD. Placeholder mengikuti jenis.',
            ],
            ['Tombol Cari', 'Lookup API; loading saat request.'],
          ],
        },
        {
          type: 'table',
          headers: ['Jenis', 'Identifier'],
          rows: [
            ['Teller 01–13 dan 15', 'Kode transaksi 16 digit'],
            ['Pelunasan dipercepat', 'Nomor rekening kredit atau id pelunasan'],
            ['Dropping / aktivasi', 'Nomor kontrak atau nomor rekening kredit'],
            ['Persediaan pengadaan / convert', 'Id persediaan, contoh #123'],
            ['Persediaan pengkinian / mutasi', 'Id persediaan; jika lebih dari satu posting hari ini, pilih jurnal dari daftar'],
            ['Inventaris pengadaan / penyelesaian', 'Nomor inventaris'],
            ['BDD pengadaan', 'Id BDD, contoh #45'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Kode teller kosong: Masukkan kode transaksi.',
            'Kode teller tidak 16 digit: Masukkan kode transaksi penuh (16 digit).',
            'Identifier kosong: Masukkan identifier.',
            'Jika satu identifier menghasilkan lebih dari satu posting hari ini milik Anda, daftar pilih ditampilkan. Sistem tidak mereverse yang pertama ketemu.',
            'Lookup gagal: toast error (fallback Gagal lookup transaksi).',
            'Setelah lookup: detail ditampilkan; field Alasan di-reset.',
            'Jika tidak eligible: toast warning + alert kuning memakai ineligibleReason. Detail, jurnal, komplemen, dan turunan tetap tampil.',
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
              'user transaksi / pengaju ≠ user login',
            ],
            [
              'Transaksi sudah di-reversal atau status tidak eligible.',
              'Status sumber bukan POSTED / eligible',
            ],
            [
              'Reversal hanya untuk transaksi tanggal sistem hari ini.',
              'Tanggal transaksi ≠ tanggal sistem',
            ],
            [
              'Transaksi ini sudah di-reversal atau masih menunggu otorisasi reversal.',
              'Sudah ada reversal POSTED / MENUNGGU untuk sumber yang sama',
            ],
            [
              'Tidak dapat di-reversal karena masih ada transaksi lanjutan: …',
              'Ada turunan hidup. Reverse dulu transaksi lanjutan (LIFO).',
            ],
            [
              'Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.',
              'Tidak ada jurnal sumber',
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
              'Kode teller tidak ada',
            ],
          ],
        },
      ],
    },
    {
      id: 'preview',
      title: 'Preview sebelum konfirmasi',
      blocks: [
        {
          type: 'p',
          text: 'Judul Descriptions: Detail transaksi sumber. Field yang ditampilkan: jenis, identifier, tanggal, pemilik, status, nominal limit, channel/metode, rekening, nasabah, kontrak, keterangan.',
        },
        {
          type: 'p',
          text: 'Bagian Jurnal sumber menampilkan semua journal entry sumber, masing-masing dengan baris Debet/Kredit, COA, cabang, nominal, dan keterangan. Reverse membalik setiap sisi dengan nominal sama.',
        },
        {
          type: 'p',
          text: 'Bagian Komplemen yang akan dikembalikan menampilkan aspek state: nilai sekarang → nilai setelah reverse (titipan, status unit, kontrak, jadwal, pecahan kas, dan sejenisnya).',
        },
        {
          type: 'p',
          text: 'Jika ada turunan pemblokir, daftar transaksi lanjutan ditampilkan. Reverse ditolak sampai turunan itu di-reverse dulu.',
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
              'Placeholder',
              'Alasan wajib diisi (menjadi keterangan user pada jurnal reversal)',
            ],
            [
              'Arti di jurnal',
              'Disimpan di record reversal; dipakai sebagai keterangan user pada jurnal lawan.',
            ],
            ['Validasi FE kosong', 'Alasan reversal wajib diisi.'],
            ['Validasi server', 'Alasan reversal wajib diisi.'],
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
          text: 'Tombol: Konfirmasi reversal (disabled jika tidak eligible). Create mengirim kode 16 digit untuk teller, atau jenis + identifier unik yang dipilih. Urutan:',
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
          text: 'Setelah sukses: jenis, identifier/kode, daftar kandidat, detail, dan alasan dikosongkan. Fallback: Gagal reversal.',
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
              'Nominal · Identifier sumber · (opsional) n jurnal sumber · alasan',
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
            ['Masukkan kode transaksi.', 'Cari teller tanpa kode'],
            ['Masukkan identifier.', 'Cari jenis tanpa identifier'],
            ['Alasan reversal wajib diisi.', 'Konfirmasi tanpa alasan'],
            [
              'Transaksi tidak eligible untuk reversal. / Transaksi tidak eligible.',
              'Fallback jika ineligibleReason kosong',
            ],
            ['Tidak eligible', 'Fallback alert tanpa reason'],
            [
              'Ditemukan lebih dari satu posting. Pilih salah satu dari daftar.',
              'Identifier ambigu',
            ],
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
