package com.motokredit.suratpk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkAturanRumus;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.SheetVisibility;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class SuratPkExcelWriterTest {

  private static final LocalDate TANGGAL = LocalDate.of(2026, 5, 25);
  private static final String FORMAT_TANGGAL = "[$-421]dd mmmm yyyy;@";
  /** Template kerja lokal, tidak ikut git. */
  private static final Path TEMPLATE_KERJA = Path.of("../data/suratpk/template-surat-pk.xlsx");

  private final SuratPkExcelWriter writer = new SuratPkExcelWriter();

  @Test
  void menulisSetiapTipe() throws IOException {
    SuratPkIsian isian =
        isian()
            .isi(SuratPkField.NAMA, "Budi Santoso")
            .isi(SuratPkField.HARGA_OTR, new BigDecimal("10500000.00"))
            .isi(SuratPkField.UANG_MUKA, BigDecimal.ZERO)
            .isi(SuratPkField.JANGKA_WAKTU, 12)
            .isi(SuratPkField.JATUH_TEMPO_TAHUN, "2026")
            .isi(SuratPkField.BPKB_TANGGAL, LocalDate.of(2025, 10, 9));

    try (Workbook wb = buka(writer.tulis(template(), isian))) {
      Sheet s = wb.getSheet("Inputan");
      assertEquals("Budi Santoso", sel(s, "J11").getStringCellValue());
      assertEquals(CellType.NUMERIC, sel(s, "K45").getCellType());
      assertEquals(10_500_000d, sel(s, "K45").getNumericCellValue());
      assertEquals(CellType.NUMERIC, sel(s, "K46").getCellType());
      assertEquals(0d, sel(s, "K46").getNumericCellValue());
      assertEquals(12d, sel(s, "J51").getNumericCellValue());
      assertEquals("2026", sel(s, "AJ8").getStringCellValue());
      assertEquals(
          LocalDate.of(2025, 10, 9), sel(s, "J35").getLocalDateTimeCellValue().toLocalDate());
      assertEquals(CellType.NUMERIC, sel(s, "J8").getCellType());
      assertEquals(TANGGAL, sel(s, "J8").getLocalDateTimeCellValue().toLocalDate());
    }
  }

  @Test
  void nikDanNolDiDepanTetapUtuh() throws IOException {
    SuratPkIsian isian =
        isian()
            .isi(SuratPkField.NIK, "3171012345678909")
            .isi(SuratPkField.ID_COS, "05260032")
            .isi(SuratPkField.TELEPON, "081234567890")
            .isi(SuratPkField.NAMA, "=1+1");

    try (Workbook wb = buka(writer.tulis(template(), isian))) {
      Sheet s = wb.getSheet("Inputan");
      assertEquals("3171012345678909", sel(s, "J12").getStringCellValue());
      assertEquals("05260032", sel(s, "J10").getStringCellValue());
      assertEquals("081234567890", sel(s, "J14").getStringCellValue());
      assertEquals(CellType.STRING, sel(s, "J11").getCellType());
      assertEquals("=1+1", sel(s, "J11").getStringCellValue());
    }
  }

  @Test
  void fieldKosongMenimpaIsiLamaTemplate() throws IOException {
    try (Workbook wb = buka(writer.tulis(template(), isian()))) {
      Sheet s = wb.getSheet("Inputan");
      assertEquals("-", sel(s, "J11").getStringCellValue());
      assertEquals("-", sel(s, "J37").getStringCellValue());
      assertEquals(CellType.BLANK, sel(s, "K48").getCellType());
      assertEquals(CellType.BLANK, sel(s, "AD8").getCellType());
    }
  }

  @Test
  void rumusStyleDanStrukturDipertahankan() throws IOException {
    byte[] template = template();
    try (Workbook sebelum = buka(template);
        Workbook sesudah = buka(writer.tulis(template, isian()))) {
      Map<String, String> rumus = semuaRumus(sebelum);
      rumus.remove("Inputan!J8");
      assertEquals(rumus, semuaRumus(sesudah));

      Sheet s = sesudah.getSheet("Inputan");
      assertEquals(FORMAT_TANGGAL, sel(s, "J8").getCellStyle().getDataFormatString());
      assertEquals("#,##0", sel(s, "K48").getCellStyle().getDataFormatString());
      assertEquals(1, s.getNumMergedRegions());
      assertEquals(3, sesudah.getNumberOfSheets());
      assertEquals(SheetVisibility.HIDDEN, sesudah.getSheetVisibility(2));
      assertTrue(sesudah.getForceFormulaRecalculation());
    }
  }

  @Test
  void alamatSekarangMenimpaRumusHanyaJikaDiisi() throws IOException {
    try (Workbook wb = buka(writer.tulis(template(), isian()))) {
      assertEquals("J16", sel(wb.getSheet("Inputan"), "J18").getCellFormula());
    }
    SuratPkIsian diisi = isian().isi(SuratPkField.ALAMAT_SEKARANG, "Jl. Baru");
    try (Workbook wb = buka(writer.tulis(template(), diisi))) {
      assertEquals("Jl. Baru", sel(wb.getSheet("Inputan"), "J18").getStringCellValue());
    }
    SuratPkIsian dikosongkan = isian().kosongkan(SuratPkField.ALAMAT_SEKARANG);
    try (Workbook wb = buka(writer.tulis(template(), dikosongkan))) {
      assertEquals("-", sel(wb.getSheet("Inputan"), "J18").getStringCellValue());
    }
  }

  @Test
  void menolakMenimpaRumusLain() throws IOException {
    byte[] template = template(s -> sel(s, "K47").setCellFormula("K45-K46"));
    ApiException ex = assertThrows(ApiException.class, () -> writer.tulis(template, isian()));
    assertTrue(ex.getMessage().contains("Inputan!K47"), ex.getMessage());
  }

  @Test
  void menolakTemplateTidakValidDanTanggalKosong() throws IOException {
    assertEquals(
        SuratPkExcelWriter.MSG_TEMPLATE_RUSAK,
        assertThrows(ApiException.class, () -> writer.tulis(new byte[] {1, 2, 3}, isian()))
            .getMessage());
    assertThrows(ApiException.class, () -> writer.tulis(new byte[0], isian()));

    byte[] tanpaInputan;
    try (Workbook wb = new XSSFWorkbook()) {
      wb.createSheet("Lain");
      tanpaInputan = simpan(wb);
    }
    assertEquals(
        SuratPkExcelWriter.MSG_SHEET_HILANG,
        assertThrows(ApiException.class, () -> writer.tulis(tanpaInputan, isian()))
            .getMessage());
    byte[] template = template();
    assertThrows(ApiException.class, () -> writer.tulis(template, new SuratPkIsian()));
  }

  @Test
  void templateKerjaCocokDenganKatalog() throws IOException {
    assumeTrue(Files.exists(TEMPLATE_KERJA), "Template kerja lokal tidak ada");
    byte[] template = Files.readAllBytes(TEMPLATE_KERJA);
    try (XSSFWorkbook sebelum = buka(template);
        XSSFWorkbook sesudah = buka(writer.tulis(template, isian()))) {
      assertTrue(sebelum.getExternalLinksTable().isEmpty());
      for (SuratPkField field : SuratPkField.values()) {
        Cell cell = sel(sebelum.getSheet("Inputan"), field.sel());
        CellType harapan =
            field.aturanRumus() == SuratPkAturanRumus.TOLAK ? CellType.BLANK : CellType.FORMULA;
        assertEquals(harapan, cell.getCellType(), field.sel());
      }
      Map<String, String> rumus = semuaRumus(sebelum);
      rumus.remove("Inputan!J8");
      assertFalse(rumus.values().stream().anyMatch(f -> f.contains("[1]")));
      assertEquals(rumus, semuaRumus(sesudah));
      assertEquals(10, sesudah.getNumberOfSheets());
    }
  }

  private static SuratPkIsian isian() {
    return new SuratPkIsian().isi(SuratPkField.TANGGAL, TANGGAL);
  }

  private static byte[] template() throws IOException {
    return template(s -> {});
  }

  private static byte[] template(Consumer<Sheet> ubah) throws IOException {
    try (Workbook wb = new XSSFWorkbook()) {
      Sheet s = wb.createSheet("Inputan");
      CellStyle tanggal = wb.createCellStyle();
      tanggal.setDataFormat(wb.createDataFormat().getFormat(FORMAT_TANGGAL));
      CellStyle angka = wb.createCellStyle();
      angka.setDataFormat(wb.createDataFormat().getFormat("#,##0"));

      sel(s, "J8").setCellFormula("TODAY()");
      sel(s, "J8").setCellStyle(tanggal);
      sel(s, "R8").setCellFormula("TEXT(J8,\"dd\")");
      sel(s, "J11").setCellValue("Nama Lama");
      s.addMergedRegion(CellRangeAddress.valueOf("J11:Q11"));
      sel(s, "J18").setCellFormula("J16");
      sel(s, "K47").setCellValue(100);
      sel(s, "K48").setCellValue(200);
      sel(s, "K48").setCellStyle(angka);
      sel(s, "K50").setCellFormula("K45-K46+K49+K48");
      ubah.accept(s);

      sel(wb.createSheet("Penjamin"), "R70").setCellFormula("Inputan!AD11");
      wb.createSheet("Logo");
      wb.setSheetVisibility(2, SheetVisibility.HIDDEN);
      return simpan(wb);
    }
  }

  private static Cell sel(Sheet sheet, String alamat) {
    CellReference ref = new CellReference(alamat);
    Row row = sheet.getRow(ref.getRow());
    if (row == null) {
      row = sheet.createRow(ref.getRow());
    }
    Cell cell = row.getCell(ref.getCol());
    return cell == null ? row.createCell(ref.getCol()) : cell;
  }

  private static Map<String, String> semuaRumus(Workbook wb) {
    Map<String, String> hasil = new HashMap<>();
    for (Sheet sheet : wb) {
      for (Row row : sheet) {
        for (Cell cell : row) {
          if (cell.getCellType() == CellType.FORMULA) {
            hasil.put(
                sheet.getSheetName() + "!" + cell.getAddress().formatAsString(),
                cell.getCellFormula());
          }
        }
      }
    }
    return hasil;
  }

  private static byte[] simpan(Workbook wb) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    wb.write(out);
    return out.toByteArray();
  }

  private static XSSFWorkbook buka(byte[] isi) throws IOException {
    return new XSSFWorkbook(new ByteArrayInputStream(isi));
  }
}
