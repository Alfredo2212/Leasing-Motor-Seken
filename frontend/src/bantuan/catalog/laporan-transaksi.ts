import type { HelpGuide } from '../types'

/** Guide #41 — Laporan Transaksi (console XX 01–15 + detail posting COA). */
export const LAPORAN_TRANSAKSI_GUIDE: HelpGuide = {
  id: 'laporan-transaksi',
  order: 41,
  title: 'Laporan Transaksi',
  route: '/pelaporan/transaksi',
  menuCode: 'LAPORAN_TRANSAKSI',
  summary:
    'Console No. Transaksi (XX 01–15) per periode: filter tanggal/user/jenis/cari, hanya POSTED & REVERSED, export Excel/PDF. Detail: identitas, nasabah/rekening, reversal, posting COA. Path lama /pelaporan/transaksi-teller dialihkan ke sini.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /pelaporan/transaksi. Dibutuhkan menu LAPORAN_TRANSAKSI (atau akun SA). Judul: Laporan Transaksi. Teks: Console No. Transaksi (XX 01–15) per periode. Satu baris = satu nomor transaksi. Klik No. Transaksi atau Detail untuk melihat rincian.',
        },
        {
          type: 'ul',
          items: [
            'Detail: /pelaporan/transaksi/:kodeTransaksi.',
            'Redirect singkat: /pelaporan/transaksi-teller dan /pelaporan/transaksi-teller/* → /pelaporan/transaksi (subpath + query dipertahankan).',
            'Kolom mengikuti Setting → Kolom Laporan (kode TRANSAKSI). Kolom no dan aksi terkunci; aksi tidak ikut export.',
            'Hanya status POSTED dan REVERSED (tanpa MENUNGGU_OTOR) — tertulis di alert list.',
          ],
        },
      ],
    },
    {
      id: 'list-filter',
      title: 'List — alert dan filter',
      blocks: [
        {
          type: 'table',
          headers: ['Alert', 'Teks exact (pola)'],
          rows: [
            ['Message (ada tanggal)', 'Tanggal sistem: {DD/MM/YYYY}'],
            ['Message (loading/bootstrap)', 'Memuat tanggal sistem…'],
            ['Message (kosong)', 'Tanggal sistem belum tersedia'],
            [
              'Description',
              '{n} transaksi sesuai filter. Hanya status POSTED dan REVERSED (tanpa MENUNGGU_OTOR).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Filter / tombol', 'Arti'],
          rows: [
            [
              'Tanggal',
              'RangePicker DD/MM/YYYY, allowClear false, wajib (Rentang tanggal wajib diisi). Default = tanggal sistem–tanggal sistem (getTanggalSistem).',
            ],
            [
              'User',
              'Select allowClear, placeholder Semua user. Prioritas opsi dari listUsers(status ALL); jika gagal, opsi digabung dari distinct user hasil list.',
            ],
            [
              'Jenis (XX)',
              'Select allowClear, placeholder Semua jenis. Opsi: 01 — Setoran Tunai … 15 — Ledger Lokal (lihat tabel jenis).',
            ],
            [
              'Cari',
              'Placeholder No. transaksi / keterangan / CIF / nama / norek. Enter = Cari.',
            ],
            ['Cari (tombol)', 'Submit form → listLaporanTransaksi (bukan label Terapkan).'],
            [
              'Reset',
              'Tanggal kembali ke tanggal sistem–sistem; user/jenis/cari dikosongkan; muat ulang.',
            ],
            ['Export', 'Export Excel / Export PDF (prefs dimuat ulang; meta filter ikut file).'],
          ],
        },
        {
          type: 'table',
          headers: ['Jenis (value → label)', ''],
          rows: [
            ['01', '01 — Setoran Tunai'],
            ['02', '02 — Setoran Non Tunai'],
            ['03', '03 — Penarikan Tunai'],
            ['04', '04 — Penarikan Non Tunai'],
            ['05', '05 — Pemindahbukuan'],
            ['06', '06 — Pendapatan Tunai'],
            ['07', '07 — Pendapatan Non Tunai'],
            ['08', '08 — Pendapatan via Titipan'],
            ['09', '09 — Biaya Tunai'],
            ['10', '10 — Biaya Non Tunai'],
            ['11', '11 — Biaya via Titipan'],
            ['12', '12 — Penerimaan Kas Kasanah'],
            ['13', '13 — Pengembalian Kas Kasanah'],
            ['14', '14 — Reversal'],
            ['15', '15 — Ledger Lokal'],
          ],
        },
        {
          type: 'p',
          text: 'Gagal list: toast (fallback Gagal memuat laporan transaksi) + alert Gagal memuat data + Coba lagi. Gagal tanggal sistem: Gagal memuat tanggal sistem. Empty: Tidak ada transaksi sesuai filter; error: Data tidak dapat ditampilkan. Navigasi: klik baris, link No. Transaksi, atau Detail.',
        },
        {
          type: 'note',
          text: 'needs-review: listUsers butuh hak admin pengguna; tanpa itu dropdown User hanya terisi dari hasil laporan (komentar di kode). Gate exact menu/role tidak diverifikasi di panduan ini.',
        },
      ],
    },
    {
      id: 'list-kolom-export',
      title: 'List — kolom dan export',
      blocks: [
        {
          type: 'table',
          headers: ['Kolom (key / label default)', 'Arti'],
          rows: [
            ['no — No', 'Index 1-based (locked).'],
            ['waktu — Waktu', 'toLocaleString id-ID (tanggal + jam:menit:detik).'],
            [
              'noTransaksi — No. Transaksi',
              'Link ke detail (kodeTransaksi).',
            ],
            [
              'user — User',
              '{nama} ({username}) atau salah satu / #id / —.',
            ],
            ['otor — Otor', 'otorUsername trim, atau -.'],
            [
              'menuJenis — Menu/Jenis',
              'Tag biru: {txnCode} — {jenisLabel|txnCode}.',
            ],
            ['keterangan — Keterangan', 'Trim atau —.'],
            ['nominal — Nominal', 'Rp.'],
            [
              'status — Status',
              'Tag POSTED (success) / REVERSED (volcano) / teks lain.',
            ],
            ['aksi — Aksi', 'Link Detail (locked, tidak export).'],
          ],
        },
        {
          type: 'p',
          text: 'Pagination: default 20, showSizeChanger 10/20/50/100, showTotal {a}–{b} dari {total} data. rowKey kodeTransaksi.',
        },
        {
          type: 'table',
          headers: ['Export console', 'Pesan'],
          rows: [
            ['0 baris', 'Tidak ada data untuk diekspor'],
            ['Excel sukses', 'Excel laporan transaksi berhasil diunduh'],
            ['PDF sukses', 'PDF laporan transaksi berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: judul kolom di UI mengikuti label tersimpan di Kolom Laporan (boleh beda dari label default katalog TRANSAKSI).',
        },
      ],
    },
    {
      id: 'detail',
      title: 'Detail transaksi',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Laporan Transaksi — Detail. Teks: Rincian No. Transaksi beserta posting COA (Debit/Kredit). Header: Tag status + Menu/Jenis, Export, Kembali.',
        },
        {
          type: 'table',
          headers: ['Error / loading', 'Teks'],
          rows: [
            [
              'Kode invalid (alert)',
              'Kode transaksi tidak valid — Parameter kode transaksi pada URL kosong. Buka ulang dari console laporan transaksi.',
            ],
            ['Kode invalid (state/API)', 'Kode transaksi tidak valid. / Kode transaksi tidak valid'],
            [
              'Judul alert (pola)',
              'Transaksi tidak ditemukan | Akses ditolak | Gagal memuat detail',
            ],
            ['Fallback toast', 'Gagal memuat detail transaksi'],
            ['Loading', 'Memuat detail transaksi…'],
            ['Aksi', 'Coba lagi + Kembali'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Peringatan server: alert Peringatan + description = data.peringatan.',
            'Jurnal hilang: Jurnal tidak ditemukan — Header transaksi berhasil dimuat, tetapi posting COA terkait tidak tersedia.',
          ],
        },
        {
          type: 'table',
          headers: ['Section', 'Field yang tampil'],
          rows: [
            [
              'Identitas Transaksi',
              'No. Transaksi; Status; Menu / Jenis; User; Tanggal Bisnis; Waktu; Nominal; Metode / Channel / Varian Jenis (jika ada); Keterangan Sistem / User (user prefer trx.keterangan, fallback journal); COA Debit/Kredit (header) bila ada; ID Jurnal; Tgl. Jurnal; Event Jurnal.',
            ],
            [
              'Nasabah / Rekening (jika ada data)',
              'CIF; Nama Nasabah; ID Debitur; No. Rekening / Tujuan; No. Kontrak / ID Kontrak (+ tujuan).',
            ],
            [
              'Reversal (jika ada data)',
              'No. Transaksi Asal (di-reversal) — link; No. Transaksi Reversal — link; XX Sumber; Tabel Sumber; ID Sumber.',
            ],
            [
              'Posting COA',
              'User jurnal (kosong → SISTEM); Otor (SISTEM → -; selain itu username atau -). Tabel: No; Kode COA; Nama COA; Cabang; Debit; Kredit; Keterangan sistem; Keterangan User. Cabang = tag baris jurnal, atau —. Summary Total Debit/Kredit. Kosong: Tidak ada baris posting (+ deskripsi tergantung journalMissing).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Export detail', 'Pesan'],
          rows: [
            [
              'Tanpa data',
              'Data detail belum tersedia untuk diekspor',
            ],
            ['Excel sukses', 'Excel detail transaksi berhasil diunduh'],
            ['PDF sukses', 'PDF detail transaksi berhasil diunduh'],
            ['Gagal', 'Gagal export Excel / Gagal export PDF, atau pesan error'],
          ],
        },
        {
          type: 'p',
          text: 'Footer: Kembali + link console laporan transaksi.',
        },
      ],
    },
  ],
}
