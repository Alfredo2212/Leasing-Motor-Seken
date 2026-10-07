package com.motokredit.otorisasi.web.dto;

import java.util.List;

/**
 * Blok jurnal di detail otorisasi.
 *
 * <ul>
 *   <li>{@code PREVIEW} — dry-run untuk MENUNGGU (belum post)
 *   <li>{@code ACTUAL} — jurnal ter-post (Phase 2)
 *   <li>{@code NONE} — tidak ada preview/aktual untuk status/jenis ini
 * </ul>
 *
 * <p>Atribusi User/Otor sekali per blok (bukan per baris). PREVIEW: pengaju / assignee. ACTUAL:
 * dari journal entry pertama yang ter-post.
 */
public record OtorisasiJurnalBlockResponse(
    String mode,
    boolean available,
    String message,
    List<OtorisasiJurnalLineResponse> lines,
    Long createdByUserId,
    String createdByUsername,
    Long authorizedByUserId,
    String authorizedByUsername) {

  public static final String MODE_PREVIEW = "PREVIEW";
  public static final String MODE_ACTUAL = "ACTUAL";
  public static final String MODE_NONE = "NONE";

  public static OtorisasiJurnalBlockResponse preview(
      List<OtorisasiJurnalLineResponse> lines,
      Long createdByUserId,
      String createdByUsername,
      Long authorizedByUserId,
      String authorizedByUsername) {
    return new OtorisasiJurnalBlockResponse(
        MODE_PREVIEW,
        true,
        null,
        lines == null ? List.of() : lines,
        createdByUserId,
        createdByUsername,
        authorizedByUserId,
        authorizedByUsername);
  }

  public static OtorisasiJurnalBlockResponse previewUnavailable(String message) {
    return new OtorisasiJurnalBlockResponse(
        MODE_PREVIEW, false, message, List.of(), null, null, null, null);
  }

  public static OtorisasiJurnalBlockResponse actual(
      List<OtorisasiJurnalLineResponse> lines,
      Long createdByUserId,
      String createdByUsername,
      Long authorizedByUserId,
      String authorizedByUsername) {
    return new OtorisasiJurnalBlockResponse(
        MODE_ACTUAL,
        true,
        null,
        lines == null ? List.of() : lines,
        createdByUserId,
        createdByUsername,
        authorizedByUserId,
        authorizedByUsername);
  }

  public static OtorisasiJurnalBlockResponse none(String message) {
    return new OtorisasiJurnalBlockResponse(
        MODE_NONE, false, message, List.of(), null, null, null, null);
  }
}
