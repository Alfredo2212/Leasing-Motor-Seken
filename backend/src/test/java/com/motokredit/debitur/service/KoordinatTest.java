package com.motokredit.debitur.service;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.motokredit.common.web.ApiException;
import org.junit.jupiter.api.Test;

class KoordinatTest {

  @Test
  void nolKomaNolMenjadiNull() {
    Koordinat.Pair pair = Koordinat.normalize(0d, 0d);
    assertNull(pair.lat());
    assertNull(pair.lng());
  }

  @Test
  void pasanganWajib() {
    assertThrows(ApiException.class, () -> Koordinat.normalize(-6.2, null));
  }
}
