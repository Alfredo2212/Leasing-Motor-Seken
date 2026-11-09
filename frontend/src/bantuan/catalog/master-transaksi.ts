import type { HelpGuide } from '../types'

/** Guide #12 — Master Transaksi (`/master/transaksi`). */
export const MASTER_TRANSAKSI_GUIDE: HelpGuide = {
  id: 'master-transaksi',
  order: 12,
  title: 'Master Transaksi',
  route: '/master/transaksi',
  menuCode: 'MASTER_TRANSAKSI',
  summary:
    'COA Titipan Nasabah global, Kas per user, dan tiga induk Non Tunai global.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route grup: /master/transaksi. Index mengalihkan ke /master/transaksi/titipan-nasabah. Dibutuhkan menu MASTER_TRANSAKSI (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Deskripsi grup: Titipan Nasabah global, Kas per user, dan tiga induk COA Bank Non Tunai global (Tabungan / Giro / Deposito) untuk Setoran / Penarikan / Pendapatan / Biaya.',
        },
        {
          type: 'ul',
          items: [
            'Titipan Nasabah — /master/transaksi/titipan-nasabah',
            'Kas — /master/transaksi/kas',
            'Non Tunai — /master/transaksi/non-tunai',
          ],
        },
        {
          type: 'note',
          text: 'Path lama seperti /master/transaksi/setoran, penarikan, pendapatan, biaya, pemindahbukuan dialihkan ke tab di atas; bukan menu terpisah.',
        },
      ],
    },
    {
      id: 'tab-titipan',
      title: 'Tab Titipan Nasabah',
      blocks: [
        {
          type: 'p',
          text: 'COA Titipan Nasabah bersifat global (satu untuk semua). Dipakai otomatis pada Setoran, Penarikan, Pemindahbukuan, dan mutasi titipan pendapatan/biaya.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau jika sudah diatur — gate transaksi terkait boleh lanjut (bersama mapping lain yang wajib).',
            'Alert kuning jika belum — Setuju dropping & transaksi Setoran/Penarikan/Pemindahbukuan akan ditolak: lengkapi COA Titipan Nasabah di Master Transaksi.',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA Titipan Nasabah',
              'Wajib untuk status lengkap. Select leaf COA (searchable), boleh dikosongkan di form lalu disimpan. Placeholder: Pilih leaf COA.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan COA global.',
        },
      ],
    },
    {
      id: 'tab-kas',
      title: 'Tab Kas',
      blocks: [
        {
          type: 'p',
          text: 'Kas Kasanah & Kas Teller per user. Tunai (setoran/penarikan/pendapatan/biaya) memakai Kas Teller. Mutasi Penerimaan/Pengembalian: menu Transaksi Kas Kasanah.',
        },
        {
          type: 'ul',
          items: [
            'Alert hijau: Kas Kasanah + Kas Teller lengkap.',
            'Alert kuning: Kas belum lengkap — isi Kas Teller (wajib untuk transaksi Tunai) dan Kas Kasanah.',
          ],
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'User',
              'Select pengguna. Label: Nama (username); nonaktif ditandai [nonaktif]. Pilihan disimpan di query ?userId=…',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tabel mapping untuk user terpilih:',
        },
        {
          type: 'table',
          headers: ['Jenis transaksi', 'COA Debet', 'COA Kredit'],
          rows: [
            [
              'Kas Kasanah',
              'Select leaf (searchable). Status Lengkap / Belum di samping label.',
              '— (sisi kredit tidak dipakai)',
            ],
            [
              'Kas Teller',
              'Select leaf (searchable). Status Lengkap / Belum.',
              '— (sisi kredit tidak dipakai)',
            ],
          ],
        },
        {
          type: 'ul',
          items: [
            'Simpan — hanya menyimpan mapping tab Kas untuk user yang dipilih.',
            'Teks bantuan: Simpan hanya mapping tab ini. Pindah tab tanpa simpan akan membuang perubahan yang belum disimpan.',
          ],
        },
        {
          type: 'note',
          text: 'needs-review: aturan unik/sibling Kas Teller antar user diterapkan saat transaksi (picker), bukan di UI assign Master Transaksi; tidak diuraikan di layar tab Kas.',
        },
      ],
    },
    {
      id: 'tab-non-tunai',
      title: 'Tab Non Tunai',
      blocks: [
        {
          type: 'p',
          text: 'Tiga induk L2–L4 global (Tabungan, Giro, Deposito) untuk semua user. Leaf bank di transaksi Non Tunai = gabungan turunan L5 dari ketiga induk.',
        },
        {
          type: 'p',
          text: 'Alert “Pemakaian sisi jurnal (otomatis)”:',
        },
        {
          type: 'ul',
          items: [
            'Setoran — Debet bank, Kredit Titipan Nasabah',
            'Penarikan — Debet Titipan Nasabah, Kredit bank',
            'Pendapatan — Debet bank, Kredit penempatan (dipilih di Transaksi)',
            'Biaya — Debet sumber (dipilih di Transaksi), Kredit bank',
          ],
        },
        {
          type: 'ul',
          items: [
            'Alert hijau jika ketiga induk lengkap.',
            'Alert kuning jika belum — transaksi Non Tunai ditolak: COA Belum diatur.',
            'Alert info: Tabungan, Giro, dan Deposito tidak boleh overlap (bukan induk/turunan satu sama lain, dan pohon leaf-nya tidak boleh beririsan).',
          ],
        },
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'COA Tabungan (induk L2–L4)',
              'Select induk searchable. Extra: simpan parsial diizinkan; Non Tunai baru lengkap setelah ketiga induk terisi.',
            ],
            ['COA Giro (induk L2–L4)', 'Select induk searchable.'],
            [
              'COA Deposito (induk L2–L4)',
              'Select induk searchable. Extra: anak leaf (turunan L5) dipilih saat transaksi Non Tunai — tanpa label jenis.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Tombol Simpan menyimpan ketiga induk (boleh masih kosong sebagian).',
        },
      ],
    },
  ],
}
