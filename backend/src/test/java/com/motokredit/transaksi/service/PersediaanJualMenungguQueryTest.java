package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PersediaanJualMenungguQueryTest {

  @Mock private OtorisasiRequestRepository requestRepository;

  private PersediaanJualMenungguQuery query;

  @BeforeEach
  void setUp() {
    query = new PersediaanJualMenungguQuery(requestRepository, new ObjectMapper());
  }

  @Test
  void idNullTidakPernahMenunggu() {
    assertFalse(query.isJualMenunggu(null, null));
    assertFalse(query.isJualMenunggu(null, 9L));
    verify(requestRepository, never()).findByJenisAndStatus(any(), any());
  }

  @Test
  void permintaanMenungguLedgerLokalMengunciUnitDiSnapshot() {
    menunggu().thenReturn(List.of(req(4L, snap(TransaksiTxnCodes.LEDGER_LOKAL, 7L))));

    assertTrue(query.isJualMenunggu(7L, null));
    verify(requestRepository)
        .findByJenisAndStatus(
            HakOtorisasiCodes.OTOR_TRANSAKSI, OtorisasiRequestStatus.MENUNGGU);
  }

  @Test
  void excludeRequestIdTidakMengunciDiriSendiri() {
    menunggu().thenReturn(List.of(req(4L, snap(TransaksiTxnCodes.LEDGER_LOKAL, 7L))));

    assertFalse(query.isJualMenunggu(7L, 4L));
    assertTrue(query.isJualMenunggu(7L, null));
    assertTrue(query.isJualMenunggu(7L, 99L));
  }

  @Test
  void permintaanLainTetapMengunci() {
    menunggu()
        .thenReturn(
            List.of(
                req(4L, snap(TransaksiTxnCodes.LEDGER_LOKAL, 7L)),
                req(8L, snap(TransaksiTxnCodes.LEDGER_LOKAL, 7L))));

    assertTrue(query.isJualMenunggu(7L, 4L));
    assertTrue(query.isJualMenunggu(7L, 8L));
  }

  @Test
  void kolomPersediaanIdDanSnapshotBukanLedgerTidakMengunci() {
    OtorisasiRequest kolomSaja = req(4L, snap(TransaksiTxnCodes.LEDGER_LOKAL));
    kolomSaja.setPersediaanId(7L);
    OtorisasiRequest txnLain = req(5L, snap(TransaksiTxnCodes.PENARIKAN_TUNAI, 7L));
    OtorisasiRequest tanpaId = req(6L, snap(TransaksiTxnCodes.LEDGER_LOKAL, (Long) null));
    OtorisasiRequest idBeda = req(7L, snap(TransaksiTxnCodes.LEDGER_LOKAL, 8L));
    OtorisasiRequest jsonRusak = req(10L, "{bukan-json");
    OtorisasiRequest idKosong = req(null, snap(TransaksiTxnCodes.LEDGER_LOKAL, 7L));
    OtorisasiRequest bukanMenunggu = req(11L, snap(TransaksiTxnCodes.LEDGER_LOKAL, 7L));
    bukanMenunggu.setStatus(OtorisasiRequestStatus.DISETUJUI);
    OtorisasiRequest bukanTransaksi = req(12L, snap(TransaksiTxnCodes.LEDGER_LOKAL, 7L));
    bukanTransaksi.setJenis(HakOtorisasiCodes.OTOR_PERSEDIAAN);

    List<OtorisasiRequest> rows = new ArrayList<>();
    rows.add(null);
    rows.add(kolomSaja);
    rows.add(txnLain);
    rows.add(tanpaId);
    rows.add(idBeda);
    rows.add(jsonRusak);
    rows.add(idKosong);
    rows.add(bukanMenunggu);
    rows.add(bukanTransaksi);
    menunggu().thenReturn(rows);

    assertFalse(query.isJualMenunggu(7L, null));
  }

  @Test
  void persediaanIdTeksDiBarisKeduaTetapMengunci() {
    String json =
        "{\"txnCode\":\""
            + TransaksiTxnCodes.LEDGER_LOKAL
            + "\",\"lines\":[{\"side\":\"D\"},{\"persediaanId\":\"7\"}]}";
    menunggu().thenReturn(List.of(req(3L, json)));

    assertTrue(query.isJualMenunggu(7L, 99L));
  }

  private org.mockito.stubbing.OngoingStubbing<List<OtorisasiRequest>> menunggu() {
    return when(
        requestRepository.findByJenisAndStatus(
            eq(HakOtorisasiCodes.OTOR_TRANSAKSI), eq(OtorisasiRequestStatus.MENUNGGU)));
  }

  private static String snap(String txn, Long... persediaanIds) {
    StringBuilder lines = new StringBuilder();
    for (int i = 0; i < persediaanIds.length; i++) {
      if (i > 0) {
        lines.append(',');
      }
      if (persediaanIds[i] == null) {
        lines.append("{\"side\":\"C\"}");
      } else {
        lines.append("{\"side\":\"C\",\"persediaanId\":").append(persediaanIds[i]).append('}');
      }
    }
    return "{\"txnCode\":\"" + txn + "\",\"lines\":[" + lines + "]}";
  }

  private static OtorisasiRequest req(Long id, String snapshot) {
    OtorisasiRequest row = new OtorisasiRequest();
    if (id != null) {
      setId(row, id);
    }
    row.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    row.setStatus(OtorisasiRequestStatus.MENUNGGU);
    row.setSnapshotRingkas(snapshot);
    return row;
  }

  private static void setId(Object target, long id) {
    try {
      Field field = target.getClass().getDeclaredField("id");
      field.setAccessible(true);
      field.set(target, id);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }
}
