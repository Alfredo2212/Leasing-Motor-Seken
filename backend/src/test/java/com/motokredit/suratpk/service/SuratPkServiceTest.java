package com.motokredit.suratpk.service;

import static com.motokredit.suratpk.service.SuratPkTestData.HARI_INI;
import static com.motokredit.suratpk.service.SuratPkTestData.rec;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.repo.UserMenuRepository;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.addon.AddonModuleCheck;
import com.motokredit.addon.AddonModules;
import com.motokredit.agunan.service.AgunanService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Wilayah;
import com.motokredit.debitur.repo.WilayahRepository;
import com.motokredit.debitur.service.DebiturService;
import com.motokredit.debitur.web.dto.DebiturListItemResponse;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.service.LoanContractService;
import com.motokredit.loan.web.dto.LoanAgunanRingkasDto;
import com.motokredit.loan.web.dto.LoanContractListItemResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Detail;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Field;
import com.motokredit.suratpk.web.dto.SuratPkDtos.KreditItem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.SheetVisibility;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class SuratPkServiceTest {

  private static final List<String> SCOPE = List.of("002");

  private final UserMenuRepository menus = mock(UserMenuRepository.class);
  private final LaporanScopeService scope = mock(LaporanScopeService.class);
  private final LoanContractService loans = mock(LoanContractService.class);
  private final LoanContractRepository loanRepo = mock(LoanContractRepository.class);
  private final UserAccountRepository users = mock(UserAccountRepository.class);
  private final DebiturService debiturs = mock(DebiturService.class);
  private final WilayahRepository wilayah = mock(WilayahRepository.class);
  private final AgunanService agunans = mock(AgunanService.class);
  private final SystemDateService tanggal = mock(SystemDateService.class);
  private final SuratPkPaket paket = mock(SuratPkPaket.class);

  private UserAccount user;
  private SuratPkService service;

  @BeforeEach
  void setUp() {
    user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", 5L);
    user.setHomeBranch("002");
    // Hanya menu Surat PK, tanpa KREDIT / NASABAH / AGUNAN.
    when(menus.existsByUserIdAndMenuCode(5L, MenuCodes.PENGAJUAN_SURAT_PK)).thenReturn(true);
    when(scope.resolveScope(user)).thenReturn(SCOPE);
    when(scope.defaultFilterCabang(user)).thenReturn("002");
    when(scope.inScope(user, "002")).thenReturn(true);
    when(tanggal.current()).thenReturn(HARI_INI);
    when(paket.mappingDefault()).thenReturn(SuratPkMapping.bawaan());
    when(debiturs.get(20L)).thenReturn(SuratPkTestData.nasabah());
    when(users.findById(5L)).thenReturn(Optional.of(user));
    service = service(AddonModules.SURAT_PK::equals);
  }

  private SuratPkService service(AddonModuleCheck check) {
    return new SuratPkService(
        check,
        new MenuAccessService(menus, () -> false, check),
        scope,
        loans,
        loanRepo,
        users,
        debiturs,
        wilayah,
        agunans,
        tanggal,
        new SuratPkMapper(),
        paket,
        new SuratPkExcelWriter(),
        new MemoriSuratPkRepository(),
        new SuratPkMappingService(
            check,
            new MenuAccessService(menus, () -> false, check),
            users,
            paket,
            new MemoriSuratPkMappingRepository()),
        mock(MasterCabangRepository.class));
  }

  @Test
  void pencarianMenyaringStatusNasabahDraftDanKataKunci() {
    when(loans.list("002", SCOPE))
        .thenReturn(
            List.of(
                item(1L, 20L, "DRAFT_INPUT", null),
                item(2L, 20L, "MENUNGGU_OTORISASI_DROPPING", null),
                item(3L, 20L, "ACTIVE", "0003/KRD/002/2026"),
                item(4L, 20L, "DITOLAK", null),
                item(5L, 20L, "PAID_OFF", null),
                item(6L, 20L, "REVERSED", null),
                item(7L, 21L, "DRAFT_INPUT", null)));
    when(debiturs.list())
        .thenReturn(
            List.of(
                rec(DebiturListItemResponse.class, "id", 20L, "status", "COMPLETE"),
                rec(DebiturListItemResponse.class, "id", 21L, "status", "DRAFT")));

    assertEquals(List.of(1L, 2L, 3L), cari(null));
    assertEquals(List.of(2L), cari(" ref/2026/2 "));
    assertEquals(List.of(1L, 2L, 3L), cari("cif001"));
    assertEquals(List.of(1L, 2L, 3L), cari("budi"));
    assertEquals(List.of(3L), cari("0003/krd"));
    assertEquals(List.of(), cari("REK-"));
  }

  @Test
  void pencarianMengikutiCakupanCabang() {
    tolak(HttpStatus.FORBIDDEN, () -> service.cariKredit(user, null, "003"));
    tolak(HttpStatus.BAD_REQUEST, () -> service.cariKredit(user, null, "000"));
    when(scope.resolveScope(user)).thenReturn(List.of());
    assertTrue(service.cariKredit(user, null, null).isEmpty());
    verify(loans, never()).list(any(), anyList());
  }

  @Test
  void tanpaModulAtauMenuDitolak() {
    user.setSa(true);
    SuratPkService mati = service(AddonModuleCheck.NONE);
    tolak(HttpStatus.FORBIDDEN, () -> mati.cariKredit(user, null, null));
    tolak(HttpStatus.FORBIDDEN, () -> mati.detail(user, 10L));
    tolak(HttpStatus.FORBIDDEN, () -> mati.unduh(user, 10L));

    user.setSa(false);
    when(menus.existsByUserIdAndMenuCode(5L, MenuCodes.PENGAJUAN_SURAT_PK)).thenReturn(false);
    when(menus.existsByUserIdAndMenuCode(5L, MenuCodes.KREDIT)).thenReturn(true);
    tolak(HttpStatus.FORBIDDEN, () -> service.cariKredit(user, null, null));
    tolak(HttpStatus.FORBIDDEN, () -> service.detail(user, 10L));
  }

  @Test
  void detailDiLuarCakupanDitolak() {
    loan("ACTIVE", "003", 5L);
    tolak(HttpStatus.FORBIDDEN, () -> service.detail(user, 10L));

    UserAccount pembuatLain = new UserAccount();
    pembuatLain.setHomeBranch("003");
    when(users.findById(9L)).thenReturn(Optional.of(pembuatLain));
    loan("DRAFT_INPUT", null, 9L);
    tolak(HttpStatus.FORBIDDEN, () -> service.detail(user, 10L));
    tolak(HttpStatus.FORBIDDEN, () -> service.unduh(user, 10L));
    verify(loans, never()).get(any());
    verify(paket, never()).template();

    tolak(HttpStatus.NOT_FOUND, () -> service.detail(user, 99L));
  }

  @Test
  void detailMenolakStatusLainDanNasabahDraft() {
    loan("PAID_OFF", "002", 5L);
    tolak(HttpStatus.CONFLICT, () -> service.detail(user, 10L));

    loan("DRAFT_INPUT", null, 5L);
    when(debiturs.get(20L)).thenReturn(rec(DebiturResponse.class, "id", 20L, "status", "DRAFT"));
    tolak(HttpStatus.CONFLICT, () -> service.detail(user, 10L));
  }

  @Test
  void detailMemakaiSatuAgunanComplete() {
    loan("DRAFT_INPUT", null, 5L, "COMPLETE", "DRAFT");
    Wilayah kel = mock(Wilayah.class);
    when(kel.getNama()).thenReturn("Ranai Kota");
    when(wilayah.findById(3L)).thenReturn(Optional.of(kel));

    Detail d = service.detail(user, 10L);
    assertEquals("002", d.kredit().kodeCabang());
    assertEquals(HARI_INI, d.tanggalSistem());
    assertEquals(1, d.jumlahAgunan());
    assertEquals(30L, d.agunanId());
    assertEquals(4, d.bagian().size());
    assertEquals("B-001", field(d, "BPKB_NOMOR").nilai());
    assertEquals("JL. Mawar RT/RW : 001/006 Kelurahan/Desa Ranai Kota", field(d, "ALAMAT_KTP").nilai());
    assertTrue(field(d, "ALAMAT_SEKARANG").rumus());
    assertEquals(field(d, "ALAMAT_KTP").nilai(), field(d, "ALAMAT_SEKARANG").nilai());
    assertFalse(field(d, "TANGGAL").rumus());
  }

  @Test
  void tanpaAtauBanyakAgunanMengosongkanKendaraan() {
    loan("ACTIVE", "002", 5L, "DRAFT");
    Detail nol = service.detail(user, 10L);
    assertEquals(0, nol.jumlahAgunan());
    assertNull(nol.agunanId());
    assertNull(field(nol, "BPKB_NOMOR").nilai());
    assertEquals("12", field(nol, "JANGKA_WAKTU").nilai());

    loan("ACTIVE", "002", 5L, "COMPLETE", "COMPLETE");
    Detail dua = service.detail(user, 10L);
    assertEquals(2, dua.jumlahAgunan());
    assertNull(dua.agunanId());
    assertNull(field(dua, "BPKB_NOMOR").nilai());
  }

  @Test
  void unduhanBerisiSemuaSheetDanBolehTanpaData() throws IOException {
    loan("DRAFT_INPUT", null, 5L);
    when(debiturs.get(20L))
        .thenReturn(rec(DebiturResponse.class, "id", 20L, "status", "COMPLETE"));
    try (XSSFWorkbook wb = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      wb.createSheet("Inputan").createRow(17).createCell(9).setCellFormula("J16");
      wb.createSheet("Logo");
      wb.setSheetVisibility(1, SheetVisibility.HIDDEN);
      wb.write(out);
      when(paket.template()).thenReturn(out.toByteArray());
    }

    SuratPkService.Unduhan u = service.unduh(user, 10L);
    assertEquals("Surat-PK-REF-2026-00001.xlsx", u.namaFile());
    try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(u.isi()))) {
      assertEquals(2, wb.getNumberOfSheets());
      assertTrue(wb.isSheetHidden(1));
      Sheet s = wb.getSheet("Inputan");
      assertEquals(HARI_INI, s.getRow(7).getCell(9).getLocalDateTimeCellValue().toLocalDate());
      assertEquals("-", s.getRow(10).getCell(9).getStringCellValue());
      assertEquals(CellType.FORMULA, s.getRow(17).getCell(9).getCellType());
      assertEquals(12, s.getRow(50).getCell(9).getNumericCellValue());
    }
  }

  @Test
  void namaFileMembersihkanKarakterTerlarang() {
    assertEquals(
        "Surat-PK-Budi Santoso-REF-2026-00001.xlsx",
        SuratPkService.namaFile("Budi  Santoso", "REF/2026/00001"));
    assertEquals("Surat-PK-A-B-C-D-E-F-G-H-I.xlsx", SuratPkService.namaFile("A\\B:C*D?E\"F<G>H|I.", null));
    assertEquals("Surat-PK.xlsx", SuratPkService.namaFile(null, " "));
    assertTrue(SuratPkService.namaFile("x".repeat(300), "y".repeat(300)).length() < 200);
  }

  private void loan(String status, String cabang, Long pembuat, String... statusAgunan) {
    LoanContract loan = new LoanContract();
    loan.setStatus(status);
    loan.setKodeCabang(cabang);
    loan.setCreatedByUserId(pembuat);
    when(loanRepo.findById(10L)).thenReturn(Optional.of(loan));
    List<LoanAgunanRingkasDto> ringkas = new ArrayList<>();
    for (int i = 0; i < statusAgunan.length; i++) {
      long id = 30L + i;
      ringkas.add(rec(LoanAgunanRingkasDto.class, "id", id));
      when(agunans.get(id)).thenReturn(SuratPkTestData.agunan(id, statusAgunan[i]));
    }
    when(loans.get(10L))
        .thenReturn(
            rec(
                LoanContractResponse.class,
                "id", 10L,
                "noReferensiInternal", "REF/2026/00001",
                "debtorId", 20L,
                "status", status,
                "tenorBulan", 12,
                "agunan", ringkas));
  }

  private static LoanContractListItemResponse item(Long id, Long debtor, String status, String kontrak) {
    return rec(
        LoanContractListItemResponse.class,
        "id", id,
        "noReferensiInternal", "REF/2026/" + id,
        "debtorId", debtor,
        "debtorCif", "CIF001",
        "debtorNama", "Budi Santoso",
        "status", status,
        "nomorKontrak", kontrak,
        "nomorRekeningKredit", "REK-" + id,
        "listCabang", "002");
  }

  private List<Long> cari(String q) {
    return service.cariKredit(user, q, null).stream().map(KreditItem::id).toList();
  }

  private static Field field(Detail d, String kode) {
    return d.bagian().stream()
        .flatMap(b -> b.fields().stream())
        .filter(f -> f.kode().equals(kode))
        .findFirst()
        .orElseThrow();
  }

  private static void tolak(HttpStatus status, Executable aksi) {
    assertEquals(status, assertThrows(ApiException.class, aksi).getStatus());
  }
}
