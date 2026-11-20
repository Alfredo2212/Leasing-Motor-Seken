package com.motokredit.edge.sync;

import com.motokredit.edge.EdgeFeatureGate;
import org.springframework.stereotype.Service;

/**
 * Enqueue push user ke Edge setelah mutasi yang mempengaruhi login/menu Edge.
 * No-op jika lisensi EDGE belum aktif.
 */
@Service
public class EdgeUserPushTrigger implements EdgeUserPushNotifier {

  private final EdgeFeatureGate edgeFeatureGate;
  private final EdgeSyncWorker edgeSyncWorker;

  public EdgeUserPushTrigger(EdgeFeatureGate edgeFeatureGate, EdgeSyncWorker edgeSyncWorker) {
    this.edgeFeatureGate = edgeFeatureGate;
    this.edgeSyncWorker = edgeSyncWorker;
  }

  @Override
  public void requestPushSoon() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return;
    }
    edgeSyncWorker.enqueuePushUser();
  }
}
