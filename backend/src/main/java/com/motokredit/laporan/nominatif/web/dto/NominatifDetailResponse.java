package com.motokredit.laporan.nominatif.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record NominatifDetailResponse(
    LocalDate tanggalSistem,
    Long loanContractId,
    String noReferensiInternal,
    String nomorKontrak,
    String nomorRekeningKredit,
    String status,
    String debtorCif,
    String debtorNik,
    String debtorNama,
    Long productId,
    String productKode,
    String productNama,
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
    Short kolSaatIni,
    Short kolCif,
    Integer maxHariTunggak,
    BigDecimal sisaPokokEff,
    BigDecimal saldoTitipan,
    BigDecimal sisaPokok,
    BigDecimal sisaBunga,
    BigDecimal denda,
    BigDecimal saldoPpkaTercatat,
    BigDecimal ltvPercent,
    NominatifJadwalRingkasDto jadwalRingkas,
    NominatifJadwalBerjalanDto jadwalBerjalan,
    List<NominatifAgunanDto> agunan) {}
