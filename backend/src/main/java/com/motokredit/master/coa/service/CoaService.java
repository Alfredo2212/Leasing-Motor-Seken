package com.motokredit.master.coa.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.coa.web.dto.UpdateCoaRequest;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoaService {

  private final ChartOfAccountRepository repository;

  public CoaService(ChartOfAccountRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listRoots() {
    return repository.findByLevelOrderByKodeAsc((short) 1).stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listAll() {
    return repository.findAllByOrderByKodeAsc().stream()
        .map(this::toResponse)
        .toList();
  }

  /** Leaf = akun tanpa anak dan bukan root terkunci. */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listLeaves() {
    return repository.findAllByOrderByKodeAsc().stream()
        .filter(c -> !c.isRootLocked())
        .filter(c -> !repository.existsByParentId(c.getId()))
        .map(this::toResponse)
        .toList();
  }

  @Transactional
  public CoaNodeResponse update(Long id, UpdateCoaRequest request) {
    ChartOfAccount coa = repository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COA tidak ditemukan."));

    if (coa.isRootLocked()) {
      if (!Objects.equals(coa.getNama(), request.nama().trim())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Nama root COA terkunci dan tidak dapat diubah.");
      }
      // kode tidak ada di request — tetap aman
      coa.setKeterangan(blankToNull(request.keterangan()));
    } else {
      // Phase 1.4.4: belum ada non-root; siap untuk Module 6
      coa.setNama(request.nama().trim());
      coa.setKeterangan(blankToNull(request.keterangan()));
    }
    coa.touchUpdatedAt();
    return toResponse(repository.save(coa));
  }

  @Transactional
  public void delete(Long id) {
    ChartOfAccount coa = repository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COA tidak ditemukan."));
    if (coa.isRootLocked()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Root COA terkunci dan tidak dapat dihapus.");
    }
    if (coa.isUsedFlag()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA sudah pernah dipakai, tidak dapat dihapus");
    }
    repository.delete(coa);
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private CoaNodeResponse toResponse(ChartOfAccount c) {
    Long parentId = c.getParent() == null ? null : c.getParent().getId();
    return new CoaNodeResponse(
        c.getId(),
        c.getKode(),
        c.getNama(),
        c.getKeterangan(),
        c.getLevel(),
        parentId,
        c.isRootLocked(),
        c.isAmortisasi(),
        c.isUsedFlag());
  }
}
