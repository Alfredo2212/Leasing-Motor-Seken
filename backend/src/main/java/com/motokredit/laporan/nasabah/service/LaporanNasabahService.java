package com.motokredit.laporan.nasabah.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.nasabah.repo.LaporanNasabahRepository;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahDetailResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahIdentitasDto;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahListResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahMutasiItemDto;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahMutasiResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahRekeningKreditDto;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.domain.Product;
import com.motokredit.master.repo.ProductRepository;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiExpense;
import com.motokredit.transaksi.domain.TransaksiIncome;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import com.motokredit.transaksi.service.TransaksiNoBuktiHelper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanNasabahService {

  private static final String SOURCE_JURNAL = "JURNAL";
  private static final String SOURCE_TELLER = "TELLER";
  private static final String SOURCE_AUTO_DEBET = "AUTO_DEBET";
  private static final String JENIS_TRANSFER_MASUK = "TRANSFER_MASUK";
  private static final String JENIS_TRANSFER_MASUK_REVERSAL = "TRANSFER_MASUK_REVERSAL";
  private static final String JENIS_AUTO_DEBET_POKOK = "AUTO_DEBET_POKOK";
  private static final String JENIS_AUTO_DEBET_BUNGA = "AUTO_DEBET_BUNGA";
  private static final String JENIS_AUTO_DEBET_DENDA = "AUTO_DEBET_DENDA";

  /**
   * Jurnal AUTO_DEBET_* (EOD Auto Debet + Manual Debet) sudah tampil lewat {@link
   * #loadAutoDebetDrafts}; skip di path titipan agar mutasi tidak dobel (SOURCE_JURNAL +
   * SOURCE_AUTO_DEBET).
   */
  private static final Set<String> AUTO_DEBET_JOURNAL_EVENTS =
      Set.of(
          JournalEventTypes.AUTO_DEBET_POKOK,
          JournalEventTypes.AUTO_DEBET_BUNGA,
          JournalEventTypes.AUTO_DEBET_DENDA);

  /** Histori penuh untuk running saldo yang klop; filter tanggal hanya memotong baris tampilan. */
  private static final LocalDate HIST_FROM = LocalDate.of(2000, 1, 1);

  private static final Set<String> TRANSFER_MASUK_STATUSES =
      Set.of(TransaksiTransfer.STATUS_POSTED, TransaksiTransfer.STATUS_REVERSED);

  private final LaporanNasabahRepository laporanNasabahRepository;
  private final DebiturRepository debiturRepository;
  private final LoanContractRepository loanContractRepository;
  private final ProductRepository productRepository;
  private final SystemDateService systemDateService;
  private final JournalEntryRepository journalEntryRepository;
  private final JournalLineRepository journalLineRepository;
  private final TransaksiTransferRepository transaksiTransferRepository;
  private final TransaksiReversalRepository transaksiReversalRepository;
  private final TransaksiDepositRepository transaksiDepositRepository;
  private final TransaksiWithdrawalRepository transaksiWithdrawalRepository;
  private final TransaksiIncomeRepository transaksiIncomeRepository;
  private final TransaksiExpenseRepository transaksiExpenseRepository;
  private final AutoDebetAllocationRepository autoDebetAllocationRepository;
  private final MasterTransaksiService masterTransaksiService;

  public LaporanNasabahService(
      LaporanNasabahRepository laporanNasabahRepository,
      DebiturRepository debiturRepository,
      LoanContractRepository loanContractRepository,
      ProductRepository productRepository,
      SystemDateService systemDateService,
      JournalEntryRepository journalEntryRepository,
      JournalLineRepository journalLineRepository,
      TransaksiTransferRepository transaksiTransferRepository,
      TransaksiReversalRepository transaksiReversalRepository,
      TransaksiDepositRepository transaksiDepositRepository,
      TransaksiWithdrawalRepository transaksiWithdrawalRepository,
      TransaksiIncomeRepository transaksiIncomeRepository,
      TransaksiExpenseRepository transaksiExpenseRepository,
      AutoDebetAllocationRepository autoDebetAllocationRepository,
      MasterTransaksiService masterTransaksiService) {
    this.laporanNasabahRepository = laporanNasabahRepository;
    this.debiturRepository = debiturRepository;
    this.loanContractRepository = loanContractRepository;
    this.productRepository = productRepository;
    this.systemDateService = systemDateService;
    this.journalEntryRepository = journalEntryRepository;
    this.journalLineRepository = journalLineRepository;
    this.transaksiTransferRepository = transaksiTransferRepository;
    this.transaksiReversalRepository = transaksiReversalRepository;
    this.transaksiDepositRepository = transaksiDepositRepository;
    this.transaksiWithdrawalRepository = transaksiWithdrawalRepository;
    this.transaksiIncomeRepository = transaksiIncomeRepository;
    this.transaksiExpenseRepository = transaksiExpenseRepository;
    this.autoDebetAllocationRepository = autoDebetAllocationRepository;
    this.masterTransaksiService = masterTransaksiService;
  }

  @Transactional(readOnly = true)
  public LaporanNasabahListResponse list(String q, Boolean aktif, Boolean hasRekening) {
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    var items =
        laporanNasabahRepository.findNasabahList(
            LoanContractStatus.DRAFT_INPUT, qBlank, like, aktif, hasRekening);
    return new LaporanNasabahListResponse(systemDateService.current(), items);
  }

  /**
   * Layer 2: identitas + daftar norek kredit ringan. Tidak mengekspos debitur DRAFT.
   */
  @Transactional(readOnly = true)
  public LaporanNasabahDetailResponse detail(Long debiturId) {
    Debitur d = requireCompleteDebitur(debiturId);

    List<LoanContract> loans =
        loadNonDraftLoans(debiturId).stream()
            .sorted(
                Comparator.comparing(
                        (LoanContract l) ->
                            l.getNomorRekeningKredit() == null ? "" : l.getNomorRekeningKredit())
                    .thenComparing(LoanContract::getId))
            .toList();

    Map<Long, Product> productsById = loadProducts(loans);

    List<LaporanNasabahRekeningKreditDto> rekening =
        loans.stream()
            .map(
                l -> {
                  Product p =
                      l.getProductId() == null ? null : productsById.get(l.getProductId());
                  return new LaporanNasabahRekeningKreditDto(
                      l.getId(),
                      l.getNomorRekeningKredit(),
                      l.getNomorKontrak(),
                      p == null ? null : p.getKode(),
                      p == null ? null : p.getNama(),
                      l.getStatus());
                })
            .toList();

    LaporanNasabahIdentitasDto identitas =
        new LaporanNasabahIdentitasDto(
            d.getCif(),
            d.getNik(),
            d.getNamaLengkap(),
            d.getNomorHandphone(),
            buildAlamatRingkas(d),
            d.isAktif(),
            d.getStatus());

    return new LaporanNasabahDetailResponse(
        systemDateService.current(), d.getId(), identitas, rekening);
  }

  /**
   * Mutasi saldo titipan per satu norek kredit.
   *
   * <h3>Sumber</h3>
   * Line jurnal pada COA Titipan Nasabah (atribusi {@code loanContractId} entry) + patch domain:
   * transfer masuk (tujuan), reversal transfer masuk (tujuan), auto debet P/B/D.
   *
   * <h3>Debet / Kredit</h3>
   * Statement: Kredit = titipan naik; Debet = titipan turun. Arah dari sisi line titipan (Cr→Kredit,
   * Dr→Debet), dengan pengecualian transfer same-COA, biaya via titipan (Cr journal tapi potong
   * nominatif), dan mirror-nya pada reversal biaya.
   *
   * <h3>Saldo</h3>
   * Running dari histori penuh norek (mulai 0 saat rekening lahir). Filter {@code from}/{@code to}
   * hanya memotong baris tampilan; nilai saldo tiap baris tetap posisi setelah transaksi itu agar
   * ending klop dengan saldo titipan rekening bila rentang mencakup seluruh histori. Baris pertama
   * = Saldo Awal (running sebelum {@code from}; 0 jika belum ada histori).
   */
  @Transactional(readOnly = true)
  public LaporanNasabahMutasiResponse mutasi(
      Long debiturId, LocalDate from, LocalDate to, String norek, Long loanContractId) {
    Debitur d = requireCompleteDebitur(debiturId);
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate rangeFrom = from != null ? from : tanggalSistem;
    LocalDate rangeTo = to != null ? to : tanggalSistem;
    if (rangeFrom.isAfter(rangeTo)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tanggal dari tidak boleh setelah tanggal sampai.");
    }

    List<LoanContract> loans = loadNonDraftLoans(debiturId);
    LoanContract scoped = requireSingleLoan(loans, norek, loanContractId);
    if (scoped == null) {
      return new LaporanNasabahMutasiResponse(
          tanggalSistem, d.getId(), rangeFrom, rangeTo, List.of());
    }

    Long titipanCoaId = masterTransaksiService.requireTitipanNasabahCoaId();
    Map<Long, String> norekByLoanId = Map.of(scoped.getId(), scoped.getNomorRekeningKredit());
    List<Long> loanIds = List.of(scoped.getId());

    List<DraftMutasi> drafts = new ArrayList<>();
    drafts.addAll(loadJurnalTitipanDrafts(loanIds, norekByLoanId, titipanCoaId, tanggalSistem));
    drafts.addAll(loadTransferMasukDrafts(loanIds, norekByLoanId, tanggalSistem));
    drafts.addAll(loadTransferMasukReversalDrafts(loanIds, norekByLoanId, tanggalSistem));
    drafts.addAll(loadAutoDebetDrafts(loanIds, norekByLoanId, tanggalSistem));

    drafts.sort(
        Comparator.comparing(DraftMutasi::tanggal)
            .thenComparing(draft -> draft.waktu() == null ? Instant.EPOCH : draft.waktu())
            .thenComparingInt(DraftMutasi::sourceOrder)
            .thenComparing(DraftMutasi::id));

    BigDecimal running = BigDecimal.ZERO;
    for (DraftMutasi draft : drafts) {
      if (!draft.tanggal().isBefore(rangeFrom)) {
        break;
      }
      running = running.add(draft.kredit()).subtract(draft.debet());
    }

    List<LaporanNasabahMutasiItemDto> items = new ArrayList<>();
    items.add(
        new LaporanNasabahMutasiItemDto(
            null,
            rangeFrom,
            null,
            null,
            "Saldo Awal",
            null,
            scoped.getNomorRekeningKredit(),
            scoped.getId(),
            null,
            null,
            null,
            LaporanNasabahMutasiItemDto.SOURCE_SALDO_AWAL,
            running));

    for (DraftMutasi draft : drafts) {
      if (draft.tanggal().isBefore(rangeFrom) || draft.tanggal().isAfter(rangeTo)) {
        continue;
      }
      running = running.add(draft.kredit()).subtract(draft.debet());
      items.add(
          new LaporanNasabahMutasiItemDto(
              draft.id(),
              draft.tanggal(),
              draft.waktu(),
              draft.noBukti(),
              draft.keteranganSistem(),
              draft.keteranganUser(),
              draft.norek(),
              draft.loanContractId(),
              draft.debet(),
              draft.kredit(),
              draft.nominal(),
              draft.source(),
              running));
    }

    return new LaporanNasabahMutasiResponse(
        tanggalSistem, d.getId(), rangeFrom, rangeTo, items);
  }

  private List<DraftMutasi> loadJurnalTitipanDrafts(
      List<Long> loanIds,
      Map<Long, String> norekByLoanId,
      Long titipanCoaId,
      LocalDate tanggalSistem) {
    List<JournalEntry> entries =
        journalEntryRepository
            .findByLoanContractIdInAndBusinessDateBetweenOrderByBusinessDateAscIdAsc(
                loanIds, HIST_FROM, tanggalSistem);
    Map<Long, List<JournalLine>> linesByEntry = loadLinesByEntry(entries);
    Map<Long, TransaksiReversal> reversalsById = loadReversalsForEntries(entries);
    Map<SourceKey, String> kodeBySource = loadKodeBySource(entries);

    List<DraftMutasi> drafts = new ArrayList<>();
    for (JournalEntry e : entries) {
      drafts.addAll(
          toTitipanJurnalDrafts(
              e,
              linesByEntry.getOrDefault(e.getId(), List.of()),
              norekByLoanId,
              reversalsById,
              kodeBySource,
              titipanCoaId));
    }
    return drafts;
  }

  private List<DraftMutasi> loadTransferMasukDrafts(
      List<Long> loanIds, Map<Long, String> norekByLoanId, LocalDate tanggalSistem) {
    List<TransaksiTransfer> transferMasuk =
        transaksiTransferRepository.findMasukByTujuanInAndDateBetweenAndStatusIn(
            loanIds, HIST_FROM, tanggalSistem, TRANSFER_MASUK_STATUSES);
    List<DraftMutasi> drafts = new ArrayList<>(transferMasuk.size());
    for (TransaksiTransfer t : transferMasuk) {
      drafts.add(toTransferMasukDraft(t, norekByLoanId));
    }
    return drafts;
  }

  private List<DraftMutasi> loadTransferMasukReversalDrafts(
      List<Long> loanIds, Map<Long, String> norekByLoanId, LocalDate tanggalSistem) {
    List<TransaksiTransfer> reversed =
        transaksiTransferRepository.findMasukByTujuanInAndDateBetweenAndStatusIn(
            loanIds,
            HIST_FROM,
            tanggalSistem,
            Set.of(TransaksiTransfer.STATUS_REVERSED));
    List<DraftMutasi> drafts = new ArrayList<>();
    for (TransaksiTransfer t : reversed) {
      TransaksiReversal rev =
          transaksiReversalRepository
              .findFirstBySourceTableAndSourceIdAndStatusOrderByIdDesc(
                  TransaksiReversal.SRC_TRANSFER, t.getId(), TransaksiReversal.STATUS_POSTED)
              .orElse(null);
      if (rev == null) {
        continue;
      }
      JournalEntry je =
          journalEntryRepository
              .findFirstBySourceTypeAndSourceIdOrderByIdAsc(
                  JournalEventTypes.SRC_TRANSAKSI_REVERSAL, rev.getId())
              .orElse(null);
      LocalDate tgl = je != null ? je.getBusinessDate() : t.getTanggalTransfer();
      if (tgl == null || tgl.isAfter(tanggalSistem)) {
        continue;
      }
      BigDecimal nominal = t.getNominal() == null ? BigDecimal.ZERO : t.getNominal();
      if (nominal.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      Instant waktu = rev.getCreatedAt() != null ? rev.getCreatedAt() : t.getCreatedAt();
      String noBukti =
          resolveNoBukti(
              rev.getKodeTransaksi(), JENIS_TRANSFER_MASUK_REVERSAL, waktu);
      String ketSistem =
          "Reversal transfer masuk dari "
              + (t.getNomorRekeningSumber() == null ? "-" : t.getNomorRekeningSumber());
      drafts.add(
          new DraftMutasi(
              rev.getId(),
              tgl,
              waktu,
              noBukti,
              JENIS_TRANSFER_MASUK_REVERSAL,
              ketSistem,
              null,
              norekByLoanId.get(t.getLoanContractIdTujuan()),
              t.getLoanContractIdTujuan(),
              nominal,
              BigDecimal.ZERO,
              nominal,
              SOURCE_TELLER,
              1));
    }
    return drafts;
  }

  private List<DraftMutasi> loadAutoDebetDrafts(
      List<Long> loanIds, Map<Long, String> norekByLoanId, LocalDate tanggalSistem) {
    List<AutoDebetAllocation> allocs =
        autoDebetAllocationRepository
            .findByLoanContractIdInAndBusinessDateBetweenOrderByBusinessDateAscIdAsc(
                loanIds, HIST_FROM, tanggalSistem);
    List<DraftMutasi> drafts = new ArrayList<>();
    for (AutoDebetAllocation a : allocs) {
      // Mutasi titipan dari alokasi (bukan jurnal) untuk AUTO_DEBET + MANUAL_DEBET —
      // jurnal AUTO_DEBET_* di-skip di toTitipanJurnalDrafts agar tidak dobel.
      // PELUNASAN_DIPERCEPAT tetap di-skip di sini (EARLY_PAYOFF_* journals hit titipan).
      String sumber = a.getSumber();
      boolean fromAlloc =
          AutoDebetAllocation.SUMBER_AUTO_DEBET.equals(sumber)
              || AutoDebetAllocation.SUMBER_MANUAL_DEBET.equals(sumber);
      if (!fromAlloc) {
        continue;
      }
      String norek = norekByLoanId.get(a.getLoanContractId());
      String baseKet =
          AutoDebetAllocation.SUMBER_MANUAL_DEBET.equals(sumber)
              ? "Manual Debet angsuran ke-" + a.getNoAngsuran()
              : "Auto debet angsuran ke-" + a.getNoAngsuran();
      addAutoDebetComponent(
          drafts,
          a,
          norek,
          JENIS_AUTO_DEBET_POKOK,
          a.getPotongPokok(),
          baseKet + " (pokok)",
          1);
      addAutoDebetComponent(
          drafts,
          a,
          norek,
          JENIS_AUTO_DEBET_BUNGA,
          a.getPotongBunga(),
          baseKet + " (bunga)",
          2);
      addAutoDebetComponent(
          drafts,
          a,
          norek,
          JENIS_AUTO_DEBET_DENDA,
          a.getPotongDenda(),
          baseKet + " (denda)",
          3);
    }
    return drafts;
  }

  private static void addAutoDebetComponent(
      List<DraftMutasi> drafts,
      AutoDebetAllocation a,
      String norek,
      String jenis,
      BigDecimal nominal,
      String keteranganSistem,
      int componentCode) {
    BigDecimal amt = nominal == null ? BigDecimal.ZERO : nominal;
    if (amt.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    long rowId = a.getId() * 10L + componentCode;
    Instant waktu = a.getCreatedAt();
    drafts.add(
        new DraftMutasi(
            rowId,
            a.getBusinessDate(),
            waktu,
            resolveNoBukti(null, jenis, waktu),
            jenis,
            keteranganSistem,
            null,
            norek,
            a.getLoanContractId(),
            amt,
            BigDecimal.ZERO,
            amt,
            SOURCE_AUTO_DEBET,
            2));
  }

  private List<DraftMutasi> toTitipanJurnalDrafts(
      JournalEntry e,
      List<JournalLine> lines,
      Map<Long, String> norekByLoanId,
      Map<Long, TransaksiReversal> reversalsById,
      Map<SourceKey, String> kodeBySource,
      Long titipanCoaId) {
    if (AUTO_DEBET_JOURNAL_EVENTS.contains(e.getEventType())) {
      return List.of();
    }

    List<JournalLine> titipanLines =
        lines.stream().filter(ln -> Objects.equals(ln.getCoaId(), titipanCoaId)).toList();
    if (titipanLines.isEmpty()) {
      return List.of();
    }

    boolean transferEvent = JournalEventTypes.TRANSAKSI_TRANSFER.equals(e.getEventType());
    boolean transferReversal = isTransferReversal(e, reversalsById);
    boolean expenseEvent = JournalEventTypes.TRANSAKSI_EXPENSE.equals(e.getEventType());
    boolean expenseReversal = isExpenseReversal(e, reversalsById);

    String resolvedKode =
        e.getSourceType() != null && e.getSourceId() != null
            ? kodeBySource.get(new SourceKey(e.getSourceType(), e.getSourceId()))
            : null;
    Instant waktu = e.getCreatedAt();
    String noBukti = resolveNoBukti(resolvedKode, e.getEventType(), waktu);
    String norek = norekByLoanId.get(e.getLoanContractId());

    List<DraftMutasi> drafts = new ArrayList<>();
    for (JournalLine ln : titipanLines) {
      BigDecimal amt = ln.getNominal() == null ? BigDecimal.ZERO : ln.getNominal();
      if (amt.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }

      // Transfer same-COA: jurnal di sumber memuat Dr+Cr; sumber hanya ambil Dr (keluar).
      if (transferEvent && !JournalLine.SIDE_DEBET.equals(ln.getSide())) {
        continue;
      }
      // Reversal transfer di sumber: hanya Cr (titipan sumber kembali naik).
      if (transferReversal && !JournalLine.SIDE_KREDIT.equals(ln.getSide())) {
        continue;
      }

      boolean kreditSide = JournalLine.SIDE_KREDIT.equals(ln.getSide());
      // Biaya channel titipan: jurnal Cr titipan, nominatif turun → statement Debet.
      if (expenseEvent) {
        kreditSide = false;
      }
      // Reversal biaya: jurnal Dr titipan setelah flip, nominatif naik → statement Kredit.
      if (expenseReversal) {
        kreditSide = true;
      }

      BigDecimal debet = kreditSide ? BigDecimal.ZERO : amt;
      BigDecimal kredit = kreditSide ? amt : BigDecimal.ZERO;
      String keteranganSistem =
          notBlank(ln.getKeteranganSistem())
              ? ln.getKeteranganSistem().trim()
              : blankToNull(e.getKeterangan());
      String keteranganUser =
          notBlank(ln.getKeteranganUser())
              ? ln.getKeteranganUser().trim()
              : blankToNull(e.getKeteranganTeller());
      drafts.add(
          new DraftMutasi(
              ln.getId(),
              e.getBusinessDate(),
              waktu,
              noBukti,
              e.getEventType(),
              keteranganSistem,
              keteranganUser,
              norek,
              e.getLoanContractId(),
              debet,
              kredit,
              amt,
              SOURCE_JURNAL,
              0));
    }
    return drafts;
  }

  private static boolean isTransferReversal(
      JournalEntry e, Map<Long, TransaksiReversal> reversalsById) {
    if (!JournalEventTypes.TRANSAKSI_REVERSAL.equals(e.getEventType())
        && !JournalEventTypes.SRC_TRANSAKSI_REVERSAL.equals(e.getSourceType())) {
      return false;
    }
    TransaksiReversal rev = reversalsById.get(e.getSourceId());
    return rev != null && TransaksiReversal.SRC_TRANSFER.equals(rev.getSourceTable());
  }

  private static boolean isExpenseReversal(
      JournalEntry e, Map<Long, TransaksiReversal> reversalsById) {
    if (!JournalEventTypes.TRANSAKSI_REVERSAL.equals(e.getEventType())
        && !JournalEventTypes.SRC_TRANSAKSI_REVERSAL.equals(e.getSourceType())) {
      return false;
    }
    TransaksiReversal rev = reversalsById.get(e.getSourceId());
    return rev != null && TransaksiReversal.SRC_EXPENSE.equals(rev.getSourceTable());
  }

  private static DraftMutasi toTransferMasukDraft(
      TransaksiTransfer t, Map<Long, String> norekByLoanId) {
    BigDecimal nominal = t.getNominal() == null ? BigDecimal.ZERO : t.getNominal();
    Instant waktu = t.getCreatedAt();
    String noBukti = resolveNoBukti(t.getKodeTransaksi(), JENIS_TRANSFER_MASUK, waktu);
    String ketSistem =
        "Transfer masuk dari "
            + (t.getNomorRekeningSumber() == null ? "-" : t.getNomorRekeningSumber());
    String ketUser = blankToNull(t.getKeterangan());

    return new DraftMutasi(
        t.getId(),
        t.getTanggalTransfer(),
        waktu,
        noBukti,
        JENIS_TRANSFER_MASUK,
        ketSistem,
        ketUser,
        norekByLoanId.get(t.getLoanContractIdTujuan()),
        t.getLoanContractIdTujuan(),
        BigDecimal.ZERO,
        nominal,
        nominal,
        SOURCE_TELLER,
        1);
  }

  private Debitur requireCompleteDebitur(Long debiturId) {
    Debitur d =
        debiturRepository
            .findById(debiturId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nasabah tidak ditemukan."));
    if ("DRAFT".equalsIgnoreCase(d.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nasabah draft tidak termasuk dalam laporan nasabah.");
    }
    return d;
  }

  private List<LoanContract> loadNonDraftLoans(Long debiturId) {
    return loanContractRepository.findByDebtorIdOrderByIdAsc(debiturId).stream()
        .filter(l -> !LoanContractStatus.DRAFT_INPUT.equals(l.getStatus()))
        .toList();
  }

  /**
   * Mutasi wajib satu norek. Tanpa filter → loanContractId terkecil. Dengan filter → tepat satu
   * kontrak.
   */
  private LoanContract requireSingleLoan(
      List<LoanContract> loans, String norek, Long loanContractId) {
    if (loans.isEmpty()) {
      return null;
    }
    String norekNeedle = norek == null ? null : norek.trim();
    boolean hasNorek = norekNeedle != null && !norekNeedle.isEmpty();
    boolean hasLoanId = loanContractId != null;

    if (!hasNorek && !hasLoanId) {
      return loans.stream()
          .min(Comparator.comparing(LoanContract::getId))
          .orElse(null);
    }

    if (hasNorek && hasLoanId) {
      LoanContract byId =
          loans.stream()
              .filter(l -> loanContractId.equals(l.getId()))
              .findFirst()
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.BAD_REQUEST,
                          "Rekening kredit tidak termasuk dalam nasabah ini."));
      if (byId.getNomorRekeningKredit() == null
          || !byId.getNomorRekeningKredit().equalsIgnoreCase(norekNeedle)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Parameter norek dan loanContractId tidak cocok.");
      }
      return byId;
    }

    if (hasLoanId) {
      return loans.stream()
          .filter(l -> loanContractId.equals(l.getId()))
          .findFirst()
          .orElseThrow(
              () ->
                  new ApiException(
                      HttpStatus.BAD_REQUEST,
                      "Rekening kredit tidak termasuk dalam nasabah ini."));
    }

    List<LoanContract> matched =
        loans.stream()
            .filter(
                l ->
                    l.getNomorRekeningKredit() != null
                        && l.getNomorRekeningKredit().equalsIgnoreCase(norekNeedle))
            .sorted(Comparator.comparing(LoanContract::getId))
            .toList();
    if (matched.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan untuk nasabah ini.");
    }
    return matched.get(0);
  }

  private Map<Long, List<JournalLine>> loadLinesByEntry(List<JournalEntry> entries) {
    if (entries.isEmpty()) {
      return Map.of();
    }
    List<Long> ids = entries.stream().map(JournalEntry::getId).toList();
    return journalLineRepository
        .findByJournalEntryIdInOrderByJournalEntryIdAscLineNoAsc(ids)
        .stream()
        .collect(Collectors.groupingBy(JournalLine::getJournalEntryId));
  }

  private Map<Long, TransaksiReversal> loadReversalsForEntries(List<JournalEntry> entries) {
    List<Long> revIds =
        entries.stream()
            .filter(e -> JournalEventTypes.SRC_TRANSAKSI_REVERSAL.equals(e.getSourceType()))
            .map(JournalEntry::getSourceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    if (revIds.isEmpty()) {
      return Map.of();
    }
    Map<Long, TransaksiReversal> map = new HashMap<>();
    for (TransaksiReversal r : transaksiReversalRepository.findAllById(revIds)) {
      map.put(r.getId(), r);
    }
    return map;
  }

  /** Resolve {@code kodeTransaksi} dari source entity jurnal (batch). */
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

  private static void putKode(
      Map<SourceKey, String> out, String sourceType, Long id, String kode) {
    if (id == null || !notBlank(kode)) {
      return;
    }
    out.put(new SourceKey(sourceType, id), kode.trim());
  }

  /** Delegasi ke {@link TransaksiNoBuktiHelper} (No. Transaksi tampilan) agar selaras jurnal / buku besar. */
  static String resolveNoBukti(String kodeTransaksi, String jenis, Instant waktu) {
    return TransaksiNoBuktiHelper.resolveNoBukti(kodeTransaksi, jenis, waktu);
  }

  static String fallbackNoBukti(String jenisSlug, Instant waktu) {
    return TransaksiNoBuktiHelper.fallbackNoBukti(jenisSlug, waktu);
  }

  static String jenisSlug(String jenis) {
    return TransaksiNoBuktiHelper.jenisSlug(jenis);
  }

  private record SourceKey(String sourceType, Long sourceId) {}

  private Map<Long, Product> loadProducts(List<LoanContract> loans) {
    List<Long> productIds =
        loans.stream()
            .map(LoanContract::getProductId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    if (productIds.isEmpty()) {
      return Map.of();
    }
    Map<Long, Product> map = new HashMap<>();
    for (Product p : productRepository.findAllById(productIds)) {
      map.put(p.getId(), p);
    }
    return map;
  }

  /** Domisili jika berbeda KTP & terisi; else KTP. Sertakan RT/RW bila ada. */
  static String buildAlamatRingkas(Debitur d) {
    boolean useDom =
        d.isDomisiliBerbedaKtp()
            && (notBlank(d.getDomAlamatLengkap())
                || notBlank(d.getDomRt())
                || notBlank(d.getDomRw()));
    String alamat = useDom ? d.getDomAlamatLengkap() : d.getKtpAlamatLengkap();
    String rt = useDom ? d.getDomRt() : d.getKtpRt();
    String rw = useDom ? d.getDomRw() : d.getKtpRw();

    String rtRw =
        Stream.of(
                notBlank(rt) ? "RT " + rt.trim() : null,
                notBlank(rw) ? "RW " + rw.trim() : null)
            .filter(Objects::nonNull)
            .collect(Collectors.joining("/"));

    String joined =
        Stream.of(blankToNull(alamat), blankToNull(rtRw))
            .filter(Objects::nonNull)
            .collect(Collectors.joining(", "));
    return joined.isEmpty() ? null : joined;
  }

  private static boolean notBlank(String s) {
    return s != null && !s.isBlank();
  }

  private static String blankToNull(String s) {
    return notBlank(s) ? s.trim() : null;
  }

  /**
   * Baris mutasi sebelum filter tanggal; {@code jenis} hanya untuk resolve noBukti (tidak diekspos
   * ke DTO). {@code sourceOrder}: 0=JURNAL, 1=TELLER, 2=AUTO_DEBET.
   */
  private record DraftMutasi(
      Long id,
      LocalDate tanggal,
      Instant waktu,
      String noBukti,
      String jenis,
      String keteranganSistem,
      String keteranganUser,
      String norek,
      Long loanContractId,
      BigDecimal debet,
      BigDecimal kredit,
      BigDecimal nominal,
      String source,
      int sourceOrder) {}
}
