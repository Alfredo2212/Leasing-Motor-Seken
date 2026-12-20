package com.motokredit.master.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.domain.Product;
import com.motokredit.master.domain.ProductCoaPair;
import com.motokredit.master.domain.ProductJenisBiaya;
import com.motokredit.master.domain.ProductPelunasanCoaBundle;
import com.motokredit.master.kredit.domain.MasterKreditJenisBiaya;
import com.motokredit.master.kredit.repo.MasterKreditJenisBiayaRepository;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.repo.ProductJenisBiayaRepository;
import com.motokredit.master.repo.ProductRepository;
import com.motokredit.master.web.dto.CreateProdukRequest;
import com.motokredit.master.web.dto.ProdukBiayaItemRequest;
import com.motokredit.master.web.dto.ProdukBiayaItemResponse;
import com.motokredit.master.web.dto.ProdukResponse;
import com.motokredit.master.web.dto.UpdateProdukPelunasanRequest;
import com.motokredit.master.web.dto.UpdateProdukRequest;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdukService {

  public static final String MSG_COA_BELUM_DIATUR = "COA Belum diatur";

  private static final Set<String> MODE_BUNGA =
      Set.of("BUNGA_SAMPAI_JTO_LEWAT", "BUNGA_SAMPAI_AKHIR_KONTRAK", "BUNGA_PROPORSIONAL");

  private static final Set<String> MODE_PENALTY =
      Set.of("SISA_POKOK", "SISA_POKOK_EFEKTIF");

  private final ProductRepository repository;
  private final ProductJenisBiayaRepository productJenisBiayaRepository;
  private final MasterKreditJenisBiayaRepository jenisBiayaRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;
  private final EntityManager entityManager;

  public ProdukService(
      ProductRepository repository,
      ProductJenisBiayaRepository productJenisBiayaRepository,
      MasterKreditJenisBiayaRepository jenisBiayaRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService,
      EntityManager entityManager) {
    this.repository = repository;
    this.productJenisBiayaRepository = productJenisBiayaRepository;
    this.jenisBiayaRepository = jenisBiayaRepository;
    this.coaRepository = coaRepository;
    this.coaService = coaService;
    this.entityManager = entityManager;
  }

  @Transactional(readOnly = true)
  public List<ProdukResponse> list() {
    return repository.findAllByOrderByKodeAsc().stream().map(this::toResponse).toList();
  }

  @Transactional(readOnly = true)
  public ProdukResponse get(Long id) {
    return toResponse(requireProduct(id));
  }

  @Transactional
  public ProdukResponse create(CreateProdukRequest request) {
    String kode = request.kode().trim();
    if (repository.existsByKodeIgnoreCase(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode produk sudah dipakai.");
    }
    Product p = new Product();
    p.setKode(kode);
    p.setNama(request.nama().trim());
    p.setAktif(Boolean.TRUE.equals(request.aktif()));
    p.setKeterangan(blankToNull(request.keterangan()));
    applyCoaAndBunga(p, request);
    Product saved = repository.save(p);
    replaceBiaya(saved.getId(), request.biaya());
    return toResponse(saved);
  }

  @Transactional
  public ProdukResponse update(Long id, UpdateProdukRequest request) {
    Product p = requireProduct(id);
    String kode = request.kode().trim();
    if (repository.existsByKodeIgnoreCaseAndIdNot(kode, id)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode produk sudah dipakai.");
    }
    p.setKode(kode);
    p.setNama(request.nama().trim());
    p.setAktif(Boolean.TRUE.equals(request.aktif()));
    p.setKeterangan(blankToNull(request.keterangan()));
    applyCoaAndBunga(p, request);
    p.touchUpdatedAt();
    Product saved = repository.save(p);
    replaceBiaya(saved.getId(), request.biaya());
    return toResponse(saved);
  }

  @Transactional
  public ProdukResponse updatePelunasan(Long id, UpdateProdukPelunasanRequest request) {
    Product p = requireProduct(id);
    String mode = request.modeBungaPelunasan().trim().toUpperCase();
    if (!MODE_BUNGA.contains(mode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Mode bunga pelunasan tidak valid.");
    }
    String modePenalty = request.modePenaltyPelunasan().trim().toUpperCase();
    if (!MODE_PENALTY.contains(modePenalty)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Mode penalty pelunasan tidak valid.");
    }
    p.setModeBungaPelunasan(mode);
    p.setModePenaltyPelunasan(modePenalty);
    p.setPenaltyPctDefault(request.penaltyPctDefault());
    p.setPenaltyCoaDebitId(resolveLeafOrNull(request.penaltyCoaDebitId(), "Debet Penalty"));
    p.setPenaltyCoaCreditId(resolveLeafOrNull(request.penaltyCoaCreditId(), "Kredit Penalty"));
    coaService.markUsed(p.getPenaltyCoaDebitId());
    coaService.markUsed(p.getPenaltyCoaCreditId());
    p.touchUpdatedAt();
    return toResponse(repository.save(p));
  }

  /**
   * Gate pelunasan dipercepat — COA + mode/penalty produk wajib lengkap (live).
   * Pesan wajib mengandung "COA Belum diatur".
   */
  @Transactional(readOnly = true)
  public ProductPelunasanCoaBundle requireCompleteForPelunasan(Long productId) {
    if (productId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    Product p = requireProduct(productId);
    if (!p.isPelunasanSettingLengkap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return new ProductPelunasanCoaBundle(
        p,
        new ProductCoaPair(p.getPokokCoaDebitId(), p.getPokokCoaCreditId()),
        new ProductCoaPair(p.getBungaCoaDebitId(), p.getBungaCoaCreditId()),
        new ProductCoaPair(p.getDendaCoaDebitId(), p.getDendaCoaCreditId()),
        new ProductCoaPair(p.getPenaltyCoaDebitId(), p.getPenaltyCoaCreditId()),
        p.getModeBungaPelunasan(),
        p.getPenaltyPctDefault());
  }

  private void applyCoaAndBunga(Product p, CreateProdukRequest request) {
    applyCoaFields(
        p,
        request.pokokCoaDebitId(),
        request.pokokCoaCreditId(),
        request.bungaCoaDebitId(),
        request.bungaCoaCreditId(),
        request.dendaCoaDebitId(),
        request.dendaCoaCreditId(),
        request.sukuBungaFlatDefault());
  }

  private void applyCoaAndBunga(Product p, UpdateProdukRequest request) {
    applyCoaFields(
        p,
        request.pokokCoaDebitId(),
        request.pokokCoaCreditId(),
        request.bungaCoaDebitId(),
        request.bungaCoaCreditId(),
        request.dendaCoaDebitId(),
        request.dendaCoaCreditId(),
        request.sukuBungaFlatDefault());
  }

  private void applyCoaFields(
      Product p,
      Long pokokDr,
      Long pokokCr,
      Long bungaDr,
      Long bungaCr,
      Long dendaDr,
      Long dendaCr,
      BigDecimal sukuBunga) {
    p.setPokokCoaDebitId(resolveLeafOrNull(pokokDr, "Debet Pokok"));
    p.setPokokCoaCreditId(resolveLeafOrNull(pokokCr, "Kredit Pokok"));
    p.setBungaCoaDebitId(resolveLeafOrNull(bungaDr, "Debet Bunga"));
    p.setBungaCoaCreditId(resolveLeafOrNull(bungaCr, "Kredit Bunga"));
    p.setDendaCoaDebitId(resolveLeafOrNull(dendaDr, "Debet Denda"));
    p.setDendaCoaCreditId(resolveLeafOrNull(dendaCr, "Kredit Denda"));
    p.setSukuBungaFlatDefault(sukuBunga);
    coaService.markUsed(p.getPokokCoaDebitId());
    coaService.markUsed(p.getPokokCoaCreditId());
    coaService.markUsed(p.getBungaCoaDebitId());
    coaService.markUsed(p.getBungaCoaCreditId());
    coaService.markUsed(p.getDendaCoaDebitId());
    coaService.markUsed(p.getDendaCoaCreditId());
  }

  private void replaceBiaya(Long productId, List<ProdukBiayaItemRequest> items) {
    List<ProductJenisBiaya> existing =
        productJenisBiayaRepository.findByProductIdOrderByIdAsc(productId);
    Set<Long> previouslyLinked =
        existing.stream().map(ProductJenisBiaya::getJenisBiayaId).collect(Collectors.toSet());
    // Hapus via entity manager + flush agar unique (product_id, jenis_biaya_id) bebas sebelum insert.
    if (!existing.isEmpty()) {
      productJenisBiayaRepository.deleteAllInBatch(existing);
      entityManager.flush();
      entityManager.clear();
    }
    if (items == null || items.isEmpty()) {
      return;
    }
    Set<Long> seen = new HashSet<>();
    for (ProdukBiayaItemRequest item : items) {
      if (item == null || item.jenisBiayaId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis biaya wajib dipilih.");
      }
      if (!seen.add(item.jenisBiayaId())) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis biaya duplikat pada produk.");
      }
      MasterKreditJenisBiaya jenis =
          jenisBiayaRepository
              .findById(item.jenisBiayaId())
              .orElseThrow(
                  () -> new ApiException(HttpStatus.BAD_REQUEST, "Jenis biaya tidak ditemukan."));
      if (!jenis.isAktif() && !previouslyLinked.contains(jenis.getId())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, MasterKreditJenisBiayaService.MSG_NONAKTIF);
      }
      BigDecimal nominal = item.nominalDefault() == null ? BigDecimal.ZERO : item.nominalDefault();
      if (nominal.compareTo(BigDecimal.ZERO) < 0) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal default tidak boleh negatif.");
      }
      ProductJenisBiaya row = new ProductJenisBiaya();
      row.setProductId(productId);
      row.setJenisBiayaId(item.jenisBiayaId());
      row.setNominalDefault(nominal);
      productJenisBiayaRepository.save(row);
    }
  }

  private Product requireProduct(Long id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Produk tidak ditemukan."));
  }

  private Long resolveLeafOrNull(Long coaId, String label) {
    if (coaId == null) {
      return null;
    }
    return coaService.requireLeafForMapping(coaId, label).getId();
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private ProdukResponse toResponse(Product p) {
    List<ProductJenisBiaya> biayaRows =
        productJenisBiayaRepository.findByProductIdOrderByIdAsc(p.getId());
    Map<Long, MasterKreditJenisBiaya> jenisById =
        jenisBiayaRepository.findAllById(
                biayaRows.stream().map(ProductJenisBiaya::getJenisBiayaId).toList())
            .stream()
            .collect(Collectors.toMap(MasterKreditJenisBiaya::getId, Function.identity()));

    List<ProdukBiayaItemResponse> biaya = new ArrayList<>();
    for (ProductJenisBiaya row : biayaRows) {
      MasterKreditJenisBiaya jenis = jenisById.get(row.getJenisBiayaId());
      biaya.add(
          new ProdukBiayaItemResponse(
              row.getJenisBiayaId(),
              jenis == null ? null : jenis.getNama(),
              row.getNominalDefault()));
    }

    return new ProdukResponse(
        p.getId(),
        p.getKode(),
        p.getNama(),
        p.isAktif(),
        p.getKeterangan(),
        p.getPokokCoaDebitId(),
        labelOf(p.getPokokCoaDebitId()),
        p.getPokokCoaCreditId(),
        labelOf(p.getPokokCoaCreditId()),
        p.getBungaCoaDebitId(),
        labelOf(p.getBungaCoaDebitId()),
        p.getBungaCoaCreditId(),
        labelOf(p.getBungaCoaCreditId()),
        p.getDendaCoaDebitId(),
        labelOf(p.getDendaCoaDebitId()),
        p.getDendaCoaCreditId(),
        labelOf(p.getDendaCoaCreditId()),
        p.getModeBungaPelunasan(),
        p.getModePenaltyPelunasan(),
        p.getPenaltyPctDefault(),
        p.getPenaltyCoaDebitId(),
        labelOf(p.getPenaltyCoaDebitId()),
        p.getPenaltyCoaCreditId(),
        labelOf(p.getPenaltyCoaCreditId()),
        p.getSukuBungaFlatDefault(),
        p.isPokokCoaLengkap(),
        p.isBungaCoaLengkap(),
        p.isDendaCoaLengkap(),
        p.isPenaltyCoaLengkap(),
        p.isPelunasanSettingLengkap(),
        biaya);
  }

  private String labelOf(Long coaId) {
    if (coaId == null) {
      return null;
    }
    return coaRepository
        .findById(coaId)
        .map(c -> c.getKode() + " — " + c.getNama())
        .orElse(null);
  }
}
