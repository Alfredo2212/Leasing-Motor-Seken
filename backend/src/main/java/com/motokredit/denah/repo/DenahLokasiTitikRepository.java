package com.motokredit.denah.repo;

import com.motokredit.denah.domain.DenahJenis;
import com.motokredit.denah.domain.DenahLokasiTitik;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DenahLokasiTitikRepository extends JpaRepository<DenahLokasiTitik, Long> {

  List<DenahLokasiTitik> findByDebiturIdOrderByIdAsc(Long debiturId);

  Optional<DenahLokasiTitik> findFirstByDebiturIdAndJenis(Long debiturId, DenahJenis jenis);
}
