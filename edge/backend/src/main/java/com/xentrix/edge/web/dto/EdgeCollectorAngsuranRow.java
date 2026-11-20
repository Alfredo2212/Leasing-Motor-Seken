package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeCollectorAngsuranRow(
    String norek,
    Integer noAngsuran,
    String tglJatuhTempo,
    Integer hariTunggak,
    String sisaPokok,
    String sisaBunga,
    String denda,
    String totalTgk,
    Short kolSaatIni,
    Short kolCif,
    String status) {}
