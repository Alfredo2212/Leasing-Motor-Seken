package com.motokredit.agunan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.web.dto.AgunanGandaCheckResponse;
import com.motokredit.agunan.web.dto.AgunanGandaMatchResponse;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.PeringatanKreditSettings;
import com.motokredit.master.parameter.repo.PeringatanKreditSettingsRepository;
import com.motokredit.otorisasi.service.OtorisasiPengkinianService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AgunanGandaCheckTest {

  @Mock private AgunanRepository agunanRepository;
  @Mock private AgunanFotoRepository fotoRepository;
  @Mock private AgunanFileStorageService fileStorageService;
  @Mock private LoanContractRepository loanContractRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private DebiturRepository debiturRepository;
  @Mock private OtorisasiPengkinianService pengkinianService;
  @Mock private PeringatanKreditSettingsRepository peringatanKreditRepo;

  private AgunanService service;

  @BeforeEach
  void setUp() {
    service =
        new AgunanService(
            agunanRepository,
            fotoRepository,
            fileStorageService,
            loanContractRepository,
            debiturRepository,
            pengkinianService,
            peringatanKreditRepo,
            userAccountRepository);
  }

  @Test
  void sakelarMatiTidakMencariDanTidakKonflik() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.of(settings(false)));

    AgunanGandaCheckResponse result = service.cekGanda("MH1", "MESIN1", "BPKB1", null);

    assertFalse(result.conflict());
    assertEquals(0, result.jumlah());
    assertTrue(result.matches().isEmpty());
    verifyNoInteractions(agunanRepository);
  }

  @Test
  void pengaturanHilangDianggapAktif() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.empty());
    when(agunanRepository.findGandaPadaKreditAktif(
            "MH1", "MESIN1", "BPKB1", null, LoanContractStatus.ACTIVE))
        .thenReturn(List.of());

    AgunanGandaCheckResponse result = service.cekGanda("MH1", "MESIN1", "BPKB1", null);

    assertFalse(result.conflict());
    verify(agunanRepository)
        .findGandaPadaKreditAktif("MH1", "MESIN1", "BPKB1", null, LoanContractStatus.ACTIVE);
  }

  @Test
  void nomorBelumLengkapTidakMencari() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.of(settings(true)));

    AgunanGandaCheckResponse result = service.cekGanda("  MH1  ", "   ", "BPKB1", 4L);

    assertFalse(result.conflict());
    verifyNoInteractions(agunanRepository);
  }

  @Test
  void tanpaCocokanMengembalikanKosong() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.of(settings(true)));
    when(agunanRepository.findGandaPadaKreditAktif(
            "mh1", "MESIN1", "BPKB1", 9L, LoanContractStatus.ACTIVE))
        .thenReturn(List.of());

    AgunanGandaCheckResponse result = service.cekGanda(" mh1 ", "MESIN1", " BPKB1 ", 9L);

    assertFalse(result.conflict());
    assertEquals(0, result.jumlah());
    verify(agunanRepository)
        .findGandaPadaKreditAktif("mh1", "MESIN1", "BPKB1", 9L, LoanContractStatus.ACTIVE);
  }

  @Test
  void cocokanDipotongTigaDanNomorKontrakKosongDihapus() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.of(settings(true)));
    when(agunanRepository.findGandaPadaKreditAktif(
            eq("MH1"), eq("MESIN1"), eq("BPKB1"), isNull(), eq(LoanContractStatus.ACTIVE)))
        .thenReturn(
            List.of(
                row(" MH1 ", " MESIN1 ", " BPKB1 ", "REF-1", "  ", " Budi "),
                row("MH1", "MESIN1", "BPKB1", "REF-2", "KON-2", "Ani"),
                row("MH1", "MESIN1", "BPKB1", "REF-3", null, "Cici"),
                row("MH1", "MESIN1", "BPKB1", "REF-4", "KON-4", "Dedi")));

    AgunanGandaCheckResponse result = service.cekGanda("MH1", "MESIN1", "BPKB1", null);

    assertTrue(result.conflict());
    assertEquals(4, result.jumlah());
    assertEquals(3, result.matches().size());
    AgunanGandaMatchResponse first = result.matches().get(0);
    assertEquals("MH1", first.nomorRangka());
    assertEquals("MESIN1", first.nomorMesin());
    assertEquals("BPKB1", first.bpkbNomor());
    assertEquals("REF-1", first.noReferensiInternal());
    assertEquals(null, first.nomorKontrak());
    assertEquals("Budi", first.namaNasabah());
    assertEquals("KON-2", result.matches().get(1).nomorKontrak());
    assertEquals("REF-3", result.matches().get(2).noReferensiInternal());
  }

  private static PeringatanKreditSettings settings(boolean agunanGanda) {
    PeringatanKreditSettings settings = new PeringatanKreditSettings();
    settings.setPeringatanAgunanGanda(agunanGanda);
    return settings;
  }

  private static AgunanGandaMatchResponse row(
      String rangka,
      String mesin,
      String bpkb,
      String referensi,
      String kontrak,
      String nasabah) {
    return new AgunanGandaMatchResponse(rangka, mesin, bpkb, referensi, kontrak, nasabah);
  }
}
