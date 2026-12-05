package com.motokredit.pembukuan.persediaan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.common.web.ApiException;
import com.motokredit.pembukuan.persediaan.service.PersediaanLainnyaMutasi.Arah;
import com.motokredit.pembukuan.persediaan.service.PersediaanLainnyaMutasi.Hasil;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PersediaanLainnyaMutasiTest {

  @Test
  void jualDuaTidakHarusKelipatanHargaLama() {
    Hasil hasil =
        PersediaanLainnyaMutasi.hitung(10, new BigDecimal("100.00"), Arah.JUAL, 2, new BigDecimal("30"));
    assertEquals(8, hasil.kuantitas());
    assertEquals(new BigDecimal("70.00"), hasil.harga());
  }

  @Test
  void tambahMenambahKuantitasDanHarga() {
    Hasil hasil =
        PersediaanLainnyaMutasi.hitung(10, new BigDecimal("100.00"), Arah.TAMBAH, 2, new BigDecimal("30"));
    assertEquals(12, hasil.kuantitas());
    assertEquals(new BigDecimal("130.00"), hasil.harga());
  }

  @Test
  void jualYangMenyisakanTigaBarangDanDuaRupiahDitolak() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                PersediaanLainnyaMutasi.hitung(
                    5, new BigDecimal("10.00"), Arah.JUAL, 2, new BigDecimal("8")));
    assertEquals("Sisa harga minimal Rp 1 per barang yang tersisa.", ex.getMessage());
  }

  @Test
  void jualSeluruhSisaMengosongkanHargaDanTetapBisaDitambah() {
    Hasil habis =
        PersediaanLainnyaMutasi.hitung(5, new BigDecimal("10.00"), Arah.JUAL, 5, new BigDecimal("10"));
    assertEquals(0, habis.kuantitas());
    assertEquals(new BigDecimal("0.00"), habis.harga());

    ApiException jualLagi =
        assertThrows(
            ApiException.class,
            () ->
                PersediaanLainnyaMutasi.hitung(
                    habis.kuantitas(), habis.harga(), Arah.JUAL, 1, new BigDecimal("1")));
    assertEquals(
        "Stok dan harga sudah habis. Hanya penambahan yang dapat dilakukan.", jualLagi.getMessage());

    Hasil tambah =
        PersediaanLainnyaMutasi.hitung(
            habis.kuantitas(), habis.harga(), Arah.TAMBAH, 3, new BigDecimal("15"));
    assertEquals(3, tambah.kuantitas());
    assertEquals(new BigDecimal("15.00"), tambah.harga());
  }

  @Test
  void jualSeluruhBarangDenganHargaKurangDitolak() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                PersediaanLainnyaMutasi.hitung(
                    5, new BigDecimal("10.00"), Arah.JUAL, 5, new BigDecimal("9")));
    assertEquals("Penjualan seluruh stok harus memakai seluruh sisa harga.", ex.getMessage());
  }

  @Test
  void limitKosongWajibOtorDanSamaDenganLimitTidak() {
    assertTrue(PersediaanLainnyaMutasi.wajibOtorisasi(null, new BigDecimal("1")));
    assertFalse(PersediaanLainnyaMutasi.wajibOtorisasi(new BigDecimal("100"), new BigDecimal("100")));
    assertTrue(PersediaanLainnyaMutasi.wajibOtorisasi(new BigDecimal("100"), new BigDecimal("101")));
  }
}
