package com.motokredit.loan.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record LoanContractResponse(
    Long id,
    String noReferensiInternal,
    Long debtorId,
    String debtorCif,
    String debtorNik,
    String debtorNama,
    Long productId,
    String productKode,
    String productNama,
    String status,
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
    String keterangan,
    String lastOtorKeterangan,
    String nomorKontrak,
    String nomorRekeningKredit,
    Short kolSaatIni,
    Short kolCif,
    BigDecimal saldoPpkaTercatat,
    List<LoanBiayaStubDto> biaya,
    List<LoanAgunanRingkasDto> agunan,
    BigDecimal ltvPercent,
    Boolean ltvOver90,
    Instant createdAt,
    Instant updatedAt) {}
