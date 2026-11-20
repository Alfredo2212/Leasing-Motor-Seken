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
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.bap.domain.BapRecord;
import com.motokredit.branding.domain.CompanyBranding;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class BapPdfWriter {

  public static final ZoneId ZONE_WIB = ZoneId.of("Asia/Jakarta");

  private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
  private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 10);
  private static final Font BODY_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
  private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 9);

  private BapPdfWriter() {}

  public static byte[] write(
      BapRecord row,
      CompanyBranding branding,
      byte[] logo,
      String kota,
      UserAccount pemeriksa,
      UserAccount kiri,
      UserAccount kanan,
      LocalDate tanggalCetak) {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      Document doc = new Document(PageSize.A4, 48, 48, 42, 42);
      PdfWriter.getInstance(doc, out);
      doc.open();
      if (branding != null && branding.isKopSuratAktif()) {
        writeKop(doc, branding, logo);
      }
      Paragraph title = new Paragraph("BERITA ACARA PENELITIAN KENDARAAN", TITLE);
      title.setAlignment(Element.ALIGN_CENTER);
      title.setSpacingBefore(8);
      doc.add(title);
      Paragraph nomor = new Paragraph(text(row.getNomorBap()), BODY_BOLD);
      nomor.setAlignment(Element.ALIGN_CENTER);
      nomor.setSpacingAfter(10);
      doc.add(nomor);
      doc.add(new Paragraph("Nama Debitur : " + text(row.getNamaDebitur()), BODY_BOLD));
      Paragraph intro =
          new Paragraph(
              "YANG BERTANDATANGAN DI BAWAH INI, PETUGAS BAS YANG MELAKUKAN PEMERIKSAAN KENDARAAN DENGAN HASIL-HASIL PENELITIAN SEBAGAI BERIKUT:",
              BODY);
      intro.setSpacingBefore(8);
      intro.setSpacingAfter(8);
      doc.add(intro);

      doc.add(new Paragraph("I. DATA PEMOHON", BODY_BOLD));
      doc.add(lines(pair("Nama Debitur", row.getNamaDebitur())));

      doc.add(new Paragraph("II. URAIAN JAMINAN", BODY_BOLD));
      PdfPTable table = new PdfPTable(2);
      table.setWidthPercentage(100);
      table.setWidths(new float[] {38, 62});
      table.setSpacingBefore(4);
      add(table, "Jenis Kendaraan", row.getJenisKendaraan());
      add(table, "Merk", row.getMerk());
      add(table, "Type", row.getType());
      add(table, "Tahun Pembuatan", row.getTahunPembuatan());
      add(table, "Nomor Polisi", row.getNomorPolisi());
      add(table, "Nomor Mesin", row.getNomorMesin());
      add(table, "Nomor Rangka", row.getNomorRangka());
      add(table, "Warna", row.getWarna());
      add(table, "Nomor STNK", row.getNomorStnk());
      add(table, "Tanggal Berlaku STNK mulai", date(row.getTanggalBerlakuStnkMulai()));
      add(table, "Tanggal Berlaku STNK akhir", date(row.getTanggalBerlakuStnkAkhir()));
      add(table, "BPKB Atas Nama", row.getBpkbAtasNama());
      add(table, "BPKB Nomor", row.getBpkbNomor());
      add(table, "BPKB Tanggal Dikeluarkan", date(row.getBpkbTanggalDikeluarkan()));
      add(table, "Pemilik", row.getPemilik());
      add(table, "Nilai Taksasi Harga Pasar", money(row.getNilaiTaksasiHargaPasar()));
      add(table, "Nilai Taksasi Internet", money(row.getNilaiTaksasiInternet()));
      add(table, "Nilai Taksasi Showroom", money(row.getNilaiTaksasiShowroom()));
      add(table, "Nama Showroom", row.getNamaShowroom());
      add(table, "Nilai Taksasi Penjual", money(row.getNilaiTaksasiPenjual()));
      add(table, "Keterangan Lainnya", row.getKeteranganLainnya());
      doc.add(table);

      Paragraph tutup =
          new Paragraph(
              "Demikianlah hasil penilaian kami sebagai berita acara penilaian barang agunan.", BODY);
      tutup.setSpacingBefore(12);
      doc.add(tutup);

      String kotaTanggal =
          (kota == null || kota.isBlank() ? "" : kota.trim() + ", ")
              + tanggalCetak.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID")));
      Paragraph tempat = new Paragraph(kotaTanggal, BODY);
      tempat.setSpacingBefore(16);
      tempat.setAlignment(Element.ALIGN_RIGHT);
      doc.add(tempat);

      PdfPTable sign = new PdfPTable(2);
      sign.setWidthPercentage(100);
      sign.setSpacingBefore(18);
      sign.addCell(signCell("Petugas Pemeriksa", pemeriksa));
      PdfPTable kananTbl = new PdfPTable(2);
      kananTbl.setWidthPercentage(100);
      kananTbl.addCell(signCell("Disetujui,", kiri));
      kananTbl.addCell(signCell("Disetujui,", kanan));
      PdfPCell wrap = new PdfPCell(kananTbl);
      wrap.setBorder(0);
      sign.addCell(wrap);
      doc.add(sign);

      doc.close();
      return out.toByteArray();
    } catch (Exception ex) {
      throw new IllegalStateException("Gagal menyusun PDF Laporan BAP.", ex);
    }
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
    if (branding.getTelepon() != null && !branding.getTelepon().isBlank()) {
      Paragraph p = new Paragraph(branding.getTelepon().trim(), SMALL);
      p.setAlignment(Element.ALIGN_CENTER);
      p.setSpacingAfter(6);
      doc.add(p);
    }
  }

  private static PdfPCell signCell(String label, UserAccount user) {
    String nama = user == null ? "" : text(user.getFullName());
    String jabatan = labelOf(user);
    Paragraph block = new Paragraph();
    if (!label.isBlank()) {
      block.add(new Phrase(label + "\n\n\n\n", BODY));
    } else {
      block.add(new Phrase("\n\n\n\n", BODY));
    }
    block.add(new Phrase(nama + "\n", BODY_BOLD));
    block.add(new Phrase(jabatan, SMALL));
    PdfPCell cell = new PdfPCell(block);
    cell.setBorder(0);
    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
    return cell;
  }

  public static String labelOf(UserAccount user) {
    if (user == null) {
      return "";
    }
    if (user.getJabatan() != null && !user.getJabatan().isBlank()) {
      return user.getJabatan().trim();
    }
    if (user.getRoleLabel() != null && !user.getRoleLabel().isBlank()) {
      return user.getRoleLabel().trim();
    }
    return "";
  }

  private static Paragraph lines(String text) {
    Paragraph p = new Paragraph(text, BODY);
    p.setSpacingAfter(6);
    return p;
  }

  private static String pair(String label, String value) {
    return label + " : " + text(value);
  }

  private static void add(PdfPTable table, String label, String value) {
    PdfPCell left = new PdfPCell(new Phrase(label, BODY));
    left.setBackgroundColor(new Color(245, 247, 246));
    left.setPadding(4);
    PdfPCell right = new PdfPCell(new Phrase(text(value), BODY));
    right.setPadding(4);
    table.addCell(left);
    table.addCell(right);
  }

  private static String date(LocalDate value) {
    if (value == null) {
      return "";
    }
    return value.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID")));
  }

  private static String money(BigDecimal value) {
    if (value == null) {
      return "";
    }
    NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));
    format.setMaximumFractionDigits(2);
    return "Rp " + format.format(value);
  }

  private static String text(String value) {
    return value == null ? "" : value.trim();
  }

  private static String first(String a, String b) {
    if (a != null && !a.isBlank()) {
      return a.trim();
    }
    return b == null ? "" : b.trim();
  }
}
