package com.motokredit.otorisasi.repo;

import com.motokredit.otorisasi.domain.OtorisasiEmailLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtorisasiEmailLogRepository
    extends JpaRepository<OtorisasiEmailLog, OtorisasiEmailLog.Pk> {

  boolean existsByRequestIdAndKind(Long requestId, String kind);
}
