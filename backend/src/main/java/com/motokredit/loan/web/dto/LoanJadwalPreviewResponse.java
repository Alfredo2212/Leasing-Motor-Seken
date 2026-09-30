package com.motokredit.loan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Estimasi jadwal angsuran read-only (tanpa write DB / tanpa terbit nomor kontrak).
 */
public record LoanJadwalPreviewResponse(
    Long loanId,
    String noReferensiInternal,
    String nomorKontrakNote,
    String debtorCif,
    String debtorNama,
    String productKode,
    String productNama,
    String loanStatus,
    String metodeBunga,
    String tujuanPenggunaan,
    BigDecimal hargaKendaraan,
    BigDecimal uangMuka,
    BigDecimal plafon,
    Integer tenorBulan,
    BigDecimal sukuBungaFlat,
    LocalDate tanggalPengajuan,
    LocalDate targetPencairan,
    LocalDate tanggalMulai,
    LocalDate tanggalSistem,
    List<LoanBiayaStubDto> biaya,
    List<LoanAgunanRingkasDto> agunan,
    BigDecimal totalAngsuran,
    BigDecimal angsuranPokokBulan,
    BigDecimal angsuranBungaBulan,
    BigDecimal totalAngsuranBulan,
    List<JadwalPreviewAngsuranRow> jadwal,
    String catatan) {}
