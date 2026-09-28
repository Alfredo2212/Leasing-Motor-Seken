package com.motokredit.penomoran.web.dto;

public record PenomoranMutationResponse(
    String message,
    PenomoranResponse penomoran
) {
}
