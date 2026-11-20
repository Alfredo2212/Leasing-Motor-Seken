import type { HelpGuide } from '../types'

/** Guide #31 — Outbox Otorisasi (riwayat pengajuan). */
export const OTORISASI_OUTBOX_GUIDE: HelpGuide = {
  id: 'otorisasi-outbox',
  order: 31,
  title: 'Outbox Otorisasi',
  route: '/otorisasi/outbox',
  menuCode: 'OTORISASI_OUTBOX',
  summary:
    'Riwayat permintaan otorisasi yang pernah Anda ajukan (status selesai). Filter tanggal diputus, buka Detail di modal baca saja — tanpa form putusan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /otorisasi/outbox. Dibutuhkan menu OTORISASI_OUTBOX (atau akun SA). Halaman memakai komponen yang sama dengan Inbox (mode outbox).',
        },
        {
          type: 'p',
          text: 'Judul: Outbox Otorisasi. Teks: Riwayat permintaan otorisasi yang pernah Anda ajukan. Default: diputus hari ini (jam server).',
        },
        {
          type: 'ul',
          items: [
            'Isi daftar: request status selesai (DISETUJUI / DITOLAK / REVISI / DIBATALKAN) di mana user login adalah pengaju. Bukan antrian MENUNGGU.',
            'Beda utama dari Inbox: di Outbox Anda melihat yang Anda ajukan; di Inbox yang pernah Anda putuskan sebagai assignee.',
            'Tanggal filter memakai decidedAt (tanggal diputus), bukan createdAt.',
            'Detail dibuka di modal pada halaman ini — bukan route pending. Tidak ada Setuju / Tolak / Revisi / Cabut.',
            'Tautan Ke Otorisasi Pending mengarah ke /otorisasi/pending.',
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
          text: 'Sama dengan Inbox: default hari ini (jam server), Tanggal diputus, Status multi (DISETUJUI/DITOLAK/REVISI/DIBATALKAN + label Disetujui/Ditolak/Revisi/Dibatalkan), Jenis, Jalur, Cari, Terapkan, Hari ini. Tanpa filter Status, server memakai keempat status selesai.',
        },
        {
          type: 'table',
          headers: ['Field', 'Arti'],
          rows: [
            [
              'Tanggal diputus',
              'Rentang wajib DD/MM/YYYY. Pesan: Rentang tanggal wajib diisi. Terapkan tanpa rentang → diisi ulang hari ini.',
            ],
            [
              'Status',
              'Multi. DISETUJUI = Disetujui. DITOLAK = Ditolak. REVISI = Revisi. DIBATALKAN = Dibatalkan. Placeholder Semua status.',
            ],
            [
              'Jenis',
              'DROPPING_KREDIT = Dropping Kredit. OTOR_TRANSAKSI = Otorisasi Transaksi. OTOR_REVERSAL = Otorisasi Reversal. OTOR_PELUNASAN_DIPERCEPAT = Pelunasan Dipercepat. PENGKINIAN_DATA = Pengkinian Data. OTOR_PERSEDIAAN = Otorisasi Persediaan. Placeholder Semua jenis.',
            ],
            ['Jalur', 'REMOTE = Remote. MEJA = Meja. Placeholder Semua jalur.'],
            [
              'Cari',
              'Placeholder: No. ref, nama, ID, keterangan…. Cocok no. ref, nama pengaju/assignee, keterangan, snapshot, atau id.',
            ],
            ['Terapkan', 'Muat dengan filter.'],
            ['Hari ini', 'Rentang hari ini; status/jenis/jalur/cari dikosongkan.'],
            ['Muat ulang', 'Ulangi query terakhir. Nonaktif sebelum query pertama.'],
            ['Ke Otorisasi Pending', 'Ke /otorisasi/pending.'],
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
            ['Jenis', 'Label Indonesia; OTOR_TELLER = Otorisasi Transaksi.'],
            [
              'Status',
              'Tag: DISETUJUI success, DITOLAK error, REVISI warning, DIBATALKAN default. Teks = status mentah.',
            ],
            ['No. Ref', 'noReferensiInternal, atau -.'],
            ['Plafon', 'Rp dari kredit terkait, atau - jika kosong.'],
            ['Pengaju', 'Nama pengaju (Anda pada Outbox), atau -.'],
            ['Assignee', 'Nama tukang otor yang ditunjuk, atau -.'],
            ['Diputus', 'decidedAt format id-ID, atau -.'],
            ['Aksi', 'Detail — modal di halaman ini.'],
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
          text: 'Sama pola Inbox: judul Detail: {label jenis}; No. Request #{id} + tag status; OtorisasiDetailSections (Info / Jurnal aktual vs preview / Snapshot / pengkinian); Timeline di bawahnya. Gagal: Gagal memuat detail, atau pesan server. Tidak ada form putusan.',
        },
        {
          type: 'ul',
          items: [
            'Timeline: Diajukan → Menunggu Otorisasi → label selesai sesuai status (Disetujui / Ditolak / Revisi / Dibatalkan). Untuk DIBATALKAN aktor langkah selesai = pengaju; selain itu = assignee.',
            'Hak lihat: pengaju, assignee, atau SA. Selain itu: Anda tidak berhak melihat request ini.',
          ],
        },
      ],
    },
  ],
}
