package com.motokredit.access.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.motokredit.access.web.dto.UserDetailResponse;
import com.motokredit.branding.service.CompanyBrandingService;
import com.motokredit.branding.web.dto.BrandingResponse;
import com.motokredit.common.web.ApiException;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class UserExportService {

  private static final String DEFAULT_SYSTEM_NAME = "MotoKredit";
  private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
  private static final DateTimeFormatter DT_FMT =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(WIB);
  private static final DateTimeFormatter DATE_FMT =
      DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(WIB);

  private final CompanyBrandingService brandingService;

  public UserExportService(CompanyBrandingService brandingService) {
    this.brandingService = brandingService;
  }

  public byte[] exportXlsx(List<UserDetailResponse> users) {
    try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet sheet = workbook.createSheet("Daftar Pengguna");
      CellStyle headerStyle = workbook.createCellStyle();
      headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
      headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

      String[] headers = {
          "No", "Nama Lengkap", "Username", "NIK", "Email", "No. HP",
          "Role", "Jabatan", "Departemen", "Status", "Terakhir Login",
          "Tgl Mulai Akses", "Tgl Berakhir Akses", "Catatan"
      };
      Row headerRow = sheet.createRow(0);
      for (int i = 0; i < headers.length; i++) {
        Cell cell = headerRow.createCell(i);
        cell.setCellValue(headers[i]);
        cell.setCellStyle(headerStyle);
      }

      int rowIdx = 1;
      for (UserDetailResponse user : users) {
        Row row = sheet.createRow(rowIdx);
        int col = 0;
        row.createCell(col++).setCellValue(rowIdx);
        row.createCell(col++).setCellValue(nullSafe(user.fullName()));
        row.createCell(col++).setCellValue(nullSafe(user.username()));
        row.createCell(col++).setCellValue(nullSafe(user.nik()));
        row.createCell(col++).setCellValue(nullSafe(user.email()));
        row.createCell(col++).setCellValue(nullSafe(user.phone()));
        row.createCell(col++).setCellValue(nullSafe(user.roleLabel()));
        row.createCell(col++).setCellValue(nullSafe(user.jabatan()));
        row.createCell(col++).setCellValue(nullSafe(user.departemen()));
        row.createCell(col++).setCellValue(statusLabel(user.accountStatus()));
        row.createCell(col++).setCellValue(formatInstant(user.lastLoginAt()));
        row.createCell(col++).setCellValue(formatDate(user.accessStartAt()));
        row.createCell(col++).setCellValue(formatDate(user.accessEndAt()));
        row.createCell(col).setCellValue(nullSafe(user.notes()));
        rowIdx++;
      }

      for (int i = 0; i < headers.length; i++) {
        sheet.autoSizeColumn(i);
      }

      workbook.write(out);
      return out.toByteArray();
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat file Excel.");
    }
  }

  public byte[] exportPdf(List<UserDetailResponse> users) {
    try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Document document = new Document(PageSize.A4.rotate(), 24, 24, 24, 24);
      PdfWriter.getInstance(document, out);
      document.open();

      Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
      Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
      Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 8);

      document.add(new Paragraph("Daftar Pengguna — " + resolveSystemName(), titleFont));
      document.add(new Paragraph(" ", bodyFont));

      PdfPTable table = new PdfPTable(8);
      table.setWidthPercentage(100);
      table.setWidths(new float[] {0.5f, 2f, 1.2f, 1.2f, 1.2f, 1f, 1.2f, 1.5f});

      addHeaderCell(table, "No", headerFont);
      addHeaderCell(table, "Nama Lengkap", headerFont);
      addHeaderCell(table, "Username", headerFont);
      addHeaderCell(table, "Role", headerFont);
      addHeaderCell(table, "Email", headerFont);
      addHeaderCell(table, "Status", headerFont);
      addHeaderCell(table, "Terakhir Login", headerFont);
      addHeaderCell(table, "NIK", headerFont);

      int no = 1;
      for (UserDetailResponse user : users) {
        addBodyCell(table, String.valueOf(no++), bodyFont);
        addBodyCell(table, nullSafe(user.fullName()), bodyFont);
        addBodyCell(table, nullSafe(user.username()), bodyFont);
        addBodyCell(table, nullSafe(user.roleLabel()), bodyFont);
        addBodyCell(table, nullSafe(user.email()), bodyFont);
        addBodyCell(table, statusLabel(user.accountStatus()), bodyFont);
        addBodyCell(table, formatInstant(user.lastLoginAt()), bodyFont);
        addBodyCell(table, nullSafe(user.nik()), bodyFont);
      }

      document.add(table);
      document.close();
      return out.toByteArray();
    } catch (DocumentException | IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat file PDF.");
    }
  }

  private static void addHeaderCell(PdfPTable table, String text, Font font) {
    PdfPCell cell = new PdfPCell(new Phrase(text, font));
    cell.setBackgroundColor(new Color(230, 230, 230));
    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
    cell.setPadding(4f);
    table.addCell(cell);
  }

  private static void addBodyCell(PdfPTable table, String text, Font font) {
    PdfPCell cell = new PdfPCell(new Phrase(text, font));
    cell.setPadding(3f);
    table.addCell(cell);
  }

  private static String nullSafe(String value) {
    return value == null ? "—" : value;
  }

  private static String statusLabel(String status) {
    if (status == null) {
      return "—";
    }
    return switch (status) {
      case "ACTIVE" -> "Aktif";
      case "INACTIVE" -> "Nonaktif";
      case "LOCKED" -> "Terkunci";
      default -> status;
    };
  }

  private static String formatInstant(Instant instant) {
    if (instant == null) {
      return "—";
    }
    return DT_FMT.format(instant);
  }

  private static String formatDate(java.time.LocalDate date) {
    if (date == null) {
      return "—";
    }
    return DATE_FMT.format(date.atStartOfDay(WIB));
  }

  private String resolveSystemName() {
    BrandingResponse branding = brandingService.get();
    String nama = branding.namaSistem();
    if (nama == null || nama.isBlank()) {
      return DEFAULT_SYSTEM_NAME;
    }
    return nama.trim();
  }
}
