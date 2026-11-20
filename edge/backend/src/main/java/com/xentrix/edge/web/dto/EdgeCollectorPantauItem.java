package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeCollectorPantauItem(
    String mode,
    String cif,
    String nama,
    String norek,
    Integer hariTunggak,
    String saldoTitipan) {}
