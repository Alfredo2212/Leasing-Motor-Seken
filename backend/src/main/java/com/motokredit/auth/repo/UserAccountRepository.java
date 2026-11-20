package com.motokredit.auth.repo;

import com.motokredit.auth.domain.UserAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

  Optional<UserAccount> findByUsername(String username);

  List<UserAccount> findByActiveTrueOrderByFullNameAsc();

  Optional<UserAccount> findByNik(String nik);

  /**
   * User aktif yang punya HAK jenis di {@code kodeCabang} (home pengaju), atau SA.
   * Tanpa filter limit — Cabang §14.4.
   */
  @Query(
      """
      SELECT u FROM UserAccount u
      WHERE u.active = true
        AND (
          u.sa = true
          OR EXISTS (
            SELECT 1 FROM UserHakOtorisasi h
            WHERE h.userId = u.id
              AND h.jenisOtorisasi = :jenis
              AND h.kodeCabang = :kodeCabang
          )
        )
      ORDER BY u.fullName ASC, u.username ASC
      """)
  List<UserAccount> findKandidatOtorisasiTanpaLimit(
      @Param("jenis") String jenis, @Param("kodeCabang") String kodeCabang);
}
