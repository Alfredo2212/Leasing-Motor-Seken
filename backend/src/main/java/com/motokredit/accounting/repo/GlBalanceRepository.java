package com.motokredit.accounting.repo;

import com.motokredit.accounting.domain.GlBalance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GlBalanceRepository extends JpaRepository<GlBalance, Long> {}
