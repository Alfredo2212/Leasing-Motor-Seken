package com.xentrix.edge.web.dto;

public record EdgeFaceStatusResponse(
    boolean enrolled, boolean verifiedToday, String dateWib, String message) {}
