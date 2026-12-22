package com.motokredit.pembukuan.persediaan.repo;

import com.motokredit.pembukuan.persediaan.domain.PersediaanPengkinianJejak;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersediaanPengkinianJejakRepository
    extends JpaRepository<PersediaanPengkinianJejak, Long> {

  List<PersediaanPengkinianJejak> findByPersediaanIdOrderByIdAsc(Long persediaanId);

  Optional<PersediaanPengkinianJejak> findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
      Long persediaanId);

  boolean existsByPersediaanIdAndReversedFalse(Long persediaanId);

  Optional<PersediaanPengkinianJejak> findByJournalEntryId(Long journalEntryId);
}
