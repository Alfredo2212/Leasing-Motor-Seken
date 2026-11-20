package com.motokredit.otorisasi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.sync.EdgePushOtorisasiClient;
import com.motokredit.edge.sync.EdgePushOtorisasiClient.DecisionItem;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.domain.OtorisasiEdgeSync;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiEdgeSyncRepository;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class OtorisasiEdgeCoreWinsTest {

  @Mock EdgeFeatureGate edgeFeatureGate;
  @Mock OtorisasiRequestRepository requestRepository;
  @Mock OtorisasiEdgeSyncRepository syncRepository;
  @Mock UserAccountRepository userAccountRepository;
  @Mock LoanContractRepository loanContractRepository;
  @Mock MenuAccessService menuAccessService;
  @Mock EdgePushOtorisasiClient client;
  @Mock OtorisasiInboxService inboxService;
  @Mock OtorisasiEmailService emailService;

  OtorisasiEdgeSyncService service;

  @BeforeEach
  void setUp() {
    service =
        new OtorisasiEdgeSyncService(
            edgeFeatureGate,
            requestRepository,
            syncRepository,
            userAccountRepository,
            loanContractRepository,
            menuAccessService,
            client,
            new ObjectMapper(),
            inboxService,
            emailService,
            null);
  }

  @Test
  void coreWins_whenAlreadyFinal_ignoresEdgeDecision() {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis("DROPPING_KREDIT");
    req.setStatus(OtorisasiRequestStatus.DISETUJUI);
    req.setJalur("REMOTE");
    req.setUserPengajuId(1L);
    req.setAssigneeUserId(2L);

    OtorisasiEdgeSync sync = new OtorisasiEdgeSync();
    sync.setRequestId(99L);
    sync.setState(OtorisasiEdgeSync.ON_EDGE);

    when(syncRepository.findById(99L)).thenReturn(Optional.of(sync));
    when(requestRepository.findById(99L)).thenReturn(Optional.of(req));

    service.applyEdgeDecision(new DecisionItem(99L, 2L, "SETUJU", null, Instant.now()));

    verify(inboxService, never()).putusanDariEdge(anyLong(), anyString(), any(), anyLong());
    ArgumentCaptor<OtorisasiEdgeSync> cap = ArgumentCaptor.forClass(OtorisasiEdgeSync.class);
    verify(syncRepository).save(cap.capture());
    assertEquals(OtorisasiEdgeSync.NEED_CONFIRM, cap.getValue().getState());
    assertFalse(Boolean.TRUE.equals(cap.getValue().getConfirmOk()));
    verify(emailService).sendStatusEdge(eq(req), anyString());
  }

  @Test
  void coreWins_conflictFromInbox_marksFailConfirm() {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis("DROPPING_KREDIT");
    req.setStatus(OtorisasiRequestStatus.MENUNGGU);
    req.setJalur("REMOTE");
    req.setUserPengajuId(1L);
    req.setAssigneeUserId(2L);

    OtorisasiEdgeSync sync = new OtorisasiEdgeSync();
    sync.setRequestId(7L);
    sync.setState(OtorisasiEdgeSync.ON_EDGE);

    when(syncRepository.findById(7L)).thenReturn(Optional.of(sync));
    when(requestRepository.findById(7L)).thenReturn(Optional.of(req));
    when(inboxService.putusanDariEdge(eq(7L), eq("TOLAK"), any(), eq(2L)))
        .thenThrow(new ApiException(HttpStatus.CONFLICT, "Request sudah diputus."));

    service.applyEdgeDecision(new DecisionItem(7L, 2L, "TOLAK", "x", Instant.now()));

    ArgumentCaptor<OtorisasiEdgeSync> cap = ArgumentCaptor.forClass(OtorisasiEdgeSync.class);
    verify(syncRepository).save(cap.capture());
    assertEquals(OtorisasiEdgeSync.NEED_CONFIRM, cap.getValue().getState());
    assertFalse(Boolean.TRUE.equals(cap.getValue().getConfirmOk()));
  }
}
