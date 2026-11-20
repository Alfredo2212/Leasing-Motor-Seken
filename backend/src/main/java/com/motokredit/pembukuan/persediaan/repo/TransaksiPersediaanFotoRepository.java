package com.motokredit.pembukuan.persediaan.repo;

import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaanFoto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiPersediaanFotoRepository
    extends JpaRepository<TransaksiPersediaanFoto, Long> {

  List<TransaksiPersediaanFoto> findByPersediaanIdOrderByUrutanAscIdAsc(Long persediaanId);

  long countByPersediaanId(Long persediaanId);
}
