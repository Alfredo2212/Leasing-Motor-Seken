package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.KasKasanahDenominasiStok;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KasKasanahDenominasiStokRepository
    extends JpaRepository<KasKasanahDenominasiStok, Long> {

  List<KasKasanahDenominasiStok> findByKodeCabang(String kodeCabang);

  Optional<KasKasanahDenominasiStok> findByKodeCabangAndDenominasiId(
      String kodeCabang, Long denominasiId);

  void deleteByKodeCabang(String kodeCabang);
}
