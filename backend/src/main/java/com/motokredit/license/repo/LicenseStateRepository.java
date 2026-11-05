package com.motokredit.license.repo;

import com.motokredit.license.domain.LicenseState;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LicenseStateRepository extends JpaRepository<LicenseState, Short> {}
