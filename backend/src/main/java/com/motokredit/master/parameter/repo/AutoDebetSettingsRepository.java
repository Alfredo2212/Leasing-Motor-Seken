package com.motokredit.master.parameter.repo;

import com.motokredit.master.parameter.domain.AutoDebetSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutoDebetSettingsRepository extends JpaRepository<AutoDebetSettings, Short> {
}
