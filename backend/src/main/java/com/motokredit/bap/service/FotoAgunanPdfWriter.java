package com.motokredit.bap.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapFotoFile;
import com.motokredit.branding.domain.CompanyBranding;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FotoAgunanPdfWriter {

  private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
  private static final Font HEAD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
  private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 9);

  private FotoAgunanPdfWriter() {}

  public static byte[] write(
      String namaDebitur,
      List<BapFotoFile> files,
      boolean flatMentah,
      CompanyBranding branding,
      byte[] logo,
      Path storageRoot) {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
      PdfWriter.getInstance(doc, out);
      doc.open();
      if (branding != null && branding.isKopSuratAktif()) {
        writeKop(doc, branding, logo);
      }
      Paragraph title = new Paragraph("FOTO AGUNAN DEB A/N " + (namaDebitur == null ? "" : namaDebitur.trim()), TITLE);
      title.setAlignment(Element.ALIGN_CENTER);
      title.setSpacingBefore(8);
      title.setSpacingAfter(4);
      doc.add(title);
      doc.add(rule());
      if (flatMentah) {
        addGrid(doc, files, storageRoot);
      } else {
        Map<String, List<BapFotoFile>> grouped = new LinkedHashMap<>();
        for (BapFotoFile file : files) {
          grouped.computeIfAbsent(file.getFolderLabel(), key -> new ArrayList<>()).add(file);
        }
        for (Map.Entry<String, List<BapFotoFile>> entry : grouped.entrySet()) {
          Paragraph heading = new Paragraph(entry.getKey(), HEAD);
          heading.setSpacingBefore(10);
          heading.setSpacingAfter(4);
          doc.add(heading);
          addGrid(doc, entry.getValue(), storageRoot);
        }
      }
      doc.close();
      return out.toByteArray();
    } catch (Exception ex) {
      throw new IllegalStateException("Gagal menyusun PDF Foto Agunan.", ex);
    }
  }

  public static boolean flatMentah(List<BapFotoFile> files) {
    if (files.isEmpty()) {
      return true;
    }
    for (BapFotoFile file : files) {
      if (!BapFotoAgunan.FOLDER_MENTAH.equalsIgnoreCase(file.getFolderLabel())) {
        return false;
      }
    }
    return true;
  }

  private static void addGrid(Document doc, List<BapFotoFile> files, Path storageRoot) throws Exception {
    if (files.isEmpty()) {
      return;
    }
    PdfPTable grid = new PdfPTable(3);
    grid.setWidthPercentage(100);
    grid.setSpacingAfter(6);
    for (BapFotoFile file : files) {
      PdfPCell cell = new PdfPCell();
      cell.setPadding(6);
      cell.setHorizontalAlignment(Element.ALIGN_CENTER);
      Path path = storageRoot.resolve(file.getRelativePath()).normalize();
      if (path.startsWith(storageRoot) && Files.isRegularFile(path)) {
        Image image = Image.getInstance(path.toAbsolutePath().toString());
        image.scaleToFit(160, 120);
        cell.addElement(image);
      }
      Paragraph caption = new Paragraph(file.getOriginalName(), SMALL);
      caption.setAlignment(Element.ALIGN_CENTER);
      cell.addElement(caption);
      grid.addCell(cell);
    }
    int remainder = files.size() % 3;
    if (remainder != 0) {
      for (int i = 0; i < 3 - remainder; i++) {
        PdfPCell empty = new PdfPCell(new Phrase(""));
        empty.setBorder(0);
        grid.addCell(empty);
      }
    }
    doc.add(grid);
  }

  private static Paragraph rule() {
    Paragraph line = new Paragraph(" ");
    line.setSpacingAfter(6);
    return line;
  }

  private static void writeKop(Document doc, CompanyBranding branding, byte[] logo) throws Exception {
    if (logo != null && logo.length > 0) {
      Image image = Image.getInstance(logo);
      image.scaleToFit(72, 72);
      image.setAlignment(Element.ALIGN_CENTER);
      doc.add(image);
    }
    String nama = branding.getNamaPdf() != null && !branding.getNamaPdf().isBlank()
        ? branding.getNamaPdf().trim()
        : (branding.getNamaSistem() == null ? "" : branding.getNamaSistem().trim());
    if (!nama.isBlank()) {
      Paragraph p = new Paragraph(nama, HEAD);
      p.setAlignment(Element.ALIGN_CENTER);
      doc.add(p);
    }
    if (branding.getAlamat() != null && !branding.getAlamat().isBlank()) {
      Paragraph p = new Paragraph(branding.getAlamat().trim(), SMALL);
      p.setAlignment(Element.ALIGN_CENTER);
      doc.add(p);
    }
    if (branding.getTelepon() != null && !branding.getTelepon().isBlank()) {
      Paragraph p = new Paragraph(branding.getTelepon().trim(), SMALL);
      p.setAlignment(Element.ALIGN_CENTER);
      p.setSpacingAfter(4);
      doc.add(p);
    }
  }
}
