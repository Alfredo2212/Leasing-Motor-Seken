package com.motokredit.master.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.domain.BankKas;
import com.motokredit.master.repo.BankKasRepository;
import com.motokredit.master.web.dto.BankKasResponse;
import com.motokredit.master.web.dto.CreateBankKasRequest;
import com.motokredit.master.web.dto.UpdateBankKasRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BankKasService {

  private final BankKasRepository repository;

  public BankKasService(BankKasRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<BankKasResponse> list() {
    return repository.findAllByOrderByTipeAscKodeAsc().stream().map(this::toResponse).toList();
  }

  @Transactional
  public BankKasResponse create(CreateBankKasRequest request) {
    String kode = request.kode().trim();
    if (repository.existsByKodeIgnoreCase(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode bank/kas sudah dipakai.");
    }
    BankKas entity = new BankKas();
    entity.setKode(kode);
    entity.setNama(request.nama().trim());
    entity.setTipe(parseTipe(request.tipe()));
    entity.setAktif(Boolean.TRUE.equals(request.aktif()));
    entity.setKeterangan(blankToNull(request.keterangan()));
    return toResponse(repository.save(entity));
  }

  @Transactional
  public BankKasResponse update(Long id, UpdateBankKasRequest request) {
    BankKas entity = repository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Bank/kas tidak ditemukan."));
    String kode = request.kode().trim();
    if (repository.existsByKodeIgnoreCaseAndIdNot(kode, id)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode bank/kas sudah dipakai.");
    }
    entity.setKode(kode);
    entity.setNama(request.nama().trim());
    entity.setTipe(parseTipe(request.tipe()));
    entity.setAktif(Boolean.TRUE.equals(request.aktif()));
    entity.setKeterangan(blankToNull(request.keterangan()));
    entity.touchUpdatedAt();
    return toResponse(repository.save(entity));
  }

  private BankKas.Tipe parseTipe(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tipe wajib diisi (BANK atau KAS).");
    }
    try {
      return BankKas.Tipe.valueOf(raw.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tipe harus BANK atau KAS.");
    }
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private BankKasResponse toResponse(BankKas e) {
    return new BankKasResponse(
        e.getId(),
        e.getKode(),
        e.getNama(),
        e.getTipe().name(),
        e.isAktif(),
        e.getKeterangan());
  }
}
