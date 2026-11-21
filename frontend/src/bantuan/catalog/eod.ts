import type { HelpGuide } from '../types'

/** Guide #49 — End of Day / Start of Day (`/eod`). */
export const EOD_GUIDE: HelpGuide = {
  id: 'eod',
  order: 49,
  title: 'End of Day / Start of Day',
  route: '/eod',
  menuCode: 'EOD',
  summary:
    'Tutup atau buka hari operasional: label UI mengikuti dayStatus OPEN/CLOSED, cek neraca sebelum EOD, jalankan End of Day atau Start of Day, auto-backup SQL sebelum SOD/EOD saat lisensi UNLOCKED, dan input lisensi trial bila perlu. Redirect /pembukuan/eod → /eod.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /eod. Dibutuhkan menu EOD (atau akun SA). Label menu katalog: End of Day / Start of Day. Redirect path lama: /pembukuan/eod → /eod.',
        },
        {
          type: 'ul',
          items: [
            'Muat awal: GET /api/eod/status. Gagal: Gagal memuat status EOD, atau pesan server.',
            'Judul dan paragraf penjelasan berganti menurut dayStatus (lihat section Status hari).',
            'Tidak ada modal konfirmasi sebelum Jalankan End of Day / Jalankan Start of Day — klik langsung memanggil API.',
            'Lisensi UNLOCKED: sebelum setiap Start of Day dan End of Day (termasuk tiap hari cascade libur), sistem membuat cadangan SQL otomatis di server. Gagal auto-backup membatalkan SOD/EOD (pesan berisi “auto-backup database gagal”). Mode trial / LOCKED / PRE_TRIAL: auto-backup dilewati. File unggahan tidak dicadangkan otomatis.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: brief Phase menyebut “modal konfirmasi”; di EodPage.tsx tidak ada Modal.confirm / modal konfirmasi run — hanya modal Mode Trial.',
        },
      ],
    },
    {
      id: 'status-hari',
      title: 'Status hari (OPEN ↔ CLOSED)',
      blocks: [
        {
          type: 'table',
          headers: ['dayStatus', 'Judul halaman', 'Paragraf (intisari UI)'],
          rows: [
            [
              'CLOSED',
              'SOD — Start of Day',
              'Hari operasional tertutup setelah EOD. Tekan Start of Day untuk membuka tanggal sistem {DD/MM/YYYY} agar transaksi dan jurnal kembali tersedia. Siapa pun yang punya menu ini boleh membuka hari.',
            ],
            [
              'bukan CLOSED (biasanya OPEN)',
              'EOD — End of Day',
              'Satu klik menjalankan EOD penuh. Sukses → tanggal maju dan hari ditutup (wajib Start of Day di hari kerja). Hari libur beruntun ditutup otomatis sampai tanggal kerja berikutnya. Langkah tiap hari (teks UI): auto debet → amortisasi → tunggak / denda / KOL + KOL CIF → PPKA → snapshot → cek neraca.',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Alert status', 'Teks'],
          rows: [
            [
              'Message (loading, status belum ada)',
              'Memuat tanggal sistem…',
            ],
            [
              'Message (ada status)',
              'Tanggal sistem: {DD/MM/YYYY} — status {OPEN|CLOSED|…}',
            ],
            [
              'Description (ada lastRun)',
              'EOD terakhir: {DD/MM/YYYY businessDate} — {status} (opsional: ({errorMessage}))',
            ],
            ['Description (tanpa lastRun)', 'Belum ada riwayat EOD.'],
          ],
        },
        {
          type: 'p',
          text: 'Warna alert: CLOSED → success; selain itu → info. Tanggal tampilan: ISO YYYY-MM-DD → DD/MM/YYYY; null → -.',
        },
      ],
    },
    {
      id: 'neraca',
      title: 'Alert neraca (hanya jika hari belum CLOSED)',
      blocks: [
        {
          type: 'p',
          text: 'Ditampilkan dari status.neraca saat dayStatus bukan CLOSED. Hilang saat CLOSED.',
        },
        {
          type: 'table',
          headers: ['Kondisi', 'Message / description'],
          rows: [
            [
              'balanced = true',
              'Message success: Neraca klop (A = K + M efektif). Description: Aset {Rp} · Kewajiban {Rp} · Modal efektif {Rp} (M {Rp} + P {Rp} − B {Rp}) · Selisih {Rp}',
            ],
            [
              'balanced = false',
              'Message warning: Neraca belum seimbang. Description pola sama (Aset / Kewajiban / Modal efektif (M + P − B) / Selisih).',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Field nominal: totalAset, kewajiban, modal, pendapatan, beban, modalEfektif, selisih — format id-ID; null → —.',
            'Label singkat di UI: Aset, Kewajiban, Modal efektif, M (modal), P (pendapatan), B (beban), Selisih.',
          ],
        },
      ],
    },
    {
      id: 'tombol-run',
      title: 'Jalankan EOD / SOD',
      blocks: [
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Jalankan Start of Day',
              'Tampil jika CLOSED. POST /api/eod/sod. Loading pada tombol (running).',
            ],
            [
              'Jalankan End of Day',
              'Tampil jika bukan CLOSED. Disabled jika dayStatus ≠ OPEN. POST /api/eod/run. Loading pada tombol (running).',
            ],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan FE', 'Kapan'],
          rows: [
            [
              'result.message (toast success)',
              'EOD: hanya jika result.status === SUCCESS. SOD: selalu success path API (message dari respons).',
            ],
            [
              'result.errorMessage || result.message || EOD gagal',
              'EOD respons non-SUCCESS (toast error).',
            ],
            ['EOD gagal', 'Fallback catch runEod (atau pesan Error).'],
            ['Start of Day gagal', 'Fallback catch runSod (atau pesan Error).'],
          ],
        },
        {
          type: 'p',
          text: 'Contoh message sukses dari server (boleh berubah dengan tanggal): EOD sukses. Tanggal sistem maju ke {YYYY-MM-DD} (hari ditutup). / Start of Day sukses. Hari operasional {YYYY-MM-DD} dibuka. Transaksi dan jurnal kembali tersedia.',
        },
        {
          type: 'ul',
          items: [
            'Contoh error konflik server yang bisa muncul di toast: Hari sudah dibuka. Start of Day tidak perlu diulang. / Hari masih tertutup. Lakukan Start of Day terlebih dahulu sebelum End of Day. / Tanggal sistem {d} sudah ditutup EOD. Tidak dapat dijalankan ulang. / End of Day sedang berjalan. Transaksi sementara diblokir.',
            'Contoh error auto-backup (lisensi UNLOCKED): pesan berisi “auto-backup database gagal” — SOD/EOD tidak dijalankan; unduh cadangan otomatis dari menu Backup Database.',
            'Setelah run (sukses/gagal): status halaman di-reload + refresh tanggal sistem di konteks business day.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: langkah pipeline EOD di paragraf UI (auto debet → … → cek neraca) adalah teks penjelasan FE; detail gagal per langkah hanya lewat message/errorMessage server — jangan diasumsikan ada progress step di UI.',
        },
      ],
    },
    {
      id: 'lisensi-trial',
      title: 'Lisensi trial (inline + modal)',
      blocks: [
        {
          type: 'p',
          text: 'Blok inline “Kode lisensi” + LicenseRequestCode tampil jika licenseState === TRIAL (dari branding), terlepas OPEN/CLOSED.',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Arti'],
          rows: [
            [
              'Permintaan kode lisensi',
              'Label komponen LicenseRequestCode. Tombol kode: salin ke clipboard. Kosong → —. Sukses salin: Kode permintaan disalin. Gagal: Gagal menyalin kode permintaan.',
            ],
            ['Kode lisensi', 'Label di atas input. Placeholder: Tempel kode lisensi. Enter → Simpan.'],
            ['Simpan', 'Primary. Panggil unlockLicense(token); kosong → Kode lisensi wajib diisi.'],
          ],
        },
        {
          type: 'table',
          headers: ['Pesan unlock', 'Kapan'],
          rows: [
            [
              'Lisensi berhasil dibuka. Transaksi, jurnal, dan agunan telah direset. Akun pengguna tidak diubah.',
              'Sukses unlock + applyLicense. Sesi tetap. User dan master COA tidak dihapus.',
            ],
            [
              'Gagal membuka lisensi',
              'Fallback; atau pesan server (mis. Token lisensi tidak untuk komputer ini. / Token lisensi sudah pernah digunakan. / Format token lisensi tidak valid.).',
            ],
            ['Kode lisensi wajib diisi', 'Token kosong saat Simpan.'],
          ],
        },
        {
          type: 'p',
          text: 'Modal Mode Trial: terbuka otomatis jika shouldPromptTrialLicense = (dayStatus === CLOSED && licenseState === TRIAL) dan user belum menekan Tutup di sesi prompt itu. maskClosable false. Teks: Aplikasi sedang dalam mode trial. Masukkan kunci lisensi untuk membuka kunci. Isi: LicenseRequestCode + Input placeholder Tempel kode lisensi. Footer: Tutup | Simpan (sama handler unlock). Tutup = dismiss prompt (bisa dibuka lagi jika status tetap CLOSED+TRIAL setelah refresh kondisi). Unlock sukses dari modal/inline sama: toast reset transaksi/jurnal/agunan, sesi pengguna tetap.',
        },
        {
          type: 'note',
          text: 'Factory wipe unlock CORE: master Cabang, COA/RAK, dan titik Kehadiran tidak dihapus. Detail redeem: Setting → Lisensi.',
        },
      ],
    },
  ],
}
