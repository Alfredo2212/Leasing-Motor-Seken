package com.motokredit.edge;

/**
 * Nama flag user terkait Edge. Kolom DB / push payload di PHASE 2.4 — di 2.0 hanya kunci nama.
 */
public final class EdgeUserFlags {

  /**
   * Toggle Pengaturan user: Akses Edge (default ON saat seed 2.4). Kill-switch login Edge setelah
   * push.
   */
  public static final String AKSES_EDGE = "akses_edge";

  /** Field JSON push user: daftar {@code edge_menu_codes}. */
  public static final String EDGE_MENU_CODES = "edge_menu_codes";

  private EdgeUserFlags() {}
}
