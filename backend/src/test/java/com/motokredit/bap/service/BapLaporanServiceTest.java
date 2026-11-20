package com.motokredit.bap.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapNomorCounter;
import com.motokredit.bap.domain.BapRecord;
import com.motokredit.bap.repo.BapCetakGrupAnggotaRepository;
import com.motokredit.bap.repo.BapCetakGrupRepository;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapNomorCounterRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.common.web.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class BapLaporanServiceTest {

  private BapRecordRepository bapRepository;
  private BapFotoAgunanRepository fotoRepository;
  private BapNomorCounterRepository counterRepository;
  private BapLaporanService service;
  private UserAccount actor;
  private UserAccountRepository userRepository;

  @BeforeEach
  void setUp() {
    bapRepository = mock(BapRecordRepository.class);
    fotoRepository = mock(BapFotoAgunanRepository.class);
    counterRepository = mock(BapNomorCounterRepository.class);
    userRepository = mock(UserAccountRepository.class);
    when(userRepository.findById(any())).thenReturn(Optional.empty());
    actor = mock(UserAccount.class);
    when(actor.getId()).thenReturn(3L);
    when(bapRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(counterRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(fotoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    service =
        new BapLaporanService(
            bapRepository,
            fotoRepository,
            counterRepository,
            mock(BapCetakGrupRepository.class),
            mock(BapCetakGrupAnggotaRepository.class),
            userRepository,
            mock(CompanyBrandingRepository.class),
            mock(CompanyBrandingStorageService.class),
            mock(MenuAccessService.class));
  }

  @Test
  void nomorTerbitSekaliLaluReprintSama() {
    when(counterRepository.lockByTahun(any(Integer.class)))
        .thenReturn(Optional.of(new BapNomorCounter(2026, 0)));
    BapRecord row = new BapRecord(null, 3L, "Budi", Instant.parse("2026-11-20T01:00:00Z"));
    String first = service.assignNomorIfAbsent(row);
    int tahun = LocalDate.now(BapLaporanService.ZONE_WIB).getYear();
    assertEquals(String.format("%04d/BAP/%d", 1, tahun), first);
    when(counterRepository.lockByTahun(any(Integer.class)))
        .thenReturn(Optional.of(new BapNomorCounter(tahun, 99)));
    assertEquals(first, service.assignNomorIfAbsent(row));
  }

  @Test
  void nonaktifDitolakJikaSudahDicetak() {
    BapRecord row = new BapRecord(4L, 3L, "Budi", Instant.parse("2026-11-20T01:00:00Z"));
    row.setNomorBap("0001/BAP/2026");
    when(bapRepository.findById(8L)).thenReturn(Optional.of(row));
    ApiException ex = assertThrows(ApiException.class, () -> service.setAktif(actor, 8L, false));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(BapLaporanService.MSG_CETAK_KUNCI, ex.getMessage());
  }

  @Test
  void nonaktifMengikutiFotoAgunan() throws Exception {
    BapRecord row = new BapRecord(4L, 3L, "Budi", Instant.parse("2026-11-20T01:00:00Z"));
    java.lang.reflect.Field id = BapRecord.class.getDeclaredField("id");
    id.setAccessible(true);
    id.set(row, 8L);
    when(bapRepository.findById(8L)).thenReturn(Optional.of(row));
    BapFotoAgunan foto = new BapFotoAgunan(8L, true);
    when(fotoRepository.findById(8L)).thenReturn(Optional.of(foto));
    service.setAktif(actor, 8L, false);
    assertTrue(!row.isAktif());
    assertTrue(!foto.isAktif());
  }
}
