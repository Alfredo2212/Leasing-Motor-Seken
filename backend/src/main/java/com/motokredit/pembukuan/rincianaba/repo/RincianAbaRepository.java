package com.motokredit.pembukuan.rincianaba.repo;

import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RincianAbaRepository extends JpaRepository<RincianAba, Long> {

  Optional<RincianAba> findByCoaIdAndStatus(Long coaId, String status);

  boolean existsByCoaIdAndStatus(Long coaId, String status);

  Optional<RincianAba> findByJenisAndCoaIdAndStatus(String jenis, Long coaId, String status);

  boolean existsByJenisAndCoaIdAndStatus(String jenis, Long coaId, String status);

  boolean existsByJenisAndCoaIdAndNomorRekening(String jenis, Long coaId, String nomorRekening);

  boolean existsByJenisAndCoaIdAndNomorRekeningAndIdNot(
      String jenis, Long coaId, String nomorRekening, Long id);

  Optional<RincianAba> findByIdAndJenisAndCoaIdAndStatus(
      Long id, String jenis, Long coaId, String status);

  List<RincianAba> findByJenisAndCoaIdAndStatusOrderByTanggalBukaDescIdDesc(
      String jenis, Long coaId, String status);

  List<RincianAba> findByJenisAndCoaIdInOrderByTanggalBukaDescIdDesc(
      String jenis, Collection<Long> coaIds);

  List<RincianAba> findByJenisAndCoaIdOrderByTanggalBukaDescIdDesc(String jenis, Long coaId);

  List<RincianAba> findBySourceTxnTypeAndSourceTxnId(String sourceTxnType, Long sourceTxnId);

  List<RincianAba> findByCoaIdAndJenisOrderByIdAsc(Long coaId, String jenis);

  /**
   * Deposito aktif yang sudah jatuh tempo dan memenuhi syarat perpanjangan
   * (sama logika {@code canPerpanjang} di {@link com.motokredit.pembukuan.rincianaba.service.RincianAbaService}).
   */
  @Query("""
      SELECT COUNT(r) FROM RincianAba r
      WHERE r.jenis = :jenis
        AND r.status = :status
        AND r.tanggalJatuhTempo IS NOT NULL
        AND r.jangkaWaktuBulan >= 1
        AND r.tanggalJatuhTempo <= :systemDate
      """)
  long countDepositoPerpanjanganDue(
      @Param("jenis") String jenis,
      @Param("status") String status,
      @Param("systemDate") LocalDate systemDate);

  @Query("""
      SELECT COUNT(r) FROM RincianAba r
      WHERE r.jenis = :jenis
        AND r.status = :status
        AND r.tanggalJatuhTempo IS NOT NULL
        AND r.jangkaWaktuBulan >= 1
        AND r.tanggalJatuhTempo <= :systemDate
        AND r.kodeCabang IN :scope
      """)
  long countDepositoPerpanjanganDueInScope(
      @Param("jenis") String jenis,
      @Param("status") String status,
      @Param("systemDate") LocalDate systemDate,
      @Param("scope") Collection<String> scope);
}
