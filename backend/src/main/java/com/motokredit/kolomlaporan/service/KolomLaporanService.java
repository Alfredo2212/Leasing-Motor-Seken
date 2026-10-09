package com.motokredit.kolomlaporan.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.kolomlaporan.domain.ColumnPrefItem;
import com.motokredit.kolomlaporan.domain.CompanyLaporanColumnPrefs;
import com.motokredit.kolomlaporan.domain.LaporanReportKeys;
import com.motokredit.kolomlaporan.repo.CompanyLaporanColumnPrefsRepository;
import com.motokredit.kolomlaporan.web.dto.AllKolomLaporanPrefsResponse;
import com.motokredit.kolomlaporan.web.dto.ColumnPrefDto;
import com.motokredit.kolomlaporan.web.dto.ReportColumnPrefsDto;
import com.motokredit.kolomlaporan.web.dto.UpdateKolomLaporanRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KolomLaporanService {

  private final CompanyLaporanColumnPrefsRepository repository;

  public KolomLaporanService(CompanyLaporanColumnPrefsRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public AllKolomLaporanPrefsResponse getAll() {
    Map<String, ReportColumnPrefsDto> reports = new LinkedHashMap<>();
    for (CompanyLaporanColumnPrefs row : repository.findAll()) {
      reports.put(row.getReportKey(), toDto(row));
    }
    return new AllKolomLaporanPrefsResponse(reports);
  }

  @Transactional(readOnly = true)
  public ReportColumnPrefsDto getOne(String reportKey) {
    requireValidReportKey(reportKey);
    return repository
        .findById(reportKey)
        .map(this::toDto)
        .orElse(new ReportColumnPrefsDto(reportKey, List.of()));
  }

  @Transactional
  public ReportColumnPrefsDto save(String reportKey, UpdateKolomLaporanRequest request) {
    requireValidReportKey(reportKey);
    List<ColumnPrefItem> normalized = normalizeColumns(request.columns());

    CompanyLaporanColumnPrefs row =
        repository
            .findById(reportKey)
            .orElseGet(
                () -> {
                  CompanyLaporanColumnPrefs created = new CompanyLaporanColumnPrefs();
                  created.setReportKey(reportKey);
                  return created;
                });
    row.setColumns(normalized);
    row.touchUpdatedAt();
    return toDto(repository.save(row));
  }

  @Transactional
  public void reset(String reportKey) {
    requireValidReportKey(reportKey);
    if (repository.existsById(reportKey)) {
      repository.deleteById(reportKey);
    }
  }

  private void requireValidReportKey(String reportKey) {
    if (!LaporanReportKeys.isValid(reportKey)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kunci laporan tidak dikenal: " + reportKey);
    }
  }

  /**
   * Simpan preferensi mentah. Kunci duplikat digabung (terakhir menang). Key kosong diabaikan.
   * Enforcer locked/position ada di resolve helper frontend (katalog = source of truth).
   */
  private List<ColumnPrefItem> normalizeColumns(List<ColumnPrefDto> columns) {
    if (columns == null || columns.isEmpty()) {
      return List.of();
    }
    LinkedHashMap<String, ColumnPrefItem> byKey = new LinkedHashMap<>();
    LinkedHashSet<String> seen = new LinkedHashSet<>();
    int index = 0;
    for (ColumnPrefDto dto : columns) {
      if (dto == null || dto.key() == null || dto.key().isBlank()) {
        continue;
      }
      String key = dto.key().trim();
      if (!seen.add(key)) {
        // overwrite with later entry
        byKey.remove(key);
      }
      boolean visible = dto.visible() == null || dto.visible();
      int order = dto.order() != null ? dto.order() : index;
      byKey.put(key, new ColumnPrefItem(key, visible, order));
      index++;
    }
    return new ArrayList<>(byKey.values());
  }

  private ReportColumnPrefsDto toDto(CompanyLaporanColumnPrefs row) {
    List<ColumnPrefDto> cols = new ArrayList<>();
    if (row.getColumns() != null) {
      for (ColumnPrefItem item : row.getColumns()) {
        if (item == null || item.getKey() == null || item.getKey().isBlank()) {
          continue;
        }
        cols.add(new ColumnPrefDto(item.getKey(), item.isVisible(), item.getOrder()));
      }
    }
    return new ReportColumnPrefsDto(row.getReportKey(), cols);
  }
}
