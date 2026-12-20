package com.motokredit.master.coa.repo;

import com.motokredit.master.coa.domain.ChartOfAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChartOfAccountRepository extends JpaRepository<ChartOfAccount, Long> {

  List<ChartOfAccount> findByLevelOrderByKodeAsc(short level);

  Optional<ChartOfAccount> findByKode(String kode);

  List<ChartOfAccount> findAllByOrderByKodeAsc();

  List<ChartOfAccount> findByParentIdOrderByKodeAsc(Long parentId);

  boolean existsByParentId(Long parentId);

  boolean existsByKode(String kode);

  boolean existsByCoaLabaRugiTrue();

  boolean existsByCoaLabaRugiTrueAndIdNot(Long id);

  boolean existsByCoaLabaRugiTahunLaluTrue();

  Optional<ChartOfAccount> findFirstByCoaLabaRugiTahunLaluTrueAndAktifTrue();

  boolean existsByCoaLabaRugiTahunLaluTrueAndIdNot(Long id);

  java.util.Optional<ChartOfAccount>
      findFirstByRakTrueAndRakKodeCabangAndAktifTrueAndKodeStartingWith(
          String rakKodeCabang, String kodePrefix);

  boolean existsByRakTrueAndRakKodeCabangAndKodeStartingWithAndIdNot(
      String rakKodeCabang, String kodePrefix, Long id);

  boolean existsByKhasanahTrue();

  boolean existsByKhasanahTrueAndIdNot(Long id);

  Optional<ChartOfAccount> findFirstByKhasanahTrue();
}
