import type { HelpGuide } from '../types'

/** Guide #15 — Transaksi Penarikan (`/transaksi/penarikan`). */
export const TRANSAKSI_PENARIKAN_GUIDE: HelpGuide = {
  id: 'transaksi-penarikan',
  order: 15,
  title: 'Transaksi Penarikan',
  route: '/transaksi/penarikan',
  menuCode: 'TRANSAKSI_PENARIKAN',
  summary:
    'Tarik dana dari saldo titipan rekening kredit aktif ke Kas Teller (Tunai) atau COA bank (Non Tunai).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/penarikan. Dibutuhkan menu TRANSAKSI_PENARIKAN (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Fungsi menu: mengurangi saldo titipan nasabah dan mengeluarkan dana ke Kas Teller Anda (Tunai) atau ke leaf COA bank Non Tunai. Ini kebalikan arah Setoran. Tanggal memakai tanggal sistem.',
        },
        {
          type: 'p',
          text: 'Alur: lookup rekening → nominal & keterangan → COA bank opsional → cek saldo (titipan + kas/giro) → Tarik. Overlimit / limit kosong → window otor.',
        },
        {
          type: 'ul',
          items: [
            'Master Transaksi: Titipan Nasabah wajib; Tunai butuh Kas Teller user; Non Tunai butuh induk Non Tunai lengkap + leaf bank.',
            'Limit Penarikan per user (Limit Transaksi). Null = semua penarikan wajib otor.',
            'Kandidat otor: OTOR_TRANSAKSI + jenis PENARIKAN.',
          ],
        },
        {
          type: 'p',
          text: 'Teks halaman: Kosongkan bank = Penarikan Tunai (Titipan → Kas Teller); pilih bank = Non Tunai. Ditambah tampilan Limit Penarikan Anda.',
        },
      ],
    },
    {
      id: 'strip-saldo',
      title: 'Strip saldo dinamis',
      blocks: [
        {
          type: 'p',
          text: 'Strip di kanan judul berganti menurut metode (dari COA bank).',
        },
        {
          type: 'table',
          headers: ['Metode', 'Yang ditampilkan', 'Tone merah bila'],
          rows: [
            [
              'TUNAI (bank kosong)',
              'Saldo Kas Teller, atau label Tidak ada Kas Teller',
              'Tidak ada Kas Teller, atau nominal > saldo Kas Teller',
            ],
            [
              'NON_TUNAI (bank terisi)',
              'Nama/kode COA bank terpilih + saldonya (loading saat fetch)',
              'Nominal > saldo giro/bank tersebut',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat: Gagal memuat saldo kas teller / Gagal memuat saldo giro (atau pesan server). Setelah clear bank atau post sukses, strip kembali ke Kas Teller dan saldo di-refresh.',
        },
      ],
    },
    {
      id: 'form-rekening',
      title: 'Field Nomor rekening kredit',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'Nomor rekening kredit'],
            ['Wajib', 'Ya — Nomor rekening kredit wajib diisi'],
            [
              'Kontrol',
              'Search min. 4 karakter (norek / nama / CIF), hanya aktif. Extra: Cari no. rekening / nama / CIF (min. 4 karakter).',
            ],
            [
              'Pilih / clear',
              'Pilih → lookup + histori. Tanpa norek: Rekening tidak memiliki nomor rekening kredit. Clear → hapus lookup & histori.',
            ],
          ],
        },
      ],
    },
    {
      id: 'alert-lookup',
      title: 'Alert setelah lookup',
      blocks: [
        {
          type: 'p',
          text: 'Alert info berisi: Nasabah (CIF — nama), Kontrak (nomor / referensi [status]), Saldo titipan (tebal), Tanggal sistem (auto, read-only).',
        },
        {
          type: 'p',
          text: 'Saldo titipan di alert adalah batas maksimal penarikan dari sisi nasabah. Server menolak norek tidak aktif / lunas dengan pesan yang sama seperti Setoran.',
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
              'Wajib, InputNumber min 0,01 step 1000. UI: Nominal wajib diisi. Harus ≤ saldo titipan (dicek di FE & server).',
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
      id: 'metode-tunai-nontunai',
      title: 'Metode Tunai vs Non Tunai',
      blocks: [
        {
          type: 'p',
          text: 'Metode = resolve dari COA bank: null → TUNAI; terisi → NON_TUNAI. Sama pola dengan Setoran, arah jurnal dibalik.',
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA bank (opsional)',
              'Select searchable allowClear. Placeholder: Kosongkan untuk penarikan tunai. Disabled jika opsi kosong. Extra normal: Kosong = Tunai (Kas Teller). Terisi = Non Tunai (leaf dari Tabungan/Giro/Deposito). Warning: COA Belum diatur.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Kondisi', 'Metode', 'Hint alert (jika saldo OK)'],
          rows: [
            [
              'Bank kosong',
              'TUNAI',
              'Penarikan Tunai (Titipan Nasabah → Kas Teller). Posting: Debet Titipan, Kredit Kas Teller.',
            ],
            [
              'Bank terisi',
              'NON_TUNAI',
              'Penarikan Non Tunai. Posting: Debet Titipan, Kredit leaf bank.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Alert di bawah field bank berubah type error jika gate saldo gagal, dengan pesan yang sama seperti tabel gate di bawah.',
        },
      ],
    },
    {
      id: 'gate-saldo',
      title: 'Gate saldo (FE + server)',
      blocks: [
        {
          type: 'p',
          text: 'Tombol Tarik disabled selama insufficient = true. Pemeriksaan FE sebelum submit / buka otor:',
        },
        {
          type: 'table',
          headers: ['Kondisi', 'Pesan (tepat)'],
          rows: [
            [
              'Tunai & tidak ada Kas Teller',
              'Tidak ada Kas Teller',
            ],
            [
              'Tunai & nominal > saldo Kas Teller',
              'Saldo kas teller anda tidak mencukupi',
            ],
            [
              'Non Tunai & nominal > saldo giro',
              'Saldo giro tidak mencukupi',
            ],
            [
              'Nominal > saldo titipan (saat submit)',
              'Saldo titipan tidak mencukupi. Saldo: Rp …, nominal: Rp ….',
            ],
            [
              'Belum lookup',
              'Lookup rekening dulu sebelum tarik',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Server mengulang cek saldo titipan, Kas Teller, dan giro; pesan server bisa menyertakan angka saldo/nominal. Gate mapping: COA Belum diatur / lengkapi Titipan; COA bank wajib dipilih untuk penarikan non tunai.; Penarikan tunai tidak memakai COA bank.',
        },
      ],
    },
    {
      id: 'submit-tarik',
      title: 'Tombol Tarik & alur simpan',
      blocks: [
        {
          type: 'ol',
          items: [
            'Validasi form + lookup ada + saldo cukup.',
            'Jika overlimit / limit null → modal otor (setelah assert saldo).',
            'Jika dalam limit → create penarikan → POSTED.',
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan tipikal'],
          rows: [
            ['POSTED dalam limit', 'Penarikan berhasil. Saldo titipan diperbarui.'],
            [
              'POSTED otor meja',
              'Otorisasi langsung berhasil (Setuju). Penarikan POSTED; saldo titipan diperbarui.',
            ],
            [
              'MENUNGGU remote',
              'Permintaan otorisasi penarikan berhasil dikirim. Saldo belum turun.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah POSTED: refresh lookup/histori, kosongkan nominal/keterangan/bank, clear saldo giro, reload Kas Teller. Fallback error: Gagal penarikan.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Penarikan overlimit',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Window otor — Penarikan overlimit. Kandidat: OTOR_TRANSAKSI + PENARIKAN. Toast sama seperti Setoran (pilih tukang otor / tidak ada tukang otor…).',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            ['Ringkasan', 'Nominal + TUNAI/NON_TUNAI'],
            [
              'Tukang otor',
              'Wajib. Placeholder: User ber-hak otorisasi transaksi + limit penarikan ≥ nominal (atau teks kosong kandidat). Validasi: Pilih assignee.',
            ],
            ['Minta Otorisasi', 'REMOTE → MENUNGGU; saldo belum turun'],
            ['Password login assignee', 'Untuk MEJA'],
            ['Setuju', 'MEJA → password OK → POSTED'],
          ],
        },
        {
          type: 'note',
          text: 'Sebelum membuka modal dan sebelum submit otor, FE memanggil assertSaldoCukup lagi agar saldo tidak berubah di antara waktu isi form dan otor.',
        },
      ],
    },
    {
      id: 'histori',
      title: 'Histori penarikan',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Histori penarikan. Hanya setelah lookup. Pagination 8.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Isi'],
          rows: [
            ['Tanggal', 'tanggalTarik'],
            ['Metode', 'TUNAI atau NON TUNAI (TRANSFER/NON_TUNAI dinormalisasi)'],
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
            ['Lookup rekening dulu sebelum tarik', 'Tanpa lookup'],
            ['Tidak ada Kas Teller', 'Tunai tanpa mapping Kas Teller'],
            ['Saldo kas teller anda tidak mencukupi', 'Tunai, kas kurang'],
            ['Saldo giro tidak mencukupi', 'Non Tunai, bank kurang'],
            [
              'Saldo titipan tidak mencukupi. Saldo: …, nominal: ….',
              'Titipan kurang',
            ],
            ['COA Belum diatur', 'Mapping master belum siap / opsi bank kosong'],
            [
              'COA Belum diatur — lengkapi COA Titipan Nasabah di Master Transaksi.',
              'Titipan global kosong',
            ],
            ['COA bank wajib dipilih untuk penarikan non tunai.', 'Non Tunai tanpa leaf'],
            ['Penarikan tunai tidak memakai COA bank.', 'Tunai + leaf'],
            ['Kredit sudah lunas', 'Kontrak lunas'],
            ['Nominal harus lebih dari 0.', 'Nominal tidak valid'],
            ['Tidak ada tukang otor dengan limit mencukupi.', 'Kandidat kosong'],
            ['Gagal penarikan', 'Fallback UI'],
          ],
        },
      ],
    },
  ],
}
