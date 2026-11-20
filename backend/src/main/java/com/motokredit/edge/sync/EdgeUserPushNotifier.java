package com.motokredit.edge.sync;

/** Trigger push user CORE→Edge (jadwal / event). */
public interface EdgeUserPushNotifier {

  void requestPushSoon();
}
