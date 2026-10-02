package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiLedgerLokalLineRepository
    extends JpaRepository<TransaksiLedgerLokalLine, Long> {

  List<TransaksiLedgerLokalLine> findByLedgerIdOrderByLineNoAsc(Long ledgerId);

  List<TransaksiLedgerLokalLine> findByLedgerIdInOrderByLedgerIdAscLineNoAsc(
      Collection<Long> ledgerIds);
}
