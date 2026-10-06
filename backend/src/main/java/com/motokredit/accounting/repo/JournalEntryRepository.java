package com.motokredit.accounting.repo;

import com.motokredit.accounting.domain.JournalEntry;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {

  List<JournalEntry> findByBusinessDateBetweenOrderByIdAsc(LocalDate from, LocalDate to);

  List<JournalEntry> findByBusinessDateBetweenOrderByCreatedAtDescIdDesc(
      LocalDate from, LocalDate to);

  List<JournalEntry> findByBusinessDateOrderByIdAsc(LocalDate businessDate);

  List<JournalEntry> findByLoanContractIdOrderByIdAsc(Long loanContractId);

  List<JournalEntry> findByLoanContractIdInAndBusinessDateBetweenOrderByBusinessDateAscIdAsc(
      Collection<Long> loanContractIds, LocalDate from, LocalDate to);

  Optional<JournalEntry> findFirstBySourceTypeAndSourceIdOrderByIdAsc(
      String sourceType, Long sourceId);

  List<JournalEntry> findBySourceTypeAndSourceIdOrderByIdAsc(String sourceType, Long sourceId);

  List<JournalEntry> findBySourceTypeAndSourceIdInOrderByIdAsc(
      String sourceType, Collection<Long> sourceIds);

  boolean existsByEventTypeAndBusinessDate(String eventType, LocalDate businessDate);
}
