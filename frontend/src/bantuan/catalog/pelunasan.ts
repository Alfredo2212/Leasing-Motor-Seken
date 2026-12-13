import type { HelpGuide } from '../types'

/** Guide #27 — Pelunasan Dipercepat (`/proses/pelunasan`). */
export const PELUNASAN_GUIDE: HelpGuide = {
  id: 'pelunasan',
  order: 27,
  title: 'Pelunasan Dipercepat',
  route: '/proses/pelunasan',
  menuCode: 'TRANSAKSI_PELUNASAN_DIPERCEPAT',
  summary:
    'Hitung pelunasan kredit ACTIVE dari mode produk (fallback pengaturan global), override penalty/bunga/denda, lalu selalu otor OTOR_PELUNASAN_DIPERCEPAT. Setuju memotong titipan dan status menjadi PAID_OFF.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /proses/pelunasan. Dibutuhkan menu TRANSAKSI_PELUNASAN_DIPERCEPAT (atau akun SA). /transaksi/pelunasan, /stub/transaksi-pelunasan, dan /stub/teller-pelunasan dialihkan ke sini. Remah: Dashboard / Admin Kredit / Pelunasan Dipercepat.',
        },
        {
          type: 'p',
          text: 'Deskripsi halaman: Lookup rekening ACTIVE → hitung mode Master + penalty/bunga/denda (boleh override) → selalu otor OTOR_PELUNASAN_DIPERCEPAT. Setuju → potong titipan + PAID_OFF.',
        },
        {
          type: 'ul',
          items: [
            'Tidak ada daftar tabel kredit di halaman ini. Alur: cari rekening → preview → Lunaskan → modal otor.',
            'Hak kandidat: OTOR_PELUNASAN_DIPERCEPAT. Tidak memakai jenis limit transaksi.',
            'Teks modal: Selalu wajib otor (tanpa limit).',
            'REMOTE: bukti menunggu, saldo belum berubah. MEJA: Setuju langsung, kredit lunas (PAID_OFF).',
          ],
        },
      ],
    },
    {
      id: 'lookup',
      title: 'Nomor rekening kredit',
      blocks: [
        {
          type: 'p',
          text: 'Label: Nomor rekening kredit (wajib). Extra: Cari no. rekening / nama / CIF (min. 4 karakter). Placeholder input: Cari no. rekening / nama / CIF. activeOnly = true.',
        },
        {
          type: 'ul',
          items: [
            'Ketik minimal 4 karakter. Di bawah itu pencarian tidak jalan.',
            'Hasil hanya kredit status ACTIVE yang punya nomor rekening. Cocok ke no. ref, nomor kontrak, rekening, CIF, nama, atau NIK.',
            'Label baris: {norek} - {nama maksimal 15 karakter} ({CIF}). Tidak ada hasil: opsi Tidak ditemukan (tidak bisa dipilih).',
            'Gagal cari: Gagal mencari rekening (atau pesan server).',
            'Kredit PAID_OFF tidak muncul di saran. Jika norek lunas tetap dikirim ke preview: Kredit sudah lunas.',
            'Selain ACTIVE / tidak ketemu: Nomor rekening kredit tidak ditemukan atau belum aktif.',
            'Baris tanpa norek: Rekening tidak memiliki nomor rekening kredit.',
            'Kosong lalu hitung: Nomor rekening kredit wajib diisi.',
            'Menghapus pilihan mengosongkan preview, penalty, bunga, dan denda.',
          ],
        },
        {
          type: 'p',
          text: 'Memilih baris langsung memanggil preview (penalty % tidak dikirim — server memakai default produk/global). Gagal: Gagal hitung pelunasan, atau pesan server. Preview mengisi ulang norek dari response.',
        },
      ],
    },
    {
      id: 'preview',
      title: 'Hasil hitung',
      blocks: [
        {
          type: 'p',
          text: 'Alert info jika saldo titipan ≥ total; alert peringatan jika tidak. Isi: Nasabah {CIF atau -} — {nama atau -}; Kontrak {nomor kontrak atau -} / {no ref} [{status kredit}]; Saldo titipan; Tanggal sistem. Jika kurang: Saldo titipan tidak mencukupi (total {total}).',
        },
        {
          type: 'p',
          text: 'Mode dan penalty awal dari produk jika mode bunga pelunasan dan penalty % default produk terisi. Jika tidak, mode bunga dan penalty % dari pengaturan pelunasan global; mode penalty jatuh ke Sisa pokok efektif. Pesan jika global belum ada: Pengaturan pelunasan dipercepat belum di-seed. Baris jadwal hanya angsuran yang statusnya bukan PAID.',
        },
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'Mode bunga',
              'BUNGA_SAMPAI_JTO_LEWAT → Bunga sampai JTO terakhir yang sudah lewat. BUNGA_SAMPAI_AKHIR_KONTRAK → Bunga sampai akhir kontrak. BUNGA_PROPORSIONAL → Bunga proporsional (n/N). Kode lain tampil mentah.',
            ],
            [
              'Mode penalty',
              'SISA_POKOK → Sisa pokok. SISA_POKOK_EFEKTIF → Sisa pokok efektif. Kode lain tampil mentah.',
            ],
            [
              'Sisa pokok',
              'Jumlah sisa pokok (atau pokok jadwal jika sisa kosong) semua angsuran belum PAID, dibulatkan HALF_UP ke rupiah.',
            ],
            [
              'Sisa Pokok Ef.',
              'Jumlah yang sama, hanya baris yang JTO-nya setelah tanggal sistem.',
            ],
            [
              'Penalty %',
              'Angka bisa diubah (min 0, langkah 0,1). Nilai awal = default produk/global. Mengubahnya menghitung ulang dasar, penalty, total, dan saldo cukup di layar; tabel baris tidak di-refresh sampai submit.',
            ],
            [
              'Dasar penalty',
              'Mode Sisa pokok: sama dengan Sisa pokok. Mode Sisa pokok efektif: sama dengan Sisa Pokok Ef. Bukan pokok+bunga.',
            ],
            [
              'Bunga',
              'Input rupiah (pemisah ribuan titik). Min 0, max = bunga hasil mode. Boleh diturunkan, tidak boleh di atas max.',
            ],
            [
              'Penalty',
              'Dibulatkan: dasar × penalty % / 100. Hanya baca. Berubah jika penalty % berubah. Override bunga/denda tidak mengubah angka penalty.',
            ],
            [
              'Σ Denda',
              'Input rupiah. Min 0, max = jumlah denda baris belum lunas menurut mode. Boleh diturunkan.',
            ],
            [
              'Total pelunasan',
              'pokok + bunga + penalty + denda, masing-masing dibulatkan HALF_UP ke rupiah lalu dijumlah.',
            ],
            [
              'Cutoff JTO',
              'JTO terakhir di antara angsuran belum lunas yang JTO-nya ≤ tanggal sistem. Kosong → -.',
            ],
            [
              'n / N',
              'Hanya terisi pada mode proporsional jika ada cutoff dan ada angsuran berikutnya. n = hari dari cutoff ke tanggal sistem, dikurangi 1, minimal 0. N = jarak hari cutoff ke JTO angsuran berikutnya; jika ≤ 0 maka N = 1. Selain itu: -.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Peringatan layar saat mengetik di luar batas: Bunga tidak boleh negatif. / Bunga tidak boleh melebihi maksimal mode ({Rp}). Σ Denda memakai label Σ Denda dengan kalimat yang sama. Nilai dikunci ke 0 atau ke max.',
        },
        {
          type: 'table',
          headers: ['Catatan bunga (per baris)', 'Kapan'],
          rows: [
            ['penuh (mode akhir kontrak)', 'Mode sampai akhir kontrak: bunga hitung = sisa bunga (atau bunga jadwal).'],
            ['0 (belum ada JTO lewat)', 'Mode JTO lewat atau proporsional, belum ada cutoff.'],
            ['penuh (cutoff & sebelumnya)', 'JTO baris ≤ cutoff.'],
            [
              'proporsional n/N = {n}/{N}',
              'Hanya satu baris berikutnya setelah cutoff. Bunga = round(bunga baris × n / N). Jika n ≤ 0 atau N tidak valid: bunga 0.',
            ],
            ['0 (setelah periode berjalan)', 'Mode proporsional, baris setelah periode berjalan.'],
            ['0 (setelah cutoff)', 'Mode sampai JTO lewat, baris setelah cutoff.'],
          ],
        },
        {
          type: 'table',
          headers: ['Kolom tabel', 'Arti'],
          rows: [
            ['No', 'Nomor angsuran.'],
            ['JTO', 'Tanggal jatuh tempo.'],
            ['Status', 'Kode status jadwal (BEFOREDUE, DUE, OVERDUE, PARTIAL, …), bukan label Indonesia.'],
            ['Pokok', 'Pokok yang dihitung (sisa pokok).'],
            ['Bunga hitung', 'Bunga menurut mode, sebelum override agregat di header.'],
            ['Denda', 'Denda baris.'],
            ['Catatan bunga', 'Teks catatan di atas.'],
          ],
        },
        {
          type: 'p',
          text: 'Override bunga atau denda di header mengubah total header saja. Angka per baris di tabel tetap hasil mode sampai preview dimuat ulang.',
        },
      ],
    },
    {
      id: 'lunaskan',
      title: 'Lunaskan dan modal otor',
      blocks: [
        {
          type: 'p',
          text: 'Tombol Lunaskan nonaktif jika saldo tidak cukup atau total ≤ 0. Jika saldo tidak cukup saat diklik: Saldo titipan tidak mencukupi untuk pelunasan.',
        },
        {
          type: 'p',
          text: 'Membuka modal memuat kandidat hak OTOR_PELUNASAN_DIPERCEPAT. Kosong: Tidak ada tukang otor dengan HAK OTOR_PELUNASAN_DIPERCEPAT. Ada kandidat: Pelunasan selalu wajib otor. Pilih tukang otor. Gagal muat: Gagal memuat kandidat otor.',
        },
        {
          type: 'p',
          text: 'Judul modal: Otorisasi pelunasan dipercepat. Teks: Selalu wajib otor (tanpa limit). Pilih tukang otor, lalu Minta Otorisasi atau otor di meja.',
        },
        {
          type: 'p',
          text: 'Tutup lewat X. Tidak ada tombol Batal. Tombol tersusun vertikal: Minta Otorisasi, lalu blok Otorisasi langsung (password + Setuju).',
        },
        {
          type: 'table',
          headers: ['Field / tombol', 'Arti'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Pesan: Pilih assignee. Placeholder jika ada kandidat: Pilih tukang otor. Jika kosong: Tidak ada tukang otor dengan HAK OTOR_PELUNASAN_DIPERCEPAT. Label opsi: {nama} ({username}), ditambah — offline jika tidak online. Offline tetap bisa dipilih. Select dan kedua tombol nonaktif jika tidak ada kandidat.',
            ],
            [
              'Password login assignee',
              'Untuk Setuju (MEJA). Form tidak menolak kosong di klien; server menolak.',
            ],
            ['Minta Otorisasi', 'Jalur REMOTE. Password tidak dikirim.'],
            ['Setuju', 'Jalur MEJA. Mengirim password tukang otor yang dipilih.'],
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan'],
          rows: [
            [
              'REMOTE sukses',
              'Permintaan otorisasi pelunasan berhasil dikirim. Saldo belum berubah. Preview dimuat ulang dengan penalty % yang sedang diisi.',
            ],
            [
              'MEJA sukses (status POSTED)',
              'Otorisasi langsung berhasil (Setuju). Kredit lunas (PAID_OFF). Form preview dikosongkan.',
            ],
          ],
        },
      ],
    },
    {
      id: 'gate',
      title: 'Gate server',
      blocks: [
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            ['Nomor rekening kredit wajib diisi.', 'Create tanpa norek.'],
            ['Pelunasan dipercepat selalu wajib otor. Pilih tukang otor.', 'assignee kosong.'],
            [
              'Kredit ini sudah memiliki pelunasan menunggu otorisasi atau sudah lunas.',
              'Sudah ada bukti pelunasan MENUNGGU atau POSTED untuk kredit ini.',
            ],
            ['COA Belum diatur', 'Mapping pelunasan produk belum lengkap (pokok, bunga, denda, penalty, mode).'],
            ['Tidak ada sisa angsuran untuk dilunasi.', 'Total hasil hitung ≤ 0.'],
            [
              'Saldo titipan tidak mencukupi untuk pelunasan. Saldo: {saldo}, Total: {total}.',
              'Titipan < total saat create.',
            ],
            [
              'User bukan kandidat otorisasi OTOR_PELUNASAN_DIPERCEPAT (aktif + HAK).',
              'Assignee bukan kandidat hak itu.',
            ],
            ['User assignee tidak ditemukan.', 'Id user hilang.'],
            ['Password tukang otor wajib diisi.', 'MEJA tanpa password.'],
            ['Password tukang otor salah.', 'Password MEJA tidak cocok.'],
            ['Jalur otorisasi wajib diisi (REMOTE atau MEJA).', 'Jalur kosong.'],
            ['Jalur otorisasi harus REMOTE atau MEJA.', 'Jalur lain.'],
            ['Penalty % wajib diisi.', 'Penalty kosong.'],
            ['Penalty % tidak boleh negatif.', 'Penalty < 0.'],
            ['Bunga wajib diisi. / Bunga tidak boleh negatif.', 'Bunga kosong atau < 0.'],
            [
              'Bunga tidak boleh melebihi maksimal mode ({angka}).',
              'Bunga di atas hasil mode. Angka tanpa format Rp.',
            ],
            ['Denda wajib diisi. / Denda tidak boleh negatif.', 'Denda kosong atau < 0.'],
            [
              'Denda tidak boleh melebihi maksimal mode ({angka}).',
              'Denda di atas hasil mode.',
            ],
            ['Kredit sudah lunas', 'Status PAID_OFF (tanpa titik).'],
            [
              'Saldo titipan belum tersedia untuk kredit ini (belum aktif?).',
              'Saldo kontrak belum ada.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setuju dari antrian pending (bukan tombol di halaman ini) memakai pesan: Otorisasi pelunasan disetujui. Kredit lunas (PAID_OFF); saldo titipan dipotong. Tolak: Otorisasi pelunasan ditolak. Kredit tetap ACTIVE. Revisi: Otorisasi minta revisi. Form pelunasan dapat diajukan ulang (penalty boleh diubah).',
        },
      ],
    },
  ],
}
