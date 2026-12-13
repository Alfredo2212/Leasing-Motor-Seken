import type { HelpGuide } from '../types'

/** Guide #29 — Otorisasi Pending (list + detail). */
export const OTORISASI_PENDING_GUIDE: HelpGuide = {
  id: 'otorisasi-pending',
  order: 29,
  title: 'Otorisasi Pending',
  route: '/otorisasi/pending',
  menuCode: 'OTORISASI_PENDING',
  summary:
    'Antrian MENUNGGU untuk pengaju atau assignee: filter, buka detail, lalu Setuju / Tolak / Revisi (assignee) atau Cabut (pengaju atau SA).',
  sections: [
    {
      id: 'ringkasan',
      title: 'Ringkasan',
      blocks: [
        {
          type: 'p',
          text: 'Route daftar: /otorisasi/pending. Detail: /otorisasi/pending/{id}. Keduanya memakai menu OTORISASI_PENDING (atau akun SA). /proses/otorisasi dan /stub/otorisasi dialihkan ke daftar.',
        },
        {
          type: 'p',
          text: 'Judul daftar: Otorisasi Pending. Teks: Antrian menunggu otorisasi. Default filter: diajukan hari ini (jam server). Sesuaikan rentang tanggal bila perlu.',
        },
        {
          type: 'ul',
          items: [
            'Isi daftar: request status MENUNGGU di mana user login adalah pengaju atau assignee. Akun SA tidak otomatis melihat antrian orang lain di daftar ini.',
            'Detail boleh dibuka oleh pengaju, assignee, atau SA. Selain itu: Anda tidak berhak melihat request ini.',
            'Setuju / Tolak / Revisi hanya assignee yang ditunjuk, plus password login assignee. Cabut hanya pengaju atau SA, tanpa password.',
            'Setelah putusan atau cabut, layar kembali ke daftar. Request itu tidak lagi MENUNGGU sehingga hilang dari antrian (selama filter tanggal masih mencakup hari diajukan, ia tetap tidak muncul karena statusnya berubah).',
          ],
        },
      ],
    },
    {
      id: 'filter',
      title: 'Filter daftar',
      blocks: [
        {
          type: 'p',
          text: 'Saat jam server siap, filter terisi hari ini (kalender Asia/Jakarta dari jam server) dan daftar langsung dimuat. Tanggal yang dikirim adalah tanggal diajukan (createdAt), bukan tanggal putusan. Daftar pending tidak punya filter Status.',
        },
        {
          type: 'table',
          headers: ['Field', 'Arti'],
          rows: [
            [
              'Tanggal diajukan',
              'Rentang wajib, format DD/MM/YYYY, tidak bisa dikosongkan. Pesan: Rentang tanggal wajib diisi. Jika Terapkan tanpa rentang, diisi ulang hari ini.',
            ],
            [
              'Jenis',
              'Placeholder Semua jenis. DROPPING_KREDIT = Dropping Kredit. OTOR_TRANSAKSI = Otorisasi Transaksi. OTOR_REVERSAL = Otorisasi Reversal. OTOR_PELUNASAN_DIPERCEPAT = Pelunasan Dipercepat. PENGKINIAN_DATA = Pengkinian Data. OTOR_PERSEDIAAN = Otorisasi Persediaan.',
            ],
            ['Jalur', 'Placeholder Semua jalur. REMOTE = Remote. MEJA = Meja. Jalur tidak tampil sebagai kolom tabel.'],
            [
              'Cari',
              'Placeholder: No. ref, nama, ID, keterangan…. Cocok ke no. referensi, nama pengaju, nama assignee, keterangan, teks snapshot, atau id request.',
            ],
            ['Terapkan', 'Memuat ulang dengan filter.'],
            ['Hari ini', 'Rentang hari ini, jenis/jalur/cari dikosongkan, lalu muat.'],
            ['Muat ulang', 'Ulangi query terakhir. Nonaktif sebelum query pertama selesai.'],
          ],
        },
        {
          type: 'p',
          text: 'Gagal muat: Gagal memuat pending, atau pesan server. Pagination 20.',
        },
      ],
    },
    {
      id: 'kolom',
      title: 'Kolom daftar',
      blocks: [
        {
          type: 'table',
          headers: ['Kolom', 'Arti'],
          rows: [
            ['ID', 'Id request.'],
            [
              'Jenis',
              'Label Indonesia (tabel filter). OTOR_TELLER juga tampil Otorisasi Transaksi. Kode tak dikenal tampil mentah.',
            ],
            ['Status', 'Tag processing berisi teks status mentah. Di antrian ini MENUNGGU.'],
            ['No. Ref', 'noReferensiInternal, atau -.'],
            ['Plafon', 'Rp format id-ID, atau - jika kosong. Untuk jenis non-kredit bisa berisi nominal yang disimpan di field yang sama.'],
            ['Pengaju', 'Nama pengaju, atau -.'],
            ['Assignee', 'Nama tukang otor yang ditunjuk, atau -.'],
            ['Diajukan', 'createdAt, format tanggal-waktu id-ID.'],
            ['Aksi', 'Detail — ke /otorisasi/pending/{id}.'],
          ],
        },
      ],
    },
    {
      id: 'detail-kepala',
      title: 'Detail — kepala dan peran',
      blocks: [
        {
          type: 'p',
          text: 'Remah: Otorisasi / Otorisasi Pending / Detail Otorisasi. Id bukan angka: ID otorisasi tidak valid, lalu kembali ke daftar. Gagal muat: Gagal memuat detail (atau pesan server), lalu kembali. Saat memuat: Memuat detail otorisasi…. Request hilang: Request otorisasi tidak ditemukan.',
        },
        {
          type: 'p',
          text: 'Judul: Detail Otorisasi. No. Request: #{id}. Tag status mentah. Paragraf: Permintaan {label jenis} untuk debitur {nama} · plafon {Rp} (potongan nama/plafon hanya jika ada). Diajukan oleh {pengaju atau -} pada {waktu}.',
        },
        {
          type: 'table',
          headers: ['Peran Anda', 'Syarat', 'Aksi'],
          rows: [
            ['Pengaju & Assignee', 'Viewer keduanya, status MENUNGGU', 'Form putusan dan Cabut Permintaan.'],
            ['Tukang otor (assignee)', 'canPutus: MENUNGGU dan assignee = user login', 'Setuju, Tolak, Revisi. Bukan Cabut, kecuali ia juga pengaju atau SA.'],
            [
              'Pengaju (read-only)',
              'Pengaju, bukan assignee, status MENUNGGU',
              'Teks pengaju di bawah, plus Cabut Permintaan.',
            ],
            [
              'Pemirsa',
              'Bukan pengaju dan bukan assignee',
              'Label peran tetap Pemirsa. Jika user adalah SA dan status masih MENUNGGU, canCabut tetap true sehingga tombol Cabut dan teks “Anda adalah pengaju…” ikut tampil. Bukan SA: tidak ada form.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Panel samping juga menampilkan Ditugaskan ke {nama assignee atau -}. Jika tidak ada putusan dan tidak ada cabut: Tidak ada aksi tersedia untuk peran Anda pada request ini. Jika status bukan MENUNGGU, kalimat itu ditambah (sudah diputus). Tombol Kembali ke Pending selalu ada.',
        },
      ],
    },
    {
      id: 'info',
      title: 'Info Transaksi',
      blocks: [
        {
          type: 'p',
          text: 'Panel lipat terbuka awal, kecuali pengkinian nasabah/agunan (lihat section berikut). Petunjuk: Data baca saja. Putusan tidak mengubah input transaksi di sini.',
        },
        {
          type: 'p',
          text: 'Selalu ada bila datanya terisi: Jenis, Status request, Jalur (REMOTE/MEJA atau -), Pengaju, Assignee, Diajukan, Diputus (hanya jika sudah ada waktu putusan), No. Referensi, Debitur / Nasabah.',
        },
        {
          type: 'p',
          text: 'Dropping Kredit menambah, jika ada: Plafon, Tenor ({n} bulan), Bunga flat ({n}% p.a.), Status kredit, ID Kredit. Tombol Lihat Preview Jadwal hanya untuk jenis DROPPING_KREDIT yang punya id kredit. Modal itu mode estimasi (watermark PREVIEW), bukan jadwal resmi menu Jadwal Angsuran.',
        },
        {
          type: 'p',
          text: 'Jenis lain, dari snapshot jika ada: Nominal, atau Total, atau Plafon / nominal; No. Rekening Kredit; No. Kontrak; Metode; Jenis limit; Jenis inventaris atau Jenis transaksi; Alasan; Status kredit. Keterangan otor terakhir tampil jika kredit menyimpannya.',
        },
      ],
    },
    {
      id: 'pengkinian',
      title: 'Pengkinian Data',
      blocks: [
        {
          type: 'p',
          text: 'Jika jenis PENGKINIAN_DATA dan subjek snapshot NASABAH atau AGUNAN, panel Info Transaksi dan jurnal diganti satu panel Perubahan Data yang terbuka awal.',
        },
        {
          type: 'p',
          text: 'Petunjuk: Pengkinian data tidak memposting jurnal. Data hidup berubah hanya setelah Setuju. Lalu CIF, dan Nama (nasabah) atau Agunan (subjek AGUNAN).',
        },
        {
          type: 'table',
          headers: ['Bagian', 'Arti'],
          rows: [
            ['Tabel Field / Sebelum / Sesudah', 'Satu baris per perubahan. Kosong: Tidak ada perubahan field.'],
            [
              'Nilai berawalan id|nama',
              'Yang tampil nama setelah tanda |. Id numerik disembunyikan.',
            ],
            [
              'Tabel berkas',
              'Hanya aksi GANTI (Diganti) dan HAPUS (Dihapus). Slot nasabah = Foto nasabah, ktp = Foto KTP, npwp = Foto NPWP. Slot baru{n} = Foto baru {n}. Slot hapus{n} = Foto #{n}. Jika ada nama file, nama file yang tampil.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Subjek pengkinian selain NASABAH, AGUNAN, dan PERSEDIAAN tetap memakai Info Transaksi + Ringkasan Snapshot, tanpa panel jurnal. OTOR_PERSEDIAAN tambah/jual stok (PERSEDIAAN_MUTASI) dan convert (PERSEDIAAN_CONVERT) menambah panel Preview Jurnal: pasangan Dr/Cr dry-run, belum memotong saldo. Pengkinian harga yang berubah menampilkan pasangan yang sama. Tanpa perubahan harga: Pengkinian Persediaan tanpa perubahan harga — tidak ada jurnal Δ.',
        },
      ],
    },
    {
      id: 'jurnal',
      title: 'Preview Jurnal',
      blocks: [
        {
          type: 'p',
          text: 'Untuk request MENUNGGU yang bukan panel pengkinian, judul panel: Preview Jurnal (dry-run, belum memotong saldo). Status lain memakai judul Jurnal. User = username pengaju pada preview; kosong tampil SISTEM. Otor = username assignee; jika user SISTEM maka Otor = -.',
        },
        {
          type: 'table',
          headers: ['Kondisi', 'Teks'],
          rows: [
            ['Blok jurnal tidak ada', 'Tidak ada jurnal ter-post untuk request ini.'],
            ['Preview gagal tanpa pesan', 'Preview jurnal tidak dapat dibuat. (alert error)'],
            ['Bukan preview, tidak tersedia', 'Tidak ada jurnal ter-post untuk request ini. (atau pesan server)'],
            ['Ada blok tetapi nol baris, preview', 'Preview jurnal kosong (tidak ada baris).'],
            ['Ada blok tetapi nol baris, bukan preview', 'Tidak ada jurnal ter-post untuk request ini.'],
          ],
        },
        {
          type: 'p',
          text: 'Kolom baris: Kode/No COA, Nama COA, Cabang, Debet, Kredit, Keterangan sistem, Keterangan user. Cabang = tag baris jurnal, atau — bila belum ada. Debet/Kredit memakai nominal sisi itu; 0 atau kosong tampil —. Jika baris punya groupKey, tiap kelompok dapat tag teks kunci itu (misalnya pencairan, PPKA, Pair1). Satu kelompok tanpa kunci tidak diberi tag.',
        },
      ],
    },
    {
      id: 'snapshot',
      title: 'Ringkasan Snapshot dan riwayat',
      blocks: [
        {
          type: 'p',
          text: 'Panel Ringkasan Snapshot tertutup awal. Isinya field snapshot yang belum tampil di Info Transaksi. Uang (pokok, bunga, penalty, denda, total, plafon, nominal) berawalan Rp. Tenor berakhiran bulan. Bunga flat dan penalty % berakhiran %. Boolean: Ya / Tidak. JSON objek ditampilkan sebagai teks JSON. Kunci tanpa label khusus tampil apa adanya.',
        },
        {
          type: 'p',
          text: 'Label yang dipakai antara lain: Komponen pokok, Sisa Pokok Ef., Komponen bunga, Dasar penalty, Jumlah penalty, Komponen denda, Total pelunasan, Cutoff JTO, Hari proporsional (n), Hari periode (N), Mode bunga, Mode penalty, Penalty (%), ID Pelunasan, Jenis limit / transaksi, Keterangan transaksi, Tanggal sistem. Tidak ada tambahan: Tidak ada ringkasan snapshot tambahan. Snapshot rusak: Snapshot tidak dapat diparse — menampilkan teks mentah.',
        },
        {
          type: 'p',
          text: 'Riwayat Proses, langkah vertikal. Selama MENUNGGU: Diajukan (selesai, nama pengaju + waktu), Menunggu Otorisasi (sedang berjalan, nama assignee), Selesai (belum). Langkah menunggu menambah teks (belum). Catatan langkah, jika ada, menyusul setelah tanda —.',
        },
      ],
    },
    {
      id: 'putusan',
      title: 'Form putusan dan cabut',
      blocks: [
        {
          type: 'p',
          text: 'Form hanya jika canPutus. Password di sini adalah password login assignee yang sedang membuka halaman, bukan password orang lain dan bukan field “password tukang otor” di menu asal.',
        },
        {
          type: 'table',
          headers: ['Field / tombol', 'Arti'],
          rows: [
            ['Password login Anda', 'Wajib. Pesan klien: Password wajib. Placeholder: Password login.'],
            [
              'Keterangan / catatan',
              'Extra: Wajib untuk Tolak dan Revisi. Placeholder: Opsional untuk Setuju. Tolak/Revisi kosong di klien: Keterangan wajib untuk Tolak dan Revisi.',
            ],
            ['Setuju', 'Aksi SETUJU. Keterangan boleh kosong. Untuk DROPPING_KREDIT, peringatan KOL grup (jika sakelar master aktif) bisa muncul dulu. Tombol putusan nonaktif selama modal peringatan itu terbuka.'],
            ['Tolak', 'Aksi TOLAK. Keterangan wajib.'],
            ['Revisi', 'Aksi REVISI. Keterangan wajib.'],
            [
              'Cabut Permintaan',
              'Tanpa dialog konfirmasi dan tanpa password. Jika form putusan juga tampil, tombol ini bergaya ghost. Sukses: toast pesan server, lalu ke daftar. Gagal: Gagal mencabut, atau pesan server.',
            ],
          ],
        },
        {
          type: 'p',
          text: 'Setuju sukses: dialog judul Otorisasi disetujui, isi = pesan server, tombol Mengerti, lalu kembali ke daftar. Tolak atau Revisi: toast pesan server, lalu ke daftar. Gagal putusan: toast pesan server, atau Gagal memutus otorisasi.',
        },
        {
          type: 'table',
          headers: ['Gate putusan / cabut', 'Pesan'],
          rows: [
            ['Bukan MENUNGGU', 'Request sudah diputus (status: {status}).'],
            ['Bukan assignee', 'Hanya assignee yang ditunjuk yang boleh memutus.'],
            ['Password kosong', 'Password wajib diisi.'],
            ['Password salah', 'Password salah.'],
            ['Keterangan tolak/revisi kosong di server', 'Keterangan wajib diisi untuk Tolak. / Keterangan wajib diisi untuk Revisi.'],
            ['Aksi lain', 'Aksi tidak dikenal. Gunakan SETUJU / TOLAK / REVISI.'],
            ['Dropping tanpa kredit', 'Kredit tidak ditemukan.'],
            ['Cabut oleh bukan pengaju dan bukan SA', 'Hanya pengaju (atau SA) yang boleh mencabut permintaan otorisasi.'],
          ],
        },
      ],
    },
    {
      id: 'pesan',
      title: 'Pesan sukses per jenis',
      blocks: [
        {
          type: 'p',
          text: 'Teks di bawah adalah pesan server yang tampil di dialog Setuju atau di toast Tolak, Revisi, dan Cabut.',
        },
        {
          type: 'table',
          headers: ['Jenis', 'Setuju'],
          rows: [
            [
              'Dropping Kredit',
              'Otorisasi disetujui. Kredit aktif. No. kontrak: {nomor}, rekening: {norek}.',
            ],
            [
              'Otorisasi Transaksi — SETORAN (atau limit kosong)',
              'Otorisasi setoran disetujui. Setoran POSTED; saldo titipan diperbarui.',
            ],
            ['PENARIKAN', 'Otorisasi penarikan disetujui. Penarikan POSTED; saldo titipan diperbarui.'],
            [
              'PEMINDAHBUKUAN',
              'Otorisasi pemindahbukuan disetujui. Transfer POSTED; saldo titipan diperbarui.',
            ],
            ['PENDAPATAN', 'Otorisasi pendapatan disetujui. Pendapatan POSTED.'],
            ['BIAYA', 'Otorisasi biaya disetujui. Biaya POSTED.'],
            ['KAS_KASANAH', 'Otorisasi Kas Kasanah disetujui. Transaksi POSTED.'],
            ['LEDGER', 'Otorisasi Ledger Lokal disetujui. Transaksi POSTED.'],
            ['INVENTARIS', 'Otorisasi Inventaris disetujui. Pair 1 POSTED. Nomor: {nomor}.'],
            ['BDD', 'Otorisasi BDD disetujui. Pair 1 POSTED.'],
            ['limit lain', 'Jenis transaksi belum didukung untuk otorisasi: {jenis}.'],
            ['Otorisasi Reversal', 'Otorisasi reversal disetujui. Transaksi sumber REVERSED.'],
            [
              'Pelunasan Dipercepat',
              'Otorisasi pelunasan disetujui. Kredit lunas (PAID_OFF); saldo titipan dipotong.',
            ],
            ['Pengkinian nasabah', 'Pengkinian data nasabah disetujui. Data nasabah diperbarui.'],
            ['Pengkinian agunan', 'Pengkinian data agunan disetujui. Data agunan diperbarui.'],
            ['Pengkinian subjek lain', 'Pengkinian selain nasabah dan agunan belum dapat diproses.'],
            ['Jenis tak dikenal', 'Otorisasi disetujui.'],
          ],
        },
        {
          type: 'table',
          headers: ['Jenis', 'Tolak', 'Revisi'],
          rows: [
            [
              'Dropping Kredit',
              'Otorisasi ditolak. Kredit berstatus DITOLAK (terminal).',
              'Otorisasi minta revisi. Kredit kembali DRAFT_INPUT.',
            ],
            [
              'Otorisasi Transaksi',
              'Otorisasi {Inventaris|BDD|transaksi} ditolak. Tidak ada posting. Label Inventaris/BDD hanya untuk limit itu; selainnya kata transaksi.',
              'Otorisasi minta revisi. Form setoran dapat diajukan ulang. Kalimat ini sama untuk setiap OTOR_TRANSAKSI, termasuk penarikan dan biaya.',
            ],
            [
              'Otorisasi Reversal',
              'Otorisasi reversal ditolak. Transaksi sumber tetap POSTED.',
              'Otorisasi minta revisi. Form reversal dapat diajukan ulang.',
            ],
            [
              'Pelunasan Dipercepat',
              'Otorisasi pelunasan ditolak. Kredit tetap ACTIVE.',
              'Otorisasi minta revisi. Form pelunasan dapat diajukan ulang (penalty boleh diubah).',
            ],
            [
              'Pengkinian nasabah',
              'Pengkinian data ditolak. Data nasabah tidak berubah.',
              'Pengkinian data diminta revisi. Data nasabah tidak berubah.',
            ],
            [
              'Pengkinian agunan',
              'Pengkinian data ditolak. Data agunan tidak berubah.',
              'Pengkinian data diminta revisi. Data agunan tidak berubah.',
            ],
            ['Jenis lain (tolak/revisi umum)', 'Otorisasi ditolak.', 'Otorisasi minta revisi.'],
          ],
        },
        {
          type: 'table',
          headers: ['Cabut', 'Pesan'],
          rows: [
            ['Pengkinian agunan', 'Permintaan pengkinian data dicabut. Data agunan tidak berubah.'],
            ['Pengkinian lain', 'Permintaan pengkinian data dicabut. Data nasabah tidak berubah.'],
            ['Dropping Kredit', 'Permintaan otorisasi dicabut. Kredit kembali dapat diedit.'],
            ['Jenis lain', 'Permintaan otorisasi dicabut.'],
          ],
        },
      ],
    },
  ],
}
