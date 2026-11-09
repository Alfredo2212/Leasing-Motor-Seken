import type { HelpGuide } from '../types'

/** Guide #48 — Log Backend (viewer AuditLogViewerPage kind=backend). */
export const LOG_BACKEND_GUIDE: HelpGuide = {
  id: 'log-backend',
  order: 48,
  title: 'Audit / Log Backend',
  route: '/audit/backend',
  menuCode: 'AUDIT_LOG_BACKEND',
  summary:
    'Aliran log aplikasi backend: pilih tanggal, muat ulang, cari teks baris, lihat isi file .txt harian, unduh penuh. Hub /audit hanya navigasi.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /audit/backend. Dibutuhkan menu AUDIT_LOG_BACKEND (atau akun SA). Judul: Audit / Log Backend. Teks: Aliran log aplikasi backend. Crumb: Dashboard → Audit (/audit) → Log Backend.',
        },
        {
          type: 'ul',
          items: [
            'Satu komponen viewer bersama Log Interface / Log Database; bedanya kind = backend (API & nama file unduhan).',
            'Kartu di hub Audit: Log Backend — Aliran log aplikasi backend harian (INFO ke atas).',
            'Redirect path lama: /stub/log → /audit (hub, bukan langsung ke halaman ini).',
            'Log disimpan sebagai file harian .txt di server (bukan di database).',
          ],
        },
      ],
    },
    {
      id: 'filter-aksi',
      title: 'Tanggal, Muat ulang, Unduh',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'DatePicker',
              'Format DD/MM/YYYY, allowClear false. Default: hari kalender sekarang (dayjs()). Saat diganti, halaman memuat ulang otomatis untuk tanggal itu (API date = YYYY-MM-DD).',
            ],
            [
              'Muat ulang',
              'Panggil ulang GET /api/audit/logs?kind=backend&date=YYYY-MM-DD. Loading pada tombol + Spin area konten.',
            ],
            [
              'Unduh .txt',
              'Primary. GET /api/audit/logs/download?kind=backend&date=…. Disabled jika file belum ada (exists = false). Nama file unduhan: backend-{YYYY-MM-DD}.txt.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            ['Unduhan audit log dimulai', 'Sukses klik Unduh .txt'],
            [
              'Gagal mengunduh audit log',
              'Fallback gagal unduh; atau pesan server (mis. File audit tidak ditemukan untuk tanggal {YYYY-MM-DD}.).',
            ],
            [
              'Gagal memuat audit log',
              'Fallback gagal muat; atau pesan server (mis. Gagal membaca audit log: backend).',
            ],
          ],
        },
      ],
    },
    {
      id: 'cari-meta',
      title: 'Cari teks dan meta file',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol / meta', 'Arti'],
          rows: [
            [
              'Cari teks',
              'Input.Search, allowClear. Placeholder: Cari teks dalam log hari ini…. Filter klien: baris yang mengandung teks (case-insensitive). Tidak memanggil API ulang.',
            ],
            [
              'Meta kanan (jika exists)',
              '{YYYY-MM-DD} · {ukuran} KB; jika truncated: ditambah · ditampilkan sebagian (tail). Ukuran = sizeBytes / 1024, 1 desimal.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Alert warning (jika truncated + note dari server): teks note exact, pola File terlalu besar ({n} byte). Menampilkan {MAX} byte terakhir. Gunakan Unduh untuk file lengkap. (MAX inline ≈ 512 KiB.)',
        },
      ],
    },
    {
      id: 'konten',
      title: 'Area konten log',
      blocks: [
        {
          type: 'ul',
          items: [
            'Loading: Spin menutupi area konten.',
            'Kosong (tidak loading, file tidak ada / content kosong): Empty — Tidak ada log untuk tanggal {DD/MM/YYYY}. File akan muncul setelah ada peristiwa yang tercatat.',
            'Filter aktif tapi tidak ada baris cocok: Empty — Tidak ada baris yang cocok dengan pencarian.',
            'Ada isi: teks monospaced (pre) putih di latar gelap; filter kosong = seluruh content; filter terisi = hanya baris cocok digabung newline.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: isi baris log backend (level/format appender) tidak digambarkan di FE viewer — hanya teks mentah file. Kartu hub menyebut INFO ke atas; detail level di luar UI halaman ini.',
        },
      ],
    },
  ],
}
