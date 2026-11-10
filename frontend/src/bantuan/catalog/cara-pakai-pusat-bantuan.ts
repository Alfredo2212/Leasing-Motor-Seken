import type { HelpGuide } from '../types'

/** Guide #54 — Cara pakai Pusat Bantuan (`/bantuan`). Meta-guide; menuCode null. */
export const CARA_PAKAI_PUSAT_BANTUAN_GUIDE: HelpGuide = {
  id: 'cara-pakai-pusat-bantuan',
  order: 54,
  title: 'Cara pakai Pusat Bantuan',
  route: '/bantuan',
  menuCode: null,
  summary:
    'Cara membuka Resource Center, membaca daftar panduan yang boleh Anda lihat, membuka satu guide, navigasi section, kembali ke daftar, dan mengunduh PDF per panduan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route hub: /bantuan. Route detail: /bantuan/:guideId. Redirect path lama: /stub/bantuan → /bantuan. Menu sidebar: Bantuan (selalu terlihat untuk user yang sudah login; tidak tergantung grant menu). Guide ini memakai menuCode null agar selalu muncul di katalog.',
        },
        {
          type: 'ul',
          items: [
            'Judul hub: Pusat Bantuan. Deskripsi hub: Panduan singkat per halaman menu. Hanya menampilkan modul yang dapat Anda akses.',
            'Crumb hub: Dashboard → Bantuan.',
            'Butuh login (di dalam AppShell setelah autentikasi). Tidak ada walkthrough, onboarding paksa, atau chatbot.',
            'Satu kartu di daftar = satu panduan = satu halaman menu aplikasi. Isi panduan lain tidak diuraikan di sini.',
          ],
        },
      ],
    },
    {
      id: 'membuka',
      title: 'Membuka Pusat Bantuan',
      blocks: [
        {
          type: 'ol',
          items: [
            'Login ke aplikasi.',
            'Di sidebar, pilih menu Bantuan (ikon tanda tanya; area menu sekunder).',
            'Halaman hub /bantuan menampilkan daftar panduan yang terlihat untuk akun Anda.',
          ],
        },
        {
          type: 'p',
          text: 'Anda juga bisa membuka langsung URL /bantuan atau /bantuan/{id-guide}. Path /stub/bantuan dialihkan ke /bantuan.',
        },
      ],
    },
    {
      id: 'daftar-visibilitas',
      title: 'Daftar panduan dan siapa yang melihatnya',
      blocks: [
        {
          type: 'p',
          text: 'Daftar dihubungkan dari listVisibleGuides(menus user, flag SA), diurutkan naik menurut order guide.',
        },
        {
          type: 'table',
          headers: ['Kondisi', 'Arti'],
          rows: [
            [
              'Akun SA',
              'Semua guide di katalog ditampilkan.',
            ],
            [
              'menuCode = null',
              'Selalu tampil untuk user login (contoh: Dashboard, guide Cara pakai Pusat Bantuan ini).',
            ],
            [
              'menuCode = kode menu',
              'Tampil hanya jika kode itu ada di menus user (modul yang menunya dia punya).',
            ],
            [
              'Guide tidak terlihat / id tidak ada',
              'Membuka /bantuan/{id} mengalihkan kembali ke /bantuan (tanpa pesan toast).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Elemen kartu', 'Arti'],
          rows: [
            ['Judul', 'guide.title — nama panduan.'],
            ['Ringkasan', 'guide.summary — satu kalimat isi panduan.'],
            ['Meta kanan', 'guide.route — path halaman yang didokumentasikan, plus ikon panah.'],
            ['Klik kartu', 'Navigasi ke /bantuan/{guide.id}.'],
          ],
        },
        {
          type: 'p',
          text: 'Jika tidak ada guide yang terlihat: teks Belum ada panduan yang tersedia untuk akun Anda.',
        },
        {
          type: 'note',
          text: 'needs-review: brief menyebut filter/cari di hub; di BantuanHubPage.tsx tidak ada Input.Search / filter teks — hanya daftar kartu atau empty state di atas.',
        },
      ],
    },
    {
      id: 'membaca-guide',
      title: 'Membuka dan membaca satu panduan',
      blocks: [
        {
          type: 'p',
          text: 'Halaman detail memakai judul = guide.title, deskripsi = guide.summary. Crumb: Dashboard → Bantuan (/bantuan) → {judul guide}.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Daftar section (kiri)',
              'Tombol per section.title. Klik → gulir halus ke heading section (id HTML = section.id).',
            ],
            [
              '← Kembali ke daftar',
              'Link Button; navigasi ke /bantuan.',
            ],
            [
              'Isi panduan',
              'Renderer GuideBody: paragraf, daftar, tabel, catatan. Tanpa gambar.',
            ],
            [
              'Unduh PDF',
              'Tombol primary kanan atas (ikon PDF). Lihat section Unduh PDF.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Breadcrumb Bantuan di detail bisa diklik untuk kembali ke hub.',
            'Tidak ada tombol next/prev antar guide; pilih lagi dari daftar hub.',
          ],
        },
      ],
    },
    {
      id: 'unduh-pdf',
      title: 'Unduh PDF per panduan',
      blocks: [
        {
          type: 'p',
          text: 'Export hanya per guide yang sedang dibuka (bukan PDF gabungan seluruh Pusat Bantuan). File disimpan di browser: panduan-{guide.id}.pdf (karakter id dibersihkan; max 48 karakter).',
        },
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            ['PDF panduan diunduh', 'Sukses setelah exportGuidePdf selesai.'],
            [
              'Gagal mengekspor PDF',
              'Fallback jika error bukan Error; jika Error, dipakai err.message exact.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Tombol Unduh PDF menampilkan loading selama proses unduh.',
            'Isi PDF (yang terlihat setelah unduh): kop surat (jika aktif), judul guide, summary, baris Route aplikasi: {route}, baris Diekspor: {tanggal-waktu locale id-ID}, lalu setiap section + bloknya.',
          ],
        },
        {
          type: 'table',
          headers: ['Letterhead namaPdf', 'Sumber di FE'],
          rows: [
            [
              'Nama dari branding',
              'GET branding publik: namaPdf (trim) jika ada; jika kosong → namaSistem (trim).',
            ],
            [
              'Fallback bantuan',
              'Jika keduanya kosong: Xentrix - Pusat Bantuan.',
            ],
            [
              'Kop surat nonaktif',
              'kopSuratAktif = false → kop tidak digambar; konten mulai dari margin atas.',
            ],
            [
              'Logo / kontak',
              'Logo digambar jika kop aktif, hasLogo, dan unduhan logo berhasil. Alamat / Telepon / Email ikut branding bila terisi.',
            ],
          ],
        },
        {
          type: 'note',
          text: 'needs-review: konstanta HELP_LETTERHEAD_GLOBAL = Xentrix ada di exportGuidePdf.ts tetapi tidak pernah terpakai (setelah branding kosong langsung Xentrix - Pusat Bantuan). Checklist menyebut urutan branding → Xentrix → Xentrix - Pusat Bantuan; perilaku kode saat ini melewati Xentrix saja.',
        },
      ],
    },
    {
      id: 'batasan',
      title: 'Batasan Resource Center',
      blocks: [
        {
          type: 'ul',
          items: [
            'Tidak mengubah data transaksi atau master; hanya dokumentasi.',
            'Visibilitas isi katalog mengikuti menu user (+ Dashboard & Bantuan yang selalu ada); SA melihat semua.',
            'Tidak mendokumentasikan ulang isi setiap modul di guide ini — buka kartu panduan modul terkait.',
          ],
        },
      ],
    },
  ],
}
