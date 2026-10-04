package com.motokredit.master.transaksi.web.dto;

public record UpdateMasterTransaksiNonTunaiRequest(
    Long tabunganCoaId, Long giroCoaId, Long depositoCoaId) {}
