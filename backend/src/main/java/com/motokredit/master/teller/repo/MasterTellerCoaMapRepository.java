package com.motokredit.master.teller.repo;

import com.motokredit.master.teller.domain.MasterTellerCoaMap;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MasterTellerCoaMapRepository extends JpaRepository<MasterTellerCoaMap, Long> {

  List<MasterTellerCoaMap> findByUserIdOrderByMappingCodeAsc(Long userId);

  Optional<MasterTellerCoaMap> findByUserIdAndMappingCode(Long userId, String mappingCode);

  List<MasterTellerCoaMap> findByMappingCode(String mappingCode);
}
