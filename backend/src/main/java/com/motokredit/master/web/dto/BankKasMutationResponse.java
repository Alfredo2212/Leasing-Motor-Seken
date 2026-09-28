package com.motokredit.master.web.dto;

public record BankKasMutationResponse(
    String message,
    BankKasResponse bankKas
) {
}
