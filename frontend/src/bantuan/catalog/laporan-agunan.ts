import type { HelpGuide } from '../types'

/** Guide #40 — Laporan Agunan (console + detail foto). Bukan guide Agunan proses. */
export const LAPORAN_AGUNAN_GUIDE: HelpGuide = {
  id: 'laporan-agunan',
  order: 40,
  title: 'Laporan Agunan',
  route: '/pelaporan/agunan',
  menuCode: 'LAPORAN_AGUNAN',
  summary:
    'Console agunan status Complete: cari, export Excel/PDF. Detail read-only: kendaraan, STNK, BPKB, nilai/keterangan, grid foto (perbesar modal) + export detail.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/agunan. Dibutuhkan menu LAPORAN_AGUNAN (atau akun SA). Judul: Laporan Agunan. Teks: Console per agunan status Complete. Klik baris atau Detail untuk melihat ringkasan agunan.',
        },
        {
          type: 'ul',
          items: [
            'Detail: /pelaporan/agunan/:agunanId.',
            'Bukan menu Agunan proses (/proses/agunan) — di sini hanya laporan read-only.',
            'Kolom mengikuti Setting → Kolom Laporan (kode AGUNAN). Kolom no dan aksi terkunci; aksi tidak ikut export.',
          ],
        },
      ],
    },
    {
      id: 'list',
      title: 'List — filter, kolom, export',
      blocks: [
        {
          type: 'table',
          headers: ['Alert posisi', 'Teks exact (pola)'],
          rows: [
            ['Message (ada tanggal)', 'Posisi per tanggal sistem: {DD/MM/YYYY}'],
            ['Message (loading)', 'Memuat tanggal sistem…'],
            ['Message (kosong)', 'Tanggal sistem belum tersedia'],
            [
              'Description',
              '{n} agunan sesuai filter. Hanya status Complete; Complete tanpa rekening kredit tetap ditampilkan.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Cari',
              'Placeholder No. polisi / norek / CIF / nama / merk / tipe. Enter = Terapkan.',
            ],
            ['Terapkan', 'listLaporanAgunan.'],
            ['Reset', 'resetFields lalu load {}.'],
            ['Export', 'Export Excel / Export PDF (prefs dimuat ulang).'],
          ],
        },
        {
          type: 'p',
          text: 'Gagal: toast (fallback Gagal memuat laporan agunan) + alert Gagal memuat data + Coba lagi. Empty: Tidak ada agunan sesuai filter; error: Data tidak dapat ditampilkan. Navigasi: klik baris atau Detail.',
        },
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['no — No', 'Index 1-based (locked).'],
            ['nomorPolisi — No. Polisi', 'Atau —.'],
            ['merkTipe — Merk/Tipe', 'merk / tipe digabung; kosong → —.'],
            ['nomorRekeningKredit — No. Rekening Kredit', 'Atau —.'],
            ['nomorKontrak — No. Kontrak', 'Atau —.'],
            ['debtorCif — CIF', 'Atau —.'],
            ['debtorNama — Nama', 'Ellipsis.'],
            ['nilaiTaksasi — Nilai Taksasi', 'Rp.'],
            ['jumlahFoto — Jml Foto', 'Angka id-ID.'],
            ['aksi — Aksi', 'Link Detail (locked, tidak export).'],
          ],
        },
        {
          type: 'p',
          text: 'Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey id.',
        },
        {
          type: 'table',
          headers: ['Export console', 'Pesan'],
          rows: [
            ['0 baris', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel laporan agunan berhasil diunduh'],
            ['PDF sukses', 'PDF laporan agunan berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog AGUNAN).',
        },
      ],
    },
    {
      id: 'detail',
      title: 'Detail agunan',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Laporan Agunan — Detail. Teks: Ringkasan data agunan Complete (read-only) beserta foto terlampir. Tag status + nomor polisi bila ada. Tombol Export (Excel/PDF).',
        },
        {
          type: 'table',
          headers: ['Error / loading', 'Teks'],
          rows: [
            [
              'ID invalid (alert)',
              'ID agunan tidak valid — Parameter ID pada URL kosong atau bukan angka yang valid. Buka ulang dari console laporan agunan.',
            ],
            ['ID invalid (state)', 'ID agunan tidak valid.'],
            [
              'Judul alert (pola)',
              'Agunan tidak dapat ditampilkan (pesan mengandung draft / tidak complete) | Agunan tidak ditemukan | Akses ditolak | Gagal memuat detail',
            ],
            ['Fallback toast', 'Gagal memuat detail agunan'],
            ['Loading', 'Memuat detail agunan…'],
            ['Aksi', 'Coba lagi + Kembali'],
          ],
        },
        {
          type: 'table',
          headers: ['Section / field', 'Arti'],
          rows: [
            ['Ringkasan', 'No. Rekening Kredit; Status; ID Agunan.'],
            [
              'Data Kendaraan',
              'Jenis Kendaraan; Merk; Type; Tahun Pembuatan; Nomor Polisi; Warna; Nomor Mesin; Nomor Rangka.',
            ],
            [
              'STNK',
              'Nomor STNK; Tanggal Berlaku (mulai); s/d (Tanggal berakhir) — DD/MM/YYYY.',
            ],
            [
              'BPKB',
              'Atas Nama; Nomor BPKB; Tanggal Dikeluarkan; Pemilik.',
            ],
            [
              'Nilai Taksasi & Keterangan',
              'Nilai Taksasi (Rp); Keterangan; Dibuat / Diperbarui (locale id-ID tanggal+jam).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Foto Agunan', 'Arti'],
          rows: [
            [
              'Kosong',
              'Tidak ada foto — Agunan ini belum memiliki foto terlampir.',
            ],
            [
              'Ada foto',
              'Hint: {n} foto. Klik gambar untuk memperbesar. Placeholder Memuat… / pesan error foto / Foto tidak tersedia. Modal preview judul = nama file atau Foto {urutan+1}.',
            ],
            ['Gagal blob foto', 'Fallback Gagal memuat foto (ditampilkan di kartu).'],
          ],
        },
        {
          type: 'table',
          headers: ['Export detail', 'Pesan'],
          rows: [
            [
              'Tanpa data',
              'Data detail belum tersedia untuk diekspor (tombol biasanya disabled).',
            ],
            ['Excel sukses', 'Excel detail agunan berhasil diunduh'],
            ['PDF sukses', 'PDF detail agunan berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'p',
          text: 'Footer: Kembali + link console laporan agunan. Export detail menyertakan daftar nama file foto (bukan binary gambar di file).',
        },
        {
          type: 'note',
          text: 'needs-review: label field Type (bukan Tipe) di section Data Kendaraan mengikuti teks UI exact.',
        },
      ],
    },
  ],
}
