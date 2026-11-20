package com.motokredit.access.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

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
    /** Union jenis di semua cabang (gate kasar /me). */
    List<String> hakOtorisasi,
    /** Limit di home cabang user. */
    UserLimitsDto limits,
    /** jenis → list kode_cabang konkret. */
    Map<String, List<String>> hakOtorisasiByCabang,
    /** kode_cabang → limits. */
    Map<String, UserLimitsDto> limitsByCabang) {}
