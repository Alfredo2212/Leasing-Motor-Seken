package com.motokredit.master.coa.repo;

import com.motokredit.master.coa.domain.CoaWarnaSettings;
import com.motokredit.master.coa.domain.CoaWarnaSettingsId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoaWarnaSettingsRepository
    extends JpaRepository<CoaWarnaSettings, CoaWarnaSettingsId> {

  List<CoaWarnaSettings> findAllByOrderByRootKodeAscLevelAsc();
}
