package com.motokredit.agunan.repo;

import com.motokredit.agunan.domain.AgunanFoto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgunanFotoRepository extends JpaRepository<AgunanFoto, Long> {

  List<AgunanFoto> findByAgunanIdOrderByUrutanAscIdAsc(Long agunanId);

  long countByAgunanId(Long agunanId);
}
