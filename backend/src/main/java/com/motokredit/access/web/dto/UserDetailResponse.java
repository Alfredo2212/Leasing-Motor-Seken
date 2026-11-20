package com.motokredit.access.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record UserDetailResponse(
    Long id,
    String username,
    String fullName,
    boolean sa,
    boolean active,
    String accountStatus,
    String nik,
    String email,
    String phone,
    String jabatan,
    String departemen,
    String roleLabel,
    LocalDate accessStartAt,
    LocalDate accessEndAt,
    Instant lastLoginAt,
    String notes,
    boolean hasAvatar,
    boolean aksesEdge,
    String homeBranch,
    List<String> menus,
    List<String> edgeMenus,
    List<String> hakOtorisasi,
    UserLimitsDto limits
) {
}
