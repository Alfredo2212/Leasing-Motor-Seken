package com.motokredit.master.coa.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.CoaWarnaSettings;
import com.motokredit.master.coa.domain.CoaWarnaSettingsId;
import com.motokredit.master.coa.repo.CoaWarnaSettingsRepository;
import com.motokredit.master.coa.web.dto.CoaWarnaItemResponse;
import com.motokredit.master.coa.web.dto.CoaWarnaResponse;
import com.motokredit.master.coa.web.dto.UpdateCoaWarnaItemRequest;
import com.motokredit.master.coa.web.dto.UpdateCoaWarnaRequest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoaWarnaService {

  public static final List<String> ROOT_KODES =
      List.of("100000", "200000", "300000", "400000", "500000");

  /** Defaults matching V66 seed — used by reset. */
  public static final List<CoaWarnaItemResponse> DEFAULT_ITEMS = List.of(
      item("100000", 1, "#0B3D91"),
      item("100000", 2, "#1A56B0"),
      item("100000", 3, "#2B6CB0"),
      item("100000", 4, "#3B82C4"),
      item("100000", 5, "#60A5D8"),
      item("200000", 1, "#9A3412"),
      item("200000", 2, "#C2410C"),
      item("200000", 3, "#EA580C"),
      item("200000", 4, "#F97316"),
      item("200000", 5, "#FB923C"),
      item("300000", 1, "#14532D"),
      item("300000", 2, "#166534"),
      item("300000", 3, "#15803D"),
      item("300000", 4, "#16A34A"),
      item("300000", 5, "#4ADE80"),
      item("400000", 1, "#0E7490"),
      item("400000", 2, "#0891B2"),
      item("400000", 3, "#06B6D4"),
      item("400000", 4, "#22D3EE"),
      item("400000", 5, "#67E8F9"),
      item("500000", 1, "#9F1239"),
      item("500000", 2, "#BE123C"),
      item("500000", 3, "#E11D48"),
      item("500000", 4, "#F43F5E"),
      item("500000", 5, "#FB7185"));

  private final CoaWarnaSettingsRepository repository;

  public CoaWarnaService(CoaWarnaSettingsRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public CoaWarnaResponse list() {
    List<CoaWarnaSettings> rows = repository.findAllByOrderByRootKodeAscLevelAsc();
    if (rows.size() < DEFAULT_ITEMS.size()) {
      // Safety: ensure all 25 cells exist (e.g. partial DB)
      return new CoaWarnaResponse(mergeWithDefaults(rows));
    }
    return new CoaWarnaResponse(
        rows.stream()
            .map(r -> new CoaWarnaItemResponse(r.getRootKode(), r.getLevel(), r.getColorHex()))
            .toList());
  }

  @Transactional
  public CoaWarnaResponse update(UpdateCoaWarnaRequest request) {
    validateCompleteMatrix(request.items());
    for (UpdateCoaWarnaItemRequest item : request.items()) {
      String hex = item.colorHex().toUpperCase();
      CoaWarnaSettingsId id = new CoaWarnaSettingsId(item.rootKode(), item.level());
      CoaWarnaSettings row =
          repository
              .findById(id)
              .orElseGet(
                  () -> {
                    CoaWarnaSettings created = new CoaWarnaSettings();
                    created.setRootKode(item.rootKode());
                    created.setLevel(item.level());
                    return created;
                  });
      row.setColorHex(hex);
      row.touchUpdatedAt();
      repository.save(row);
    }
    return list();
  }

  @Transactional
  public CoaWarnaResponse resetDefaults() {
    List<UpdateCoaWarnaItemRequest> items =
        DEFAULT_ITEMS.stream()
            .map(d -> new UpdateCoaWarnaItemRequest(d.rootKode(), d.level(), d.colorHex()))
            .toList();
    return update(new UpdateCoaWarnaRequest(items));
  }

  private void validateCompleteMatrix(List<UpdateCoaWarnaItemRequest> items) {
    if (items.size() != 25) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Warna COA harus berisi tepat 25 kombinasi root × level.");
    }
    Set<String> seen = new HashSet<>();
    for (UpdateCoaWarnaItemRequest item : items) {
      if (!ROOT_KODES.contains(item.rootKode())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "rootKode tidak valid: " + item.rootKode());
      }
      if (item.level() == null || item.level() < 1 || item.level() > 5) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "level harus antara 1 dan 5.");
      }
      String key = item.rootKode() + ":" + item.level();
      if (!seen.add(key)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Duplikat kombinasi: " + key);
      }
    }
    if (seen.size() != 25) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Warna COA harus mencakup semua root × level (1–5).");
    }
  }

  private List<CoaWarnaItemResponse> mergeWithDefaults(List<CoaWarnaSettings> rows) {
    Map<String, String> fromDb = new LinkedHashMap<>();
    for (CoaWarnaSettings r : rows) {
      fromDb.put(r.getRootKode() + ":" + r.getLevel(), r.getColorHex());
    }
    List<CoaWarnaItemResponse> out = new ArrayList<>(25);
    for (CoaWarnaItemResponse d : DEFAULT_ITEMS) {
      String key = d.rootKode() + ":" + d.level();
      out.add(new CoaWarnaItemResponse(d.rootKode(), d.level(), fromDb.getOrDefault(key, d.colorHex())));
    }
    return out;
  }

  private static CoaWarnaItemResponse item(String root, int level, String hex) {
    return new CoaWarnaItemResponse(root, (short) level, hex);
  }
}
