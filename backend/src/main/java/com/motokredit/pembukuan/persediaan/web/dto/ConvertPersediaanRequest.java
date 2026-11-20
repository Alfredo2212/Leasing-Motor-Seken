package com.motokredit.pembukuan.persediaan.web.dto;

import java.math.BigDecimal;

public record ConvertPersediaanRequest(
    Long loanContractId,
    BigDecimal nilaiTaksasi,
    Long coaDebetKeluarId,
    Long pengkinianAssigneeUserId,
    String pengkinianJalur,
    String pengkinianPassword) {}
