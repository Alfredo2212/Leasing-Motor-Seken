package com.motokredit.scoring.repo;

import com.motokredit.scoring.domain.ScoringParameter;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoringParameterRepository extends JpaRepository<ScoringParameter, Short> {}
