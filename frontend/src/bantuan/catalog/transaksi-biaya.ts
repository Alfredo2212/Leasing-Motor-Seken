import type { HelpGuide } from '../types'

/** Guide #18 — Transaksi Biaya (`/transaksi/biaya`). */
export const TRANSAKSI_BIAYA_GUIDE: HelpGuide = {
  id: 'transaksi-biaya',
  order: 18,
  title: 'Transaksi Biaya',
  route: '/transaksi/biaya',
  menuCode: 'TRANSAKSI_BIAYA',
  summary:
    'Catat biaya: debit dari COA sumber yang dipilih, kredit ke penempatan Titipan / Tunai / Non Tunai.',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route: /transaksi/biaya. Dibutuhkan menu TRANSAKSI_BIAYA (atau akun SA).',
        },
        {
          type: 'p',
          text: 'Fungsi menu: mencatat jurnal biaya operasional/teller. Sisi Debet = COA sumber yang Anda pilih (akun biaya / leaf lain yang diizinkan). Sisi Kredit = penempatan dana (titipan nasabah, Kas Teller, atau leaf bank). Arahnya kebalikan Transaksi Pendapatan: di Pendapatan channel ada di Debet (sumber); di Biaya channel ada di Kredit (penempatan).',
        },
        {
          type: 'p',
          text: 'Teks sekunder halaman: Penempatan dana (norek / bank / kosong=tunai) + sumber dana (COA leaf). Limit Biaya Anda ditampilkan (atau “kosong (semua wajib otor)”).',
        },
        {
          type: 'ul',
          items: [
            'Form terbagi dua divider: Penempatan dana dulu, lalu Sumber dana.',
            'Limit: limitBiaya. Null = semua wajib otor.',
            'Kandidat otor: OTOR_TRANSAKSI + BIAYA.',
            'Histori selalu tampil: filter per rekening jika ada lookup Titipan; jika tidak, histori hari ini.',
          ],
        },
      ],
    },
    {
      id: 'channel-penempatan',
      title: 'Cara channel penempatan ditentukan',
      blocks: [
        {
          type: 'p',
          text: 'Tidak ada dropdown channel. Channel dihitung dari pasangan norek XOR bank (saling eksklusif) — sama pola Pendapatan, tetapi channel ini jadi sisi Kredit jurnal:',
        },
        {
          type: 'table',
          headers: ['Norek (lookup)', 'COA bank', 'Channel', 'Label alert (jika saldo OK)'],
          rows: [
            [
              'Terisi (hasil lookup)',
              'Harus kosong (di-clear otomatis)',
              'TITIPAN',
              'Biaya via Titipan Nasabah',
            ],
            ['Kosong', 'Terisi', 'NON_TUNAI', 'Biaya Non Tunai'],
            ['Kosong', 'Kosong', 'TUNAI', 'Biaya Tunai'],
          ],
        },
        {
          type: 'p',
          text: 'Jika norek dan bank terisi bersamaan, FE/server menolak: Penempatan dana tidak boleh mengisi norek dan bank sekaligus. UI mencegah ini: pilih norek → bank di-clear & disable; pilih bank → norek/lookup dihapus & norek disable.',
        },
        {
          type: 'table',
          headers: ['Channel', 'Kredit (penempatan)', 'Gate Master yang wajib'],
          rows: [
            [
              'TITIPAN',
              'COA Titipan Nasabah global; saldo titipan rekening turun',
              'Titipan Nasabah di Master Transaksi',
            ],
            ['TUNAI', 'Kas Teller user login', 'Kas Teller user di tab Kas'],
            [
              'NON_TUNAI',
              'Leaf bank di bawah induk Non Tunai',
              'Ketiga induk Non Tunai lengkap + leaf valid',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Debet selalu ke COA sumber terpilih (bukan otomatis ke akun tetap). Posting server: Dr = sumber, Cr = channel.',
        },
      ],
    },
    {
      id: 'strip-saldo',
      title: 'Strip saldo dinamis',
      blocks: [
        {
          type: 'table',
          headers: ['Channel / kondisi', 'Strip', 'Tone merah bila'],
          rows: [
            ['TITIPAN', 'Saldo Titipan (dari lookup)', 'Nominal > saldo titipan'],
            [
              'NON_TUNAI',
              'Nama COA bank + saldo',
              'Nominal > saldo giro (perbandingan langsung di FE)',
            ],
            [
              'TUNAI',
              'Saldo Kas Teller / Tidak ada Kas Teller',
              'Tidak ada Kas Teller, atau nominal > saldo Kas Teller',
            ],
            [
              'COA sumber dipilih',
              'Nama COA sumber + saldo (strip kedua)',
              'wouldGoNegative setelah Debet nominal pada sumber',
            ],
          ],
        },
        {
          type: 'note',
          text: 'Berbeda dari Pendapatan: Biaya memblok Tunai juga saat nominal > saldo Kas Teller (bukan hanya saat mapping kosong). Gate sumber memakai wouldGoNegative di FE.',
        },
      ],
    },
    {
      id: 'form-penempatan-norek',
      title: 'Penempatan — Nomor rekening (opsional)',
      blocks: [
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'Nomor rekening (opsional — kredit titipan)'],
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
              'Peringatan: Nomor rekening kredit wajib diisi untuk penempatan titipan',
            ],
            [
              'Setelah lookup sukses',
              'Set norek resmi; clear COA bank & COA sumber; muat histori rekening ini.',
            ],
            [
              'Tombol Hapus',
              'Link Hapus di bawah field (jika ada lookup): clear titipan, clear sumber, histori kembali ke “hari ini”.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Alert lookup: Nasabah, Kontrak [status], Saldo titipan. Rekening harus ACTIVE; lunas ditolak (Kredit sudah lunas).',
        },
      ],
    },
    {
      id: 'form-penempatan-bank',
      title: 'Penempatan — COA bank (opsional)',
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
            ['Placeholder', 'Kosongkan kecuali Non Tunai'],
            [
              'Disable',
              'Jika sudah ada lookup titipan, atau opsi bank kosong.',
            ],
            [
              'onChange terisi',
              'Hapus lookup & norek, set bank, clear sumber, histori → hari ini.',
            ],
            [
              'onChange clear',
              'Kosongkan bank & sumber (channel jadi Tunai jika norek juga kosong).',
            ],
          ],
        },
      ],
    },
    {
      id: 'alert-channel',
      title: 'Alert channel / gate di bawah penempatan',
      blocks: [
        {
          type: 'p',
          text: 'Alert menampilkan channelLabel, atau pesan error jika gate saldo (prioritas dari atas):',
        },
        {
          type: 'table',
          headers: ['Prioritas pesan', 'Teks'],
          rows: [
            ['1 — Tunai tanpa Kas Teller', 'Tidak ada Kas Teller'],
            ['2 — Tunai saldo kurang', 'Saldo kas teller anda tidak mencukupi'],
            ['3 — Giro/bank kurang', 'Saldo giro tidak mencukupi'],
            ['4 — Titipan kurang', 'Saldo titipan tidak mencukupi'],
            ['5 — Sumber kurang', 'Saldo {nama COA sumber} tidak mencukupi'],
            ['6 — OK Titipan', 'Biaya via Titipan Nasabah'],
            ['7 — OK Non Tunai', 'Biaya Non Tunai'],
            ['8 — OK Tunai', 'Biaya Tunai'],
          ],
        },
        {
          type: 'p',
          text: 'Type alert: error jika insufficient; success jika TUNAI OK; info untuk Titipan/Non Tunai OK. Tombol Catat biaya disabled saat insufficient.',
        },
      ],
    },
    {
      id: 'form-sumber',
      title: 'Sumber dana — COA sumber',
      blocks: [
        {
          type: 'p',
          text: 'Divider: Sumber dana. Ini sisi Debet jurnal.',
        },
        {
          type: 'table',
          headers: ['Aspek', 'Keterangan'],
          rows: [
            ['Label', 'COA sumber (debet)'],
            ['Wajib', 'Ya — COA sumber dana wajib dipilih'],
            [
              'Extra UI',
              'Leaf bebas kecuali Titipan, COA penempatan, Kas Kasanah, Kas Teller milik teller lain, dan pohon Setoran Non Tunai.',
            ],
            [
              'Kontrol',
              'Select searchable. Placeholder: Pilih COA leaf / Memuat…. Disabled jika daftar kosong. Opsi di-reload saat channel/penempatan berubah.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Server menolak sumber terlarang dengan: COA sumber tidak boleh Titipan Nasabah, COA penempatan, Kas Kasanah, Kas Teller milik teller lain, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu. Kas Teller milik teller lain juga bisa muncul sebagai: COA Kas Teller milik teller lain tidak dapat dipilih.',
        },
        {
          type: 'note',
          text: 'needs-review: teks extra UI menyebut “pohon Setoran Non Tunai”; filter backend memakai isUnderAnyNonTunaiParent (seluruh pohon tiga induk Non Tunai) plus exclude Laba/Rugi — sedikit lebih luas dari kalimat extra.',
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
            ['Keterangan', 'Wajib, TextArea 2 baris maks 1000.'],
          ],
        },
      ],
    },
    {
      id: 'submit',
      title: 'Tombol Catat biaya & alur',
      blocks: [
        {
          type: 'p',
          text: 'Tombol: Catat biaya (disabled jika insufficient). Urutan cek:',
        },
        {
          type: 'ol',
          items: [
            'Validasi form (termasuk COA sumber).',
            'Channel Titipan wajib sudah lookup — Lookup rekening dulu untuk penempatan titipan.',
            'Cek saldo titipan / Kas Teller / giro / COA sumber sesuai channel.',
            'Overlimit → modal otor; else create.',
          ],
        },
        {
          type: 'table',
          headers: ['Hasil', 'Pesan tipikal'],
          rows: [
            ['POSTED dalam limit', 'Biaya berhasil dicatat.'],
            [
              'POSTED otor meja',
              'Otorisasi langsung berhasil (Setuju). Biaya POSTED.',
            ],
            [
              'MENUNGGU remote',
              'Permintaan otorisasi biaya berhasil dikirim.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setelah POSTED: refresh lookup (jika Titipan) atau histori hari ini; kosongkan nominal, keterangan, sumber; reload opsi sumber & saldo. Fallback: Gagal biaya.',
        },
      ],
    },
    {
      id: 'otorisasi',
      title: 'Window otor — Biaya overlimit',
      blocks: [
        {
          type: 'p',
          text: 'Judul: Window otor — Biaya overlimit. Ringkasan: Nominal · label channel (Biaya via Titipan Nasabah / Biaya Non Tunai / Biaya Tunai).',
        },
        {
          type: 'table',
          headers: ['Kontrol', 'Keterangan'],
          rows: [
            [
              'Tukang otor',
              'Wajib. Placeholder: User ber-hak otorisasi transaksi + limit biaya ≥ nominal. Validasi: Pilih assignee.',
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
      title: 'Histori biaya',
      blocks: [
        {
          type: 'p',
          text: 'Judul dinamis: Histori biaya (rekening ini) jika ada lookup; else Histori biaya hari ini. Pagination 8. Selalu ditampilkan.',
        },
        {
          type: 'table',
          headers: ['Kolom', 'Isi'],
          rows: [
            ['Tanggal', 'tanggalTransaksi'],
            [
              'Penempatan',
              'Titipan / Non Tunai / Tunai (dari channel) — kolom ini channel Kredit, bukan COA sumber',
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
              'Lookup rekening dulu untuk penempatan titipan',
              'Channel Titipan tanpa lookup',
            ],
            [
              'Nomor rekening kredit wajib diisi untuk penempatan titipan',
              'Lookup tanpa norek',
            ],
            [
              'Penempatan dana tidak boleh mengisi norek dan bank sekaligus.',
              'Norek + bank bersama',
            ],
            ['Tidak ada Kas Teller', 'Tunai tanpa mapping'],
            [
              'Saldo kas teller anda tidak mencukupi',
              'Tunai nominal > saldo (alert/submit FE)',
            ],
            [
              'Saldo titipan tidak mencukupi. Saldo: …, nominal: ….',
              'Titipan kurang (submit)',
            ],
            ['Saldo titipan tidak mencukupi', 'Alert strip Titipan'],
            ['Saldo giro tidak mencukupi', 'Non Tunai saldo bank kurang'],
            [
              'Saldo {nama} tidak mencukupi',
              'COA sumber wouldGoNegative',
            ],
            ['COA sumber dana wajib dipilih', 'Sumber kosong'],
            [
              'COA sumber tidak boleh Titipan Nasabah, COA penempatan, Kas Kasanah, Kas Teller milik teller lain, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu.',
              'Sumber terlarang (server)',
            ],
            ['COA Belum diatur', 'Mapping / opsi bank belum siap'],
            ['Kredit sudah lunas', 'Norek lunas'],
            ['Nominal harus lebih dari 0.', 'Nominal invalid'],
            ['Tidak ada tukang otor dengan limit mencukupi.', 'Kandidat kosong'],
            ['Gagal biaya / Gagal memuat sumber', 'Fallback UI'],
          ],
        },
      ],
    },
  ],
}
