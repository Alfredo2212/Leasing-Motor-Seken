package com.motokredit.cabang.repo;

import com.motokredit.cabang.domain.MasterCabang;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MasterCabangRepository extends JpaRepository<MasterCabang, String> {

  List<MasterCabang> findAllByOrderByKodeCabangAsc();

  /** {@code null} jika tabel kosong. */
  @Query(value = "SELECT MAX(CAST(kode_cabang AS INTEGER)) FROM master_cabang", nativeQuery = true)
  Integer findMaxKodeAsInt();
}
