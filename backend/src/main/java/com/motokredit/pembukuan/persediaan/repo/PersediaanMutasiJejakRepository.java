package com.motokredit.pembukuan.persediaan.repo;

import com.motokredit.pembukuan.persediaan.domain.PersediaanMutasiJejak;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersediaanMutasiJejakRepository extends JpaRepository<PersediaanMutasiJejak, Long> {

  List<PersediaanMutasiJejak> findByPersediaanIdOrderByIdAsc(Long persediaanId);

  Optional<PersediaanMutasiJejak> findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
      Long persediaanId);

  boolean existsByPersediaanIdAndReversedFalse(Long persediaanId);

  Optional<PersediaanMutasiJejak> findByJournalEntryId(Long journalEntryId);
}
