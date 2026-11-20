package com.xentrix.edge.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xentrix.edge.domain.EdgeOtorisasiPending;
import com.xentrix.edge.repo.EdgeOtorisasiPendingRepository;
import com.xentrix.edge.web.dto.EdgeOtorisasiConfirmItem;
import com.xentrix.edge.web.dto.EdgeOtorisasiConfirmRequest;
import com.xentrix.edge.web.dto.EdgeOtorisasiPendingPushItem;
import com.xentrix.edge.web.dto.EdgeOtorisasiPendingPushRequest;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;

class EdgeOtorisasiPushServiceTest {

  @Test
  void upsertThenConfirmKeepsConfirmedRow() {
    Map<Long, EdgeOtorisasiPending> store = new HashMap<>();
    EdgeOtorisasiPendingRepository repository = mock(EdgeOtorisasiPendingRepository.class);
    when(repository.findById(any()))
        .thenAnswer(
            (InvocationOnMock inv) -> Optional.ofNullable(store.get(inv.getArgument(0, Long.class))));
    when(repository.save(any()))
        .thenAnswer(
            (InvocationOnMock inv) -> {
              EdgeOtorisasiPending row = inv.getArgument(0);
              store.put(row.getCoreRequestId(), row);
              return row;
            });

    EdgeOtorisasiPushService pushService = new EdgeOtorisasiPushService(repository);
    int n =
        pushService.upsertPending(
            new EdgeOtorisasiPendingPushRequest(
                List.of(
                    new EdgeOtorisasiPendingPushItem(
                        42L,
                        9L,
                        "DROPPING_KREDIT",
                        "Pengaju",
                        "Assignee",
                        1L,
                        "REF-1",
                        null,
                        "{}",
                        Instant.now()))));
    assertEquals(1, n);
    assertTrue(store.containsKey(42L));

    EdgeOtorisasiPending row = store.get(42L);
    row.setLocalStatus(EdgeOtorisasiPending.STATUS_DECIDED);
    row.setDecidedAksi("SETUJU");
    row.setDecidedAt(Instant.now());

    int confirmed =
        pushService.confirm(
            new EdgeOtorisasiConfirmRequest(
                List.of(new EdgeOtorisasiConfirmItem(42L, true, "OK via Edge"))));
    assertEquals(1, confirmed);
    EdgeOtorisasiPending after = store.get(42L);
    assertEquals(EdgeOtorisasiPending.STATUS_CONFIRMED, after.getLocalStatus());
    assertTrue(Boolean.TRUE.equals(after.getConfirmOk()));
    assertEquals("OK via Edge", after.getConfirmMessage());
  }
}
