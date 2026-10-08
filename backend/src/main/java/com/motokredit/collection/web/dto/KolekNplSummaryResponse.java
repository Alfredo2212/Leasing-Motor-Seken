package com.motokredit.collection.web.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Ringkasan NPL untuk as-of yang sama dengan list Kolek. Denominator: kontrak ACTIVE (atau
 * ACTIVE-at-snapshot) dengan baki &gt; 0; group by KOL CIF; NPL = KOL CIF 3+4+5.
 */
public record KolekNplSummaryResponse(
    /** Baki per KOL CIF 1..5 (selalu ada key 1–5). */
    Map<Integer, BigDecimal> bakiPerKol,
    BigDecimal totalBaki,
    BigDecimal bakiNpl,
    BigDecimal nplRatio,
    /** Jumlah kontrak ACTIVE dengan baki &gt; 0 per KOL CIF 1..5. */
    Map<Integer, Integer> countPerKol) {}
