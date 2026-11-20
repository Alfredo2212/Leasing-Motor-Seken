package com.motokredit.denah.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.motokredit.branding.domain.CompanyBranding;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

public final class DenahPdfWriter {

  public record Halaman(String label, String alamat, byte[] foto, byte[] peta) {}

  private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
  private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 10);
  private static final Font BODY_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
  private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 9);

  private DenahPdfWriter() {}

  public static byte[] write(String namaDebitur, CompanyBranding branding, byte[] logo, List<Halaman> halaman) {
    try {
      Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      PdfWriter.getInstance(doc, out);
      doc.open();
      boolean first = true;
      for (Halaman halamanItem : halaman) {
        if (!first) {
          doc.newPage();
        }
        first = false;
        if (branding != null && branding.isKopSuratAktif()) {
          writeKop(doc, branding, logo);
        }
        Paragraph judul = new Paragraph("DENAH LOKASI DEB A/N " + namaDebitur, TITLE);
        judul.setAlignment(Element.ALIGN_CENTER);
        judul.setSpacingAfter(6);
        doc.add(judul);
        Paragraph jenis = new Paragraph(halamanItem.label(), BODY_BOLD);
        jenis.setAlignment(Element.ALIGN_CENTER);
        doc.add(jenis);
        if (halamanItem.alamat() != null && !halamanItem.alamat().isBlank()) {
          Paragraph alamat = new Paragraph(halamanItem.alamat().trim(), SMALL);
          alamat.setAlignment(Element.ALIGN_CENTER);
          alamat.setSpacingAfter(8);
          doc.add(alamat);
        }
        doc.add(gambar("Foto lokasi", halamanItem.foto()));
        doc.add(gambar("Peta", halamanItem.peta()));
      }
      doc.close();
      return out.toByteArray();
    } catch (Exception ex) {
      throw new IllegalStateException("Gagal menyusun PDF denah lokasi.", ex);
    }
  }

  private static PdfPTable gambar(String judul, byte[] bytes) throws Exception {
    PdfPTable table = new PdfPTable(1);
    table.setWidthPercentage(100);
    table.setSpacingBefore(6);
    PdfPCell cell = new PdfPCell();
    cell.setPadding(6);
    cell.setFixedHeight(280);
    cell.addElement(new Paragraph(judul, SMALL));
    if (bytes != null && bytes.length > 0) {
      Image image = Image.getInstance(bytes);
      image.scaleToFit(480, 230);
      image.setAlignment(Element.ALIGN_CENTER);
      cell.addElement(image);
    } else {
      Paragraph kosong = new Paragraph(" ", BODY);
      kosong.setSpacingBefore(40);
      cell.addElement(kosong);
    }
    cell.setBackgroundColor(new Color(250, 250, 250));
    table.addCell(cell);
    return table;
  }

  private static void writeKop(Document doc, CompanyBranding branding, byte[] logo) throws Exception {
    if (logo != null && logo.length > 0) {
      Image image = Image.getInstance(logo);
      image.scaleToFit(72, 72);
      image.setAlignment(Element.ALIGN_CENTER);
      doc.add(image);
    }
    String nama = first(branding.getNamaPdf(), branding.getNamaSistem());
    if (!nama.isBlank()) {
      Paragraph p = new Paragraph(nama, BODY_BOLD);
      p.setAlignment(Element.ALIGN_CENTER);
      doc.add(p);
    }
    if (branding.getAlamat() != null && !branding.getAlamat().isBlank()) {
      Paragraph p = new Paragraph(branding.getAlamat().trim(), SMALL);
      p.setAlignment(Element.ALIGN_CENTER);
      doc.add(p);
    }
  }

  private static String first(String a, String b) {
    if (a != null && !a.isBlank()) {
      return a.trim();
    }
    return b == null ? "" : b.trim();
  }
}
