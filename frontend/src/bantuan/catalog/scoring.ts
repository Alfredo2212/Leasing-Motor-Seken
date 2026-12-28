import type { HelpGuide } from '../types'

/** Guide #59 — Scoring (`/pengajuan/scoring`). Parameter di guide Parameter Scoring. */
export const SCORING_GUIDE: HelpGuide = {
  id: 'scoring',
  order: 59,
  title: 'Scoring',
  route: '/pengajuan/scoring',
  menuCode: 'PENGAJUAN_SCORING',
  summary:
    'Penilaian kelayakan kredit konsumsi dengan metode 5C: wizard 9 langkah, hitung otomatis, Draft → Final, dan cetak PDF Nilai Agunan, Konsumsi, Rekap 5C.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pengajuan/scoring (daftar), /pengajuan/scoring/baru (scoring baru), /pengajuan/scoring/{id} (buka). Dibutuhkan menu PENGAJUAN_SCORING (Pengajuan Kredit / Scoring) atau akun SA. Breadcrumb: Dashboard → Pengajuan Kredit → Scoring.',
        },
        {
          type: 'p',
          text: 'Fungsi: menilai kelayakan permohonan kredit konsumsi dengan metode 5C (Character, Capacity, Capital, Collateral, Condition), menggantikan workbook Excel Zpro-Kredit Scoring. Hasil akhirnya total skor 0–5, kategori kelayakan, dan kesimpulan.',
        },
        {
          type: 'ul',
          items: [
            'Hanya jenis kredit Konsumsi.',
            'Semua data diketik manual oleh analis; tidak terhubung ke data Nasabah, Kredit, atau Agunan.',
            'Semua perhitungan dilakukan server. Layar menghitung ulang otomatis sekitar setengah detik setelah isian berubah.',
            'Semua user yang punya menu ini melihat semua scoring (tanpa filter cabang). Cabang dan pembuat tetap dicatat.',
            'Tidak membutuhkan lisensi EDGE.',
            'Bobot, ambang, dan nilai default diatur di Master → Parameter Scoring (lihat panduan Parameter Scoring).',
          ],
        },
      ],
    },
    {
      id: 'daftar',
      title: 'Daftar scoring',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Scoring. Tombol Tambah Scoring membuka wizard kosong. Dobel-klik baris untuk membuka. Kosong: Belum ada scoring.',
        },
        {
          type: 'table',
          headers: ['Filter', 'Arti'],
          rows: [
            ['Cari', 'Placeholder: Cari nomor scoring atau nama pemohon.'],
            ['Status', 'Semua status / Draft / Final.'],
            ['Tanggal', 'Rentang tanggal scoring dibuat (Tanggal awal – Tanggal akhir), inklusif.'],
          ],
        },
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['Nomor Scoring', 'Format 0001/SCR/2026; urutan per tahun.'],
            ['Nama Pemohon', 'Dari langkah Data Pemohon.'],
            ['Nominal Permohonan', 'Rupiah.'],
            ['Total Skor', 'Terisi setelah semua indikator berbobot terisi; selain itu —.'],
            ['Kesimpulan', 'Tag berwarna sesuai kategori; — bila belum lengkap.'],
            ['Status', 'Draft (biru) / Final (hijau).'],
            ['Tanggal', 'Tanggal scoring dibuat.'],
            ['Aksi', 'Buka; Hapus (hanya Draft); Cetak → Nilai Agunan / Konsumsi / Rekap 5C (hanya Final).'],
          ],
        },
        {
          type: 'p',
          text: 'Hapus meminta konfirmasi: Draft {nomor} atas nama {nama} akan dihapus permanen. Nomor scoring ini tidak dipakai ulang. Sukses: Scoring {nomor} dihapus.',
        },
      ],
    },
    {
      id: 'langkah',
      title: 'Alur 9 langkah',
      blocks: [
        {
          type: 'p',
          text: 'Wizard memiliki 9 langkah. Langkah boleh dibuka dalam urutan apa pun lewat bar langkah atau tombol Sebelumnya / Berikutnya. Angka kecil di tiap langkah = jumlah isian yang belum lengkap atau peringatan di langkah itu.',
        },
        {
          type: 'ol',
          items: [
            'Data Pemohon — identitas, nominal, jenis dan kepemilikan agunan, skema kredit.',
            'Nilai Agunan — harga pasar, faktor pengurang/penambah, nilai likuidasi.',
            'Konsumsi — penghasilan, pengeluaran, plafon kredit tertinggi, usulan plafon.',
            'Character — skala indikator karakter.',
            'Capacity — skala manual dan rasio keuangan otomatis.',
            'Capital — skala indikator modal (dipakai untuk Pengusaha).',
            'Collateral — jenis agunan dan rasio agunan terhadap plafon (otomatis).',
            'Condition — skala indikator kondisi usaha/pekerjaan.',
            'Rekap 5C — total skor, kategori, kesimpulan, dan daftar pemeriksaan sebelum Finalkan.',
          ],
        },
        {
          type: 'p',
          text: 'Panel kanan (Hasil Sementara) selalu menampilkan skor 5 aspek beserta bobotnya, Total Skor, Hasil penilaian, Kesimpulan, dan status Siap difinalkan atau {n} isian belum lengkap untuk difinalkan (tautan Lihat daftar membuka Rekap 5C).',
        },
      ],
    },
    {
      id: 'data-pemohon',
      title: 'Langkah 1 — Data Pemohon',
      blocks: [
        {
          type: 'table',
          headers: ['Isian', 'Pengaruh'],
          rows: [
            ['Nama Pemohon', 'Wajib, juga untuk Simpan Draft. Maks. 160 karakter.'],
            ['Nominal Permohonan', 'Harus lebih dari 0. Dipakai sebagai batas usulan plafon default.'],
            ['Pekerjaan (Pengusaha / Non Pengusaha)', 'Menentukan kolom bobot Capital dan Condition, dan kolom bobot Rekap 5C.'],
            ['Jenis Pemohon (Perorangan / Badan Usaha)', 'Menentukan kolom bobot Capacity.'],
            ['Jenis Kredit', 'Selalu Konsumsi (tidak dapat diubah).'],
            ['Skema Kredit (KTA / Non KTA)', 'Menentukan kolom bobot Rekap 5C dan aturan minimum Collateral (Non KTA).'],
            ['Jenis Agunan', 'Daftar dari Parameter Scoring, ditampilkan dengan skalanya. Tanpa Agunan membuat hasil taksasi 0.'],
            ['Kepemilikan Agunan', 'Milik Pihak Lain mengurangi skor Collateral sebesar faktor pengurang (default 10%).'],
          ],
        },
      ],
    },
    {
      id: 'nilai-agunan',
      title: 'Langkah 2 — Nilai Agunan',
      blocks: [
        {
          type: 'p',
          text: 'Metode harga pasar. Isian: Nama Agunan, Merek, Tahun Pembuatan (2000 sampai 2500), Peruntukan; 3 baris sumber harga (nama sumber, harga); 6 baris faktor pengurang dan 6 baris faktor penambah (faktor, penjelasan, persen).',
        },
        {
          type: 'table',
          headers: ['Hasil', 'Rumus'],
          rows: [
            ['Harga rata-rata', 'Rata-rata harga sumber yang terisi dan lebih dari 0. Baris kosong atau berharga 0 tidak ikut dirata-rata.'],
            ['Nilai tiap faktor', 'Harga rata-rata × persen faktor.'],
            ['Nilai agunan', 'Harga rata-rata − jumlah faktor pengurang + jumlah faktor penambah.'],
            ['Hasil taksasi', 'Nilai agunan; 0 bila jenis agunan Tanpa Agunan.'],
            ['Nilai likuidasi', 'Hasil taksasi × persen nilai likuidasi (default 70%, dapat diubah per scoring).'],
          ],
        },
        {
          type: 'note',
          text: 'Untuk Finalkan (kecuali Tanpa Agunan): Nama Agunan, Merek, Tahun Pembuatan, dan minimal satu sumber harga dengan harga lebih dari 0 wajib diisi.',
        },
      ],
    },
    {
      id: 'konsumsi',
      title: 'Langkah 3 — Konsumsi',
      blocks: [
        {
          type: 'p',
          text: 'Analisis plafon kredit konsumsi. Isi 10 baris penghasilan dan 10 baris pengeluaran (uraian, jumlah per bulan).',
        },
        {
          type: 'table',
          headers: ['Baris', 'Rumus'],
          rows: [
            ['A. Total penghasilan', 'Jumlah semua baris penghasilan.'],
            ['B. Total pengeluaran', 'Jumlah semua baris pengeluaran.'],
            ['C. Saldo dana', 'A − B.'],
            ['D. Dana tersedia untuk angsuran', 'Saldo dana × persen dana tersedia (default 30%).'],
            ['Jangka waktu', '1 sampai 240 bulan (default 24).'],
            ['Suku bunga flat per bulan', 'Default 2,8%.'],
            ['Plafon kredit tertinggi', 'Jangka waktu × dana tersedia ÷ (1 + suku bunga × jangka waktu). Tidak dibulatkan ke ribuan.'],
            ['Usulan plafon kredit', 'Default: nilai terkecil antara nominal permohonan dan plafon kredit tertinggi. Sakelar Ubah manual untuk mengisi sendiri.'],
          ],
        },
        {
          type: 'p',
          text: 'Blok Rencana usulan pemberian kredit menampilkan Permohonan kredit, Nilai agunan (nilai likuidasi), Usulan plafon kredit, dan Jangka waktu.',
        },
        {
          type: 'ul',
          items: [
            'Saldo dana negatif menghalangi Finalkan: Saldo dana negatif, pengeluaran melebihi penghasilan.',
            'Usulan plafon harus lebih dari 0 untuk Finalkan: Usulan plafon kredit harus lebih dari 0.',
            'Usulan manual di atas plafon tertinggi hanya peringatan (tidak menghalangi Finalkan): Usulan plafon melebihi plafon kredit tertinggi.',
          ],
        },
      ],
    },
    {
      id: 'penilaian-5c',
      title: 'Langkah 4–8 — Cara penilaian 5C',
      blocks: [
        {
          type: 'p',
          text: 'Setiap aspek berisi sampai 10 indikator dari Parameter Scoring. Untuk indikator manual, analis memilih skala 1–5 dan boleh menambah keterangan. Indikator bertanda Otomatis dihitung sistem.',
        },
        {
          type: 'table',
          headers: ['Skala', 'Arti'],
          rows: [
            ['1', 'Tidak baik'],
            ['2', 'Kurang baik'],
            ['3', 'Cukup baik'],
            ['4', 'Baik'],
            ['5', 'Sangat baik'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Hasil indikator = bobot × skala (dibulatkan 2 desimal).',
            'Skor aspek = jumlah hasil, paling besar 5.',
            'Indikator berbobot 0% tidak ditampilkan. Bila semua bobot aspek 0% untuk pemohon itu, aspek tidak dipakai dan skornya 0.',
            'Untuk Finalkan, setiap indikator berbobot lebih dari 0 harus punya skala (manual) atau data yang dibutuhkan (otomatis). Data kosong tidak pernah menghasilkan skor.',
          ],
        },
        {
          type: 'table',
          headers: ['Aspek', 'Kolom bobot', 'Indikator bawaan'],
          rows: [
            ['Character', 'Satu kolom', 'Kelengkapan Data Kredit 40%; Kejujuran/Terbuka 20%; Ketepatan pembayaran angsuran kredit 40%. Semua manual.'],
            ['Capacity', 'Jenis Pemohon', 'Perorangan: Kemampuan pengelolaan/pelaksanaan tugas 100%. Badan Usaha: Manajemen SDM 20%, Kemampuan pengelolaan 20%, Pertumbuhan aset 10%, Net Profit Margin 10%, ISCR 10%, DSCR 30%.'],
            ['Capital', 'Pekerjaan', 'Pengusaha: Tahun Kendaraan 40%, DP / Taksasi 60%. Non Pengusaha: tidak dipakai (skor 0).'],
            ['Collateral', 'Satu kolom', 'Jenis Agunan 10% (otomatis); Nilai Agunan terhadap Plafon Kredit 90% (otomatis).'],
            ['Condition', 'Pekerjaan', 'Pengusaha: Pertumbuhan omzet 30%, Faktor konsumen 20%, Kesinambungan pasokan 10%, Kecakapan berusaha/bekerja 30%, Faktor eksternal 10%. Non Pengusaha: Kecakapan berusaha/bekerja 100%.'],
          ],
        },
        {
          type: 'note',
          text: 'Indikator bawaan di atas adalah nilai awal. Bobot dan label yang berlaku untuk satu scoring adalah salinan Parameter Scoring saat scoring itu dibuat.',
        },
      ],
    },
    {
      id: 'capacity',
      title: 'Capacity — rasio keuangan otomatis',
      blocks: [
        {
          type: 'p',
          text: 'Blok Data keuangan muncul bila ada indikator otomatis berbobot (Badan Usaha pada parameter bawaan). Isi Tahun data (tahun laporan terakhir; tahun sebelumnya = tahun data − 1), lalu untuk kedua tahun: jumlah aset, total pendapatan, laba operasional, laba bersih, angsuran pokok 12 bulan, kewajiban bunga 12 bulan.',
        },
        {
          type: 'table',
          headers: ['Rasio', 'Rumus', 'Ambang bawaan (skala 2 / 3 / 4 / 5 bila lebih dari)'],
          rows: [
            ['Pertumbuhan aset', '(aset tahun ini − aset tahun lalu) ÷ aset tahun lalu × 100%', '2% / 5% / 10% / 15%'],
            ['Net Profit Margin', 'laba bersih ÷ total pendapatan × 100%', '0,5% / 1% / 2% / 5%'],
            ['ISCR', 'laba operasional ÷ kewajiban bunga', '1 / 1,5 / 1,8 / 2 kali'],
            ['DSCR', 'laba bersih ÷ (angsuran pokok + kewajiban bunga)', '1 / 1,2 / 1,5 / 2 kali'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Yang dinilai adalah tahun data; tahun sebelumnya ditampilkan sebagai pembanding.',
            'Nilai sama dengan atau di bawah ambang pertama mendapat skala 1.',
            'Bila pembagi bernilai 0, rasio Tidak dapat dihitung dan Finalkan ditolak bila indikator itu berbobot: Capacity: {indikator} tidak dapat dihitung (pembagi bernilai 0).',
          ],
        },
      ],
    },
    {
      id: 'collateral',
      title: 'Collateral — agunan',
      blocks: [
        {
          type: 'table',
          headers: ['Indikator', 'Cara skala ditentukan'],
          rows: [
            ['Jenis Agunan', 'Skala jenis agunan terpilih di Parameter Scoring. Bawaan: Tanpa Agunan 1, Girik 2, BPKB 3, SHM 4, SHGB 5, Tabungan 5, Deposito 5.'],
            ['Nilai Agunan terhadap Plafon Kredit', 'Rasio = nilai likuidasi ÷ usulan plafon (2 desimal). Bawaan: < 0,8 skala 1; < 0,9 skala 2; < 1,0 skala 3; < 1,25 skala 4; selain itu 5. Tanpa Agunan memberi rasio 0 (skala 1).'],
          ],
        },
        {
          type: 'p',
          text: 'Subtotal = jumlah hasil indikator. Bila kepemilikan agunan Milik Pihak Lain, skor Collateral = subtotal − subtotal × faktor pengurang (bawaan 10%). Selain itu skor Collateral = subtotal.',
        },
      ],
    },
    {
      id: 'rekap',
      title: 'Langkah 9 — Rekap 5C dan kesimpulan',
      blocks: [
        {
          type: 'p',
          text: 'Hasil tiap aspek = bobot Rekap × skor aspek. Total skor = jumlah hasil, paling besar 5. Bobot Rekap dipilih dari Skema Kredit dan Pekerjaan.',
        },
        {
          type: 'table',
          headers: ['Skema – Pekerjaan', 'Character', 'Capacity', 'Capital', 'Condition', 'Collateral'],
          rows: [
            ['KTA – Pengusaha', '40%', '20%', '20%', '20%', '0%'],
            ['KTA – Non Pengusaha', '50%', '30%', '0%', '20%', '0%'],
            ['Non KTA – Pengusaha', '20%', '20%', '20%', '20%', '20%'],
            ['Non KTA – Non Pengusaha', '30%', '30%', '0%', '20%', '20%'],
          ],
        },
        {
          type: 'table',
          headers: ['Total skor (bawaan)', 'Hasil penilaian'],
          rows: [
            ['sampai 2,00', 'Tidak layak'],
            ['lebih dari 2,00 sampai 3,00', 'Kurang layak'],
            ['lebih dari 3,00 sampai 3,80', 'Cukup layak'],
            ['lebih dari 3,80 sampai 4,80', 'Layak'],
            ['lebih dari 4,80', 'Sangat layak'],
          ],
        },
        {
          type: 'note',
          text: 'Aturan Collateral Non KTA: bila skema Non KTA dan skor Collateral di bawah minimum (bawaan 3), kesimpulan akhir menjadi Tidak layak, apa pun total skornya, dengan kalimat: Karena score penilaian Collateral dibawah minimum, maka kesimpulan akhir Tidak layak. Selain itu kesimpulan akhir = Hasil penilaian: {kategori}.',
        },
        {
          type: 'p',
          text: 'Selama ada indikator berbobot yang belum terisi, Hasil penilaian dan Kesimpulan tampil Belum lengkap, dan total skor serta kesimpulan belum disimpan ke daftar. Bagian Pemeriksaan sebelum Finalkan mendaftar semua isian yang kurang, masing-masing dengan tombol Buka {langkah}.',
        },
      ],
    },
    {
      id: 'draft-final',
      title: 'Simpan Draft dan Finalkan',
      blocks: [
        {
          type: 'table',
          headers: ['', 'Draft', 'Final'],
          rows: [
            ['Syarat simpan', 'Hanya Nama Pemohon wajib; data boleh belum lengkap, tetapi nilai yang diisi harus valid.', 'Semua aturan wajib di panduan ini terpenuhi.'],
            ['Ubah', 'Boleh.', 'Tidak boleh (terkunci, layar baca saja).'],
            ['Hapus', 'Boleh, dari daftar.', 'Tidak boleh.'],
            ['Cetak PDF', 'Tidak boleh.', 'Boleh.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Simpan Draft pertama memberi nomor scoring: Draft disimpan dengan nomor {nomor}. Nomor draft yang dihapus tidak dipakai ulang.',
            'Finalkan meminta konfirmasi (Finalkan scoring?), menyimpan perubahan di layar, lalu mengunci scoring. Sukses: Scoring {nomor} sudah final.',
            'Bila masih ada isian kurang, jendela berganti menjadi Scoring belum dapat difinalkan dengan daftar masalahnya, dan wizard membuka langkah pertama yang bermasalah. Penanda langkah berubah merah.',
            'Peringatan (misalnya usulan di atas plafon tertinggi) tidak menghalangi Finalkan.',
            'Tag Belum disimpan muncul bila ada perubahan di layar. Kembali dengan perubahan belum disimpan meminta konfirmasi Tinggalkan halaman?.',
          ],
        },
      ],
    },
    {
      id: 'cetak',
      title: 'Cetak PDF',
      blocks: [
        {
          type: 'p',
          text: 'Hanya scoring Final. Dari wizard: tombol Cetak Nilai Agunan, Cetak Konsumsi, Cetak Rekap 5C. Dari daftar: menu Cetak di kolom Aksi. PDF dibuka di tab baru (izinkan pop-up untuk aplikasi ini bila diblokir browser). Isi PDF memakai hasil yang tersimpan saat Finalkan, dengan kop surat dari Pengaturan Sistem.',
        },
        {
          type: 'table',
          headers: ['Laporan', 'Isi'],
          rows: [
            ['Nilai Agunan', 'Data agunan, sumber harga, faktor pengurang/penambah, nilai agunan, hasil taksasi, nilai likuidasi.'],
            ['Konsumsi', 'Penghasilan, pengeluaran, analisis plafon kredit, rencana usulan.'],
            ['Rekap 5C', 'Data pemohon, skor tiap aspek, total skor, hasil penilaian, kesimpulan akhir.'],
          ],
        },
        {
          type: 'p',
          text: 'Mencetak scoring Draft lewat API ditolak: Scoring harus final sebelum dicetak.',
        },
      ],
    },
    {
      id: 'parameter-snapshot',
      title: 'Parameter Scoring dan scoring yang sudah ada',
      blocks: [
        {
          type: 'p',
          text: 'Saat Simpan Draft pertama, Parameter Scoring yang berlaku saat itu disalin ke scoring tersebut. Semua hitung ulang, Finalkan, dan cetak scoring itu selalu memakai salinannya.',
        },
        {
          type: 'note',
          text: 'Perubahan Parameter Scoring tidak mengubah scoring yang sudah ada, baik Draft maupun Final. Perubahan hanya berlaku untuk scoring yang dibuat setelah parameter disimpan.',
        },
      ],
    },
  ],
}
