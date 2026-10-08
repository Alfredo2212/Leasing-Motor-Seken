package com.motokredit.branding.repo;

import com.motokredit.branding.domain.CompanyBranding;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyBrandingRepository extends JpaRepository<CompanyBranding, Short> {
}
