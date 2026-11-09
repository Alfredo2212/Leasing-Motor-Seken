import type { HelpGuide } from '../types'

/** Guide #17 — Transaksi Pendapatan (`/transaksi/pendapatan`). */
export const TRANSAKSI_PENDAPATAN_GUIDE: HelpGuide = {
  id: 'transaksi-pendapatan',
  order: 17,
  title: 'Transaksi Pendapatan',
  route: '/transaksi/pendapatan',
  menuCode: 'TRANSAKSI_PENDAPATAN',
  summary:
    'Catat pendapatan: sumber Titipan / Tunai / Non Tunai, lalu kredit ke COA penempatan yang dipilih.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/pendapatan. Dibutuhkan menu TRANSAKSI_PENDAPATAN (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Fungsi menu: mencatat jurnal pendapatan. Sisi Debet = sumber dana (titipan nasabah, Kas Teller, atau leaf bank). Sisi Kredit = COA penempatan yang Anda pilih (akun pendapatan / leaf lain yang diizinkan). Bukan menambah titipan seperti Setoran; saluran Titipan justru mengurangi saldo titipan nasabah.',
        },
        {
          type: 'p',
          text: 'Teks sekunder: Sumber dana (norek / bank / kosong=tunai) + penempatan dana (COA leaf). Limit Pendapatan Anda ditampilkan (atau “kosong (semua wajib otor)”).',
        },
        {
          type: 'ul',
          items: [
            'Form terbagi dua blok divider: Sumber dana dan Penempatan dana.',
            'Limit: limitPendapatan. Null = semua wajib otor.',
            'Kandidat otor: OTOR_TRANSAKSI + PENDAPATAN.',
            'Histori selalu tampil: filter per rekening jika ada lookup; jika tidak, histori hari ini.',
          ],
        },
      ],
    },
    {
      id: 'channel-sumber',
      title: 'Cara channel sumber ditentukan',
      blocks: [
        {
          type: 'p',
          text: 'Tidak ada dropdown channel. Channel dihitung dari pasangan norek XOR bank (saling eksklusif):',
        },
        {
          type: 'table',
          headers: ['Norek (lookup)', 'COA bank', 'Channel', 'Label alert (jika saldo OK)'],
          rows: [
            [
              'Terisi (hasil lookup)',
              'Harus kosong (di-clear otomatis)',
              'TITIPAN',
              'Pendapatan via Titipan Nasabah',
            ],
            [
              'Kosong',
              'Terisi',
              'NON_TUNAI',
              'Pendapatan Non Tunai',
            ],
            [
              'Kosong',
              'Kosong',
              'TUNAI',
              'Pendapatan Tunai',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Jika norek dan bank terisi bersamaan, FE/server menolak: Sumber dana tidak boleh mengisi norek dan bank sekaligus. UI mencegah ini: pilih norek → bank di-clear & disable; pilih bank → norek/lookup dihapus & norek disable.',
        },
        {
          type: 'table',
          headers: ['Channel', 'Debet (sumber)', 'Gate Master yang wajib'],
          rows: [
            [
              'TITIPAN',
              'COA Titipan Nasabah global; saldo titipan rekening turun',
              'Titipan Nasabah di Master Transaksi',
            ],
            [
              'TUNAI',
              'Kas Teller user login',
              'Kas Teller user di tab Kas',
            ],
            [
              'NON_TUNAI',
              'Leaf bank di bawah induk Non Tunai',
              'Ketiga induk Non Tunai lengkap + leaf valid',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Kredit selalu ke COA penempatan terpilih (bukan otomatis ke akun tetap).',
        },
      ],
    },
    {
      id: 'strip-saldo',
      title: 'Strip saldo dinamis',
      blocks: [
        {
          type: 'table',
          headers: ['Channel', 'Strip', 'Tone merah bila'],
          rows: [
            [
              'TITIPAN',
              'Saldo Titipan (dari lookup)',
              'Nominal > saldo titipan',
            ],
            [
              'NON_TUNAI',
              'Nama COA bank + saldo',
              'wouldGoNegative setelah Debet nominal (saldo giro tidak cukup menurut nature COA)',
            ],
            [
              'TUNAI',
              'Saldo Kas Teller / Tidak ada Kas Teller',
              'Tidak ada Kas Teller',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Untuk Tunai, FE memblok jika Kas Teller belum ada; tidak selalu membandingkan nominal vs saldo kas di strip (cek negatif sumber dilakukan server saat post). Non Tunai memakai wouldGoNegative di FE.',
        },
      ],
    },
    {
      id: 'form-sumber-norek',
      title: 'Sumber — Nomor rekening (opsional)',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            [
              'Label',
              'Nomor rekening (opsional — debet titipan)',
            ],
            [
              'Extra',
              'Terisi = via Titipan. Kosongkan jika Tunai atau Non Tunai.',
            ],
            [
              'Kontrol',
              'Search activeOnly. Disabled jika COA bank sudah terisi.',
            ],
            [
              'Lookup kosong',
              'Peringatan: Nomor rekening kredit wajib diisi untuk sumber titipan',
            ],
            [
              'Setelah lookup sukses',
              'Set norek resmi; clear COA bank & COA penempatan; muat histori rekening ini.',
            ],
            [
              'Tombol Hapus',
              'Link Hapus di bawah field (jika ada lookup): clear titipan, clear penempatan, histori kembali ke “hari ini”.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Alert lookup (tanpa baris tanggal sistem di UI pendapatan): Nasabah, Kontrak [status], Saldo titipan. Rekening harus ACTIVE; lunas ditolak (Kredit sudah lunas).',
        },
      ],
    },
    {
      id: 'form-sumber-bank',
      title: 'Sumber — COA bank (opsional)',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'COA bank (opsional — Non Tunai)'],
            [
              'Extra normal',
              'Terisi = Non Tunai. Tidak bisa digabung dengan norek. Kosong + tanpa norek = Tunai.',
            ],
            [
              'Extra warning',
              'COA Belum diatur jika opsi kosong / gagal load; select disabled.',
            ],
            [
              'Placeholder',
              'Kosongkan kecuali Non Tunai',
            ],
            [
              'Disable',
              'Jika sudah ada lookup titipan, atau opsi bank kosong.',
            ],
            [
              'onChange terisi',
              'Hapus lookup & norek, set bank, clear penempatan, histori → hari ini.',
            ],
            [
              'onChange clear',
              'Kosongkan bank & penempatan (channel jadi Tunai jika norek juga kosong).',
            ],
          ],
        },
      ],
    },
    {
      id: 'alert-channel',
      title: 'Alert channel / gate di bawah sumber',
      blocks: [
        {
          type: 'p',
          text: 'Alert menampilkan channelLabel, atau pesan error jika gate saldo:',
        },
        {
          type: 'table',
          headers: ['Prioritas pesan', 'Teks'],
          rows: [
            ['1 — Tunai tanpa Kas Teller', 'Tidak ada Kas Teller'],
            ['2 — Titipan kurang', 'Saldo titipan tidak mencukupi'],
            ['3 — Giro/bank kurang', 'Saldo giro tidak mencukupi'],
            ['4 — OK Titipan', 'Pendapatan via Titipan Nasabah'],
            ['5 — OK Non Tunai', 'Pendapatan Non Tunai'],
            ['6 — OK Tunai', 'Pendapatan Tunai'],
          ],
        },
        {
          type: 'p',
          text: 'Type alert: error jika insufficient; success jika TUNAI OK; info untuk Titipan/Non Tunai OK. Tombol Catat pendapatan disabled saat insufficient.',
        },
      ],
    },
    {
      id: 'form-penempatan',
      title: 'Penempatan dana — COA penempatan',
      blocks: [
        {
          type: 'p',
          text: 'Divider: Penempatan dana. Ini sisi Kredit jurnal.',
        },
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'COA penempatan (kredit)'],
            ['Wajib', 'Ya — COA penempatan dana wajib dipilih'],
            [
              'Extra UI',
              'Leaf bebas kecuali Titipan, COA sumber, Kas Kasanah, Kas Teller milik teller lain, dan pohon Penarikan Non Tunai.',
            ],
            [
              'Kontrol',
              'Select searchable. Placeholder: Pilih COA leaf / Memuat…. Disabled jika daftar kosong. Opsi di-reload saat channel/sumber berubah.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Server menolak penempatan terlarang dengan: COA penempatan tidak boleh Titipan Nasabah, COA sumber, Kas Kasanah, Kas Teller milik teller lain, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu. Kas Teller milik teller lain juga bisa muncul sebagai: COA Kas Teller milik teller lain tidak dapat dipilih.',
        },
        {
          type: 'note',
          text: 'needs-review: teks extra UI menyebut “pohon Penarikan Non Tunai”; filter backend memakai isUnderAnyNonTunaiParent (seluruh pohon tiga induk Non Tunai) plus exclude Laba/Rugi — sedikit lebih luas dari kalimat extra.',
        },
      ],
    },
    {
      id: 'form-nominal-ket',
      title: 'Field Nominal & Keterangan',
      blocks: [
        {
          type: 'table',
          headers: ['Field', 'Keterangan'],
          rows: [
            [
              'Nominal',
              'Wajib, min 0,01 step 1000. Untuk Titipan harus ≤ saldo titipan. Server: Nominal harus lebih dari 0.',
            ],
            [
              'Keterangan',
              'Wajib, TextArea 2 baris maks 1000.',
            ],
          ],
        },
      ],
    },
    {
      id: 'submit',
      title: 'Tombol Catat pendapatan & alur',
      blocks: [
        {
          type: 'p',
          text: 'Tombol: Catat pendapatan (disabled jika insufficient). Urutan cek:',
        },
        {
          type: 'ol',
          items: [
            'Validasi form (termasuk COA penempatan).',
            'Channel Titipan wajib sudah lookup — Lookup rekening dulu untuk sumber titipan.',
            'Cek saldo titipan / Kas Teller / giro sesuai channel.',
            'Overlimit → modal otor; else create.',
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan tipikal'],
          rows: [
            ['POSTED dalam limit', 'Pendapatan berhasil dicatat.'],
            [
              'POSTED otor meja',
              'Otorisasi langsung berhasil (Setuju). Pendapatan POSTED.',
            ],
            [
              'MENUNGGU remote',
              'Permintaan otorisasi pendapatan berhasil dikirim.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah POSTED: refresh lookup (jika Titipan) atau histori hari ini; kosongkan nominal, keterangan, penempatan; reload opsi penempatan & saldo. Fallback: Gagal pendapatan.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Pendapatan overlimit',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Window otor — Pendapatan overlimit. Ringkasan: Nominal · label channel (Pendapatan via Titipan Nasabah / Pendapatan Non Tunai / Pendapatan Tunai).',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Placeholder: User ber-hak otorisasi transaksi + limit pendapatan ≥ nominal. Validasi: Pilih assignee.',
            ],
            ['Minta Otorisasi', 'REMOTE → MENUNGGU'],
            ['Password login assignee', 'Untuk MEJA'],
            ['Setuju', 'MEJA + password → POSTED'],
          ],
        },
      ],
    },
    {
      id: 'histori',
      title: 'Histori pendapatan',
      blocks: [
        {
          type: 'p',
          text: 'Judul dinamis: Histori pendapatan (rekening ini) jika ada lookup; else Histori pendapatan hari ini. Pagination 8. Selalu ditampilkan (bukan hanya setelah lookup).',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Isi'],
          rows: [
            ['Tanggal', 'tanggalTransaksi'],
            [
              'Sumber',
              'Titipan / Non Tunai / Tunai (dari channel)',
            ],
            ['Norek', 'Nomor rekening atau -'],
            ['Nominal', 'Rupiah'],
            ['Status', 'Status baris'],
            ['Keterangan', 'Teks'],
          ],
        },
      ],
    },
    {
      id: 'pesan-error',
      title: 'Pesan error / gate',
      blocks: [
        {
          type: 'table',
          headers: ['Pesan', 'Kapan'],
          rows: [
            [
              'Lookup rekening dulu untuk sumber titipan',
              'Channel Titipan tanpa lookup',
            ],
            [
              'Nomor rekening kredit wajib diisi untuk sumber titipan',
              'Lookup tanpa norek',
            ],
            [
              'Sumber dana tidak boleh mengisi norek dan bank sekaligus.',
              'Norek + bank bersama',
            ],
            ['Tidak ada Kas Teller', 'Tunai tanpa mapping'],
            [
              'Saldo titipan tidak mencukupi. Saldo: …, nominal: ….',
              'Titipan kurang (submit)',
            ],
            ['Saldo titipan tidak mencukupi', 'Alert strip Titipan'],
            ['Saldo giro tidak mencukupi', 'Non Tunai saldo sumber kurang'],
            ['COA penempatan dana wajib dipilih', 'Penempatan kosong'],
            [
              'COA penempatan tidak boleh Titipan Nasabah, COA sumber, Kas Kasanah, Kas Teller milik teller lain, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu.',
              'Penempatan terlarang (server)',
            ],
            ['COA Belum diatur', 'Mapping / opsi bank belum siap'],
            ['Kredit sudah lunas', 'Norek lunas'],
            ['Nominal harus lebih dari 0.', 'Nominal invalid'],
            ['Tidak ada tukang otor dengan limit mencukupi.', 'Kandidat kosong'],
            ['Gagal pendapatan / Gagal memuat penempatan', 'Fallback UI'],
          ],
        },
      ],
    },
  ],
}
