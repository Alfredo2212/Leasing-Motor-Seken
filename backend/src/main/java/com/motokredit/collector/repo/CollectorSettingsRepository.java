package com.motokredit.collector.repo;

import com.motokredit.collector.domain.CollectorSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectorSettingsRepository extends JpaRepository<CollectorSettings, Short> {}
