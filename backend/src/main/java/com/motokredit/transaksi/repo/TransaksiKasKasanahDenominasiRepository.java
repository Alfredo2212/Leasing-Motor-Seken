package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiKasKasanahDenominasi;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiKasKasanahDenominasiRepository
    extends JpaRepository<TransaksiKasKasanahDenominasi, Long> {

  List<TransaksiKasKasanahDenominasi> findByTransaksiIdOrderByPecahanDesc(Long transaksiId);

  List<TransaksiKasKasanahDenominasi> findByTransaksiIdInOrderByPecahanDesc(List<Long> transaksiIds);
}
