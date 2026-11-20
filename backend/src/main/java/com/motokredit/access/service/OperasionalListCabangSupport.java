package com.motokredit.access.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;

/** Filter & mutasi home-only list operasional Kredit/Dropping/Agunan (Cabang §17.5 / §19.9). */
public final class OperasionalListCabangSupport {

  public static final String MSG_MUTASI_NON_HOME =
      "Dokumen/kontrak bukan cabang home Anda — hanya dapat dilihat.";

  private OperasionalListCabangSupport() {}

  /** Belum punya cabang kontrak resmi — dimensi list = home pembuat. */
  public static boolean isPreKontrak(String status) {
    if (status == null) {
      return true;
    }
    return LoanContractStatus.DRAFT_INPUT.equals(status)
        || LoanContractStatus.MENUNGGU_OTORISASI_DROPPING.equals(status)
        || LoanContractStatus.DITOLAK.equals(status);
  }

  public static String resolveCreatorHome(UserAccount creator) {
    if (creator == null || creator.getHomeBranch() == null || creator.getHomeBranch().isBlank()) {
      return MasterCabangService.KODE_PUSAT;
    }
    return creator.getHomeBranch().trim();
  }

  /** Dimensi filter list: draft → home pembuat; pasca Setuju → {@code kode_cabang} kontrak. */
  public static String resolveDimensiCabang(LoanContract loan, String creatorHome) {
    if (loan == null) {
      return MasterCabangService.KODE_PUSAT;
    }
    if (isPreKontrak(loan.getStatus())) {
      return creatorHome != null && !creatorHome.isBlank()
          ? creatorHome.trim()
          : MasterCabangService.KODE_PUSAT;
    }
    String kode = loan.getKodeCabang();
    if (kode == null || kode.isBlank()) {
      return MasterCabangService.KODE_PUSAT;
    }
    return kode.trim();
  }

  public static boolean matchesCabangFilter(String dimensi, String filterCabang, List<String> scope) {
    if (dimensi == null || dimensi.isBlank() || scope == null || scope.isEmpty()) {
      return false;
    }
    if (filterCabang == null || filterCabang.isBlank()) {
      return scope.contains(dimensi.trim());
    }
    String filter = filterCabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(filter)) {
      Set<String> allowed = new LinkedHashSet<>(scope);
      return allowed.contains(dimensi.trim());
    }
    return filter.equals(dimensi.trim());
  }

  public static void assertMutasiHome(LoanContract loan, UserAccount creator, UserAccount actor) {
    if (actor == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sesi login tidak valid.");
    }
    if (actor.isSa()) {
      return;
    }
    String dim = resolveDimensiCabang(loan, resolveCreatorHome(creator));
    String home = resolveCreatorHome(actor);
    if (!home.equals(dim)) {
      throw new ApiException(HttpStatus.FORBIDDEN, MSG_MUTASI_NON_HOME);
    }
  }
}