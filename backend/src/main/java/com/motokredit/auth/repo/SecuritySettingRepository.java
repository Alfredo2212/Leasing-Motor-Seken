package com.motokredit.auth.repo;

import com.motokredit.auth.domain.SecuritySetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecuritySettingRepository extends JpaRepository<SecuritySetting, String> {
}
