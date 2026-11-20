package com.motokredit.kehadiran.repo;

import com.motokredit.kehadiran.domain.KehadiranPoint;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KehadiranPointRepository extends JpaRepository<KehadiranPoint, String> {

  List<KehadiranPoint> findByAktifTrueOrderByKodeCabangAsc();
}
