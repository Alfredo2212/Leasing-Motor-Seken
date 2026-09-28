package com.motokredit.debitur.service;

import com.motokredit.debitur.domain.Wilayah;
import com.motokredit.debitur.repo.WilayahRepository;
import com.motokredit.debitur.web.dto.WilayahResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WilayahService {

  private final WilayahRepository wilayahRepository;

  public WilayahService(WilayahRepository wilayahRepository) {
    this.wilayahRepository = wilayahRepository;
  }

  @Transactional(readOnly = true)
  public List<WilayahResponse> list(Short level, Long parentId) {
    List<Wilayah> rows;
    if (parentId != null) {
      rows = wilayahRepository.findByParent_IdAndAktifTrueOrderByNamaAsc(parentId);
    } else if (level != null) {
      rows = wilayahRepository.findByLevelAndAktifTrueOrderByNamaAsc(level);
    } else {
      rows = wilayahRepository.findByLevelAndAktifTrueOrderByNamaAsc((short) 1);
    }
    return rows.stream().map(this::toResponse).toList();
  }

  private WilayahResponse toResponse(Wilayah w) {
    Long parentId = w.getParent() != null ? w.getParent().getId() : null;
    return new WilayahResponse(w.getId(), w.getKode(), w.getNama(), w.getLevel(), parentId, w.getKodePos());
  }
}
