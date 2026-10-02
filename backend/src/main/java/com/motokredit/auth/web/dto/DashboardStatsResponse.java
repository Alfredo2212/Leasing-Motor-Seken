package com.motokredit.auth.web.dto;

import java.util.List;

public record DashboardStatsResponse(
    int year, int month, String monthLabel, List<DashboardStatBlockResponse> blocks) {}
