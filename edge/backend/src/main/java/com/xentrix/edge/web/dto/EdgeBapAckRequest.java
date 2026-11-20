package com.xentrix.edge.web.dto;

import java.util.List;

public record EdgeBapAckRequest(List<Long> importedIds, List<Failure> failed) {

  public record Failure(long id, boolean stopAuto) {}
}
