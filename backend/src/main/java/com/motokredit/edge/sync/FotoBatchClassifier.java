package com.motokredit.edge.sync;

/** Klasifikasi paket yang baru masuk, setelah commit import. */
public interface FotoBatchClassifier {

  void onBatchArrived(Long bapId);
}
