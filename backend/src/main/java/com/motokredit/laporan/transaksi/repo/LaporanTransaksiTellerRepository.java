package com.motokredit.laporan.transaksi.repo;

import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Union logis transaksi teller XX 01–15 (satu query per tabel sumber). Hanya status POSTED /
 * REVERSED (reversal: POSTED saja). Filter tanggal bisnis + user + txnCode + q di server.
 */
public interface LaporanTransaksiTellerRepository extends JpaRepository<TransaksiDeposit, Long> {

  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        t.kodeTransaksi,
        t.createdAt,
        t.tanggalSetor,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.txnCode,
        t.keterangan,
        t.nominal,
        t.status,
        d.cif,
        d.namaLengkap,
        t.nomorRekeningKredit
      )
      FROM TransaksiDeposit t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      LEFT JOIN LoanContract l ON l.id = t.loanContractId
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE t.kodeTransaksi IS NOT NULL
        AND t.status IN ('POSTED', 'REVERSED')
        AND t.tanggalSetor BETWEEN :from AND :to
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (:txnCode IS NULL OR t.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorRekeningKredit, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findDeposits(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        t.kodeTransaksi,
        t.createdAt,
        t.tanggalTarik,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.txnCode,
        t.keterangan,
        t.nominal,
        t.status,
        d.cif,
        d.namaLengkap,
        t.nomorRekeningKredit
      )
      FROM TransaksiWithdrawal t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      LEFT JOIN LoanContract l ON l.id = t.loanContractId
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE t.kodeTransaksi IS NOT NULL
        AND t.status IN ('POSTED', 'REVERSED')
        AND t.tanggalTarik BETWEEN :from AND :to
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (:txnCode IS NULL OR t.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorRekeningKredit, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findWithdrawals(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        t.kodeTransaksi,
        t.createdAt,
        t.tanggalTransfer,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.txnCode,
        t.keterangan,
        t.nominal,
        t.status,
        d.cif,
        d.namaLengkap,
        t.nomorRekeningSumber
      )
      FROM TransaksiTransfer t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      LEFT JOIN LoanContract l ON l.id = t.loanContractIdSumber
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE t.kodeTransaksi IS NOT NULL
        AND t.status IN ('POSTED', 'REVERSED')
        AND t.tanggalTransfer BETWEEN :from AND :to
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (:txnCode IS NULL OR t.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorRekeningSumber, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorRekeningTujuan, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findTransfers(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        t.kodeTransaksi,
        t.createdAt,
        t.tanggalTransaksi,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.txnCode,
        t.keterangan,
        t.nominal,
        t.status,
        d.cif,
        d.namaLengkap,
        t.nomorRekeningKredit
      )
      FROM TransaksiIncome t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      LEFT JOIN LoanContract l ON l.id = t.loanContractId
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE t.kodeTransaksi IS NOT NULL
        AND t.status IN ('POSTED', 'REVERSED')
        AND t.tanggalTransaksi BETWEEN :from AND :to
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (:txnCode IS NULL OR t.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorRekeningKredit, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findIncomes(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        t.kodeTransaksi,
        t.createdAt,
        t.tanggalTransaksi,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.txnCode,
        t.keterangan,
        t.nominal,
        t.status,
        d.cif,
        d.namaLengkap,
        t.nomorRekeningKredit
      )
      FROM TransaksiExpense t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      LEFT JOIN LoanContract l ON l.id = t.loanContractId
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE t.kodeTransaksi IS NOT NULL
        AND t.status IN ('POSTED', 'REVERSED')
        AND t.tanggalTransaksi BETWEEN :from AND :to
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (:txnCode IS NULL OR t.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorRekeningKredit, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findExpenses(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        t.kodeTransaksi,
        t.createdAt,
        t.tanggalTransaksi,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.txnCode,
        t.keterangan,
        t.nominal,
        t.status,
        null,
        null,
        null
      )
      FROM TransaksiKasKasanah t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.kodeTransaksi IS NOT NULL
        AND t.status IN ('POSTED', 'REVERSED')
        AND t.tanggalTransaksi BETWEEN :from AND :to
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (:txnCode IS NULL OR t.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findKasKasanah(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        t.kodeTransaksi,
        t.createdAt,
        t.tanggalTransaksi,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.txnCode,
        t.keterangan,
        t.nominal,
        t.status,
        null,
        null,
        null
      )
      FROM TransaksiLedgerLokal t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.kodeTransaksi IS NOT NULL
        AND t.status IN ('POSTED', 'REVERSED')
        AND t.tanggalTransaksi BETWEEN :from AND :to
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (:txnCode IS NULL OR t.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findLedgerLokal(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  /**
   * Reversal (XX=14): tanggal bisnis dari journal_entry terkait. Hanya status POSTED (bukan
   * MENUNGGU_OTOR). Baris sumber yang direversal tetap dari tabel aslinya (status REVERSED).
   */
  @Query(
      """
      SELECT new com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow(
        r.kodeTransaksi,
        r.createdAt,
        je.businessDate,
        r.userPengajuId,
        u.username,
        u.fullName,
        r.txnCode,
        r.alasan,
        r.nominal,
        r.status,
        d.cif,
        d.namaLengkap,
        l.nomorRekeningKredit
      )
      FROM TransaksiReversal r
      JOIN JournalEntry je ON je.sourceType = 'TRANSAKSI_REVERSAL' AND je.sourceId = r.id
      LEFT JOIN UserAccount u ON u.id = r.userPengajuId
      LEFT JOIN LoanContract l ON l.id = r.loanContractId
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE r.kodeTransaksi IS NOT NULL
        AND r.status = 'POSTED'
        AND je.businessDate BETWEEN :from AND :to
        AND (:userId IS NULL OR r.userPengajuId = :userId)
        AND (:txnCode IS NULL OR r.txnCode = :txnCode)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(r.kodeTransaksi, '')) LIKE :q
          OR LOWER(COALESCE(r.alasan, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(l.nomorRekeningKredit, '')) LIKE :q
        )
      """)
  List<LaporanTransaksiTellerListRow> findReversals(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("userId") Long userId,
      @Param("txnCode") String txnCode,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);
}
