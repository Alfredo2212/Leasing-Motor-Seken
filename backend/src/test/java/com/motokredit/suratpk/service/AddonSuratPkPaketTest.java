package com.motokredit.suratpk.service;

import static com.motokredit.addon.AddonTestPaket.zip;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mock;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.addon.AddonModules;
import com.motokredit.addon.AddonTestKeys;
import com.motokredit.addon.AddonTestPaket;
import com.motokredit.addon.LicenseFixture;
import com.motokredit.addon.LicensedAddonModuleCheck;
import com.motokredit.addon.paket.AddonArsip;
import com.motokredit.addon.service.AddonService;
import com.motokredit.addon.web.dto.AddonDtos.Hasil;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkMapping.Pilihan;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import com.motokredit.suratpk.model.SuratPkSumber;
import com.motokredit.version.AppVersionService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.mock.web.MockMultipartFile;

class AddonSuratPkPaketTest {

  private static final String T = SuratPkAddonFitur.TEMPLATE;
  private static final String D = SuratPkAddonFitur.DEFAULT;
  private static final byte[] TEMPLATE = template(s -> {});

  private final LicenseFixture fx = new LicenseFixture().coreAktif();
  private final AddonTestPaket.Memori repo = new AddonTestPaket.Memori();
  private final AddonArsip arsip = new AddonArsip(AddonTestKeys.verifier());
  private final AppVersionService versi = new AppVersionService("1.0.14");
  private final SuratPkAddonFitur handler = new SuratPkAddonFitur(new SuratPkExcelWriter());
  private final LicensedAddonModuleCheck modul =
      new LicensedAddonModuleCheck(fx.service, repo, arsip, versi, List.of(handler));
  private final AddonService service =
      new AddonService(fx.service, mock(MenuAccessService.class), modul, arsip, repo, versi);
  private final AddonSuratPkPaket paket = new AddonSuratPkPaket(modul);
  private final UserAccount sa = akun(true);
  private final UserAccount user = akun(false);

  @Test
  void pemasanganMengaktifkanSuratPk() {
    tolak("belum aktif", () -> pasang(zip("UJI", "1.0", berkas("Kota A"))));
    lisensi("UJI");
    assertFalse(modul.isActive(AddonModules.SURAT_PK));
    assertEquals(
        "Paket belum dipasang.", service.ringkasan(user).paket().get(0).fitur().get(0).alasan());

    Hasil h = pasang(zip("UJI", "1.0", berkas("Kota A")));
    assertEquals("Paket UJI 1.0 berhasil dipasang.", h.pesan());
    assertEquals("1.0", h.ringkasan().paket().get(0).versi());
    assertTrue(modul.isActive(AddonModules.SURAT_PK));
    assertArrayEquals(TEMPLATE, paket.template());
    assertEquals(
        new Pilihan(SuratPkSumber.KONSTANTA, "Kota A"),
        paket.mappingDefault().untuk(SuratPkMappingKey.BERTEMPAT));
  }

  @Test
  void hanyaSuperadminYangMengelola() {
    String token = AddonTestKeys.moduleToken(LicenseFixture.MID, "a", "UJI", "SURAT_PK");
    tolak("superadmin", () -> service.aktifkan(user, token));
    tolak("superadmin", () -> service.pasang(user, file(zip("UJI", "1.0", berkas("A")))));
    assertFalse(service.ringkasan(user).bolehKelola());
  }

  @Test
  void aturanVersiDanBentrok() {
    lisensi("UJI");
    lisensi("LAIN");
    pasang(zip("UJI", "1.9", berkas("A")));
    assertTrue(pasang(zip("UJI", "1.10", berkas("B"))).pesan().contains("diperbarui"));
    assertEquals("B", paket.mappingDefault().untuk(SuratPkMappingKey.BERTEMPAT).konstanta());
    assertTrue(pasang(zip("UJI", "1.10", berkas("B"))).pesan().contains("dipasang ulang"));
    tolak("lebih lama", () -> pasang(zip("UJI", "1.9", berkas("A"))));
    tolak("paket UJI", () -> pasang(zip("LAIN", "1.0", berkas("A"))));
    tolak(
        "1.0.15",
        () -> pasang(zip("UJI", "2.0", berkas("A"), m -> m.put("minXentrix", "1.0.15"), e -> {})));
    assertEquals("1.10", repo.isi.get("UJI").versi());
  }

  @Test
  void paketRusakAtauDiubahDitolak() {
    lisensi("UJI");
    Map<String, byte[]> b = berkas("A");
    tolak("rusak", () -> pasang(new byte[] {1, 2, 3}));
    tolak("5 MB", () -> pasang(new byte[AddonArsip.MAKS_ZIP + 1]));
    tolak("bertanda tangan", () -> pasang(zip("UJI", "1.0", b, m -> {}, e -> e.remove("manifest.sig"))));
    tolak(
        "Tanda tangan",
        () ->
            pasang(
                zip(
                    "UJI",
                    "1.0",
                    b,
                    m -> {},
                    e ->
                        e.put(
                            "manifest.json",
                            bytes(new String(e.get("manifest.json"), StandardCharsets.UTF_8)
                                .replace("\"1.0\"", "\"9.0\""))))));
    tolak("diubah", () -> pasang(zip("UJI", "1.0", b, m -> {}, e -> e.put(D, bytes("{}")))));
    tolak("tidak ada", () -> pasang(zip("UJI", "1.0", b, m -> {}, e -> e.remove(D))));
    tolak("tidak tercantum", () -> pasang(zip("UJI", "1.0", b, m -> {}, e -> e.put("x/y.txt", b.get(D)))));
    tolak("tidak diizinkan", () -> pasang(zip("UJI", "1.0", b, m -> {}, e -> e.put("../y.txt", b.get(D)))));
    tolak("terlalu besar", () -> pasang(zip("UJI", "1.0", Map.of(T, new byte[21 * 1024 * 1024]))));
    tolak("wajib ada", () -> pasang(zip("UJI", "1.0", Map.of(T, TEMPLATE))));
    tolak("Format", () -> pasang(zip("UJI", "1.0", b, m -> m.put("format", 2), e -> {})));
    tolak("Manifest", () -> pasang(zip("UJI", "satu", b)));
    tolak(
        "belum dikenal",
        () -> pasang(zip("UJI", "1.0", b, m -> m.put("fitur", List.of("SURAT_PK", "BARU")), e -> {})));
    tolak(
        "tercakup",
        () -> pasang(zip("UJI", "1.0", b, m -> m.put("fitur", List.of("BARU")), e -> {})));
    Map<String, byte[]> lebih = new HashMap<>(b);
    lebih.put("surat_pk/lain.txt", bytes("x"));
    tolak("tidak diizinkan", () -> pasang(zip("UJI", "1.0", lebih)));
    assertTrue(repo.isi.isEmpty());
  }

  @Test
  void isiTersimpanYangRusakHanyaMematikanFitur() {
    lisensi("UJI");
    pasang(zip("UJI", "1.0", berkas("A")));
    repo.berkas("UJI", "SURAT_PK").put(T, bytes("rusak"));
    assertFalse(modul.isActive("SURAT_PK"));
    assertTrue(service.ringkasan(sa).paket().get(0).fitur().get(0).alasan().contains("rusak"));
    assertThrows(ApiException.class, paket::template);
    repo.berkas("UJI", "SURAT_PK").remove(T);
    assertFalse(modul.isActive("SURAT_PK"));

    pasang(zip("UJI", "1.0", berkas("A")));
    assertTrue(modul.isActive("SURAT_PK"));
    repo.gagal = true;
    assertFalse(modul.isActive("SURAT_PK"));
    repo.gagal = false;

    // Paket tertinggal tanpa lisensi mesin ini: hanya superadmin yang melihatnya.
    fx.redeems.clear();
    assertFalse(modul.isActive("SURAT_PK"));
    assertTrue(service.ringkasan(user).paket().isEmpty());
    assertNull(service.ringkasan(sa).paket().get(0).diaktifkanPada());
  }

  @Test
  void templateHarusCocokDenganKatalog() {
    SuratPkExcelWriter w = new SuratPkExcelWriter();
    w.periksaTemplate(TEMPLATE);
    tolak("tidak dapat dibaca", () -> w.periksaTemplate(bytes("bukan excel")));
    tolak("sheet Inputan", () -> w.periksaTemplate(template(s -> s.getWorkbook().setSheetName(0, "X"))));
    tolak("J18", () -> w.periksaTemplate(template(s -> rumus(s, "J18", "J11"))));
    tolak("K50", () -> w.periksaTemplate(template(s -> rumus(s, "K50", "K45-K46"))));
    tolak("J11", () -> w.periksaTemplate(template(s -> rumus(s, "J11", "1+1"))));
    tolak(
        "gabungan",
        () -> w.periksaTemplate(template(s -> s.addMergedRegion(CellRangeAddress.valueOf("I11:J11")))));
  }

  @Test
  void defaultMappingDivalidasi() {
    assertEquals(
        SuratPkSumber.ISI_MANUAL,
        SuratPkAddonFitur.mapping(bytes("{\"mapping\":{}}")).untuk(SuratPkMappingKey.BERTEMPAT).sumber());
    for (String salah :
        List.of(
            "bukan json",
            "{}",
            "{\"mapping\":{\"X\":{\"sumber\":\"ISI_MANUAL\"}}}",
            "{\"mapping\":{\"POKOK\":{\"sumber\":\"KONSTANTA\"}}}",
            "{\"mapping\":{\"BERTEMPAT\":{\"sumber\":\"KONSTANTA\"}}}",
            "{\"mapping\":{\"BERTEMPAT\":null}}")) {
      assertThrows(ApiException.class, () -> SuratPkAddonFitur.mapping(bytes(salah)), salah);
    }
  }

  @Test
  void templateKerjaLokalLolos() throws IOException {
    Path dir = Path.of("../data/suratpk");
    Path t = dir.resolve("template-surat-pk.xlsx");
    Path d = dir.resolve("default-surat-pk.json");
    assumeTrue(Files.isRegularFile(t) && Files.isRegularFile(d));
    handler.periksa(Map.of(T, Files.readAllBytes(t), D, Files.readAllBytes(d)));
  }

  private void lisensi(String nama) {
    service.aktifkan(sa, AddonTestKeys.moduleToken(LicenseFixture.MID, nama, nama, "SURAT_PK"));
  }

  private Hasil pasang(byte[] zip) {
    return service.pasang(sa, file(zip));
  }

  private static MockMultipartFile file(byte[] zip) {
    return new MockMultipartFile("file", "paket.zip", "application/zip", zip);
  }

  private static Map<String, byte[]> berkas(String kota) {
    return Map.of(
        T,
        TEMPLATE,
        D,
        bytes("{\"mapping\":{\"BERTEMPAT\":{\"sumber\":\"KONSTANTA\",\"konstanta\":\"" + kota + "\"}}}"));
  }

  private static byte[] bytes(String s) {
    return s.getBytes(StandardCharsets.UTF_8);
  }

  private static byte[] template(Consumer<Sheet> ubah) {
    try (XSSFWorkbook wb = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet s = wb.createSheet("Inputan");
      rumus(s, "J18", "J16");
      rumus(s, "K50", "K45-K46+K49+K48");
      ubah.accept(s);
      wb.write(out);
      return out.toByteArray();
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
  }

  private static void rumus(Sheet s, String sel, String rumus) {
    CellReference r = new CellReference(sel);
    var row = s.getRow(r.getRow()) == null ? s.createRow(r.getRow()) : s.getRow(r.getRow());
    row.createCell(r.getCol()).setCellFormula(rumus);
  }

  private static UserAccount akun(boolean sa) {
    UserAccount u = new UserAccount();
    u.setSa(sa);
    u.setUsername(sa ? "sa" : "user");
    return u;
  }

  private static void tolak(String potongan, Executable aksi) {
    ApiException ex = assertThrows(ApiException.class, aksi);
    assertTrue(ex.getMessage().contains(potongan), ex.getMessage());
  }
}
