import type { HelpGuide } from '../types'

/** Guide #10 — Master Operasional (`/master/operasional`). */
export const MASTER_OPERASIONAL_GUIDE: HelpGuide = {
  id: 'master-operasional',
  order: 10,
  title: 'Master Operasional',
  route: '/master/operasional',
  menuCode: 'MASTER_OPERASIONAL',
  summary:
    'Kalender operasional: pola libur mingguan, tanggal libur tambahan, dan tanggal masuk override.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route grup: /master/operasional. Index mengalihkan ke /master/operasional/hari-libur. Dibutuhkan menu MASTER_OPERASIONAL (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi grup: kalender operasional dan parameter hari kerja. Saat ini hanya ada satu tab: Hari Libur.',
        },
        {
          type: 'ul',
          items: ['Hari Libur — /master/operasional/hari-libur'],
        },
      ],
    },
    {
      id: 'tab-hari-libur',
      title: 'Tab Hari Libur',
      blocks: [
        {
          type: 'p',
          text: 'Mengatur hari yang dianggap libur oleh sistem. Resolusi tanggal (urutan cek):',
        },
        {
          type: 'ol',
          items: [
            'Jika tanggal ada di Hari masuk override → dianggap hari kerja (bukan libur).',
            'Jika tanggal ada di Libur tambahan → dianggap libur.',
            'Jika hari dalam minggu (Senin=1 … Minggu=7) ada di Libur fix → dianggap libur.',
            'Selain itu → hari kerja.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: dampak penuh di EOD / jadwal tunggak / kolektibilitas mengikuti helper isLibur di backend; detail per modul transaksi tidak diuraikan di halaman ini.',
        },
      ],
    },
    {
      id: 'field-hari-libur',
      title: 'Field Hari Libur',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Libur fix (pola minggu)',
              'Checkbox grup hari: Senin, Selasa, Rabu, Kamis, Jumat, Sabtu, Minggu. Boleh centang beberapa (atau kosong = tidak ada pola mingguan). Nilai tersimpan 1–7 (Senin–Minggu).',
            ],
            [
              'Libur tambahan',
              'DatePicker multi-tanggal. Extra: “Pilih tanggal libur tambahan (bisa banyak).” Format tampilan YYYY-MM-DD. Placeholder: Pilih tanggal.',
            ],
            [
              'Hari masuk override',
              'DatePicker multi-tanggal. Extra: “Tanggal yang biasanya libur fix tetap masuk kerja (bisa banyak).” Format YYYY-MM-DD. Mengalahkan Libur fix dan Libur tambahan untuk tanggal yang sama.',
            ],
          ],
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
            'Atur checkbox dan tanggal sesuai kebutuhan.',
            'Tekan Simpan — seluruh set libur diganti sesuai isian saat itu (replace, bukan menambah di atas data lama di server).',
            'Pesan sukses dari server ditampilkan; form diisi ulang dari data tersimpan.',
          ],
        },
        {
          type: 'p',
          text: 'Validasi server: nilai Libur fix harus antara 1 (Senin) sampai 7 (Minggu). Tanggal duplikat pada daftar yang sama digabung unik.',
        },
      ],
    },
  ],
}
