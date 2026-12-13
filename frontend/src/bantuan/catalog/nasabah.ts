import type { HelpGuide } from '../types'

/** Guide #22 — Nasabah (`/proses/nasabah`). */
export const NASABAH_GUIDE: HelpGuide = {
  id: 'nasabah',
  order: 22,
  title: 'Nasabah',
  route: '/proses/nasabah',
  menuCode: 'NASABAH',
  summary:
    'Kelola data debitur perorangan: daftar, draft wizard, simpan final COMPLETE, aktif/nonaktif, dan pengkinian data ber-otorisasi.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /proses/nasabah. Dibutuhkan menu NASABAH (atau akun SA). Path stub /stub/nasabah dialihkan ke halaman ini.',
        },
        {
          type: 'p',
          text: 'Fungsi menu: mendaftarkan dan memelihara data debitur perorangan untuk proses kredit. Mode list ↔ form create/edit (wizard 4 langkah). Breadcrumb list: Dashboard → Admin Kredit → Nasabah. Form: … → Nasabah → Edit / Input Data Nasabah.',
        },
        {
          type: 'ul',
          items: [
            'Status data: DRAFT (simpan partial) atau COMPLETE (final).',
            'CIF diisi otomatis server saat create; unik via sequence (bukan diisi user).',
            'NIK wajib & unik (cek live + gate simpan).',
            'Edit nasabah COMPLETE → tidak langsung tulis live; butuh otorisasi hak PENGKINIAN_DATA.',
            'Tidak ada limit transaksi pada menu ini.',
          ],
        },
      ],
    },
    {
      id: 'daftar',
      title: 'Mode daftar',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Data Nasabah. Deskripsi: Kelola data debitur perorangan untuk proses pinjam. Draft bisa dilanjutkan kapan saja. Tombol Tambah Nasabah membuka form create.',
        },
        {
          type: 'table',
          headers: ['Kontrol / kolom', 'Arti'],
          rows: [
            [
              'Cari',
              'Filter lokal (client): CIF, cabang, NIK, nama, atau HP. Placeholder: Cari CIF, cabang, NIK, nama, atau HP…',
            ],
            ['CIF', 'Nomor CIF debitur.'],
            [
              'Cabang',
              'Kode cabang pembuat CIF (001, 002, …) = home user saat nasabah dibuat. Tidak berubah saat edit dari cabang lain. Data lama diisi 001.',
            ],
            ['NIK', 'NIK 16 digit.'],
            ['Nama Lengkap', 'Nama; draft tanpa nama final bisa tampil “Draft — {NIK}” dari server.'],
            ['HP', 'Nomor handphone (boleh kosong).'],
            [
              'Status',
              'Tag Draft (emas) bila status=DRAFT. Selain itu: Aktif (hijau) jika aktif=true, atau Nonaktif jika aktif=false. Tag “Complete” tidak ditampilkan terpisah.',
            ],
            [
              'Aksi',
              'Lanjutkan (DRAFT) / Edit (COMPLETE). Nonaktif / Aktifkan hanya jika status ≠ DRAFT.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Pagination 10 baris, showSizeChanger. Gagal muat: toast Gagal memuat debitur (atau pesan server).',
        },
      ],
    },
    {
      id: 'aktif-nonaktif',
      title: 'Aktifkan / Nonaktifkan',
      blocks: [
        {
          type: 'p',
          text: 'Modal konfirmasi:',
        },
        {
          type: 'ul',
          items: [
            'Judul: Aktifkan debitur? / Nonaktifkan debitur?',
            'Isi: CIF {cif} — {nama} akan diaktifkan kembali / dinonaktifkan. Data tetap tersimpan.',
            'OK: Aktifkan / Nonaktifkan (danger). Batal: Batal.',
            'Sukses server: Debitur diaktifkan kembali. / Debitur dinonaktifkan.',
            'Gagal: toast pesan server, fallback Gagal mengubah status.',
          ],
        },
        {
          type: 'note',
          text: 'Nasabah nonaktif tidak muncul di lookup kredit (aktifOnly default true + status COMPLETE). Data histori tetap ada.',
        },
      ],
    },
    {
      id: 'form-mode',
      title: 'Mode form create / edit',
      blocks: [
        {
          type: 'table',
          headers: ['Mode', 'Judul halaman'],
          rows: [
            ['create', 'Input Data Nasabah'],
            ['edit + DRAFT', 'Lanjutkan Draft — CIF {cif}'],
            ['edit + COMPLETE', 'Edit Nasabah — CIF {cif}'],
          ],
        },
        {
          type: 'p',
          text: 'Deskripsi form: Lengkapi data identitas, alamat, kontak, dan pekerjaan nasabah (perorangan). Badge: Jenis Nasabah: Perorangan. Steps (klikable): Identitas → Alamat → Kontak → Pekerjaan.',
        },
        {
          type: 'p',
          text: 'Jika pengkinianMenunggu: Alert kuning — Perubahan nasabah menunggu otorisasi. Deskripsi: Data yang tampil adalah data tersimpan. Form dikunci sampai permintaan disetujui, ditolak, direvisi, atau dicabut. Seluruh Form disabled; tombol Batal/Sebelumnya tetap bisa.',
        },
      ],
    },
    {
      id: 'step-identitas',
      title: 'Langkah Identitas — field identitas',
      blocks: [
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'CIF',
              'Hanya mode edit, disabled. Diisi server saat create.',
            ],
            [
              'Status Aktif',
              'Hanya mode edit. Switch Aktif / Nonaktif (field aktif). Default create: Aktif.',
            ],
            [
              'NIK',
              'Wajib. Maks 16, numeric. Validasi form: NIK wajib diisi. Live check: harus 16 digit angka; lalu API check-nik. Centang hijau jika available.',
            ],
            [
              'Nomor KK',
              'Opsional. Maks 16. Centang bila panjang teks = 16.',
            ],
            [
              'Nama Lengkap',
              'Wajib di form. Maks 255. Placeholder: Sesuai KTP. Centang bila panjang > 2. Untuk Simpan Final wajib terisi (FE + BE). Draft boleh kosong → server menyimpan nama “Draft — {NIK}”.',
            ],
            ['Nama Panggilan', 'Opsional. Maks 128.'],
            ['Tempat Lahir', 'Opsional. Maks 128.'],
            ['Tanggal Lahir', 'DatePicker format DD/MM/YYYY.'],
            [
              'Jenis Kelamin',
              'Select: LAKI_LAKI→Laki-laki, PEREMPUAN→Perempuan. Placeholder: Pilih. allowClear.',
            ],
            [
              'Status Perkawinan',
              'BELUM_KAWIN→Belum Kawin, KAWIN→Kawin, CERAI_HIDUP→Cerai Hidup, CERAI_MATI→Cerai Mati.',
            ],
            [
              'Kewarganegaraan',
              'WNI / WNA. Default create: WNI.',
            ],
            ['Nama Gadis Ibu Kandung', 'Opsional. Maks 255.'],
            [
              'Agama',
              'Islam, Kristen, Katolik, Hindu, Buddha, Konghucu, Lainnya (value=label).',
            ],
            [
              'Pendidikan Terakhir',
              'SD, SMP, SMA/SMK, D1, D2, D3, S1, S2, S3, Lainnya.',
            ],
            ['NPWP Pribadi', 'Opsional. Maks 20.'],
            ['Email', 'Opsional. Maks 255. Placeholder: nama@email.com.'],
            [
              'Nomor Handphone',
              'Opsional. Maks 32. Placeholder: 08xxxxxxxxxx. Centang bila panjang ≥ 10.',
            ],
          ],
        },
      ],
    },
    {
      id: 'nik-cek',
      title: 'Cek NIK & panel Validasi',
      blocks: [
        {
          type: 'table',
          headers: ['Status / pesan', 'Arti'],
          rows: [
            ['Masukkan NIK untuk cek duplikat', 'NIK kosong (idle).'],
            ['NIK harus 16 digit angka', 'Format FE sebelum API; juga pesan BE check-nik.'],
            ['Memeriksa ketersediaan NIK… / Memeriksa NIK…', 'Debounce ~450 ms, status checking.'],
            ['NIK tersedia, belum terdaftar.', 'available=true dari server.'],
            [
              'NIK sudah terdaftar dengan nomor CIF {cif}',
              'available=false; conflict. Simpan ditolak.',
            ],
            ['NIK wajib diisi.', 'Pesan BE check/create bila kosong.'],
            ['Gagal cek NIK / Gagal memeriksa NIK', 'Fallback error FE/API.'],
          ],
        },
        {
          type: 'p',
          text: 'Panel Validasi & Duplicate Check (kanan): baris status NIK + Nama lengkap terisi + Nomor handphone terisi (centang visual; HP/nama bukan hard-gate simpan kecuali nama untuk final).',
        },
        {
          type: 'ul',
          items: [
            'Simpan saat NIK kosong: NIK wajib diisi untuk menyimpan.',
            'Simpan saat nikStatus=error: toast nikMessage atau NIK tidak valid / sudah terdaftar.',
            'Simpan Final tanpa nama: Nama lengkap wajib diisi untuk menyimpan final.',
            'Tombol Simpan Draft / primary disabled saat nikStatus error atau checking.',
          ],
        },
      ],
    },
    {
      id: 'alamat-ktp-dokumen',
      title: 'Alamat KTP & tab dokumen',
      blocks: [
        {
          type: 'p',
          text: 'Kartu Alamat KTP — Select wilayah berjenjang (showSearch). Anak disabled sampai induk dipilih.',
        },
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            ['Provinsi', 'Level 1. Placeholder: Cari / pilih provinsi. Ganti → reset kab/kec/kel + kode pos.'],
            [
              'Kabupaten / Kota',
              'Hint disabled: Pilih provinsi terlebih dahulu. Placeholder: Cari / pilih kab/kota.',
            ],
            [
              'Kecamatan',
              'Hint: Pilih kab/kota terlebih dahulu.',
            ],
            [
              'Kelurahan / Desa',
              'Hint: Pilih kecamatan terlebih dahulu. Pilih kelurahan → isi otomatis Kode Pos bila ada di master wilayah (boleh diubah manual).',
            ],
            ['Kode Pos', 'Maks 10.'],
            ['RT / RW', 'Maks 4.'],
            ['Alamat Lengkap', 'TextArea. Placeholder: Nama jalan, nomor rumah, dll.'],
            [
              'Alamat domisili berbeda dengan alamat KTP',
              'Checkbox domisiliBerbedaKtp. Default false. Jika tidak dicentang: teks Domisili sama dengan KTP (disalin otomatis saat simpan).',
            ],
          ],
        },
        {
          type: 'p',
          text: 'notFoundContent wilayah: Memuat data wilayah… / Data wilayah tidak tersedia / Tidak ditemukan / atau hint induk.',
        },
        {
          type: 'p',
          text: 'Tab dokumen (Upload picture-card, maxCount 1, JPG/PNG):',
        },
        {
          type: 'ul',
          items: [
            'Foto Nasabah — ketentuan: Format JPG / PNG; Maksimal 2MB; Wajah terlihat jelas.',
            'KTP — Format JPG / PNG; Maksimal 2MB; Seluruh KTP terbaca.',
            'NPWP — Format JPG / PNG; Maksimal 2MB; Opsional jika belum punya NPWP.',
            'Edit: preview foto tersimpan + caption Foto tersimpan — unggah baru untuk mengganti. Loading: Memuat foto {label}… Error: pesan server / Gagal memuat foto.',
            'BE tolak: Ukuran file maksimal 2MB. / Format foto harus JPG atau PNG. / Ekstensi foto harus .jpg / .jpeg / .png.',
          ],
        },
      ],
    },
    {
      id: 'step-alamat',
      title: 'Langkah Alamat — domisili & kepemilikan',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Alamat Domisili & Kepemilikan. Teks: Alamat KTP sudah diisi di langkah Identitas. Lengkapi domisili bila berbeda.',
        },
        {
          type: 'p',
          text: 'Jika checkbox domisili berbeda aktif: Provinsi Domisili, Kab/Kota Domisili, Kecamatan Domisili, Kelurahan Domisili, Kode Pos, RT, RW, Alamat Domisili Lengkap (pola wilayah sama seperti KTP).',
        },
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'Status Kepemilikan Rumah',
              'MILIK_SENDIRI→Milik Sendiri, MILIK_ORANG_TUA→Milik Orang Tua, SEWA_KONTRAK→Sewa/Kontrak, RUMAH_DINAS→Rumah Dinas.',
            ],
            ['Lama Tinggal (tahun)', 'InputNumber ≥ 0.'],
            ['Lama Tinggal (bulan)', 'InputNumber 0–11.'],
          ],
        },
      ],
    },
    {
      id: 'step-kontak',
      title: 'Langkah Kontak',
      blocks: [
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            ['Nomor Handphone', 'Field sama dengan identitas (terikat name yang sama).'],
            ['Telepon Rumah', 'Opsional. Maks 32.'],
            ['Email Utama', 'Field email yang sama. Maks 255.'],
          ],
        },
        {
          type: 'p',
          text: 'Divider Kontak Darurat (maks. 2). Per baris: Nama, Hubungan, No. HP. Tombol Hapus jika >1 baris. Tambah Kontak Darurat (dashed) jika <2. Hanya baris dengan nama terisi yang dikirim ke server.',
        },
      ],
    },
    {
      id: 'step-pekerjaan',
      title: 'Langkah Pekerjaan & penghasilan',
      blocks: [
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'Status Pekerjaan',
              'Karyawan Swasta, PNS, BUMN, Profesional, Wirausaha, TNI/Polri (value=label).',
            ],
            ['Nama Perusahaan / Instansi', 'Maks 255.'],
            ['Bidang Usaha', 'Maks 128.'],
            [
              'Jabatan',
              'Staff, Supervisor, Manajer, Direktur, Pemilik.',
            ],
            ['Tanggal Masuk Kerja', 'DatePicker DD/MM/YYYY.'],
            [
              'Status Kepegawaian',
              'TETAP→Tetap, KONTRAK→Kontrak, PROBATION→Probation.',
            ],
            ['Telepon Kantor', 'Maks 32.'],
            ['NPWP Perusahaan', 'Maks 20.'],
            ['Alamat Kantor (ringkas)', 'TextArea.'],
            ['Penghasilan Pokok / bln', 'InputNumber ≥ 0.'],
            ['Tunjangan Tetap / Tidak Tetap / Penghasilan Lainnya', '≥ 0.'],
            [
              'Total Penghasilan',
              'Readonly = jumlah 4 field penghasilan.',
            ],
            [
              'Biaya Rumah Tangga / Cicilan Kredit Lain / Biaya Pendidikan / Biaya Lainnya',
              '≥ 0.',
            ],
            [
              'Total Pengeluaran',
              'Readonly = jumlah 4 field biaya.',
            ],
            [
              'Sisa Penghasilan',
              'Readonly = total penghasilan − total pengeluaran.',
            ],
          ],
        },
      ],
    },
    {
      id: 'tombol-simpan',
      title: 'Tombol simpan & alur draft/final',
      blocks: [
        {
          type: 'table',
          headers: ['Tombol', 'Arti'],
          rows: [
            ['Batal', 'Kembali ke daftar tanpa simpan.'],
            [
              'Simpan Draft',
              'asDraft=true, kembali ke list. Hanya jika status ≠ COMPLETE dan tidak menunggu otor. Create/update DRAFT.',
            ],
            ['Sebelumnya', 'Turunkan step (tanpa simpan).'],
            [
              'Simpan & Lanjutkan',
              'Status ≠ COMPLETE, step < 3: simpan draft lalu naik step.',
            ],
            [
              'Simpan Final',
              'Status ≠ COMPLETE, step = 3: asDraft=false → status COMPLETE, kembali ke list.',
            ],
            [
              'Lanjutkan (COMPLETE)',
              'Edit COMPLETE, step < 3: hanya naik step UI (tanpa API).',
            ],
            [
              'Simpan (COMPLETE)',
              'Edit COMPLETE, step = 3: buka modal otorisasi pengkinian (bukan simpan langsung).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan sukses (server)', 'Kapan'],
          rows: [
            ['Draft nasabah disimpan. CIF: {cif}', 'Create asDraft.'],
            ['Debitur berhasil ditambahkan. CIF: {cif}', 'Create final.'],
            ['Draft nasabah diperbarui.', 'Update DRAFT asDraft.'],
            ['Debitur berhasil diubah.', 'Update DRAFT → COMPLETE (bukan pengkinian).'],
            ['Perubahan nasabah menunggu otorisasi.', 'Ajukan pengkinian REMOTE.'],
            ['Perubahan nasabah disetujui dan diterapkan.', 'Pengkinian MEJA (setuju langsung).'],
            ['Tidak ada perubahan data.', 'Pengkinian tanpa diff — toast info.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Gate tunggu otor: Perubahan nasabah ini masih menunggu otorisasi.',
            'BE: Data COMPLETE tidak dapat disimpan sebagai draft.',
            'BE: NIK sudah terdaftar dengan nomor CIF {cif}.',
            'Fallback FE: Gagal menyimpan nasabah / Gagal memuat detail / ID debitur tidak ditemukan.',
          ],
        },
      ],
    },
    {
      id: 'otor-pengkinian',
      title: 'Modal otorisasi pengkinian data',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Otorisasi pengkinian data. Teks: Perubahan nasabah COMPLETE tidak langsung disimpan. Pilih petugas otorisasi, lalu minta otorisasi atau setujui langsung di meja.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Opsi dari listKandidat(PENGKINIAN_DATA). Label: {fullName} ({username}). Placeholder: User ber-HAK Pengkinian Data. Validasi field: Pilih assignee. maskClosable false; tutup lewat X.',
            ],
            [
              'Minta Otorisasi',
              'Jalur REMOTE. Hanya assignee. Password tidak ikut divalidasi.',
            ],
            [
              'Password login assignee',
              'Bukan rule wajib pada field, supaya REMOTE tetap jalan. Setuju (MEJA) menolak password kosong di handler.',
            ],
            [
              'Setuju',
              'Jalur MEJA + password. Warning jika password kosong: Lengkapi petugas otorisasi dan password login.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Hak kandidat: PENGKINIAN_DATA (bukan OTOR_TRANSAKSI). Tidak ada jenis limit nominal.',
            'Kosong kandidat → modal Belum ada petugas otorisasi: Tidak ada user ber-HAK Pengkinian Data selain Anda. Atur di Setting → Hak Otorisasi, lalu coba lagi. OK: Mengerti.',
            'Gagal muat kandidat: Gagal memuat petugas otorisasi.',
            'BE konflik lain: Nasabah ini sudah memiliki pengkinian data yang menunggu otorisasi. / Nasabah ini memiliki kredit yang menunggu otorisasi dropping. Pengkinian data tidak dapat diproses.',
          ],
        },
      ],
    },
  ],
}
