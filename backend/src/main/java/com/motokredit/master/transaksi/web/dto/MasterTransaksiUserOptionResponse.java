package com.motokredit.master.transaksi.web.dto;

public record MasterTransaksiUserOptionResponse(
    Long id, String username, String fullName, boolean active) {}
