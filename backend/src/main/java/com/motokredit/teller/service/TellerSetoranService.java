package com.motokredit.teller.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.teller.domain.MasterTellerCoaMap;
import com.motokredit.master.teller.service.MasterTellerService;
import com.motokredit.teller.domain.TellerDeposit;
import com.motokredit.teller.repo.TellerDepositRepository;
import com.motokredit.teller.web.dto.CreateTellerSetoranRequest;
import com.motokredit.teller.web.dto.TellerDepositResponse;
import com.motokredit.teller.web.dto.TellerRekeningLookupResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Section 4A.1.1 — Setoran TUNAI/TRANSFER → saldo titipan.
 * Overlimit otor = Section 4A.2. Tanggal sistem sementara LocalDate.now (Module 4B).
 */
@Service
public class TellerSetoranService {

  private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final TellerDepositRepository depositRepository;
  private final MasterTellerService masterTellerService;

  public TellerSetoranService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      TellerDepositRepository depositRepository,
      MasterTellerService masterTellerService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.depositRepository = depositRepository;
    this.masterTellerService = masterTellerService;
  }

  @Transactional(readOnly = true)
  public TellerRekeningLookupResponse lookupByNorek(String norek) {
    LoanContract loan = requireActiveByNorek(norek);
    ContractBalance balance = requireBalance(loan.getId());
    Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    return new TellerRekeningLookupResponse(
        loan.getId(),
        loan.getNomorRekeningKredit(),
        loan.getNomorKontrak(),
        loan.getNoReferensiInternal(),
        loan.getStatus(),
        loan.getDebtorId(),
        d == null ? null : d.getCif(),
        d == null ? null : d.getNamaLengkap(),
        balance.getSaldoTitipan(),
        systemDate());
  }

  @Transactional(readOnly = true)
  public List<TellerDepositResponse> listByLoan(Long loanContractId) {
    ContractBalance balance = requireBalance(loanContractId);
    return depositRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId).stream()
        .map(d -> toResponse(d, balance.getSaldoTitipan()))
        .toList();
  }

  /**
   * POST langsung (tanpa otor) — overlimit Section 4A.2.
   * Gate Master Teller COA wajib (4A.1.2).
   */
  @Transactional
  public TellerDepositResponse create(UserAccount teller, CreateTellerSetoranRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request setoran wajib diisi.");
    }

    String metode = normalizeMetode(request.metode());
    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    LoanContract loan = requireActiveByNorek(request.nomorRekeningKredit());

    // 4A.1.2 — gate mapping COA user login
    MasterTellerCoaMap mapping =
        masterTellerService.requireCompleteForSetoran(teller.getId(), metode);

    ContractBalance balance = requireBalance(loan.getId());
    balance.setSaldoTitipan(balance.getSaldoTitipan().add(nominal));
    balance.touchUpdatedAt();
    balanceRepository.save(balance);

    TellerDeposit deposit = new TellerDeposit();
    deposit.setLoanContractId(loan.getId());
    deposit.setUserTellerId(teller.getId());
    deposit.setNomorRekeningKredit(loan.getNomorRekeningKredit());
    deposit.setNominal(nominal);
    deposit.setMetode(metode);
    deposit.setKeterangan(keterangan);
    deposit.setTanggalSetor(systemDate());
    deposit.setStatus(TellerDeposit.STATUS_POSTED);
    deposit.setCoaDebitId(mapping.getCoaDebitId());
    deposit.setCoaCreditId(mapping.getCoaCreditId());
    TellerDeposit saved = depositRepository.save(deposit);

    return toResponse(saved, balance.getSaldoTitipan());
  }

  private LoanContract requireActiveByNorek(String norekRaw) {
    if (norekRaw == null || norekRaw.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    String norek = norekRaw.trim();
    LoanContract loan =
        loanContractRepository
            .findByNomorRekeningKredit(norek)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Nomor rekening kredit tidak ditemukan atau belum aktif."));

    if (LoanContractStatus.PAID_OFF.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Kredit sudah lunas");
    }
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    if (loan.getNomorRekeningKredit() == null || loan.getNomorRekeningKredit().isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    return loan;
  }

  private ContractBalance requireBalance(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT,
                    "Saldo titipan belum tersedia untuk kredit ini (belum aktif?)."));
  }

  private BigDecimal normalizeNominal(BigDecimal nominal) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal harus lebih dari 0.");
    }
    return nominal.setScale(2, RoundingMode.HALF_UP);
  }

  private String normalizeMetode(String metode) {
    if (metode == null || metode.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Metode pembayaran wajib dipilih.");
    }
    String m = metode.trim().toUpperCase();
    if (!TellerDeposit.METODE_TUNAI.equals(m) && !TellerDeposit.METODE_TRANSFER.equals(m)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Metode pembayaran harus TUNAI atau TRANSFER.");
    }
    return m;
  }

  /** Sementara — Module 4B: tanggal bisnis / EOD. */
  private LocalDate systemDate() {
    return LocalDate.now(ZONE);
  }

  private TellerDepositResponse toResponse(TellerDeposit d, BigDecimal saldoTitipan) {
    return new TellerDepositResponse(
        d.getId(),
        d.getLoanContractId(),
        d.getNomorRekeningKredit(),
        d.getNominal(),
        d.getMetode(),
        d.getKeterangan(),
        d.getTanggalSetor(),
        d.getStatus(),
        d.getCoaDebitId(),
        d.getCoaCreditId(),
        saldoTitipan,
        d.getCreatedAt());
  }
}
