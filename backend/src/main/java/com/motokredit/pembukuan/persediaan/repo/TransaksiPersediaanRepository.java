package com.motokredit.pembukuan.persediaan.repo;

import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiPersediaanRepository extends JpaRepository<TransaksiPersediaan, Long> {

  List<TransaksiPersediaan> findByJenisAndStatusOrderByIdDesc(String jenis, String status);

  List<TransaksiPersediaan> findByJenisAndStatusAndCoaDebetIdOrderByIdDesc(
      String jenis, String status, Long coaDebetId);

  List<TransaksiPersediaan> findByJenisAndStatusAndCoaDebetIdAndHarga(
      String jenis, String status, Long coaDebetId, java.math.BigDecimal harga);

  List<TransaksiPersediaan> findByJenisOrderByIdDesc(String jenis);

  List<TransaksiPersediaan> findByStatusOrderByIdDesc(String status);
}
