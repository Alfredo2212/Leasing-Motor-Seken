import type { HelpGuide } from '../types'

/** Guide #46 — Log Interface (viewer AuditLogViewerPage kind=interface). */
export const LOG_INTERFACE_GUIDE: HelpGuide = {
  id: 'log-interface',
  order: 46,
  title: 'Audit / Log Interface',
  route: '/audit/interface',
  menuCode: 'AUDIT_LOG_INTERFACE',
  summary:
    'Jejak aksi pengguna di antarmuka aplikasi: pilih tanggal, muat ulang, cari teks baris, lihat isi file .txt harian, unduh penuh. Hub /audit hanya navigasi.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /audit/interface. Dibutuhkan menu AUDIT_LOG_INTERFACE (atau akun SA). Judul: Audit / Log Interface. Teks: Jejak aksi pengguna di antarmuka aplikasi. Crumb: Dashboard → Audit (/audit) → Log Interface.',
        },
        {
          type: 'ul',
          items: [
            'Satu komponen viewer bersama Log Database / Log Backend; bedanya kind = interface (API & nama file unduhan).',
            'Kartu di hub Audit: Log Interface — Jejak aksi pengguna di antarmuka (buka halaman, simpan, setujui, unduh).',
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
              'Panggil ulang GET /api/audit/logs?kind=interface&date=YYYY-MM-DD. Loading pada tombol + Spin area konten.',
            ],
            [
              'Unduh .txt',
              'Primary. GET /api/audit/logs/download?kind=interface&date=…. Disabled jika file belum ada (exists = false). Nama file unduhan: interface-{YYYY-MM-DD}.txt.',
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
              'Fallback gagal muat; atau pesan server (mis. Gagal membaca audit log: interface).',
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
          text: 'needs-review: isi baris log interface (format kolom aksi/halaman/detail) tidak digambarkan di FE viewer — hanya teks mentah file. Hub Audit infoItems (akses per jenis log, parent Audit, file .txt) hanya di /audit, bukan di halaman ini.',
        },
      ],
    },
  ],
}
