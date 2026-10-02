package com.motokredit.auth.web.dto;

import com.motokredit.access.web.dto.UserLimitsDto;
import java.time.Instant;
import java.util.List;

public record UserResponse(
    Long id,
    String username,
    String fullName,
    boolean sa,
    boolean active,
    boolean mustChangePassword,
    boolean passwordExpired,
    Integer passwordDaysLeft,
    Instant lastLoginAt,
    int sessionIdleMinutes,
    List<String> menus,
    List<String> hakOtorisasi,
    UserLimitsDto limits
) {
}
