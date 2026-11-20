package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeCollectorPantauPushRequest(
    Boolean setoranOn, Boolean nplOn, List<EdgeCollectorPantauItem> items) {}
