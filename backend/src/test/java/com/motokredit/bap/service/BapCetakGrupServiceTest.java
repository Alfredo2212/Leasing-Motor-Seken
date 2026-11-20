package com.motokredit.bap.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.bap.domain.BapCetakGrupAnggota;
import com.motokredit.bap.repo.BapCetakGrupAnggotaRepository;
import com.motokredit.bap.repo.BapCetakGrupRepository;
import com.motokredit.bap.web.dto.BapDtos.GrupRequest;
import com.motokredit.common.web.ApiException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class BapCetakGrupServiceTest {

  private BapCetakGrupAnggotaRepository anggotaRepository;
  private UserAccountRepository userRepository;
  private BapCetakGrupService service;

  @BeforeEach
  void setUp() {
    anggotaRepository = mock(BapCetakGrupAnggotaRepository.class);
    userRepository = mock(UserAccountRepository.class);
    service =
        new BapCetakGrupService(
            mock(BapCetakGrupRepository.class),
            anggotaRepository,
            userRepository,
            mock(MenuAccessService.class));
  }

  @Test
  void userTidakBolehDuaGrup() {
    UserAccount user = mock(UserAccount.class);
    when(user.isActive()).thenReturn(true);
    when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    when(userRepository.findById(2L)).thenReturn(Optional.of(user));
    when(userRepository.findById(9L)).thenReturn(Optional.of(user));
    when(anggotaRepository.findByUserId(9L)).thenReturn(Optional.of(new BapCetakGrupAnggota(4L, 9L)));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    mock(UserAccount.class),
                    new GrupRequest("Grup A", "Bandung", List.of(9L), 1L, 2L)));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(BapCetakGrupService.MSG_MECE, ex.getMessage());
  }
}
