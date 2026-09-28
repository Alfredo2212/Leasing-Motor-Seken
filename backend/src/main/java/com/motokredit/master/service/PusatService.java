package com.motokredit.master.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.domain.OrganizationUnit;
import com.motokredit.master.repo.OrganizationUnitRepository;
import com.motokredit.master.web.dto.PusatResponse;
import com.motokredit.master.web.dto.UpdatePusatRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PusatService {

  private final OrganizationUnitRepository repository;

  public PusatService(OrganizationUnitRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public PusatResponse get() {
    return toResponse(requirePusat());
  }

  @Transactional
  public PusatResponse update(UpdatePusatRequest request) {
    OrganizationUnit pusat = requirePusat();
    pusat.setNama(request.nama().trim());
    pusat.setAktif(Boolean.TRUE.equals(request.aktif()));
    pusat.touchUpdatedAt();
    return toResponse(repository.save(pusat));
  }

  /** MVP: tidak boleh menambah pusat baru. */
  public void rejectCreate() {
    throw new ApiException(
        HttpStatus.BAD_REQUEST,
        "MVP hanya mendukung satu pusat. Tidak dapat menambah pusat baru.");
  }

  private OrganizationUnit requirePusat() {
    return repository.findFirstByOrderByIdAsc()
        .orElseThrow(() -> new ApiException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Data pusat belum di-seed."));
  }

  private PusatResponse toResponse(OrganizationUnit u) {
    return new PusatResponse(u.getId(), u.getKode(), u.getNama(), u.isAktif());
  }
}
