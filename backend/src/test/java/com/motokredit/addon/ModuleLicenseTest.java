package com.motokredit.addon;

import static com.motokredit.addon.AddonTestKeys.NOW;
import static com.motokredit.addon.AddonTestKeys.moduleToken;
import static com.motokredit.addon.AddonTestKeys.token;
import static com.motokredit.addon.LicenseFixture.MID;
import static com.motokredit.addon.LicenseFixture.MID_LAIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import com.motokredit.common.web.ApiException;
import com.motokredit.license.LicenseKind;
import com.motokredit.license.LicenseTokenClaims;
import com.motokredit.license.LicenseTokenException;
import com.motokredit.license.LicenseTokenVerifier;
import com.motokredit.license.repo.LicenseModuleRedeemRepository.Redeem;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class ModuleLicenseTest {

  private static final Instant NBF = NOW.minus(Duration.ofMinutes(10));
  private final LicenseFixture fx = new LicenseFixture();
  private final LicenseTokenVerifier verifier = AddonTestKeys.verifier();

  @Test
  void klaimModulTerbacaDanKlaimLamaTetap() {
    LicenseTokenClaims c = verifier.verify(moduleToken(MID, "a", "UJI", "SURAT_PK"));
    assertEquals(LicenseKind.MODULE, c.kind());
    assertEquals("UJI", c.paket());
    assertEquals(List.of("SURAT_PK"), c.fitur());

    assertEquals(LicenseKind.CORE, verifier.verify(token(MID, "b", NBF, "")).kind());
    assertEquals(
        LicenseKind.EDGE, verifier.verify(token(MID, "c", NBF, ",\"kind\":\"EDGE\"")).kind());
    assertEquals(
        2, verifier.verify(token(MID, "d", NBF, ",\"kind\":\"BRANCH\",\"seat\":2")).seat());
  }

  @Test
  void klaimModulTidakSahDitolak() {
    for (String extra :
        List.of(
            ",\"kind\":\"MODULE\"",
            ",\"kind\":\"MODULE\",\"paket\":\"UJI\"",
            ",\"kind\":\"MODULE\",\"paket\":\"uji\",\"fitur\":[\"SURAT_PK\"]",
            ",\"kind\":\"MODULE\",\"paket\":\"UJI\",\"fitur\":[]",
            ",\"kind\":\"MODULE\",\"paket\":\"UJI\",\"fitur\":\"SURAT_PK\"",
            ",\"kind\":\"MODULE\",\"paket\":\"UJI\",\"fitur\":[\"SURAT_PK\",\"SURAT_PK\"]",
            ",\"kind\":\"MODULE\",\"paket\":\"UJI\",\"fitur\":[\"SURAT_PK\"],\"seat\":2",
            ",\"kind\":\"EDGE\",\"paket\":\"UJI\"",
            ",\"fitur\":[\"SURAT_PK\"]")) {
      assertThrows(LicenseTokenException.class, () -> verifier.verify(token(MID, "x", NBF, extra)), extra);
    }
  }

  @Test
  void modulButuhCoreDanMesinYangSama() {
    String sah = moduleToken(MID, "a", "UJI", "SURAT_PK");
    tolak("CORE", () -> fx.service.redeemModule(sah));
    fx.coreAktif();
    tolak(
        "tidak untuk komputer ini",
        () -> fx.service.redeemModule(moduleToken(MID_LAIN, "b", "UJI", "SURAT_PK")));
    tolak("belum dikenal", () -> fx.service.redeemModule(moduleToken(MID, "c", "UJI", "BARU")));
    tolak("tab EDGE", () -> fx.service.redeemModule(token(MID, "d", NBF, ",\"kind\":\"EDGE\"")));
    tolak("superadmin", () -> fx.service.unlock(sah));
    assertTrue(fx.redeems.isEmpty());

    fx.service.redeemModule(sah);
    assertEquals("UJI", fx.service.moduleLicenses().get(0).paket());
    tolak("sudah pernah digunakan", () -> fx.service.redeemModule(sah));
  }

  @Test
  void lisensiBerlakuSelamanyaDanDigantiTokenBaru() {
    fx.coreAktif();
    fx.service.redeemModule(moduleToken(MID, "a", NBF, "UJI", "SURAT_PK"));
    assertEquals(1, fx.serviceAt(NOW.plus(Duration.ofDays(3650))).moduleLicenses().size());

    tolak(
        "lebih lama",
        () ->
            fx.service.redeemModule(
                moduleToken(MID, "b", NBF.minusSeconds(60), "UJI", "SURAT_PK")));
    Instant baru = NBF.plusSeconds(60);
    fx.service.redeemModule(moduleToken(MID, "c", baru, "UJI", "SURAT_PK"));
    assertEquals(1, fx.service.moduleLicenses().size());
    assertEquals(baru, fx.service.moduleLicenses().get(0).issuedAt());
  }

  @Test
  void catatanMesinLainAtauRusakDiabaikan() {
    fx.coreAktif();
    String asing = moduleToken(MID_LAIN, "a", "UJI", "SURAT_PK");
    fx.redeems.add(new Redeem("UJI", MID_LAIN, "a", asing, NOW));
    fx.redeems.add(new Redeem("UJI", MID, "b", asing, NOW));
    fx.redeems.add(new Redeem("LAIN", MID, "c", "rusak", NOW));
    assertTrue(fx.service.moduleLicenses().isEmpty());
  }

  @Test
  void coreDanEdgeTetapBerjalan() {
    fx.service.unlock(token(MID, "core", NBF, ",\"kind\":\"CORE\""));
    verify(fx.wipe).wipeForLicenseUnlocked();
    assertFalse(fx.service.isEdgeLicensed());
    assertTrue(fx.service.unlock(token(MID, "edge", NBF, ",\"kind\":\"EDGE\"")).edgeLicensed());
    fx.service.redeemModule(moduleToken(MID, "mod", "UJI", "SURAT_PK"));
    assertTrue(fx.service.isEdgeLicensed());
  }

  private static void tolak(String potongan, Executable aksi) {
    ApiException ex = assertThrows(ApiException.class, aksi);
    assertTrue(ex.getMessage().contains(potongan), ex.getMessage());
  }
}
