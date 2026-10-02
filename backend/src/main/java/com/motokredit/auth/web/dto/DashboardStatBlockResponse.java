package com.motokredit.auth.web.dto;

import java.util.List;

public record DashboardStatBlockResponse(
    String menuCode, String title, String kind, List<DashboardStatCountResponse> counts) {}
