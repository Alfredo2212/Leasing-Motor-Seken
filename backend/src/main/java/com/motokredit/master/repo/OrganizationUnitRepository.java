package com.motokredit.master.repo;

import com.motokredit.master.domain.OrganizationUnit;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationUnitRepository extends JpaRepository<OrganizationUnit, Long> {

  Optional<OrganizationUnit> findFirstByOrderByIdAsc();

  boolean existsByKodeIgnoreCase(String kode);
}
