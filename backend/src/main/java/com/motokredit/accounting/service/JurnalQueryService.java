package com.motokredit.accounting.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.web.dto.JournalEntryResponse;
import com.motokredit.accounting.web.dto.JournalLineResponse;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Phase 6.3.1 — baca daftar jurnal AUTO (tanpa create manual). */
@Service
public class JurnalQueryService {

  private final JournalEntryRepository entryRepository;
  private final JournalLineRepository lineRepository;
  private final ChartOfAccountRepository coaRepository;

  public JurnalQueryService(
      JournalEntryRepository entryRepository,
      JournalLineRepository lineRepository,
      ChartOfAccountRepository coaRepository) {
    this.entryRepository = entryRepository;
    this.lineRepository = lineRepository;
    this.coaRepository = coaRepository;
  }

  @Transactional(readOnly = true)
  public List<JournalEntryResponse> list(LocalDate from, LocalDate to) {
    List<JournalEntry> entries;
    if (from != null && to != null) {
      entries = entryRepository.findByBusinessDateBetweenOrderByIdAsc(from, to);
    } else if (from != null) {
      entries = entryRepository.findByBusinessDateBetweenOrderByIdAsc(from, from);
    } else if (to != null) {
      entries = entryRepository.findByBusinessDateBetweenOrderByIdAsc(to, to);
    } else {
      // default: semua (MVP kecil) — FE biasanya filter tanggal sistem
      entries = entryRepository.findAll();
      entries.sort((a, b) -> Long.compare(a.getId(), b.getId()));
    }

    if (entries.isEmpty()) {
      return List.of();
    }

    List<Long> ids = entries.stream().map(JournalEntry::getId).toList();
    List<JournalLine> allLines =
        lineRepository.findByJournalEntryIdInOrderByJournalEntryIdAscLineNoAsc(ids);
    Map<Long, List<JournalLine>> linesByEntry =
        allLines.stream().collect(Collectors.groupingBy(JournalLine::getJournalEntryId));

    Map<Long, ChartOfAccount> coaById = new HashMap<>();
    for (ChartOfAccount c : coaRepository.findAll()) {
      coaById.put(c.getId(), c);
    }

    List<JournalEntryResponse> out = new ArrayList<>();
    for (JournalEntry e : entries) {
      List<JournalLineResponse> lines = new ArrayList<>();
      for (JournalLine ln : linesByEntry.getOrDefault(e.getId(), List.of())) {
        ChartOfAccount c = coaById.get(ln.getCoaId());
        lines.add(
            new JournalLineResponse(
                ln.getLineNo(),
                ln.getCoaId(),
                c != null ? c.getKode() : null,
                c != null ? c.getNama() : null,
                ln.getSide(),
                ln.getNominal(),
                ln.getKeteranganSistem(),
                ln.getKeteranganUser()));
      }
      out.add(
          new JournalEntryResponse(
              e.getId(),
              e.getBusinessDate(),
              e.getEventType(),
              e.getKeterangan(),
              e.getKeteranganTeller(),
              e.getSourceType(),
              e.getSourceId(),
              e.getLoanContractId(),
              e.getEodRunId(),
              e.getCreatedAt(),
              lines));
    }
    return out;
  }
}
