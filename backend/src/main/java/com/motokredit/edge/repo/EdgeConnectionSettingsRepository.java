package com.motokredit.edge.repo;

import com.motokredit.edge.domain.EdgeConnectionSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeConnectionSettingsRepository
    extends JpaRepository<EdgeConnectionSettings, Short> {}
