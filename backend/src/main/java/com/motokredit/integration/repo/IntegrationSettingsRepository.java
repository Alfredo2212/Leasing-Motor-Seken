package com.motokredit.integration.repo;

import com.motokredit.integration.domain.IntegrationSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationSettingsRepository
    extends JpaRepository<IntegrationSettings, Short> {}
