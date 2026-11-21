package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class HqMidCodesTest {

  @Test
  void canonicalize_stripsDashesAndSpaces() {
    String valid = "ABCDEFGHJKLMNPQRSTUVWXY23"; // 25 chars dari alfabet lisensi
    assertEquals(25, valid.length());
    String grouped =
        valid.substring(0, 5)
            + "-"
            + valid.substring(5, 10)
            + "-"
            + valid.substring(10, 15)
            + "-"
            + valid.substring(15, 20)
            + "-"
            + valid.substring(20);
    assertEquals(valid, HqMidCodes.canonicalize(grouped));
  }

  @Test
  void canonicalize_rejectsShort() {
    assertThrows(ResponseStatusException.class, () -> HqMidCodes.canonicalize("ABC"));
  }
}
