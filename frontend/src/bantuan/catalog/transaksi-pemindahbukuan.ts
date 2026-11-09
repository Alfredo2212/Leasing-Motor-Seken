import type { HelpGuide } from '../types'

/** Guide #16 — Transaksi Pemindahbukuan (`/transaksi/pemindahbukuan`). */
export const TRANSAKSI_PEMINDAHBUKUAN_GUIDE: HelpGuide = {
  id: 'transaksi-pemindahbukuan',
  order: 16,
  title: 'Transaksi Pemindahbukuan',
  route: '/transaksi/pemindahbukuan',
  menuCode: 'TRANSAKSI_PEMINDAHBUKUAN',
  summary:
    'Pindahkan saldo titipan antar dua rekening kredit aktif (sumber → tujuan) tanpa channel Tunai/Non Tunai.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/pemindahbukuan. Dibutuhkan menu TRANSAKSI_PEMINDAHBUKUAN (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Fungsi menu: memindahkan saldo titipan dari satu rekening kredit aktif ke rekening kredit aktif lain. Kedua sisi memakai COA Titipan Nasabah global yang sama — tidak ada pilihan Kas Teller atau COA bank di halaman ini.',
        },
        {
          type: 'p',
          text: 'Teks sekunder UI: Pindahkan saldo titipan antar rekening kredit aktif (COA Titipan Nasabah). Ditambah Limit Pemindahbukuan Anda (atau “kosong (semua wajib otor)”).',
        },
        {
          type: 'ul',
          items: [
            'Dependensi Master: cukup COA Titipan Nasabah di Master Transaksi (gate requireTitipanNasabahCoaId).',
            'Tidak ada strip Kas Teller / giro di halaman ini.',
            'Limit: limitPemindahbukuan. Null = semua nominal wajib otor.',
            'Kandidat otor: OTOR_TRANSAKSI + jenis PEMINDAHBUKUAN.',
          ],
        },
        {
          type: 'note',
          text: 'Tidak ada metode Tunai / Non Tunai di menu ini. Channel di laporan transaksi untuk jenis ini biasanya “Pemindahbukuan” (kode 05), bukan Tunai/Non Tunai.',
        },
      ],
    },
    {
      id: 'form-sumber',
      title: 'Rekening sumber',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'Nomor rekening sumber'],
            ['Wajib', 'Ya — Nomor rekening sumber wajib diisi'],
            [
              'Kontrol',
              'Search norek / nama / CIF min. 4 karakter, activeOnly. Extra: Cari no. rekening / nama / CIF (min. 4 karakter).',
            ],
            [
              'Setelah pilih',
              'Lookup sumber; histori di bawah diisi dari loan sumber. Tanpa norek: Rekening tidak memiliki nomor rekening kredit.',
            ],
            [
              'Clear',
              'Hapus lookup sumber + kosongkan histori.',
            ],
            [
              'Lookup gagal',
              'Toast Gagal lookup sumber (atau pesan server); histori dikosongkan.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Alert info berjudul Rekening sumber: Nasabah, Kontrak [status], Saldo titipan (tebal), Tanggal sistem (auto, read-only). Saldo titipan sumber = batas maksimal yang bisa dipindahkan.',
        },
      ],
    },
    {
      id: 'form-tujuan',
      title: 'Rekening tujuan',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'Nomor rekening tujuan'],
            ['Wajib', 'Ya — Nomor rekening tujuan wajib diisi'],
            [
              'Kontrol',
              'Search sama seperti sumber (activeOnly, min. 4 karakter).',
            ],
            [
              'Setelah pilih',
              'Lookup tujuan saja (histori tetap dari sumber). Clear tujuan tidak menghapus histori sumber.',
            ],
            [
              'Lookup gagal',
              'Gagal lookup tujuan (atau pesan server).',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Alert info berjudul Rekening tujuan: format sama (Nasabah, Kontrak, Saldo titipan, Tanggal sistem).',
        },
      ],
    },
    {
      id: 'form-nominal-ket',
      title: 'Field Nominal & Keterangan',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Nominal',
              'Wajib, InputNumber min 0,01 step 1000. Harus ≤ saldo titipan sumber. Server: Nominal harus lebih dari 0.',
            ],
            [
              'Keterangan',
              'Wajib, TextArea 2 baris maks 1000. UI & server: Keterangan wajib diisi.',
            ],
          ],
        },
      ],
    },
    {
      id: 'jurnal-hint',
      title: 'Efek pembukuan (tanpa alert metode)',
      blocks: [
        {
          type: 'p',
          text: 'Tidak ada alert Tunai/Non Tunai. Inti jurnal: mengurangi titipan sumber dan menambah titipan tujuan pada COA Titipan Nasabah yang sama (mutasi antar kontrak, bukan antar bank/kas).',
        },
        {
          type: 'ul',
          items: [
            'Saldo titipan sumber turun sebesar nominal.',
            'Saldo titipan tujuan naik sebesar nominal.',
            'Kas Teller dan COA bank tidak berubah karena transaksi ini.',
          ],
        },
      ],
    },
    {
      id: 'submit-pindahkan',
      title: 'Tombol Pindahkan & validasi',
      blocks: [
        {
          type: 'p',
          text: 'Tombol utama: Pindahkan. Urutan cek FE sebelum API:',
        },
        {
          type: 'ol',
          items: [
            'Validasi form.',
            'Keduanya sudah di-lookup — jika belum: Lookup rekening sumber dan tujuan dulu.',
            'loanContractId sumber ≠ tujuan — jika sama: Rekening sumber dan tujuan harus berbeda.',
            'Nominal ≤ saldo titipan sumber — jika tidak: Saldo titipan sumber tidak mencukupi. Saldo: Rp …, nominal: Rp ….',
            'Jika overlimit / limit null → modal otor; else create langsung.',
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan tipikal'],
          rows: [
            [
              'POSTED dalam limit',
              'Pemindahbukuan berhasil. Saldo titipan diperbarui.',
            ],
            [
              'POSTED otor meja',
              'Otorisasi langsung berhasil (Setuju). Pemindahbukuan POSTED; saldo titipan diperbarui.',
            ],
            [
              'MENUNGGU remote',
              'Permintaan otorisasi pemindahbukuan berhasil dikirim. Saldo belum berubah.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah POSTED: lookup ulang sumber & tujuan, refresh histori sumber, kosongkan nominal & keterangan. Fallback error: Gagal pemindahbukuan.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Pemindahbukuan overlimit',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Window otor — Pemindahbukuan overlimit. Ringkasan hanya Nominal (tanpa TUNAI/NON_TUNAI). Kandidat OTOR_TRANSAKSI + PEMINDAHBUKUAN.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Placeholder: User ber-hak otorisasi transaksi + limit pemindahbukuan ≥ nominal (atau teks kandidat kosong). Validasi: Pilih assignee.',
            ],
            ['Minta Otorisasi', 'REMOTE → MENUNGGU; saldo belum berubah'],
            ['Password login assignee', 'Untuk MEJA'],
            ['Setuju', 'MEJA + password → POSTED'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Toast info: Nominal melebihi limit transaksi. Pilih tukang otor.',
            'Toast warning: Tidak ada tukang otor dengan limit mencukupi.',
          ],
        },
      ],
    },
    {
      id: 'histori',
      title: 'Histori pemindahbukuan',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Histori pemindahbukuan (rekening sumber). Muncul jika lookup sumber ada. Data difilter loan sumber. Pagination 8.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Isi'],
          rows: [
            ['Tanggal', 'tanggalTransfer'],
            ['Dari', 'nomorRekeningSumber'],
            ['Ke', 'nomorRekeningTujuan'],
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
            ['Lookup rekening sumber dan tujuan dulu', 'Salah satu belum lookup'],
            ['Nomor rekening sumber wajib diisi', 'Lookup sumber kosong'],
            ['Nomor rekening tujuan wajib diisi', 'Lookup tujuan kosong'],
            ['Rekening sumber dan tujuan harus berbeda', 'Sama kontrak (FE & server)'],
            [
              'Saldo titipan sumber tidak mencukupi. Saldo: …, nominal: ….',
              'Saldo sumber kurang',
            ],
            [
              'COA Belum diatur — lengkapi COA Titipan Nasabah di Master Transaksi.',
              'Titipan global belum diisi',
            ],
            ['Kredit sudah lunas', 'Salah satu kontrak lunas'],
            [
              'Nomor rekening kredit tidak ditemukan atau belum aktif.',
              'Norek invalid / bukan ACTIVE',
            ],
            ['Nominal harus lebih dari 0.', 'Nominal tidak valid'],
            ['Keterangan wajib diisi.', 'Keterangan kosong'],
            ['Tidak ada tukang otor dengan limit mencukupi.', 'Kandidat kosong'],
            ['Gagal pemindahbukuan', 'Fallback UI'],
          ],
        },
      ],
    },
  ],
}
