package com.motokredit.access.repo;

import com.motokredit.access.domain.UserLaporanScope;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLaporanScopeRepository extends JpaRepository<UserLaporanScope, Long> {

  List<UserLaporanScope> findByUserId(Long userId);

  boolean existsByUserIdAndKodeCabang(Long userId, String kodeCabang);

  void deleteByUserId(Long userId);
}
