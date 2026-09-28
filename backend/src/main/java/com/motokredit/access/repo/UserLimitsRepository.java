package com.motokredit.access.repo;

import com.motokredit.access.domain.UserLimits;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLimitsRepository extends JpaRepository<UserLimits, Long> {
}
