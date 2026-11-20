package com.motokredit.edge.sync;

import com.motokredit.edge.EdgeFeatureGate;
import org.springframework.stereotype.Service;

@Service
public class EdgeKehadiranPushTrigger implements EdgeKehadiranPushNotifier {

  private final EdgeFeatureGate edgeFeatureGate;
  private final EdgeSyncWorker edgeSyncWorker;

  public EdgeKehadiranPushTrigger(EdgeFeatureGate edgeFeatureGate, EdgeSyncWorker edgeSyncWorker) {
    this.edgeFeatureGate = edgeFeatureGate;
    this.edgeSyncWorker = edgeSyncWorker;
  }

  @Override
  public void requestPushSoon() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return;
    }
    edgeSyncWorker.enqueuePushKehadiran();
  }
}
