package com.xentrix.edge.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xentrix.edge.domain.EdgeDenahTitik;
import com.xentrix.edge.repo.EdgeDenahTitikRepository;
import com.xentrix.edge.web.dto.EdgeDenahPushItem;
import com.xentrix.edge.web.dto.EdgeDenahPushRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EdgeDenahPushServiceTest {

  @Test
  void snapshotHanyaTitikYangDikirim() {
    EdgeDenahTitikRepository repository = mock(EdgeDenahTitikRepository.class);
    List<EdgeDenahTitik> stored = new ArrayList<>();
    EdgeDenahTitik lama = new EdgeDenahTitik();
    lama.setRef("slot:9:DOMISILI");
    stored.add(lama);
    when(repository.findByRef(any())).thenReturn(Optional.empty());
    when(repository.save(any())).thenAnswer(inv -> {
      EdgeDenahTitik row = inv.getArgument(0);
      stored.add(row);
      return row;
    });
    when(repository.findAll()).thenAnswer(inv -> List.copyOf(stored));
    EdgeDenahPushService service = new EdgeDenahPushService(repository);
    int count =
        service.upsertAll(
            new EdgeDenahPushRequest(
                List.of(new EdgeDenahPushItem("slot:1:DOMISILI", 1L, "00001", "DOMISILI", -6.2, 106.8, null))));
    assertEquals(1, count);
    verify(repository, times(1)).delete(lama);
  }
}
