import type { HelpGuide } from '../types'

/** Guide #28 — Manual Debet Angsuran (`/proses/manual-debet`). */
export const MANUAL_DEBET_GUIDE: HelpGuide = {
  id: 'manual-debet',
  order: 28,
  title: 'Manual Debet Angsuran',
  route: '/proses/manual-debet',
  menuCode: 'MANUAL_DEBET_ANGSURAN',
  summary:
    'Pilih angsuran eligible kredit ACTIVE lalu potong saldo titipan langsung, tanpa otorisasi dan tanpa limit transaksi. Mesin potong sama dengan Auto Debet EOD.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /proses/manual-debet. Dibutuhkan menu MANUAL_DEBET_ANGSURAN (atau akun SA). Remah: Dashboard / Admin Kredit / Manual Debet Angsuran.',
        },
        {
          type: 'p',
          text: 'Deskripsi halaman: Pemotongan angsuran dari saldo titipan secara manual (tanpa otorisasi), memakai mesin yang sama dengan Auto Debet EOD.',
        },
        {
          type: 'ul',
          items: [
            'Tidak ada lookup rekening terpisah, tidak ada field nominal, tanggal transaksi, keterangan, atau pilihan kas. Sumber dana selalu saldo titipan.',
            'Tidak ada modal tukang otor dan tidak ada jenis limit.',
            'Muat katalog eligible sekali (tanpa filter API). Filter di layar hanya menyembunyikan baris; aturan urut tetap memakai katalog penuh.',
            'Centang satu baris ikut menyertakan angsuran sebelumnya pada kredit yang sama. Hapus centang ikut melepas baris itu dan yang lebih belakang.',
          ],
        },
      ],
    },
    {
      id: 'siapa',
      title: 'Angsuran yang muncul',
      blocks: [
        {
          type: 'p',
          text: 'Sumber: kredit status ACTIVE. Sebelum daftar disusun, baris BEFOREDUE yang tanggal jatuh temponya ≤ tanggal sistem diubah menjadi DUE. Yang masuk daftar: status OVERDUE, DUE, atau PARTIAL, dan masih ada sisa pokok, sisa bunga, atau denda. PAID dan BEFOREDUE (yang belum jatuh tempo) tidak masuk.',
        },
        {
          type: 'p',
          text: 'Urutan potong per kredit (bukan urutan tampilan tabel): OVERDUE lebih dulu, lalu JTO lebih awal, lalu hari tunggak lebih besar, lalu nomor angsuran lebih kecil. Urutan tampilan server: JTO, hari tunggak menurun, nomor rekening, nomor angsuran.',
        },
        {
          type: 'p',
          text: 'Alert info: Tanggal sistem: {dd/mm/yyyy} — {n} baris ditampilkan ({m} eligible). Dipilih: {k} angsuran / {rekening} rekening · estimasi Rp{…} (estimasi hanya jika ada pilihan). Saat belum ada tanggal: Memuat daftar angsuran eligible…. Gagal muat: Gagal memuat daftar Manual Debet.',
        },
      ],
    },
    {
      id: 'filter',
      title: 'Filter tampilan',
      blocks: [
        {
          type: 'p',
          text: 'Filter tidak memanggil server. Terapkan filter menyaring baris yang sudah dimuat. Reset mengosongkan form dan menampilkan seluruh katalog. Muat ulang mengambil katalog baru dan memakai nilai filter yang masih terisi.',
        },
        {
          type: 'table',
          headers: ['Field', 'Arti'],
          rows: [
            ['Cari', 'Placeholder Norek / nama. Cocok ke nomor rekening kredit atau nama debitur (huruf kecil, mengandung).'],
            [
              'Rentang JTO',
              'Date range format DD/MM/YYYY. Salah satu sisi boleh kosong. Batas inklusif pada tanggal JTO (teks YYYY-MM-DD).',
            ],
            ['Min. hari tunggak', 'Angka, min 0, placeholder 0. Baris dengan hari tunggak lebih kecil disembunyikan.'],
            ['KOL', '1, 2, 3, 4, atau 5. Placeholder Semua. Kosong = semua. Cocok ke KOL kredit.'],
            ['KOL CIF', 'Opsi sama 1–5. Cocok ke KOL CIF.'],
            ['Terapkan filter', 'Menyaring tampilan. Nonaktif saat loading.'],
            ['Reset', 'Kosongkan filter dan tampilkan semua eligible.'],
          ],
        },
      ],
    },
    {
      id: 'tabel',
      title: 'Tabel dan centang',
      blocks: [
        {
          type: 'p',
          text: 'Pagination 20, pemilih ukuran halaman aktif. Tidak ada centang semua. Checkbox nonaktif hanya jika total tunggakan baris ≤ 0. Saldo titipan 0 tetap bisa diklik supaya peringatan muncul.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['No. Rekening', 'nomorRekeningKredit, atau -.'],
            ['Nama Debitur', 'Nama, atau -.'],
            ['No. Angs.', 'Nomor angsuran.'],
            ['Tgl JTO', 'dd/mm/yyyy, atau -.'],
            ['Hari Tunggak', 'hariTunggak.'],
            ['Status', 'Kode mentah: OVERDUE, DUE, atau PARTIAL.'],
            ['Tgk Pokok', 'sisaPokok, format id-ID, atau -.'],
            ['Tgk Bunga', 'sisaBunga.'],
            ['Denda', 'denda baris.'],
            ['Total Tgk', 'sisa pokok + sisa bunga + denda.'],
            ['Saldo Titipan', 'Saldo titipan kredit (sama untuk setiap baris kredit itu).'],
            ['KOL', 'kolSaatIni, atau -.'],
            ['KOL CIF', 'kolCif, atau -.'],
          ],
        },
        {
          type: 'p',
          text: 'Centang baris N pada satu kredit ikut mencentang angsuran eligible sebelumnya (0 sampai N) menurut urutan potong, termasuk baris yang sedang disembunyikan filter.',
        },
        {
          type: 'table',
          headers: ['Peringatan centang', 'Arti'],
          rows: [
            ['Angsuran tidak eligible.', 'Baris tidak ada di katalog kredit itu.'],
            ['Saldo titipan rekening {norek} 0', 'Setelah angsuran sebelumnya tertutup, sisa titipan ≤ 0 untuk baris terakhir.'],
            [
              'Saldo titipan rekening {norek} tidak cukup untuk pembayaran angsuran #{no}.',
              'Angsuran sebelum baris yang diklik tidak tertutup penuh oleh titipan.',
            ],
            ['Pemilihan angsuran tidak valid.', 'Tidak lolos pemeriksaan urutan.'],
            [
              'Saldo titipan rekening {norek} Rp{saldo}. Pemotongan parsial',
              'Centang diterima, tetapi titipan tidak menutup penuh baris terakhir. Rp tanpa spasi.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Hapus centang pada satu baris melepas baris itu dan semua angsuran eligible sesudahnya pada kredit yang sama. Angsuran sebelumnya tetap tercentang.',
        },
      ],
    },
    {
      id: 'proses',
      title: 'Proses Debet',
      blocks: [
        {
          type: 'p',
          text: 'Tombol header: Muat ulang, dan Proses Debet ({jumlah tercentang}). Proses nonaktif jika loading atau tidak ada pilihan.',
        },
        {
          type: 'ul',
          items: [
            'Tidak ada pilihan: Pilih minimal satu angsuran.',
            'Estimasi potong 0: Estimasi potong Rp0. Periksa saldo titipan.',
            'Estimasi = untuk tiap kredit, jalankan titipan berurutan; tiap baris dipotong min(sisa titipan, total tunggakan). Berhenti jika titipan habis.',
          ],
        },
        {
          type: 'p',
          text: 'Konfirmasi judul: Konfirmasi Manual Debet. Isi: Memotong {n} angsuran dari {m} rekening. Estimasi total potong: Rp{total}. Pemotongan langsung tanpa otorisasi. Lanjutkan? Tombol Proses dan Batal.',
        },
        {
          type: 'p',
          text: 'Sukses disusun di klien dari response: Manual Debet berhasil: {n} rekening, total Rp{total}. Jika ada parsial: {k} rekening potong parsial. Jika ada yang seluruh jadwalnya lunas: {k} rekening lunas (PAID_OFF). Pilihan dikosongkan lalu daftar dimuat ulang. Gagal: pesan server, atau Gagal menjalankan Manual Debet. Modal tetap terbuka jika gagal.',
        },
        {
          type: 'p',
          text: 'Jika seluruh baris jadwal kredit menjadi PAID, server menutup kredit: status PAID_OFF, saldo berjalan 0. Itu yang memunculkan kalimat rekening lunas di toast.',
        },
      ],
    },
    {
      id: 'gate',
      title: 'Gate server saat proses',
      blocks: [
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            ['Pilih minimal satu angsuran.', 'Daftar id kosong.'],
            ['Ada angsuran yang tidak ditemukan atau sudah tidak valid.', 'Ada id yang tidak ada lagi.'],
            ['Kredit tidak ditemukan.', 'Kredit baris hilang.'],
            ['Kredit {norek} sudah lunas (PAID_OFF).', 'Status sudah PAID_OFF.'],
            ['Kredit {norek} tidak aktif.', 'Status bukan ACTIVE dan bukan PAID_OFF.'],
            [
              'Saldo kontrak belum tersedia untuk rekening {norek}.',
              'Tidak ada saldo kontrak.',
            ],
            ['Tidak ada angsuran eligible untuk rekening {norek}.', 'Tidak ada baris OVERDUE/DUE/PARTIAL bersaldo.'],
            [
              'Angsuran yang dipilih tidak eligible untuk rekening {norek}.',
              'Pilihan tidak ketemu di daftar eligible.',
            ],
            [
              'Pemilihan angsuran tidak berurutan untuk rekening {norek}. Angsuran sebelumnya harus ikut dipilih.',
              'Ada lubang di depan baris terakhir yang dipilih.',
            ],
            [
              'Ada angsuran yang dipilih tidak eligible untuk rekening {norek}.',
              'Jumlah pilihan tidak sama dengan prefix eligible.',
            ],
            ['Saldo titipan rekening {norek} 0', 'Titipan habis di baris terakhir.'],
            [
              'Saldo titipan rekening {norek} tidak cukup untuk pembayaran angsuran #{no}.',
              'Baris sebelum terakhir tidak tertutup penuh.',
            ],
            [
              'Saldo titipan rekening {norek} tidak cukup untuk pembayaran angsuran yang dipilih.',
              'Hasil potong tidak mencakup semua baris yang dikirim.',
            ],
            ['Mapping PPKA belum diinisialisasi.', 'Tutup lunas tetapi mapping PPKA kosong.'],
            ['Master kolektibilitas KOL {n} belum di-seed.', 'KOL kredit tidak ada di master saat potong.'],
            ['Urutan pemotongan KOL {n} belum diatur.', 'Urutan P-B-D kosong.'],
            ['Urutan pemotongan tidak valid: {teks}', 'Urutan bukan tiga bagian.'],
          ],
        },
      ],
    },
  ],
}
