package com.motokredit.denah.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.debitur.service.FileStorageService;
import com.motokredit.denah.domain.DenahJenis;
import com.motokredit.denah.domain.DenahLokasiTitik;
import com.motokredit.denah.repo.DenahLokasiTitikRepository;
import com.motokredit.denah.web.dto.DenahDtos.PushPoint;
import com.motokredit.denah.web.dto.DenahDtos.TambahanRequest;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.sync.EdgePushDenahClient.EdgeDenahPushItem;
import com.motokredit.edge.sync.EdgePushDenahClient.EdgeDenahPushRequest;
import com.motokredit.integration.domain.IntegrationSettings;
import com.motokredit.integration.repo.IntegrationSettingsRepository;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.repo.KehadiranPointRepository;
import com.motokredit.kehadiran.service.KehadiranPointService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DenahLokasiServiceTest {

  private DebiturRepository debiturRepository;
  private DenahLokasiTitikRepository titikRepository;
  private KehadiranPointRepository kehadiranRepository;
  private IntegrationSettingsRepository integrationRepository;
  private DenahFileStorage denahFiles;
  private GoogleMapClient googleMapClient;
  private EdgeFeatureGate edgeFeatureGate;
  private DenahLokasiService service;
  private UserAccount actor;

  @BeforeEach
  void setUp() {
    debiturRepository = mock(DebiturRepository.class);
    titikRepository = mock(DenahLokasiTitikRepository.class);
    kehadiranRepository = mock(KehadiranPointRepository.class);
    integrationRepository = mock(IntegrationSettingsRepository.class);
    denahFiles = mock(DenahFileStorage.class);
    googleMapClient = mock(GoogleMapClient.class);
    edgeFeatureGate = mock(EdgeFeatureGate.class);
    actor = mock(UserAccount.class);
    when(titikRepository.save(any())).thenAnswer(inv -> {
      DenahLokasiTitik row = inv.getArgument(0);
      if (row.getId() == null) {
        row.setId(9L);
      }
      return row;
    });
    service =
        new DenahLokasiService(
            debiturRepository,
            titikRepository,
            kehadiranRepository,
            integrationRepository,
            mock(CompanyBrandingRepository.class),
            mock(CompanyBrandingStorageService.class),
            mock(FileStorageService.class),
            denahFiles,
            googleMapClient,
            mock(MenuAccessService.class),
            edgeFeatureGate);
  }

  @Test
  void tanpaLisensiDitolak() {
    org.mockito.Mockito.doThrow(new ApiException(HttpStatus.FORBIDDEN, EdgeFeatureGate.MESSAGE_NOT_LICENSED))
        .when(edgeFeatureGate)
        .requireEdgeLicensed();
    ApiException ex = assertThrows(ApiException.class, () -> service.list(actor, null));
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
  }

  @Test
  void nonaktifTidakIkutPushDanTeksNasabahTidakDiubah() {
    Debitur debitur = nasabah(-6.2, 106.8);
    debitur.setKtpAlamatLengkap("Jalan KTP asli");
    DenahLokasiTitik slot = new DenahLokasiTitik();
    slot.setId(3L);
    slot.setDebiturId(1L);
    slot.setJenis(DenahJenis.TEMPAT_TINGGAL);
    slot.setAktif(false);
    when(debiturRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(debitur));
    when(titikRepository.findByDebiturIdOrderByIdAsc(1L)).thenReturn(List.of(slot));
    List<PushPoint> push = service.collectPush();
    assertTrue(push.isEmpty());

    DenahLokasiTitik tambahan = new DenahLokasiTitik();
    tambahan.setId(8L);
    tambahan.setDebiturId(1L);
    tambahan.setJenis(DenahJenis.TAMBAHAN);
    tambahan.setLabel("Orang tua");
    tambahan.setLat(-6.1);
    tambahan.setLng(106.7);
    when(titikRepository.findById(8L)).thenReturn(Optional.of(tambahan));
    when(debiturRepository.findById(1L)).thenReturn(Optional.of(debitur));
    service.updateTambahan(actor, 8L, new TambahanRequest("Rumah orang tua", "Gang 2", -6.1, 106.7, true), null);
    assertEquals("Jalan KTP asli", debitur.getKtpAlamatLengkap());
    verify(debiturRepository, never()).save(any());
  }

  @Test
  void ubahKoordinatMenghapusMap() {
    DenahLokasiTitik row = new DenahLokasiTitik();
    row.setId(4L);
    row.setJenis(DenahJenis.DOMISILI);
    row.setMapPath("maps/4.png");
    when(titikRepository.findFirstByDebiturIdAndJenis(1L, DenahJenis.DOMISILI)).thenReturn(Optional.of(row));
    service.clearSlotMap(1L, DenahJenis.DOMISILI);
    assertNull(row.getMapPath());
    verify(denahFiles).delete("maps/4.png");
  }

  @Test
  void generateTanpaOriginDitolak() {
    when(debiturRepository.findById(1L)).thenReturn(Optional.of(nasabah(-6.2, 106.8)));
    when(kehadiranRepository.findById(KehadiranPointService.DEFAULT_KODE_CABANG)).thenReturn(Optional.empty());
    ApiException ex = assertThrows(ApiException.class, () -> service.generate(actor, 1L));
    assertEquals(DenahLokasiService.MSG_ORIGIN, ex.getMessage());
  }

  @Test
  void generateTanpaKeyDitolak() {
    when(debiturRepository.findById(1L)).thenReturn(Optional.of(nasabah(-6.2, 106.8)));
    KehadiranPoint origin = new KehadiranPoint(KehadiranPointService.DEFAULT_KODE_CABANG);
    origin.setLat(-6.17);
    origin.setLng(106.8);
    origin.setAktif(true);
    when(kehadiranRepository.findById(KehadiranPointService.DEFAULT_KODE_CABANG)).thenReturn(Optional.of(origin));
    when(integrationRepository.findById(any())).thenReturn(Optional.empty());
    ApiException ex = assertThrows(ApiException.class, () -> service.generate(actor, 1L));
    assertEquals(DenahLokasiService.MSG_KEY, ex.getMessage());
  }

  @Test
  void routesGagalTetapSimpanPetaGarisLurus() {
    Debitur debitur = nasabah(-6.2, 106.8);
    when(debiturRepository.findById(1L)).thenReturn(Optional.of(debitur));
    when(titikRepository.findByDebiturIdOrderByIdAsc(1L)).thenReturn(List.of());
    when(titikRepository.findFirstByDebiturIdAndJenis(1L, DenahJenis.TEMPAT_TINGGAL)).thenReturn(Optional.empty());
    KehadiranPoint origin = new KehadiranPoint(KehadiranPointService.DEFAULT_KODE_CABANG);
    origin.setLat(-6.17);
    origin.setLng(106.82);
    origin.setAktif(true);
    when(kehadiranRepository.findById(KehadiranPointService.DEFAULT_KODE_CABANG)).thenReturn(Optional.of(origin));
    IntegrationSettings settings = new IntegrationSettings();
    settings.setGoogleApiKey("kunci-uji");
    when(integrationRepository.findById(any())).thenReturn(Optional.of(settings));
    when(googleMapClient.encodedPolyline(any(), anyDouble(), anyDouble(), anyDouble(), anyDouble()))
        .thenReturn(null);
    when(googleMapClient.staticMapPng(any(), anyDouble(), anyDouble(), anyDouble(), anyDouble(), any()))
        .thenReturn(new byte[] {(byte) 137, 80, 78, 71, 1, 2, 3, 4});
    when(denahFiles.storeMap(anyLong(), any())).thenReturn("maps/9.png");

    var result = service.generate(actor, 1L);
    assertEquals(1, result.dibuat());
    verify(googleMapClient)
        .staticMapPng(any(), anyDouble(), anyDouble(), anyDouble(), anyDouble(), any());
  }

  @Test
  void pdfHanyaTitikAktifBerfotoAtauPeta() {
    assertFalse(DenahLokasiService.masukCetakAtauPushAktif(false, true, true));
    assertFalse(DenahLokasiService.masukCetakAtauPushAktif(true, false, false));
    assertTrue(DenahLokasiService.masukCetakAtauPushAktif(true, true, false));
    assertTrue(DenahLokasiService.masukCetakAtauPushAktif(true, false, true));
  }

  @Test
  void payloadPushTidakMemuatPng() throws Exception {
    EdgeDenahPushItem item = new EdgeDenahPushItem("slot:1:DOMISILI", 1L, "00001", "DOMISILI", -6.2, 106.8, null);
    String json = new ObjectMapper().writeValueAsString(new EdgeDenahPushRequest(List.of(item)));
    assertFalse(json.contains("png"));
    assertFalse(json.contains("map"));
    assertTrue(json.contains("foto_base64"));
  }

  @Test
  void pdfKosongDitolakDanAdaHalamanMenulisPdf() {
    Debitur debitur = nasabah(null, null);
    when(debiturRepository.findById(1L)).thenReturn(Optional.of(debitur));
    when(titikRepository.findByDebiturIdOrderByIdAsc(1L)).thenReturn(List.of());
    ApiException ex = assertThrows(ApiException.class, () -> service.pdf(actor, 1L));
    assertEquals(DenahLokasiService.MSG_PDF_KOSONG, ex.getMessage());
    byte[] pdf =
        DenahPdfWriter.write(
            "Budi",
            null,
            null,
            List.of(new DenahPdfWriter.Halaman("DOMISILI", "Jl. Mawar", null, null)));
    assertTrue(pdf.length > 4);
    assertEquals('%', pdf[0]);
  }

  private static Debitur nasabah(Double lat, Double lng) {
    Debitur debitur = new Debitur();
    debitur.setCif("00001");
    debitur.setNik("1234567890123456");
    debitur.setNamaLengkap("Budi");
    debitur.setKtpLat(lat);
    debitur.setKtpLng(lng);
    try {
      var id = Debitur.class.getDeclaredField("id");
      id.setAccessible(true);
      id.set(debitur, 1L);
    } catch (ReflectiveOperationException ex) {
      throw new IllegalStateException(ex);
    }
    return debitur;
  }
}
