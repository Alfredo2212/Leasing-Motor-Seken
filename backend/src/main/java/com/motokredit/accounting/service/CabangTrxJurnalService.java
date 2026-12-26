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
   * lawan (kantor kas Cr passiva norek; kantor norek Dr aktiva home).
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

    ChartOfAccount rakPassivaLawan = rakGateService.requireRakPassiva(norek);
    ChartOfAccount rakAktivaLawan = rakGateService.requireRakAktiva(home);
    lines.add(spec(coaKasAtauBankId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, home));
    lines.add(
        spec(
            rakPassivaLawan.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            home));
    lines.add(
        spec(
            rakAktivaLawan.getId(),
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

    ChartOfAccount rakPassivaLawan = rakGateService.requireRakPassiva(home);
    ChartOfAccount rakAktivaLawan = rakGateService.requireRakAktiva(norek);
    lines.add(spec(coaTitipanId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, norek));
    lines.add(
        spec(
            rakPassivaLawan.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            norek));
    lines.add(
        spec(
            rakAktivaLawan.getId(),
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
   * lawan (sumber Cr passiva tujuan; tujuan Dr aktiva sumber).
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

    ChartOfAccount rakPassivaLawan = rakGateService.requireRakPassiva(tujuan);
    ChartOfAccount rakAktivaLawan = rakGateService.requireRakAktiva(sumber);
    lines.add(spec(coaTitipanId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, sumber));
    lines.add(
        spec(
            rakPassivaLawan.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            sumber));
    lines.add(
        spec(
            rakAktivaLawan.getId(),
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
   * pendCabang}. Lintas: uang Cr RAK passiva lawan; pendapatan Dr RAK aktiva lawan.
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

    ChartOfAccount rakPassivaLawan = rakGateService.requireRakPassiva(pend);
    ChartOfAccount rakAktivaLawan = rakGateService.requireRakAktiva(uang);
    lines.add(spec(coaUangId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, uang));
    lines.add(
        spec(
            rakPassivaLawan.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            uang));
    lines.add(
        spec(
            rakAktivaLawan.getId(),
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
   * Lintas: beban Cr RAK passiva lawan; uang Dr RAK aktiva lawan.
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

    ChartOfAccount rakPassivaLawan = rakGateService.requireRakPassiva(uang);
    ChartOfAccount rakAktivaLawan = rakGateService.requireRakAktiva(beban);
    lines.add(spec(coaBiayaId, JournalLine.SIDE_DEBET, amt, keteranganSistem, keteranganUser, beban));
    lines.add(
        spec(
            rakPassivaLawan.getId(),
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            beban));
    lines.add(
        spec(
            rakAktivaLawan.getId(),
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
   * Ledger Lokal (Cabang §13.6): sisip RAK pairwise lawan agar tiap slice cabang seimbang.
   * Urutan keluaran = blok per cabang (urutan kemunculan pertama di baris user): neto>0 →
   * baris user lalu Cr RAK passiva lawan; neto<0 → Dr RAK aktiva lawan lalu baris user.
   * Satu cabang semua baris → tanpa RAK. Debet RAK selalu 1xxxxx; kredit RAK selalu 2xxxxx.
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
      netByCabang.put(tag, net.setScale(2, RoundingMode.HALF_UP));
    }

    String ketSys = userLines.get(0).keteranganSistem();
    String ketUser = userLines.get(0).keteranganUser();
    Map<String, List<MultiLineSpec>> rakByCabang =
        buildPairwiseRakLines(netByCabang, ketSys, ketUser);

    List<MultiLineSpec> result = new ArrayList<>(userLines.size() + linesByCabang.size() * 2);
    for (Map.Entry<String, List<MultiLineSpec>> e : linesByCabang.entrySet()) {
      String cabang = e.getKey();
      List<MultiLineSpec> cabangLines = e.getValue();
      BigDecimal net = netByCabang.get(cabang);
      List<MultiLineSpec> rakLines = rakByCabang.getOrDefault(cabang, List.of());
      if (net.compareTo(BigDecimal.ZERO) < 0) {
        result.addAll(rakLines);
        result.addAll(cabangLines);
      } else if (net.compareTo(BigDecimal.ZERO) > 0) {
        result.addAll(cabangLines);
        result.addAll(rakLines);
      } else {
        result.addAll(cabangLines);
      }
    }
    return result;
  }

  /**
   * Cocokkan cabang neto>0 (Cr RAK passiva lawan) dengan cabang neto<0 (Dr RAK aktiva lawan)
   * secara greedy menurut urutan kemunculan.
   */
  private Map<String, List<MultiLineSpec>> buildPairwiseRakLines(
      Map<String, BigDecimal> netByCabang, String ketSys, String ketUser) {
    List<String> surplusCodes = new ArrayList<>();
    List<BigDecimal> surplusAmt = new ArrayList<>();
    List<String> deficitCodes = new ArrayList<>();
    List<BigDecimal> deficitAmt = new ArrayList<>();
    for (Map.Entry<String, BigDecimal> e : netByCabang.entrySet()) {
      BigDecimal net = e.getValue();
      if (net.compareTo(BigDecimal.ZERO) > 0) {
        surplusCodes.add(e.getKey());
        surplusAmt.add(net);
      } else if (net.compareTo(BigDecimal.ZERO) < 0) {
        deficitCodes.add(e.getKey());
        deficitAmt.add(net.abs());
      }
    }

    Map<String, List<MultiLineSpec>> rakByCabang = new LinkedHashMap<>();
    int i = 0;
    int j = 0;
    while (i < surplusCodes.size() && j < deficitCodes.size()) {
      BigDecimal take = surplusAmt.get(i).min(deficitAmt.get(j));
      String sumber = surplusCodes.get(i);
      String tujuan = deficitCodes.get(j);
      ChartOfAccount rakPassivaLawan = rakGateService.requireRakPassiva(tujuan);
      ChartOfAccount rakAktivaLawan = rakGateService.requireRakAktiva(sumber);
      rakByCabang
          .computeIfAbsent(sumber, k -> new ArrayList<>())
          .add(
              spec(
                  rakPassivaLawan.getId(),
                  JournalLine.SIDE_KREDIT,
                  take,
                  ketSys,
                  ketUser,
                  sumber));
      rakByCabang
          .computeIfAbsent(tujuan, k -> new ArrayList<>())
          .add(
              spec(
                  rakAktivaLawan.getId(),
                  JournalLine.SIDE_DEBET,
                  take,
                  ketSys,
                  ketUser,
                  tujuan));
      surplusAmt.set(i, surplusAmt.get(i).subtract(take));
      deficitAmt.set(j, deficitAmt.get(j).subtract(take));
      if (surplusAmt.get(i).compareTo(BigDecimal.ZERO) == 0) {
        i++;
      }
      if (deficitAmt.get(j).compareTo(BigDecimal.ZERO) == 0) {
        j++;
      }
    }
    if (i < surplusCodes.size() || j < deficitCodes.size()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jurnal Ledger Lokal tidak seimbang antar cabang.");
    }
    return rakByCabang;
  }

  /** Post Ledger Lokal multi-line: augment RAK pairwise lalu {@link JurnalService#postMulti}. */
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
