package com.xentrix.edge.service;

import com.xentrix.edge.domain.EdgeCollectorPantau;
import com.xentrix.edge.domain.EdgeCollectorPantauSettings;
import com.xentrix.edge.repo.EdgeCollectorPantauRepository;
import com.xentrix.edge.repo.EdgeCollectorPantauSettingsRepository;
import com.xentrix.edge.web.dto.EdgeCollectorPantauItem;
import com.xentrix.edge.web.dto.EdgeCollectorPantauPushRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeCollectorPantauPushService {

  private final EdgeCollectorPantauRepository repository;
  private final EdgeCollectorPantauSettingsRepository settingsRepository;

  public EdgeCollectorPantauPushService(
      EdgeCollectorPantauRepository repository,
      EdgeCollectorPantauSettingsRepository settingsRepository) {
    this.repository = repository;
    this.settingsRepository = settingsRepository;
  }

  @Transactional
  public int replaceAll(EdgeCollectorPantauPushRequest request) {
    EdgeCollectorPantauSettings settings =
        settingsRepository
            .findById(EdgeCollectorPantauSettings.SINGLETON_ID)
            .orElseGet(EdgeCollectorPantauSettings::new);
    settings.setSetoranOn(request != null && Boolean.TRUE.equals(request.setoranOn()));
    settings.setNplOn(request != null && Boolean.TRUE.equals(request.nplOn()));
    settings.setUpdatedAt(Instant.now());
    settingsRepository.save(settings);

    repository.deleteAll();
    List<EdgeCollectorPantauItem> items =
        request == null || request.items() == null ? List.of() : request.items();
    int count = 0;
    for (EdgeCollectorPantauItem item : items) {
      if (item == null
          || item.mode() == null
          || item.cif() == null
          || item.norek() == null
          || item.norek().isBlank()) {
        continue;
      }
      String mode = item.mode().trim().toUpperCase();
      if (!"SETORAN".equals(mode) && !"NPL".equals(mode)) {
        continue;
      }
      EdgeCollectorPantau row = new EdgeCollectorPantau();
      row.setMode(mode);
      row.setCif(item.cif().trim());
      row.setNama(item.nama() == null ? item.cif() : item.nama());
      row.setNorek(item.norek().trim());
      row.setHariTunggak(item.hariTunggak() == null ? 0 : item.hariTunggak());
      try {
        row.setSaldoTitipan(
            item.saldoTitipan() == null || item.saldoTitipan().isBlank()
                ? BigDecimal.ZERO
                : new BigDecimal(item.saldoTitipan()));
      } catch (NumberFormatException ex) {
        row.setSaldoTitipan(BigDecimal.ZERO);
      }
      repository.save(row);
      count++;
    }
    return count;
  }
}
