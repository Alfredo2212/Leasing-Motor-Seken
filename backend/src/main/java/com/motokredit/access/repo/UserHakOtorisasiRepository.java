package com.motokredit.access.repo;

import com.motokredit.access.domain.UserHakOtorisasi;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserHakOtorisasiRepository extends JpaRepository<UserHakOtorisasi, Long> {

  List<UserHakOtorisasi> findByUserId(Long userId);

  List<UserHakOtorisasi> findByUserIdAndKodeCabang(Long userId, String kodeCabang);

  boolean existsByUserIdAndJenisOtorisasiAndKodeCabang(
      Long userId, String jenisOtorisasi, String kodeCabang);

  void deleteByUserId(Long userId);
}
