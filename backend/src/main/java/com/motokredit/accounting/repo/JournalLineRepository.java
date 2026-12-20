package com.motokredit.accounting.repo;

import com.motokredit.accounting.domain.JournalLine;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JournalLineRepository extends JpaRepository<JournalLine, Long> {

  List<JournalLine> findByJournalEntryIdOrderByLineNoAsc(Long journalEntryId);

  List<JournalLine> findByJournalEntryIdInOrderByJournalEntryIdAscLineNoAsc(
      List<Long> journalEntryIds);

  boolean existsByKodeCabang(String kodeCabang);

  boolean existsByCoaId(Long coaId);

  /**
   * Saldo berjalan satu leaf pada satu tag cabang. Satu baris {@code [sumDebet, sumKredit]}.
   */
  @Query(
      """
      SELECT COALESCE(SUM(CASE WHEN l.side = 'D' THEN l.nominal ELSE 0 END), 0),
             COALESCE(SUM(CASE WHEN l.side = 'C' THEN l.nominal ELSE 0 END), 0)
      FROM JournalLine l
      WHERE l.coaId = :coaId
        AND l.kodeCabang = :cabang
      """)
  List<Object[]> sumDebetKreditCurrentForCabang(
      @Param("coaId") Long coaId, @Param("cabang") String cabang);

  /** Gate A (12.3): jumlah baris tanpa tag + tanggal bisnis paling awal. */
  @Query(
      """
      SELECT COUNT(l), MIN(e.businessDate)
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND (l.kodeCabang IS NULL OR TRIM(l.kodeCabang) = '')
      """)
  List<Object[]> countUntaggedAndEarliestBusinessDate();

  /**
   * Agregat debet/kredit per (coa, kode_cabang) — Gate B/C + pour SOD per tag.
   * Tiap baris: {@code [coaId, kodeCabang, sumDebet, sumKredit]}.
   */
  @Query(
      """
      SELECT l.coaId, l.kodeCabang,
             COALESCE(SUM(CASE WHEN l.side = 'D' THEN l.nominal ELSE 0 END), 0),
             COALESCE(SUM(CASE WHEN l.side = 'C' THEN l.nominal ELSE 0 END), 0)
      FROM JournalLine l
      WHERE l.kodeCabang IS NOT NULL AND TRIM(l.kodeCabang) <> ''
      GROUP BY l.coaId, l.kodeCabang
      """)
  List<Object[]> sumDebetKreditByCoaAndCabang();

  /**
   * Aggregate debet/kredit for opening balance: lines on {@code coaId} with {@code businessDate <
   * before}. Returns one row {@code [sumDebet, sumKredit]} (zeros when no prior lines).
   */
  @Query(
      """
      SELECT COALESCE(SUM(CASE WHEN l.side = 'D' THEN l.nominal ELSE 0 END), 0),
             COALESCE(SUM(CASE WHEN l.side = 'C' THEN l.nominal ELSE 0 END), 0)
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND l.coaId = :coaId
        AND e.businessDate < :before
      """)
  List<Object[]> sumDebetKreditBefore(
      @Param("coaId") Long coaId, @Param("before") LocalDate before);

  /**
   * Agregat debet/kredit per COA untuk posisi as-of: semua baris dengan {@code businessDate <=
   * asOf}. Tiap baris: {@code [coaId, sumDebet, sumKredit]}.
   */
  @Query(
      """
      SELECT l.coaId,
             COALESCE(SUM(CASE WHEN l.side = 'D' THEN l.nominal ELSE 0 END), 0),
             COALESCE(SUM(CASE WHEN l.side = 'C' THEN l.nominal ELSE 0 END), 0)
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND e.businessDate <= :asOf
      GROUP BY l.coaId
      """)
  List<Object[]> sumDebetKreditByCoaThrough(@Param("asOf") LocalDate asOf);

  /**
   * Agregat debet/kredit per (coa, kode_cabang) untuk posisi as-of. Tiap baris: {@code [coaId,
   * kodeCabang, sumDebet, sumKredit]}.
   */
  @Query(
      """
      SELECT l.coaId, l.kodeCabang,
             COALESCE(SUM(CASE WHEN l.side = 'D' THEN l.nominal ELSE 0 END), 0),
             COALESCE(SUM(CASE WHEN l.side = 'C' THEN l.nominal ELSE 0 END), 0)
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND e.businessDate <= :asOf
        AND l.kodeCabang IS NOT NULL AND TRIM(l.kodeCabang) <> ''
      GROUP BY l.coaId, l.kodeCabang
      """)
  List<Object[]> sumDebetKreditByCoaAndCabangThrough(@Param("asOf") LocalDate asOf);

  /**
   * Mutation lines for Buku Besar: leaf COA in {@code [from, to]}, ordered by business date,
   * entry createdAt, then line id. Each row is {@code [JournalLine, JournalEntry]}.
   */
  @Query(
      """
      SELECT l, e
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND l.coaId = :coaId
        AND e.businessDate BETWEEN :from AND :to
      ORDER BY e.businessDate ASC, e.createdAt ASC, l.id ASC
      """)
  List<Object[]> findLinesWithEntryByCoaAndBusinessDateBetween(
      @Param("coaId") Long coaId,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to);

  /**
   * Opening balance for one cabang tag. Returns one row {@code [sumDebet, sumKredit]}.
   */
  @Query(
      """
      SELECT COALESCE(SUM(CASE WHEN l.side = 'D' THEN l.nominal ELSE 0 END), 0),
             COALESCE(SUM(CASE WHEN l.side = 'C' THEN l.nominal ELSE 0 END), 0)
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND l.coaId = :coaId
        AND e.businessDate < :before
        AND l.kodeCabang = :cabang
      """)
  List<Object[]> sumDebetKreditBeforeForCabang(
      @Param("coaId") Long coaId,
      @Param("before") LocalDate before,
      @Param("cabang") String cabang);

  /**
   * Opening balance for konsolidasi: tags within {@code cabangs} (non-blank).
   */
  @Query(
      """
      SELECT COALESCE(SUM(CASE WHEN l.side = 'D' THEN l.nominal ELSE 0 END), 0),
             COALESCE(SUM(CASE WHEN l.side = 'C' THEN l.nominal ELSE 0 END), 0)
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND l.coaId = :coaId
        AND e.businessDate < :before
        AND l.kodeCabang IN :cabangs
      """)
  List<Object[]> sumDebetKreditBeforeForCabangsIn(
      @Param("coaId") Long coaId,
      @Param("before") LocalDate before,
      @Param("cabangs") List<String> cabangs);

  /**
   * Mutasi Buku Besar — satu cabang.
   */
  @Query(
      """
      SELECT l, e
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND l.coaId = :coaId
        AND e.businessDate BETWEEN :from AND :to
        AND l.kodeCabang = :cabang
      ORDER BY e.businessDate ASC, e.createdAt ASC, l.id ASC
      """)
  List<Object[]> findLinesWithEntryByCoaAndBusinessDateBetweenForCabang(
      @Param("coaId") Long coaId,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("cabang") String cabang);

  /**
   * Mutasi Buku Besar — mode {@code 000} (tags dalam scope).
   */
  @Query(
      """
      SELECT l, e
      FROM JournalLine l, JournalEntry e
      WHERE l.journalEntryId = e.id
        AND l.coaId = :coaId
        AND e.businessDate BETWEEN :from AND :to
        AND l.kodeCabang IN :cabangs
      ORDER BY e.businessDate ASC, e.createdAt ASC, l.id ASC
      """)
  List<Object[]> findLinesWithEntryByCoaAndBusinessDateBetweenForCabangsIn(
      @Param("coaId") Long coaId,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("cabangs") List<String> cabangs);
}
