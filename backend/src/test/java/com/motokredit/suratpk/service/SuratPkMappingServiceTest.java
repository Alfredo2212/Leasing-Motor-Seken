package com.motokredit.suratpk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.repo.UserMenuRepository;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.addon.AddonModuleCheck;
import com.motokredit.addon.AddonModules;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkMapping.Pilihan;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import com.motokredit.suratpk.model.SuratPkMappingTersimpan;
import com.motokredit.suratpk.model.SuratPkMappingTersimpan.Baris;
import com.motokredit.suratpk.model.SuratPkSumber;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Mapping;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingBaris;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingPerubahan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingSimpanRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class SuratPkMappingServiceTest {

  private static final Pilihan KOTA = new Pilihan(SuratPkSumber.KONSTANTA, "Kota Uji");

  private final UserMenuRepository menus = mock(UserMenuRepository.class);
  private final UserAccountRepository users = mock(UserAccountRepository.class);
  private final SuratPkPaket paket = mock(SuratPkPaket.class);
  private final MemoriSuratPkMappingRepository repo = new MemoriSuratPkMappingRepository();
  private final SuratPkMappingService service = service(AddonModules.SURAT_PK::equals);
  private UserAccount user;

  @BeforeEach
  void setUp() {
    user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", 5L);
    user.setFullName("Rina Admin");
    when(menus.existsByUserIdAndMenuCode(5L, MenuCodes.MASTER_KREDIT)).thenReturn(true);
    when(users.findById(5L)).thenReturn(Optional.of(user));
    when(paket.mappingDefault())
        .thenReturn(new SuratPkMapping(Map.of(SuratPkMappingKey.BERTEMPAT, KOTA)));
  }

  private SuratPkMappingService service(AddonModuleCheck check) {
    return new SuratPkMappingService(
        check, new MenuAccessService(menus, () -> false, check), users, paket, repo);
  }

  @Test
  void tanpaPengaturanMemakaiDefaultPaket() {
    Mapping m = service.baca(user);
    assertEquals(0, m.versi());
    assertNull(m.diubahPada());
    assertEquals(SuratPkMappingKey.values().length, m.baris().size());
    assertTrue(m.baris().stream().allMatch(MappingBaris::bawaan));
    assertEquals("Kota Uji", baris(m, "BERTEMPAT").konstanta());
    assertEquals("AD8, AF8, AJ8", baris(m, "JATUH_TEMPO").sel());
    for (String kode : List.of("POKOK", "BUNGA", "ADMINISTRASI", "UANG_SEWA")) {
      assertEquals(1, baris(m, kode).pilihan().size(), kode);
      assertEquals("ISI_MANUAL", baris(m, kode).sumber());
    }
    assertEquals(KOTA, service.berlaku().untuk(SuratPkMappingKey.BERTEMPAT));
  }

  @Test
  void simpanDanKembalikanKeDefault() {
    Mapping m =
        simpan(0, ubah("BERTEMPAT", "KONSTANTA", " Kota Lain "), ubah("ID_COS", "CIF", "abaikan"));
    assertEquals(1, m.versi());
    assertEquals("Rina Admin", m.diubahOleh());
    assertNotNull(m.diubahPada());
    assertFalse(baris(m, "ID_COS").bawaan());
    assertEquals("NO_REFERENSI", baris(m, "ID_COS").sumberBawaan());
    assertEquals(
        new Pilihan(SuratPkSumber.KONSTANTA, "Kota Lain"),
        service.berlaku().untuk(SuratPkMappingKey.BERTEMPAT));
    assertEquals(
        new Pilihan(SuratPkSumber.CIF, null), service.berlaku().untuk(SuratPkMappingKey.ID_COS));

    // Baris yang tidak dikirim dibiarkan; memilih nilai default berarti kembali mengikuti paket.
    m = simpan(1, ubah("BERTEMPAT", "KONSTANTA", "Kota Uji"));
    assertTrue(baris(m, "BERTEMPAT").bawaan());
    assertEquals(List.of(new Baris("ID_COS", "CIF", null)), repo.isi.baris());

    m = simpan(2, new MappingPerubahan("ID_COS", null, null, true));
    assertTrue(baris(m, "ID_COS").bawaan());
    assertTrue(repo.isi.baris().isEmpty());
    assertEquals("Rina Admin", m.diubahOleh());
  }

  @Test
  void inputTidakValidDitolak() {
    for (MappingPerubahan p :
        List.of(
            ubah("TIDAK_ADA", "CIF", null),
            ubah(null, "CIF", null),
            ubah("ID_COS", "HP", null),
            ubah("ID_COS", null, null),
            ubah("POKOK", "KONSTANTA", "1"),
            ubah("BERTEMPAT", "KONSTANTA", "  "),
            ubah("BERTEMPAT", "KONSTANTA", "x".repeat(201)),
            ubah("BERTEMPAT", "KONSTANTA", "a\0b"))) {
      tolak(HttpStatus.BAD_REQUEST, () -> simpan(0, p));
    }
    tolak(HttpStatus.BAD_REQUEST, () -> service.simpan(user, null));
    assertEquals(0, repo.isi.versi());
  }

  @Test
  void simpanBersamaanDitolak() {
    simpan(0, ubah("ID_COS", "CIF", null));
    tolak(HttpStatus.CONFLICT, () -> simpan(0, ubah("ID_COS", "NO_KONTRAK", null)));
    repo.disalip = true;
    tolak(HttpStatus.CONFLICT, () -> simpan(1, ubah("ID_COS", "NO_KONTRAK", null)));
  }

  @Test
  void barisTersimpanYangTidakDikenalDilewati() {
    repo.isi =
        new SuratPkMappingTersimpan(
            1,
            5L,
            null,
            List.of(new Baris("LAMA", "CIF", null), new Baris("ID_COS", "HP", null)));
    assertEquals(
        SuratPkSumber.NO_REFERENSI, service.berlaku().untuk(SuratPkMappingKey.ID_COS).sumber());
  }

  @Test
  void butuhModulDanMenuMasterKredit() {
    when(menus.existsByUserIdAndMenuCode(5L, MenuCodes.MASTER_KREDIT)).thenReturn(false);
    when(menus.existsByUserIdAndMenuCode(5L, MenuCodes.PENGAJUAN_SURAT_PK)).thenReturn(true);
    tolak(HttpStatus.FORBIDDEN, () -> service.baca(user));
    tolak(HttpStatus.FORBIDDEN, () -> simpan(0));

    user.setSa(true);
    SuratPkMappingService mati = service(AddonModuleCheck.NONE);
    tolak(HttpStatus.FORBIDDEN, () -> mati.baca(user));
    tolak(
        HttpStatus.FORBIDDEN, () -> mati.simpan(user, new MappingSimpanRequest(0L, List.of())));
  }

  private Mapping simpan(long versi, MappingPerubahan... p) {
    return service.simpan(user, new MappingSimpanRequest(versi, List.of(p)));
  }

  private static MappingPerubahan ubah(String kode, String sumber, String konstanta) {
    return new MappingPerubahan(kode, sumber, konstanta, false);
  }

  private static MappingBaris baris(Mapping m, String kode) {
    return m.baris().stream().filter(b -> b.kode().equals(kode)).findFirst().orElseThrow();
  }

  private static void tolak(HttpStatus status, Executable aksi) {
    assertEquals(status, assertThrows(ApiException.class, aksi).getStatus());
  }
}
