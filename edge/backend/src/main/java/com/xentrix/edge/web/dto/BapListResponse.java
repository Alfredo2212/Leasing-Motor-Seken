package com.xentrix.edge.web.dto;

import java.time.Instant;
import java.util.List;

public record BapListResponse(List<Item> items) {

  public record Item(long id, String namaDebitur, Instant submittedAt, String syncStatus) {}
}
