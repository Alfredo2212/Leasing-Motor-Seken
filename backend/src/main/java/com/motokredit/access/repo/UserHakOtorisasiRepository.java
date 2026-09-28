package com.motokredit.access.repo;

import com.motokredit.access.domain.UserHakOtorisasi;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserHakOtorisasiRepository extends JpaRepository<UserHakOtorisasi, Long> {

  List<UserHakOtorisasi> findByUserId(Long userId);

  boolean existsByUserIdAndJenisOtorisasi(Long userId, String jenisOtorisasi);

  void deleteByUserId(Long userId);
}
