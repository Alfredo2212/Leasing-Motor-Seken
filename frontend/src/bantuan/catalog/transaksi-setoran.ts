import type { HelpGuide } from '../types'

/** Guide #14 — Transaksi Setoran (`/transaksi/setoran`). */
export const TRANSAKSI_SETORAN_GUIDE: HelpGuide = {
  id: 'transaksi-setoran',
  order: 14,
  title: 'Transaksi Setoran',
  route: '/transaksi/setoran',
  menuCode: 'TRANSAKSI_SETORAN',
  summary:
    'Setor dana ke saldo titipan rekening kredit aktif: Tunai (Kas Teller) atau Non Tunai (COA bank).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/setoran. Dibutuhkan menu TRANSAKSI_SETORAN (atau akun SA). Path lama /teller dan beberapa stub dialihkan ke halaman ini.',
        },
        {
          type: 'p',
          text: 'Fungsi menu: menambah saldo titipan nasabah pada rekening kredit yang statusnya aktif. Dana masuk dari Kas Teller Anda (Tunai) atau dari leaf COA bank di bawah induk Non Tunai Master Transaksi (Non Tunai). Tanggal transaksi memakai tanggal sistem (otomatis, tidak diisi manual).',
        },
        {
          type: 'p',
          text: 'Alur singkat: cari & lookup rekening → isi nominal & keterangan → pilih bank (opsional) → Setor. Jika nominal melebihi Limit Setoran Anda (atau limit kosong), muncul window otorisasi.',
        },
        {
          type: 'ul',
          items: [
            'Dependensi Master Transaksi: COA Titipan Nasabah (global) wajib; Tunai butuh Kas Teller user Anda; Non Tunai butuh ketiga induk Tabungan/Giro/Deposito lengkap + leaf bank terpilih.',
            'Limit Setoran diatur di Limit Transaksi per user. Kosong (null) = semua setoran wajib otor.',
            'Hak otorisasi yang dipakai kandidat: OTOR_TRANSAKSI, jenis limit SETORAN.',
          ],
        },
        {
          type: 'p',
          text: 'Teks sekunder di halaman menampilkan Limit Setoran Anda: nilai rupiah, atau “kosong (semua wajib otor)”.',
        },
      ],
    },
    {
      id: 'strip-saldo',
      title: 'Strip Saldo Kas Teller',
      blocks: [
        {
          type: 'p',
          text: 'Di kanan judul halaman ada strip saldo. Selalu menampilkan Kas Teller user login (bukan saldo giro bank), meski metode yang dipilih Non Tunai.',
        },
        {
          type: 'table',
          headers: ['Tampilan', 'Arti'],
          rows: [
            [
              'Saldo Kas Teller + angka',
              'User sudah di-mapping Kas Teller di Master Transaksi → tab Kas. Angka = saldo net COA tersebut.',
            ],
            [
              'Tidak ada Kas Teller (tone merah)',
              'User belum punya mapping Kas Teller, atau gagal memuat. Di halaman Setoran, strip ini informatif; tombol Setor tidak di-disable hanya karena label ini. Saat submit Tunai, server tetap menolak jika Kas Teller belum lengkap (pesan COA Belum diatur).',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Pesan gagal muat strip: Gagal memuat saldo kas teller (atau pesan error dari server).',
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
            ['Wajib', 'Ya — validasi: Nomor rekening kredit wajib diisi'],
            [
              'Kontrol',
              'RekeningKreditSearchInput: ketik minimal 4 karakter untuk cari no. rekening / nama / CIF. Hanya rekening aktif (activeOnly).',
            ],
            ['Extra', 'Cari no. rekening / nama / CIF (min. 4 karakter).'],
            [
              'Setelah pilih',
              'Otomatis lookup. Jika item tidak punya norek: peringatan Rekening tidak memiliki nomor rekening kredit.',
            ],
            [
              'Clear',
              'Mengosongkan hasil lookup dan tabel histori setoran.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Lookup gagal: toast error (pesan server, fallback Gagal lookup). Lookup kosong tanpa norek: Nomor rekening kredit wajib diisi.',
        },
      ],
    },
    {
      id: 'alert-lookup',
      title: 'Alert setelah lookup berhasil',
      blocks: [
        {
          type: 'p',
          text: 'Alert biru (info) muncul di bawah field rekening jika lookup sukses. Isinya:',
        },
        {
          type: 'ul',
          items: [
            'Nasabah: CIF — nama (atau - jika kosong)',
            'Kontrak: nomor kontrak / no. referensi internal [status]',
            'Saldo titipan: nominal rupiah (tebal) — saldo sebelum setoran baru',
            'Tanggal sistem: tanggal operasional (auto, read-only)',
          ],
        },
        {
          type: 'p',
          text: 'Server menolak rekening yang tidak ditemukan, belum aktif, atau sudah lunas. Pesan umum: Nomor rekening kredit tidak ditemukan atau belum aktif. / Kredit sudah lunas.',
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
              'Wajib. InputNumber min 0,01, step 1000. Validasi UI: Nominal wajib diisi. Server: Nominal harus lebih dari 0.',
            ],
            [
              'Keterangan',
              'Wajib. TextArea 2 baris, maks 1000 karakter. Validasi UI: Keterangan wajib diisi. Server menolak string kosong setelah trim.',
            ],
          ],
        },
      ],
    },
    {
      id: 'metode-tunai-nontunai',
      title: 'Metode Tunai vs Non Tunai (COA bank)',
      blocks: [
        {
          type: 'p',
          text: 'Tidak ada dropdown “metode” terpisah. Metode dihitung dari field COA bank (opsional): kosong = TUNAI; terisi = NON_TUNAI. Nilai itu dikirim ke API sebagai metode.',
        },
        {
          type: 'table',
          headers: ['Field / kontrol', 'Keterangan'],
          rows: [
            [
              'COA bank (opsional)',
              'Select searchable, allowClear. Opsi = leaf L5 di bawah induk Non Tunai (Tabungan/Giro/Deposito) dari Master Transaksi. Label opsi: kode — nama. Placeholder: Kosongkan untuk setoran tunai. Disable jika daftar kosong.',
            ],
            [
              'Extra (normal)',
              'Kosong = Tunai (Kas Teller). Terisi = Non Tunai (leaf dari Tabungan/Giro/Deposito).',
            ],
            [
              'Extra / warning COA Belum diatur',
              'Jika opsi bank kosong atau gagal load: teks COA Belum diatur (atau pesan error server), validateStatus warning, select disabled.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Kondisi COA bank', 'Metode', 'Arti jurnal (hint UI + posting)'],
          rows: [
            [
              'Dikosongkan / clear',
              'TUNAI',
              'Alert hijau: Setoran Tunai (Kas Teller → Titipan Nasabah). Posting: Debet Kas Teller user, Kredit Titipan Nasabah. Saldo titipan naik; uang kas teller berkurang di pembukuan.',
            ],
            [
              'Satu leaf bank dipilih',
              'NON_TUNAI',
              'Alert biru: Setoran Non Tunai. Posting: Debet leaf bank terpilih, Kredit Titipan Nasabah. Tidak memakai Kas Teller sebagai sumber.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Gate server jika mapping belum siap: COA Belum diatur (Kas Teller / Non Tunai belum lengkap) atau COA Belum diatur — lengkapi COA Titipan Nasabah di Master Transaksi. Non Tunai tanpa leaf: COA bank wajib dipilih untuk setoran non tunai. Tunai dengan leaf: Setoran tunai tidak memakai COA bank.',
        },
      ],
    },
    {
      id: 'submit-setor',
      title: 'Tombol Setor & alur simpan',
      blocks: [
        {
          type: 'p',
          text: 'Tombol utama: Setor (loading saat request). Syarat sebelum kirim API:',
        },
        {
          type: 'ol',
          items: [
            'Validasi form lolos.',
            'Lookup sudah ada — jika belum: Lookup rekening dulu sebelum setor.',
            'Jika nominal > Limit Setoran (atau limit null): buka modal otor, jangan post langsung.',
            'Jika dalam limit: create setoran tanpa assignee → status POSTED jika sukses.',
          ],
        },
        {
          type: 'table',
          headers: ['Hasil sukses', 'Pesan tipikal'],
          rows: [
            [
              'POSTED (dalam limit)',
              'Setoran berhasil. Saldo titipan diperbarui.',
            ],
            [
              'POSTED (otor meja / Setuju)',
              'Otorisasi langsung berhasil (Setuju). Setoran POSTED; saldo titipan diperbarui.',
            ],
            [
              'MENUNGGU (minta otor remote)',
              'Permintaan otorisasi setoran berhasil dikirim. Saldo belum naik.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah POSTED: lookup & histori di-refresh, field nominal / keterangan / COA bank dikosongkan, saldo Kas Teller di-reload. Fallback error UI: Gagal setoran.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Setoran overlimit',
      blocks: [
        {
          type: 'p',
          text: 'Judul modal: Window otor — Setoran overlimit. Muncul jika needsOtor: limit null atau nominal > limitSetoran. Memuat kandidat via listKandidat(OTOR_TRANSAKSI, nominal, SETORAN).',
        },
        {
          type: 'ul',
          items: [
            'Info: Nominal melebihi limit transaksi. Pilih tukang otor. (jika ada kandidat)',
            'Peringatan: Tidak ada tukang otor dengan limit mencukupi. (jika daftar kosong)',
            'Error load kandidat: Gagal memuat kandidat otor (atau pesan server)',
          ],
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Ringkasan atas',
              'Nominal: Rp … · TUNAI atau NON_TUNAI',
            ],
            [
              'Tukang otor',
              'Wajib. Label opsi: nama lengkap (username). Placeholder jika kosong: Tidak ada tukang otor dengan limit mencukupi. Jika ada: User ber-hak otorisasi transaksi + limit setoran ≥ nominal. Validasi: Pilih assignee.',
            ],
            [
              'Minta Otorisasi',
              'Jalur REMOTE. Hanya assignee (tanpa password). Request status MENUNGGU; saldo belum naik. Assignee memproses di Inbox Otorisasi.',
            ],
            [
              'Password login assignee',
              'Untuk otorisasi langsung (MEJA). Input password.',
            ],
            [
              'Setuju',
              'Jalur MEJA: assignee + password → verifikasi → langsung POSTED jika password benar.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Minta Otorisasi / Setuju disabled jika tidak ada kandidat. Setelah MENUNGGU (bukan POSTED), form nominal/keterangan/bank dikosongkan tanpa refresh saldo penuh seperti POSTED.',
        },
      ],
    },
    {
      id: 'histori',
      title: 'Histori setoran',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Histori setoran. Muncul hanya setelah lookup sukses. Data per loanContractId hasil lookup. Pagination 8 baris/halaman.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Isi'],
          rows: [
            ['Tanggal', 'tanggalSetor'],
            [
              'Metode',
              'TUNAI tetap TUNAI; NON_TUNAI atau TRANSFER ditampilkan NON TUNAI',
            ],
            ['Nominal', 'Rupiah, rata kanan'],
            ['Status', 'Status baris (mis. POSTED / terkait otor)'],
            ['Keterangan', 'Teks keterangan transaksi'],
          ],
        },
      ],
    },
    {
      id: 'pesan-error',
      title: 'Pesan error / gate yang sering muncul',
      blocks: [
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            ['Lookup rekening dulu sebelum setor', 'Setor tanpa lookup'],
            ['Nomor rekening kredit wajib diisi', 'Lookup/cari tanpa norek'],
            ['Rekening tidak memiliki nomor rekening kredit', 'Item search tanpa norek'],
            [
              'Nomor rekening kredit tidak ditemukan atau belum aktif.',
              'Norek tidak valid / bukan ACTIVE',
            ],
            ['Kredit sudah lunas', 'Kontrak PAID_OFF'],
            ['COA Belum diatur', 'Kas Teller / Non Tunai / opsi bank belum siap'],
            [
              'COA Belum diatur — lengkapi COA Titipan Nasabah di Master Transaksi.',
              'Titipan global belum diisi',
            ],
            ['COA bank wajib dipilih untuk setoran non tunai.', 'Metode Non Tunai tanpa leaf'],
            ['Setoran tunai tidak memakai COA bank.', 'Metode Tunai tapi kirim leaf bank'],
            ['Keterangan wajib diisi.', 'Keterangan kosong'],
            ['Nominal harus lebih dari 0.', 'Nominal ≤ 0'],
            [
              'Nominal melebihi limit transaksi. Pilih tukang otor.',
              'Overlimit tanpa assignee (server)',
            ],
            ['Tidak ada tukang otor dengan limit mencukupi.', 'Kandidat kosong'],
            ['Gagal setoran / Gagal lookup / …', 'Fallback UI jika server tanpa message'],
          ],
        },
      ],
    },
  ],
}
