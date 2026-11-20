package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeCollectorPoolNorekMeta(String norek, Integer hariTunggak, Short kol) {}
