package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xentrix.hq.domain.HqPackageRequest;
import com.xentrix.hq.repo.HqPackageRequestRepository;
import com.xentrix.hq.web.dto.HqAddonCatalogResponse;
import com.xentrix.hq.web.dto.HqPackageHistoryResponse;
import com.xentrix.hq.web.dto.HqPackageRequestDto;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Signature;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class HqAddonPackageTest {

  @TempDir Path root;
  Path archive;
  HqAddonFixture fx;
  HqPackageArchiveCatalog catalog;
  HqPackageService service;
  List<HqPackageRequest> saved = new ArrayList<>();

  @BeforeEach
  void setUp() throws Exception {
    fx = new HqAddonFixture(root);
    archive = Files.createDirectories(root.resolve("archive"));
    catalog = new HqPackageArchiveCatalog(fx.props);
    HqPackageRequestRepository requests = mock(HqPackageRequestRepository.class);
    when(requests.save(any()))
        .thenAnswer(
            i -> {
              saved.add(i.getArgument(0));
              return i.getArgument(0);
            });
    when(fx.issues.findLicensedAddons(7L)).thenReturn(List.of("UJI"));
    service =
        new HqPackageService(
            catalog, requests, fx.companies, fx.auth, fx.issues, new HqAddonArchive(fx.signer));
  }

  @Test
  void downloadIsRecordedAndPatchChainUntouched() throws Exception {
    byte[] zip = zip("UJI", "1.10", "isi", "isi");
    Files.write(archive.resolve("Xentrix-addon-uji-1.10.zip"), zip);
    Files.write(archive.resolve("Xentrix-addon-uji-1.9.zip"), zip("UJI", "1.9", "isi", "isi"));
    Files.write(archive.resolve("Xentrix-addon-lain-1.0.zip"), zip("LAIN", "1.0", "isi", "isi"));
    Files.write(archive.resolve("Xentrix-full-1.0.14.zip"), new byte[] {1});

    assertEquals(1, catalog.listFull().size());
    assertTrue(catalog.listDelta().isEmpty());

    HqAddonCatalogResponse c = service.addonCatalog(null, 7L);
    assertEquals(List.of("1.10", "1.9"), c.items().stream().map(i -> i.versi()).toList());
    assertNull(c.items().get(0).masalah());
    assertEquals("1.0.14", c.items().get(0).minXentrix());

    var dl = download("uji", "1.10");
    assertArrayEquals(zip, dl.bytes());
    assertEquals("Xentrix-addon-uji-1.10.zip", dl.filename());
    HqPackageHistoryResponse h = HqPackageHistoryResponse.from(saved.get(0));
    assertEquals("ADDON", h.kind());
    assertEquals("UJI 1.10", h.rangeLabel());
  }

  @Test
  void unlicensedOrInvalidPackagesRejected() throws Exception {
    Files.write(archive.resolve("Xentrix-addon-lain-1.0.zip"), zip("LAIN", "1.0", "isi", "isi"));
    Files.write(archive.resolve("Xentrix-addon-uji-1.0.zip"), zip("UJI", "1.0", "isi", "ubah"));
    Files.write(archive.resolve("Xentrix-addon-uji-2.0.zip"), zip("UJI", "1.0", "isi", "isi"));
    Files.write(archive.resolve("Xentrix-addon-uji-3.0.zip"), new byte[] {1, 2, 3});

    assertEquals(HttpStatus.FORBIDDEN, rejected("LAIN", "1.0").getStatusCode());
    assertEquals(HttpStatus.NOT_FOUND, rejected("UJI", "9.9").getStatusCode());
    for (String v : List.of("1.0", "2.0", "3.0")) {
      assertEquals(HttpStatus.BAD_REQUEST, rejected("UJI", v).getStatusCode());
    }
    assertTrue(service.addonCatalog(null, 7L).items().stream().allMatch(i -> i.masalah() != null));
    assertTrue(saved.isEmpty());
  }

  private HqPackageService.PackageDownload download(String paket, String versi) {
    return service.download(null, new HqPackageRequestDto(7L, "ADDON", versi, null, null, paket));
  }

  private ResponseStatusException rejected(String paket, String versi) {
    return assertThrows(ResponseStatusException.class, () -> download(paket, versi));
  }

  private static byte[] zip(String paket, String versi, String signed, String actual)
      throws Exception {
    String manifest =
        "{\"format\":1,\"paket\":\""
            + paket
            + "\",\"versi\":\""
            + versi
            + "\",\"minXentrix\":\"1.0.14\",\"fitur\":[\"SURAT_PK\"],\"berkas\":{\"surat_pk/a.json\":\""
            + HqAddonArchive.sha256(signed.getBytes(StandardCharsets.UTF_8))
            + "\"}}";
    Signature s = Signature.getInstance("SHA256withRSA");
    s.initSign(HqAddonFixture.KEYS.getPrivate());
    s.update((HqAddonArchive.AWALAN + manifest).getBytes(StandardCharsets.UTF_8));
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (ZipOutputStream z = new ZipOutputStream(out)) {
      put(z, "manifest.json", manifest);
      put(z, "manifest.sig", Base64.getEncoder().encodeToString(s.sign()));
      put(z, "surat_pk/a.json", actual);
    }
    return out.toByteArray();
  }

  private static void put(ZipOutputStream z, String name, String isi) throws Exception {
    z.putNextEntry(new ZipEntry(name));
    z.write(isi.getBytes(StandardCharsets.UTF_8));
    z.closeEntry();
  }
}
