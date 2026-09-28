package com.motokredit.master.parameter.repo;

import com.motokredit.master.parameter.domain.LiburTambahan;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiburTambahanRepository extends JpaRepository<LiburTambahan, LocalDate> {
}
