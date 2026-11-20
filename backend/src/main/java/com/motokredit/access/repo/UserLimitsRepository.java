package com.motokredit.access.repo;

import com.motokredit.access.domain.UserLimits;
import com.motokredit.access.domain.UserLimitsId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLimitsRepository extends JpaRepository<UserLimits, UserLimitsId> {

  List<UserLimits> findByUserId(Long userId);

  Optional<UserLimits> findByUserIdAndKodeCabang(Long userId, String kodeCabang);

  void deleteByUserId(Long userId);
}
