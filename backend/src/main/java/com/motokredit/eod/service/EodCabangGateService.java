package com.motokredit.eod.service;

import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.RakGateService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PHASE 12.3 — EOD Gate A/B/C (Cabang §13.12). Gate A = tag kosong; Gate B = neraca per cabang;
 * Gate C = konsolidasi (+ eliminasi RAK untuk residual tampilan; persamaan A=K+M tetap).
 */
@Service
public class EodCabangGateService {

  public static final String MSG_GATE_A_PREFIX = "Terdapat ";

  private final JournalLineRepository journalLineRepository;
  private final ChartOfAccountRepository coaRepository;
  private final MasterCabangRepository cabangRepository;
  private final RakGateService rakGateService;

  public EodCabangGateService(
      JournalLineRepository journalLineRepository,
      ChartOfAccountRepository coaRepository,
      MasterCabangRepository cabangRepository,
      RakGateService rakGateService) {
    this.journalLineRepository = journalLineRepository;
    this.coaRepository = coaRepository;
    this.cabangRepository = cabangRepository;
    this.rakGateService = rakGateService;
  }

  /** Pra-pipeline: ada baris tanpa tag di mana pun → gagal. */
  @Transactional(readOnly = true)
  public void requireGateA() {
    List<Object[]> rows = journalLineRepository.countUntaggedAndEarliestBusinessDate();
    if (rows == null || rows.isEmpty()) {
      return;
    }
    Object[] row = rows.get(0);
    long n = row[0] == null ? 0L : ((Number) row[0]).longValue();
    if (n <= 0) {
      return;
    }
    LocalDate earliest = row[1] instanceof LocalDate d ? d : null;
    String earliestText = earliest == null ? "-" : earliest.toString();
    throw new ApiException(
        HttpStatus.BAD_REQUEST,
        MSG_GATE_A_PREFIX
            + n
            + " jurnal tanpa kode cabang dari tanggal "
            + earliestText
            + ". Lengkapi tag sebelum EOD.");
  }

  /**
   * Pasca-pipeline: neraca per {@code kode_cabang} (slice tag). Tanpa {@code @Transactional} —
   * dipanggil di dalam {@code TransactionTemplate} EOD agar ApiException tidak menandai
   * rollback-only pada nested proxy lalu commit gagal.
   */
  public void requireGateB() {
    Map<String, Totals> byCabang = aggregateByCabang();
    // Unit yang pernah punya jurnal + semua unit aktif (0=0 OK)
    Set<String> keys = new TreeSet<>(byCabang.keySet());
    for (MasterCabang c : cabangRepository.findAllByOrderByKodeCabangAsc()) {
      if (c.isAktif()) {
        keys.add(c.getKodeCabang());
      }
    }
    for (String kode : keys) {
      Totals t = byCabang.getOrDefault(kode, Totals.zero());
      BigDecimal selisih = t.selisih();
      if (selisih.compareTo(BigDecimal.ZERO) != 0) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Neraca cabang "
                + kode
                + " tidak seimbang. Selisih="
                + selisih.toPlainString()
                + " (Aset="
                + t.aset.toPlainString()
                + " K+M="
                + t.kanan().toPlainString()
                + ").");
      }
    }
  }

  /** Pasca-pipeline: konsolidasi semua tag + eliminasi RAK (§4.2) lalu cek A=K+M. */
  public void requireGateC() {
    Map<Long, DebKre> byCoa = aggregateAllCoa();
    Map<Long, ChartOfAccount> coaById = loadCoaMap();

    BigDecimal aset = BigDecimal.ZERO;
    BigDecimal kewajiban = BigDecimal.ZERO;
    BigDecimal modal = BigDecimal.ZERO;
    BigDecimal pendapatan = BigDecimal.ZERO;
    BigDecimal beban = BigDecimal.ZERO;

    for (Map.Entry<Long, DebKre> e : byCoa.entrySet()) {
      ChartOfAccount c = coaById.get(e.getKey());
      if (c == null || c.getLevel() != 5) {
        continue;
      }
      char root = NeracaService.rootDigit(c.getKode());
      BigDecimal net = NeracaService.natureNet(root, e.getValue().debet, e.getValue().kredit);
      switch (root) {
        case '1' -> aset = aset.add(net);
        case '2' -> kewajiban = kewajiban.add(net);
        case '3' -> modal = modal.add(net);
        case '4' -> pendapatan = pendapatan.add(net);
        case '5' -> beban = beban.add(net);
        default -> {}
      }
    }

    // Eliminasi RAK: kurangi min(aktiva, passiva) dari kedua sisi per unit
    for (MasterCabang unit : cabangRepository.findAllByOrderByKodeCabangAsc()) {
      try {
        ChartOfAccount aktiva = rakGateService.requireRakAktiva(unit.getKodeCabang());
        ChartOfAccount passiva = rakGateService.requireRakPassiva(unit.getKodeCabang());
        DebKre da = byCoa.getOrDefault(aktiva.getId(), DebKre.zero());
        DebKre dp = byCoa.getOrDefault(passiva.getId(), DebKre.zero());
        BigDecimal netA = NeracaService.natureNet('1', da.debet, da.kredit);
        BigDecimal netP = NeracaService.natureNet('2', dp.debet, dp.kredit);
        if (netA.signum() < 0) {
          netA = BigDecimal.ZERO;
        }
        if (netP.signum() < 0) {
          netP = BigDecimal.ZERO;
        }
        BigDecimal elim = netA.min(netP);
        if (elim.signum() > 0) {
          aset = aset.subtract(elim);
          kewajiban = kewajiban.subtract(elim);
        }
      } catch (ApiException ignored) {
        // Unit tanpa pasangan RAK — sudah ditangani Gate RAK pra-pipeline
      }
    }

    BigDecimal modalEfektif = modal.add(pendapatan).subtract(beban);
    BigDecimal kanan = kewajiban.add(modalEfektif);
    BigDecimal selisih = aset.subtract(kanan);
    if (selisih.compareTo(BigDecimal.ZERO) != 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Neraca konsolidasi tidak seimbang (Gate C). Selisih="
              + selisih.toPlainString()
              + " Aset="
              + aset.toPlainString()
              + " K+M="
              + kanan.toPlainString()
              + ".");
    }
  }

  private Map<String, Totals> aggregateByCabang() {
    Map<Long, ChartOfAccount> coaById = loadCoaMap();
    Map<String, Totals> out = new HashMap<>();
    for (Object[] row : journalLineRepository.sumDebetKreditByCoaAndCabang()) {
      Long coaId = ((Number) row[0]).longValue();
      String kode = row[1] == null ? null : row[1].toString().trim();
      if (kode == null || kode.isEmpty()) {
        continue;
      }
      ChartOfAccount c = coaById.get(coaId);
      if (c == null || c.getLevel() != 5) {
        continue;
      }
      BigDecimal debet = toBd(row[2]);
      BigDecimal kredit = toBd(row[3]);
      char root = NeracaService.rootDigit(c.getKode());
      BigDecimal net = NeracaService.natureNet(root, debet, kredit);
      Totals t = out.computeIfAbsent(kode, k -> Totals.zero());
      switch (root) {
        case '1' -> t.aset = t.aset.add(net);
        case '2' -> t.kewajiban = t.kewajiban.add(net);
        case '3' -> t.modal = t.modal.add(net);
        case '4' -> t.pendapatan = t.pendapatan.add(net);
        case '5' -> t.beban = t.beban.add(net);
        default -> {}
      }
    }
    return out;
  }

  private Map<Long, DebKre> aggregateAllCoa() {
    Map<Long, DebKre> out = new HashMap<>();
    for (Object[] row : journalLineRepository.sumDebetKreditByCoaAndCabang()) {
      Long coaId = ((Number) row[0]).longValue();
      DebKre dk = out.computeIfAbsent(coaId, id -> DebKre.zero());
      dk.debet = dk.debet.add(toBd(row[2]));
      dk.kredit = dk.kredit.add(toBd(row[3]));
    }
    return out;
  }

  private Map<Long, ChartOfAccount> loadCoaMap() {
    Map<Long, ChartOfAccount> coaById = new HashMap<>();
    for (ChartOfAccount c : coaRepository.findAll()) {
      coaById.put(c.getId(), c);
    }
    return coaById;
  }

  private static BigDecimal toBd(Object v) {
    if (v == null) {
      return BigDecimal.ZERO;
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    return new BigDecimal(v.toString());
  }

  private static final class Totals {
    BigDecimal aset = BigDecimal.ZERO;
    BigDecimal kewajiban = BigDecimal.ZERO;
    BigDecimal modal = BigDecimal.ZERO;
    BigDecimal pendapatan = BigDecimal.ZERO;
    BigDecimal beban = BigDecimal.ZERO;

    static Totals zero() {
      return new Totals();
    }

    BigDecimal modalEfektif() {
      return modal.add(pendapatan).subtract(beban);
    }

    BigDecimal kanan() {
      return kewajiban.add(modalEfektif());
    }

    BigDecimal selisih() {
      return aset.subtract(kanan());
    }
  }

  private static final class DebKre {
    BigDecimal debet = BigDecimal.ZERO;
    BigDecimal kredit = BigDecimal.ZERO;

    static DebKre zero() {
      return new DebKre();
    }
  }
}
