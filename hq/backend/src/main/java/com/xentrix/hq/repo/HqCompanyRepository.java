package com.xentrix.hq.repo;

import com.xentrix.hq.domain.HqCompany;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HqCompanyRepository extends JpaRepository<HqCompany, Long> {

  List<HqCompany> findAllByOrderByNamaAsc();

  List<HqCompany> findByAktifTrueOrderByNamaAsc();
}
