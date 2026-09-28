package com.motokredit.master.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.domain.Product;
import com.motokredit.master.repo.ProductRepository;
import com.motokredit.master.web.dto.CreateProdukRequest;
import com.motokredit.master.web.dto.ProdukResponse;
import com.motokredit.master.web.dto.UpdateProdukRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdukService {

  private final ProductRepository repository;

  public ProdukService(ProductRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<ProdukResponse> list() {
    return repository.findAllByOrderByKodeAsc().stream().map(this::toResponse).toList();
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
    return toResponse(repository.save(p));
  }

  @Transactional
  public ProdukResponse update(Long id, UpdateProdukRequest request) {
    Product p = repository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Produk tidak ditemukan."));
    String kode = request.kode().trim();
    if (repository.existsByKodeIgnoreCaseAndIdNot(kode, id)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode produk sudah dipakai.");
    }
    p.setKode(kode);
    p.setNama(request.nama().trim());
    p.setAktif(Boolean.TRUE.equals(request.aktif()));
    p.setKeterangan(blankToNull(request.keterangan()));
    p.touchUpdatedAt();
    return toResponse(repository.save(p));
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private ProdukResponse toResponse(Product p) {
    return new ProdukResponse(p.getId(), p.getKode(), p.getNama(), p.isAktif(), p.getKeterangan());
  }
}
