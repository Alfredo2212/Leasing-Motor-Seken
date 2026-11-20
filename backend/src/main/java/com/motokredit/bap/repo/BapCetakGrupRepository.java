package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapCetakGrup;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BapCetakGrupRepository extends JpaRepository<BapCetakGrup, Long> {

  List<BapCetakGrup> findAllByOrderByNamaAsc();
}
