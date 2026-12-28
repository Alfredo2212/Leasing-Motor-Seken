package com.motokredit.scoring.service;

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
import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.scoring.domain.ScoringKredit;
import com.motokredit.scoring.model.JenisKredit;
import com.motokredit.scoring.model.ScoringHasil;
import com.motokredit.scoring.model.ScoringHasil.FaktorHasil;
import com.motokredit.scoring.model.ScoringHasil.KonsumsiHasil;
import com.motokredit.scoring.model.ScoringHasil.NilaiAgunanHasil;
import com.motokredit.scoring.model.ScoringHasil.RekapBarisHasil;
import com.motokredit.scoring.model.ScoringHasil.RekapHasil;
import com.motokredit.scoring.model.ScoringHasil.RencanaUsulanHasil;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringInput.DataPemohonInput;
import com.motokredit.scoring.model.ScoringInput.KonsumsiInput;
import com.motokredit.scoring.model.ScoringInput.NilaiAgunanInput;
import com.motokredit.scoring.model.ScoringInput.PosDanaInput;
import com.motokredit.scoring.model.ScoringInput.SumberHargaInput;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Laporan Scoring dari {@code input} + {@code hasil} tersimpan (hasil saat Finalkan). */
public final class ScoringPdfWriter {

  /** Jenis laporan; {@code slug} dipakai di URL dan nama file. */
  public enum Jenis {
    NILAI_AGUNAN("nilai-agunan", "LAPORAN NILAI AGUNAN"),
    KONSUMSI("konsumsi", "LAPORAN ANALISIS KREDIT KONSUMSI"),
    REKAP_5C("rekap-5c", "LAPORAN REKAP PENILAIAN 5C");

    private final String slug;
    private final String judul;

    Jenis(String slug, String judul) {
      this.slug = slug;
      this.judul = judul;
    }

    public String slug() {
      return slug;
    }

    public String judul() {
      return judul;
    }

    /** null bila slug tidak dikenal. */
    public static Jenis fromSlug(String slug) {
      if (slug == null) {
        return null;
      }
      String s = slug.trim().toLowerCase(Locale.ROOT);
      for (Jenis j : values()) {
        if (j.slug.equals(s)) {
          return j;
        }
      }
      return null;
    }
  }

  private static final Locale ID = Locale.forLanguageTag("id-ID");
  private static final String KOSONG = "-";

  private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
  private static final Font HEAD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
  private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 10);
  private static final Font BODY_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
  private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 9);
  private static final Font SMALL_ITALIC = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9);

  private static final Color LABEL_BG = new Color(245, 247, 246);
  private static final Color HEAD_BG = new Color(226, 232, 229);

  private ScoringPdfWriter() {}

  public static String filename(String nomorScoring, Jenis jenis) {
    String nomor = text(nomorScoring).replace('/', '-');
    return "Scoring-" + nomor + "-" + jenis.slug() + ".pdf";
  }

  public static byte[] write(
      Jenis jenis,
      ScoringKredit row,
      CompanyBranding branding,
      byte[] logo,
      LocalDate tanggalCetak) {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      Document doc = new Document(PageSize.A4, 48, 48, 42, 42);
      PdfWriter.getInstance(doc, out);
      doc.open();
      writeKop(doc, branding, logo);
      writeHeader(doc, jenis, row, tanggalCetak);
      ScoringInput input = row.getInput();
      ScoringHasil hasil = row.getHasil();
      switch (jenis) {
        case NILAI_AGUNAN -> writeNilaiAgunan(doc, input, hasil);
        case KONSUMSI -> writeKonsumsi(doc, input, hasil);
        case REKAP_5C -> writeRekap(doc, input, hasil);
      }
      doc.close();
      return out.toByteArray();
    } catch (Exception ex) {
      throw new IllegalStateException("Gagal menyusun PDF Laporan Scoring.", ex);
    }
  }

  // ---------------------------------------------------------------- Header

  /** Kop penuh bila kop surat aktif; bila tidak, hanya nama perusahaan. */
  private static void writeKop(Document doc, CompanyBranding branding, byte[] logo)
      throws Exception {
    if (branding == null) {
      return;
    }
    boolean kop = branding.isKopSuratAktif();
    if (kop && logo != null && logo.length > 0) {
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
    if (!kop) {
      return;
    }
    if (branding.getAlamat() != null && !branding.getAlamat().isBlank()) {
      Paragraph p = new Paragraph(branding.getAlamat().trim(), SMALL);
      p.setAlignment(Element.ALIGN_CENTER);
      doc.add(p);
    }
    if (branding.getTelepon() != null && !branding.getTelepon().isBlank()) {
      Paragraph p = new Paragraph(branding.getTelepon().trim(), SMALL);
      p.setAlignment(Element.ALIGN_CENTER);
      doc.add(p);
    }
  }

  private static void writeHeader(
      Document doc, Jenis jenis, ScoringKredit row, LocalDate tanggalCetak) throws Exception {
    Paragraph title = new Paragraph(jenis.judul(), TITLE);
    title.setAlignment(Element.ALIGN_CENTER);
    title.setSpacingBefore(8);
    title.setSpacingAfter(8);
    doc.add(title);

    PdfPTable info = labelValueTable();
    addPair(info, "Nomor Scoring", row.getNomorScoring());
    addPair(info, "Nama Pemohon", row.getNamaPemohon());
    addPair(info, "Status", row.getStatus());
    addPair(info, "Tanggal Cetak", date(tanggalCetak));
    info.setSpacingAfter(10);
    doc.add(info);
  }

  // ---------------------------------------------------------------- Nilai Agunan

  private static void writeNilaiAgunan(Document doc, ScoringInput input, ScoringHasil hasil)
      throws Exception {
    DataPemohonInput pemohon = input == null ? null : input.dataPemohon();
    NilaiAgunanInput na = input == null ? null : input.nilaiAgunan();
    NilaiAgunanHasil h = hasil == null ? null : hasil.nilaiAgunan();

    doc.add(heading("DATA AGUNAN"));
    PdfPTable data = labelValueTable();
    addPair(data, "Jenis Agunan", pemohon == null ? null : pemohon.jenisAgunan());
    addPair(data, "Nama Agunan", na == null ? null : na.namaAgunan());
    addPair(data, "Merek", na == null ? null : na.merek());
    addPair(
        data,
        "Tahun Pembuatan",
        na == null || na.tahunPembuatan() == null ? null : String.valueOf(na.tahunPembuatan()));
    addPair(data, "Peruntukan", na == null ? null : na.peruntukan());
    addPair(data, "Metode Penilaian", "Pendekatan harga pasar");
    addPair(data, "Hasil Taksasi", money(h == null ? null : h.hasilTaksasi()));
    addPair(
        data,
        "Nilai Likuidasi",
        h == null
            ? KOSONG
            : money(h.nilaiLikuidasi()) + " (" + persen(h.nilaiLikuidasiPersen()) + ")");
    doc.add(data);

    doc.add(heading("PENILAIAN AGUNAN DENGAN PENDEKATAN HARGA PASAR"));
    PdfPTable t = new PdfPTable(4);
    t.setWidthPercentage(100);
    t.setWidths(new float[] {34, 34, 10, 22});
    t.setSpacingBefore(4);
    headRow(t, "Uraian", "Penjelasan", "%", "Nilai");

    sectionRow(t, "Sumber Harga", 4);
    for (SumberHargaInput s : list(na == null ? null : na.sumberHarga())) {
      if (s == null || (isBlank(s.namaSumber()) && !positif(s.harga()))) {
        continue;
      }
      row(t, text(s.namaSumber()), "", "", money(s.harga()));
    }
    totalRow(t, "Harga rata-rata", money(h == null ? null : h.hargaRataRata()));

    sectionRow(t, "Faktor Pengurang", 4);
    faktorRows(t, h == null ? null : h.faktorPengurang());
    totalRow(t, "Jumlah Faktor Pengurang", money(h == null ? null : h.jumlahPengurang()));

    sectionRow(t, "Faktor Penambah", 4);
    faktorRows(t, h == null ? null : h.faktorPenambah());
    totalRow(t, "Jumlah Faktor Penambah", money(h == null ? null : h.jumlahPenambah()));

    totalRow(t, "Nilai Agunan", money(h == null ? null : h.nilaiAgunan()));
    doc.add(t);

    if (h != null && h.tanpaAgunan()) {
      Paragraph p =
          new Paragraph(
              "Jenis agunan Tanpa Agunan, sehingga hasil taksasi bernilai 0.", SMALL_ITALIC);
      p.setSpacingBefore(4);
      doc.add(p);
    }
  }

  private static void faktorRows(PdfPTable t, List<FaktorHasil> rows) {
    for (FaktorHasil f : list(rows)) {
      if (f == null
          || (isBlank(f.label()) && isBlank(f.penjelasan()) && !bukanNol(f.persen()))) {
        continue;
      }
      row(t, text(f.label()), text(f.penjelasan()), persen(f.persen()), money(f.nilai()));
    }
  }

  // ---------------------------------------------------------------- Konsumsi

  private static void writeKonsumsi(Document doc, ScoringInput input, ScoringHasil hasil)
      throws Exception {
    KonsumsiInput k = input == null ? null : input.konsumsi();
    KonsumsiHasil h = hasil == null ? null : hasil.konsumsi();

    doc.add(heading("ANALISIS PLAFON KREDIT KONSUMSI"));
    PdfPTable t = new PdfPTable(3);
    t.setWidthPercentage(100);
    t.setWidths(new float[] {8, 62, 30});
    t.setSpacingBefore(4);
    headRow(t, "No", "Uraian", "Jumlah");

    letterRow(t, "A", "Penghasilan", "", true);
    posRows(t, k == null ? null : k.penghasilan());
    letterRow(t, "", "Total Penghasilan", money(h == null ? null : h.totalPenghasilan()), true);

    letterRow(t, "B", "Pengeluaran", "", true);
    posRows(t, k == null ? null : k.pengeluaran());
    letterRow(t, "", "Total Pengeluaran", money(h == null ? null : h.totalPengeluaran()), true);

    letterRow(t, "C", "Saldo dana (A - B)", money(h == null ? null : h.saldoDana()), true);
    letterRow(
        t,
        "D",
        "Dana tersedia (" + persen(h == null ? null : h.danaTersediaPersen()) + " x C)",
        money(h == null ? null : h.danaTersedia()),
        true);
    letterRow(t, "", "Jangka waktu", bulan(h == null ? null : h.jangkaWaktuBulan()), false);
    letterRow(
        t,
        "",
        "Suku bunga flat per bulan",
        persen(h == null ? null : h.sukuBungaFlatPerBulanPersen()),
        false);
    letterRow(
        t, "", "Plafon kredit tertinggi", money(h == null ? null : h.plafonTertinggi()), true);
    doc.add(t);

    RencanaUsulanHasil r = h == null ? null : h.rencanaUsulan();
    doc.add(heading("Rencana Usulan Pemberian Kredit"));
    PdfPTable usulan = labelValueTable();
    addPair(usulan, "Permohonan Kredit", money(r == null ? null : r.permohonanKredit()));
    addPair(usulan, "Nilai Agunan", money(r == null ? null : r.nilaiAgunan()));
    Paragraph nilaiUsulan = new Paragraph(money(r == null ? null : r.usulanPlafon()), BODY);
    if (h != null && h.usulanPlafonOverride()) {
      nilaiUsulan.add(new Phrase("\nDiisi manual oleh analis", SMALL_ITALIC));
      if (h.usulanMelebihiPlafon()) {
        nilaiUsulan.add(new Phrase("\n" + ScoringValidator.MSG_USULAN_MELEBIHI, SMALL_ITALIC));
      }
    }
    addPair(usulan, "Usulan Plafon Kredit", nilaiUsulan);
    addPair(usulan, "Jangka Waktu", bulan(r == null ? null : r.jangkaWaktuBulan()));
    doc.add(usulan);
  }

  private static void posRows(PdfPTable t, List<PosDanaInput> rows) {
    for (PosDanaInput p : list(rows)) {
      if (p == null || (isBlank(p.label()) && !bukanNol(p.jumlah()))) {
        continue;
      }
      letterRow(t, "", text(p.label()), money(p.jumlah()), false);
    }
  }

  // ---------------------------------------------------------------- Rekap 5C

  private static void writeRekap(Document doc, ScoringInput input, ScoringHasil hasil)
      throws Exception {
    DataPemohonInput p = input == null ? null : input.dataPemohon();
    RekapHasil r = hasil == null ? null : hasil.rekap();

    doc.add(heading("DATA PEMOHON"));
    PdfPTable data = labelValueTable();
    addPair(data, "Nama Pemohon", p == null ? null : p.namaPemohon());
    addPair(data, "Pekerjaan", p == null || p.pekerjaan() == null ? null : p.pekerjaan().label());
    addPair(
        data,
        "Jenis Pemohon",
        p == null || p.jenisPemohon() == null ? null : p.jenisPemohon().label());
    addPair(
        data,
        "Jenis Kredit",
        p == null || p.jenisKredit() == null
            ? JenisKredit.KONSUMSI.label()
            : p.jenisKredit().label());
    addPair(
        data,
        "Skema Kredit",
        p == null || p.skemaKredit() == null ? null : p.skemaKredit().label());
    addPair(data, "Nominal Permohonan", money(p == null ? null : p.nominalPermohonan()));
    addPair(data, "Jenis Agunan", p == null ? null : p.jenisAgunan());
    addPair(
        data,
        "Kepemilikan Agunan",
        p == null || p.kepemilikanAgunan() == null ? null : p.kepemilikanAgunan().label());
    doc.add(data);

    doc.add(heading("HASIL PENILAIAN"));
    PdfPTable t = new PdfPTable(5);
    t.setWidthPercentage(100);
    t.setWidths(new float[] {8, 38, 18, 18, 18});
    t.setSpacingBefore(4);
    headRow(t, "No", "Aspek", "Bobot", "Score", "Hasil");
    int no = 1;
    for (RekapBarisHasil b : list(r == null ? null : r.baris())) {
      if (b == null) {
        continue;
      }
      cell(t, String.valueOf(no++), BODY, Element.ALIGN_CENTER, null);
      cell(t, text(b.label()), BODY, Element.ALIGN_LEFT, null);
      cell(t, persen(b.bobot()), BODY, Element.ALIGN_RIGHT, null);
      cell(t, skor(b.skor()), BODY, Element.ALIGN_RIGHT, null);
      cell(t, skor(b.hasil()), BODY, Element.ALIGN_RIGHT, null);
    }
    PdfPCell total = new PdfPCell(new Phrase("Total", BODY_BOLD));
    total.setColspan(2);
    total.setPadding(4);
    total.setBackgroundColor(LABEL_BG);
    t.addCell(total);
    cell(t, persen(r == null ? null : r.totalBobot()), BODY_BOLD, Element.ALIGN_RIGHT, LABEL_BG);
    cell(t, "", BODY_BOLD, Element.ALIGN_RIGHT, LABEL_BG);
    cell(t, skor(r == null ? null : r.totalSkor()), BODY_BOLD, Element.ALIGN_RIGHT, LABEL_BG);
    doc.add(t);

    PdfPTable kesimpulan = labelValueTable();
    kesimpulan.setSpacingBefore(10);
    addPair(
        kesimpulan,
        "Hasil Penilaian",
        r == null || r.kategoriSkor() == null ? null : r.kategoriSkor().label());
    addPair(
        kesimpulan,
        "Kesimpulan Akhir",
        new Paragraph(orKosong(r == null ? null : r.kesimpulan()), BODY_BOLD));
    doc.add(kesimpulan);

    if (r != null && r.overrideCollateral()) {
      Paragraph p2 = new Paragraph(ScoringCalculator.KALIMAT_OVERRIDE_COLLATERAL, BODY_BOLD);
      p2.setSpacingBefore(6);
      doc.add(p2);
    }
  }

  // ---------------------------------------------------------------- Tabel

  private static Paragraph heading(String text) {
    Paragraph p = new Paragraph(text, HEAD);
    p.setSpacingBefore(10);
    p.setSpacingAfter(2);
    return p;
  }

  private static PdfPTable labelValueTable() throws Exception {
    PdfPTable table = new PdfPTable(2);
    table.setWidthPercentage(100);
    table.setWidths(new float[] {38, 62});
    table.setSpacingBefore(4);
    return table;
  }

  private static void addPair(PdfPTable table, String label, String value) {
    addPair(table, label, new Paragraph(orKosong(value), BODY));
  }

  private static void addPair(PdfPTable table, String label, Paragraph value) {
    PdfPCell left = new PdfPCell(new Phrase(label, BODY));
    left.setBackgroundColor(LABEL_BG);
    left.setPadding(4);
    PdfPCell right = new PdfPCell(value);
    right.setPadding(4);
    table.addCell(left);
    table.addCell(right);
  }

  private static void headRow(PdfPTable t, String... labels) {
    for (String label : labels) {
      cell(t, label, BODY_BOLD, Element.ALIGN_CENTER, HEAD_BG);
    }
  }

  private static void sectionRow(PdfPTable t, String label, int colspan) {
    PdfPCell c = new PdfPCell(new Phrase(label, BODY_BOLD));
    c.setColspan(colspan);
    c.setPadding(4);
    t.addCell(c);
  }

  private static void row(
      PdfPTable t, String uraian, String penjelasan, String persen, String nilai) {
    cell(t, uraian, BODY, Element.ALIGN_LEFT, null);
    cell(t, penjelasan, BODY, Element.ALIGN_LEFT, null);
    cell(t, persen, BODY, Element.ALIGN_RIGHT, null);
    cell(t, nilai, BODY, Element.ALIGN_RIGHT, null);
  }

  private static void totalRow(PdfPTable t, String label, String nilai) {
    PdfPCell c = new PdfPCell(new Phrase(label, BODY_BOLD));
    c.setColspan(3);
    c.setPadding(4);
    c.setBackgroundColor(LABEL_BG);
    t.addCell(c);
    cell(t, nilai, BODY_BOLD, Element.ALIGN_RIGHT, LABEL_BG);
  }

  private static void letterRow(
      PdfPTable t, String huruf, String uraian, String nilai, boolean bold) {
    Font font = bold ? BODY_BOLD : BODY;
    Color bg = bold && !nilai.isEmpty() ? LABEL_BG : null;
    cell(t, huruf, font, Element.ALIGN_CENTER, bg);
    cell(t, uraian, font, Element.ALIGN_LEFT, bg);
    cell(t, nilai, font, Element.ALIGN_RIGHT, bg);
  }

  private static void cell(PdfPTable t, String text, Font font, int align, Color bg) {
    PdfPCell c = new PdfPCell(new Phrase(text, font));
    c.setPadding(4);
    c.setHorizontalAlignment(align);
    if (bg != null) {
      c.setBackgroundColor(bg);
    }
    t.addCell(c);
  }

  // ---------------------------------------------------------------- Format

  /** Rupiah bulat (HALF_UP), mis. "Rp 21.531.100". */
  static String money(BigDecimal value) {
    if (value == null) {
      return KOSONG;
    }
    NumberFormat format = NumberFormat.getNumberInstance(ID);
    format.setMaximumFractionDigits(0);
    return "Rp " + format.format(value.setScale(0, RoundingMode.HALF_UP));
  }

  /** Angka persen, mis. "2,8%". */
  static String persen(BigDecimal value) {
    if (value == null) {
      return KOSONG;
    }
    NumberFormat format = NumberFormat.getNumberInstance(ID);
    format.setMinimumFractionDigits(0);
    format.setMaximumFractionDigits(2);
    return format.format(value) + "%";
  }

  /** Skor skala 2, mis. "3,60". */
  static String skor(BigDecimal value) {
    if (value == null) {
      return KOSONG;
    }
    NumberFormat format = NumberFormat.getNumberInstance(ID);
    format.setMinimumFractionDigits(2);
    format.setMaximumFractionDigits(2);
    return format.format(value.setScale(2, RoundingMode.HALF_UP));
  }

  private static String bulan(Integer value) {
    return value == null ? KOSONG : value + " bulan";
  }

  private static String date(LocalDate value) {
    if (value == null) {
      return KOSONG;
    }
    return value.format(DateTimeFormatter.ofPattern("d MMMM yyyy", ID));
  }

  private static <T> List<T> list(List<T> rows) {
    return rows == null ? List.of() : rows;
  }

  private static boolean positif(BigDecimal value) {
    return value != null && value.signum() > 0;
  }

  private static boolean bukanNol(BigDecimal value) {
    return value != null && value.signum() != 0;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private static String orKosong(String value) {
    return isBlank(value) ? KOSONG : value.trim();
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
