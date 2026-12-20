package com.motokredit.master.coa.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Update COA — kode tidak bisa diubah; root hanya keterangan (+ nama ditolak). */
public record UpdateCoaRequest(
    @NotBlank(message = "Nama COA wajib diisi")
        @Size(max = 128, message = "Nama maksimal 128 karakter")
        String nama,
    @Size(max = 255, message = "Keterangan maksimal 255 karakter") String keterangan,
    Boolean amortisasi,
    /** Laba / Rugi Tahun Berjalan — leaf level 5; singleton di seluruh pohon COA. */
    Boolean coaLabaRugi,
    /** Laba / Rugi Tahun Lalu — leaf level 5; singleton; mutually exclusive dengan Tahun Berjalan. */
    Boolean coaLabaRugiTahunLalu,
    /**
     * Allow Negative Saldo — leaf level 5. Jika true, gate saldo tidak cukup tidak menolak
     * jurnal pada akun ini.
     */
    Boolean transaksiSaldoNol,
    /** RAK — leaf level 5 saja; wajib {@code rakKodeCabang} jika true (Cabang §3). */
    Boolean rak,
    /** Unit RAK (`001`…); null/blank saat {@code rak=false}. */
    @Size(max = 3, message = "Kode cabang RAK maksimal 3 karakter") String rakKodeCabang,
    /** Khasanah — leaf level 5; singleton; MECE vs RAK / Laba Rugi. */
    Boolean khasanah,
    Boolean aktif) {}
