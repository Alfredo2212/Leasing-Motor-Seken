import type { HelpGuide } from '../types'

/** Guide #20 — Transaksi Ledger Lokal (`/transaksi/ledger-lokal`). */
export const TRANSAKSI_LEDGER_LOKAL_GUIDE: HelpGuide = {
  id: 'transaksi-ledger-lokal',
  order: 20,
  title: 'Transaksi Ledger Lokal',
  route: '/transaksi/ledger-lokal',
  menuCode: 'TRANSAKSI_LEDGER_LOKAL',
  summary:
    'Jurnal lokal multi Debet / multi Kredit pada COA leaf: harus klop, dengan opsi buka/tutup Tabungan-Giro, penempatan/pencairan Deposito, dan jual tunai kendaraan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/ledger-lokal. Dibutuhkan menu TRANSAKSI_LEDGER_LOKAL (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Fungsi menu: membuat jurnal multi-baris di pembukuan lokal (kode transaksi 15*). Anda menyusun satu atau lebih baris Debet dan satu atau lebih baris Kredit. Total Debet harus sama Total Kredit (klop) dan keduanya > 0. Ini bukan menu Setoran/Penarikan titipan nasabah — mutasi langsung ke saldo COA leaf yang dipilih.',
        },
        {
          type: 'p',
          text: 'Teks sekunder: Jurnal lokal multi Debet / multi Kredit pada COA leaf aktif. Hanya entry jurnal (saldo COA ikut bergeser). Kode transaksi 15*. Limit Ledger Anda: nilai atau “kosong (semua wajib otor)”.',
        },
        {
          type: 'ul',
          items: [
            'Limit: limitLedger (dibandingkan dengan total Debet). Null = semua wajib otor.',
            'Kandidat otor: OTOR_TRANSAKSI + LEDGER.',
            'Tombol Posting disabled sampai form “siap” (klop + baris lengkap + tanpa saldo negatif + tanpa duplikat pencairan atau unit jual).',
            'Jika baris memakai lebih dari satu cabang, sistem menyisipkan RAK cabang lawan otomatis. Debet RAK selalu aktiva, kredit RAK selalu passiva. Leaf RAK tidak boleh dipilih manual.',
          ],
        },
      ],
    },
    {
      id: 'strip-saldo',
      title: 'Strip saldo per COA',
      blocks: [
        {
          type: 'p',
          text: 'Sebelum ada COA terpilih: strip menampilkan Saldo Kas Teller (atau Tidak ada Kas Teller — tone merah). Setelah satu/lebih COA dipilih di baris Debet/Kredit: strip diganti daftar unik COA tersebut (nama + saldo).',
        },
        {
          type: 'table',
          headers: ['Indikator', 'Arti'],
          rows: [
            [
              'Tone merah pada strip COA',
              'Mutasi Debet+Kredit pada COA itu akan membuat saldo negatif menurut wouldGoNegative (nature kode COA). Tidak berlaku jika leaf dicentang Allow Negative Saldo.',
            ],
            [
              'Teks *Saldo tidak cukup',
              'Muncul di bawah strip jika ada minimal satu COA insufficient yang tidak dicentang Allow Negative Saldo — tombol Posting disabled. COA yang dicentang tetap bisa diposting menjadi jurnal.',
            ],
          ],
        },
      ],
    },
    {
      id: 'baris-debet-kredit',
      title: 'Baris Debet & Kredit',
      blocks: [
        {
          type: 'p',
          text: 'Dua blok: Debet dan Kredit. Masing-masing Form.List: default 1 baris kosong. Tombol dashed: Tambah baris Debet / Tambah baris Kredit. Hapus disabled jika tinggal 1 baris di sisi itu.',
        },
        {
          type: 'table',
          headers: ['Field baris', 'Keterangan'],
          rows: [
            [
              'COA',
              'Wajib. Select searchable leaf aktif. Placeholder: Pilih COA leaf. Validasi: COA wajib dipilih. On change: reset field khusus Tabungan/Giro/Deposito; di Kredit juga reset nominal (karena pencairan mengunci nominal).',
            ],
            [
              'Nominal',
              'Wajib, min 0,01 step 1000 precision 2. Placeholder: Nominal. Saat pencairan Deposito + deposito dipilih: disabled & terkunci ke nominal penempatan.',
            ],
            [
              'Keterangan',
              'Wajib per baris, maks 1000. Placeholder: Keterangan baris. Tidak boleh string kosong setelah trim.',
            ],
            ['Hapus', 'Link danger; disabled jika sisi hanya punya 1 baris.'],
          ],
        },
        {
          type: 'p',
          text: 'Di bawah kedua blok: Total Debet · Total Kredit, plus status balance.',
        },
        {
          type: 'table',
          headers: ['Label status', 'Arti'],
          rows: [
            ['Balance!', 'Σ Debet = Σ Kredit dan keduanya > 0 (hijau)'],
            ['Debet kurang Rp …', 'Σ Debet < Σ Kredit'],
            ['Kredit kurang Rp …', 'Σ Kredit < Σ Debet'],
            ['Isi nominal Debet dan Kredit', 'Salah satu/kedua sisi masih 0'],
          ],
        },
        {
          type: 'note',
          text: 'Pembulatan nominal FE/BE: HALF_UP scale 2 per nilai lalu dijumlah — mencegah “klop palsu” karena floating point.',
        },
      ],
    },
    {
      id: 'coa-picker-gate',
      title: 'COA yang boleh dipilih',
      blocks: [
        {
          type: 'p',
          text: 'Opsi dari API leaf Ledger Lokal, lalu FE menyembunyikan leaf Laba/Rugi Tahun Berjalan & Tahun Lalu. Backend picker juga menyembunyikan:',
        },
        {
          type: 'ul',
          items: [
            'COA Titipan Nasabah global (Master Transaksi) — tidak boleh di Ledger Lokal.',
            'Kas Teller milik teller lain (sibling/assign orang lain).',
            'Leaf Khasanah (Kas Kasanah) — hanya boleh dipakai di Transaksi Kas Kasanah.',
          ],
        },
        {
          type: 'table',
          headers: ['Pesan server jika tetap dikirim', 'Kapan'],
          rows: [
            [
              'COA Titipan Nasabah tidak dapat dipilih di Ledger Lokal.',
              'Leaf Titipan lolos UI / diubah manual',
            ],
            [
              'COA Kas Teller milik teller lain tidak dapat dipilih.',
              'Leaf Kas Teller orang lain',
            ],
            [
              'COA Khasanah hanya dapat digunakan di Transaksi Kas Kasanah.',
              'Leaf Khasanah lolos UI / diubah manual',
            ],
          ],
        },
      ],
    },
    {
      id: 'flag-demand',
      title: 'Pembukaan & penutupan Tabungan / Giro',
      blocks: [
        {
          type: 'p',
          text: 'Saat COA dipilih, FE memuat demand-hint. Panel khusus muncul hanya jika leaf di bawah Tabungan/Giro (bukan Deposito):',
        },
        {
          type: 'table',
          headers: ['Kondisi UI', 'Panel / kontrol', 'Arti'],
          rows: [
            [
              'Baris Debet + leaf Tabungan/Giro + belum ada rekening AKTIF',
              'Pembukaan rekening Tabungan / Giro — field Nomor rekening + Bunga % p.a. Hint: Cabang baris Debet = cabang kartu Rincian ABA.',
              'Jurnal Debet ini sekaligus membuka rekening demand-deposit baru di Rincian ABA. Cap cabang kartu = Cabang baris Debet (sumber dana Kredit boleh beda).',
            ],
            [
              'Baris Kredit + leaf Tabungan/Giro + ada AKTIF + nominal Kredit = saldo COA',
              'Checkbox: Penutupan rekening Tabungan/Giro (saldo COA Rp …)',
              'Opsional: centang untuk menutup rekening. Checkbox hilang otomatis jika nominal ≠ saldo.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Pembukaan: nomor rekening & bunga wajib; norek unik dalam leaf.',
            'Cabang baris Debet = cabang pemilik kartu Rincian ABA; baris Kredit (sumber dana) boleh cabang lain.',
            'Tidak boleh membuka rekening jenis yang sama (leaf sama) lebih dari sekali dalam satu jurnal.',
            'Penutupan hanya di Kredit; tidak boleh digabung dengan baris lain pada COA yang sama; nominal harus = saldo COA.',
          ],
        },
      ],
    },
    {
      id: 'flag-deposito',
      title: 'Penempatan & pencairan Deposito',
      blocks: [
        {
          type: 'p',
          text: 'Saat COA leaf di bawah induk Deposito, FE memuat deposito-hint. Aturan Tabungan/Giro tidak digabung di leaf yang sama.',
        },
        {
          type: 'table',
          headers: ['Sisi', 'Panel', 'Field wajib / perilaku'],
          rows: [
            [
              'Debet + leaf Deposito',
              'Penempatan Deposito',
              'Nomor rekening deposito, Bunga % p.a., Jangka waktu (bulan) min 1, Tanggal buka. Preview: Jatuh tempo (otomatis) = tanggal buka + jangka bulan. Cap cabang kartu = Cabang baris Debet.',
            ],
            [
              'Kredit + leaf Deposito',
              'Pencairan Deposito',
              'Pilih Deposito AKTIF (label: norek — nominal). Nominal Kredit terkunci ke nominal penempatan. Opsi yang sudah dipakai baris Kredit lain di-disable.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah pilih pencairan, detail tampil: No Rek, Nominal, Bunga, Jangka, Tgl buka, Jatuh tempo + teks: Nominal Kredit terkunci ke nominal penempatan. Placeholder kosong: Tidak ada Deposito AKTIF pada leaf ini.',
        },
        {
          type: 'p',
          text: 'FE + server menolak: Deposito yang sama tidak boleh dicairkan lebih dari sekali dalam satu jurnal.',
        },
      ],
    },
    {
      id: 'jual-kendaraan',
      title: 'Jual tunai kendaraan',
      blocks: [
        {
          type: 'p',
          text: 'Kredit pada leaf di bawah induk Persediaan Kendaraan memuat persediaan-hint dan menampilkan pemilih satu motor AKTIF. Memilih unit mengunci nominal ke harga buku dan kode cabang baris ke cabang unit. Sisi Debet pada leaf yang sama tidak menampilkan pemilih; server menolak pendebetan dan pesannya tampil apa adanya.',
        },
        {
          type: 'ul',
          items: [
            'Beberapa motor dalam satu jurnal boleh, tiap unit paling sekali. Unit yang sama pada dua baris Kredit ditolak di form sebelum submit.',
            'Laba atau rugi tidak disisipkan otomatis. User menambah Kredit pendapatan atau Debet beban sampai total seimbang. Jual pas harga buku: Debet kas = Kredit persediaan.',
            'Otorisasi tetap limit Ledger Lokal (OTOR_TRANSAKSI pada total Debet). Status TERJUAL ditulis saat posting final.',
            'Pratinjau otor menandai baris itu: Jual unit #id. Histori hari ini menandai baris bila respons membawa persediaanId.',
          ],
        },
      ],
    },
    {
      id: 'submit',
      title: 'Tombol Posting & alur',
      blocks: [
        {
          type: 'p',
          text: 'Tombol: Posting. formReady = Balance! + semua baris lengkap (termasuk field buka/tutup/deposito/jual unit) + tidak ada COA insufficient (kecuali leaf dicentang Allow Negative Saldo) + tidak ada duplikat pencairan atau unit jual.',
        },
        {
          type: 'ol',
          items: [
            'Validasi form Ant Design.',
            'Cek duplikat pencairan, duplikat unit jual, & insufficient (jika ada COA tanpa centang Allow Negative Saldo, stop).',
            'Bangun payload lines (side D/C + coa + nominal + keterangan + flag ABA).',
            'Jika total > limitLedger atau limit null → modal otor; else create.',
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan tipikal'],
          rows: [
            [
              'POSTED dalam limit',
              'Transaksi Ledger Lokal berhasil dicatat.',
            ],
            [
              'POSTED otor meja',
              'Otorisasi langsung berhasil (Setuju). Ledger Lokal POSTED.',
            ],
            [
              'MENUNGGU remote',
              'Permintaan otorisasi Ledger Lokal berhasil dikirim.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah POSTED: histori refresh, form kembali 1 baris Debet + 1 baris Kredit kosong, hint/saldo COA di-reset. Fallback: Gagal menyimpan Ledger Lokal. FE juga bisa: Jumlah Debet dan Kredit harus sama dan lebih dari 0.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Ledger Lokal',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Window otor — Ledger Lokal. Lebar modal lebih besar karena ada preview baris. Info: Total melebihi limit transaksi. Pilih tukang otor. Kandidat: OTOR_TRANSAKSI + LEDGER (nominal = total).',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Ringkasan',
              'Total + Limit Ledger Anda (atau kosong (wajib otor))',
            ],
            [
              'Tabel preview',
              'Sisi · COA · Nominal · Keterangan · ABA (marker: Buka norek / Penutupan / Penempatan norek / Pencairan #id / Jual unit #id / -)',
            ],
            [
              'Tukang otor',
              'Wajib. Placeholder: User ber-hak otorisasi transaksi + limit Ledger ≥ total',
            ],
            ['Minta Otorisasi', 'REMOTE → MENUNGGU'],
            ['Password login assignee', 'Untuk MEJA'],
            ['Setuju', 'MEJA + password → POSTED'],
          ],
        },
      ],
    },
    {
      id: 'histori',
      title: 'Histori Ledger Lokal hari ini',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Histori Ledger Lokal hari ini. Pagination 8. Expandable: klik baris untuk lihat detail jurnal.',
        },
        {
          type: 'table',
          headers: ['Kolom utama', 'Isi'],
          rows: [
            ['Tanggal', 'tanggalTransaksi'],
            ['Kode', 'kodeTransaksi (copyable) atau -'],
            ['Total', 'Nominal total rupiah'],
            ['Status', 'Status baris'],
            ['Ringkas', 'nD/mK — jumlah baris Debet / Kredit'],
          ],
        },
        {
          type: 'p',
          text: 'Expand: # · Sisi (Debet/Kredit) · COA · Nominal · Keterangan.',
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
            [
              'Jumlah Debet dan Kredit harus sama dan lebih dari 0',
              'FE submit tanpa klop / total 0',
            ],
            [
              'Total Debet dan Kredit harus sama dan lebih dari 0.',
              'Server — total tidak seimbang',
            ],
            [
              'Minimal satu baris Debet dan satu baris Kredit.',
              'Server — sisi kosong',
            ],
            [
              'COA Titipan Nasabah tidak dapat dipilih di Ledger Lokal.',
              'Leaf Titipan',
            ],
            [
              'COA Kas Teller milik teller lain tidak dapat dipilih.',
              'Kas Teller orang lain',
            ],
            [
              'Deposito yang sama tidak boleh dicairkan lebih dari sekali dalam satu jurnal.',
              'Duplikat rincianAbaId di Kredit',
            ],
            [
              'Unit yang sama tidak boleh dijual lebih dari sekali dalam satu jurnal.',
              'Duplikat persediaanId di Kredit',
            ],
            [
              'Baris Debet ke-n: Nomor rekening wajib diisi (Transaksi Pembukaan Rekening …).',
              'Pembukaan tanpa norek',
            ],
            [
              'Baris Debet ke-n: Bunga (% p.a.) wajib diisi (Transaksi Pembukaan Rekening …).',
              'Pembukaan tanpa bunga',
            ],
            [
              'Baris Kredit ke-n: Penutupan Rekening hanya jika nominal Kredit sama dengan saldo COA.',
              'Centang tutup tapi nominal ≠ saldo',
            ],
            [
              'Baris Debet ke-n: Nomor rekening wajib diisi (Penempatan Deposito).',
              'Penempatan tanpa norek',
            ],
            [
              'Nominal harus lebih dari 0.',
              'Nominal invalid',
            ],
            [
              'Tidak ada tukang otor dengan limit mencukupi.',
              'Kandidat kosong',
            ],
            [
              'Gagal menyimpan Ledger Lokal / Gagal memuat daftar COA leaf / Gagal memuat hint …',
              'Fallback UI',
            ],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: daftar pesan server Tabungan/Giro/Deposito di atas adalah cuplikan yang paling sering; masih ada varian per-baris lain (panjang norek, bunga negatif, jangka waktu, tanggal buka, unik norek, dll.) — lihat toast error server apa adanya.',
        },
      ],
    },
  ],
}
