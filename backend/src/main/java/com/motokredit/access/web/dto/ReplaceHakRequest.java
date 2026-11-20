package com.motokredit.access.web.dto;

import java.util.List;
import java.util.Map;

/** Payload Setting Hak — map jenis → list kode cabang (`000` = salin semua). */
public record ReplaceHakRequest(Map<String, List<String>> hakByJenis) {}
