package com.motokredit.accounting.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.service.JurnalService.MultiLineSpec;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.cabang.service.RakGateService;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.master.coa.domain.ChartOfAccount;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PHASE 13.x — Resolve jurnal teller × cabang (Cabang §13). Service khusus agar pola
 * same/lintas + RAK tidak menyebar ke overload {@link JurnalService#postPair}. Persistensi
 * tetap lewat {@link JurnalService#postMulti}.
 *
 * <p>Patokan Setoran/Penarikan: home poster × cabang norek (Cabang §13.1–§13.2).
 */
@Service
public class CabangTrxJurnalService {

  private final JurnalService jurnalService;
  private final MasterCabangService masterCabangService;
  private final RakGateService rakGateService;

  public CabangTrxJurnalService(
      JurnalService jurnalService,
      MasterCabangService masterCabangService,
      RakGateService rakGateService) {
    this.jurnalService = jurnalService;
    this.masterCabangService = masterCabangService;
    this.rakGateService = rakGateService;
  }

  /** Resolve {@code kode_cabang} norek: kontrak → fallback pusat {@code 001}. */
  public String resolveKodeCabangNorek(LoanContract loan) {
    if (loan == null) {
      return MasterCabangService.KODE_PUSAT;
    }
    String kode = loan.getKodeCabang();
    if (kode == null || kode.isBlank()) {
      return MasterCabangService.KODE_PUSAT;
    }
    return kode.trim();
  }

  public String resolveHomePoster(UserAccount poster) {
    if (poster == null || poster.getHomeBranch() == null || poster.getHomeBranch().isBlank()) {
      return MasterCabangService.KODE_PUSAT;
    }
    return poster.getHomeBranch().trim();
  }

  /**
   * Gate cabang yang akan bertag jurnal harus AKTIF (Cabang §1 no.19). RAK lengkap untuk unit
   * aktif tetap ditangani {@link JurnalService} / {@link RakGateService}.
   */
  public void assertCabangSiapUntukTag(String... kodeCabang) {
    if (kodeCabang == null) {
      return;
    }
    for (String kode : kodeCabang) {
      if (kode == null || kode.isBlank()) {
        continue;
      }
      masterCabangService.assertAktifUntukJurnal(kode.trim());
    }
  }

  /**
   * Bangun baris Setoran TUNAI/TRANSFER (Cabang §13.1). Same-office = 2 baris; lintas = 4 + RAK
   * (kantor kas Cr passiva home; kantor norek Dr aktiva norek).
   */
  @Transactional(readOnly = true)
  public List<MultiLineSpec> buildSetoranLines(
      String homeCabang,
      String norekCabang,
      Long coaKasAtauBankId,
      Long coaTitipanId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser) {
    BigDecimal amt = normalizePositive(nominal);
    String home = requireKode(homeCabang, "Home cabang poster");
    String norek = requireKode(norekCabang, "Cabang norek");
    if (coaKasAtauBankId == null || coaTitipanId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
    }
    assertCabangSiapUntukTag(home, norek);

    List<MultiLineSpec> lines = new ArrayList<>(4);
    if (home.equals(norek)) {
      lines.add(spec(coaKasAtauBankId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, home));
      lines.add(spec(coaTitipanId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, home));
      return lines;
    }

    ChartOfAccount rakPassivaHome = rakGateService.requireRakPassiva(home);
    ChartOfAccount rakAktivaNorek = rakGateService.requireRakAktiva(norek);
    lines.add(spec(coaKasAtauBankId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, home));
    lines.add(
        spec(
            rakPassivaHome.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            home));
    lines.add(
        spec(
            rakAktivaNorek.getId(),
            JournalLine.SIDE_DEBET,
            amt,
            keteranganSistem,
            keteranganUser,
            norek));
    lines.add(spec(coaTitipanId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, norek));
    return lines;
  }

  /**
   * Bangun baris Penarikan = kebalikan Setoran (Cabang §13.2). Disiapkan di service yang sama
   * agar 13.2 hanya wiring menu.
   */
  @Transactional(readOnly = true)
  public List<MultiLineSpec> buildPenarikanLines(
      String homeCabang,
      String norekCabang,
      Long coaKasAtauBankId,
      Long coaTitipanId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser) {
    BigDecimal amt = normalizePositive(nominal);
    String home = requireKode(homeCabang, "Home cabang poster");
    String norek = requireKode(norekCabang, "Cabang norek");
    if (coaKasAtauBankId == null || coaTitipanId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
    }
    assertCabangSiapUntukTag(home, norek);

    List<MultiLineSpec> lines = new ArrayList<>(4);
    if (home.equals(norek)) {
      lines.add(spec(coaTitipanId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, home));
      lines.add(spec(coaKasAtauBankId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, home));
      return lines;
    }

    ChartOfAccount rakAktivaNorek = rakGateService.requireRakAktiva(norek);
    ChartOfAccount rakPassivaHome = rakGateService.requireRakPassiva(home);
    lines.add(spec(coaTitipanId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, norek));
    lines.add(
        spec(
            rakAktivaNorek.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            norek));
    lines.add(
        spec(
            rakPassivaHome.getId(),
            JournalLine.SIDE_DEBET,
            amt,
            keteranganSistem,
            keteranganUser,
            home));
    lines.add(spec(coaKasAtauBankId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, home));
    return lines;
  }

  @Transactional
  public JournalEntry postSetoran(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganUser,
      String homeCabang,
      String norekCabang,
      Long coaKasAtauBankId,
      Long coaTitipanId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long createdByUserId,
      Long authorizedByUserId) {
    List<MultiLineSpec> lines =
        buildSetoranLines(
            homeCabang,
            norekCabang,
            coaKasAtauBankId,
            coaTitipanId,
            nominal,
            keteranganSistem,
            keteranganUser);
    return jurnalService.postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganUser,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        homeCabang);
  }

  /**
   * Bangun baris Pemindahbukuan titipan (Cabang §13.3). Patokan HANYA cabang norek sumber ×
   * tujuan — home teller tidak menambah baris/tag. Same = 2 (allow same leaf); lintas = 4 + RAK
   * (sumber Cr passiva; tujuan Dr aktiva).
   */
  @Transactional(readOnly = true)
  public List<MultiLineSpec> buildPemindahbukuanLines(
      String sumberCabang,
      String tujuanCabang,
      Long coaTitipanId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser) {
    BigDecimal amt = normalizePositive(nominal);
    String sumber = requireKode(sumberCabang, "Cabang norek sumber");
    String tujuan = requireKode(tujuanCabang, "Cabang norek tujuan");
    if (coaTitipanId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
    }
    assertCabangSiapUntukTag(sumber, tujuan);

    List<MultiLineSpec> lines = new ArrayList<>(4);
    if (sumber.equals(tujuan)) {
      lines.add(spec(coaTitipanId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, sumber));
      lines.add(spec(coaTitipanId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, tujuan));
      return lines;
    }

    ChartOfAccount rakPassivaSumber = rakGateService.requireRakPassiva(sumber);
    ChartOfAccount rakAktivaTujuan = rakGateService.requireRakAktiva(tujuan);
    lines.add(spec(coaTitipanId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, sumber));
    lines.add(
        spec(
            rakPassivaSumber.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            sumber));
    lines.add(
        spec(
            rakAktivaTujuan.getId(),
            JournalLine.SIDE_DEBET,
            amt,
            keteranganSistem,
            keteranganUser,
            tujuan));
    lines.add(spec(coaTitipanId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, tujuan));
    return lines;
  }

  /**
   * Pendapatan (Cabang §13.4): Dr uang/titipan @ {@code uangCabang}, Cr pendapatan @ {@code
   * pendCabang}. Lintas: uang Cr RAK passiva; pendapatan Dr RAK aktiva.
   */
  @Transactional(readOnly = true)
  public List<MultiLineSpec> buildPendapatanLines(
      String uangCabang,
      String pendCabang,
      Long coaUangId,
      Long coaPendapatanId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser) {
    BigDecimal amt = normalizePositive(nominal);
    String uang = requireKode(uangCabang, "Cabang sisi uang");
    String pend = requireKode(pendCabang, "Cabang pendapatan");
    if (coaUangId == null || coaPendapatanId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
    }
    assertCabangSiapUntukTag(uang, pend);

    List<MultiLineSpec> lines = new ArrayList<>(4);
    if (uang.equals(pend)) {
      lines.add(spec(coaUangId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, uang));
      lines.add(
          spec(coaPendapatanId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, pend));
      return lines;
    }

    ChartOfAccount rakPassivaUang = rakGateService.requireRakPassiva(uang);
    ChartOfAccount rakAktivaPend = rakGateService.requireRakAktiva(pend);
    lines.add(spec(coaUangId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, uang));
    lines.add(
        spec(
            rakPassivaUang.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            uang));
    lines.add(
        spec(
            rakAktivaPend.getId(),
            JournalLine.SIDE_DEBET,
            amt,
            keteranganSistem,
            keteranganUser,
            pend));
    lines.add(
        spec(coaPendapatanId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, pend));
    return lines;
  }

  /**
   * Biaya (Cabang §13.5): Dr biaya @ {@code bebanCabang}, Cr uang/titipan @ {@code uangCabang}.
   * Lintas: beban Cr RAK passiva; uang Dr RAK aktiva.
   */
  @Transactional(readOnly = true)
  public List<MultiLineSpec> buildBiayaLines(
      String uangCabang,
      String bebanCabang,
      Long coaUangId,
      Long coaBiayaId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser) {
    BigDecimal amt = normalizePositive(nominal);
    String uang = requireKode(uangCabang, "Cabang sisi uang");
    String beban = requireKode(bebanCabang, "Cabang biaya");
    if (coaUangId == null || coaBiayaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
    }
    assertCabangSiapUntukTag(uang, beban);

    List<MultiLineSpec> lines = new ArrayList<>(4);
    if (uang.equals(beban)) {
      lines.add(spec(coaBiayaId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, beban));
      lines.add(spec(coaUangId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, uang));
      return lines;
    }

    ChartOfAccount rakPassivaBeban = rakGateService.requireRakPassiva(beban);
    ChartOfAccount rakAktivaUang = rakGateService.requireRakAktiva(uang);
    lines.add(spec(coaBiayaId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, beban));
    lines.add(
        spec(
            rakPassivaBeban.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            beban));
    lines.add(
        spec(
            rakAktivaUang.getId(),
            JournalLine.SIDE_DEBET,
            amt,
            keteranganSistem,
            keteranganUser,
            uang));
    lines.add(spec(coaUangId, JournalLine.SIDE_KREDIT, amt, keteranganSistem, keteranganUser, uang));
    return lines;
  }

  @Transactional
  public JournalEntry postPendapatan(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganUser,
      String uangCabang,
      String pendCabang,
      Long coaUangId,
      Long coaPendapatanId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long createdByUserId,
      Long authorizedByUserId) {
    List<MultiLineSpec> lines =
        buildPendapatanLines(
            uangCabang,
            pendCabang,
            coaUangId,
            coaPendapatanId,
            nominal,
            keteranganSistem,
            keteranganUser);
    return jurnalService.postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganUser,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        uangCabang);
  }

  @Transactional
  public JournalEntry postBiaya(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganUser,
      String uangCabang,
      String bebanCabang,
      Long coaUangId,
      Long coaBiayaId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long createdByUserId,
      Long authorizedByUserId) {
    List<MultiLineSpec> lines =
        buildBiayaLines(
            uangCabang,
            bebanCabang,
            coaUangId,
            coaBiayaId,
            nominal,
            keteranganSistem,
            keteranganUser);
    return jurnalService.postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganUser,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        uangCabang);
  }

  @Transactional
  public JournalEntry postPemindahbukuan(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganUser,
      String sumberCabang,
      String tujuanCabang,
      Long coaTitipanId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long createdByUserId,
      Long authorizedByUserId) {
    List<MultiLineSpec> lines =
        buildPemindahbukuanLines(
            sumberCabang, tujuanCabang, coaTitipanId, nominal, keteranganSistem, keteranganUser);
    return jurnalService.postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganUser,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        sumberCabang);
  }

  /**
   * Ledger Lokal (Cabang §13.6): sisip RAK net-per-cabang agar tiap slice cabang seimbang.
   * Urutan keluaran = blok per cabang (urutan kemunculan pertama di baris user) supaya
   * konsolidasi terbaca sebagai pasangan Dr–Cr beruntun: neto>0 → baris user lalu Cr RAK
   * passiva; neto<0 → Dr RAK aktiva lalu baris user. Satu cabang semua baris → tanpa RAK.
   */
  @Transactional(readOnly = true)
  public List<MultiLineSpec> augmentWithNetRakPerCabang(List<MultiLineSpec> userLines) {
    if (userLines == null || userLines.isEmpty()) {
      return List.of();
    }
    Map<String, List<MultiLineSpec>> linesByCabang = new LinkedHashMap<>();
    for (MultiLineSpec spec : userLines) {
      String tag = requireKode(spec.kodeCabang(), "Cabang baris jurnal");
      linesByCabang.computeIfAbsent(tag, k -> new ArrayList<>()).add(spec);
    }
    if (linesByCabang.size() <= 1) {
      return new ArrayList<>(userLines);
    }

    Map<String, BigDecimal> netByCabang = new LinkedHashMap<>();
    for (Map.Entry<String, List<MultiLineSpec>> e : linesByCabang.entrySet()) {
      String tag = e.getKey();
      assertCabangSiapUntukTag(tag);
      BigDecimal net = BigDecimal.ZERO;
      for (MultiLineSpec spec : e.getValue()) {
        String side = normalizeJournalSide(spec.side());
        BigDecimal amt = normalizePositive(spec.nominal());
        if (JournalLine.SIDE_DEBET.equals(side)) {
          net = net.add(amt);
        } else {
          net = net.subtract(amt);
        }
      }
      netByCabang.put(tag, net);
    }

    String ketSys = userLines.get(0).keteranganSistem();
    String ketUser = userLines.get(0).keteranganUser();
    List<MultiLineSpec> result = new ArrayList<>(userLines.size() + linesByCabang.size());
    for (Map.Entry<String, List<MultiLineSpec>> e : linesByCabang.entrySet()) {
      String cabang = e.getKey();
      List<MultiLineSpec> cabangLines = e.getValue();
      BigDecimal net = netByCabang.get(cabang).setScale(2, RoundingMode.HALF_UP);
      if (net.compareTo(BigDecimal.ZERO) < 0) {
        BigDecimal abs = net.abs();
        ChartOfAccount rakAktiva = rakGateService.requireRakAktiva(cabang);
        result.add(spec(rakAktiva.getId(), JournalLine.SIDE_DEBET, abs, ketSys, ketUser, cabang));
        result.addAll(cabangLines);
      } else if (net.compareTo(BigDecimal.ZERO) > 0) {
        result.addAll(cabangLines);
        BigDecimal abs = net.abs();
        ChartOfAccount rakPassiva = rakGateService.requireRakPassiva(cabang);
        result.add(
            spec(rakPassiva.getId(), JournalLine.SIDE_KREDIT, abs, ketSys, ketUser, cabang));
      } else {
        result.addAll(cabangLines);
      }
    }
    return result;
  }

  /** Post Ledger Lokal multi-line: augment RAK net-per-cabang lalu {@link JurnalService#postMulti}. */
  /**
   * Reversal (Cabang §13.7): flip Dr↔Cr, nominal & {@code kode_cabang} sama — tidak hitung ulang
   * dari Master Transaksi.
   */
  @Transactional(readOnly = true)
  public List<MultiLineSpec> buildReversalMirrorLines(
      List<MultiLineSpec> originalLines, String keteranganSistem, String keteranganUser) {
    if (originalLines == null || originalLines.isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Baris jurnal asal kosong; tidak bisa mirror reversal.");
    }
    List<MultiLineSpec> flipped = new ArrayList<>(originalLines.size());
    for (MultiLineSpec line : originalLines) {
      if (line == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Baris jurnal tidak valid.");
      }
      String tag = line.kodeCabang();
      if (tag != null && !tag.isBlank()) {
        assertCabangSiapUntukTag(tag.trim());
      }
      flipped.add(
          spec(
              line.coaId(),
              flipJournalSide(line.side()),
              line.nominal(),
              keteranganSistem,
              keteranganUser,
              tag));
    }
    return flipped;
  }

  /** Post reversal mirror — baris sudah ter-flip atau asli (akan di-flip di sini). */
  @Transactional
  public JournalEntry postReversalMirror(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganUser,
      List<MultiLineSpec> originalLines,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long createdByUserId,
      Long authorizedByUserId) {
    List<MultiLineSpec> lines = buildReversalMirrorLines(originalLines, keteranganSistem, keteranganUser);
    return jurnalService.postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganUser,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        MasterCabangService.KODE_PUSAT);
  }

  private static String flipJournalSide(String side) {
    String s = normalizeJournalSide(side);
    if (JournalLine.SIDE_DEBET.equals(s)) {
      return JournalLine.SIDE_KREDIT;
    }
    return JournalLine.SIDE_DEBET;
  }

  @Transactional
  public JournalEntry postLedgerLokal(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganUser,
      List<MultiLineSpec> userLines,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long createdByUserId,
      Long authorizedByUserId) {
    List<MultiLineSpec> lines = augmentWithNetRakPerCabang(userLines);
    return jurnalService.postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganUser,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        MasterCabangService.KODE_PUSAT);
  }

  private static String normalizeJournalSide(String side) {
    if (side == null || side.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Sisi baris jurnal wajib (D atau C).");
    }
    String s = side.trim().toUpperCase();
    if (JournalLine.SIDE_DEBET.equals(s) || JournalLine.SIDE_KREDIT.equals(s)) {
      return s;
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, "Sisi baris jurnal harus D atau C.");
  }

  @Transactional
  public JournalEntry postPenarikan(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganUser,
      String homeCabang,
      String norekCabang,
      Long coaKasAtauBankId,
      Long coaTitipanId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long createdByUserId,
      Long authorizedByUserId) {
    List<MultiLineSpec> lines =
        buildPenarikanLines(
            homeCabang,
            norekCabang,
            coaKasAtauBankId,
            coaTitipanId,
            nominal,
            keteranganSistem,
            keteranganUser);
    return jurnalService.postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganUser,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        homeCabang);
  }

  private static MultiLineSpec spec(
      Long coaId,
      String side,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser,
      String kodeCabang) {
    return new MultiLineSpec(coaId, side, nominal, keteranganSistem, keteranganUser, kodeCabang);
  }

  private static String requireKode(String kode, String label) {
    if (kode == null || kode.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, label + " wajib diisi.");
    }
    return kode.trim();
  }

  private static BigDecimal normalizePositive(BigDecimal nominal) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, JurnalService.MSG_NOMINAL_INVALID);
    }
    BigDecimal amt = nominal.setScale(2, RoundingMode.HALF_UP);
    if (amt.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, JurnalService.MSG_NOMINAL_INVALID);
    }
    return amt;
  }

  /** True jika lintas cabang (butuh 4 baris + RAK). */
  public static boolean isLintas(String home, String norek) {
    return !Objects.equals(
        home == null ? null : home.trim(), norek == null ? null : norek.trim());
  }
}
