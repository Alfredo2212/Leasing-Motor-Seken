package com.xentrix.hq.repo;

import com.xentrix.hq.domain.HqPackageRequest;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HqPackageRequestRepository extends JpaRepository<HqPackageRequest, Long> {

  // CAST pada cek IS NULL tanggal wajib: PostgreSQL tidak bisa menebak tipe parameternya.
  @Query(
      """
      SELECT r FROM HqPackageRequest r
      JOIN FETCH r.company c
      JOIN FETCH r.issuedBy u
      WHERE (:companyId IS NULL OR c.id = :companyId)
        AND (:kind IS NULL OR r.kind = :kind)
        AND (:versionLabel IS NULL OR r.versionLabel = :versionLabel)
        AND (CAST(:fromAt AS timestamp) IS NULL OR r.issuedAt >= :fromAt)
        AND (CAST(:toAt AS timestamp) IS NULL OR r.issuedAt <= :toAt)
      ORDER BY r.issuedAt DESC
      """)
  List<HqPackageRequest> search(
      @Param("companyId") Long companyId,
      @Param("kind") String kind,
      @Param("versionLabel") String versionLabel,
      @Param("fromAt") OffsetDateTime fromAt,
      @Param("toAt") OffsetDateTime toAt);
}
