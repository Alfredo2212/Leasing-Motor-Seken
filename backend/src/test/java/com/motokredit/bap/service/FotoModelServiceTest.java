package com.motokredit.bap.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapFotoFile;
import com.motokredit.bap.domain.BapModelState;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapFotoFileRepository;
import com.motokredit.bap.repo.BapModelFolderRepository;
import com.motokredit.bap.repo.BapModelStateRepository;
import com.motokredit.bap.repo.BapModelTrainFileRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import com.motokredit.edge.sync.EdgeSyncWorker;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.parameter.service.ParameterService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;

class FotoModelServiceTest {

  private FotoModelService service;
  private SystemDateService systemDate;
  private BapModelState state;

  @BeforeEach
  void setUp() {
    state = new BapModelState();
    state.setCekHariKerja(3);
    BapModelStateRepository stateRepository = mock(BapModelStateRepository.class);
    when(stateRepository.findById(BapModelState.SINGLETON_ID)).thenReturn(Optional.of(state));
    when(stateRepository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));
    systemDate = mock(SystemDateService.class);
    FileStorageProperties properties = new FileStorageProperties();
    properties.setFileStoragePathBap("target/foto-model-test");
    service =
        new FotoModelService(
            stateRepository,
            mock(BapModelFolderRepository.class),
            mock(BapModelTrainFileRepository.class),
            mock(BapFotoFileRepository.class),
            mock(BapFotoAgunanRepository.class),
            mock(BapRecordRepository.class),
            mock(ParameterService.class),
            systemDate,
            mock(MenuAccessService.class),
            mock(FotoPythonRunner.class),
            mock(EdgeSyncWorker.class),
            mock(PlatformTransactionManager.class),
            properties);
  }

  @Test
  void trainDitolakSaatHariOpen() {
    when(systemDate.isOpen()).thenReturn(true);
    ApiException ex =
        assertThrows(ApiException.class, () -> service.requestTrain(mock(UserAccount.class), "MODEL", null));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(FotoModelService.MSG_CLOSED, ex.getMessage());
  }

  @Test
  void lookbackHarusBerbedaDariJendelaCekUlang() {
    when(systemDate.isOpen()).thenReturn(false);
    ApiException ex =
        assertThrows(
            ApiException.class, () -> service.requestTrain(mock(UserAccount.class), "KEDUANYA", 3));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(FotoModelService.MSG_Z, ex.getMessage());
  }

  @Test
  void hardOverrideTidakIkutSampel() {
    BapFotoFile override = new BapFotoFile(1L, "a.jpg", "a", 1, "1/a.jpg");
    override.setFolderLabel("STNK");
    override.setHardOverride(true);
    BapFotoFile mentah = new BapFotoFile(1L, "b.jpg", "b", 1, "1/b.jpg");
    BapFotoFile depan = new BapFotoFile(1L, "c.jpg", "c", 1, "1/c.jpg");
    depan.setFolderLabel("Depan");
    List<BapFotoFile> kept = FotoModelService.capEligible(List.of(override, mentah, depan));
    assertEquals(1, kept.size());
    assertEquals("Depan", kept.get(0).getFolderLabel());
  }

  @Test
  void upayaKetigaMengunciFinal() {
    BapFotoAgunan paket = new BapFotoAgunan(1L, true);
    FotoModelService.applyCekUlang(paket, false);
    FotoModelService.applyCekUlang(paket, false);
    assertEquals(BapFotoAgunan.MENTAH, paket.getKlasifikasi());
    FotoModelService.applyCekUlang(paket, false);
    assertEquals(3, paket.getCekUlangUpaya());
    assertEquals(BapFotoAgunan.FINAL, paket.getKlasifikasi());
    FotoModelService.applyCekUlang(paket, false);
    assertEquals(3, paket.getCekUlangUpaya());
  }

  @Test
  void backlogHanyaDiJendelaTrain() {
    Instant start = Instant.parse("2026-11-20T01:00:00Z");
    Instant finish = Instant.parse("2026-11-20T02:00:00Z");
    assertTrue(FotoModelService.inTrainWindow(start, start, finish));
    assertTrue(FotoModelService.inTrainWindow(finish, start, finish));
    assertFalse(FotoModelService.inTrainWindow(finish.plusSeconds(1), start, finish));
  }
}
