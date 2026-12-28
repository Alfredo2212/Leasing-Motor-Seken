import type { HelpGuide } from '../types'

/** Guide #60 — Parameter Scoring (`/master/scoring`). Pemakaian di guide Scoring. */
export const PARAMETER_SCORING_GUIDE: HelpGuide = {
  id: 'parameter-scoring',
  order: 60,
  title: 'Parameter Scoring',
  route: '/master/scoring',
  menuCode: 'MASTER_SCORING',
  summary:
    'Atur bobot indikator 5C, ambang skala otomatis, daftar jenis agunan, bobot Rekap 5C, kategori kelayakan, dan nilai default Scoring. Hanya berlaku untuk scoring baru.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /master/scoring. Dibutuhkan menu MASTER_SCORING (Master / Parameter Scoring) atau akun SA. Breadcrumb: Dashboard → Master → Parameter Scoring. Tidak membutuhkan lisensi EDGE.',
        },
        {
          type: 'p',
          text: 'Satu set parameter global untuk semua cabang. Bila belum pernah disimpan, halaman memakai nilai bawaan (sama dengan workbook Excel). Teks di atas tab menampilkan siapa dan kapan parameter terakhir diubah.',
        },
        {
          type: 'note',
          text: 'Perubahan hanya berlaku untuk scoring yang dibuat setelah parameter disimpan. Scoring yang sudah ada (Draft maupun Final) tetap memakai salinan parameter saat scoring itu dibuat, sehingga hasilnya tidak berubah.',
        },
      ],
    },
    {
      id: 'tab-aspek',
      title: 'Tab Character, Capacity, Capital, Condition, Collateral',
      blocks: [
        {
          type: 'p',
          text: 'Setiap tab berisi tabel indikator aspek itu: label, tipe (bila aspek punya indikator otomatis), dan bobot per kolom. Tombol Tambah indikator (maks. 10 per aspek); aksi Naikkan, Turunkan, Hapus per baris. Urutan baris = urutan tampil di wizard Scoring.',
        },
        {
          type: 'table',
          headers: ['Aspek', 'Kolom bobot', 'Tipe yang boleh'],
          rows: [
            ['Character', 'Satu kolom', 'Manual.'],
            ['Capacity', 'Perorangan / Badan Usaha (dipilih dari Jenis Pemohon)', 'Manual, Otomatis – Pertumbuhan Aset, Net Profit Margin, ISCR, DSCR.'],
            ['Capital', 'Pengusaha / Non Pengusaha (dipilih dari Pekerjaan)', 'Manual.'],
            ['Condition', 'Pengusaha / Non Pengusaha (dipilih dari Pekerjaan)', 'Manual.'],
            ['Collateral', 'Satu kolom', 'Manual, Otomatis – Jenis Agunan, Otomatis – Rasio Agunan.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Setiap tipe otomatis hanya boleh dipakai satu kali per aspek.',
            'Total bobot setiap kolom harus tepat 0% (aspek tidak dipakai untuk kelompok itu) atau 100%. Selain itu simpan ditolak: Total bobot harus 100%.',
            'Bobot kosong tidak boleh; isi 0 bila indikator tidak dipakai untuk kolom itu. Indikator berbobot 0% disembunyikan di wizard.',
            'Label indikator wajib diisi.',
          ],
        },
      ],
    },
    {
      id: 'ambang',
      title: 'Ambang skala otomatis',
      blocks: [
        {
          type: 'p',
          text: 'Tab Capacity — Ambang skala indikator otomatis: 4 ambang naik per rasio. Skala 5 bila nilai lebih dari ambang ke-4, 4 bila lebih dari ambang ke-3, 3 bila lebih dari ambang ke-2, 2 bila lebih dari ambang ke-1, selain itu 1. Pertumbuhan Aset dan Net Profit Margin dalam persen; ISCR dan DSCR dalam kali.',
        },
        {
          type: 'table',
          headers: ['Rasio', 'Ambang bawaan'],
          rows: [
            ['Pertumbuhan Aset (%)', '2 / 5 / 10 / 15'],
            ['Net Profit Margin (%)', '0,5 / 1 / 2 / 5'],
            ['ISCR (kali)', '1 / 1,5 / 1,8 / 2'],
            ['DSCR (kali)', '1 / 1,2 / 1,5 / 2'],
          ],
        },
        {
          type: 'p',
          text: 'Tab Collateral — Ambang skala Nilai Agunan terhadap Plafon Kredit: rasio = nilai likuidasi ÷ usulan plafon. Skala 1 bila rasio di bawah ambang ke-1, 2 di bawah ambang ke-2, 3 di bawah ambang ke-3, 4 di bawah ambang ke-4, selain itu 5. Bawaan: 0,8 / 0,9 / 1,0 / 1,25.',
        },
        {
          type: 'p',
          text: 'Semua ambang harus 4 angka berurutan naik.',
        },
      ],
    },
    {
      id: 'jenis-agunan',
      title: 'Jenis Agunan (tab Collateral)',
      blocks: [
        {
          type: 'p',
          text: 'Daftar pilihan Jenis Agunan di wizard Scoring beserta skalanya (1–5). Maks. 15 baris, nama tidak boleh kosong atau ganda (tanpa beda huruf besar/kecil). Tombol Tambah jenis agunan.',
        },
        {
          type: 'p',
          text: 'Bawaan: Tanpa Agunan 1, Girik 2, BPKB 3, SHM 4, SHGB 5, Tabungan 5, Deposito 5.',
        },
        {
          type: 'note',
          text: 'Nama "Tanpa Agunan" diperlakukan khusus: hasil taksasi bernilai 0 dan sumber harga pasar tidak wajib. Bila baris itu dihapus atau diganti nama, pilihan tanpa agunan tidak tersedia untuk scoring baru.',
        },
      ],
    },
    {
      id: 'rekap',
      title: 'Tab Rekap 5C',
      blocks: [
        {
          type: 'table',
          headers: ['Bagian', 'Arti'],
          rows: [
            ['Bobot Rekap 5C per Skema Kredit dan Pekerjaan', '4 kolom (KTA – Pengusaha, KTA – Non Pengusaha, Non KTA – Pengusaha, Non KTA – Non Pengusaha) × 5 aspek. Total tiap kolom harus 100%.'],
            ['Kategori kelayakan', 'Batas atas skor untuk Tidak layak, Kurang layak, Cukup layak, Layak, Sangat layak. Total skor masuk ke kategori pertama yang batas atasnya tidak terlampaui. Bawaan 2 / 3 / 3,8 / 4,8 / 5. Harus naik, lebih dari 0, paling besar 5.'],
            ['Minimum skor Collateral (Non KTA)', 'Bawaan 3. Untuk skema Non KTA, bila skor Collateral di bawah nilai ini, kesimpulan akhir menjadi Tidak layak. Antara 0 dan 5.'],
            ['Faktor pengurang agunan milik pihak lain', 'Bawaan 10%. Skor Collateral dikurangi persentase ini bila agunan milik pihak lain.'],
          ],
        },
        {
          type: 'table',
          headers: ['Bobot Rekap bawaan', 'Character', 'Capacity', 'Capital', 'Condition', 'Collateral'],
          rows: [
            ['KTA – Pengusaha', '40%', '20%', '20%', '20%', '0%'],
            ['KTA – Non Pengusaha', '50%', '30%', '0%', '20%', '0%'],
            ['Non KTA – Pengusaha', '20%', '20%', '20%', '20%', '20%'],
            ['Non KTA – Non Pengusaha', '30%', '30%', '0%', '20%', '20%'],
          ],
        },
      ],
    },
    {
      id: 'default-input',
      title: 'Tab Default Input',
      blocks: [
        {
          type: 'p',
          text: 'Nilai awal yang terisi saat analis membuat scoring baru. Analis tetap dapat mengubahnya per scoring.',
        },
        {
          type: 'table',
          headers: ['Isian', 'Bawaan', 'Rentang'],
          rows: [
            ['Nilai likuidasi', '70%', '0–100% dari hasil taksasi.'],
            ['Dana tersedia', '30%', '0–100% dari saldo dana.'],
            ['Jangka waktu', '24 bulan', '1–240 bulan.'],
            ['Suku bunga flat per bulan', '2,8%', '0–100%.'],
          ],
        },
      ],
    },
    {
      id: 'simpan',
      title: 'Simpan dan validasi',
      blocks: [
        {
          type: 'ul',
          items: [
            'Simpan aktif bila ada perubahan dan tidak ada isian bermasalah. Batalkan perubahan mengembalikan isian ke data tersimpan.',
            'Isian bermasalah ditampilkan per tab (tanda merah di judul tab) dengan pesan Perbaiki isian berikut sebelum menyimpan, dan ringkasan Ada {n} isian yang perlu diperbaiki sebelum menyimpan. Periksa tab bertanda merah.',
            'Server memeriksa ulang semua aturan. Bila ditolak: Parameter Scoring ditolak server beserta daftar pesannya.',
            'Sukses: Parameter Scoring disimpan. Berlaku untuk scoring yang dibuat setelah ini.',
          ],
        },
        {
          type: 'p',
          text: 'User yang hanya punya menu Scoring (tanpa MASTER_SCORING) tidak dapat membuka halaman ini, tetapi wizard Scoring tetap membaca parameter untuk scoring baru.',
        },
      ],
    },
  ],
}
