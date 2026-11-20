package com.motokredit.loan.policy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class LoanTitipanPolicyTest {

  @Test
  void paidOffTolakUangMasukTitipan() {
    LoanContract loan = loan(LoanContractStatus.PAID_OFF);
    ApiException ex =
        assertThrows(
            ApiException.class, () -> LoanTitipanPolicy.assertUangMasukTitipanDiizinkan(loan));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(LoanTitipanPolicy.MSG_PAID_OFF_UANG_MASUK, ex.getMessage());
  }

  @Test
  void paidOffIzinkanTitipanKeluar() {
    LoanContract loan = loan(LoanContractStatus.PAID_OFF);
    assertDoesNotThrow(() -> LoanTitipanPolicy.assertTitipanKeluarDiizinkan(loan));
  }

  private static LoanContract loan(String status) {
    LoanContract c = new LoanContract();
    c.setStatus(status);
    c.setNomorRekeningKredit("1234567890");
    return c;
  }
}