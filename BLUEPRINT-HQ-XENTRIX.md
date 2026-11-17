# Blueprint — Xentrix HQ

> **Status:** Stub **v0.1** — keputusan terkunci; UI/implementasi **paling akhir** (setelah EDGE + Cabang MD & coding)  
> **Tanggal:** 17 November 2026  
> **Apa ini:** Tool **internal PT Xentrix** untuk generate / lacak kode lisensi (bukan aplikasi buyer)  
> **Nama produk:** **Xentrix HQ**  
> **Companion:** `BLUEPRINT-CORE-XENTRIX.md` · `BLUEPRINT-EDGE-XENTRIX.md` · `BLUEPRINT-CABANG-XENTRIX.md`

---

## 0. Keputusan terkunci

| No | Topik | Keputusan |
| --- | --- | --- |
| 1 | Audiens | **Internal only** (laptop/jaringan vendor). Bukan di-host publik untuk customer |
| 2 | Auth | Login **sederhana**, akun **terpisah total** dari user CORE buyer |
| 3 | Audit | Wajib **audit log**: siapa membuat key, kapan, jenis apa, untuk perusahaan/MID mana |
| 4 | Jenis yang di-issue | **Lisensi CORE** (`CORE-`) · **Lisensi EDGE** (`EDGE-`) · **Lisensi tambah cabang** (`BRANCH-`) |
| 5 | Riwayat | Simpan di **database internal HQ** agar bisa tracking: perusahaan mana sudah CORE / EDGE / cabang ke berapa |
| 6 | Hari-1 UI | Generate key + daftar/riwayat issue (filter perusahaan, jenis, tanggal) |
| 7 | Hubungan ke buyer app | Buyer **memasukkan** kode di **Xentrix CORE** (`Pengaturan → Lisensi`). HQ **tidak** push otomatis ke PC customer di MVP |
| 8 | Urutan kerja | MD dilengkapi setelah Cabang; **coding HQ setelah** coding+uji EDGE dan Cabang |

---

## 1. Open (belum diisi)

- Stack HQ (boleh app kecil terpisah di monorepo vs perluasan `tools/license`)
- Skema DB issue (customer, MID, jenis, nonce, revoked?, notes)
- Apakah revoke / blacklist token didukung MVP
- Export / laporan penjualan lisensi

---

## 100. Riwayat versi

| Ver | Tanggal | Ringkas |
| --- | --- | --- |
| 0.1 | 2026-11-17 | Stub: nama Xentrix HQ; issue CORE/EDGE/BRANCH; audit + DB tracking internal |
