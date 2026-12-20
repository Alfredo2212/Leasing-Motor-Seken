import type { HelpGuide } from '../types'

/** Guide #37 — Laporan Angsuran (tab JTO + Kolek). */
export const LAPORAN_ANGSURAN_GUIDE: HelpGuide = {
  id: 'laporan-angsuran',
  order: 37,
  title: 'Laporan Angsuran',
  route: '/pelaporan/angsuran',
  menuCode: 'LAPORAN_ANGSURAN',
  summary:
    'Pantau angsuran aktif: tab JTO (per baris jadwal) dan tab Kolek (per kontrak + ringkasan NPL), filter tanggal laporan LIVE/SNAPSHOT/PROJECTION, export Excel/PDF. Path collection/stub JTO/Kolek dialihkan ke sini.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/angsuran. Dibutuhkan menu LAPORAN_ANGSURAN (atau akun SA). Judul: Laporan Angsuran. Teks: Pantau jadwal angsuran yang masih berjalan: tab JTO per angsuran jatuh tempo, tab Kolek per kontrak menurut kolektabilitas.',
        },
        {
          type: 'ul',
          items: [
            'Tabs defaultActiveKey jto: JTO | Kolek. Masing-masing embed CollectionJtoPage / CollectionKolekPage (embedded=true — tanpa judul Collection terpisah).',
            'Redirect singkat: /collection/jto, /collection/kolek, /stub/jto, /stub/kolek → /pelaporan/angsuran.',
            'Bukan menu Jadwal Angsuran (/proses/jadwal) — halaman itu untuk kelola jadwal kontrak; di sini hanya laporan koleksi.',
            'Mode tanggal laporan (server): asOf = tanggal sistem → LIVE; asOf < tanggal sistem → SNAPSHOT (butuh snapshot EOD); asOf > tanggal sistem → PROJECTION.',
          ],
        },
      ],
    },
    {
      id: 'tab-jto',
      title: 'Tab JTO',
      blocks: [
        {
          type: 'p',
          text: 'Teks embedded: Angsuran jatuh tempo per tanggal laporan. Default: kontrak ACTIVE, belum PAID.',
        },
        {
          type: 'table',
          headers: ['Alert mode', 'Teks exact (pola)'],
          rows: [
            ['Loading awal', 'Memuat…'],
            [
              'LIVE',
              'Tanggal laporan: {DD/MM/YYYY} (live) — tanggal sistem: {DD/MM/YYYY} — {n} baris',
            ],
            [
              'SNAPSHOT',
              'Posisi historis EOD per tanggal {t} — {n} baris (tanggal sistem: {s})',
            ],
            [
              'PROJECTION',
              'Proyeksi — asumsi tidak ada pembayaran hingga tanggal {t} — {n} baris',
            ],
            [
              'Error / blok',
              'Pesan server (tipikal SNAPSHOT tanpa data: Belum ada laporan angsuran tersedia di tanggal tersebut) — tabel disembunyikan',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Tanggal laporan',
              'DatePicker DD/MM/YYYY, allowClear false. Kosong di request → server pakai tanggal sistem; lalu picker diset ke asOf.',
            ],
            [
              'Rentang JTO',
              'RangePicker; allowEmpty kedua ujung. Query tglFrom / tglTo.',
            ],
            [
              'Min. hari tunggak',
              'InputNumber min 0, placeholder 0.',
            ],
            [
              'KOL',
              'Select 1–5, allowClear, placeholder Semua. Filter kolSaatIni.',
            ],
            [
              'KOL CIF',
              'Select 1–5, allowClear, placeholder Semua.',
            ],
            ['Terapkan filter', 'Submit form → listJto.'],
            [
              'Reset',
              'Kosongkan filter; asOf kembali ke tanggalSistem bila ada, lalu muat ulang.',
            ],
            [
              'Ekspor',
              'Dropdown Ekspor Excel / Ekspor PDF. Disabled jika loading, tableBlocked, atau mode belum ada.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat: toast + alert Gagal memuat list JTO, atau pesan server.',
        },
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['no — No', 'Index 1-based di halaman (locked di prefs).'],
            ['nomorRekeningKredit — No. Rekening', 'Atau -.'],
            ['nomorKontrak — No. Kontrak', 'Atau -.'],
            ['debtorNama — Nama Debitur', 'Ellipsis.'],
            ['noAngsuran — No. Angs.', 'Angka.'],
            ['tglJatuhTempo — Tgl JTO', 'DD/MM/YYYY.'],
            ['hariTunggak — Hari Tunggak', 'Angka.'],
            ['sisaPokok — Tgk Pokok', 'Rp.'],
            ['sisaBunga — Tgk Bunga', 'Rp.'],
            ['denda — Denda', 'Rp.'],
            ['totalTgk — Total Tgk', 'sisaPokok + sisaBunga + denda.'],
            ['kolSaatIni — KOL', 'Angka atau -.'],
            ['kolCif — KOL CIF', 'Angka atau -.'],
          ],
        },
        {
          type: 'p',
          text: 'Kolom JTO mengikuti preferensi Setting → Kolom Laporan (kode ANGSURAN). Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey scheduleId.',
        },
        {
          type: 'table',
          headers: ['Export JTO', 'Pesan'],
          rows: [
            [
              'Belum ada mode/asOf (blok)',
              'Tidak ada data laporan untuk diekspor',
            ],
            ['0 baris', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel JTO berhasil diunduh'],
            ['PDF sukses', 'PDF JTO berhasil diunduh'],
            ['Gagal', 'Gagal ekspor Excel / Gagal ekspor PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom JTO di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default).',
        },
      ],
    },
    {
      id: 'tab-kolek',
      title: 'Tab Kolek',
      blocks: [
        {
          type: 'p',
          text: 'Teks embedded: Tampilan per kontrak per tanggal laporan. Default: kontrak ACTIVE. Kolom hardcoded di halaman (tidak memakai prefs ANGSURAN).',
        },
        {
          type: 'table',
          headers: ['Alert mode', 'Teks exact (pola)'],
          rows: [
            ['Loading awal', 'Memuat…'],
            [
              'LIVE',
              'Tanggal laporan: {t} (live) — tanggal sistem: {s} — {n} kontrak',
            ],
            [
              'SNAPSHOT',
              'Posisi historis EOD per tanggal {t} — {n} kontrak (tanggal sistem: {s})',
            ],
            [
              'PROJECTION',
              'Proyeksi — asumsi tidak ada pembayaran hingga tanggal {t} — {n} kontrak',
            ],
            [
              'Error / blok',
              'Pesan server (tipikal: Belum ada laporan angsuran tersedia di tanggal tersebut)',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            ['Tanggal laporan', 'Sama JTO — menentukan LIVE / SNAPSHOT / PROJECTION.'],
            ['KOL', 'Select 1–5, Semua.'],
            ['KOL CIF', 'Select 1–5, Semua.'],
            ['Min. hari tunggak', 'InputNumber min 0, placeholder 0 (max hari tunggak kontrak).'],
            ['Terapkan filter', 'listKolek.'],
            ['Reset', 'Sama pola JTO (asOf → tanggalSistem).'],
            [
              'Ekspor',
              'Ekspor Excel / Ekspor PDF. Disabled jika loading / blok / belum mode. Tidak menolak 0 baris (beda JTO).',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat: Gagal memuat list Kolek, atau pesan server.',
        },
        {
          type: 'table',
          headers: ['Kolom tabel', 'Arti'],
          rows: [
            ['No. Rekening', 'Atau -.'],
            ['No. Kontrak', 'Atau -.'],
            ['Nama Debitur', 'Ellipsis.'],
            ['KOL', 'kolSaatIni atau -.'],
            ['KOL CIF', 'Atau -.'],
            ['Hari Tunggak (max)', 'maxHariTunggak.'],
            ['Tgk Pokok / Tgk Bunga / Denda', 'Rp.'],
            ['Total Tgk', 'sisaPokok + sisaBunga + denda.'],
            ['Saldo Berjalan', 'Rp baki kontrak.'],
          ],
        },
        {
          type: 'p',
          text: 'Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey loanContractId.',
        },
        {
          type: 'table',
          headers: ['Kartu Ringkasan NPL', 'Arti'],
          rows: [
            [
              'Judul',
              'Ringkasan NPL (group by KOL CIF). Extra: Denominator: kontrak ACTIVE dengan baki debet > 0',
            ],
            [
              'Baki KOL CIF 1–5',
              'Statistic Rp + suffix ({n} kontrak).',
            ],
            ['Total portfolio', 'totalBaki Rp.'],
            ['Baki NPL (KOL CIF 3–5)', 'bakiNpl Rp.'],
            [
              'Rasio NPL',
              'nplRatio × 100 ditampilkan sebagai persen 2 desimal id-ID, atau -.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Export Kolek', 'Pesan'],
          rows: [
            [
              'Belum ada mode/asOf',
              'Tidak ada data laporan untuk diekspor',
            ],
            ['Excel sukses', 'Excel Kolek berhasil diunduh'],
            ['PDF sukses', 'PDF Kolek berhasil diunduh'],
            ['Gagal', 'Gagal ekspor Excel / Gagal ekspor PDF, atau pesan error'],
          ],
        },
      ],
    },
  ],
}
