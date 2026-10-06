package com.motokredit.master.pembukuan.repo;

import com.motokredit.master.pembukuan.domain.MasterPembukuanGlobal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MasterPembukuanGlobalRepository
    extends JpaRepository<MasterPembukuanGlobal, Short> {}
