package com.motokredit.bap.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapFotoFile;
import com.motokredit.bap.domain.BapRecord;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapFotoFileRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.bap.service.FotoModelService;
import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.debitur.config.FileStorageProperties;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

class FotoAgunanServiceTest {

  private BapRecordRepository bapRepository;
  private BapFotoAgunanRepository paketRepository;
  private BapFotoFileRepository fileRepository;
  private FotoAgunanService service;
  private UserAccount actor;

  @BeforeEach
  void setUp() {
    bapRepository = mock(BapRecordRepository.class);
    paketRepository = mock(BapFotoAgunanRepository.class);
    fileRepository = mock(BapFotoFileRepository.class);
    CompanyBrandingRepository brandingRepository = mock(CompanyBrandingRepository.class);
    when(brandingRepository.findById(CompanyBranding.SINGLETON_ID)).thenReturn(Optional.empty());
    actor = mock(UserAccount.class);
    when(actor.getId()).thenReturn(3L);
    when(bapRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(paketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(fileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    FileStorageProperties properties = new FileStorageProperties();
    properties.setFileStoragePathBap("target/foto-agunan-test");
    service =
        new FotoAgunanService(
            bapRepository,
            paketRepository,
            fileRepository,
            mock(UserAccountRepository.class),
            brandingRepository,
            mock(CompanyBrandingStorageService.class),
            mock(MenuAccessService.class),
            mock(FotoModelService.class),
            properties);
  }

  @Test
  void pindahFolderMengunciBatchFinal() throws Exception {
    BapRecord row = row(8L);
    BapFotoAgunan paket = new BapFotoAgunan(8L, true);
    BapFotoFile file = new BapFotoFile(8L, "depan.jpg", "a".repeat(64), 4, "9/1.jpg");
    setId(file, 4L);
    when(bapRepository.findById(8L)).thenReturn(Optional.of(row));
    when(paketRepository.findById(8L)).thenReturn(Optional.of(paket));
    when(fileRepository.findById(4L)).thenReturn(Optional.of(file));
    when(fileRepository.findByBapIdOrderByFolderLabelAscIdAsc(8L)).thenReturn(List.of(file));

    service.move(actor, 8L, 4L, "STNK");

    assertEquals("STNK", file.getFolderLabel());
    assertTrue(file.isHardOverride());
    assertEquals(BapFotoAgunan.FINAL, paket.getKlasifikasi());
  }

  @Test
  void pdfTidakMenerbitkanNomorBap() throws Exception {
    BapRecord row = row(8L);
    when(bapRepository.findById(8L)).thenReturn(Optional.of(row));
    when(fileRepository.findByBapIdOrderByFolderLabelAscIdAsc(8L)).thenReturn(List.of());

    byte[] pdf = service.pdf(actor, 8L);

    assertTrue(pdf.length > 4);
    assertEquals('%', (char) pdf[0]);
    assertNull(row.getNomorBap());
    verify(bapRepository, never()).save(any());
  }

  @Test
  void daftarMenyembunyikanNonaktifSecaraDefault() {
    when(bapRepository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of()));

    service.list(actor, null, null, null, null, false, null, 0, 20);

    ArgumentCaptor<Specification<BapRecord>> captor = ArgumentCaptor.forClass(Specification.class);
    verify(bapRepository).findAll(captor.capture(), any(Pageable.class));
    Root<BapRecord> root = mock(Root.class);
    CriteriaQuery<BapRecord> query = mock(CriteriaQuery.class);
    CriteriaBuilder cb = mock(CriteriaBuilder.class);
    @SuppressWarnings("unchecked")
    Path<Object> aktif = mock(Path.class);
    when(root.get("aktif")).thenReturn(aktif);
    Predicate aktifTrue = mock(Predicate.class);
    when(cb.isTrue(any())).thenReturn(aktifTrue);
    when(cb.and(any(Predicate[].class))).thenReturn(aktifTrue);
    captor.getValue().toPredicate(root, query, cb);
    verify(cb).isTrue(any());
  }

  private static BapRecord row(long id) throws Exception {
    BapRecord row = new BapRecord(null, 3L, "Budi", Instant.parse("2026-11-20T01:00:00Z"));
    setId(row, id);
    return row;
  }

  private static void setId(Object target, long id) throws Exception {
    Field field = target.getClass().getDeclaredField("id");
    field.setAccessible(true);
    field.set(target, id);
  }
}
