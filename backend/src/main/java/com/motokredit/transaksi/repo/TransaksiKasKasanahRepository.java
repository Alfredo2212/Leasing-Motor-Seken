package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiKasKasanahRepository extends JpaRepository<TransaksiKasKasanah, Long> {

  Optional<TransaksiKasKasanah> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiKasKasanah> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);
}
