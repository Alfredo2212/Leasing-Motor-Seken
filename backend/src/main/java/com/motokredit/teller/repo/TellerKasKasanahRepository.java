package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerKasKasanah;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerKasKasanahRepository extends JpaRepository<TellerKasKasanah, Long> {

  List<TellerKasKasanah> findByUserTellerIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalTransaksi);
}
