package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeCollectorPoolPushRequest(List<EdgeCollectorPoolPushItem> items) {}
