package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeCollectorAngsuranItem(
    String cif,
    String nama,
    String noHp,
    String alamat,
    String asOf,
    List<EdgeCollectorAngsuranSection> sections) {}
