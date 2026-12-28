package com.motokredit.scoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.scoring.domain.ScoringParameter;
import com.motokredit.scoring.model.KolomBobot;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringParameterData.IndikatorParameter;
import com.motokredit.scoring.model.ScoringParameterDefaults;
import com.motokredit.scoring.model.TipeIndikator;
import com.motokredit.scoring.repo.ScoringParameterRepository;
import com.motokredit.scoring.web.dto.ScoringDtos.ParameterResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class ScoringParameterServiceTest {

  private ScoringParameterRepository repository;
  private UserAccountRepository userRepository;
  private MenuAccessService menuAccessService;
  private ScoringParameterService service;
  private UserAccount actor;

  @BeforeEach
  void setUp() {
    repository = mock(ScoringParameterRepository.class);
    userRepository = mock(UserAccountRepository.class);
    menuAccessService = mock(MenuAccessService.class);
    when(repository.save(any(ScoringParameter.class))).thenAnswer(inv -> inv.getArgument(0));
    actor = new UserAccount();
    ReflectionTestUtils.setField(actor, "id", 9L);
    actor.setFullName("Admin Kredit");
    when(userRepository.findById(9L)).thenReturn(Optional.of(actor));
    service =
        new ScoringParameterService(
            repository, userRepository, new ScoringValidator(), menuAccessService);
  }

  @Test
  void getBolehDenganMenuScoringAtauMasterScoring() {
    ScoringParameter row = new ScoringParameter();
    row.setData(ScoringParameterDefaults.create());
    when(repository.findById(ScoringParameter.SINGLETON_ID)).thenReturn(Optional.of(row));

    ParameterResponse res = service.get(actor);

    verify(menuAccessService)
        .requireAnyMenu(actor, MenuCodes.PENGAJUAN_SCORING, MenuCodes.MASTER_SCORING);
    assertEquals(ScoringParameterDefaults.create(), res.data());
    assertNull(res.updatedBy());
  }

  @Test
  void getTanpaBarisMemakaiNilaiBawaan() {
    when(repository.findById(ScoringParameter.SINGLETON_ID)).thenReturn(Optional.empty());
    assertEquals(ScoringParameterDefaults.create(), service.get(actor).data());
    assertEquals(ScoringParameterDefaults.create(), service.current());
  }

  @Test
  void updateMenyimpanDataDanPengubah() {
    ScoringParameter row = new ScoringParameter();
    row.setData(ScoringParameterDefaults.create());
    when(repository.findById(ScoringParameter.SINGLETON_ID)).thenReturn(Optional.of(row));
    Instant sebelum = Instant.now();

    ScoringParameterData baru = denganCharacter("20", "40", "40");
    ParameterResponse res = service.update(actor, baru);

    verify(menuAccessService).requireMenu(actor, MenuCodes.MASTER_SCORING);
    verify(repository).save(row);
    assertEquals(baru, row.getData());
    assertEquals(9L, row.getUpdatedBy());
    assertTrue(!row.getUpdatedAt().isBefore(sebelum));
    assertEquals(baru, res.data());
    assertEquals("Admin Kredit", res.updatedByName());
    assertNotNull(res.updatedAt());
  }

  @Test
  void updateDitolakBilaTotalBobotBukan100() {
    ScoringValidasiException ex =
        assertThrows(
            ScoringValidasiException.class,
            () -> service.update(actor, denganCharacter("40", "20", "30")));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().startsWith(ScoringParameterService.JUDUL_TIDAK_VALID + ": "));
    assertTrue(
        ex.getPesan().stream().anyMatch(p -> p.pesan().startsWith(ScoringValidator.MSG_TOTAL_BOBOT)));
    verify(repository, never()).save(any());
  }

  @Test
  void updateHanyaUntukMenuMasterScoring() {
    doThrow(new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses menu"))
        .when(menuAccessService)
        .requireMenu(actor, MenuCodes.MASTER_SCORING);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.update(actor, ScoringParameterDefaults.create()));
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    verify(repository, never()).save(any());
  }

  private static ScoringParameterData denganCharacter(String a, String b, String c) {
    ScoringParameterData d = ScoringParameterDefaults.create();
    return new ScoringParameterData(
        List.of(
            manual("Kelengkapan Data Kredit", a),
            manual("Kejujuran/Terbuka", b),
            manual("Ketepatan pembayaran angsuran kredit", c)),
        d.capacity(),
        d.capital(),
        d.condition(),
        d.collateral(),
        d.ambangCapacity(),
        d.ambangRasioAgunan(),
        d.jenisAgunan(),
        d.bobotRekap(),
        d.batasAtasKategori(),
        d.minimumCollateral(),
        d.faktorPengurangPihakLainPersen(),
        d.defaultInput());
  }

  private static IndikatorParameter manual(String label, String bobot) {
    return new IndikatorParameter(
        label, TipeIndikator.MANUAL, Map.of(KolomBobot.TUNGGAL, new BigDecimal(bobot)));
  }
}
