package com.motokredit.transaksi.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanPersediaanResponse;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.web.dto.TransaksiReversalKomplemenResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Undo komplemen Ledger Lokal saat reverse. Jejak posting baru disimpan di baris ledger
 * ({@code persediaanId}, flag buka/tutup/penempatan/pencairan, norek, {@code rincianAbaId}, jenis
 * ABA). Data lama tanpa jejak hanya di-reverse jika state sebelum unik.
 *
 * <p>Reverse pembukaan/penempatan: rekening/deposito jadi {@code NONAKTIF} (bukan dihapus), sesuai
 * keputusan ABA Phase R2.
 */
@Service
public class TransaksiLedgerLokalReversalKomplemenService {

  public static final String MSG_JEJAK_JUAL_TIDAK_CUKUP =
      "Tidak dapat di-reversal: jejak penjualan kendaraan tidak cukup sehingga unit tidak dapat dipastikan.";
  public static final String MSG_UNIT_TIDAK_TERJUAL =
      "Tidak dapat di-reversal: unit kendaraan tidak berstatus TERJUAL atau sudah ada perubahan setelah penjualan.";
  public static final String MSG_JEJAK_ABA_TIDAK_CUKUP =
      "Tidak dapat di-reversal: jejak komplemen rekening ABA tidak cukup untuk mengembalikan state sebelum posting.";
  public static final String MSG_MUTASI_LANJUTAN =
      "Tidak dapat di-reversal karena rekening ABA sudah punya mutasi lanjutan. Reverse dulu transaksi lanjutan.";
  public static final String MSG_PEMBUKAAN_TIDAK_AKTIF =
      "Tidak dapat di-reversal: rekening yang dibuka transaksi ini sudah tidak aktif.";
  public static final String MSG_PENUTUPAN_ADA_AKTIF_BARU =
      "Tidak dapat di-reversal: sudah ada rekening aktif baru pada COA yang sama.";
  public static final String MSG_DEPOSITO_SUDAH_DICAIRKAN =
      "Tidak dapat di-reversal: deposito penempatan ini sudah dicairkan. Reverse pencairan terlebih dahulu.";
  public static final String MSG_DEPOSITO_BUKAN_NONAKTIF =
      "Tidak dapat di-reversal: deposito pencairan tidak dalam status nonaktif.";

  private final TransaksiLedgerLokalLineRepository lineRepository;
  private final TransaksiPersediaanRepository persediaanRepository;
  private final RincianAbaService rincianAbaService;
  private final MasterPembukuanService masterPembukuanService;
  private final CoaService coaService;

  public TransaksiLedgerLokalReversalKomplemenService(
      TransaksiLedgerLokalLineRepository lineRepository,
      TransaksiPersediaanRepository persediaanRepository,
      RincianAbaService rincianAbaService,
      MasterPembukuanService masterPembukuanService,
      CoaService coaService) {
    this.lineRepository = lineRepository;
    this.persediaanRepository = persediaanRepository;
    this.rincianAbaService = rincianAbaService;
    this.masterPembukuanService = masterPembukuanService;
    this.coaService = coaService;
  }

  /** Lookup / gate: null jika komplemen aman di-undo. */
  @Transactional(readOnly = true)
  public String alasanTidakDapatDiundo(TransaksiLedgerLokal ledger) {
    try {
      resolvePlan(ledger);
      return null;
    } catch (ApiException ex) {
      return ex.getMessage();
    }
  }

  /**
   * Undo semua komplemen posting ini. Gagal = lempar error sebelum jurnal lawan. Mengembalikan COA
   * demand yang ditutup agar nominal di-sync setelah jurnal.
   */
  @Transactional
  public List<Long> undo(TransaksiLedgerLokal ledger, Long actorUserId) {
    UndoPlan plan = resolvePlan(ledger);
    for (Long persediaanId : plan.persediaanIds()) {
      TransaksiPersediaan unit =
          persediaanRepository
              .findById(persediaanId)
              .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_UNIT_TIDAK_TERJUAL));
      if (!PersediaanStatus.TERJUAL.equals(unit.getStatus())) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_UNIT_TIDAK_TERJUAL);
      }
      unit.setStatus(PersediaanStatus.AKTIF);
      unit.touchUpdatedAt();
      persediaanRepository.save(unit);
    }
    for (RincianAba row : plan.pembukaan()) {
      rincianAbaService.nonaktifkanPembukaanDariReversal(row, actorUserId);
    }
    for (RincianAba row : plan.penutupan()) {
      rincianAbaService.aktifkanKembaliDariReversalPenutupan(row, actorUserId);
    }
    for (RincianAba row : plan.penempatan()) {
      rincianAbaService.nonaktifkanDepositoDariReversal(row, actorUserId);
    }
    for (RincianAba row : plan.pencairan()) {
      rincianAbaService.aktifkanDepositoDariReversal(row, actorUserId);
    }
    return plan.coaTutupDemand();
  }

  /** Preview komplemen ledger tanpa mengubah state. */
  @Transactional(readOnly = true)
  public List<TransaksiReversalKomplemenResponse> previewKomplemen(TransaksiLedgerLokal ledger) {
    List<TransaksiReversalKomplemenResponse> out = new ArrayList<>();
    if (ledger == null || ledger.getId() == null) {
      return out;
    }
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Status ledger", ledger.getStatus(), TransaksiLedgerLokal.STATUS_REVERSED));
    List<TransaksiLedgerLokalLine> lines =
        lineRepository.findByLedgerIdOrderByLineNoAsc(ledger.getId());
    if (lines == null) {
      return out;
    }
    for (TransaksiLedgerLokalLine line : lines) {
      if (line.getPersediaanId() != null) {
        TransaksiPersediaan unit = persediaanRepository.findById(line.getPersediaanId()).orElse(null);
        String now = unit == null ? "tidak ditemukan" : unit.getStatus();
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Unit persediaan #" + line.getPersediaanId(), now, PersediaanStatus.AKTIF));
      }
      if (line.isPembukaanRekening()) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Rekening ABA dibuka " + norekOf(line), "AKTIF", "NONAKTIF"));
      }
      if (line.isPenutupanRekening()) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Rekening ABA ditutup " + norekOf(line), "NONAKTIF", "AKTIF"));
      }
      if (line.isPenempatanDeposito()) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Deposito ditempatkan " + norekOf(line), "AKTIF", "NONAKTIF"));
      }
      if (line.isPencairanDeposito()) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Deposito dicairkan " + norekOf(line), "NONAKTIF", "AKTIF"));
      }
    }
    return out;
  }

  private static String norekOf(TransaksiLedgerLokalLine line) {
    if (line.getNomorRekening() != null && !line.getNomorRekening().isBlank()) {
      return line.getNomorRekening().trim();
    }
    if (line.getRincianAbaId() != null) {
      return "#" + line.getRincianAbaId();
    }
    return "baris " + line.getLineNo();
  }

  /** Spek: nominal rekening yang dibuka-kembali di-sync dari saldo COA setelah jurnal lawan. */
  @Transactional
  public void syncNominalSetelahJurnal(List<Long> coaTutupDemand) {
    if (coaTutupDemand == null) {
      return;
    }
    for (Long coaId : coaTutupDemand) {
      rincianAbaService.syncNominalFromCoaSaldo(coaId);
    }
  }

  private UndoPlan resolvePlan(TransaksiLedgerLokal ledger) {
    if (ledger == null || ledger.getId() == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Ledger Lokal sumber tidak ditemukan.");
    }
    List<TransaksiLedgerLokalLine> lines =
        lineRepository.findByLedgerIdOrderByLineNoAsc(ledger.getId());
    if (ledger.isKomplemenJejakTersimpan()) {
      return planFromJejak(ledger, lines);
    }
    return planFromDataLama(ledger, lines);
  }

  private UndoPlan planFromJejak(TransaksiLedgerLokal ledger, List<TransaksiLedgerLokalLine> lines) {
    List<Long> persediaanIds = new ArrayList<>();
    List<RincianAba> pembukaan = new ArrayList<>();
    List<RincianAba> penutupan = new ArrayList<>();
    List<RincianAba> penempatan = new ArrayList<>();
    List<RincianAba> pencairan = new ArrayList<>();
    List<Long> coaTutup = new ArrayList<>();
    Set<Long> seenUnit = new HashSet<>();

    for (TransaksiLedgerLokalLine line : lines) {
      if (line.getPersediaanId() != null) {
        requireUnitSiapUndoJual(line.getPersediaanId());
        if (!seenUnit.add(line.getPersediaanId())) {
          throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_JUAL_TIDAK_CUKUP);
        }
        persediaanIds.add(line.getPersediaanId());
      } else if (isKreditPersediaanKendaraan(line)) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_JUAL_TIDAK_CUKUP);
      }

      if (line.isPembukaanRekening()) {
        RincianAba row = requireAbaJejak(line);
        requirePembukaanMasihBisaUndo(ledger, row);
        pembukaan.add(row);
      }
      if (line.isPenutupanRekening()) {
        RincianAba row = requireAbaJejak(line);
        requirePenutupanMasihBisaUndo(row);
        penutupan.add(row);
        coaTutup.add(row.getCoaId());
      }
      if (line.isPenempatanDeposito()) {
        RincianAba row = requireAbaJejak(line);
        requirePenempatanMasihBisaUndo(row);
        penempatan.add(row);
      }
      if (line.isPencairanDeposito()) {
        RincianAba row = requireAbaJejak(line);
        requirePencairanMasihBisaUndo(row);
        pencairan.add(row);
      }
    }
    return new UndoPlan(persediaanIds, pembukaan, penutupan, penempatan, pencairan, coaTutup);
  }

  private UndoPlan planFromDataLama(
      TransaksiLedgerLokal ledger, List<TransaksiLedgerLokalLine> lines) {
    List<Long> persediaanIds = resolveJualDataLama(lines);
    List<RincianAba> sourced = rincianAbaService.findByLedgerSource(ledger.getId());

    List<RincianAba> pembukaan = new ArrayList<>();
    List<RincianAba> penutupan = new ArrayList<>();
    List<RincianAba> penempatan = new ArrayList<>();
    List<RincianAba> pencairan = new ArrayList<>();
    List<Long> coaTutup = new ArrayList<>();

    for (RincianAba row : sourced) {
      if (RincianAbaJenis.DEPOSITO.equals(row.getJenis())) {
        if (row.isAktif()) {
          requirePenempatanMasihBisaUndo(row);
          penempatan.add(row);
        } else {
          requirePencairanMasihBisaUndo(row);
          pencairan.add(row);
        }
      } else if (isDemand(row.getJenis())) {
        if (row.isAktif()) {
          requirePembukaanMasihBisaUndo(ledger, row);
          pembukaan.add(row);
        } else {
          requirePenutupanMasihBisaUndo(row);
          penutupan.add(row);
          coaTutup.add(row.getCoaId());
        }
      }
    }

    assertDataLamaAbaLengkap(ledger, lines, sourced, pembukaan, penutupan, penempatan, pencairan);
    return new UndoPlan(persediaanIds, pembukaan, penutupan, penempatan, pencairan, coaTutup);
  }

  /**
   * Data lama jual: unit unik dari COA baris + nominal (= harga buku) + status TERJUAL. Lebih dari
   * satu kandidat atau nol kandidat → tolak.
   */
  private List<Long> resolveJualDataLama(List<TransaksiLedgerLokalLine> lines) {
    List<Long> ids = new ArrayList<>();
    Set<Long> claimed = new HashSet<>();
    for (TransaksiLedgerLokalLine line : lines) {
      if (!isKreditPersediaanKendaraan(line)) {
        continue;
      }
      List<TransaksiPersediaan> candidates =
          persediaanRepository.findByJenisAndStatusAndCoaDebetIdAndHarga(
              PersediaanJenis.KENDARAAN.name(),
              PersediaanStatus.TERJUAL,
              line.getCoaId(),
              line.getNominal());
      List<TransaksiPersediaan> unik = new ArrayList<>();
      for (TransaksiPersediaan unit : candidates) {
        if (unit.getId() != null && !claimed.contains(unit.getId())) {
          unik.add(unit);
        }
      }
      if (unik.size() != 1) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_JUAL_TIDAK_CUKUP);
      }
      TransaksiPersediaan unit = unik.get(0);
      requireUnitSiapUndoJual(unit.getId());
      claimed.add(unit.getId());
      ids.add(unit.getId());
    }
    return ids;
  }

  /**
   * Jika baris data lama menyentuh leaf ABA tetapi source_txn tidak menjelaskan komplemen secara
   * unik, tolak. Mutasi murni (rekening sudah ada, source tetap pembukaan lama) boleh lewat.
   */
  private void assertDataLamaAbaLengkap(
      TransaksiLedgerLokal ledger,
      List<TransaksiLedgerLokalLine> lines,
      List<RincianAba> sourced,
      List<RincianAba> pembukaan,
      List<RincianAba> penutupan,
      List<RincianAba> penempatan,
      List<RincianAba> pencairan) {
    int sourcedDemandOpen = pembukaan.size();
    int sourcedDemandClose = penutupan.size();
    int sourcedDepOpen = penempatan.size();
    int sourcedDepClose = pencairan.size();
    int sourcedTotal = sourced.size();
    if (sourcedDemandOpen + sourcedDemandClose + sourcedDepOpen + sourcedDepClose != sourcedTotal) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }

    for (TransaksiLedgerLokalLine line : lines) {
      String demandJenis = rincianAbaService.resolveDemandJenis(line.getCoaId());
      boolean deposito = rincianAbaService.isLeafUnderDeposito(line.getCoaId());
      if (demandJenis == null && !deposito) {
        continue;
      }
      boolean debit = TransaksiLedgerLokalLine.SIDE_DEBET.equals(line.getSide());
      if (demandJenis != null && debit) {
        RincianAba aktif = rincianAbaService.findAktifDemand(line.getCoaId(), demandJenis);
        boolean explainedOpen =
            pembukaan.stream().anyMatch(r -> Objects.equals(r.getCoaId(), line.getCoaId()));
        if (explainedOpen) {
          continue;
        }
        if (aktif == null) {
          throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
        }
        if (isSourceLedger(aktif, ledger.getId())) {
          throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
        }
        // Mutasi pada rekening yang sudah ada.
      } else if (demandJenis != null) {
        boolean explainedClose =
            penutupan.stream().anyMatch(r -> Objects.equals(r.getCoaId(), line.getCoaId()));
        if (explainedClose) {
          continue;
        }
        RincianAba aktif = rincianAbaService.findAktifDemand(line.getCoaId(), demandJenis);
        if (aktif == null) {
          throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
        }
      } else if (deposito && debit) {
        long openOnCoa =
            penempatan.stream().filter(r -> Objects.equals(r.getCoaId(), line.getCoaId())).count();
        if (openOnCoa == 0) {
          throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
        }
      } else if (deposito) {
        long closeOnCoa =
            pencairan.stream().filter(r -> Objects.equals(r.getCoaId(), line.getCoaId())).count();
        if (closeOnCoa == 0) {
          throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
        }
      }
    }

    long demandDebitLines =
        lines.stream()
            .filter(l -> TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.getSide()))
            .filter(l -> rincianAbaService.resolveDemandJenis(l.getCoaId()) != null)
            .count();
    if (sourcedDemandOpen > demandDebitLines) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }
    long depositoDebitLines =
        lines.stream()
            .filter(l -> TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.getSide()))
            .filter(l -> rincianAbaService.isLeafUnderDeposito(l.getCoaId()))
            .count();
    long depositoKreditLines =
        lines.stream()
            .filter(l -> TransaksiLedgerLokalLine.SIDE_KREDIT.equals(l.getSide()))
            .filter(l -> rincianAbaService.isLeafUnderDeposito(l.getCoaId()))
            .count();
    if (sourcedDepOpen != depositoDebitLines && (sourcedDepOpen > 0 || depositoDebitLines > 0)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }
    if (sourcedDepClose != depositoKreditLines && (sourcedDepClose > 0 || depositoKreditLines > 0)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }
  }

  private void requireUnitSiapUndoJual(Long persediaanId) {
    TransaksiPersediaan unit =
        persediaanRepository
            .findById(persediaanId)
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_UNIT_TIDAK_TERJUAL));
    if (!PersediaanJenis.KENDARAAN.name().equals(unit.getJenis())
        || !PersediaanStatus.TERJUAL.equals(unit.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_UNIT_TIDAK_TERJUAL);
    }
  }

  private RincianAba requireAbaJejak(TransaksiLedgerLokalLine line) {
    if (line.getRincianAbaId() == null) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }
    RincianAba row = rincianAbaService.requireById(line.getRincianAbaId());
    if (line.getAbaJenis() != null && !line.getAbaJenis().equals(row.getJenis())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }
    if (line.getCoaId() != null && !line.getCoaId().equals(row.getCoaId())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }
    if (line.getNomorRekening() != null
        && row.getNomorRekening() != null
        && !line.getNomorRekening().equalsIgnoreCase(row.getNomorRekening())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_ABA_TIDAK_CUKUP);
    }
    return row;
  }

  private void requirePembukaanMasihBisaUndo(TransaksiLedgerLokal ledger, RincianAba row) {
    if (!row.isAktif()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PEMBUKAAN_TIDAK_AKTIF);
    }
    if (!lineRepository
        .findPostedLaterLinesOnCoa(row.getCoaId(), ledger.getId(), ledger.getCreatedAt())
        .isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_MUTASI_LANJUTAN);
    }
  }

  private void requirePenutupanMasihBisaUndo(RincianAba row) {
    if (row.isAktif()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Tidak dapat di-reversal: rekening penutupan sudah aktif.");
    }
    if (rincianAbaService.hasAktif(row.getCoaId(), row.getJenis())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PENUTUPAN_ADA_AKTIF_BARU);
    }
  }

  private void requirePenempatanMasihBisaUndo(RincianAba row) {
    if (!row.isAktif()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_DEPOSITO_SUDAH_DICAIRKAN);
    }
  }

  private void requirePencairanMasihBisaUndo(RincianAba row) {
    if (row.isAktif()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_DEPOSITO_BUKAN_NONAKTIF);
    }
    if (row.getNominal() == null || row.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Tidak dapat di-reversal: nominal Deposito semula tidak tersimpan.");
    }
  }

  private boolean isKreditPersediaanKendaraan(TransaksiLedgerLokalLine line) {
    if (line == null || !TransaksiLedgerLokalLine.SIDE_KREDIT.equals(line.getSide())) {
      return false;
    }
    return isLeafUnderPersediaanKendaraan(line.getCoaId());
  }

  private boolean isLeafUnderPersediaanKendaraan(Long leafId) {
    MasterPembukuanPersediaanResponse cfg = masterPembukuanService.getPersediaan();
    Long parentId = cfg == null ? null : cfg.kendaraanCoaId();
    if (leafId == null || parentId == null || Objects.equals(parentId, leafId)) {
      return false;
    }
    Set<Long> tree = coaService.collectSelfAndDescendantIds(parentId);
    return tree != null && tree.contains(leafId);
  }

  private static boolean isDemand(String jenis) {
    return RincianAbaJenis.TABUNGAN.equals(jenis) || RincianAbaJenis.GIRO.equals(jenis);
  }

  private static boolean isSourceLedger(RincianAba row, Long ledgerId) {
    return row != null
        && JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL.equals(row.getSourceTxnType())
        && Objects.equals(ledgerId, row.getSourceTxnId());
  }

  private record UndoPlan(
      List<Long> persediaanIds,
      List<RincianAba> pembukaan,
      List<RincianAba> penutupan,
      List<RincianAba> penempatan,
      List<RincianAba> pencairan,
      List<Long> coaTutupDemand) {
    UndoPlan {
      persediaanIds = List.copyOf(persediaanIds);
      pembukaan = List.copyOf(pembukaan);
      penutupan = List.copyOf(penutupan);
      penempatan = List.copyOf(penempatan);
      pencairan = List.copyOf(pencairan);
      coaTutupDemand = List.copyOf(new LinkedHashSet<>(coaTutupDemand));
    }
  }
}
