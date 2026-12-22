import type { HelpGuide } from '../types'

/** Guide #12 — Master Transaksi (`/master/transaksi`). */
export const MASTER_TRANSAKSI_GUIDE: HelpGuide = {
  id: 'master-transaksi',
  order: 12,
  title: 'Master Transaksi',
  route: '/master/transaksi',
  menuCode: 'MASTER_TRANSAKSI',
  summary:
    'COA Titipan Nasabah global, Kas Kasanah otomatis dari leaf Khasanah, Kas Teller per user, pecahan denominasi Kas Kasanah, dan tiga induk Non Tunai global.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route grup: /master/transaksi. Index mengalihkan ke /master/transaksi/titipan-nasabah. Dibutuhkan menu MASTER_TRANSAKSI (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi grup: Titipan Nasabah global, Kas Kasanah otomatis dari leaf Khasanah, Kas Teller per user, dan tiga induk COA Bank Non Tunai global (Tabungan / Giro / Deposito) untuk Setoran / Penarikan / Pendapatan / Biaya.',
        },
        {
          type: 'ul',
          items: [
            'Titipan Nasabah — /master/transaksi/titipan-nasabah (global, satu COA leaf)',
            'Kas — /master/transaksi/kas (Kas Kasanah otomatis dari leaf Khasanah; Kas Teller per user)',
            'Denominasi — /master/transaksi/denominasi (pecahan global; qty per cabang; Set Denominasi)',
            'Non Tunai — /master/transaksi/non-tunai (global: tiga induk L2–L4)',
          ],
        },
        {
          type: 'note',
          text: 'Path lama /master/transaksi/setoran, penarikan, pendapatan, biaya, biaya-tunai, biaya-non-tunai dialihkan ke Non Tunai; pemindahbukuan & coa dialihkan ke Titipan Nasabah. Bukan menu terpisah.',
        },
        {
          type: 'p',
          text: 'Penting: Simpan hanya mapping tab aktif. Pindah tab tanpa Simpan membuang perubahan yang belum disimpan (teks ini juga tampil di tab Kas).',
        },
      ],
    },
    {
      id: 'tab-titipan',
      title: 'Tab Titipan Nasabah',
      blocks: [
        {
          type: 'p',
          text: 'Deskripsi tab: COA Titipan Nasabah bersifat global (satu untuk semua). Dipakai otomatis pada Setoran, Penarikan, Pemindahbukuan, dan mutasi titipan pendapatan/biaya.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau (lengkap): COA Titipan Nasabah sudah diatur — gate transaksi terkait boleh lanjut (bersama mapping lain yang wajib).',
            'Alert kuning (belum): COA Titipan Nasabah belum diatur — Setuju dropping & transaksi Setoran/Penarikan/Pemindahbukuan akan ditolak: lengkapi COA Titipan Nasabah di Master Transaksi.',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA Titipan Nasabah',
              'Label bertanda required. Select leaf COA aktif (searchable), format “kode — nama”. Placeholder: Pilih leaf COA. allowClear: boleh dikosongkan lalu disimpan (status menjadi belum lengkap).',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan COA global. Tidak tergantung pilihan User (User hanya ada di tab Kas).',
        },
      ],
    },
    {
      id: 'tab-kas',
      title: 'Tab Kas',
      blocks: [
        {
          type: 'p',
          text: 'Deskripsi tab: Kas Kasanah otomatis memakai leaf COA yang dicentang Khasanah (satu untuk semua user). Saldo yang tampil = home cabang user yang dipilih. Kas Teller tetap per user. Tunai (setoran/penarikan/pendapatan/biaya) memakai Kas Teller. Mutasi Penerimaan/Pengembalian: menu Transaksi Kas Kasanah.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau: Kas Kasanah + Kas Teller lengkap.',
            'Alert kuning: Kas belum lengkap — centang leaf Khasanah di COA dan isi Kas Teller user ini.',
            'Alert info: kode+nama leaf Khasanah, home cabang user terpilih, dan saldo Kas Kasanah slice cabang itu. Contoh: SA home 001 membuka user home 002 → saldo yang tampil adalah slice 002.',
          ],
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'User',
              'Dropdown pengguna. Label: “Nama Lengkap (username)”; user nonaktif ditandai “ [nonaktif]”. Saat pertama load, dipilih user aktif pertama (atau user pertama). Pilihan disimpan di query URL ?userId=… agar tahan refresh/pindah tab.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tabel mapping untuk user terpilih (dua baris tetap):',
        },
        {
          type: 'table',
          headers: ['Jenis transaksi (label)', 'COA Debet', 'COA Kredit', 'Lengkap bila'],
          rows: [
            [
              'Kas Kasanah',
              'Read-only: kode + nama leaf yang dicentang Khasanah di Master COA. Tidak ada dropdown per user. Jika belum dicentang: “COA Belum diatur”.',
              'Teks “—” (sisi kredit tidak dipakai / tidak required).',
              'Ada leaf Khasanah tercentang',
            ],
            [
              'Kas Teller',
              'Select leaf searchable; placeholder Pilih leaf. allowClear. Leaf Khasanah tidak muncul di daftar.',
              'Teks “—”',
              'COA Debet terisi',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Di samping nama jenis: teks Lengkap (hijau) atau Belum (kuning) sesuai status baris.',
        },
        {
          type: 'ul',
          items: [
            'Simpan — hanya menyimpan Kas Teller user yang dipilih. Kas Kasanah tidak disimpan per user.',
            'Teks bantuan: Simpan hanya mapping tab ini. Pindah tab tanpa simpan akan membuang perubahan yang belum disimpan.',
          ],
        },
        {
          type: 'note',
          text: 'Kas Teller dipilih per user. Leaf Khasanah tidak boleh dipilih sebagai Kas Teller (“Leaf Khasanah tidak dapat dipilih sebagai Kas Teller.”). Saat transaksi Tunai / picker terkait, sistem menyembunyikan leaf Kas Teller milik user lain (atau sibling di bawah induk yang sama setelah user punya assign sendiri). Jika tetap dipakai: “COA Kas Teller milik teller lain tidak dapat dipilih.”',
        },
      ],
    },
    {
      id: 'tab-denominasi',
      title: 'Tab Denominasi',
      blocks: [
        {
          type: 'p',
          text: 'Daftar pecahan Kas Kasanah bersifat global. Qty disimpan per cabang. Pilih cabang aktif yang sudah ber-nama (001/002/…); tidak ada opsi 000.',
        },
        {
          type: 'ul',
          items: [
            'Tambah pecahan: nilai integer rupiah lebih dari 0 dan unik. Cabang baru dan pecahan baru mulai qty 0.',
            'Hapus pecahan hanya jika semua cabang qty pecahan itu = 0.',
            'Tampil saldo Kas Kasanah cabang terpilih. Total denominasi dihitung live dari input qty.',
            'Set Denominasi menyimpan qty cabang itu. Ditolak jika total tidak sama dengan saldo: “Total denominasi harus sama dengan saldo Kas Kasanah.” Recount tidak mengubah jurnal / GL.',
            'Jika cabang punya otorisasi Kas Kasanah MENUNGGU, qty tidak bisa diubah dan Set Denominasi ditolak. Cabang lain tetap bebas. Tambah/hapus pecahan global tetap boleh.',
            'Saldo 0 dengan qty 0 sah.',
            'Laporan posisi vault: Pelaporan → Laporan Kas Kasanah (menu LAPORAN_KAS_KASANAH; Master Laporan TERBATAS kunci KAS_KASANAH).',
          ],
        },
      ],
    },
    {
      id: 'tab-non-tunai',
      title: 'Tab Non Tunai',
      blocks: [
        {
          type: 'p',
          text: 'Deskripsi tab: Tiga induk L2–L4 global (Tabungan, Giro, Deposito) untuk semua user. Leaf bank di transaksi Non Tunai = gabungan turunan L5 dari ketiga induk (tanpa label jenis di picker transaksi).',
        },
        {
          type: 'p',
          text: 'Alert “Pemakaian sisi jurnal (otomatis)” — menjelaskan pasangan jurnal saat transaksi memakai channel Non Tunai:',
        },
        {
          type: 'table',
          headers: ['Jenis transaksi', 'Debet', 'Kredit'],
          rows: [
            ['Setoran', 'Bank (leaf di bawah salah satu induk)', 'Titipan Nasabah (global)'],
            ['Penarikan', 'Titipan Nasabah (global)', 'Bank'],
            ['Pendapatan', 'Bank', 'Penempatan (dipilih di Transaksi)'],
            ['Biaya', 'Sumber (dipilih di Transaksi)', 'Bank'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Alert hijau (lengkap): ketiga induk terisi — Setoran/Penarikan/Pendapatan/Biaya Non Tunai memakai gabungan leaf dari Tabungan, Giro, dan Deposito.',
            'Alert kuning (belum): ketiga induk wajib diisi. Transaksi Non Tunai ditolak: COA Belum diatur.',
            'Alert info: COA Tabungan, Giro, dan Deposito tidak boleh overlap (bukan induk/turunan satu sama lain, dan pohon leaf-nya tidak boleh beririsan). Pesan server jika overlap: “COA Tabungan/Giro/Deposito tidak boleh overlap.”',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA Tabungan (induk L2–L4)',
              'Select induk searchable, format “kode — nama (Llevel)”. Placeholder: Pilih induk L2–L4. allowClear. Extra: Simpan parsial diizinkan; Non Tunai baru lengkap setelah ketiga induk terisi. Label bertanda required.',
            ],
            [
              'COA Giro (induk L2–L4)',
              'Sama seperti Tabungan. Label bertanda required.',
            ],
            [
              'COA Deposito (induk L2–L4)',
              'Sama. Extra: Anak leaf (turunan L5) dipilih saat transaksi Non Tunai — tanpa label jenis. Label bertanda required.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan ketiga field sekaligus (boleh masih kosong sebagian; status lengkap hanya jika ketiganya terisi dan tidak overlap).',
        },
      ],
    },
  ],
}
