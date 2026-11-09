import type { HelpGuide } from '../types'

/** Guide #26 — Jadwal Angsuran (`/proses/jadwal`). */
export const JADWAL_GUIDE: HelpGuide = {
  id: 'jadwal',
  order: 26,
  title: 'Jadwal Angsuran',
  route: '/proses/jadwal',
  menuCode: 'JADWAL',
  summary:
    'Daftar kredit ACTIVE dan modal detail jadwal resmi dari database. Baca saja: tidak ada generate, ubah baris, atau otorisasi di halaman ini.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /proses/jadwal. Dibutuhkan menu JADWAL (atau akun SA). Path stub /stub/jadwal dialihkan ke sini.',
        },
        {
          type: 'p',
          text: 'Judul: Jadwal Angsuran. Teks sekunder: Kredit ACTIVE setelah otorisasi Setuju. Detail menampilkan jadwal resmi dari database (bukan estimasi preview).',
        },
        {
          type: 'ul',
          items: [
            'List memuat listKredit() lalu hanya status ACTIVE. Kredit DRAFT, menunggu dropping, ditolak, atau PAID_OFF tidak muncul.',
            'Tombol Detail membuka modal JadwalNotebookPreview mode live: GET kredit + GET /api/kredit/{id}/jadwal. Tidak menulis database.',
            'Tidak ada tombol generate, hitung ulang, edit angsuran, atau ajukan otor di menu ini.',
            'Cetak PDF hanya ada di dalam modal detail (mode live), bukan di tabel list.',
          ],
        },
      ],
    },
    {
      id: 'daftar',
      title: 'Daftar kredit ACTIVE',
      blocks: [
        {
          type: 'p',
          text: 'Pencarian lokal (tidak memanggil ulang server): placeholder Cari no kontrak / no ref / rekening / CIF / nama. Cocok ke nomor kontrak, no. referensi internal, nomor rekening kredit, CIF, nama debitur, atau kode produk. Tombol Muat ulang memanggil list ulang. Pagination 20, pemilih ukuran halaman aktif. Kosong: Tidak ada kredit ACTIVE. Gagal muat: Gagal memuat daftar kredit (atau pesan server).',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['Nomor Kontrak', 'nomorKontrak, atau — jika kosong.'],
            ['No. Ref', 'noReferensiInternal.'],
            ['No. Rekening', 'nomorRekeningKredit, atau — jika kosong.'],
            ['Nasabah', '{CIF atau —} — {nama atau —}.'],
            ['Produk', 'Kode produk, atau —.'],
            ['Plafon', 'Angka format id-ID (tanpa awalan Rp), atau —.'],
            ['Tenor', '{n} bln, atau —.'],
            ['Status', 'Tag hijau berisi teks status mentah. Di list ini selalu ACTIVE.'],
            ['Aksi', 'Detail — membuka modal jadwal resmi.'],
          ],
        },
      ],
    },
    {
      id: 'detail',
      title: 'Modal detail jadwal resmi',
      blocks: [
        {
          type: 'p',
          text: 'Judul modal: Jadwal Angsuran Kredit. Subjudul: Jadwal resmi setelah otorisasi Setuju — data dari database. Tag status kredit (hijau). Tidak ada watermark PREVIEW dan tidak ada tag PREVIEW — itu hanya mode estimasi di menu lain.',
        },
        {
          type: 'p',
          text: 'Tombol Cetak Tabel Angsuran (PDF) mengunduh PDF dari data yang sedang tampil. Sukses: PDF jadwal angsuran berhasil diunduh. Gagal: pesan error, atau Gagal mencetak PDF.',
        },
        {
          type: 'p',
          text: 'Jika data gagal dimuat: toast pesan server, atau Gagal memuat jadwal angsuran. Kredit tidak ditemukan memakai pesan server Kredit tidak ditemukan. Alert kuning: Jadwal tidak tersedia — Kredit mungkin belum aktif atau jadwal belum digenerate setelah otorisasi. Tabel kosong: Belum ada baris angsuran.',
        },
        {
          type: 'table',
          headers: ['Label ringkasan', 'Arti'],
          rows: [
            ['No. Referensi', 'noReferensiInternal kredit.'],
            ['Nomor Kontrak', 'nomorKontrak, atau —. Di mode live tidak di-redupkan.'],
            ['No. Rekening Kredit', 'Hanya mode live. nomorRekeningKredit atau —.'],
            ['Nama Nasabah', 'Nama, lalu · CIF jika ada.'],
            ['Produk', 'Nama produk, lalu (kode) jika ada.'],
            ['Harga Kendaraan', 'Rp format id-ID, atau —.'],
            ['Uang Muka', 'Rp format id-ID, atau —.'],
            ['Plafon Kredit', 'Rp format id-ID, atau —.'],
            ['Jangka Waktu', '{tenor} Bulan, atau —.'],
            [
              'Suku Bunga',
              '{sukuBungaFlat} % p.a. ({metodeBunga atau FLAT}). Kosong → —.',
            ],
            ['Tanggal Mulai / JT Pertama', 'tanggalMulai, format tanggal id-ID.'],
            ['Tanggal Pengajuan', 'tanggalPengajuan.'],
            ['Target Pencairan', 'targetPencairan.'],
          ],
        },
        {
          type: 'p',
          text: 'Baris Agunan muncul jika agunan pertama punya merk/tipe atau nomor polisi: merk + tipe · nomor polisi · jenis kendaraan. Hanya agunan indeks pertama. Daftar Biaya (nama + nominal) muncul jika kredit punya baris biaya. Tidak ada catatan estimasi di mode live.',
        },
        {
          type: 'table',
          headers: ['Kartu angka', 'Sumber di mode live'],
          rows: [
            ['Total Angsuran', 'Jumlah kolom total seluruh baris jadwal.'],
            [
              'Angsuran Pokok / Bulan',
              'Pokok baris angsuran pertama (no terkecil), bukan rata-rata.',
            ],
            ['Angsuran Bunga / Bulan', 'Bunga baris pertama.'],
            ['Total Angsuran / Bulan', 'Total baris pertama.'],
          ],
        },
      ],
    },
    {
      id: 'tabel-angsuran',
      title: 'Tabel Angsuran',
      blocks: [
        {
          type: 'p',
          text: 'Judul bagian: Tabel Angsuran. Pagination 12 baris, tanpa ubah ukuran halaman. Semua sel baca saja.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['No.', 'noAngsuran.'],
            ['Tanggal Jatuh Tempo', 'tglJatuhTempo, format tanggal id-ID.'],
            ['Angsuran Pokok (Rp)', 'pokok jadwal (nilai tersimpan), awalan Rp.'],
            ['Angsuran Bunga (Rp)', 'bunga jadwal tersimpan.'],
            ['Total Angsuran (Rp)', 'total baris tersimpan.'],
            [
              'Sisa Pokok (Rp)',
              'Dihitung di layar: mulai dari plafon, tiap baris dikurangi pokok jadwal baris itu (urutan no angsuran). Bukan kolom sisa pokok tersimpan di database.',
            ],
            ['Status', 'Tag warna sesuai kode status. Lihat tabel status.'],
          ],
        },
        {
          type: 'table',
          headers: ['Kode', 'Label', 'Warna tag'],
          rows: [
            ['BEFOREDUE', 'Belum Jatuh Tempo', 'biru'],
            ['DUE', 'Jatuh Tempo', 'oranye'],
            ['OVERDUE', 'Tunggak', 'merah'],
            ['PARTIAL', 'Sebagian', 'emas'],
            ['PAID', 'Lunas', 'hijau'],
            ['lainnya / kosong', 'teks mentah, atau —', 'default'],
          ],
        },
        {
          type: 'p',
          text: 'Baris Total di bawah tabel menjumlahkan pokok, bunga, dan total. Sel Sisa Pokok pada baris Total selalu —. Denda, sisa bunga, dan hari tunggak tidak ditampilkan sebagai kolom di modal ini.',
        },
      ],
    },
  ],
}
