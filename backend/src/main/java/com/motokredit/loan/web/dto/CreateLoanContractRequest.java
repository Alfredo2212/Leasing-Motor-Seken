package com.motokredit.loan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Field minimal draft — validasi longgar; hanya debtorId wajib. */
public record CreateLoanContractRequest(
    Long debtorId,
    Long productId,
    String tujuanPenggunaan,
    BigDecimal hargaKendaraan,
    BigDecimal uangMuka,
    BigDecimal plafon,
    Integer tenorBulan,
    BigDecimal sukuBungaFlat,
    LocalDate tanggalPengajuan,
    LocalDate targetPencairan,
    LocalDate tanggalMulai,
    String keterangan,
    List<LoanBiayaStubDto> biaya) {}
