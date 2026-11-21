package com.xentrix.hq.web.dto;

import java.util.List;

public record HqPackageCatalogResponse(List<Item> delta, List<Item> full) {

  public record Item(String versionLabel, String source, String fromHint, String artifactHint) {}
}
