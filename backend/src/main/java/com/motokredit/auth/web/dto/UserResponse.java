package com.motokredit.auth.web.dto;

public record UserResponse(
    Long id,
    String username,
    String fullName,
    boolean sa
) {
}
