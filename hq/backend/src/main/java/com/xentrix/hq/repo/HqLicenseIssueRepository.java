package com.xentrix.hq.repo;

import com.xentrix.hq.domain.HqLicenseIssue;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HqLicenseIssueRepository extends JpaRepository<HqLicenseIssue, Long> {

  // CAST pada cek IS NULL tanggal wajib: PostgreSQL tidak bisa menebak tipe parameternya.
  @Query(
      """
      SELECT i FROM HqLicenseIssue i
      JOIN FETCH i.company c
      JOIN FETCH i.issuedBy u
      WHERE (:companyId IS NULL OR c.id = :companyId)
        AND (:kind IS NULL OR i.kind = :kind)
        AND (:mid IS NULL OR i.mid = :mid)
        AND (:seat IS NULL OR i.seat = :seat)
        AND (CAST(:fromAt AS timestamp) IS NULL OR i.issuedAt >= :fromAt)
        AND (CAST(:toAt AS timestamp) IS NULL OR i.issuedAt <= :toAt)
      ORDER BY i.issuedAt DESC
      """)
  List<HqLicenseIssue> search(
      @Param("companyId") Long companyId,
      @Param("kind") String kind,
      @Param("mid") String mid,
      @Param("seat") Integer seat,
      @Param("fromAt") OffsetDateTime fromAt,
      @Param("toAt") OffsetDateTime toAt);

  @Query(
      """
      SELECT DISTINCT i.seat FROM HqLicenseIssue i
      WHERE i.company.id = :companyId AND i.kind = 'BRANCH' AND i.mid = :mid AND i.seat IS NOT NULL
      ORDER BY i.seat ASC
      """)
  List<Integer> findIssuedBranchSeats(
      @Param("companyId") Long companyId, @Param("mid") String mid);

  @Query(
      """
      SELECT DISTINCT i.addonPaket FROM HqLicenseIssue i
      WHERE i.company.id = :companyId AND i.kind = 'MODULE'
      ORDER BY i.addonPaket ASC
      """)
  List<String> findLicensedAddons(@Param("companyId") Long companyId);
}
