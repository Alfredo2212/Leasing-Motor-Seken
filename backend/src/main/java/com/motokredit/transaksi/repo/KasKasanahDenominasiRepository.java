package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KasKasanahDenominasiRepository extends JpaRepository<KasKasanahDenominasi, Long> {

  List<KasKasanahDenominasi> findAllByOrderByNilaiDesc();

  Optional<KasKasanahDenominasi> findByNilai(int nilai);

  boolean existsByNilai(int nilai);
}
