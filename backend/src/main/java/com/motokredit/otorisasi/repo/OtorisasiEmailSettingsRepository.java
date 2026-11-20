package com.motokredit.otorisasi.repo;

import com.motokredit.otorisasi.domain.OtorisasiEmailSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtorisasiEmailSettingsRepository
    extends JpaRepository<OtorisasiEmailSettings, Short> {}
