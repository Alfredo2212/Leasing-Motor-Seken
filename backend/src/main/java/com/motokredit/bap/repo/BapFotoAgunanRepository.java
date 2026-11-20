package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapFotoAgunan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BapFotoAgunanRepository extends JpaRepository<BapFotoAgunan, Long> {

  List<BapFotoAgunan> findByKlasifikasiAndAktifTrue(String klasifikasi);
}
