package com.motokredit.eod.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddAmorLineRepository;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * EOD Pair 2 amortisasi flat Inventaris & BDD.
 *
 * <p>Urutan di {@link EodService}: setelah amortisasi biaya kredit (langkah 2), sebelum
 * tunggak/denda. Query baris jadwal {@code PENDING} dengan JT = tanggal bisnis D; post Pair 2 dari
 * snapshot header; tandai {@code POSTED}. Setelah baris BDD terakhir POSTED (tidak ada sisa
 * PENDING), header BDD → {@code SELESAI} + {@code tanggal_selesai} = tanggal bisnis. Inventaris
 * tidak di-flip di sini (penyelesaian manual). Idempotent via status PENDING → POSTED (+ EOD
 * SUCCESS lock per tanggal).
 */
@Service
public class AmortisasiInventarisBddService {

  private final TransaksiInventarisAmorLineRepository inventarisAmorLineRepository;
  private final TransaksiInventarisRepository inventarisRepository;
  private final TransaksiBddAmorLineRepository bddAmorLineRepository;
  private final TransaksiBddRepository bddRepository;
  private final JurnalService jurnalService;
  private final UserAccountRepository userAccountRepository;
  private final CabangTrxJurnalService cabangTrxJurnalService;

  public AmortisasiInventarisBddService(
      TransaksiInventarisAmorLineRepository inventarisAmorLineRepository,
      TransaksiInventarisRepository inventarisRepository,
      TransaksiBddAmorLineRepository bddAmorLineRepository,
      TransaksiBddRepository bddRepository,
      JurnalService jurnalService,
      UserAccountRepository userAccountRepository,
      CabangTrxJurnalService cabangTrxJurnalService) {
    this.inventarisAmorLineRepository = inventarisAmorLineRepository;
    this.inventarisRepository = inventarisRepository;
    this.bddAmorLineRepository = bddAmorLineRepository;
    this.bddRepository = bddRepository;
    this.jurnalService = jurnalService;
    this.userAccountRepository = userAccountRepository;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
  }

  public record Result(
      int inventarisPosted,
      int bddPosted,
      BigDecimal totalNominal,
      List<TransaksiInventarisAmorLine> inventarisLines,
      List<TransaksiBddAmorLine> bddLines) {

    public String stepsToken() {
      return "AMORT_INV_BDD=OK inv="
          + inventarisPosted
          + " bdd="
          + bddPosted
          + " total="
          + totalNominal.toPlainString();
    }
  }

  /**
   * Post Pair 2 untuk semua baris Inventaris/BDD dengan JT = {@code businessDate} dan status
   * PENDING (header harus AKTIF). {@code eod_run_id} diisi kemudian via {@link #persistPosted}.
   */
  public Result run(LocalDate businessDate) {
    List<TransaksiInventarisAmorLine> invPosted = new ArrayList<>();
    List<TransaksiBddAmorLine> bddPosted = new ArrayList<>();
    BigDecimal total = BigDecimal.ZERO;

    List<TransaksiInventarisAmorLine> invPending =
        inventarisAmorLineRepository.findByTglJatuhTempoAndStatusOrderByIdAsc(
            businessDate, AmorLineStatuses.PENDING);
    for (TransaksiInventarisAmorLine line : invPending) {
      TransaksiInventaris header =
          inventarisRepository
              .findById(line.getTransaksiInventarisId())
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.CONFLICT,
                          "Header Inventaris #"
                              + line.getTransaksiInventarisId()
                              + " tidak ditemukan untuk amortisasi."));
      if (!TransaksiAmorStatuses.AKTIF.equals(header.getStatus())) {
        continue;
      }
      BigDecimal nom = nz(line.getNominal());
      if (nom.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      String ref =
          header.getNomorInventaris() != null && !header.getNomorInventaris().isBlank()
              ? header.getNomorInventaris()
              : "#" + header.getId();
      String homeCabang = resolveHomeCabangByUserId(header.getUserTransaksiId());
      JournalEntry entry =
          jurnalService.postPair(
              businessDate,
              JournalEventTypes.INVENTARIS_AMORT,
              "Amortisasi Inventaris "
                  + ref
                  + " bulan#"
                  + line.getNoBulan(),
              null,
              header.getCoaPair2DebetId(),
              header.getCoaPair2KreditId(),
              nom,
              JournalEventTypes.SRC_INVENTARIS_AMOR_LINE,
              line.getId(),
              null,
              null,
              null,
              null,
              false,
              homeCabang);
      if (entry == null || entry.getId() == null) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Gagal posting jurnal amortisasi Inventaris line#" + line.getId() + ".");
      }
      line.setStatus(AmorLineStatuses.POSTED);
      line.setJournalEntryId(entry.getId());
      line.setPostedAt(Instant.now());
      inventarisAmorLineRepository.save(line);
      invPosted.add(line);
      total = total.add(nom);
    }

    List<TransaksiBddAmorLine> bddPending =
        bddAmorLineRepository.findByTglJatuhTempoAndStatusOrderByIdAsc(
            businessDate, AmorLineStatuses.PENDING);
    for (TransaksiBddAmorLine line : bddPending) {
      TransaksiBdd header =
          bddRepository
              .findById(line.getTransaksiBddId())
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.CONFLICT,
                          "Header BDD #"
                              + line.getTransaksiBddId()
                              + " tidak ditemukan untuk amortisasi."));
      if (!TransaksiAmorStatuses.AKTIF.equals(header.getStatus())) {
        continue;
      }
      BigDecimal nom = nz(line.getNominal());
      if (nom.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      String homeCabang = resolveHomeCabangByUserId(header.getUserTransaksiId());
      JournalEntry entry =
          jurnalService.postPair(
              businessDate,
              JournalEventTypes.BDD_AMORT,
              "Amortisasi BDD #" + header.getId() + " bulan#" + line.getNoBulan(),
              null,
              header.getCoaPair2DebetId(),
              header.getCoaPair2KreditId(),
              nom,
              JournalEventTypes.SRC_BDD_AMOR_LINE,
              line.getId(),
              null,
              null,
              null,
              null,
              false,
              homeCabang);
      if (entry == null || entry.getId() == null) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Gagal posting jurnal amortisasi BDD line#" + line.getId() + ".");
      }
      line.setStatus(AmorLineStatuses.POSTED);
      line.setJournalEntryId(entry.getId());
      line.setPostedAt(Instant.now());
      bddAmorLineRepository.save(line);
      bddPosted.add(line);
      total = total.add(nom);

      // Setelah amor terakhir POSTED: header BDD → SELESAI (tanpa tombol penyelesaian).
      if (!bddAmorLineRepository.existsByTransaksiBddIdAndStatus(
          header.getId(), AmorLineStatuses.PENDING)) {
        header.setStatus(TransaksiAmorStatuses.SELESAI);
        header.setTanggalSelesai(businessDate);
        header.touchUpdatedAt();
        bddRepository.save(header);
      }
    }

    return new Result(invPosted.size(), bddPosted.size(), total, invPosted, bddPosted);
  }

  /** Stamp {@code eod_run_id} setelah {@code EodRun} SUCCESS tersimpan (pola amortisasi biaya). */
  public void persistPosted(Long eodRunId, Result result) {
    if (result == null || eodRunId == null) {
      return;
    }
    if (result.inventarisLines() != null && !result.inventarisLines().isEmpty()) {
      for (TransaksiInventarisAmorLine line : result.inventarisLines()) {
        line.setEodRunId(eodRunId);
      }
      inventarisAmorLineRepository.saveAll(result.inventarisLines());
    }
    if (result.bddLines() != null && !result.bddLines().isEmpty()) {
      for (TransaksiBddAmorLine line : result.bddLines()) {
        line.setEodRunId(eodRunId);
      }
      bddAmorLineRepository.saveAll(result.bddLines());
    }
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  /** PHASE 15.15 — Pair 2 Inv/BDD EOD: tag home pengaju (selaras PHASE 13.12). */
  private String resolveHomeCabangByUserId(Long userTransaksiId) {
    UserAccount poster =
        userTransaksiId == null
            ? null
            : userAccountRepository.findById(userTransaksiId).orElse(null);
    String home = cabangTrxJurnalService.resolveHomePoster(poster);
    cabangTrxJurnalService.assertCabangSiapUntukTag(home);
    return home;
  }
}
