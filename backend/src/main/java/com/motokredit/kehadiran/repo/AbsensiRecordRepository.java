package com.motokredit.kehadiran.repo;

import com.motokredit.kehadiran.domain.AbsensiRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AbsensiRecordRepository extends JpaRepository<AbsensiRecord, Long> {

  Optional<AbsensiRecord> findByCoreUserIdAndTanggal(Long coreUserId, LocalDate tanggal);

  List<AbsensiRecord> findByCoreUserIdAndTanggalBetweenOrderByTanggalAsc(
      Long coreUserId, LocalDate from, LocalDate to);

  List<AbsensiRecord> findByTanggalBetweenOrderByTanggalAscCoreUserIdAsc(
      LocalDate from, LocalDate to);
}
