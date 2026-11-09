import type { HelpGuide } from '../types'

/** Guide #42 — Laporan Neraca (ringkasan + detail seksi). Tanpa prefs Kolom Laporan. */
export const LAPORAN_NERACA_GUIDE: HelpGuide = {
  id: 'laporan-neraca',
  order: 42,
  title: 'Laporan Neraca',
  route: '/pelaporan/neraca',
  menuCode: 'LAPORAN_NERACA',
  summary:
    'Ringkasan posisi keuangan Aset / Kewajiban / Ekuitas (incl. Laba Tahun Berjalan): filter Periode + Pembanding, Tampilkan, kartu seksi, export console Excel/PDF. Detail seksi /pelaporan/neraca/:section (aset|kewajiban|modal) dengan pohon COA L2→L5.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/neraca. Dibutuhkan menu LAPORAN_NERACA (atau akun SA). Judul: Laporan Neraca. Teks: Ringkasan posisi keuangan: Aset, Kewajiban, dan Ekuitas (termasuk Laba Tahun Berjalan). Klik judul seksi untuk melihat rincian akun.',
        },
        {
          type: 'ul',
          items: [
            'Detail seksi: /pelaporan/neraca/:section dengan section = aset | kewajiban | modal. Query periode & pembanding dipertahankan.',
            'Tanpa preferensi Setting → Kolom Laporan. Warna teks/bar COA mengikuti preferensi warna COA (useCoaWarna) bila ada.',
            'Muat awal otomatis (periode/pembanding dari query URL bila valid YYYY-MM-DD; format lama YYYY-MM dinormalisasi ke hari pertama bulan).',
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
          headers: ['Alert balance (warning)', 'Teks'],
          rows: [
            ['Message', 'Neraca belum seimbang'],
            [
              'Description',
              'Aset ≠ Kewajiban + Ekuitas (incl. laba). Selisih: {Rp format paren}',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Periode',
              'DatePicker DD/MM/YYYY, allowClear false, wajib. disabledDate: setelah tanggal sistem. Rules: Periode wajib diisi.',
            ],
            [
              'Pembanding',
              'DatePicker DD/MM/YYYY, allowClear. Opsional; jika sama dengan Periode → diabaikan (null).',
            ],
            ['Tampilkan', 'Muat Layer 1 dengan periode + pembanding.'],
            [
              'Reset',
              'Muat ulang dengan periode = tanggalSistem, pembanding = null (butuh data sudah ada).',
            ],
            [
              'Export',
              'Dropdown Export Excel / Export PDF. Disabled bila belum ada data atau sedang exporting.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Warning: Periode wajib diisi.',
            'Warning: Periode tidak boleh setelah tanggal sistem.',
            'Warning: Pembanding tidak boleh setelah tanggal sistem.',
            'Gagal muat: toast + alert Gagal memuat data (fallback Gagal memuat laporan neraca) + Coba lagi.',
            'Loading placeholder: Memuat laporan neraca…',
          ],
        },
      ],
    },
    {
      id: 'seksi-console',
      title: 'Kartu seksi Layer 1',
      blocks: [
        {
          type: 'p',
          text: 'Tiga kartu. Klik bar judul (hint Detail →) membuka detail seksi. Empty tabel: Tidak ada akun aktif. Pagination tidak dipakai.',
        },
        {
          type: 'table',
          headers: ['Seksi UI', 'Route section', 'Isi / footer'],
          rows: [
            [
              'Aset (root warna 100000)',
              'aset',
              'Baris L2 aset + footer TOTAL ASET.',
            ],
            [
              'Kewajiban (root 200000)',
              'kewajiban',
              'Baris L2 kewajiban + footer TOTAL KEWAJIBAN.',
            ],
            [
              'Ekuitas (root 300000)',
              'modal',
              'Baris L2 modal + baris sintetis Laba Tahun Berjalan + footer Total Ekuitas + TOTAL KEWAJIBAN DAN EKUITAS.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Kolom tabel', 'Arti'],
          rows: [
            ['Kode', 'Kode COA (baris data); kosong di footer/sintetis.'],
            ['Uraian', 'Nama akun / label footer / Laba Tahun Berjalan.'],
            [
              '{label Periode}',
              'Judul kolom = DD MMMM YYYY (locale id). Saldo posisi (format Rp paren; negatif merah).',
            ],
            [
              '{label Pembanding} / Selisih / %',
              'Hanya jika pembanding aktif. Selisih = saldo − pembanding; % = selisih/pembanding (atau —).',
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
          text: 'Sebelum unduh, fetch Layer 2 untuk aset + kewajiban + modal (pohon penuh). Tanpa pembanding: layout side-by-side (Aset | Kewajiban+Ekuitas). Dengan pembanding: layout vertikal semua seksi + kolom pembanding/selisih/%. Letterhead perusahaan ikut export.',
        },
        {
          type: 'table',
          headers: ['Aksi', 'Pesan'],
          rows: [
            ['Tanpa data', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel laporan neraca berhasil diunduh'],
            ['PDF sukses', 'PDF laporan neraca berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: syarat “0 baris akun” tidak memblokir — yang dicek hanya ada payload Layer 1 (data + display). Nama file pola laporan-neraca-{periode}-{tanggalSistem}.xlsx|pdf.',
        },
      ],
    },
    {
      id: 'detail',
      title: 'Detail seksi',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Laporan Neraca — {Aset|Kewajiban|Ekuitas}. Teks: Rincian hierarki akun aktif (L2→L5) untuk seksi …. Saldo non-leaf adalah roll-up dari leaf aktif. Tombol Kembali → /pelaporan/neraca?periode=&pembanding= (query dipertahankan). Export detail: Export Excel / Export PDF.',
        },
        {
          type: 'ul',
          items: [
            'Section invalid: alert Gagal memuat data — Seksi neraca tidak valid. Gunakan: aset, kewajiban, atau modal. Tombol Kembali ke /pelaporan/neraca.',
            'Gagal muat (fallback toast): Gagal memuat rincian neraca; aksi Coba lagi + Kembali.',
            'Loading: Memuat rincian neraca…',
            'Filter Periode/Pembanding/Tampilkan/Reset sama pola console; Reset → tanggalSistem + tanpa pembanding.',
            'Bar judul statis: {ASET|KEWAJIBAN|EKUITAS} · {rootKode} {rootNama}.',
            'Tabel: flatten tree + (khusus modal) Laba Tahun Berjalan + footer TOTAL {ASET|KEWAJIBAN|EKUITAS}. Empty: Tidak ada akun aktif.',
            'Export sukses: Excel rincian neraca berhasil diunduh / PDF rincian neraca berhasil diunduh. Tanpa data: Tidak ada data untuk diekspor.',
          ],
        },
      ],
    },
  ],
}
