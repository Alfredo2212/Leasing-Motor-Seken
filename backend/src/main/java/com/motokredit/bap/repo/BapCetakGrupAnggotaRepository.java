package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapCetakGrupAnggota;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BapCetakGrupAnggotaRepository extends JpaRepository<BapCetakGrupAnggota, Long> {

  List<BapCetakGrupAnggota> findByGrupId(Long grupId);

  Optional<BapCetakGrupAnggota> findByUserId(Long userId);

  List<BapCetakGrupAnggota> findByUserIdIn(Collection<Long> userIds);

  void deleteByGrupId(Long grupId);
}
