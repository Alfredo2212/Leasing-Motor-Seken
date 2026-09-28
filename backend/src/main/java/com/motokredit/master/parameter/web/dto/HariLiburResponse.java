package com.motokredit.master.parameter.web.dto;

import java.time.LocalDate;
import java.util.List;

public record HariLiburResponse(
    List<Integer> liburFixDays,
    List<LocalDate> liburTambahan,
    List<LocalDate> hariMasukOverride
) {
}
