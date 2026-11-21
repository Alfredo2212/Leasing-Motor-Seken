package com.xentrix.hq.web.dto;

public record HqSessionResponse(
    boolean authenticated, Long userId, String username, String fullName, String message) {

  public static HqSessionResponse anonymous(String message) {
    return new HqSessionResponse(false, null, null, null, message);
  }
}
