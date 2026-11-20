package com.motokredit.kehadiran.web.dto;

import java.time.LocalDate;

public record CalendarAbsensiItemResponse(
    LocalDate date,
    String jamDisplay,
    String color,
    boolean bermasalah,
    boolean hasAppeal,
    String appealText) {}
