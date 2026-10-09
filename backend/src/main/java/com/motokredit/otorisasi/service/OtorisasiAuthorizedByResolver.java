package com.motokredit.otorisasi.service;

import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Resolve user otor untuk atribut jurnal {@code authorized_by_user_id} dari snapshot SETUJU.
 *
 * <p>Snapshot SETUJU ditulis sebelum post (MEJA / Inbox). Jika request id null atau tidak ada
 * snapshot SETUJU, mengembalikan null (UI tampil {@code -}) — posting tetap jalan.
 */
@Component
public class OtorisasiAuthorizedByResolver {

  private final OtorisasiSnapshotRepository snapshotRepository;

  public OtorisasiAuthorizedByResolver(OtorisasiSnapshotRepository snapshotRepository) {
    this.snapshotRepository = snapshotRepository;
  }

  /**
   * @param otorisasiRequestId id request otorisasi terkait posting; null jika under-limit / tanpa
   *     otor
   * @return {@code user_otor_id} dari snapshot SETUJU terakhir, atau null
   */
  public Long resolveAuthorizedByUserId(Long otorisasiRequestId) {
    if (otorisasiRequestId == null) {
      return null;
    }
    List<OtorisasiSnapshot> snaps =
        snapshotRepository.findByOtorisasiRequestIdOrderByCreatedAtAsc(otorisasiRequestId);
    Long last = null;
    for (OtorisasiSnapshot snap : snaps) {
      if (snap == null) {
        continue;
      }
      if (OtorisasiKeputusan.SETUJU.equals(snap.getKeputusan()) && snap.getUserOtorId() != null) {
        last = snap.getUserOtorId();
      }
    }
    return last;
  }

  /**
   * Batch resolve: request id → {@code user_otor_id} dari snapshot SETUJU terakhir. Request tanpa
   * SETUJU tidak masuk map.
   */
  public Map<Long, Long> resolveAuthorizedByUserIds(Collection<Long> otorisasiRequestIds) {
    if (otorisasiRequestIds == null || otorisasiRequestIds.isEmpty()) {
      return Map.of();
    }
    Set<Long> ids = new HashSet<>();
    for (Long id : otorisasiRequestIds) {
      if (id != null) {
        ids.add(id);
      }
    }
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, Long> out = new HashMap<>();
    for (OtorisasiSnapshot snap :
        snapshotRepository.findByOtorisasiRequestIdInOrderByCreatedAtAsc(ids)) {
      if (snap == null || snap.getOtorisasiRequestId() == null) {
        continue;
      }
      if (OtorisasiKeputusan.SETUJU.equals(snap.getKeputusan()) && snap.getUserOtorId() != null) {
        out.put(snap.getOtorisasiRequestId(), snap.getUserOtorId());
      }
    }
    return out;
  }
}
