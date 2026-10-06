package com.motokredit.pembukuan.bdd.repo;

import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiBddRepository extends JpaRepository<TransaksiBdd, Long> {

  Optional<TransaksiBdd> findByOtorisasiRequestId(Long otorisasiRequestId);
}
