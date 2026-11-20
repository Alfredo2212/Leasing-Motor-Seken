package com.xentrix.edge.web.dto;

import java.util.List;

public record EdgeSessionResponse(
    boolean authenticated,
    Long coreUserId,
    String username,
    String fullName,
    List<String> edgeMenuCodes,
    boolean faceEnrolled,
    boolean faceVerifiedToday,
    String message) {

  public static EdgeSessionResponse anonymous(String message) {
    return new EdgeSessionResponse(false, null, null, null, List.of(), false, false, message);
  }
}
