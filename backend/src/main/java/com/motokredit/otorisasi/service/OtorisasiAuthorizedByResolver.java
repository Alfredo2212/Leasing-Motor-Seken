package com.motokredit.otorisasi.service;

import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import java.util.List;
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
}
