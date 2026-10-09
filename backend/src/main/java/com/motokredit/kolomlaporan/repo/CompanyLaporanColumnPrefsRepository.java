package com.motokredit.kolomlaporan.repo;

import com.motokredit.kolomlaporan.domain.CompanyLaporanColumnPrefs;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyLaporanColumnPrefsRepository
    extends JpaRepository<CompanyLaporanColumnPrefs, String> {}
