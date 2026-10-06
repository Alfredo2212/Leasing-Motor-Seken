package com.motokredit.pembukuan.inventaris.repo;

import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiInventarisRepository extends JpaRepository<TransaksiInventaris, Long> {

  Optional<TransaksiInventaris> findByOtorisasiRequestId(Long otorisasiRequestId);

  Optional<TransaksiInventaris> findByNomorInventaris(String nomorInventaris);
}
