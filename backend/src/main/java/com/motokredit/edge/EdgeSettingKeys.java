package com.motokredit.edge;

/**
 * Kunci setting Edge (bukan {@code menu_code}). Satu sumber nama — playbook PHASE 2.0.
 *
 * <p>{@link #SETTING_EDGE_URL_API} mewakili pasangan base URL + API key (persistensi di tabel
 * koneksi Edge pada PHASE 2.2).
 */
public final class EdgeSettingKeys {

  /** Base URL Edge + API key pull/push (1 CORE ↔ 1 URL). */
  public static final String SETTING_EDGE_URL_API = "SETTING_EDGE_URL_API";

  /** Model AI Foto Agunan — selaras menu {@code SETTING_MODEL_AI_FOTO_AGUNAN}. */
  public static final String SETTING_MODEL_AI_FOTO_AGUNAN = "SETTING_MODEL_AI_FOTO_AGUNAN";

  /** SMTP — selaras menu {@code SETTING_SMTP}. */
  public static final String SETTING_SMTP = "SETTING_SMTP";

  /**
   * Google API key Core outbound (Routes + Maps Static) — jangan expose ke Edge. Disimpan di
   * {@code integration_settings}.
   */
  public static final String SETTING_GOOGLE_API_KEY = "SETTING_GOOGLE_API_KEY";

  private EdgeSettingKeys() {}
}
