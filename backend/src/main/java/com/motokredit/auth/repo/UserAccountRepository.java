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
   * User aktif yang punya HAK jenis tertentu, atau SA (implisit semua HAK).
   * Tanpa filter limit — untuk DROPPING_KREDIT / OTOR_PELUNASAN_DIPERCEPAT.
   */
  @Query(
      """
      SELECT u FROM UserAccount u
      WHERE u.active = true
        AND (
          u.sa = true
          OR EXISTS (
            SELECT 1 FROM UserHakOtorisasi h
            WHERE h.userId = u.id AND h.jenisOtorisasi = :jenis
          )
        )
      ORDER BY u.fullName ASC, u.username ASC
      """)
  List<UserAccount> findKandidatOtorisasiTanpaLimit(@Param("jenis") String jenis);
}
