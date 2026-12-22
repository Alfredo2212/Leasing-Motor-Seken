package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiLedgerLokalLineRepository
    extends JpaRepository<TransaksiLedgerLokalLine, Long> {

  List<TransaksiLedgerLokalLine> findByLedgerIdOrderByLineNoAsc(Long ledgerId);

  List<TransaksiLedgerLokalLine> findByPersediaanId(Long persediaanId);

  List<TransaksiLedgerLokalLine> findByLedgerIdInOrderByLedgerIdAscLineNoAsc(
      Collection<Long> ledgerIds);

  @Query(
      """
      SELECT l FROM TransaksiLedgerLokalLine l, TransaksiLedgerLokal h
      WHERE l.ledgerId = h.id
        AND l.coaId = :coaId
        AND h.status = 'POSTED'
        AND h.id <> :ledgerId
        AND (h.createdAt > :createdAt OR (h.createdAt = :createdAt AND h.id > :ledgerId))
      """)
  List<TransaksiLedgerLokalLine> findPostedLaterLinesOnCoa(
      @Param("coaId") Long coaId,
      @Param("ledgerId") Long ledgerId,
      @Param("createdAt") Instant createdAt);
}
