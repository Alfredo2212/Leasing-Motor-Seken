package com.motokredit.pembukuan.rincianaba.repo;

import com.motokredit.pembukuan.rincianaba.domain.RincianAbaDepositoPerpanjangan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RincianAbaDepositoPerpanjanganRepository
    extends JpaRepository<RincianAbaDepositoPerpanjangan, Long> {

  List<RincianAbaDepositoPerpanjangan> findByRincianAbaIdOrderByUrutanAsc(Long rincianAbaId);

  long countByRincianAbaId(Long rincianAbaId);

  @Query(
      "SELECT COALESCE(MAX(p.urutan), 0) FROM RincianAbaDepositoPerpanjangan p"
          + " WHERE p.rincianAbaId = :rincianAbaId")
  int findMaxUrutanByRincianAbaId(@Param("rincianAbaId") Long rincianAbaId);
}
