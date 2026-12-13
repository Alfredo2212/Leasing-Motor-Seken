import type { HelpGuide } from '../types'

/** Guide #36 — Laporan Buku Besar (mutasi + saldo per leaf COA). */
export const LAPORAN_BUKU_BESAR_GUIDE: HelpGuide = {
  id: 'laporan-buku-besar',
  order: 36,
  title: 'Laporan Buku Besar',
  route: '/pelaporan/buku-besar',
  menuCode: 'LAPORAN_BUKU_BESAR',
  summary:
    'Mutasi Buku Besar per COA leaf + saldo awal/akhir: pilih akun, rentang tanggal, Muat, ringkasan sifat akun, export Excel/PDF. Path lama /pembukuan/gl dan /stub/gl dialihkan ke sini.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/buku-besar. Dibutuhkan menu LAPORAN_BUKU_BESAR (atau akun SA). Judul: Laporan Buku Besar. Teks: Pilih akun leaf dan periode untuk melihat mutasi + saldo awal/akhir.',
        },
        {
          type: 'ul',
          items: [
            'Redirect path lama: /pembukuan/gl dan /stub/gl → /pelaporan/buku-besar.',
            'Bukan Laporan Jurnal. Kolom mengikuti preferensi Setting → Kolom Laporan (kode BUKU_BESAR).',
            'Gagal muat opsi leaf / tanggal sistem awal: Gagal memuat data awal Buku Besar, atau pesan server.',
          ],
        },
      ],
    },
    {
      id: 'filter',
      title: 'Filter dan Muat',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Pilih COA leaf',
              'Select searchable. Placeholder Pilih COA leaf. Opsi: {kode} — {nama} (dari listGl). allowClear. Ganti pilihan mengosongkan data tabel.',
            ],
            [
              'Range tanggal',
              'RangePicker DD/MM/YYYY, allowClear false. Default: tanggal sistem–tanggal sistem.',
            ],
            ['Muat', 'Ambil Buku Besar untuk coaId + from–to.'],
            [
              'Export',
              'Dropdown Export Excel / Export PDF. Tombol + menu disabled selama belum ada data hasil Muat.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Tanpa COA: warning Pilih akun COA leaf terlebih dahulu.',
            'from > to: Tanggal dari tidak boleh setelah tanggal sampai.',
            'Gagal tanggal sistem saat Muat tanpa range: Gagal memuat tanggal sistem.',
            'Gagal Muat: Gagal memuat Buku Besar, atau pesan server; data dikosongkan.',
          ],
        },
      ],
    },
    {
      id: 'ringkasan-akun',
      title: 'Ringkasan akun (setelah Muat)',
      blocks: [
        {
          type: 'p',
          text: 'Baris: {kode} — {nama} · tag {rootLabel} · petunjuk sifat: ASET/BEBAN → Saldo = Debet − Kredit; KEWAJIBAN/EKUITAS/PENDAPATAN → Saldo = Kredit − Debet; selainnya → Saldo mengikuti sifat akun. Lalu: Periode {from} – {to} · Tanggal sistem {tanggalSistem}.',
        },
      ],
    },
    {
      id: 'tabel',
      title: 'Tabel mutasi dan saldo',
      blocks: [
        {
          type: 'p',
          text: 'Baris pertama bisa jenis SALDO_AWAL; sisanya MUTASI. Pagination: tidak (pagination={false}). Empty: Tidak ada baris jika sudah ada data; jika belum Muat: Pilih COA leaf dan periode, lalu klik Muat. Footer summary: label Saldo Akhir + totalDebet / totalKredit / saldoAkhir pada kolom terkait.',
        },
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            [
              'tanggal — Tanggal',
              'DD/MM/YYYY; baris SALDO_AWAL = —.',
            ],
            [
              'waktu — Waktu',
              'HH:MM:SS:cs Asia/Jakarta; SALDO_AWAL = —.',
            ],
            [
              'noTransaksi — No. Transaksi',
              'noBukti; SALDO_AWAL = —.',
            ],
            [
              'user — User',
              'createdByUsername atau SISTEM; SALDO_AWAL = —.',
            ],
            [
              'otor — Otor',
              'authorizedByUsername atau -; SALDO_AWAL = —.',
            ],
            [
              'keteranganSistem — Keterangan Sistem',
              'SALDO_AWAL menampilkan Saldo Awal; selainnya teks atau —.',
            ],
            [
              'keteranganUser — Keterangan User',
              'SALDO_AWAL = —; selainnya teks clamped.',
            ],
            ['cabang — Cabang', 'Tag kode cabang mutasi, atau —. Saldo awal = —.'],
            ['debet — Debet', 'Rp; SALDO_AWAL / null = —.'],
            ['kredit — Kredit', 'Rp; SALDO_AWAL / null = —.'],
            ['saldo — Saldo', 'saldoRunning Rp (termasuk baris saldo awal).'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog).',
        },
      ],
    },
    {
      id: 'export',
      title: 'Export Excel / PDF',
      blocks: [
        {
          type: 'table',
          headers: ['Aksi', 'Pesan'],
          rows: [
            [
              'Klik export tanpa data',
              'Muat Buku Besar terlebih dahulu sebelum mengekspor.',
            ],
            ['Export Excel sukses', 'Excel Buku Besar berhasil diunduh'],
            ['Export PDF sukses', 'PDF Buku Besar berhasil diunduh'],
            ['Gagal Excel', 'Gagal export Excel, atau pesan error'],
            ['Gagal PDF', 'Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'p',
          text: 'Prefs Kolom Laporan di-reload sebelum export; payload = response Buku Besar yang sedang dimuat.',
        },
      ],
    },
  ],
}
