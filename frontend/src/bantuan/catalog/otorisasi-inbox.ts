import type { HelpGuide } from '../types'

/** Guide #30 — Inbox Otorisasi (riwayat putusan assignee). */
export const OTORISASI_INBOX_GUIDE: HelpGuide = {
  id: 'otorisasi-inbox',
  order: 30,
  title: 'Inbox Otorisasi',
  route: '/otorisasi/inbox',
  menuCode: 'OTORISASI_INBOX',
  summary:
    'Riwayat request yang pernah Anda putuskan sebagai assignee (status selesai). Filter tanggal diputus, buka Detail di modal baca saja — tanpa form putusan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /otorisasi/inbox. Dibutuhkan menu OTORISASI_INBOX (atau akun SA). Halaman memakai komponen yang sama dengan Outbox (mode inbox).',
        },
        {
          type: 'p',
          text: 'Judul: Inbox Otorisasi. Teks: Riwayat otorisasi yang pernah Anda putuskan. Default: diputus hari ini (jam server).',
        },
        {
          type: 'ul',
          items: [
            'Isi daftar: request status selesai (DISETUJUI / DITOLAK / REVISI / DIBATALKAN) di mana user login adalah assignee. Bukan antrian MENUNGGU.',
            'Tanggal filter memakai decidedAt (tanggal diputus), bukan createdAt.',
            'Detail dibuka di modal pada halaman ini — bukan route /otorisasi/pending/{id}. Tidak ada Setuju / Tolak / Revisi / Cabut.',
            'Tautan Ke Otorisasi Pending mengarah ke /otorisasi/pending untuk antrian menunggu.',
          ],
        },
      ],
    },
    {
      id: 'filter',
      title: 'Filter daftar',
      blocks: [
        {
          type: 'p',
          text: 'Saat jam server siap, filter terisi hari ini (kalender Asia/Jakarta dari jam server) dan daftar langsung dimuat. Tanpa filter Status, server memakai keempat status selesai.',
        },
        {
          type: 'table',
          headers: ['Field', 'Arti'],
          rows: [
            [
              'Tanggal diputus',
              'Rentang wajib, format DD/MM/YYYY, tidak bisa dikosongkan. Pesan: Rentang tanggal wajib diisi. Jika Terapkan tanpa rentang, diisi ulang hari ini.',
            ],
            [
              'Status',
              'Multi-select, placeholder Semua status. DISETUJUI = Disetujui. DITOLAK = Ditolak. REVISI = Revisi. DIBATALKAN = Dibatalkan. Hanya status selesai; MENUNGGU tidak ada di opsi.',
            ],
            [
              'Jenis',
              'Placeholder Semua jenis. DROPPING_KREDIT = Dropping Kredit. OTOR_TRANSAKSI = Otorisasi Transaksi. OTOR_REVERSAL = Otorisasi Reversal. OTOR_PELUNASAN_DIPERCEPAT = Pelunasan Dipercepat. PENGKINIAN_DATA = Pengkinian Data. OTOR_PERSEDIAAN = Otorisasi Persediaan.',
            ],
            ['Jalur', 'Placeholder Semua jalur. REMOTE = Remote. MEJA = Meja. Jalur tidak tampil sebagai kolom tabel.'],
            [
              'Cari',
              'Placeholder: No. ref, nama, ID, keterangan…. Cocok ke no. referensi, nama pengaju, nama assignee, keterangan, teks snapshot, atau id request.',
            ],
            ['Terapkan', 'Memuat ulang dengan filter.'],
            ['Hari ini', 'Rentang hari ini, status/jenis/jalur/cari dikosongkan, lalu muat.'],
            ['Muat ulang', 'Ulangi query terakhir. Nonaktif sebelum query pertama selesai.'],
            ['Ke Otorisasi Pending', 'Tautan ke /otorisasi/pending.'],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat: Gagal memuat riwayat, atau pesan server. Pagination 20.',
        },
      ],
    },
    {
      id: 'kolom',
      title: 'Kolom daftar',
      blocks: [
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['ID', 'Id request.'],
            [
              'Jenis',
              'Label Indonesia (tabel filter). OTOR_TELLER juga tampil Otorisasi Transaksi. Kode tak dikenal tampil mentah.',
            ],
            [
              'Status',
              'Tag warna: DISETUJUI = success (hijau), DITOLAK = error (merah), REVISI = warning (kuning), DIBATALKAN = default (abu). Teks tag = status mentah. Status lain = processing.',
            ],
            ['No. Ref', 'noReferensiInternal, atau -.'],
            [
              'Plafon',
              'Rp format id-ID dari kredit terkait, atau - jika kosong (jenis tanpa loan biasanya -).',
            ],
            ['Pengaju', 'Nama pengaju, atau -.'],
            ['Assignee', 'Nama tukang otor (Anda pada Inbox), atau -.'],
            ['Diputus', 'decidedAt, format tanggal-waktu id-ID, atau -.'],
            ['Aksi', 'Detail — membuka modal detail pada halaman ini.'],
          ],
        },
      ],
    },
    {
      id: 'modal-detail',
      title: 'Modal Detail',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Detail: {label jenis}, atau Detail otorisasi jika data belum ada. Footer modal kosong (tutup lewat X / luar modal). Gagal buka: Gagal memuat detail, atau pesan server. Hak lihat detail: pengaju, assignee, atau SA; selain itu: Anda tidak berhak melihat request ini.',
        },
        {
          type: 'ul',
          items: [
            'Kepala: No. Request #{id} + tag status (warna sama daftar).',
            'Isi utama: panel lipat OtorisasiDetailSections — Info Transaksi / Jurnal (aktual, bukan Preview untuk status selesai) / Ringkasan Snapshot; pengkinian nasabah/agunan memakai panel Perubahan Data.',
            'Di bawah sections: Timeline (bukan Steps halaman pending). Label langkah: Diajukan → Menunggu Otorisasi → Disetujui / Ditolak / Revisi / Dibatalkan. Waktu dan nama aktor ditampilkan; catatan (jika ada) setelah tanda —.',
            'Tidak ada form Password / Setuju / Tolak / Revisi / Cabut Permintaan di modal ini.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: kedalaman field Info / Jurnal / Snapshot / pengkinian sama komponen dengan Pending; jika review butuh salinan penuh di guide Inbox, perlu keputusan — sementara cukup ringkas di atas.',
        },
      ],
    },
  ],
}
