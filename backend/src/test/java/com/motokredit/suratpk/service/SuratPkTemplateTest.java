package com.motokredit.suratpk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFShape;
import org.apache.poi.xssf.usermodel.XSSFSimpleShape;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Memeriksa template lokal hasil {@code scripts/suratpk/siapkan_template.py}. */
class SuratPkTemplateTest {

  private static final Path TEMPLATE = Path.of("../data/suratpk/template-surat-pk.xlsx");

  private final SuratPkExcelWriter writer = new SuratPkExcelWriter();
  private byte[] template;

  @BeforeEach
  void muat() throws IOException {
    assumeTrue(Files.exists(TEMPLATE), "Template lokal tidak ada");
    template = Files.readAllBytes(TEMPLATE);
  }

  @Test
  void bebasDataContoh() throws IOException {
    try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(template))) {
      wajibKosong(wb.getSheet("Kwitansi"), List.of("L11", "G125", "G127", "H179"));
      for (int b = 7; b <= 42; b++) {
        wajibKosong(wb.getSheet("Kwitansi"), List.of("Z" + b, "AE" + b));
      }
      wajibKosong(wb.getSheet("Kw_kosong"), List.of("G6", "G8", "G11", "H15"));
      wajibKosong(
          wb.getSheet("Persetujuan_SB"), List.of("P17", "P18", "P24", "P25", "P27", "P29", "P30"));
      XSSFDrawing gambar = wb.getSheet("Persetujuan_SB").getDrawingPatriarch();
      for (XSSFShape bentuk : gambar.getShapes()) {
        if (bentuk instanceof XSSFSimpleShape kotak) {
          assertTrue(kotak.getText().isBlank(), kotak.getShapeName());
        }
      }
      for (Sheet sheet : wb) {
        for (Row row : sheet) {
          for (Cell cell : row) {
            if (cell.getCellType() == CellType.FORMULA) {
              assertFalse(cell.getCellFormula().contains("AE6belas"), cell.getAddress().toString());
            }
          }
        }
      }
    }
  }

  @Test
  void nomorSuratDanTabelAngsuranMengikutiInputan() throws IOException {
    SuratPkIsian isian =
        new SuratPkIsian()
            .isi(SuratPkField.TANGGAL, LocalDate.of(2027, 1, 5))
            .isi(SuratPkField.ID_COS, "01270001")
            .isi(SuratPkField.JATUH_TEMPO_HARI, 31)
            .isi(SuratPkField.JATUH_TEMPO_BULAN, "Januari")
            .isi(SuratPkField.JATUH_TEMPO_TAHUN, "2027")
            .isi(SuratPkField.HARGA_OTR, 30_000_000)
            .isi(SuratPkField.UANG_MUKA, 5_000_000)
            .isi(SuratPkField.JANGKA_WAKTU, 36)
            .isi(SuratPkField.UANG_SEWA, 900_000);
    try (XSSFWorkbook wb = tulis(isian)) {
      FormulaEvaluator ev = wb.getCreationHelper().createFormulaEvaluator();
      assertEquals("25.000.000", hitung(wb, ev, "Inputan", "R50").getStringValue());
      assertTrue(hitung(wb, ev, "BAST_BPKB", "A3").getStringValue().endsWith("/2027"));
      assertEquals(LocalDate.of(2027, 1, 31), tanggal(hitung(wb, ev, "Kwitansi", "Y7")));
      assertEquals(LocalDate.of(2027, 2, 28), tanggal(hitung(wb, ev, "Kwitansi", "Y8")));
      assertEquals(LocalDate.of(2027, 3, 31), tanggal(hitung(wb, ev, "Kwitansi", "Y9")));
      assertEquals(LocalDate.of(2029, 12, 31), tanggal(hitung(wb, ev, "Kwitansi", "Y42")));
      assertEquals("nol rupiah", hitung(wb, ev, "Kwitansi", "G9").getStringValue());

      sel(wb.getSheet("Kwitansi"), "L11").setCellValue(36);
      ev.clearAllCachedResultValues();
      assertEquals(900_000d, hitung(wb, ev, "Kwitansi", "H14").getNumberValue());
      assertEquals(CellType.NUMERIC, hitung(wb, ev, "Kwitansi", "H15").getCellType());
    }
  }

  @Test
  void tabelAngsuranKosongTanpaData() throws IOException {
    try (XSSFWorkbook wb =
        tulis(new SuratPkIsian().isi(SuratPkField.TANGGAL, LocalDate.of(2027, 1, 5)))) {
      FormulaEvaluator ev = wb.getCreationHelper().createFormulaEvaluator();
      assertEquals("", hitung(wb, ev, "Kwitansi", "Y7").getStringValue());
      assertEquals("", hitung(wb, ev, "Kwitansi", "Y8").getStringValue());
      assertEquals(0d, hitung(wb, ev, "Kwitansi", "AB7").getNumberValue());
      assertEquals(0d, hitung(wb, ev, "Kwitansi", "AD8").getNumberValue());
    }
  }

  private XSSFWorkbook tulis(SuratPkIsian isian) throws IOException {
    return new XSSFWorkbook(new ByteArrayInputStream(writer.tulis(template, isian)));
  }

  private static void wajibKosong(Sheet sheet, List<String> alamat) {
    for (String a : alamat) {
      Cell cell = sel(sheet, a);
      assertTrue(
          cell == null || cell.getCellType() == CellType.BLANK, sheet.getSheetName() + "!" + a);
    }
  }

  private static CellValue hitung(XSSFWorkbook wb, FormulaEvaluator ev, String sheet, String a) {
    return ev.evaluate(sel(wb.getSheet(sheet), a));
  }

  private static LocalDate tanggal(CellValue v) {
    assertEquals(CellType.NUMERIC, v.getCellType(), v.formatAsString());
    return DateUtil.getLocalDateTime(v.getNumberValue()).toLocalDate();
  }

  private static Cell sel(Sheet sheet, String alamat) {
    CellReference ref = new CellReference(alamat);
    Row row = sheet.getRow(ref.getRow());
    return row == null ? null : row.getCell(ref.getCol());
  }
}
