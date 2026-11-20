package com.motokredit.accounting.service;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.web.dto.BukuBesarItemDto;
import com.motokredit.accounting.web.dto.BukuBesarResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiExpense;
import com.motokredit.transaksi.domain.TransaksiIncome;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import com.motokredit.transaksi.service.TransaksiNoBuktiHelper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buku Besar per leaf COA: saldo awal (SQL aggregate sebelum {@code from}) + mutasi journal_lines
 * dalam rentang, running saldo nature-aware (selaras {@link NeracaService#natureNet}).
 */
@Service
public class BukuBesarQueryService {

  private static final short LEVEL_LEAF = 5;

  private final JournalLineRepository lineRepository;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;
  private final UserAccountRepository userAccountRepository;
  private final TransaksiDepositRepository transaksiDepositRepository;
  private final TransaksiWithdrawalRepository transaksiWithdrawalRepository;
  private final TransaksiTransferRepository transaksiTransferRepository;
  private final TransaksiIncomeRepository transaksiIncomeRepository;
  private final TransaksiExpenseRepository transaksiExpenseRepository;
  private final TransaksiReversalRepository transaksiReversalRepository;
  private final TransaksiKasKasanahRepository transaksiKasKasanahRepository;
  private final TransaksiLedgerLokalRepository transaksiLedgerLokalRepository;

  public BukuBesarQueryService(
      JournalLineRepository lineRepository,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService,
      UserAccountRepository userAccountRepository,
      TransaksiDepositRepository transaksiDepositRepository,
      TransaksiWithdrawalRepository transaksiWithdrawalRepository,
      TransaksiTransferRepository transaksiTransferRepository,
      TransaksiIncomeRepository transaksiIncomeRepository,
      TransaksiExpenseRepository transaksiExpenseRepository,
      TransaksiReversalRepository transaksiReversalRepository,
      TransaksiKasKasanahRepository transaksiKasKasanahRepository,
      TransaksiLedgerLokalRepository transaksiLedgerLokalRepository) {
    this.lineRepository = lineRepository;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
    this.userAccountRepository = userAccountRepository;
    this.transaksiDepositRepository = transaksiDepositRepository;
    this.transaksiWithdrawalRepository = transaksiWithdrawalRepository;
    this.transaksiTransferRepository = transaksiTransferRepository;
    this.transaksiIncomeRepository = transaksiIncomeRepository;
    this.transaksiExpenseRepository = transaksiExpenseRepository;
    this.transaksiReversalRepository = transaksiReversalRepository;
    this.transaksiKasKasanahRepository = transaksiKasKasanahRepository;
    this.transaksiLedgerLokalRepository = transaksiLedgerLokalRepository;
  }

  /** Scope kosong — struktur kosong tanpa throw. */
  @Transactional(readOnly = true)
  public BukuBesarResponse empty(Long coaId, LocalDate from, LocalDate to) {
    ChartOfAccount coa = requireLeafCoa(coaId);
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate rangeFrom = from != null ? from : tanggalSistem;
    LocalDate rangeTo = to != null ? to : tanggalSistem;
    char root = NeracaService.rootDigit(coa.getKode());
    String rootLabel = NeracaService.rootLabel(root);
    return new BukuBesarResponse(
        coa.getId(),
        coa.getKode(),
        coa.getNama(),
        rootLabel,
        rangeFrom,
        rangeTo,
        tanggalSistem,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        List.of());
  }

  @Transactional(readOnly = true)
  public BukuBesarResponse query(Long coaId, LocalDate from, LocalDate to) {
    return query(
        coaId, from, to, null, null);
  }

  /**
   * Buku Besar dengan slice tag {@code kode_cabang} (PHASE 15.7). {@code filterCabang} = {@code 00X}
   * atau {@code 000}; {@code allowedCabang} = scope ML.
   */
  @Transactional(readOnly = true)
  public BukuBesarResponse query(
      Long coaId,
      LocalDate from,
      LocalDate to,
      String filterCabang,
      java.util.Collection<String> allowedCabang) {
    ChartOfAccount coa = requireLeafCoa(coaId);
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate rangeFrom = from != null ? from : tanggalSistem;
    LocalDate rangeTo = to != null ? to : tanggalSistem;
    if (rangeFrom.isAfter(rangeTo)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tanggal dari tidak boleh setelah tanggal sampai.");
    }

    char root = NeracaService.rootDigit(coa.getKode());
    String rootLabel = NeracaService.rootLabel(root);

    boolean konsol =
        filterCabang != null && LaporanScopeService.KODE_KONSOL.equals(filterCabang.trim());
    List<String> scopeTags =
        allowedCabang == null
            ? List.of()
            : allowedCabang.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());

    BigDecimal[] opening =
        konsol
            ? sumDebetKreditBeforeInScope(coa.getId(), rangeFrom, scopeTags)
            : sumDebetKreditBeforeForCabang(
                coa.getId(), rangeFrom, filterCabang == null ? "" : filterCabang.trim());
    BigDecimal openingDebet = opening[0];
    BigDecimal openingKredit = opening[1];
    BigDecimal saldoAwal = NeracaService.natureNet(root, openingDebet, openingKredit);

    List<Object[]> rows;
    if (konsol) {
      rows =
          scopeTags.isEmpty()
              ? List.of()
              : lineRepository.findLinesWithEntryByCoaAndBusinessDateBetweenForCabangsIn(
                  coa.getId(), rangeFrom, rangeTo, scopeTags);
    } else if (filterCabang != null && !filterCabang.isBlank()) {
      rows =
          lineRepository.findLinesWithEntryByCoaAndBusinessDateBetweenForCabang(
              coa.getId(), rangeFrom, rangeTo, filterCabang.trim());
    } else {
      rows =
          lineRepository.findLinesWithEntryByCoaAndBusinessDateBetween(
              coa.getId(), rangeFrom, rangeTo);
    }

    List<JournalEntry> entries = new ArrayList<>(rows.size());
    for (Object[] row : rows) {
      entries.add((JournalEntry) row[1]);
    }
    Map<SourceKey, String> kodeBySource = loadKodeBySource(entries);
    Map<Long, String> usernameById = loadUsernames(entries);

    List<BukuBesarItemDto> items = new ArrayList<>(rows.size() + 1);
    items.add(
        new BukuBesarItemDto(
            BukuBesarItemDto.JENIS_SALDO_AWAL,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            "Saldo Awal",
            null,
            null,
            null,
            saldoAwal,
            null,
            null,
            null));

    BigDecimal totalDebet = BigDecimal.ZERO;
    BigDecimal totalKredit = BigDecimal.ZERO;
    BigDecimal running = saldoAwal;

    for (Object[] row : rows) {
      JournalLine line = (JournalLine) row[0];
      JournalEntry entry = (JournalEntry) row[1];
      BigDecimal nominal = nz(line.getNominal());
      BigDecimal debet = JournalLine.SIDE_DEBET.equals(line.getSide()) ? nominal : BigDecimal.ZERO;
      BigDecimal kredit =
          JournalLine.SIDE_KREDIT.equals(line.getSide()) ? nominal : BigDecimal.ZERO;
      totalDebet = totalDebet.add(debet);
      totalKredit = totalKredit.add(kredit);
      running = running.add(NeracaService.natureNet(root, debet, kredit));

      String resolvedKode =
          entry.getSourceType() != null && entry.getSourceId() != null
              ? kodeBySource.get(new SourceKey(entry.getSourceType(), entry.getSourceId()))
              : null;
      String noBukti =
          TransaksiNoBuktiHelper.resolveNoBukti(
              resolvedKode, entry.getEventType(), entry.getCreatedAt());
      Long createdByUserId = entry.getCreatedByUserId();
      Long authorizedByUserId = entry.getAuthorizedByUserId();

      items.add(
          new BukuBesarItemDto(
              BukuBesarItemDto.JENIS_MUTASI,
              line.getId(),
              entry.getBusinessDate(),
              entry.getCreatedAt(),
              noBukti,
              createdByUserId,
              JurnalAttributionHelper.createdByUsername(createdByUserId, usernameById),
              authorizedByUserId,
              JurnalAttributionHelper.authorizedByUsername(
                  createdByUserId, authorizedByUserId, usernameById),
              firstNonBlank(line.getKeteranganSistem(), entry.getKeterangan()),
              firstNonBlank(line.getKeteranganUser(), entry.getKeteranganUser()),
              debet,
              kredit,
              running,
              entry.getEventType(),
              entry.getSourceType(),
              line.getKodeCabang() == null ? null : line.getKodeCabang().trim()));
    }

    return new BukuBesarResponse(
        coa.getId(),
        coa.getKode(),
        coa.getNama(),
        rootLabel,
        rangeFrom,
        rangeTo,
        tanggalSistem,
        saldoAwal,
        totalDebet,
        totalKredit,
        running,
        items);
  }

  private ChartOfAccount requireLeafCoa(Long coaId) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "coaId wajib diisi.");
    }
    ChartOfAccount coa =
        coaRepository
            .findById(coaId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.BAD_REQUEST, "COA tidak ditemukan."));
    if (coa.getLevel() != LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA harus leaf (level 5) untuk Buku Besar.");
    }
    return coa;
  }

  private BigDecimal[] sumDebetKreditBeforeForCabang(Long coaId, LocalDate before, String cabang) {
    if (cabang == null || cabang.isBlank()) {
      return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
    }
    List<Object[]> rows = lineRepository.sumDebetKreditBeforeForCabang(coaId, before, cabang);
    return toDebetKreditPair(rows);
  }

  private BigDecimal[] sumDebetKreditBeforeInScope(
      Long coaId, LocalDate before, List<String> cabangs) {
    if (cabangs == null || cabangs.isEmpty()) {
      return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
    }
    List<Object[]> rows = lineRepository.sumDebetKreditBeforeForCabangsIn(coaId, before, cabangs);
    return toDebetKreditPair(rows);
  }

  private static BigDecimal[] toDebetKreditPair(List<Object[]> rows) {
    if (rows == null || rows.isEmpty() || rows.get(0) == null) {
      return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
    }
    Object[] row = rows.get(0);
    return new BigDecimal[] {toBigDecimal(row[0]), toBigDecimal(row[1])};
  }

  private Map<SourceKey, String> loadKodeBySource(List<JournalEntry> entries) {
    Map<String, Set<Long>> idsByType = new HashMap<>();
    for (JournalEntry e : entries) {
      if (e.getSourceType() == null || e.getSourceId() == null) {
        continue;
      }
      idsByType
          .computeIfAbsent(e.getSourceType(), k -> new HashSet<>())
          .add(e.getSourceId());
    }
    if (idsByType.isEmpty()) {
      return Map.of();
    }

    Map<SourceKey, String> out = new HashMap<>();
    putKodeFromDeposits(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_DEPOSIT));
    putKodeFromWithdrawals(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL));
    putKodeFromTransfers(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_TRANSFER));
    putKodeFromIncomes(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_INCOME));
    putKodeFromExpenses(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_EXPENSE));
    putKodeFromReversals(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_REVERSAL));
    putKodeFromKasKasanah(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH));
    putKodeFromLedgerLokal(out, idsByType.get(JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL));
    return out;
  }

  private void putKodeFromDeposits(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiDeposit t : transaksiDepositRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_DEPOSIT, t.getId(), t.getKodeTransaksi());
    }
  }

  private void putKodeFromWithdrawals(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiWithdrawal t : transaksiWithdrawalRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL, t.getId(), t.getKodeTransaksi());
    }
  }

  private void putKodeFromTransfers(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiTransfer t : transaksiTransferRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_TRANSFER, t.getId(), t.getKodeTransaksi());
    }
  }

  private void putKodeFromIncomes(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiIncome t : transaksiIncomeRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_INCOME, t.getId(), t.getKodeTransaksi());
    }
  }

  private void putKodeFromExpenses(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiExpense t : transaksiExpenseRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_EXPENSE, t.getId(), t.getKodeTransaksi());
    }
  }

  private void putKodeFromReversals(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiReversal t : transaksiReversalRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_REVERSAL, t.getId(), t.getKodeTransaksi());
    }
  }

  private void putKodeFromKasKasanah(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiKasKasanah t : transaksiKasKasanahRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH, t.getId(), t.getKodeTransaksi());
    }
  }

  private void putKodeFromLedgerLokal(Map<SourceKey, String> out, Set<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    for (TransaksiLedgerLokal t : transaksiLedgerLokalRepository.findAllById(ids)) {
      putKode(out, JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL, t.getId(), t.getKodeTransaksi());
    }
  }

  private static void putKode(
      Map<SourceKey, String> out, String sourceType, Long id, String kode) {
    if (id == null || kode == null || kode.isBlank()) {
      return;
    }
    out.put(new SourceKey(sourceType, id), kode.trim());
  }

  private Map<Long, String> loadUsernames(List<JournalEntry> entries) {
    Set<Long> userIds = new HashSet<>();
    for (JournalEntry e : entries) {
      if (e.getCreatedByUserId() != null) {
        userIds.add(e.getCreatedByUserId());
      }
      if (e.getAuthorizedByUserId() != null) {
        userIds.add(e.getAuthorizedByUserId());
      }
    }
    if (userIds.isEmpty()) {
      return Map.of();
    }
    Map<Long, String> out = new HashMap<>();
    for (UserAccount u : userAccountRepository.findAllById(userIds)) {
      if (u.getId() != null && u.getUsername() != null && !u.getUsername().isBlank()) {
        out.put(u.getId(), u.getUsername().trim());
      }
    }
    return out;
  }

  private static String firstNonBlank(String primary, String fallback) {
    if (primary != null && !primary.isBlank()) {
      return primary.trim();
    }
    if (fallback != null && !fallback.isBlank()) {
      return fallback.trim();
    }
    return null;
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private static BigDecimal toBigDecimal(Object v) {
    if (v == null) {
      return BigDecimal.ZERO;
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return BigDecimal.valueOf(n.doubleValue());
    }
    return new BigDecimal(v.toString());
  }

  private record SourceKey(String sourceType, Long sourceId) {}
}
