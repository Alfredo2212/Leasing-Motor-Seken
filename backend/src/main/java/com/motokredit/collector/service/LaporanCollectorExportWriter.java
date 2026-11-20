package com.motokredit.collector.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.motokredit.collector.domain.CollectorFeedback;
import com.motokredit.collector.web.dto.LaporanCollectorListItem;
import com.motokredit.common.web.ApiException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class LaporanCollectorExportWriter {

  private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
  private static final DateTimeFormatter DT =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(WIB);

  public byte[] excelList(
      List<LaporanCollectorListItem> items, String cabangFilter, boolean showCabangColumn) {
    try (Workbook workbook = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet sheet = workbook.createSheet("Laporan Collector");
      int idx = 0;
      Row meta = sheet.createRow(idx++);
      meta.createCell(0).setCellValue("Cabang: " + nullSafe(cabangFilter));
      List<String> headerList = new ArrayList<>();
      if (showCabangColumn) {
        headerList.add("Cabang");
      }
      headerList.addAll(
          List.of(
              "Nama",
              "CIF",
              "Telepon",
              "Kunjungan",
              "SP",
              "Feedback terakhir",
              "Tgl terakhir",
              "Submitter"));
      String[] headers = headerList.toArray(String[]::new);
      Row header = sheet.createRow(idx++);
      for (int i = 0; i < headers.length; i++) {
        header.createCell(i).setCellValue(headers[i]);
      }
      for (LaporanCollectorListItem item : items) {
        Row row = sheet.createRow(idx++);
        int col = 0;
        if (showCabangColumn) {
          row.createCell(col++).setCellValue(nullSafe(item.listCabang()));
        }
        row.createCell(col++).setCellValue(nullSafe(item.nama()));
        row.createCell(col++).setCellValue(nullSafe(item.cif()));
        row.createCell(col++).setCellValue(item.telepon());
        row.createCell(col++).setCellValue(item.kunjungan());
        row.createCell(col++).setCellValue(item.sp());
        row.createCell(col++)
            .setCellValue(jenisLabel(item.lastJenis()) + " — " + nullSafe(item.lastKeterangan()));
        row.createCell(col++).setCellValue(format(item.lastSubmittedAt()));
        row.createCell(col).setCellValue(nullSafe(item.lastSubmitter()));
      }
      for (int i = 0; i < headers.length; i++) {
        sheet.autoSizeColumn(i);
      }
      workbook.write(out);
      return out.toByteArray();
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat file Excel.");
    }
  }

  public byte[] pdfList(List<CollectorFeedback> rows, String cabangFilter) {
    return writeFeedbackTable(
        "Laporan Collector — semua feedback", "Cabang: " + nullSafe(cabangFilter), rows);
  }

  public byte[] pdfDetail(String cif, String nama, List<CollectorFeedback> rows) {
    return writeFeedbackTable("Laporan Collector — " + nama + " (" + cif + ")", null, rows);
  }

  private byte[] writeFeedbackTable(String title, String metaLine, List<CollectorFeedback> rows) {
    try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Document document = new Document(PageSize.A4.rotate(), 24, 24, 24, 24);
      PdfWriter.getInstance(document, out);
      document.open();
      Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13);
      Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
      Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 8);
      document.add(new Paragraph(title, titleFont));
      if (metaLine != null && !metaLine.isBlank()) {
        document.add(new Paragraph(metaLine, bodyFont));
      }
      document.add(new Paragraph(" ", bodyFont));
      PdfPTable table = new PdfPTable(7);
      table.setWidthPercentage(100);
      table.setWidths(new float[] {1.6f, 1f, 1f, 2.4f, 1.4f, 1.4f, 0.7f});
      header(table, "Nama", headerFont);
      header(table, "CIF", headerFont);
      header(table, "Jenis", headerFont);
      header(table, "Keterangan", headerFont);
      header(table, "Waktu", headerFont);
      header(table, "Submitter", headerFont);
      header(table, "Foto", headerFont);
      for (CollectorFeedback row : rows) {
        cell(table, row.getDebtorNama(), bodyFont);
        cell(table, row.getCif(), bodyFont);
        cell(table, jenisLabel(row.getJenis()), bodyFont);
        cell(table, row.getKeterangan(), bodyFont);
        cell(table, format(row.getSubmittedAt()), bodyFont);
        cell(table, row.getSubmitterName(), bodyFont);
        cell(table, row.getFotoPath() == null || row.getFotoPath().isBlank() ? "Tidak" : "Ya", bodyFont);
      }
      document.add(table);
      document.close();
      return out.toByteArray();
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat file PDF.");
    }
  }

  static String jenisLabel(String jenis) {
    if (CollectorFeedback.TELEPON.equals(jenis)) {
      return "Telepon";
    }
    if (CollectorFeedback.KUNJUNGAN.equals(jenis)) {
      return "Kunjungan";
    }
    if (CollectorFeedback.SP.equals(jenis)) {
      return "SP";
    }
    return jenis == null ? "" : jenis;
  }

  private static void header(PdfPTable table, String text, Font font) {
    PdfPCell cell = new PdfPCell(new Phrase(text, font));
    table.addCell(cell);
  }

  private static void cell(PdfPTable table, String text, Font font) {
    table.addCell(new Phrase(nullSafe(text), font));
  }

  private static String format(Instant instant) {
    return instant == null ? "" : DT.format(instant);
  }

  private static String nullSafe(String value) {
    return value == null ? "" : value;
  }
}
