package com.motokredit.laporan.nasabah.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.nasabah.repo.LaporanNasabahRepository;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahDetailResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahIdentitasDto;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahListResponse;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahRekeningKreditDto;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.domain.Product;
import com.motokredit.master.repo.ProductRepository;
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

  private final LaporanNasabahRepository laporanNasabahRepository;
  private final DebiturRepository debiturRepository;
  private final LoanContractRepository loanContractRepository;
  private final ProductRepository productRepository;
  private final SystemDateService systemDateService;

  public LaporanNasabahService(
      LaporanNasabahRepository laporanNasabahRepository,
      DebiturRepository debiturRepository,
      LoanContractRepository loanContractRepository,
      ProductRepository productRepository,
      SystemDateService systemDateService) {
    this.laporanNasabahRepository = laporanNasabahRepository;
    this.debiturRepository = debiturRepository;
    this.loanContractRepository = loanContractRepository;
    this.productRepository = productRepository;
    this.systemDateService = systemDateService;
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
   * Mutasi belum termasuk (fase berikutnya).
   */
  @Transactional(readOnly = true)
  public LaporanNasabahDetailResponse detail(Long debiturId) {
    Debitur d =
        debiturRepository
            .findById(debiturId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nasabah tidak ditemukan."));
    if ("DRAFT".equalsIgnoreCase(d.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nasabah draft tidak termasuk dalam laporan nasabah.");
    }

    List<LoanContract> loans =
        loanContractRepository.findByDebtorIdOrderByIdAsc(debiturId).stream()
            .filter(l -> !LoanContractStatus.DRAFT_INPUT.equals(l.getStatus()))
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
