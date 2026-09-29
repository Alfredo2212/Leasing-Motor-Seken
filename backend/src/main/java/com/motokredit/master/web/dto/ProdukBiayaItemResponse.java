package com.motokredit.master.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProdukBiayaItemResponse(
    Long jenisBiayaId, String namaJenisBiaya, BigDecimal nominalDefault) {}
