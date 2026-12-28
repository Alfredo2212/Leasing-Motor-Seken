package com.motokredit.scoring.service;

import static com.motokredit.scoring.service.ScoringTestData.budiman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.scoring.domain.ScoringKredit;
import com.motokredit.scoring.domain.ScoringStatus;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringParameterDefaults;
import com.motokredit.scoring.repo.ScoringKreditRepository;
import com.motokredit.scoring.service.ScoringPdfService.ScoringPdf;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class ScoringPdfServiceTest {

  private static final Clock CLOCK_2026 =
      Clock.fixed(Instant.parse("2026-12-28T06:00:00Z"), ScoringService.ZONE_WIB);

  private final Map<Long, ScoringKredit> rows = new HashMap<>();

  private CompanyBrandingRepository brandingRepository;
  private MenuAccessService menuAccessService;
  private ScoringPdfService service;
  private CompanyBranding branding;
  private UserAccount actor;

  @BeforeEach
  void setUp() {
    ScoringKreditRepository repository = mock(ScoringKreditRepository.class);
    when(repository.findById(anyLong()))
        .thenAnswer(inv -> Optional.ofNullable(rows.get((Long) inv.getArgument(0))));
    brandingRepository = mock(CompanyBrandingRepository.class);
    branding = new CompanyBranding();
    branding.setNamaPdf("BPR Sejahtera Contoh");
    branding.setAlamat("Jl. Merdeka No. 1");
    branding.setKopSuratAktif(true);
    when(brandingRepository.findById(CompanyBranding.SINGLETON_ID))
        .thenReturn(Optional.of(branding));
    menuAccessService = mock(MenuAccessService.class);

    actor = new UserAccount();
    ReflectionTestUtils.setField(actor, "id", 5L);

    service =
        new ScoringPdfService(
            repository,
            brandingRepository,
            mock(CompanyBrandingStorageService.class),
            menuAccessService,
            CLOCK_2026);
  }

  @Test
  void laporanNilaiAgunanSampelBudiman() {
    simpan(1L, budiman(true), ScoringStatus.FINAL);

    ScoringPdf pdf = service.pdf(actor, 1L, "nilai-agunan");

    assertEquals("Scoring-0001-SCR-2026-nilai-agunan.pdf", pdf.filename());
    String teks = teksPdf(pdf.isi());
    assertHeader(teks, "LAPORAN NILAI AGUNAN");
    assertMemuat(
        teks,
        "DATA AGUNAN",
        "BPKB",
        "Sepeda motor",
        "Honda",
        "2020",
        "Pendekatan harga pasar",
        "Hasil Taksasi Rp 21.210.000",
        "Nilai Likuidasi Rp 14.847.000 (70%)",
        "PENILAIAN AGUNAN DENGAN PENDEKATAN HARGA PASAR",
        "Dealer A Rp 20.000.000",
        "Internet Rp 22.000.000",
        "Harga rata-rata Rp 21.000.000",
        "Jumlah Faktor Pengurang Rp 2.100.000",
        "Jumlah Faktor Penambah Rp 2.310.000",
        "Nilai Agunan Rp 21.210.000");
  }

  @Test
  void laporanKonsumsiSampelBudimanDenganUsulanOverride() {
    simpan(1L, budiman(true), ScoringStatus.FINAL);

    ScoringPdf pdf = service.pdf(actor, 1L, "konsumsi");

    assertEquals("Scoring-0001-SCR-2026-konsumsi.pdf", pdf.filename());
    String teks = teksPdf(pdf.isi());
    assertHeader(teks, "LAPORAN ANALISIS KREDIT KONSUMSI");
    assertMemuat(
        teks,
        "ANALISIS PLAFON KREDIT KONSUMSI",
        "Gaji Rp 15.000.000",
        "Total Penghasilan Rp 15.000.000",
        "Biaya hidup Rp 10.000.000",
        "Total Pengeluaran Rp 10.000.000",
        "Saldo dana (A - B) Rp 5.000.000",
        "Dana tersedia (30% x C) Rp 1.500.000",
        "Jangka waktu 24 bulan",
        "Suku bunga flat per bulan 2,8%",
        "Plafon kredit tertinggi Rp 21.531.100",
        "Rencana Usulan Pemberian Kredit",
        "Permohonan Kredit Rp 13.000.000",
        "Nilai Agunan Rp 14.847.000",
        "Usulan Plafon Kredit Rp 21.531.100",
        "Diisi manual oleh analis");
    assertFalse(teks.contains(ScoringValidator.MSG_USULAN_MELEBIHI));
  }

  @Test
  void laporanKonsumsiUsulanDefaultTanpaCatatanOverride() {
    simpan(1L, budiman(false), ScoringStatus.FINAL);

    String teks = teksPdf(service.pdf(actor, 1L, "konsumsi").isi());

    assertMemuat(teks, "Usulan Plafon Kredit Rp 13.000.000");
    assertFalse(teks.contains("Diisi manual oleh analis"));
  }

  @Test
  void laporanRekapSampelBudimanOverrideCollateral() {
    simpan(1L, budiman(true), ScoringStatus.FINAL);

    ScoringPdf pdf = service.pdf(actor, 1L, "rekap-5c");

    assertEquals("Scoring-0001-SCR-2026-rekap-5c.pdf", pdf.filename());
    String teks = teksPdf(pdf.isi());
    assertHeader(teks, "LAPORAN REKAP PENILAIAN 5C");
    assertMemuat(
        teks,
        "DATA PEMOHON",
        "Pekerjaan Non Pengusaha",
        "Jenis Pemohon Perorangan",
        "Jenis Kredit Konsumsi",
        "Skema Kredit Non KTA",
        "Nominal Permohonan Rp 13.000.000",
        "Jenis Agunan BPKB",
        "Kepemilikan Agunan Milik Pemohon",
        "HASIL PENILAIAN",
        "1 Character 30% 3,60 1,08",
        "2 Capacity 30% 3,00 0,90",
        "3 Capital 0% 0,00 0,00",
        "4 Condition 20% 1,00 0,20",
        "5 Collateral 20% 1,20 0,24",
        "Total 100% 2,42",
        "Hasil Penilaian Kurang layak",
        "Kesimpulan Akhir Tidak layak",
        ScoringCalculator.KALIMAT_OVERRIDE_COLLATERAL);
  }

  @Test
  void laporanRekapUsulanDefaultTanpaKalimatOverride() {
    simpan(1L, budiman(false), ScoringStatus.FINAL);

    String teks = teksPdf(service.pdf(actor, 1L, "rekap-5c").isi());

    assertMemuat(
        teks,
        "5 Collateral 20% 3,90 0,78",
        "Total 100% 2,96",
        "Hasil Penilaian Kurang layak",
        "Kesimpulan Akhir Kurang layak");
    assertFalse(teks.contains(ScoringCalculator.KALIMAT_OVERRIDE_COLLATERAL));
  }

  @Test
  void kopNonaktifTetapMencetakNamaPerusahaanTanpaAlamat() {
    branding.setKopSuratAktif(false);
    simpan(1L, budiman(true), ScoringStatus.FINAL);

    String teks = teksPdf(service.pdf(actor, 1L, "rekap-5c").isi());

    assertTrue(teks.contains("BPR Sejahtera Contoh"));
    assertFalse(teks.contains("Jl. Merdeka No. 1"));
  }

  @Test
  void draftDitolakSebelumDicetak() {
    simpan(1L, budiman(true), ScoringStatus.DRAFT);

    for (String jenis : new String[] {"nilai-agunan", "konsumsi", "rekap-5c"}) {
      ApiException ex = assertThrows(ApiException.class, () -> service.pdf(actor, 1L, jenis));
      assertEquals(HttpStatus.CONFLICT, ex.getStatus());
      assertEquals("Scoring harus final sebelum dicetak", ex.getMessage());
    }
    verifyNoInteractions(brandingRepository);
  }

  @Test
  void jenisTidakDikenalDanIdTidakAdaDitolak() {
    simpan(1L, budiman(true), ScoringStatus.FINAL);

    ApiException jenis =
        assertThrows(ApiException.class, () -> service.pdf(actor, 1L, "capacity"));
    assertEquals(HttpStatus.BAD_REQUEST, jenis.getStatus());
    assertEquals(ScoringPdfService.MSG_JENIS_TIDAK_DIKENAL, jenis.getMessage());

    ApiException hilang =
        assertThrows(ApiException.class, () -> service.pdf(actor, 9L, "konsumsi"));
    assertEquals(HttpStatus.NOT_FOUND, hilang.getStatus());
    assertEquals(ScoringService.MSG_TIDAK_DITEMUKAN, hilang.getMessage());
  }

  @Test
  void cetakMemerlukanMenuScoring() {
    simpan(1L, budiman(true), ScoringStatus.FINAL);
    doThrow(new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses menu Scoring"))
        .when(menuAccessService)
        .requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);

    ApiException ex = assertThrows(ApiException.class, () -> service.pdf(actor, 1L, "rekap-5c"));
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    verifyNoInteractions(brandingRepository);
  }

  // ---------------------------------------------------------------- util

  private void simpan(long id, ScoringInput input, String status) {
    ScoringParameterData param = ScoringParameterDefaults.create();
    ScoringKredit row = new ScoringKredit("0001/SCR/2026", 2026, 1, param, "002", 5L);
    ReflectionTestUtils.setField(row, "id", id);
    row.setInput(input);
    row.setHasil(new ScoringCalculator().hitung(input, param));
    row.setNamaPemohon(input.dataPemohon().namaPemohon());
    row.setStatus(status);
    rows.put(id, row);
  }

  private static void assertHeader(String teks, String judul) {
    assertMemuat(
        teks,
        "BPR Sejahtera Contoh",
        "Jl. Merdeka No. 1",
        judul,
        "Nomor Scoring 0001/SCR/2026",
        "Nama Pemohon Budiman",
        "Status FINAL",
        "Tanggal Cetak 28 Desember 2026");
  }

  /** Spasi diabaikan: ekstraktor tidak selalu memberi spasi antar sel tabel. */
  private static void assertMemuat(String teks, String... potongan) {
    String padat = tanpaSpasi(teks);
    for (String p : potongan) {
      assertTrue(padat.contains(tanpaSpasi(p)), () -> "PDF tidak memuat \"" + p + "\":\n" + teks);
    }
  }

  private static String tanpaSpasi(String s) {
    return s.replaceAll("\\s+", "");
  }

  /** Teks semua halaman, spasi/baris baru dipadatkan jadi satu spasi. */
  private static String teksPdf(byte[] isi) {
    assertTrue(isi.length > 0);
    assertEquals("%PDF-", new String(isi, 0, 5, StandardCharsets.US_ASCII));
    try {
      PdfReader reader = new PdfReader(isi);
      try {
        assertTrue(reader.getNumberOfPages() > 0);
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= reader.getNumberOfPages(); i++) {
          sb.append(extractor.getTextFromPage(i)).append(' ');
        }
        return sb.toString().replaceAll("\\s+", " ").trim();
      } finally {
        reader.close();
      }
    } catch (java.io.IOException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
