package com.motokredit.suratpk.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkAturanRumus;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Mengisi semua sel katalog di sheet Inputan pada salinan template. Style sel dipertahankan dan
 * rumus dihitung ulang oleh Excel saat file dibuka.
 */
@Component
public class SuratPkExcelWriter {

  /** Pengganti teks atau tanggal kosong, supaya sel yang membacanya tidak tampil 0. */
  public static final String KOSONG = "-";

  static final String MSG_TEMPLATE_RUSAK = "Template Surat PK tidak dapat dibaca.";
  static final String MSG_SHEET_HILANG =
      "Template Surat PK tidak memiliki sheet " + SuratPkField.SHEET + ".";

  static final String SEL_TOTAL = "K50";
  /** Sama dengan {@code totalSewaBeli} di frontend. */
  static final String RUMUS_TOTAL = "K45-K46+K49+K48";
  static final String RUMUS_SALIN_KTP = SuratPkField.ALAMAT_KTP.sel();

  private static final Logger log = LoggerFactory.getLogger(SuratPkExcelWriter.class);

  public byte[] tulis(byte[] template, SuratPkIsian isian) {
    if (!isian.terisi(SuratPkField.TANGGAL)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal Surat PK wajib diisi.");
    }
    try (XSSFWorkbook wb = buka(template);
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet sheet = wb.getSheet(SuratPkField.SHEET);
      if (sheet == null) {
        throw templateSalah(MSG_SHEET_HILANG);
      }
      for (SuratPkField field : SuratPkField.values()) {
        periksaRumus(sheet, field);
      }
      for (SuratPkField field : SuratPkField.values()) {
        tulisField(sheet, field, isian);
      }
      wb.setForceFormulaRecalculation(true);
      wb.write(out);
      return out.toByteArray();
    } catch (IOException ex) {
      log.error("Gagal menulis Excel Surat PK", ex);
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat file Excel.");
    }
  }

  /**
   * Memastikan template dari paket cocok dengan katalog. Rumus J18 dan K50 harus sama dengan yang
   * dihitung di layar.
   */
  public void periksaTemplate(byte[] template) {
    try (XSSFWorkbook wb = buka(template)) {
      Sheet sheet = wb.getSheet(SuratPkField.SHEET);
      if (sheet == null) {
        throw templateSalah(MSG_SHEET_HILANG);
      }
      if (wb.isMacroEnabled()) {
        throw templateSalah("Template Surat PK tidak boleh berisi makro.");
      }
      if (!wb.getExternalLinksTable().isEmpty()) {
        throw templateSalah("Template Surat PK masih memiliki tautan ke file lain.");
      }
      for (SuratPkField field : SuratPkField.values()) {
        periksaRumus(sheet, field);
        periksaGabungan(sheet, field);
      }
      wajibRumus(sheet, SuratPkField.ALAMAT_SEKARANG.sel(), RUMUS_SALIN_KTP);
      wajibRumus(sheet, SEL_TOTAL, RUMUS_TOTAL);
      // Uji tulis supaya template yang gagal ditulis ketahuan saat pemasangan.
      tulis(template, new SuratPkIsian().isi(SuratPkField.TANGGAL, LocalDate.of(2026, 1, 1)));
    } catch (ApiException ex) {
      throw ex;
    } catch (IOException | RuntimeException ex) {
      log.warn("Template Surat PK tidak dapat diperiksa", ex);
      throw templateSalah(MSG_TEMPLATE_RUSAK);
    }
  }

  private static void wajibRumus(Sheet sheet, String sel, String rumus) {
    Cell cell = cari(sheet, sel);
    String isi =
        berisiRumus(cell)
            ? cell.getCellFormula().replace("$", "").replace(" ", "").toUpperCase(Locale.ROOT)
            : "";
    if (!isi.equals(rumus)) {
      throw templateSalah(
          "Sel " + SuratPkField.SHEET + "!" + sel + " harus berisi rumus =" + rumus + ".");
    }
  }

  private static void periksaGabungan(Sheet sheet, SuratPkField field) {
    CellReference ref = new CellReference(field.sel());
    for (CellRangeAddress r : sheet.getMergedRegions()) {
      if (r.isInRange(ref.getRow(), ref.getCol())
          && (r.getFirstRow() != ref.getRow() || r.getFirstColumn() != ref.getCol())) {
        throw templateSalah(
            "Sel "
                + SuratPkField.SHEET
                + "!"
                + field.sel()
                + " ("
                + field.label()
                + ") tertutup sel gabungan "
                + r.formatAsString()
                + ".");
      }
    }
  }

  private static XSSFWorkbook buka(byte[] template) {
    if (template == null || template.length == 0) {
      throw templateSalah(MSG_TEMPLATE_RUSAK);
    }
    try {
      return new XSSFWorkbook(new ByteArrayInputStream(template));
    } catch (IOException | RuntimeException ex) {
      log.warn("Template Surat PK tidak dapat dibaca", ex);
      throw templateSalah(MSG_TEMPLATE_RUSAK);
    }
  }

  private static void periksaRumus(Sheet sheet, SuratPkField field) {
    Cell cell = cari(sheet, field);
    if (berisiRumus(cell) && field.aturanRumus() == SuratPkAturanRumus.TOLAK) {
      throw templateSalah(
          "Sel "
              + SuratPkField.SHEET
              + "!"
              + field.sel()
              + " ("
              + field.label()
              + ") berisi rumus dan tidak boleh ditimpa.");
    }
  }

  private static void tulisField(Sheet sheet, SuratPkField field, SuratPkIsian isian) {
    Cell cell = cari(sheet, field);
    if (berisiRumus(cell)) {
      if (field.aturanRumus() == SuratPkAturanRumus.TIMPA_JIKA_DIISI && !isian.ada(field)) {
        return;
      }
      cell.removeFormula();
    }
    if (cell == null) {
      CellReference ref = new CellReference(field.sel());
      Row row = sheet.getRow(ref.getRow());
      if (row == null) {
        row = sheet.createRow(ref.getRow());
      }
      cell = row.createCell(ref.getCol());
    }
    cell.setBlank();
    boolean terisi = isian.terisi(field);
    switch (field.tipe()) {
      case TEKS -> cell.setCellValue(terisi ? isian.teks(field) : KOSONG);
      case TANGGAL -> {
        if (terisi) {
          cell.setCellValue(isian.tanggal(field));
        } else {
          cell.setCellValue(KOSONG);
        }
      }
      case ANGKA -> {
        if (terisi) {
          cell.setCellValue(isian.angka(field).doubleValue());
        }
      }
    }
  }

  private static Cell cari(Sheet sheet, SuratPkField field) {
    return cari(sheet, field.sel());
  }

  private static Cell cari(Sheet sheet, String sel) {
    CellReference ref = new CellReference(sel);
    Row row = sheet.getRow(ref.getRow());
    return row == null ? null : row.getCell(ref.getCol());
  }

  private static boolean berisiRumus(Cell cell) {
    return cell != null && cell.getCellType() == CellType.FORMULA;
  }

  private static ApiException templateSalah(String pesan) {
    return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, pesan);
  }
}
