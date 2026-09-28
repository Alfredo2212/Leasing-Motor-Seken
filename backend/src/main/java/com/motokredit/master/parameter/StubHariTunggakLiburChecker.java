package com.motokredit.master.parameter;

import org.springframework.stereotype.Component;

/**
 * Stub — selalu false (belum ada data angsuran).
 * Ganti implementasi nyata di Module 4B.
 */
@Component
public class StubHariTunggakLiburChecker implements HariTunggakLiburChecker {

  @Override
  public boolean existsHariTunggakLiburPositive() {
    return false;
  }
}
