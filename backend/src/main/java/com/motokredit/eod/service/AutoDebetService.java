package com.motokredit.eod.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.domain.Product;
import com.motokredit.master.domain.ProductCoaPair;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import com.motokredit.master.repo.ProductRepository;
import com.motokredit.master.service.ProdukService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Section 4B.2 — Langkah AUTO DEBET di dalam EOD (+ engine bersama Manual Debet).
 *
 * <p>Promote BEFOREDUE→DUE bila tgl_jto ≤ D; potong saldo titipan OVERDUE→DUE/PARTIAL; urutan
 * P/B/D dari master kolek (KOL CIF — nilai denormalisasi sebelum update EOD hari ini). Jurnal GL
 * AUTO_DEBET_POKOK/BUNGA/DENDA dipost per komponen per baris alokasi (COA Master Produk).
 */
@Service
public class AutoDebetService {

  private static final short KOL_DEFAULT = 1;

  /** Prefix keterangan jurnal EOD auto debet (historis: "Auto debet …"). */
  public static final String KET_PREFIX_AUTO = "Auto debet";

  /** Prefix keterangan jurnal Manual Debet Angsuran. */
  public static final String KET_PREFIX_MANUAL = "Manual Debet";

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final KolektibilitasRepository kolekRepository;
  private final AutoDebetAllocationRepository allocationRepository;
  private final ProductRepository productRepository;
  private final JurnalService jurnalService;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final CabangTrxJurnalService cabangTrxJurnalService;

  public AutoDebetService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      InstallmentScheduleRepository scheduleRepository,
      KolektibilitasRepository kolekRepository,
      AutoDebetAllocationRepository allocationRepository,
      ProductRepository productRepository,
      JurnalService jurnalService,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      CabangTrxJurnalService cabangTrxJurnalService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.scheduleRepository = scheduleRepository;
    this.kolekRepository = kolekRepository;
    this.allocationRepository = allocationRepository;
    this.productRepository = productRepository;
    this.jurnalService = jurnalService;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
  }

  public record Result(
      int contractsProcessed,
      int contractsSkippedNoTitipan,
      int allocations,
      BigDecimal totalPotong,
      List<AutoDebetAllocation> pendingAllocations) {

    public String stepsToken() {
      return "AUTO_DEBET=OK contracts="
          + contractsProcessed
          + " skipTitipan="
          + contractsSkippedNoTitipan
          + " allocs="
          + allocations
          + " total="
          + totalPotong.toPlainString();
    }
  }

  /**
   * Hasil pemotongan baris terpilih terhadap titipan. Entitas jadwal/balance dimutasi; caller
   * persist. Alokasi belum punya eod_run_id.
   */
  public record DebitOutcome(
      BigDecimal saldoTitipanSesudah,
      BigDecimal totalPotong,
      List<AutoDebetAllocation> allocations) {}

  /**
   * Jalankan auto debet untuk semua kontrak ACTIVE pada tanggal bisnis D.
   * Alokasi dikembalikan tanpa eod_run_id — caller set + persist setelah EodRun tersimpan.
   * Jurnal GL dipost selama run (sebelum cek neraca EOD), eodRunId jurnal = null.
   */
  public Result run(LocalDate businessDate) {
    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    int processed = 0;
    int skipped = 0;
    BigDecimal totalPotong = BigDecimal.ZERO;
    List<AutoDebetAllocation> allAllocs = new ArrayList<>();

    for (LoanContract loan : active) {
      ContractBalance balance = balanceRepository.findById(loan.getId()).orElse(null);
      if (balance == null) {
        continue;
      }
      if (nz(balance.getSaldoTitipan()).compareTo(BigDecimal.ZERO) <= 0) {
        skipped++;
        continue;
      }

      List<InstallmentSchedule> rows =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
      promoteDue(rows, businessDate);

      List<InstallmentSchedule> eligible = eligibleSorted(rows);
      if (eligible.isEmpty()) {
        scheduleRepository.saveAll(rows);
        continue;
      }

      DebitOutcome outcome =
          debitSelectedRows(
              businessDate,
              loan,
              balance,
              eligible,
              AutoDebetAllocation.SUMBER_AUTO_DEBET,
              KET_PREFIX_AUTO,
              null);

      balance.setSaldoTitipan(outcome.saldoTitipanSesudah());
      balance.touchUpdatedAt();
      balanceRepository.save(balance);
      scheduleRepository.saveAll(rows);

      if (!outcome.allocations().isEmpty()) {
        processed++;
        allAllocs.addAll(outcome.allocations());
        totalPotong = totalPotong.add(outcome.totalPotong());
      }
    }

    return new Result(processed, skipped, allAllocs.size(), totalPotong, allAllocs);
  }

  public void persistAllocations(Long eodRunId, Result result) {
    if (result == null || result.pendingAllocations().isEmpty()) {
      return;
    }
    for (AutoDebetAllocation a : result.pendingAllocations()) {
      a.setEodRunId(eodRunId);
    }
    allocationRepository.saveAll(result.pendingAllocations());
  }

  /**
   * Potong baris angsuran terpilih (sudah diurut {@link #eligibleSorted}) terhadap running
   * titipan — engine ekonomi bersama EOD Auto Debet dan Manual Debet.
   *
   * <p>Mutasi: sisa P/B/D + status baris, {@code saldo_berjalan} (pokok), tidak menyimpan entity.
   * Jurnal dipost segera. {@code eod_run_id} alokasi tidak di-set.
   */
  public DebitOutcome debitSelectedRows(
      LocalDate businessDate,
      LoanContract loan,
      ContractBalance balance,
      List<InstallmentSchedule> selectedEligible,
      String sumber,
      String journalKetPrefix,
      String allocKeterangan) {
    return debitSelectedRows(
        businessDate,
        loan,
        balance,
        selectedEligible,
        sumber,
        journalKetPrefix,
        allocKeterangan,
        null);
  }

  /**
   * Sama engine {@link #debitSelectedRows(LocalDate, LoanContract, ContractBalance, List, String,
   * String, String)} dengan {@code createdByUserId} untuk atribut jurnal (Manual Debet). EOD
   * tetap pass null → SISTEM.
   */
  public DebitOutcome debitSelectedRows(
      LocalDate businessDate,
      LoanContract loan,
      ContractBalance balance,
      List<InstallmentSchedule> selectedEligible,
      String sumber,
      String journalKetPrefix,
      String allocKeterangan,
      Long createdByUserId) {
    short kol = loan.getKolCif() != null ? loan.getKolCif() : KOL_DEFAULT;
    String urutan = requireUrutan(kol);
    BigDecimal saldo = nz(balance.getSaldoTitipan());
    List<AutoDebetAllocation> loanAllocs = new ArrayList<>();
    BigDecimal totalPotong = BigDecimal.ZERO;
    Product product = null;

    for (InstallmentSchedule row : selectedEligible) {
      if (saldo.compareTo(BigDecimal.ZERO) <= 0) {
        break;
      }
      if (!hasOutstanding(row)) {
        continue;
      }

      BigDecimal sebelum = saldo;
      String statusSebelum = row.getStatus();
      BigDecimal potongP = BigDecimal.ZERO;
      BigDecimal potongB = BigDecimal.ZERO;
      BigDecimal potongD = BigDecimal.ZERO;

      for (char comp : parseUrutan(urutan)) {
        if (saldo.compareTo(BigDecimal.ZERO) <= 0) {
          break;
        }
        if (comp == 'P') {
          BigDecimal take = min(saldo, nz(row.getSisaPokok()));
          if (take.compareTo(BigDecimal.ZERO) > 0) {
            row.setSisaPokok(row.getSisaPokok().subtract(take));
            saldo = saldo.subtract(take);
            potongP = potongP.add(take);
            balance.setSaldoBerjalan(nz(balance.getSaldoBerjalan()).subtract(take));
          }
        } else if (comp == 'B') {
          BigDecimal take = min(saldo, nz(row.getSisaBunga()));
          if (take.compareTo(BigDecimal.ZERO) > 0) {
            row.setSisaBunga(row.getSisaBunga().subtract(take));
            saldo = saldo.subtract(take);
            potongB = potongB.add(take);
          }
        } else if (comp == 'D') {
          BigDecimal take = min(saldo, nz(row.getDenda()));
          if (take.compareTo(BigDecimal.ZERO) > 0) {
            row.setDenda(row.getDenda().subtract(take));
            saldo = saldo.subtract(take);
            potongD = potongD.add(take);
          }
        }
      }

      BigDecimal rowTotal = potongP.add(potongB).add(potongD);
      if (rowTotal.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }

      String statusSesudah = resolveStatusAfter(row);
      row.setStatus(statusSesudah);

      AutoDebetAllocation alloc = new AutoDebetAllocation();
      alloc.setBusinessDate(businessDate);
      alloc.setLoanContractId(loan.getId());
      alloc.setInstallmentScheduleId(row.getId());
      alloc.setNoAngsuran(row.getNoAngsuran());
      alloc.setKolSaatItu(kol);
      alloc.setUrutanPemotongan(urutan);
      alloc.setPotongPokok(potongP);
      alloc.setPotongBunga(potongB);
      alloc.setPotongDenda(potongD);
      alloc.setTotalPotong(rowTotal);
      alloc.setSaldoTitipanSebelum(sebelum);
      alloc.setSaldoTitipanSesudah(saldo);
      alloc.setStatusBarisSebelum(statusSebelum);
      alloc.setStatusBarisSesudah(statusSesudah);
      alloc.setSumber(sumber);
      if (allocKeterangan != null && !allocKeterangan.isBlank()) {
        alloc.setKeterangan(allocKeterangan);
      } else {
        String prefix =
            journalKetPrefix == null || journalKetPrefix.isBlank()
                ? KET_PREFIX_AUTO
                : journalKetPrefix;
        alloc.setKeterangan(
            prefix
                + " angsuran ke-"
                + row.getNoAngsuran()
                + " "
                + jurnalKeteranganHelper.kreditAnDebitur(loan));
      }
      loanAllocs.add(alloc);
      totalPotong = totalPotong.add(rowTotal);

      if (product == null) {
        product = requireProduct(loan.getProductId());
      }
      postJournalsForAllocation(
          businessDate, loan, product, alloc, journalKetPrefix, createdByUserId);
    }

    return new DebitOutcome(saldo, totalPotong, loanAllocs);
  }

  /**
   * Post 0..3 pasangan jurnal per baris alokasi. Gate COA hanya untuk komponen yang
   * terpotong; pesan gagal mengandung {@link ProdukService#MSG_COA_BELUM_DIATUR}.
   */
  public void postJournalsForAllocation(
      LocalDate businessDate,
      LoanContract loan,
      Product product,
      AutoDebetAllocation alloc,
      String journalKetPrefix) {
    postJournalsForAllocation(businessDate, loan, product, alloc, journalKetPrefix, null);
  }

  public void postJournalsForAllocation(
      LocalDate businessDate,
      LoanContract loan,
      Product product,
      AutoDebetAllocation alloc,
      String journalKetPrefix,
      Long createdByUserId) {
    BigDecimal potongP = nz(alloc.getPotongPokok());
    BigDecimal potongB = nz(alloc.getPotongBunga());
    BigDecimal potongD = nz(alloc.getPotongDenda());

    if (potongP.compareTo(BigDecimal.ZERO) > 0 && !product.isPokokCoaLengkap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ProdukService.MSG_COA_BELUM_DIATUR);
    }
    if (potongB.compareTo(BigDecimal.ZERO) > 0 && !product.isBungaCoaLengkap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ProdukService.MSG_COA_BELUM_DIATUR);
    }
    if (potongD.compareTo(BigDecimal.ZERO) > 0 && !product.isDendaCoaLengkap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ProdukService.MSG_COA_BELUM_DIATUR);
    }

    // Pokok: reverse arah drop (= ProductPelunasanCoaBundle.pokokBayar())
    ProductCoaPair pokokBayar =
        new ProductCoaPair(product.getPokokCoaDebitId(), product.getPokokCoaCreditId()).reverse();
    ProductCoaPair bungaBayar =
        new ProductCoaPair(product.getBungaCoaDebitId(), product.getBungaCoaCreditId());
    ProductCoaPair dendaBayar =
        new ProductCoaPair(product.getDendaCoaDebitId(), product.getDendaCoaCreditId());

    String an = jurnalKeteranganHelper.kreditAnDebitur(loan);
    int n = alloc.getNoAngsuran();
    Long scheduleId = alloc.getInstallmentScheduleId();
    String prefix =
        journalKetPrefix == null || journalKetPrefix.isBlank() ? KET_PREFIX_AUTO : journalKetPrefix;
    // PHASE 15.15 — COA Produk/Master Kredit: tag cabang kontrak (Cabang §15.2).
    String kodeCabangKontrak = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    cabangTrxJurnalService.assertCabangSiapUntukTag(kodeCabangKontrak);

    postKomponen(
        businessDate,
        JournalEventTypes.AUTO_DEBET_POKOK,
        prefix + " pokok angsuran ke-" + n + " " + an,
        pokokBayar,
        potongP,
        scheduleId,
        loan.getId(),
        createdByUserId,
        kodeCabangKontrak);
    postKomponen(
        businessDate,
        JournalEventTypes.AUTO_DEBET_BUNGA,
        prefix + " bunga angsuran ke-" + n + " " + an,
        bungaBayar,
        potongB,
        scheduleId,
        loan.getId(),
        createdByUserId,
        kodeCabangKontrak);
    postKomponen(
        businessDate,
        JournalEventTypes.AUTO_DEBET_DENDA,
        prefix + " denda angsuran ke-" + n + " " + an,
        dendaBayar,
        potongD,
        scheduleId,
        loan.getId(),
        createdByUserId,
        kodeCabangKontrak);
  }

  private void postKomponen(
      LocalDate tgl,
      String eventType,
      String ket,
      ProductCoaPair pair,
      BigDecimal nominal,
      Long sourceId,
      Long loanId,
      Long createdByUserId,
      String kodeCabangKontrak) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    jurnalService.postPair(
        tgl,
        eventType,
        ket,
        null,
        pair.coaDebitId(),
        pair.coaCreditId(),
        nominal,
        JournalEventTypes.SRC_AUTO_DEBET,
        sourceId,
        loanId,
        null,
        createdByUserId,
        null,
        false,
        kodeCabangKontrak);
  }

  private Product requireProduct(Long productId) {
    if (productId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ProdukService.MSG_COA_BELUM_DIATUR);
    }
    return productRepository
        .findById(productId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, "Produk tidak ditemukan."));
  }

  /** Promote BEFOREDUE→DUE bila {@code tgl_jto ≤ businessDate}. Tidak persist. @return jumlah baris yang di-promote. */
  public int promoteDue(List<InstallmentSchedule> rows, LocalDate businessDate) {
    int n = 0;
    for (InstallmentSchedule row : rows) {
      if (InstallmentStatus.PAID.equals(row.getStatus())) {
        continue;
      }
      if (InstallmentStatus.BEFOREDUE.equals(row.getStatus())
          && !row.getTglJatuhTempo().isAfter(businessDate)) {
        row.setStatus(InstallmentStatus.DUE);
        n++;
      }
    }
    return n;
  }

  /**
   * Urutan eligible: OVERDUE dulu, lalu DUE/PARTIAL by JTO / hari tunggak / noAngsuran. Digunakan
   * ulang oleh Manual Debet (contiguity + potong).
   */
  public List<InstallmentSchedule> eligibleSorted(List<InstallmentSchedule> rows) {
    return rows.stream()
        .filter(this::isEligible)
        .sorted(
            Comparator
                // OVERDUE dulu (0), lalu DUE + PARTIAL (1)
                .comparingInt((InstallmentSchedule r) -> InstallmentStatus.OVERDUE.equals(r.getStatus()) ? 0 : 1)
                // Di bucket OVERDUE: JTO paling awal, lalu hari tunggak terbanyak
                .thenComparing(InstallmentSchedule::getTglJatuhTempo)
                .thenComparing(Comparator.comparingInt(InstallmentSchedule::getHariTunggak).reversed())
                .thenComparingInt(InstallmentSchedule::getNoAngsuran))
        .toList();
  }

  public boolean isEligible(InstallmentSchedule row) {
    if (InstallmentStatus.PAID.equals(row.getStatus())
        || InstallmentStatus.BEFOREDUE.equals(row.getStatus())) {
      return false;
    }
    if (!(InstallmentStatus.OVERDUE.equals(row.getStatus())
        || InstallmentStatus.DUE.equals(row.getStatus())
        || InstallmentStatus.PARTIAL.equals(row.getStatus()))) {
      return false;
    }
    return hasOutstanding(row);
  }

  public boolean hasOutstanding(InstallmentSchedule row) {
    return nz(row.getSisaPokok()).compareTo(BigDecimal.ZERO) > 0
        || nz(row.getSisaBunga()).compareTo(BigDecimal.ZERO) > 0
        || nz(row.getDenda()).compareTo(BigDecimal.ZERO) > 0;
  }

  public BigDecimal outstandingTotal(InstallmentSchedule row) {
    return nz(row.getSisaPokok()).add(nz(row.getSisaBunga())).add(nz(row.getDenda()));
  }

  public String resolveStatusAfter(InstallmentSchedule row) {
    return hasOutstanding(row) ? InstallmentStatus.PARTIAL : InstallmentStatus.PAID;
  }

  public String requireUrutan(short kol) {
    Kolektibilitas k =
        kolekRepository
            .findById(kol)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "Master kolektibilitas KOL " + kol + " belum di-seed."));
    String urutan = k.getUrutanPemotongan();
    if (urutan == null || urutan.isBlank()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY,
          "Urutan pemotongan KOL " + kol + " belum diatur.");
    }
    return urutan.trim().toUpperCase(Locale.ROOT);
  }

  /** Parse "P-B-D" → ['P','B','D']. */
  static char[] parseUrutan(String urutan) {
    String[] parts = urutan.split("-");
    if (parts.length != 3) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY, "Urutan pemotongan tidak valid: " + urutan);
    }
    char[] out = new char[3];
    for (int i = 0; i < 3; i++) {
      String p = parts[i].trim();
      if (p.length() != 1 || ("PBD".indexOf(p.charAt(0)) < 0)) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_ENTITY, "Urutan pemotongan tidak valid: " + urutan);
      }
      out[i] = p.charAt(0);
    }
    return out;
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private static BigDecimal min(BigDecimal a, BigDecimal b) {
    return a.compareTo(b) <= 0 ? a : b;
  }
}
