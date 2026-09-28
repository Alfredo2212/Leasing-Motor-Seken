package com.motokredit.penomoran.repo;

import com.motokredit.penomoran.domain.PenomoranSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PenomoranSettingsRepository extends JpaRepository<PenomoranSettings, Short> {
}
