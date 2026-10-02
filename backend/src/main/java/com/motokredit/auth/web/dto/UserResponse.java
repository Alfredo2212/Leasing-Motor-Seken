package com.motokredit.auth.web.dto;

import com.motokredit.access.web.dto.UserLimitsDto;
import java.util.List;

public record UserResponse(
    Long id,
    String username,
    String fullName,
    boolean sa,
    boolean active,
    boolean mustChangePassword,
    boolean passwordExpired,
    List<String> menus,
    List<String> hakOtorisasi,
    UserLimitsDto limits
) {
}
