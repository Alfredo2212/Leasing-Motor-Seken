package com.motokredit.accounting.repo;

import com.motokredit.accounting.domain.JournalLine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalLineRepository extends JpaRepository<JournalLine, Long> {

  List<JournalLine> findByJournalEntryIdOrderByLineNoAsc(Long journalEntryId);

  List<JournalLine> findByJournalEntryIdInOrderByJournalEntryIdAscLineNoAsc(
      List<Long> journalEntryIds);
}
