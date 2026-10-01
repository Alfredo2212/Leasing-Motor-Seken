package com.motokredit.laporan.nasabah.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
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
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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
  private static final String JENIS_TRANSFER_MASUK = "TRANSFER_MASUK";

  /**
   * Event yang menambah posisi nasabah (Kredit / masuk) pada statement mutasi.
   *
   * <p>Lainnya (penarikan, transfer keluar, pelunasan, dll.) → Debet, kecuali reversal yang
   * dipetakan lewat {@link #isReversalKredit}.
   */
  private static final Set<String> EVENT_KREDIT =
      Set.of(JournalEventTypes.TRANSAKSI_DEPOSIT);

  private final LaporanNasabahRepository laporanNasabahRepository;
  private final DebiturRepository debiturRepository;
  private final LoanContractRepository loanContractRepository;
  private final ProductRepository productRepository;
  private final SystemDateService systemDateService;
  private final JournalEntryRepository journalEntryRepository;
  private final JournalLineRepository journalLineRepository;
  private final TransaksiTransferRepository transaksiTransferRepository;
  private final TransaksiReversalRepository transaksiReversalRepository;

  public LaporanNasabahService(
      LaporanNasabahRepository laporanNasabahRepository,
      DebiturRepository debiturRepository,
      LoanContractRepository loanContractRepository,
      ProductRepository productRepository,
      SystemDateService systemDateService,
      JournalEntryRepository journalEntryRepository,
      JournalLineRepository journalLineRepository,
      TransaksiTransferRepository transaksiTransferRepository,
      TransaksiReversalRepository transaksiReversalRepository) {
    this.laporanNasabahRepository = laporanNasabahRepository;
    this.debiturRepository = debiturRepository;
    this.loanContractRepository = loanContractRepository;
    this.productRepository = productRepository;
    this.systemDateService = systemDateService;
    this.journalEntryRepository = journalEntryRepository;
    this.journalLineRepository = journalLineRepository;
    this.transaksiTransferRepository = transaksiTransferRepository;
    this.transaksiReversalRepository = transaksiReversalRepository;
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
   * Mutasi terkonsolidasi per CIF.
   *
   * <h3>Sumber & anti double-count</h3>
   * Jurnal loan-linked = sumber utama (setoran, penarikan, transfer keluar, pendapatan, biaya,
   * pelunasan, reversal, aktivasi, PPKA, dll.). Tabel teller setoran/penarikan <b>tidak</b>
   * di-union (sudah tercermin di jurnal). Gap yang diisi teller: <b>transfer masuk</b> (sisi
   * tujuan) — header jurnal hanya menandai kontrak sumber.
   *
   * <h3>Debet / Kredit (statement style, one-sided)</h3>
   * Nominal masuk ke satu kolom: Kredit = masuk / naik; Debet = keluar / turun. Mapping event
   * jelas di {@link #isKreditSide}; sisanya Debet.
   *
   * <h3>Saldo (dalam periode) — v1</h3>
   * Urut kronologis ASC (tanggal bisnis, lalu sumber JURNAL sebelum TELLER, lalu id). Opening = 0
   * di dalam jendela filter (bukan saldo pembukaan absolut). Running: {@code saldo = prev + kredit
   * − debet}. Label UI harus "Saldo (dalam periode)" agar tidak disalahartikan sebagai saldo
   * rekening riil.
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
    List<LoanContract> scoped = filterLoans(loans, norek, loanContractId);
    Map<Long, String> norekByLoanId = new HashMap<>();
    for (LoanContract l : scoped) {
      norekByLoanId.put(l.getId(), l.getNomorRekeningKredit());
    }

    List<Long> loanIds = scoped.stream().map(LoanContract::getId).toList();
    if (loanIds.isEmpty()) {
      return new LaporanNasabahMutasiResponse(
          tanggalSistem, d.getId(), rangeFrom, rangeTo, List.of());
    }

    List<JournalEntry> entries =
        journalEntryRepository
            .findByLoanContractIdInAndBusinessDateBetweenOrderByBusinessDateAscIdAsc(
                loanIds, rangeFrom, rangeTo);

    Map<Long, List<JournalLine>> linesByEntry = loadLinesByEntry(entries);
    Map<Long, TransaksiReversal> reversalsById = loadReversalsForEntries(entries);

    List<DraftMutasi> drafts = new ArrayList<>();
    for (JournalEntry e : entries) {
      drafts.add(
          toJurnalDraft(
              e,
              linesByEntry.getOrDefault(e.getId(), List.of()),
              norekByLoanId,
              reversalsById));
    }

    List<TransaksiTransfer> transferMasuk =
        transaksiTransferRepository.findPostedMasukByTujuanInAndDateBetween(
            loanIds, rangeFrom, rangeTo, TransaksiTransfer.STATUS_POSTED);
    for (TransaksiTransfer t : transferMasuk) {
      drafts.add(toTransferMasukDraft(t, norekByLoanId));
    }

    drafts.sort(
        Comparator.comparing(DraftMutasi::tanggal)
            .thenComparingInt(DraftMutasi::sourceOrder)
            .thenComparing(DraftMutasi::id));

    BigDecimal running = BigDecimal.ZERO;
    List<LaporanNasabahMutasiItemDto> items = new ArrayList<>(drafts.size());
    for (DraftMutasi draft : drafts) {
      running = running.add(draft.kredit()).subtract(draft.debet());
      items.add(
          new LaporanNasabahMutasiItemDto(
              draft.id(),
              draft.tanggal(),
              draft.noBukti(),
              draft.jenis(),
              draft.keterangan(),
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

  private List<LoanContract> filterLoans(
      List<LoanContract> loans, String norek, Long loanContractId) {
    String norekNeedle = norek == null ? null : norek.trim();
    boolean hasNorek = norekNeedle != null && !norekNeedle.isEmpty();
    boolean hasLoanId = loanContractId != null;

    if (!hasNorek && !hasLoanId) {
      return loans;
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
      return List.of(byId);
    }

    if (hasLoanId) {
      return List.of(
          loans.stream()
              .filter(l -> loanContractId.equals(l.getId()))
              .findFirst()
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.BAD_REQUEST,
                          "Rekening kredit tidak termasuk dalam nasabah ini.")));
    }

    return List.of(
        loans.stream()
            .filter(
                l ->
                    l.getNomorRekeningKredit() != null
                        && l.getNomorRekeningKredit().equalsIgnoreCase(norekNeedle))
            .findFirst()
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Nomor rekening kredit tidak ditemukan untuk nasabah ini.")));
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

  private static DraftMutasi toJurnalDraft(
      JournalEntry e,
      List<JournalLine> lines,
      Map<Long, String> norekByLoanId,
      Map<Long, TransaksiReversal> reversalsById) {
    BigDecimal lineDebet = BigDecimal.ZERO;
    BigDecimal lineKredit = BigDecimal.ZERO;
    for (JournalLine ln : lines) {
      BigDecimal amt = ln.getNominal() == null ? BigDecimal.ZERO : ln.getNominal();
      if (JournalLine.SIDE_DEBET.equals(ln.getSide())) {
        lineDebet = lineDebet.add(amt);
      } else if (JournalLine.SIDE_KREDIT.equals(ln.getSide())) {
        lineKredit = lineKredit.add(amt);
      }
    }
    BigDecimal nominal = lineDebet.max(lineKredit);

    boolean kreditSide = isKreditSide(e, reversalsById);
    BigDecimal debet = kreditSide ? BigDecimal.ZERO : nominal;
    BigDecimal kredit = kreditSide ? nominal : BigDecimal.ZERO;

    String keterangan =
        notBlank(e.getKeteranganTeller()) ? e.getKeteranganTeller().trim() : e.getKeterangan();
    String noBukti =
        e.getSourceType() != null && e.getSourceId() != null
            ? e.getSourceType() + "/" + e.getSourceId()
            : "JE-" + e.getId();

    return new DraftMutasi(
        e.getId(),
        e.getBusinessDate(),
        noBukti,
        e.getEventType(),
        keterangan,
        norekByLoanId.get(e.getLoanContractId()),
        e.getLoanContractId(),
        debet,
        kredit,
        nominal,
        SOURCE_JURNAL,
        0);
  }

  private static DraftMutasi toTransferMasukDraft(
      TransaksiTransfer t, Map<Long, String> norekByLoanId) {
    BigDecimal nominal = t.getNominal() == null ? BigDecimal.ZERO : t.getNominal();
    String noBukti =
        notBlank(t.getKodeTransaksi())
            ? t.getKodeTransaksi().trim()
            : JournalEventTypes.SRC_TRANSAKSI_TRANSFER + "/" + t.getId();
    String ket =
        notBlank(t.getKeterangan())
            ? t.getKeterangan().trim()
            : "Transfer masuk dari " + t.getNomorRekeningSumber();

    return new DraftMutasi(
        t.getId(),
        t.getTanggalTransfer(),
        noBukti,
        JENIS_TRANSFER_MASUK,
        ket,
        norekByLoanId.get(t.getLoanContractIdTujuan()),
        t.getLoanContractIdTujuan(),
        BigDecimal.ZERO,
        nominal,
        nominal,
        SOURCE_TELLER,
        1);
  }

  /**
   * True → kolom Kredit (masuk). False → Debet (keluar).
   *
   * <p>Reversal: arah mengikuti efek pada titipan di kontrak yang ditandai jurnal (biasanya
   * sumber). Withdrawal/income/expense/transfer yang di-reversal → Kredit; deposit → Debet.
   */
  private static boolean isKreditSide(
      JournalEntry e, Map<Long, TransaksiReversal> reversalsById) {
    String event = e.getEventType();
    if (event != null && EVENT_KREDIT.contains(event)) {
      return true;
    }
    if (JournalEventTypes.TRANSAKSI_REVERSAL.equals(event)
        || JournalEventTypes.SRC_TRANSAKSI_REVERSAL.equals(e.getSourceType())) {
      return isReversalKredit(e.getSourceId(), reversalsById);
    }
    return false;
  }

  private static boolean isReversalKredit(
      Long reversalId, Map<Long, TransaksiReversal> reversalsById) {
    if (reversalId == null) {
      return false;
    }
    TransaksiReversal rev = reversalsById.get(reversalId);
    if (rev == null || rev.getSourceTable() == null) {
      return false;
    }
    return switch (rev.getSourceTable()) {
      case TransaksiReversal.SRC_WITHDRAWAL,
          TransaksiReversal.SRC_INCOME,
          TransaksiReversal.SRC_EXPENSE,
          TransaksiReversal.SRC_TRANSFER -> true;
      default -> false;
    };
  }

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

  /** Baris mutasi sebelum running saldo diisi. {@code sourceOrder}: 0=JURNAL, 1=TELLER. */
  private record DraftMutasi(
      Long id,
      LocalDate tanggal,
      String noBukti,
      String jenis,
      String keterangan,
      String norek,
      Long loanContractId,
      BigDecimal debet,
      BigDecimal kredit,
      BigDecimal nominal,
      String source,
      int sourceOrder) {}
}
