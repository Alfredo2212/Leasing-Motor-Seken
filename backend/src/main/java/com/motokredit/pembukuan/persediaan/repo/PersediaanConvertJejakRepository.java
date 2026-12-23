package com.motokredit.pembukuan.persediaan.repo;

import com.motokredit.pembukuan.persediaan.domain.PersediaanConvertJejak;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersediaanConvertJejakRepository
    extends JpaRepository<PersediaanConvertJejak, Long> {

  List<PersediaanConvertJejak> findByPersediaanIdOrderByIdDesc(Long persediaanId);

  Optional<PersediaanConvertJejak> findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
      Long persediaanId);

  boolean existsByPersediaanIdAndReversedFalse(Long persediaanId);

  /** True hanya jika convert dengan jurnal ini terbukti sudah di-reverse. Tanpa jejak = false. */
  boolean existsByJournalEntryIdAndReversedTrue(Long journalEntryId);
}
