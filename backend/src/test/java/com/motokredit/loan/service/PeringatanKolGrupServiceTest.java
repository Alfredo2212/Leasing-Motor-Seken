package com.motokredit.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.web.dto.PeringatanKolGrupResponse;
import com.motokredit.master.parameter.domain.PeringatanKreditSettings;
import com.motokredit.master.parameter.repo.PeringatanKreditSettingsRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PeringatanKolGrupServiceTest {

  @Mock private LoanContractRepository loanContractRepository;
  @Mock private DebiturRepository debiturRepository;
  @Mock private PeringatanKreditSettingsRepository peringatanKreditRepo;

  private PeringatanKolGrupService service;

  @BeforeEach
  void setUp() {
    service =
        new PeringatanKolGrupService(
            loanContractRepository, debiturRepository, peringatanKreditRepo);
  }

  @Test
  void kolDuaSampaiLimaPadaKreditAktifMemintaPeringatan() {
    stubKreditDanNasabah();
    when(loanContractRepository.findByDebtorIdOrderByIdAsc(9L))
        .thenReturn(
            List.of(
                kontrak(5L, LoanContractStatus.DRAFT_INPUT, null),
                kontrak(6L, LoanContractStatus.ACTIVE, (short) 2),
                kontrak(12L, LoanContractStatus.ACTIVE, (short) 5),
                kontrak(8L, LoanContractStatus.ACTIVE, null),
                kontrak(7L, LoanContractStatus.PAID_OFF, (short) 4)));

    PeringatanKolGrupResponse result = service.cek(5L);

    assertTrue(result.perluPeringatan());
    assertEquals((short) 5, result.kol());
    assertEquals("001", result.cif());
    assertEquals("Budi", result.nama());
    verify(loanContractRepository, never()).save(any());
  }

  @Test
  void kolSatuTidakMemintaPeringatan() {
    stubKreditDanNasabah();
    when(loanContractRepository.findByDebtorIdOrderByIdAsc(9L))
        .thenReturn(
            List.of(
                kontrak(5L, LoanContractStatus.DRAFT_INPUT, null),
                kontrak(6L, LoanContractStatus.ACTIVE, (short) 1),
                kontrak(8L, LoanContractStatus.ACTIVE, null)));

    PeringatanKolGrupResponse result = service.cek(5L);

    assertFalse(result.perluPeringatan());
    assertEquals((short) 1, result.kol());
    assertEquals("001", result.cif());
    assertEquals("Budi", result.nama());
  }

  @Test
  void tanpaKreditAktifTidakMemintaPeringatan() {
    stubKreditDanNasabah();
    when(loanContractRepository.findByDebtorIdOrderByIdAsc(9L))
        .thenReturn(
            List.of(
                kontrak(5L, LoanContractStatus.DRAFT_INPUT, null),
                kontrak(7L, LoanContractStatus.PAID_OFF, (short) 5),
                kontrak(11L, LoanContractStatus.DITOLAK, (short) 4)));

    PeringatanKolGrupResponse result = service.cek(5L);

    assertFalse(result.perluPeringatan());
    assertNull(result.kol());
    assertEquals("001", result.cif());
    assertEquals("Budi", result.nama());
  }

  @Test
  void kontrakYangSedangDicekTidakMenghitungDirinya() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.of(settings(true)));
    LoanContract aktif = kontrak(5L, LoanContractStatus.ACTIVE, (short) 4);
    aktif.setDebtorId(9L);
    when(loanContractRepository.findById(5L)).thenReturn(Optional.of(aktif));
    when(debiturRepository.findById(9L)).thenReturn(Optional.of(nasabah("001", "Budi")));
    when(loanContractRepository.findByDebtorIdOrderByIdAsc(9L)).thenReturn(List.of(aktif));

    PeringatanKolGrupResponse result = service.cek(5L);

    assertFalse(result.perluPeringatan());
    assertNull(result.kol());
  }

  @Test
  void sakelarMatiTetapMengembalikanKolTanpaMemintaPeringatan() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.of(settings(false)));
    when(loanContractRepository.findById(5L))
        .thenReturn(Optional.of(draftMilik(9L)));
    when(debiturRepository.findById(9L)).thenReturn(Optional.of(nasabah("001", "Budi")));
    when(loanContractRepository.findByDebtorIdOrderByIdAsc(9L))
        .thenReturn(
            List.of(
                kontrak(5L, LoanContractStatus.DRAFT_INPUT, null),
                kontrak(6L, LoanContractStatus.ACTIVE, (short) 4)));

    PeringatanKolGrupResponse result = service.cek(5L);

    assertFalse(result.perluPeringatan());
    assertEquals((short) 4, result.kol());
    assertEquals("001", result.cif());
    assertEquals("Budi", result.nama());
  }

  @Test
  void pengaturanHilangDianggapAktif() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.empty());
    when(loanContractRepository.findById(5L))
        .thenReturn(Optional.of(draftMilik(9L)));
    when(debiturRepository.findById(9L)).thenReturn(Optional.of(nasabah("001", "Budi")));
    when(loanContractRepository.findByDebtorIdOrderByIdAsc(9L))
        .thenReturn(
            List.of(
                kontrak(5L, LoanContractStatus.MENUNGGU_OTORISASI_DROPPING, null),
                kontrak(6L, LoanContractStatus.ACTIVE, (short) 3)));

    PeringatanKolGrupResponse result = service.cek(5L);

    assertTrue(result.perluPeringatan());
    assertEquals((short) 3, result.kol());
  }

  @Test
  void kreditTidakDitemukan() {
    when(loanContractRepository.findById(5L)).thenReturn(Optional.empty());

    ApiException ex = assertThrows(ApiException.class, () -> service.cek(5L));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    assertEquals("Kredit tidak ditemukan.", ex.getMessage());
  }

  private void stubKreditDanNasabah() {
    when(peringatanKreditRepo.findById((short) 1)).thenReturn(Optional.of(settings(true)));
    when(loanContractRepository.findById(5L)).thenReturn(Optional.of(draftMilik(9L)));
    when(debiturRepository.findById(9L)).thenReturn(Optional.of(nasabah(" 001 ", "  Budi  ")));
  }

  private static LoanContract draftMilik(long debtorId) {
    LoanContract loan = kontrak(5L, LoanContractStatus.DRAFT_INPUT, null);
    loan.setDebtorId(debtorId);
    return loan;
  }

  private static LoanContract kontrak(long id, String status, Short kol) {
    LoanContract loan = new LoanContract();
    ReflectionTestUtils.setField(loan, "id", id);
    loan.setDebtorId(9L);
    loan.setStatus(status);
    loan.setKolSaatIni(kol);
    return loan;
  }

  private static Debitur nasabah(String cif, String nama) {
    Debitur debitur = new Debitur();
    debitur.setCif(cif);
    debitur.setNamaLengkap(nama);
    return debitur;
  }

  private static PeringatanKreditSettings settings(boolean kolGrup) {
    PeringatanKreditSettings settings = new PeringatanKreditSettings();
    settings.setPeringatanKolGrup(kolGrup);
    return settings;
  }
}
