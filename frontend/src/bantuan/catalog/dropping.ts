import type { HelpGuide } from '../types'

/** Guide #24 — Dropping (`/proses/dropping`). */
export const DROPPING_GUIDE: HelpGuide = {
  id: 'dropping',
  order: 24,
  title: 'Dropping',
  route: '/proses/dropping',
  menuCode: 'DROPPING',
  summary:
    'Ajukan aktivasi kredit draft: preflight gate, panel otor HAK DROPPING_KREDIT (minta remote / setuju meja), preview jadwal, cabut permintaan.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /proses/dropping. Dibutuhkan menu DROPPING (atau akun SA). Path stub /stub/dropping dialihkan ke sini.',
        },
        {
          type: 'p',
          text: 'Fungsi: mengaktifkan kredit DRAFT_INPUT menjadi ACTIVE melalui otorisasi dropping. List hanya menampilkan status DRAFT_INPUT dan MENUNGGU_OTORISASI_DROPPING. Setelah Setuju → ACTIVE dan hilang dari list ini.',
        },
        {
          type: 'p',
          text: 'Teks sekunder halaman: Draft / menunggu otor. Detail/Preview menampilkan estimasi jadwal. Panel otor tidak mengunci halaman — bisa disampingkan sambil cek list atau preview. Setelah Setuju → ACTIVE (hilang dari list ini).',
        },
        {
          type: 'ul',
          items: [
            'Hak kandidat tukang otor: DROPPING_KREDIT (listKandidat / listKandidatDropping). Tidak memakai jenis limit transaksi (bukan SETORAN/dll.).',
            'Preflight + Setuju juga mengecek mapping PPKA, COA pokok produk, mapping jenis biaya pada baris biaya, dan COA Titipan Nasabah.',
            'Peringatan KOL grup (jika sakelar master aktif) bisa muncul sebelum buka panel / sebelum Setuju — komponen usePeringatanKolGrup.',
          ],
        },
      ],
    },
    {
      id: 'daftar',
      title: 'Daftar eligible',
      blocks: [
        {
          type: 'p',
          text: 'Data = listKredit() lalu filter status DRAFT_INPUT | MENUNGGU_OTORISASI_DROPPING. Pagination 20. Gagal: Gagal memuat kredit.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['No. Ref', 'noReferensiInternal.'],
            ['Nasabah', '{CIF} — {nama}.'],
            [
              'Status',
              'Teks mentah status (DRAFT_INPUT / MENUNGGU_OTORISASI_DROPPING) — tanpa Tag warna seperti di Kredit.',
            ],
            ['Plafon', 'Format id-ID atau -.'],
            ['Aksi', 'Lihat tabel aksi di bawah.'],
          ],
        },
        {
          type: 'table',
          headers: ['Status baris', 'Tombol aksi'],
          rows: [
            [
              'DRAFT_INPUT',
              'Detail / Preview; Ajukan Dropping (primary; loading saat openingOtorId; disabled jika modal peringatan KOL terbuka).',
            ],
            [
              'MENUNGGU_OTORISASI_DROPPING',
              'Detail / Preview; Panel Otor; Cabut (danger).',
            ],
          ],
        },
      ],
    },
    {
      id: 'preview',
      title: 'Detail / Preview jadwal',
      blocks: [
        {
          type: 'p',
          text: 'Membuka JadwalNotebookPreview (estimasi jadwal read-only, tidak menulis DB). Juga bisa dibuka dari link Preview di header drawer panel otor.',
        },
        {
          type: 'note',
          text: 'Isi detail notebook mengikuti komponen preview jadwal; panduan penuh menu Jadwal Angsuran ada di guide terpisah.',
        },
      ],
    },
    {
      id: 'preflight',
      title: 'Preflight Ajukan Dropping',
      blocks: [
        {
          type: 'p',
          text: 'Untuk DRAFT_INPUT, sebelum panel otor: API GET /api/kredit/{id}/dropping/preflight. Sukses: siap=true, message Siap ajukan dropping. Pilih tukang otor., plus daftar kandidat.',
        },
        {
          type: 'p',
          text: 'Yang dicek server (gagal → modal error Tidak bisa ajukan dropping + toast pesan):',
        },
        {
          type: 'table',
          headers: ['Pesan / kondisi', 'Arti'],
          rows: [
            ['Kredit tidak ditemukan.', 'loanId invalid.'],
            [
              'Ajukan Dropping hanya untuk kredit status DRAFT_INPUT (status sekarang: …).',
              'Status bukan draft.',
            ],
            [
              'Produk kredit wajib terisi sebelum ajukan dropping.',
              'productId kosong.',
            ],
            [
              'Produk kredit tidak ditemukan.',
              'Produk hilang.',
            ],
            [
              'COA Belum diatur — lengkapi COA Pokok (arah drop) di Master Produk.',
              'Pokok Debet/Kredit produk belum lengkap.',
            ],
            [
              'COA Belum diatur (mapping PPKA Kolektabilitas belum lengkap)',
              'Master Kolektabilitas PPKA belum lengkap. FE menambah kalimat: Lengkapi mapping di Master → Master Kredit → Kolektabilitas, lalu coba lagi. (jika pesan mengandung “coa belum diatur” atau “ppka”).',
            ],
            [
              'COA Belum diatur',
              'Mapping jenis biaya Pair 1/2 pada baris biaya nominal > 0 belum lengkap.',
            ],
            [
              'Saldo titipan tidak mencukupi untuk biaya kredit. ({nama} {nominal})',
              'Gate biaya yang mendebet leaf titipan (proyeksi saldo).',
            ],
            [
              'COA Belum diatur — lengkapi COA Titipan Nasabah di Master Transaksi.',
              'Titipan global belum di-set.',
            ],
            [
              'Pengkinian data nasabah ini masih menunggu otorisasi. Dropping tidak dapat diajukan.',
              'Ada PENGKINIAN_DATA MENUNGGU untuk debitur.',
            ],
            [
              'Pengkinian data agunan pada kredit ini masih menunggu otorisasi. Dropping tidak dapat diajukan.',
              'Ada pengkinian agunan MENUNGGU pada kredit.',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Kandidat kosong setelah preflight sukses → modal Belum ada tukang otor: Tidak ada user ber-HAK DROPPING_KREDIT. Atur di Setting → Hak Otorisasi, lalu coba lagi. OK: Mengerti.',
            'Fallback buka panel: Tidak bisa buka panel otor / Preflight dropping gagal.',
          ],
        },
      ],
    },
    {
      id: 'panel-otor',
      title: 'Drawer Panel otor',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Panel otor — {noRef}. mask=false, destroyOnClose, lebar 360. Teks: Tutup panel tanpa otor langsung: permintaan masuk Otorisasi Pending (pengaju & tukang otor melihat layar yang sama).',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Opsi kandidat DROPPING_KREDIT: {fullName} ({username}). Placeholder: User ber-HAK DROPPING_KREDIT. Jika panel terbuka tanpa kandidat (list MENUNGGU kosong): placeholder Tidak ada user ber-HAK DROPPING_KREDIT; select dan kedua tombol nonaktif. Pesan wajib di kolom: Pilih assignee.',
            ],
            [
              'Minta Otorisasi',
              'POST minta-otorisasi. Sukses toast: {res.message} Buka menu Otorisasi → Otorisasi Pending untuk memeriksa atau memutus. Message server: Permintaan otorisasi dropping berhasil dikirim. Status kredit → MENUNGGU_OTORISASI_DROPPING.',
            ],
            [
              'Password login assignee',
              'Untuk Setuju (otor langsung).',
            ],
            [
              'Setuju',
              'Otorisasi langsung meja. Assignee wajib (Pilih assignee). Password tidak wajib di form. BE password: Password tukang otor wajib diisi. / Password tukang otor salah. Tombol Setuju nonaktif selama modal peringatan KOL terbuka; Minta Otorisasi tetap bisa diklik.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Untuk baris yang sudah MENUNGGU: Panel Otor memuat kandidat via listKandidatDropping() tanpa preflight ulang (preflight khusus DRAFT_INPUT).',
        },
      ],
    },
    {
      id: 'setuju-efek',
      title: 'Efek setelah Setuju',
      blocks: [
        {
          type: 'p',
          text: 'Modal sukses judul: Dropping disetujui — kredit aktif. Content = res.message. OK: Mengerti. Toast success pesan yang sama.',
        },
        {
          type: 'p',
          text: 'Pesan server otor langsung: Otorisasi langsung berhasil (Setuju). Kredit aktif. No. kontrak: {nomorKontrak}, rekening: {nomorRekeningKredit}.',
        },
        {
          type: 'p',
          text: 'Putusan Setuju dari Inbox otorisasi (bukan halaman ini) memakai pesan: Otorisasi disetujui. Kredit aktif. No. kontrak: … (lihat guide Otorisasi bila relevan).',
        },
        {
          type: 'ul',
          items: [
            'Aktivasi juga memvalidasi plafon > 0, tenor, suku bunga, tanggal mulai, COA pokok, Pair 1 biaya, PPKA % KOL 1, dll. Contoh: Plafon wajib terisi (> 0) sebelum aktivasi. / Tanggal Mulai / Jatuh Tempo pertama wajib terisi sebelum aktivasi. / PPKA % KOL 1 belum diatur di Master Parameter Kolektibilitas. / COA Belum diatur — Pair 1 biaya \"{nama}\" …',
            'Gagal: Gagal otorisasi langsung / Gagal minta otorisasi.',
            'Konflik: Sudah ada permintaan otorisasi MENUNGGU untuk kredit ini. Cabut dulu atau tunggu putusan. / Otor langsung hanya untuk kredit DRAFT_INPUT atau MENUNGGU_OTORISASI_DROPPING. / User bukan kandidat otorisasi DROPPING_KREDIT (aktif + HAK).',
          ],
        },
      ],
    },
    {
      id: 'cabut',
      title: 'Cabut',
      blocks: [
        {
          type: 'ul',
          items: [
            'Sukses: Permintaan otorisasi dicabut. Kredit kembali dapat diedit. Status → DRAFT_INPUT.',
            'BE: Tidak ada permintaan otorisasi MENUNGGU untuk kredit ini. / Hanya pengaju (atau SA) yang boleh mencabut permintaan otorisasi.',
            'Fallback FE: Gagal cabut.',
          ],
        },
      ],
    },
  ],
}
