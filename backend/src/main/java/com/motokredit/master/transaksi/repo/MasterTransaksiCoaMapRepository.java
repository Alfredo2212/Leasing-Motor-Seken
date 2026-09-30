package com.motokredit.master.transaksi.repo;

import com.motokredit.master.transaksi.domain.MasterTransaksiCoaMap;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MasterTransaksiCoaMapRepository extends JpaRepository<MasterTransaksiCoaMap, Long> {

  List<MasterTransaksiCoaMap> findByUserIdOrderByMappingCodeAsc(Long userId);

  Optional<MasterTransaksiCoaMap> findByUserIdAndMappingCode(Long userId, String mappingCode);

  List<MasterTransaksiCoaMap> findByMappingCode(String mappingCode);
}
