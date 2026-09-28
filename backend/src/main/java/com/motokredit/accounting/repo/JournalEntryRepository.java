package com.motokredit.accounting.repo;

import com.motokredit.accounting.domain.JournalEntry;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {

  List<JournalEntry> findByBusinessDateBetweenOrderByIdAsc(LocalDate from, LocalDate to);

  List<JournalEntry> findByBusinessDateOrderByIdAsc(LocalDate businessDate);

  List<JournalEntry> findByLoanContractIdOrderByIdAsc(Long loanContractId);
}
