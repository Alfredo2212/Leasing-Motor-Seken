package com.motokredit.laporan.nasabah.service;

import com.motokredit.accounting.domain.JournalEntry;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanNasabahService {

  private static final String SOURCE_JURNAL = "JURNAL";

  private final LaporanNasabahRepository laporanNasabahRepository;
  private final DebiturRepository debiturRepository;
  private final LoanContractRepository loanContractRepository;
  private final ProductRepository productRepository;
  private final SystemDateService systemDateService;
  private final JournalEntryRepository journalEntryRepository;
  private final JournalLineRepository journalLineRepository;

  public LaporanNasabahService(
      LaporanNasabahRepository laporanNasabahRepository,
      DebiturRepository debiturRepository,
      LoanContractRepository loanContractRepository,
      ProductRepository productRepository,
      SystemDateService systemDateService,
      JournalEntryRepository journalEntryRepository,
      JournalLineRepository journalLineRepository) {
    this.laporanNasabahRepository = laporanNasabahRepository;
    this.debiturRepository = debiturRepository;
    this.loanContractRepository = loanContractRepository;
    this.productRepository = productRepository;
    this.systemDateService = systemDateService;
    this.journalEntryRepository = journalEntryRepository;
    this.journalLineRepository = journalLineRepository;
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
   * Mutasi v1: gabungan gerakan dari JournalEntry loan-linked milik debitur.
   *
   * <p>Default {@code from}/{@code to} = tanggal sistem pembukuan. Sort ASC tanggal lalu id.
   * Saldo running belum dihitung (selalu null). Tidak union tabel teller (hindari double-count).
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
    List<LaporanNasabahMutasiItemDto> items = new ArrayList<>(entries.size());
    for (JournalEntry e : entries) {
      items.add(toMutasiItem(e, linesByEntry.getOrDefault(e.getId(), List.of()), norekByLoanId));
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

  private static LaporanNasabahMutasiItemDto toMutasiItem(
      JournalEntry e, List<JournalLine> lines, Map<Long, String> norekByLoanId) {
    BigDecimal debet = BigDecimal.ZERO;
    BigDecimal kredit = BigDecimal.ZERO;
    for (JournalLine ln : lines) {
      BigDecimal amt = ln.getNominal() == null ? BigDecimal.ZERO : ln.getNominal();
      if (JournalLine.SIDE_DEBET.equals(ln.getSide())) {
        debet = debet.add(amt);
      } else if (JournalLine.SIDE_KREDIT.equals(ln.getSide())) {
        kredit = kredit.add(amt);
      }
    }
    BigDecimal nominal = debet.max(kredit);
    String keterangan =
        notBlank(e.getKeteranganTeller()) ? e.getKeteranganTeller().trim() : e.getKeterangan();
    String noBukti =
        e.getSourceType() != null && e.getSourceId() != null
            ? e.getSourceType() + "/" + e.getSourceId()
            : "JE-" + e.getId();

    return new LaporanNasabahMutasiItemDto(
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
        null);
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
}
