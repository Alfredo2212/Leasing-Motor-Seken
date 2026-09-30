package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerKasKasanah;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerKasKasanahRepository extends JpaRepository<TellerKasKasanah, Long> {

  Optional<TellerKasKasanah> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TellerKasKasanah> findByUserTellerIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalTransaksi);
}
