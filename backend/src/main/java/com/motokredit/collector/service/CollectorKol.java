package com.motokredit.collector.service;

import java.util.ArrayList;
import java.util.List;

/** Mapping KOL Collector: L=1 … M=5 (EDGE §4.3). */
public final class CollectorKol {

  public static final short L = 1;
  public static final short DPK = 2;
  public static final short KL = 3;
  public static final short D = 4;
  public static final short M = 5;

  public record Flags(boolean l, boolean dpk, boolean kl, boolean d, boolean m) {

    public boolean any() {
      return l || dpk || kl || d || m;
    }

    public boolean matches(Short kol) {
      if (kol == null) {
        return false;
      }
      return switch (kol.intValue()) {
        case L -> l;
        case DPK -> dpk;
        case KL -> kl;
        case D -> d;
        case M -> m;
        default -> false;
      };
    }

    public List<Short> selected() {
      List<Short> out = new ArrayList<>();
      if (l) {
        out.add(L);
      }
      if (dpk) {
        out.add(DPK);
      }
      if (kl) {
        out.add(KL);
      }
      if (d) {
        out.add(D);
      }
      if (m) {
        out.add(M);
      }
      return out;
    }
  }

  private CollectorKol() {}
}
