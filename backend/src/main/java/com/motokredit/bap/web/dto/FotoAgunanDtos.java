package com.motokredit.bap.web.dto;

import java.time.Instant;
import java.util.List;

public final class FotoAgunanDtos {

  private FotoAgunanDtos() {}

  public record ListItem(
      long id,
      String namaDebitur,
      Instant submittedAt,
      String submitterName,
      String nomorPolisi,
      boolean aktif,
      String klasifikasi,
      int cekUlangUpaya) {}

  public record PageResponse(List<ListItem> items, long total, int page, int size) {}

  public record FileItem(long id, String originalName, String folder, boolean hardOverride) {}

  public record FolderGroup(String label, List<FileItem> files) {}

  public record Detail(
      long id,
      String namaDebitur,
      Instant submittedAt,
      boolean aktif,
      String klasifikasi,
      int cekUlangUpaya,
      List<FolderGroup> folders) {}
}
