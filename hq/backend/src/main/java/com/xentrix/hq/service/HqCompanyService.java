package com.xentrix.hq.service;

import com.xentrix.hq.domain.HqCompany;
import com.xentrix.hq.repo.HqCompanyRepository;
import com.xentrix.hq.web.dto.HqCompanyRequest;
import com.xentrix.hq.web.dto.HqCompanyResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HqCompanyService {

  private final HqCompanyRepository companyRepository;
  private final HqAuthService authService;

  public HqCompanyService(HqCompanyRepository companyRepository, HqAuthService authService) {
    this.companyRepository = companyRepository;
    this.authService = authService;
  }

  @Transactional(readOnly = true)
  public List<HqCompanyResponse> list(HttpServletRequest request, boolean aktifOnly) {
    authService.requireUser(request);
    List<HqCompany> rows =
        aktifOnly
            ? companyRepository.findByAktifTrueOrderByNamaAsc()
            : companyRepository.findAllByOrderByNamaAsc();
    return rows.stream().map(HqCompanyResponse::from).toList();
  }

  @Transactional(readOnly = true)
  public HqCompanyResponse get(HttpServletRequest request, Long id) {
    authService.requireUser(request);
    return HqCompanyResponse.from(requireCompany(id));
  }

  @Transactional
  public HqCompanyResponse create(HttpServletRequest request, HqCompanyRequest body) {
    authService.requireUser(request);
    String nama = normalizeNama(body == null ? null : body.nama());
    String notes = normalizeNotes(body == null ? null : body.notes());

    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    HqCompany company = new HqCompany();
    company.setNama(nama);
    company.setNotes(notes);
    company.setAktif(body == null || body.aktif() == null || body.aktif());
    company.setCreatedAt(now);
    company.setUpdatedAt(now);
    return HqCompanyResponse.from(companyRepository.save(company));
  }

  @Transactional
  public HqCompanyResponse update(HttpServletRequest request, Long id, HqCompanyRequest body) {
    authService.requireUser(request);
    HqCompany company = requireCompany(id);
    String nama = normalizeNama(body == null ? null : body.nama());
    String notes = normalizeNotes(body == null ? null : body.notes());

    company.setNama(nama);
    company.setNotes(notes);
    if (body != null && body.aktif() != null) {
      company.setAktif(body.aktif());
    }
    company.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
    return HqCompanyResponse.from(companyRepository.save(company));
  }

  /** Soft-deactivate (MVP: tidak hard-delete). */
  @Transactional
  public HqCompanyResponse deactivate(HttpServletRequest request, Long id) {
    authService.requireUser(request);
    HqCompany company = requireCompany(id);
    company.setAktif(false);
    company.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
    return HqCompanyResponse.from(companyRepository.save(company));
  }

  static String normalizeNama(String raw) {
    String nama = raw == null ? "" : raw.trim();
    if (nama.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nama perusahaan wajib diisi.");
    }
    if (nama.length() > 200) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nama perusahaan maksimal 200 karakter.");
    }
    return nama;
  }

  static String normalizeNotes(String raw) {
    if (raw == null) {
      return null;
    }
    String notes = raw.trim();
    if (notes.isEmpty()) {
      return null;
    }
    if (notes.length() > 1000) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Catatan maksimal 1000 karakter.");
    }
    return notes;
  }

  private HqCompany requireCompany(Long id) {
    if (id == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID perusahaan tidak valid.");
    }
    return companyRepository
        .findById(id)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perusahaan tidak ditemukan."));
  }
}
