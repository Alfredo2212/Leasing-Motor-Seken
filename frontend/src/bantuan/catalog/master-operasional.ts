import type { HelpGuide } from '../types'

/** Guide #10 — Master Operasional (`/master/operasional`). */
export const MASTER_OPERASIONAL_GUIDE: HelpGuide = {
  id: 'master-operasional',
  order: 10,
  title: 'Master Operasional',
  route: '/master/operasional',
  menuCode: 'MASTER_OPERASIONAL',
  summary:
    'Cabang, titik Kehadiran, dan kalender operasional (hari libur / masuk override).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route grup: /master/operasional. Index mengalihkan ke /master/operasional/hari-libur. Menu MASTER_OPERASIONAL membuka Cabang + Hari Libur; titik Kehadiran butuh MASTER_OPERASIONAL_KEHADIRAN (atau SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi grup: master organisasi cabang, titik absensi, dan kalender hari kerja. Breadcrumb: Dashboard → Master → Master Operasional.',
        },
        {
          type: 'ul',
          items: [
            'Hari Libur — /master/operasional/hari-libur',
            'Cabang — /master/operasional/cabang',
            'Kehadiran — /master/operasional/kehadiran',
          ],
        },
        {
          type: 'note',
          text: 'Factory wipe setelah unlock lisensi CORE menghapus transaksi/jurnal, tetapi master Cabang dan titik Kehadiran tetap (Cabang §9.10).',
        },
      ],
    },
    {
      id: 'tab-cabang',
      title: 'Tab Cabang',
      blocks: [
        {
          type: 'p',
          text: 'Daftar unit `kode_cabang` (001 pusat dan slot cabang dari redeem lisensi BRANCH). Slot baru dari redeem: kode otomatis, data kosong, status NONAKTIF — isi nama, pengurus, no SK pengurus, telp kantor, dan alamat, lalu aktifkan.',
        },
        {
          type: 'ul',
          items: [
            'Rename nama hanya selama belum pernah ada jurnal bertag kode itu. Pengurus, no SK, telp kantor, dan alamat tetap bisa diubah.',
            'Nonaktif mengikuti aturan Cabang §1 (bukan syarat RAK=0).',
            'Home user dan penomoran memakai kode cabang aktif; lihat juga Setting → Penomoran.',
          ],
        },
      ],
    },
    {
      id: 'tab-kehadiran',
      title: 'Tab Kehadiran',
      blocks: [
        {
          type: 'p',
          text: 'Master titik absensi per cabang (koordinat + radius). Dipakai Absensi/Kehadiran Edge dan filter Laporan Kehadiran CORE. Tanpa titik ber-koordinat, Generate Map Denah ditolak.',
        },
        {
          type: 'ul',
          items: [
            'Titik bisa multi-cabang setelah redeem BRANCH + sync Edge §2.14.',
            'Menu grant: MASTER_OPERASIONAL_KEHADIRAN.',
          ],
        },
      ],
    },
    {
      id: 'tab-hari-libur',
      title: 'Tab Hari Libur',
      blocks: [
        {
          type: 'p',
          text: 'Mengatur kalender yang dipakai sistem untuk memutuskan apakah suatu tanggal adalah hari libur atau hari kerja. Hasil resolusi dipakai antara lain saat cascade EOD (melewati hari libur) dan saat menghitung hari tunggak / accrue denda (bersama Mode JTO di Master Kredit → Jadwal Kredit).',
        },
        {
          type: 'p',
          text: 'Resolusi satu tanggal (urutan cek, berhenti di aturan pertama yang cocok):',
        },
        {
          type: 'ol',
          items: [
            'Tanggal ada di Hari masuk override → hari kerja (bukan libur), meski juga ada di Libur tambahan atau jatuh pada Libur fix.',
            'Tanggal ada di Libur tambahan → libur.',
            'Hari dalam minggu tanggal itu (Senin=1 … Minggu=7) ada di Libur fix → libur.',
            'Selain itu → hari kerja.',
          ],
        },
        {
          type: 'note',
          text: 'Jika tanggal yang sama ada di Libur tambahan dan Hari masuk override, yang menang adalah override (hari kerja).',
        },
      ],
    },
    {
      id: 'field-libur-fix',
      title: 'Libur fix (pola minggu)',
      blocks: [
        {
          type: 'p',
          text: 'Checkbox.Group. Centang hari yang selalu libur setiap minggu.',
        },
        {
          type: 'table',
          headers: ['Label checkbox', 'Nilai tersimpan'],
          rows: [
            ['Senin', '1'],
            ['Selasa', '2'],
            ['Rabu', '3'],
            ['Kamis', '4'],
            ['Jumat', '5'],
            ['Sabtu', '6'],
            ['Minggu', '7'],
          ],
        },
        {
          type: 'ul',
          items: [
            'Boleh centang beberapa hari sekaligus.',
            'Kosong = tidak ada pola libur mingguan (hanya Libur tambahan / override yang berlaku).',
            'Validasi server: tiap nilai harus 1–7; di luar itu ditolak dengan pesan “Hari libur fix harus antara 1 (Senin) sampai 7 (Minggu).”',
          ],
        },
      ],
    },
    {
      id: 'field-libur-tambahan',
      title: 'Libur tambahan',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Kontrol', 'DatePicker multiple (bisa banyak tanggal).'],
            ['Label', 'Libur tambahan'],
            ['Extra', 'Pilih tanggal libur tambahan (bisa banyak).'],
            ['Format', 'YYYY-MM-DD'],
            ['Placeholder', 'Pilih tanggal'],
            [
              'Arti',
              'Tanggal spesifik yang libur di luar (atau di samping) pola mingguan — contoh cuti bersama / libur nasional.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tanggal duplikat digabung unik saat simpan. Daftar kosong = tidak ada libur tambahan.',
        },
      ],
    },
    {
      id: 'field-hari-masuk',
      title: 'Hari masuk override',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Kontrol', 'DatePicker multiple.'],
            ['Label', 'Hari masuk override'],
            [
              'Extra',
              'Tanggal yang biasanya libur fix tetap masuk kerja (bisa banyak).',
            ],
            ['Format', 'YYYY-MM-DD'],
            ['Placeholder', 'Pilih tanggal'],
            [
              'Arti',
              'Pengecualian: tanggal itu dipaksa hari kerja. Berguna misalnya Sabtu yang biasanya libur fix tetapi kantor tetap buka, atau tanggal yang sempat masuk Libur tambahan tetapi kemudian dibuka.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Override mengalahkan Libur fix dan Libur tambahan untuk tanggal yang sama.',
        },
      ],
    },
    {
      id: 'simpan-hari-libur',
      title: 'Simpan',
      blocks: [
        {
          type: 'ol',
          items: [
            'Atur Libur fix, Libur tambahan, dan Hari masuk override.',
            'Tekan Simpan — server mengganti seluruh set (replace): data lama ketiga daftar diganti dengan isian form saat itu, bukan digabung di atas data lama.',
            'Pesan sukses dari server ditampilkan; form diisi ulang dari data tersimpan.',
          ],
        },
        {
          type: 'p',
          text: 'Form dinonaktifkan saat loading. Tidak ada tombol reset terpisah; muat ulang halaman untuk membuang perubahan lokal yang belum disimpan.',
        },
      ],
    },
  ],
}
