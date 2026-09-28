package com.motokredit.master.teller.web.dto;

public record MasterTellerUserOptionResponse(
    Long id, String username, String fullName, boolean active) {}
