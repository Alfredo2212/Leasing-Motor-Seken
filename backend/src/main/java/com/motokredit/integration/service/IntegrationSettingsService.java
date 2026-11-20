package com.motokredit.integration.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.integration.domain.IntegrationSettings;
import com.motokredit.integration.repo.IntegrationSettingsRepository;
import com.motokredit.integration.web.dto.IntegrationSettingsResponse;
import com.motokredit.integration.web.dto.UpdateIntegrationSettingsRequest;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IntegrationSettingsService {

  private static final Logger log = LoggerFactory.getLogger(IntegrationSettingsService.class);

  private final IntegrationSettingsRepository repository;
  private final MenuAccessService menuAccessService;
  private final EdgeFeatureGate edgeFeatureGate;

  public IntegrationSettingsService(
      IntegrationSettingsRepository repository,
      MenuAccessService menuAccessService,
      EdgeFeatureGate edgeFeatureGate) {
    this.repository = repository;
    this.menuAccessService = menuAccessService;
    this.edgeFeatureGate = edgeFeatureGate;
  }

  @Transactional(readOnly = true)
  public IntegrationSettingsResponse get(UserAccount user) {
    menuAccessService.requireMenu(user, MenuCodes.SETTING_SMTP);
    return toResponse(requireRow());
  }

  @Transactional
  public IntegrationSettingsResponse update(UserAccount user, UpdateIntegrationSettingsRequest req) {
    menuAccessService.requireMenu(user, MenuCodes.SETTING_SMTP);
    IntegrationSettings row = requireRow();

    if (req.smtpHost() != null) {
      row.setSmtpHost(blankToNull(req.smtpHost()));
    }
    if (req.smtpPort() != null) {
      row.setSmtpPort(req.smtpPort());
    }
    if (req.smtpUsername() != null) {
      row.setSmtpUsername(blankToNull(req.smtpUsername()));
    }
    if (Boolean.TRUE.equals(req.clearSmtpPassword())) {
      row.setSmtpPassword(null);
    } else if (req.smtpPassword() != null && !req.smtpPassword().isBlank()) {
      row.setSmtpPassword(req.smtpPassword().trim());
    }
    if (req.smtpFromEmail() != null) {
      row.setSmtpFromEmail(blankToNull(req.smtpFromEmail()));
    }
    if (req.smtpFromName() != null) {
      row.setSmtpFromName(blankToNull(req.smtpFromName()));
    }
    if (req.smtpUseTls() != null) {
      row.setSmtpUseTls(req.smtpUseTls());
    }

    if (req.googleApiKey() != null || Boolean.TRUE.equals(req.clearGoogleApiKey())) {
      if (!edgeFeatureGate.isEdgeLicensed()) {
        throw new ApiException(
            HttpStatus.FORBIDDEN, EdgeFeatureGate.MESSAGE_NOT_LICENSED);
      }
      if (Boolean.TRUE.equals(req.clearGoogleApiKey())) {
        row.setGoogleApiKey(null);
      } else if (req.googleApiKey() != null && !req.googleApiKey().isBlank()) {
        row.setGoogleApiKey(req.googleApiKey().trim());
      }
    }

    row.setUpdatedAt(Instant.now());
    IntegrationSettings saved = repository.save(row);
    log.info(
        "Pengaturan integrasi disimpan (smtpHost={}, hasSmtpPass={}, hasGoogleKey={})",
        saved.getSmtpHost(),
        saved.getSmtpPassword() != null && !saved.getSmtpPassword().isBlank(),
        saved.getGoogleApiKey() != null && !saved.getGoogleApiKey().isBlank());
    return toResponse(saved);
  }

  private IntegrationSettings requireRow() {
    return repository
        .findById(IntegrationSettings.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Pengaturan integrasi belum tersedia."));
  }

  private IntegrationSettingsResponse toResponse(IntegrationSettings row) {
    boolean showGoogle = edgeFeatureGate.isEdgeLicensed();
    return new IntegrationSettingsResponse(
        row.getSmtpHost(),
        row.getSmtpPort(),
        row.getSmtpUsername(),
        row.getSmtpPassword() != null && !row.getSmtpPassword().isBlank(),
        row.getSmtpFromEmail(),
        row.getSmtpFromName(),
        row.isSmtpUseTls(),
        showGoogle && row.getGoogleApiKey() != null && !row.getGoogleApiKey().isBlank(),
        row.getUpdatedAt());
  }

  private static String blankToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
