package com.motokredit.auth.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.MenuLabels;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.web.dto.DashboardStatBlockResponse;
import com.motokredit.auth.web.dto.DashboardStatCountResponse;
import com.motokredit.auth.web.dto.DashboardStatsResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Personal monthly dashboard stats for the logged-in user (menu-gated, never company-wide).
 */
@Service
public class DashboardStatsService {

  public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
  private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

  private static final List<String> OTOR_STATUSES =
      List.of(
          OtorisasiRequestStatus.DISETUJUI,
          OtorisasiRequestStatus.DITOLAK,
          OtorisasiRequestStatus.REVISI);

  private static final List<StatusDef> OTOR_COUNT_DEFS =
      List.of(
          new StatusDef(OtorisasiRequestStatus.DISETUJUI, "Disetujui"),
          new StatusDef(OtorisasiRequestStatus.DITOLAK, "Ditolak"),
          new StatusDef(OtorisasiRequestStatus.REVISI, "Revisi"));

  private static final List<StatusDef> TXN_POSTED_DEFS =
      List.of(
          new StatusDef(TransaksiDeposit.STATUS_POSTED, "Sukses"),
          new StatusDef(TransaksiDeposit.STATUS_REVERSED, "Direversal"));

  private static final List<StatusDef> TXN_OTOR_FLOW_DEFS =
      List.of(
          new StatusDef(TransaksiReversal.STATUS_MENUNGGU_OTOR, "Menunggu"),
          new StatusDef(TransaksiReversal.STATUS_POSTED, "Sukses"),
          new StatusDef(TransaksiReversal.STATUS_DITOLAK, "Ditolak"),
          new StatusDef(TransaksiReversal.STATUS_REVISI, "Revisi"),
          new StatusDef(TransaksiReversal.STATUS_DIBATALKAN, "Dibatalkan"));

  private static final List<String> TRANSAKSI_MENU_ORDER =
      List.of(
          MenuCodes.TRANSAKSI_SETORAN,
          MenuCodes.TRANSAKSI_PENARIKAN,
          MenuCodes.TRANSAKSI_PEMINDAHBUKUAN,
          MenuCodes.TRANSAKSI_PENDAPATAN,
          MenuCodes.TRANSAKSI_BIAYA,
          MenuCodes.TRANSAKSI_KAS_KASANAH,
          MenuCodes.TRANSAKSI_LEDGER_LOKAL,
          MenuCodes.TRANSAKSI_REVERSAL,
          MenuCodes.TRANSAKSI_PELUNASAN_DIPERCEPAT);

  private final MenuAccessService menuAccessService;
  private final OtorisasiRequestRepository otorisasiRequestRepository;
  private final TransaksiDepositRepository depositRepository;
  private final TransaksiWithdrawalRepository withdrawalRepository;
  private final TransaksiTransferRepository transferRepository;
  private final TransaksiIncomeRepository incomeRepository;
  private final TransaksiExpenseRepository expenseRepository;
  private final TransaksiKasKasanahRepository kasKasanahRepository;
  private final TransaksiLedgerLokalRepository ledgerLokalRepository;
  private final TransaksiReversalRepository reversalRepository;
  private final TransaksiEarlyPayoffRepository earlyPayoffRepository;

  public DashboardStatsService(
      MenuAccessService menuAccessService,
      OtorisasiRequestRepository otorisasiRequestRepository,
      TransaksiDepositRepository depositRepository,
      TransaksiWithdrawalRepository withdrawalRepository,
      TransaksiTransferRepository transferRepository,
      TransaksiIncomeRepository incomeRepository,
      TransaksiExpenseRepository expenseRepository,
      TransaksiKasKasanahRepository kasKasanahRepository,
      TransaksiLedgerLokalRepository ledgerLokalRepository,
      TransaksiReversalRepository reversalRepository,
      TransaksiEarlyPayoffRepository earlyPayoffRepository) {
    this.menuAccessService = menuAccessService;
    this.otorisasiRequestRepository = otorisasiRequestRepository;
    this.depositRepository = depositRepository;
    this.withdrawalRepository = withdrawalRepository;
    this.transferRepository = transferRepository;
    this.incomeRepository = incomeRepository;
    this.expenseRepository = expenseRepository;
    this.kasKasanahRepository = kasKasanahRepository;
    this.ledgerLokalRepository = ledgerLokalRepository;
    this.reversalRepository = reversalRepository;
    this.earlyPayoffRepository = earlyPayoffRepository;
  }

  @Transactional(readOnly = true)
  public DashboardStatsResponse getStats(UserAccount user, Integer year, Integer month) {
    if (user == null || user.getId() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir");
    }

    YearMonth ym = resolveYearMonth(year, month);
    Instant from = ym.atDay(1).atStartOfDay(ZONE).toInstant();
    Instant to = ym.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
    String monthLabel =
        capitalize(
            ym.getMonth().getDisplayName(TextStyle.FULL, LOCALE_ID) + " " + ym.getYear());

    Set<String> menus = Set.copyOf(menuAccessService.resolveMenus(user));
    List<DashboardStatBlockResponse> blocks = new ArrayList<>();
    Long userId = user.getId();

    if (menus.contains(MenuCodes.OTORISASI_INBOX)) {
      blocks.add(
          buildBlock(
              MenuCodes.OTORISASI_INBOX,
              "OTORISASI",
              OTOR_COUNT_DEFS,
              () ->
                  otorisasiRequestRepository.countInboxByStatusInPeriod(
                      userId, OTOR_STATUSES, from, to)));
    }
    if (menus.contains(MenuCodes.OTORISASI_OUTBOX)) {
      blocks.add(
          buildBlock(
              MenuCodes.OTORISASI_OUTBOX,
              "OTORISASI",
              OTOR_COUNT_DEFS,
              () ->
                  otorisasiRequestRepository.countOutboxByStatusInPeriod(
                      userId, OTOR_STATUSES, from, to)));
    }

    for (String menuCode : TRANSAKSI_MENU_ORDER) {
      if (!menus.contains(menuCode)) {
        continue;
      }
      DashboardStatBlockResponse block = transaksiBlock(menuCode, userId, from, to);
      if (block != null) {
        blocks.add(block);
      }
    }

    return new DashboardStatsResponse(ym.getYear(), ym.getMonthValue(), monthLabel, blocks);
  }

  private DashboardStatBlockResponse transaksiBlock(
      String menuCode, Long userId, Instant from, Instant to) {
    return switch (menuCode) {
      case MenuCodes.TRANSAKSI_SETORAN ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_POSTED_DEFS,
              () -> depositRepository.countByUserAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_PENARIKAN ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_POSTED_DEFS,
              () -> withdrawalRepository.countByUserAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_PEMINDAHBUKUAN ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_POSTED_DEFS,
              () -> transferRepository.countByUserAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_PENDAPATAN ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_POSTED_DEFS,
              () -> incomeRepository.countByUserAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_BIAYA ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_POSTED_DEFS,
              () -> expenseRepository.countByUserAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_KAS_KASANAH ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_POSTED_DEFS,
              () -> kasKasanahRepository.countByUserAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_LEDGER_LOKAL ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_POSTED_DEFS,
              () -> ledgerLokalRepository.countByUserAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_REVERSAL ->
          buildBlock(
              menuCode,
              "TRANSAKSI",
              TXN_OTOR_FLOW_DEFS,
              () -> reversalRepository.countByPengajuAndCreatedAtGrouped(userId, from, to));
      case MenuCodes.TRANSAKSI_PELUNASAN_DIPERCEPAT ->
          buildBlock(
              menuCode,
              "ADMIN_KREDIT",
              TXN_OTOR_FLOW_DEFS,
              () -> earlyPayoffRepository.countByPengajuAndCreatedAtGrouped(userId, from, to));
      default -> null;
    };
  }

  private static DashboardStatBlockResponse buildBlock(
      String menuCode,
      String kind,
      List<StatusDef> defs,
      Supplier<List<Object[]>> rowsSupplier) {
    Map<String, Long> byStatus = toCountMap(rowsSupplier.get());
    List<DashboardStatCountResponse> counts = new ArrayList<>(defs.size());
    for (StatusDef def : defs) {
      counts.add(new DashboardStatCountResponse(def.key(), def.label(), byStatus.getOrDefault(def.key(), 0L)));
    }
    return new DashboardStatBlockResponse(menuCode, shortTitle(menuCode), kind, counts);
  }

  private static Map<String, Long> toCountMap(List<Object[]> rows) {
    Map<String, Long> map = new HashMap<>();
    if (rows == null) {
      return map;
    }
    for (Object[] row : rows) {
      if (row == null || row.length < 2 || row[0] == null || row[1] == null) {
        continue;
      }
      map.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
    }
    return map;
  }

  private static YearMonth resolveYearMonth(Integer year, Integer month) {
    YearMonth now = YearMonth.now(ZONE);
    if (year == null && month == null) {
      return now;
    }
    if (year == null || month == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter year dan month harus diisi bersama");
    }
    if (year < 2000 || year > 2100) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tahun tidak valid");
    }
    if (month < 1 || month > 12) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bulan harus antara 1–12");
    }
    return YearMonth.of(year, month);
  }

  private static String shortTitle(String menuCode) {
    String full = MenuLabels.labelOf(menuCode);
    int slash = full.lastIndexOf('/');
    if (slash >= 0 && slash + 1 < full.length()) {
      return full.substring(slash + 1).trim();
    }
    return full.isBlank() ? menuCode : full;
  }

  private static String capitalize(String raw) {
    if (raw == null || raw.isBlank()) {
      return "";
    }
    return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
  }

  private record StatusDef(String key, String label) {}
}
