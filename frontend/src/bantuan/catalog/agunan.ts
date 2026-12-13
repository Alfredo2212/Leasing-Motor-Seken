import type { HelpGuide } from '../types'

/** Guide #25 — Agunan (`/proses/agunan`). */
export const AGUNAN_GUIDE: HelpGuide = {
  id: 'agunan',
  order: 25,
  title: 'Agunan',
  route: '/proses/agunan',
  menuCode: 'AGUNAN',
  summary:
    'Kelola agunan kendaraan per kredit: draft longgar, Complete wajib kredit terkait, cek ganda, foto, dan pengkinian COMPLETE ber-otorisasi PENGKINIAN_DATA.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /proses/agunan. Dibutuhkan menu AGUNAN (atau akun SA). Path stub /stub/agunan dialihkan ke sini.',
        },
        {
          type: 'p',
          text: 'Fungsi: mencatat jaminan kendaraan (merk, identitas, STNK/BPKB, taksasi, foto). Deskripsi list: Kelola agunan kendaraan per kredit. Draft bisa dilanjutkan kapan saja. Complete wajib terikat satu kredit. Breadcrumb: Dashboard → Admin Kredit → Agunan (± Edit / Input Data Agunan).',
        },
        {
          type: 'ul',
          items: [
            'Status: DRAFT | COMPLETE.',
            'Simpan Draft boleh tanpa kredit terkait.',
            'Simpan (Complete) wajib pilih kredit; edit COMPLETE → modal otor PENGKINIAN_DATA (bukan tulis langsung).',
            'Deep link ?action=tambah membuka form create + toast: Tambah agunan untuk kredit ACTIVE yang belum punya agunan COMPLETE.',
            'Agunan bukan syarat dropping (teks di Overview Kredit).',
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
          text: 'Tombol Tambah Agunan. Cari lokal: id, no. ref, kontrak, CIF/nama, jenis/merk/tipe, nopol, status. Placeholder: Cari no. ref, kontrak, nasabah, nopol, merk… Empty: Belum ada agunan. Pagination 10. Gagal: Gagal memuat agunan.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['ID', 'id agunan.'],
            [
              'Status',
              'Tag Draft (emas) / Complete (hijau).',
            ],
            [
              'Kredit',
              '— jika tanpa loan; selain itu {noRef} / {nomorKontrak}.',
            ],
            ['Nasabah', '{CIF} — {nama} atau —.'],
            ['Kendaraan', 'jenis + merk + tipe.'],
            ['No. Polisi', 'atau —.'],
            ['Taksasi', 'format id-ID atau —.'],
            ['Foto', 'jumlahFoto.'],
            [
              'Aksi',
              'Lanjutkan (DRAFT) / Edit (COMPLETE).',
            ],
          ],
        },
      ],
    },
    {
      id: 'form-kontrak',
      title: 'Form — Informasi kontrak',
      blocks: [
        {
          type: 'p',
          text: 'Judul create: Input Data Agunan Kendaraan. Edit DRAFT: Lanjutkan Draft Agunan — #{id}. Edit COMPLETE: Edit Agunan — #{id}. Deskripsi: Lengkapi informasi kendaraan sebagai jaminan pembiayaan. Data dipakai untuk analisa dan perhitungan PPKA (nilai taksasi). Aksi: Lihat Daftar Agunan.',
        },
        {
          type: 'p',
          text: 'Jika pengkinianMenunggu: Alert Perubahan agunan menunggu otorisasi. + deskripsi form dikunci sampai putusan. Form disabled.',
        },
        {
          type: 'p',
          text: 'Hint: Draft boleh tanpa kredit. Simpan (Complete) wajib pilih satu kredit terkait.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Kredit terkait',
              'RekeningKreditSearchInput, activeOnly=false (semua status). Extra: Cari no. rekening / nama / CIF (semua status). Draft boleh tanpa kredit. Placeholder: Cari no. rekening / nama / CIF. Field loanContractId hidden.',
            ],
            [
              'Konteks terpilih',
              'No. Referensi, No. Kontrak, Nasabah, Status Kredit.',
            ],
            [
              'Hapus pilihan kredit',
              'Link; clear selection (kecuali saat menunggu otor).',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'FE Complete tanpa kredit: Kredit terkait wajib dipilih untuk Simpan (Complete).',
            'BE: Kredit terkait wajib dipilih untuk status Complete. / Kredit tidak ditemukan.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: Toast deep-link menyebut “kredit ACTIVE yang belum punya agunan COMPLETE”, tetapi picker form mencari semua status (activeOnly=false) dan server Complete hanya mensyaratkan loanContractId valid — tidak memvalidasi status ACTIVE / unique COMPLETE di gate simpan UI ini.',
        },
      ],
    },
    {
      id: 'form-kendaraan',
      title: 'Form — Data kendaraan',
      blocks: [
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'Jenis Kendaraan',
              'Input bebas. Placeholder: Contoh: Sepeda Motor. Bukan dropdown enum.',
            ],
            ['Merk', 'Placeholder: Contoh: Honda.'],
            ['Type', 'Field tipe. Placeholder: Contoh: Beat CBS.'],
            [
              'Tahun Pembuatan',
              'InputNumber 1980–2100.',
            ],
            [
              'Nomor Polisi',
              'Placeholder: Contoh: B 1234 KLM.',
            ],
            ['Warna', 'Input bebas.'],
            ['Nomor Mesin', 'Input bebas; ikut cek ganda.'],
            ['Nomor Rangka', 'Input bebas; ikut cek ganda.'],
          ],
        },
      ],
    },
    {
      id: 'form-stnk-bpkb',
      title: 'Form — STNK & BPKB',
      blocks: [
        {
          type: 'table',
          headers: ['Blok', 'Label', 'Arti'],
          rows: [
            ['STNK', 'Nomor STNK', 'Input.'],
            [
              'STNK',
              'Tanggal Berlaku (mulai)',
              'DatePicker format YYYY-MM-DD.',
            ],
            [
              'STNK',
              's/d (Tanggal berakhir)',
              'DatePicker YYYY-MM-DD.',
            ],
            ['BPKB', 'Atas Nama', 'bpkbAtasNama.'],
            ['BPKB', 'Nomor BPKB', 'Ikut cek ganda.'],
            [
              'BPKB',
              'Tanggal Dikeluarkan',
              'DatePicker YYYY-MM-DD.',
            ],
            ['BPKB', 'Pemilik', 'bpkbPemilik.'],
          ],
        },
      ],
    },
    {
      id: 'form-taksasi-foto',
      title: 'Nilai taksasi, keterangan, foto',
      blocks: [
        {
          type: 'table',
          headers: ['Label', 'Arti'],
          rows: [
            [
              'Nilai Taksasi',
              'InputNumber ≥ 0, format titik, placeholder Rp. Dipakai analisa/LTV/PPKA (lihat deskripsi halaman).',
            ],
            [
              'Keterangan',
              'TextArea maks 500, showCount. Placeholder: Catatan bebas.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Foto Agunan: Upload gambar biasa (JPG/PNG, maks. 2MB per file). Tanpa GPS. Slot bebas. Maks 12 file baru di Upload. Preview foto existing + Hapus (masuk hapusFotoIds). Hint: Format: JPG/PNG. Maks. 2 MB per file.',
        },
        {
          type: 'ul',
          items: [
            'BE: Ukuran file maksimal 2MB. / Format foto harus JPG atau PNG. / Ekstensi foto harus .jpg / .jpeg / .png.',
            'Hapus foto API langsung pada COMPLETE ditolak: Hapus foto agunan COMPLETE dilakukan dari form edit agar masuk pengajuan pengkinian. (UI memakai alur form + pengkinian.)',
          ],
        },
      ],
    },
    {
      id: 'cek-ganda',
      title: 'Peringatan agunan ganda',
      blocks: [
        {
          type: 'p',
          text: 'Sebelum commit, API cek-ganda (nomor rangka, mesin, BPKB; excludeId saat edit). Jika conflict: modal PeringatanModal judul Agunan yang sama masih aktif.',
        },
        {
          type: 'p',
          text: 'Pesan: Nomor rangka, nomor mesin, dan nomor BPKB ini sudah tercatat pada kredit yang masih aktif. [Ditemukan {n} agunan.] Apakah Anda yakin untuk melanjutkan?',
        },
        {
          type: 'p',
          text: 'Fakta yang ditampilkan: Nomor rangka/mesin/BPKB, No. referensi (+ nomor kontrak bila ada), Nasabah; bila sisa match: Lainnya — Masih ada {sisa} agunan lain pada kredit aktif.',
        },
        {
          type: 'note',
          text: 'Sakelar/cek ganda bersifat soft: user bisa konfirmasi lanjut. Bila sakelar mati atau tidak cocok, conflict=false dan simpan langsung jalan (komentar API).',
        },
      ],
    },
    {
      id: 'simpan-tombol',
      title: 'Tombol Simpan Draft / Simpan',
      blocks: [
        {
          type: 'table',
          headers: ['Tombol', 'Arti'],
          rows: [
            ['Batal', 'Kembali ke list.'],
            [
              'Simpan Draft',
              'asDraft=true. Hanya jika status ≠ COMPLETE dan tidak menunggu otor. Disabled saat dialog ganda terbuka.',
            ],
            [
              'Simpan',
              'Create/update non-COMPLETE: asDraft=false → COMPLETE (butuh kredit). Edit COMPLETE: buka modal otorisasi pengkinian dulu.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan sukses', 'Kapan'],
          rows: [
            ['Draft agunan disimpan.', 'Create draft.'],
            ['Agunan berhasil ditambahkan.', 'Create complete.'],
            ['Draft agunan diperbarui.', 'Update draft asDraft.'],
            ['Agunan berhasil diubah.', 'Update draft → complete.'],
            ['Perubahan agunan menunggu otorisasi.', 'Pengkinian REMOTE.'],
            ['Perubahan agunan disetujui dan diterapkan.', 'Pengkinian MEJA.'],
            ['Tidak ada perubahan data.', 'Toast info (tanpa diff).'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Gate tunggu: Perubahan agunan ini masih menunggu otorisasi.',
            'BE: Data COMPLETE tidak dapat disimpan sebagai draft.',
            'Fallback: Gagal menyimpan agunan / Gagal memuat detail.',
          ],
        },
      ],
    },
    {
      id: 'otor-pengkinian',
      title: 'Modal otorisasi pengkinian',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Otorisasi pengkinian data. Teks: Perubahan agunan COMPLETE tidak langsung disimpan. Pilih petugas otorisasi, lalu minta otorisasi atau setujui langsung di meja.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Tukang otor',
              'listKandidat(PENGKINIAN_DATA). Placeholder: User ber-HAK Pengkinian Data. Validasi field: Pilih assignee. maskClosable false; tutup lewat X.',
            ],
            [
              'Minta Otorisasi',
              'Jalur REMOTE. Hanya assignee. Nonaktif saat dialog agunan ganda terbuka.',
            ],
            [
              'Password login assignee',
              'Bukan rule wajib pada field, supaya REMOTE tetap jalan. Setuju (MEJA) menolak password kosong di handler.',
            ],
            [
              'Setuju',
              'Jalur MEJA + password. Warning jika password kosong: Lengkapi petugas otorisasi dan password login. Nonaktif saat dialog agunan ganda terbuka.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Hak: PENGKINIAN_DATA. Tanpa limit nominal.',
            'Kosong kandidat → Belum ada petugas otorisasi: Tidak ada user ber-HAK Pengkinian Data selain Anda. Atur di Setting → Hak Otorisasi, lalu coba lagi.',
            'BE: Agunan ini sudah memiliki pengkinian data yang menunggu otorisasi. / Agunan ini terikat kredit yang menunggu otorisasi dropping. Pengkinian data tidak dapat diproses.',
          ],
        },
      ],
    },
  ],
}
