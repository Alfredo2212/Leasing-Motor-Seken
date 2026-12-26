package com.motokredit.printvalidasi;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menyusun header cetak validasi. Return {@code null} jika jurnal belum terposting atau data header
 * tidak lengkap. Fase berikutnya menambah cabang jenis di {@link #resolvePosted(String, Long)}.
 */
@Service
public class PrintValidasiService {

  static final String OTOR_KOSONG = "-";

  private final TransaksiDepositRepository depositRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final UserAccountRepository userAccountRepository;
  private final LoanContractRepository loanContractRepository;
  private final DebiturRepository debiturRepository;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;

  public PrintValidasiService(
      TransaksiDepositRepository depositRepository,
      JournalEntryRepository journalEntryRepository,
      UserAccountRepository userAccountRepository,
      LoanContractRepository loanContractRepository,
      DebiturRepository debiturRepository,
      OtorisasiAuthorizedByResolver authorizedByResolver) {
    this.depositRepository = depositRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.userAccountRepository = userAccountRepository;
    this.loanContractRepository = loanContractRepository;
    this.debiturRepository = debiturRepository;
    this.authorizedByResolver = authorizedByResolver;
  }

  /**
   * Dispatch resolver. Jenis yang belum diimplementasi mengembalikan {@code null}.
   *
   * @param jenis {@link PrintValidasiJenis}
   * @param sourceId id sumber peristiwa (setoran = id deposit)
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePosted(String jenis, Long sourceId) {
    if (jenis == null || sourceId == null) {
      return null;
    }
    if (PrintValidasiJenis.SETORAN.equals(jenis)) {
      return resolveSetoranPosted(sourceId);
    }
    return null;
  }

  /**
   * Header setoran POSTED. No. Transaksi = {@code kodeTransaksi} 16 digit. Return {@code null} jika
   * deposit belum POSTED atau belum ada jurnal terkait.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveSetoranPosted(Long depositId) {
    if (depositId == null) {
      return null;
    }
    TransaksiDeposit deposit = depositRepository.findById(depositId).orElse(null);
    if (deposit == null) {
      return null;
    }
    if (!TransaksiDeposit.STATUS_POSTED.equals(deposit.getStatus())) {
      return null;
    }
    String kode = trimToNull(deposit.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_DEPOSIT, deposit.getId());
    if (journals == null || journals.isEmpty()) {
      return null;
    }
    JournalEntry journal = journals.get(0);
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(deposit.getTxnCode());
    if (txnCode == null) {
      txnCode =
          TransaksiDeposit.METODE_TUNAI.equals(deposit.getMetode())
              ? TransaksiTxnCodes.SETORAN_TUNAI
              : TransaksiTxnCodes.SETORAN_NON_TUNAI;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : deposit.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(deposit.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : deposit.getTanggalSetor(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : deposit.getCreatedAt(),
        deposit.getNominal(),
        baris2Setoran(deposit),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  private String baris2Setoran(TransaksiDeposit deposit) {
    String norek = trimToEmpty(deposit.getNomorRekeningKredit());
    String nama = "";
    if (deposit.getLoanContractId() != null) {
      LoanContract loan = loanContractRepository.findById(deposit.getLoanContractId()).orElse(null);
      if (loan != null && loan.getDebtorId() != null) {
        Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
        if (d != null) {
          nama = trimToEmpty(d.getNamaLengkap());
        }
      }
    }
    if (norek.isEmpty()) {
      return nama;
    }
    if (nama.isEmpty()) {
      return norek;
    }
    return norek + " " + nama;
  }

  private String usernameOrDash(Long userId) {
    if (userId == null) {
      return OTOR_KOSONG;
    }
    UserAccount user = userAccountRepository.findById(userId).orElse(null);
    String username = user == null ? null : trimToNull(user.getUsername());
    return username == null ? OTOR_KOSONG : username;
  }

  private static String trimToNull(String s) {
    if (s == null) {
      return null;
    }
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  private static String trimToEmpty(String s) {
    return s == null ? "" : s.trim();
  }
}
