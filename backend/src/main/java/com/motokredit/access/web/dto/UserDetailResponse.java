package com.motokredit.access.web.dto;

import java.util.List;

public record UserDetailResponse(
    Long id,
    String username,
    String fullName,
    boolean sa,
    boolean active,
    List<String> menus,
    List<String> hakOtorisasi,
    UserLimitsDto limits
) {
}
