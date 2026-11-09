import type { HelpGuide } from '../types'

/** Guide #23 — Kredit (`/proses/kredit`). */
export const KREDIT_GUIDE: HelpGuide = {
  id: 'kredit',
  order: 23,
  title: 'Kredit',
  route: '/proses/kredit',
  menuCode: 'KREDIT',
  summary:
    'Draft kontrak kredit kendaraan (bunga flat): pilih nasabah COMPLETE aktif, produk, plafon/tenor/bunga, biaya; lanjut ke menu Dropping untuk aktivasi.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /proses/kredit. Dibutuhkan menu KREDIT (atau akun SA). Path stub /stub/kredit dialihkan ke sini.',
        },
        {
          type: 'p',
          text: 'Fungsi: mencatat kontrak yang sudah diputus di luar sistem sebagai draft, lalu diajukan dropping di menu Dropping. Tidak ada modal otor di halaman ini — otorisasi dropping ada di /proses/dropping.',
        },
        {
          type: 'p',
          text: 'Deskripsi list: Draft kontrak → Dropping → Setuju (ACTIVE + nomor kontrak / rekening). Nasabah draft tidak muncul di lookup. Breadcrumb: Dashboard → Admin Kredit → Kredit (± Edit Draft / Input Data Kredit).',
        },
        {
          type: 'ul',
          items: [
            'Create/edit hanya menghasilkan/memelihara status DRAFT_INPUT.',
            'Edit & Hapus UI hanya untuk DRAFT_INPUT.',
            'No. Referensi Internal (REF/YYYY/XXXXX) diisi server saat create.',
            'Metode bunga di UI fixed Flat (server: FLAT).',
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
          text: 'Tombol Draft Baru membuka form create. Cari lokal: no. ref, CIF, nama, produk, kontrak, norek, status. Placeholder: Cari no. ref, CIF, nama, produk, kontrak…',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['No. Ref', 'noReferensiInternal.'],
            ['Nasabah', '{CIF} — {nama}.'],
            ['Produk', 'productKode atau -.'],
            ['Status', 'Tag dari statusTag (lihat tabel status).'],
            ['No. Kontrak', 'Terisi setelah ACTIVE; selain itu -.'],
            ['Plafon', 'Format id-ID atau -.'],
            ['Tenor', '{n} bln atau -.'],
            [
              'Aksi',
              'Detail (semua). Untuk DRAFT_INPUT: Lanjutkan, Dropping (navigate /proses/dropping), Hapus.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Pagination 10, showSizeChanger. Gagal muat: Gagal memuat kredit.',
        },
      ],
    },
    {
      id: 'status-tag',
      title: 'Arti status (statusTag)',
      blocks: [
        {
          type: 'table',
          headers: ['Nilai status', 'Tag UI'],
          rows: [
            ['DRAFT_INPUT', 'Draft (emas)'],
            ['MENUNGGU_OTORISASI_DROPPING', 'Menunggu otorisasi (biru)'],
            ['ACTIVE', 'Aktif (hijau)'],
            ['DITOLAK', 'Tolak (merah)'],
            ['PAID_OFF', 'Lunas (ungu)'],
            ['(lain)', 'Tag teks mentah status'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Edit non-draft: Hanya draft yang bisa diedit. Gunakan Detail untuk melihat.',
            'Hapus non-draft: Hanya draft yang bisa dihapus.',
            'BE: Kredit hanya bisa diubah/dihapus saat status DRAFT_INPUT.',
          ],
        },
      ],
    },
    {
      id: 'form-nasabah',
      title: 'Form — Data Nasabah',
      blocks: [
        {
          type: 'p',
          text: 'Judul form create: Input Data Kredit. Edit: Edit Draft Kredit — {noRef}. Deskripsi: Catat kontrak kredit kendaraan (bunga flat) yang sudah diputus di luar sistem. Simpan draft, lalu ajukan dropping di menu Dropping.',
        },
        {
          type: 'p',
          text: 'Jika lastOtorKeterangan ada: Alert kuning Keterangan Otorisasi: {teks} (mis. setelah revisi dropping).',
        },
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'Cari Nasabah',
              'Wajib. Select search (filterOption false). Placeholder: Cari CIF / NIK / nama (aktif & lengkap saja). onSearch → lookupDebitur({ q, aktifOnly: true }). Opsi: {cif} — {nama} ({nik}). notFound: Mencari… / Nasabah tidak ditemukan / masih draft. Rules: Nasabah wajib dipilih.',
            ],
            [
              'No. CIF / Nama Nasabah / NIK',
              'Readonly setelah pilih (kotak ringkasan).',
            ],
            [
              'No. Referensi Internal',
              'Tampil teks sekunder di mode edit setelah ada noRef.',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Lookup BE hanya status COMPLETE + (default) aktif. Nasabah DRAFT / nonaktif tidak muncul. BE create/update: Nasabah nonaktif tidak boleh dipilih untuk draft kredit baru. / Nasabah tidak ditemukan.',
        },
        {
          type: 'p',
          text: 'Simpan tanpa nasabah: Nasabah wajib dipilih untuk menyimpan draft. BE: Nasabah (debtor_id) wajib dipilih.',
        },
      ],
    },
    {
      id: 'form-pengajuan',
      title: 'Form — Detail pengajuan',
      blocks: [
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'Produk Kredit',
              'Select allowClear. Opsi hanya produk aktif: {kode} — {nama}. Ganti produk → isi sukuBungaFlat dari default produk (jika ada) + baris biaya dari biaya default produk.',
            ],
            [
              'Tujuan Penggunaan',
              'Select allowClear: Pembelian kendaraan, Refinancing, Lainnya. Placeholder: Pilih / ketik.',
            ],
            [
              'Harga Kendaraan',
              'InputNumber ≥ 0, format titik ribuan, addon Rp.',
            ],
            [
              'Uang Muka (DP)',
              'InputNumber ≥ 0, Rp.',
            ],
            [
              'Saran plafon (Harga − DP)',
              'Teks helper + link Pakai saran bila plafon belum angka.',
            ],
            [
              'Plafon Kredit',
              'InputNumber ≥ 0, Rp. Centang hijau jika > 0.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'BE: Produk tidak ditemukan. / Produk nonaktif tidak boleh dipilih.',
        },
      ],
    },
    {
      id: 'form-tenor-bunga',
      title: 'Form — Tenor & bunga',
      blocks: [
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            ['Metode Perhitungan Bunga', 'Readonly: Flat.'],
            [
              'Jangka Waktu',
              'tenorBulan, InputNumber ≥ 1, addon Bulan. Centang jika > 0. BE: Tenor harus lebih dari 0 bulan.',
            ],
            [
              'Suku Bunga Flat',
              '≥ 0, step 0,1, addon % p.a. Tooltip: % per tahun (p.a.). Boleh diisi default dari produk.',
            ],
            [
              'Angsuran (preview)',
              'Readonly. Rumus UI: pokok = round(plafon/tenor); bunga = round(plafon×rate/100/12); total = pokok+bunga. Placeholder: Isi plafon, tenor, dan bunga. Catatan: flat §13; belum disimpan ke jadwal.',
            ],
            ['Tanggal Pengajuan', 'DatePicker DD/MM/YYYY. Default create: hari ini (dayjs()).'],
            ['Target Pencairan', 'DatePicker DD/MM/YYYY.'],
            [
              'Tanggal Mulai / JT Pertama',
              'DatePicker. Tooltip: Wajib sebelum Ajukan Dropping — acuan generate jadwal. Centang jika terisi. Wajib FE untuk tombol Simpan & ke Dropping.',
            ],
          ],
        },
      ],
    },
    {
      id: 'info-produk-validasi',
      title: 'Informasi produk & validasi cepat',
      blocks: [
        {
          type: 'p',
          text: 'Kartu Informasi Produk: Kode, Nama, Bunga default (% p.a. atau —), Jenis biaya default (n item / —). Tanpa produk: Pilih produk untuk melihat ringkasan ketentuan.',
        },
        {
          type: 'ul',
          items: [
            '✓/○ Nasabah terpilih',
            '✓/○ Plafon terisi',
            '✓/! Tanggal mulai / JT pertama',
            'LTV {persen}% [(> 90%)] — hanya setelah detailSnapshot punya ltvPercent (setelah simpan/muat detail yang menghitung LTV dari Σ taksasi agunan).',
          ],
        },
      ],
    },
    {
      id: 'form-biaya',
      title: 'Form — Biaya',
      blocks: [
        {
          type: 'p',
          text: 'Teks: Pilih jenis dari Master Kredit + nominal. Mapping Pair 1/2 di Master → Master Kredit. Biaya tidak mengubah rumus angsuran flat.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Jenis biaya',
              'Select. Label: {nama} atau {nama} (COA belum lengkap) jika mappingLengkap=false. Jenis nonaktif yang sudah terikat di draft muncul dengan sufiks (nonaktif).',
            ],
            ['Nominal', 'InputNumber ≥ 0, addon Rp.'],
            ['Hapus', 'Hapus baris Form.List.'],
            ['Tambah baris biaya', 'Tambah baris kosong.'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Baris tanpa jenisBiayaId tidak dikirim.',
            'BE: Jenis biaya Master Kredit wajib dipilih. / Nominal biaya tidak boleh negatif. / Jenis biaya sudah nonaktif dan tidak dapat dipakai.',
            'Gate mapping lengkap dicek saat dropping (preflight), bukan saat Simpan Draft di halaman ini — kecuali label (COA belum lengkap) sudah memperingatkan di dropdown.',
          ],
        },
      ],
    },
    {
      id: 'form-catatan-tombol',
      title: 'Catatan, tombol, hapus',
      blocks: [
        {
          type: 'table',
          headers: ['Label / tombol', 'Arti'],
          rows: [
            [
              'Keterangan / Catatan',
              'TextArea maks 500, showCount. Placeholder: Catatan bebas…. BE: Keterangan maksimal 500 karakter.',
            ],
            ['Batal', 'Kembali ke list.'],
            [
              'Simpan Draft',
              'Persist tanpa navigate. Sukses: Draft kredit berhasil disimpan. No. Ref: {ref} (create) / Draft kredit berhasil diubah. (update). Kembali ke list.',
            ],
            [
              'Simpan & ke Dropping',
              'Disabled jika debtorId atau tanggalMulai kosong. Title disabled: Lengkapi nasabah dan tanggal mulai/JT pertama. Warning klik: Lengkapi nasabah dan tanggal mulai/JT pertama sebelum ke Dropping. Sukses → navigate /proses/dropping.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'canDrop = nasabah terpilih AND tanggal mulai terisi (plafon/produk tidak di-gate di FE untuk tombol ini).',
        },
        {
          type: 'ul',
          items: [
            'Hapus draft: modal Hapus draft kredit? — No. Ref {ref} akan dihapus. OK Hapus / Batal. Sukses: Draft kredit berhasil dihapus.',
            'Fallback: Gagal menyimpan kredit / Gagal menghapus / Gagal memuat detail / Gagal mencari nasabah.',
          ],
        },
      ],
    },
    {
      id: 'modal-detail',
      title: 'Modal Overview Detail',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Overview Kredit — {noRef}. Tombol Tutup. Menampilkan nasabah, statusTag, kontrak/rekening bila ada, produk, plafon/tenor/bunga, LTV (— (belum ada Σ nilai taksasi agunan) atau persen + peringatan > 90%), daftar agunan ringkas.',
        },
        {
          type: 'p',
          text: 'Teks: Kelola di menu Agunan. Bukan syarat dropping. Tabel agunan kosong: Belum ada agunan. Kolom: Kendaraan, No. Polisi, Taksasi, Foto.',
        },
      ],
    },
  ],
}
