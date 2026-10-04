package com.motokredit.pembukuan.rincianaba.repo;

import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
