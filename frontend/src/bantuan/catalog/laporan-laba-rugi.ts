import type { HelpGuide } from '../types'

/** Guide #43 — Laporan Laba Rugi (ringkasan + detail seksi). Tanpa prefs Kolom Laporan. */
export const LAPORAN_LABA_RUGI_GUIDE: HelpGuide = {
  id: 'laporan-laba-rugi',
  order: 43,
  title: 'Laporan Laba Rugi',
  route: '/pelaporan/laba-rugi',
  menuCode: 'LAPORAN_LABA_RUGI',
  summary:
    'Ringkasan Pendapatan dan Beban + bar Laba Rugi Tahun Berjalan: filter Periode + Pembanding, Tampilkan, kartu seksi, export console Excel/PDF. Detail /pelaporan/laba-rugi/:section (pendapatan|beban) dengan pohon COA L2→L5.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/laba-rugi. Dibutuhkan menu LAPORAN_LABA_RUGI (atau akun SA). Judul: Laporan Laba Rugi. Teks: Ringkasan pendapatan dan beban. Klik judul seksi untuk melihat rincian akun.',
        },
        {
          type: 'ul',
          items: [
            'Detail seksi: /pelaporan/laba-rugi/:section dengan section = pendapatan | beban. Query periode & pembanding dipertahankan.',
            'Tanpa preferensi Setting → Kolom Laporan. Warna COA mengikuti preferensi warna COA bila ada.',
            'Muat awal otomatis dari query URL (YYYY-MM-DD; YYYY-MM → hari pertama bulan).',
            'Bukan Laporan Neraca — di sini tidak ada alert “belum seimbang”.',
          ],
        },
      ],
    },
    {
      id: 'alert-filter',
      title: 'Alert posisi, filter, validasi',
      blocks: [
        {
          type: 'table',
          headers: ['Alert posisi (info)', 'Teks exact (pola)'],
          rows: [
            ['Message (loading)', 'Memuat tanggal sistem…'],
            ['Message (kosong)', 'Tanggal sistem belum tersedia'],
            ['Message (periode = sistem)', 'Posisi per tanggal sistem: {DD/MM/YYYY}'],
            [
              'Message (periode ≠ sistem)',
              'Tanggal sistem: {sistem} · Menampilkan posisi per {periode}',
            ],
            [
              'Description',
              'Nominal posisi per tanggal Periode (dan Pembanding bila diisi). Tanggal setelah tanggal sistem tidak diizinkan.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Periode',
              'DatePicker DD/MM/YYYY, allowClear false, wajib. disabledDate setelah tanggal sistem. Rules: Periode wajib diisi.',
            ],
            [
              'Pembanding',
              'DatePicker DD/MM/YYYY, allowClear. Opsional; sama dengan Periode → diabaikan.',
            ],
            ['Tampilkan', 'Muat Layer 1 pendapatan + beban + laba rugi.'],
            [
              'Reset',
              'Muat dengan periode = tanggalSistem, pembanding = null (butuh data).',
            ],
            [
              'Export',
              'Dropdown Export Excel / Export PDF. Disabled bila belum ada data / exporting.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Warning: Periode wajib diisi.',
            'Warning: Periode tidak boleh setelah tanggal sistem.',
            'Warning: Pembanding tidak boleh setelah tanggal sistem.',
            'Gagal muat: toast + alert Gagal memuat data (fallback Gagal memuat laporan laba rugi) + Coba lagi.',
            'Loading placeholder: Memuat laporan laba rugi…',
          ],
        },
      ],
    },
    {
      id: 'seksi-console',
      title: 'Kartu seksi + ringkasan laba rugi',
      blocks: [
        {
          type: 'p',
          text: 'Dua kartu berdampingan. Klik bar judul (Detail →) membuka detail. Empty: Tidak ada akun aktif. Di bawah kartu: bar Laba Rugi Tahun Berjalan + nominal (format Rp paren).',
        },
        {
          type: 'table',
          headers: ['Seksi UI', 'Route section', 'Footer'],
          rows: [
            [
              'Pendapatan (root warna 400000)',
              'pendapatan',
              'TOTAL PENDAPATAN',
            ],
            ['Beban (root 500000)', 'beban', 'TOTAL BEBAN'],
          ],
        },
        {
          type: 'table',
          headers: ['Kolom tabel', 'Arti'],
          rows: [
            ['Kode', 'Kode COA baris data.'],
            ['Uraian', 'Nama akun / label footer.'],
            [
              '{label Periode}',
              'Judul = DD MMMM YYYY. Saldo posisi (Rp paren).',
            ],
            [
              '{label Pembanding} / Selisih / %',
              'Hanya jika pembanding aktif. Selisih = saldo − pembanding; % atas pembanding (atau —).',
            ],
          ],
        },
      ],
    },
    {
      id: 'export-console',
      title: 'Export console Excel / PDF',
      blocks: [
        {
          type: 'p',
          text: 'Fetch Layer 2 pendapatan + beban lalu unduh. Letterhead ikut. Layout mengikuti ada/tidaknya pembanding (mirip pola neraca console).',
        },
        {
          type: 'table',
          headers: ['Aksi', 'Pesan'],
          rows: [
            ['Tanpa data', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel laporan laba rugi berhasil diunduh'],
            ['PDF sukses', 'PDF laporan laba rugi berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: export tidak memblokir karena “0 akun”; cukup ada payload Layer 1. Nama file pola laporan-laba-rugi-{periode}-{tanggalSistem}.xlsx|pdf.',
        },
      ],
    },
    {
      id: 'detail',
      title: 'Detail seksi',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Laporan Laba Rugi — {Pendapatan|Beban}. Teks: Rincian hierarki akun aktif (L2→L5) untuk seksi …. Saldo non-leaf adalah roll-up dari leaf aktif. Kembali → /pelaporan/laba-rugi?... (query dipertahankan). Export Excel / PDF detail.',
        },
        {
          type: 'ul',
          items: [
            'Section invalid: Seksi laba rugi tidak valid. Gunakan: pendapatan atau beban. Tombol Kembali ke /pelaporan/laba-rugi.',
            'Gagal muat (fallback): Gagal memuat rincian laba rugi; Coba lagi + Kembali.',
            'Loading: Memuat rincian laba rugi…',
            'Filter Periode/Pembanding/Tampilkan/Reset sama pola console.',
            'Bar judul: {PENDAPATAN|BEBAN} · {rootKode} {rootNama}.',
            'Tabel: flatten tree + footer TOTAL {PENDAPATAN|BEBAN}. Empty: Tidak ada akun aktif.',
            'Export sukses: Excel rincian laba rugi berhasil diunduh / PDF rincian laba rugi berhasil diunduh. Tanpa data: Tidak ada data untuk diekspor.',
          ],
        },
      ],
    },
  ],
}
