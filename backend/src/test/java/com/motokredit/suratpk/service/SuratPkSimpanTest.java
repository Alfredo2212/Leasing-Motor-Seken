package com.motokredit.suratpk.service;

import static com.motokredit.suratpk.service.SuratPkTestData.HARI_INI;
import static com.motokredit.suratpk.service.SuratPkTestData.rec;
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
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.addon.AddonModuleCheck;
import com.motokredit.addon.AddonModules;
import com.motokredit.agunan.service.AgunanService;
import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.repo.WilayahRepository;
import com.motokredit.debitur.service.DebiturService;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.service.LoanContractService;
import com.motokredit.loan.web.dto.LoanAgunanRingkasDto;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkTersimpan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Detail;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Field;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Perubahan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.SimpanRequest;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

/** Simpan, overwrite, revert, pilihan agunan, dan kasus tepi data tersimpan. */
class SuratPkSimpanTest {

  private final UserMenuRepository menus = mock(UserMenuRepository.class);
  private final LaporanScopeService scope = mock(LaporanScopeService.class);
  private final LoanContractService loans = mock(LoanContractService.class);
  private final LoanContractRepository loanRepo = mock(LoanContractRepository.class);
  private final UserAccountRepository users = mock(UserAccountRepository.class);
  private final DebiturService debiturs = mock(DebiturService.class);
  private final AgunanService agunans = mock(AgunanService.class);
  private final SystemDateService tanggal = mock(SystemDateService.class);
  private final SuratPkPaket paket = mock(SuratPkPaket.class);
  private final MemoriSuratPkRepository repo = new MemoriSuratPkRepository();

  private UserAccount user;
  private SuratPkService service;

  @BeforeEach
  void setUp() throws IOException {
    user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", 5L);
    user.setHomeBranch("002");
    user.setFullName("Rina Admin");
    when(menus.existsByUserIdAndMenuCode(5L, MenuCodes.PENGAJUAN_SURAT_PK)).thenReturn(true);
    when(scope.resolveScope(user)).thenReturn(List.of("002", "003"));
    when(users.findById(5L)).thenReturn(Optional.of(user));
    when(tanggal.current()).thenReturn(HARI_INI);
    when(paket.mappingDefault()).thenReturn(SuratPkMapping.bawaan());
    try (XSSFWorkbook wb = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      wb.createSheet("Inputan").createRow(17).createCell(9).setCellFormula("J16");
      wb.write(out);
      when(paket.template()).thenReturn(out.toByteArray());
    }
    nasabah(20L, "Budi Santoso", "0812");
    kredit("002", 20L, 30L);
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
        mock(WilayahRepository.class),
        agunans,
        tanggal,
        new SuratPkMapper(),
        paket,
        new SuratPkExcelWriter(),
        repo);
  }

  // ------------------------------------------------------------ 3.1

  @Test
  void nilaiTersimpanBertahanDanMasukUnduhan() throws IOException {
    Detail awal = service.detail(user, 10L);
    assertEquals(0, awal.versi());
    assertTrue(awal.bolehSimpan());
    assertNull(awal.disimpanPada());

    Detail d =
        simpan(
            awal,
            ubah("NAMA", "  Budi S.  "),
            ubah("TELEPON", ""),
            ubah("PASANGAN_NIK", "0103010603640001"),
            ubah("POKOK", "7109800.50"),
            ubah("FAKTUR_TANGGAL", "2026-05-01"));
    assertEquals(1, d.versi());
    assertEquals("Rina Admin", d.disimpanOleh());
    assertNotNull(d.disimpanPada());

    Detail ulang = service.detail(user, 10L);
    Field nama = field(ulang, "NAMA");
    assertEquals("Budi S.", nama.nilai());
    assertEquals("Budi Santoso", nama.nilaiAsli());
    assertTrue(nama.diubah());
    assertTrue(field(ulang, "TELEPON").diubah());
    assertNull(field(ulang, "TELEPON").nilai());
    assertTrue(field(ulang, "POKOK").manual());

    SuratPkTersimpan t = repo.isi.get(10L);
    assertEquals(20L, t.nasabahId());
    assertEquals(30L, t.agunanId());
    assertEquals("Budi Santoso", t.nilai().get(0).nilaiAsli());

    excel(
        s -> {
          assertEquals("Budi S.", sel(s, "J11").getStringCellValue());
          assertEquals("-", sel(s, "J14").getStringCellValue());
          assertEquals("0103010603640001", sel(s, "AD12").getStringCellValue());
          assertEquals(7109800.5, sel(s, "K47").getNumericCellValue());
          assertEquals(
              LocalDate.of(2026, 5, 1),
              sel(s, "J37").getLocalDateTimeCellValue().toLocalDate());
          return null;
        });
  }

  @Test
  void revertMemakaiNilaiTerkiniDanMasterTidakDiubah() {
    Detail d = simpan(service.detail(user, 10L), ubah("NAMA", "X"), ubah("ADM", "Rina"));
    nasabah(20L, "Budi Baru", "0812");
    assertEquals("X", field(service.detail(user, 10L), "NAMA").nilai());

    d = simpan(d, revert("NAMA"), ubah("ADM", " "));
    assertEquals("Budi Baru", field(d, "NAMA").nilai());
    assertFalse(field(d, "NAMA").diubah());
    assertTrue(repo.isi.get(10L).nilai().isEmpty());

    for (Object o : new Object[] {loans, debiturs, agunans, loanRepo}) {
      Mockito.mockingDetails(o)
          .getInvocations()
          .forEach(i -> assertTrue(List.of("get", "findById").contains(i.getMethod().getName())));
    }
  }

  @Test
  void inputTidakValidDitolak() {
    Detail d = service.detail(user, 10L);
    for (Perubahan p :
        List.of(
            ubah("POKOK", "-"),
            ubah("POKOK", "-5"),
            ubah("POKOK", "abc"),
            ubah("JATUH_TEMPO_HARI", "32"),
            ubah("JATUH_TEMPO_HARI", "0"),
            ubah("TAHUN", "2020.5"),
            ubah("BPKB_TANGGAL", "31/12/2026"),
            ubah("TANGGAL", ""),
            ubah("NAMA", "a\0b"),
            ubah("TIDAK_ADA", "x"),
            ubah(null, "x"))) {
      tolak(HttpStatus.BAD_REQUEST, () -> simpan(d, p));
    }
    tolak(HttpStatus.BAD_REQUEST, () -> service.simpan(user, 10L, null));
    tolak(
        HttpStatus.BAD_REQUEST,
        () -> service.simpan(user, 10L, new SimpanRequest(null, 20L, 30L, List.of())));
    assertTrue(repo.isi.isEmpty());
  }

  @Test
  void cabangLainHanyaMelihatDanMengunduh() {
    kredit("003", 20L, 30L);
    Detail d = service.detail(user, 10L);
    assertFalse(d.bolehSimpan());
    assertNotNull(service.unduh(user, 10L));
    tolak(HttpStatus.FORBIDDEN, () -> simpan(d, ubah("NAMA", "X")));
    assertTrue(repo.isi.isEmpty());

    tolak(
        HttpStatus.FORBIDDEN,
        () ->
            service(AddonModuleCheck.NONE)
                .simpan(user, 10L, new SimpanRequest(0L, 20L, 30L, List.of())));

    user.setSa(true);
    assertTrue(service.detail(user, 10L).bolehSimpan());
    assertEquals(1, simpan(d, ubah("NAMA", "X")).versi());
  }

  @Test
  void hariTanggalDanAlamatMengikutiFieldSumbernya() throws IOException {
    Detail d =
        simpan(
            service.detail(user, 10L), ubah("TANGGAL", "2026-08-17"), ubah("ALAMAT_KTP", "JL. Baru"));
    String senin = SuratPkFormatter.hariTanggal(LocalDate.of(2026, 8, 17));
    assertEquals(senin, field(d, "HARI_TANGGAL").nilai());
    assertTrue(field(d, "HARI_TANGGAL").ikutTanggal());
    assertEquals(senin, service.hariTanggal(user, "2026-08-17").teks());
    assertEquals("JL. Baru", field(d, "ALAMAT_SEKARANG").nilai());
    assertTrue(field(d, "ALAMAT_SEKARANG").rumus());
    assertEquals(senin, excel(s -> sel(s, "J9").getStringCellValue()));

    d = simpan(d, ubah("ALAMAT_SEKARANG", "JL. Lain"), ubah("HARI_TANGGAL", "Bebas"));
    assertFalse(field(d, "ALAMAT_SEKARANG").rumus());
    assertTrue(field(d, "ALAMAT_SEKARANG").asliRumus());
    assertEquals("JL. Baru", field(d, "ALAMAT_SEKARANG").nilaiAsli());
    assertEquals("JL. Lain", excel(s -> sel(s, "J18").getStringCellValue()));
    assertEquals("Bebas", field(d, "HARI_TANGGAL").nilai());

    d = simpan(d, revert("ALAMAT_SEKARANG"), revert("TANGGAL"), revert("HARI_TANGGAL"));
    assertEquals(CellType.FORMULA, excel(s -> sel(s, "J18").getCellType()));
    assertEquals(SuratPkFormatter.hariTanggal(HARI_INI), field(d, "HARI_TANGGAL").nilai());
  }

  // ------------------------------------------------------------ 3.2

  @Test
  void banyakAgunanMenungguPilihan() throws IOException {
    kredit("002", 20L, 30L, 31L);
    Detail d = service.detail(user, 10L);
    assertNull(d.agunanId());
    assertEquals(2, d.agunan().size());
    assertEquals("Yamaha Lexi", d.agunan().get(1).merkTipe());
    assertEquals("BP 31", d.agunan().get(1).nomorPolisi());
    assertEquals("B-31", d.agunan().get(1).nomorBpkb());
    assertTrue(field(d, "WARNA").terkunci());
    assertFalse(field(d, "POKOK").terkunci());
    tolak(HttpStatus.BAD_REQUEST, () -> simpan(d, ubah("WARNA", "Merah")));
    tolak(HttpStatus.CONFLICT, () -> service.detail(user, 10L, 99L));
    assertEquals("-", excel(s -> sel(s, "J34").getStringCellValue()));

    assertNull(simpan(d, ubah("ADM", "Rina")).agunanId());

    Detail pilih = service.detail(user, 10L, 31L);
    assertEquals("B-31", field(pilih, "BPKB_NOMOR").nilai());
    assertNull(service.detail(user, 10L).agunanId());
    simpan(pilih);
    assertEquals(31L, service.detail(user, 10L).agunanId());
    assertEquals("B-31", excel(s -> sel(s, "J34").getStringCellValue()));
  }

  @Test
  void nilaiKendaraanMenempelKeAgunan() {
    kredit("002", 20L, 30L, 31L);
    simpan(service.detail(user, 10L, 30L), ubah("ISI_SILINDER", "125 CC"), ubah("POKOK", "100"));

    Detail lain = service.detail(user, 10L, 31L);
    assertNull(field(lain, "ISI_SILINDER").nilai());
    assertEquals("100", field(lain, "POKOK").nilai());
    simpan(lain, ubah("ISI_SILINDER", "155 CC"));

    assertEquals("155 CC", field(service.detail(user, 10L), "ISI_SILINDER").nilai());
    assertEquals("125 CC", field(service.detail(user, 10L, 30L), "ISI_SILINDER").nilai());
  }

  @Test
  void pilihanOtomatisBertahanSaatAgunanBertambah() {
    simpan(service.detail(user, 10L));
    kredit("002", 20L, 29L, 30L);
    Detail d = service.detail(user, 10L);
    assertEquals(30L, d.agunanId());
    assertTrue(d.pemberitahuan().isEmpty());
  }

  @Test
  void agunanDipindahMengosongkanPilihan() {
    kredit("002", 20L, 30L, 31L, 32L);
    Detail lama = simpan(service.detail(user, 10L, 30L), ubah("WARNA", "Merah"));

    kredit("002", 20L, 31L, 32L);
    Detail d = service.detail(user, 10L);
    assertNull(d.agunanId());
    assertNull(field(d, "WARNA").nilai());
    assertEquals(List.of(SuratPkService.MSG_AGUNAN_PINDAH), d.pemberitahuan());
    tolak(HttpStatus.CONFLICT, () -> simpan(lama, ubah("WARNA", "Biru")));

    kredit("002", 20L, 31L);
    d = service.detail(user, 10L);
    assertEquals(31L, d.agunanId());
    assertEquals("Hitam", field(d, "WARNA").nilai());
    assertEquals(List.of(SuratPkService.MSG_AGUNAN_PINDAH), d.pemberitahuan());
    assertTrue(simpan(d).pemberitahuan().isEmpty());
  }

  @Test
  void isianTanpaAgunanDisimpanTerpisah() {
    kredit("002", 20L);
    Detail awal = simpan(service.detail(user, 10L), ubah("WARNA", "Merah"));
    assertEquals("Merah", field(awal, "WARNA").nilai());

    kredit("002", 20L, 30L);
    tolak(HttpStatus.CONFLICT, () -> simpan(awal, ubah("WARNA", "Biru")));
    Detail d = service.detail(user, 10L);
    assertEquals("Hitam", field(d, "WARNA").nilai());
    assertEquals(List.of(SuratPkService.MSG_TANPA_AGUNAN), d.pemberitahuan());
    assertTrue(simpan(d).pemberitahuan().isEmpty());

    kredit("002", 20L);
    assertEquals("Merah", field(service.detail(user, 10L), "WARNA").nilai());
  }

  // ------------------------------------------------------------ 3.3

  @Test
  void pergantianNasabahMembuangNilaiNasabahLama() throws IOException {
    Detail lama =
        simpan(
            service.detail(user, 10L),
            ubah("NAMA", "Nama Lama"),
            ubah("JUMLAH_TANGGUNGAN", "2"),
            ubah("PASANGAN_NAMA", "Istri Lama"),
            ubah("PENJAMIN_NAMA", "Joko"),
            ubah("WARNA", "Merah"));
    nasabah(21L, "Sari", "0899");
    kredit("002", 21L, 30L);

    excel(
        s -> {
          assertEquals("Sari", sel(s, "J11").getStringCellValue());
          assertEquals("-", sel(s, "AD11").getStringCellValue());
          assertEquals("-", sel(s, "J27").getStringCellValue());
          assertEquals("Joko", sel(s, "J56").getStringCellValue());
          assertEquals("Merah", sel(s, "J39").getStringCellValue());
          return null;
        });
    assertEquals(2, repo.isi.get(10L).nilai().size());
    tolak(HttpStatus.CONFLICT, () -> simpan(lama, ubah("NAMA", "Nama Lama 2")));

    Detail d = service.detail(user, 10L);
    assertEquals(List.of(SuratPkService.MSG_NASABAH_DIGANTI), d.pemberitahuan());
    assertEquals("Rina Admin", d.disimpanOleh());
    assertTrue(simpan(d).pemberitahuan().isEmpty());

    kredit("002", 20L, 30L);
    assertEquals("Budi Santoso", field(service.detail(user, 10L), "NAMA").nilai());
  }

  @Test
  void simpanDariFormNasabahLamaDitolakTanpaPembacaanUlang() {
    Detail awal = service.detail(user, 10L);
    nasabah(21L, "Sari", "0899");
    kredit("002", 21L, 30L);
    tolak(HttpStatus.CONFLICT, () -> simpan(awal, ubah("NAMA", "X")));
    assertTrue(repo.isi.isEmpty());
  }

  @Test
  void penandaNilaiAsliBerubah() {
    Detail d =
        simpan(
            service.detail(user, 10L),
            ubah("TELEPON", "0800"),
            ubah("TANGGAL", "2026-01-01"),
            ubah("HARI_TANGGAL", "Bebas"),
            ubah("ADM", "Rina"));
    assertFalse(field(d, "TELEPON").asliBerubah());

    nasabah(20L, "Budi Santoso", "0877");
    when(tanggal.current()).thenReturn(HARI_INI.plusDays(3));
    d = simpan(service.detail(user, 10L), ubah("NAMA", "X"));
    Field telp = field(d, "TELEPON");
    assertTrue(telp.asliBerubah());
    assertEquals("0812", telp.nilaiAsliLama());
    assertEquals("0877", telp.nilaiAsli());
    assertEquals("0800", telp.nilai());
    for (String kode : List.of("TANGGAL", "HARI_TANGGAL", "ADM", "NAMA")) {
      assertFalse(field(d, kode).asliBerubah(), kode);
    }
    assertFalse(field(simpan(d, ubah("TELEPON", "0801")), "TELEPON").asliBerubah());
  }

  @Test
  void simpanBersamaanDitolak() {
    Detail a = service.detail(user, 10L);
    Detail b = simpan(a, ubah("NAMA", "Pertama"));
    ApiException ex =
        assertThrows(ApiException.class, () -> simpan(a, ubah("NAMA", "Kedua")));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(SuratPkService.MSG_BENTROK, ex.getMessage());

    repo.disalip = true;
    tolak(HttpStatus.CONFLICT, () -> simpan(b, ubah("NAMA", "Ketiga")));
    assertEquals("Pertama", field(service.detail(user, 10L), "NAMA").nilai());
  }

  @Test
  void hapusDraftKreditIkutMenghapusDataSuratPk() throws IOException {
    String sql =
        Files.readString(Path.of("src/main/resources/db/migration/V159__surat_pk.sql"))
            .replaceAll("\\s+", " ");
    assertTrue(sql.contains("REFERENCES loan_contracts (id) ON DELETE CASCADE"));
    assertTrue(sql.contains("REFERENCES surat_pk (loan_contract_id) ON DELETE CASCADE"));
  }

  private void nasabah(long id, String nama, String hp) {
    when(debiturs.get(id))
        .thenReturn(
            rec(
                DebiturResponse.class,
                "id", id,
                "namaLengkap", nama,
                "nomorHandphone", hp,
                "ktpAlamatLengkap", "JL. Mawar",
                "status", "COMPLETE"));
  }

  private void kredit(String cabang, long nasabahId, Long... agunan) {
    LoanContract loan = new LoanContract();
    loan.setStatus("ACTIVE");
    loan.setKodeCabang(cabang);
    loan.setCreatedByUserId(5L);
    when(loanRepo.findById(10L)).thenReturn(Optional.of(loan));
    for (Long id : agunan) {
      when(agunans.get(id))
          .thenReturn(
              rec(
                  AgunanResponse.class,
                  "id", id,
                  "status", "COMPLETE",
                  "merk", "Yamaha",
                  "tipe", "Lexi",
                  "nomorPolisi", "BP " + id,
                  "warna", "Hitam",
                  "bpkbNomor", "B-" + id));
    }
    when(loans.get(10L))
        .thenReturn(
            rec(
                LoanContractResponse.class,
                "id", 10L,
                "noReferensiInternal", "REF/2026/00001",
                "debtorId", nasabahId,
                "status", "ACTIVE",
                "agunan",
                    Arrays.stream(agunan)
                        .map(id -> rec(LoanAgunanRingkasDto.class, "id", id))
                        .toList()));
  }

  private Detail simpan(Detail d, Perubahan... p) {
    return service.simpan(
        user, 10L, new SimpanRequest(d.versi(), d.nasabahId(), d.agunanId(), List.of(p)));
  }

  private static Perubahan ubah(String kode, String nilai) {
    return new Perubahan(kode, nilai, false);
  }

  private static Perubahan revert(String kode) {
    return new Perubahan(kode, null, true);
  }

  private <T> T excel(Function<Sheet, T> baca) throws IOException {
    try (XSSFWorkbook wb =
        new XSSFWorkbook(new ByteArrayInputStream(service.unduh(user, 10L).isi()))) {
      return baca.apply(wb.getSheet("Inputan"));
    }
  }

  private static Cell sel(Sheet s, String ref) {
    CellReference r = new CellReference(ref);
    return s.getRow(r.getRow()).getCell(r.getCol());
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
