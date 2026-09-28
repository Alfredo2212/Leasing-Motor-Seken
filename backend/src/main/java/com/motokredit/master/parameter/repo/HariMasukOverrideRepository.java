package com.motokredit.master.parameter.repo;

import com.motokredit.master.parameter.domain.HariMasukOverride;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HariMasukOverrideRepository extends JpaRepository<HariMasukOverride, LocalDate> {
}
