package com.motokredit.transaksi.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddAmorLineRepository;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.InventarisPenyelesaianJejak;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.InventarisPenyelesaianJejakRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.web.dto.TransaksiReversalKandidatResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalKomplemenResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Undo komplemen pengadaan Inventaris/BDD dan penyelesaian Inventaris. Amortisasi EOD tidak
 * di-reverse di halaman ini. Data lama tanpa jejak settle hanya boleh jika baris CANCELLED masih
 * bisa dibedakan dari POSTED EOD.
 */
@Service
public class TransaksiInventarisBddReversalKomplemenService {

  public static final String MSG_INVENTARIS_TIDAK_DITEMUKAN = "Inventaris tidak ditemukan.";
  public static final String MSG_BDD_TIDAK_DITEMUKAN = "BDD tidak ditemukan.";
  public static final String MSG_SUDAH_REVERSED =
      "Transaksi sudah di-reversal atau status tidak eligible.";
  public static final String MSG_EOD_AMORT =
      "Tidak dapat di-reversal karena sudah ada amortisasi EOD yang POSTED. Koreksi setelah EOD bukan tugas halaman ini.";
  public static final String MSG_SETTLE_HIDUP =
      "Tidak dapat di-reversal karena masih ada transaksi lanjutan: Penyelesaian inventaris. Reverse dulu transaksi lanjutan.";
  public static final String MSG_EOD_SETELAH_SETTLE =
      "Tidak dapat di-reversal karena EOD setelah penyelesaian sudah berjalan dan jadwal tidak dapat dikembalikan dengan pasti.";
  public static final String MSG_SETTLE_TIDAK_PASTI =
      "Baris jadwal yang dibatalkan penyelesaian tidak dapat dipastikan; reversal ditolak.";
  public static final String MSG_PEMILIK_SETTLE =
      "Pemilik penyelesaian inventaris tidak dapat dipastikan; reversal ditolak.";
  public static final String MSG_JEJAK_SETTLE_HILANG =
      "Penyelesaian lama tidak punya jejak reverse; reversal ditolak.";
  public static final String MSG_IDENTIFIER_INVENTARIS = "Nomor inventaris wajib diisi.";
  public static final String MSG_IDENTIFIER_BDD = "Identifier BDD wajib diisi (id BDD).";

  private final TransaksiInventarisRepository inventarisRepository;
  private final TransaksiInventarisAmorLineRepository inventarisAmorLineRepository;
  private final InventarisPenyelesaianJejakRepository penyelesaianJejakRepository;
  private final TransaksiBddRepository bddRepository;
  private final TransaksiBddAmorLineRepository bddAmorLineRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final EodRunRepository eodRunRepository;

  public TransaksiInventarisBddReversalKomplemenService(
      TransaksiInventarisRepository inventarisRepository,
      TransaksiInventarisAmorLineRepository inventarisAmorLineRepository,
      InventarisPenyelesaianJejakRepository penyelesaianJejakRepository,
      TransaksiBddRepository bddRepository,
      TransaksiBddAmorLineRepository bddAmorLineRepository,
      JournalEntryRepository journalEntryRepository,
      EodRunRepository eodRunRepository) {
    this.inventarisRepository = inventarisRepository;
    this.inventarisAmorLineRepository = inventarisAmorLineRepository;
    this.penyelesaianJejakRepository = penyelesaianJejakRepository;
    this.bddRepository = bddRepository;
    this.bddAmorLineRepository = bddAmorLineRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.eodRunRepository = eodRunRepository;
  }

  public static boolean isAmorSource(String sourceTable) {
    return TransaksiReversal.SRC_TRANSAKSI_INVENTARIS.equals(sourceTable)
        || TransaksiReversal.SRC_INVENTARIS_SETTLE.equals(sourceTable)
        || TransaksiReversal.SRC_TRANSAKSI_BDD.equals(sourceTable);
  }

  public static boolean isAmorJenis(String jenis) {
    return TransaksiReversal.JENIS_INVENTARIS_PENGADAAN.equals(jenis)
        || TransaksiReversal.JENIS_INVENTARIS_PENYELESAIAN.equals(jenis)
        || TransaksiReversal.JENIS_BDD_PENGADAAN.equals(jenis);
  }

  public record AmorSource(
      String sourceTable,
      Long sourceId,
      String jenis,
      String identifier,
      Long userId,
      String status,
      LocalDate tanggal,
      BigDecimal nominal,
      String keterangan,
      Instant createdAt) {}

  @Transactional(readOnly = true)
  public AmorSource resolveJenis(String jenis, String identifierRaw) {
    return switch (jenis) {
      case TransaksiReversal.JENIS_INVENTARIS_PENGADAAN ->
          resolveInventarisPengadaan(requireInventarisByNomor(identifierRaw));
      case TransaksiReversal.JENIS_INVENTARIS_PENYELESAIAN ->
          resolveInventarisPenyelesaian(requireInventarisByNomor(identifierRaw));
      case TransaksiReversal.JENIS_BDD_PENGADAAN -> resolveBddPengadaan(parseBddId(identifierRaw));
      default ->
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Jenis transaksi tidak dapat di-reversal: " + jenis);
    };
  }

  @Transactional(readOnly = true)
  public AmorSource resolveBySource(String sourceTable, Long sourceId) {
    if (sourceId == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, MSG_INVENTARIS_TIDAK_DITEMUKAN);
    }
    if (TransaksiReversal.SRC_TRANSAKSI_INVENTARIS.equals(sourceTable)) {
      return resolveInventarisPengadaan(requireInventaris(sourceId));
    }
    if (TransaksiReversal.SRC_INVENTARIS_SETTLE.equals(sourceTable)) {
      return resolveInventarisPenyelesaian(requireInventaris(sourceId));
    }
    if (TransaksiReversal.SRC_TRANSAKSI_BDD.equals(sourceTable)) {
      return resolveBddPengadaan(sourceId);
    }
    throw new ApiException(HttpStatus.NOT_FOUND, MSG_INVENTARIS_TIDAK_DITEMUKAN);
  }

  @Transactional(readOnly = true)
  public List<TransaksiReversalKandidatResponse> listKandidat(
      String jenis, String identifierRaw, Long loginUserId) {
    AmorSource src = resolveJenis(jenis, identifierRaw);
    if (loginUserId != null && (src.userId() == null || !loginUserId.equals(src.userId()))) {
      return List.of();
    }
    return List.of(
        new TransaksiReversalKandidatResponse(
            src.jenis(),
            src.identifier(),
            src.keterangan(),
            src.tanggal(),
            src.nominal(),
            src.sourceId(),
            null,
            src.status()));
  }

  @Transactional(readOnly = true)
  public List<TransaksiReversalKomplemenResponse> previewKomplemen(String sourceTable, Long sourceId) {
    List<TransaksiReversalKomplemenResponse> out = new ArrayList<>();
    if (TransaksiReversal.SRC_TRANSAKSI_INVENTARIS.equals(sourceTable)) {
      TransaksiInventaris header = inventarisRepository.findById(sourceId).orElse(null);
      if (header != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Status inventaris", header.getStatus(), TransaksiAmorStatuses.REVERSED));
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Jadwal amortisasi", "PENDING / hidup", "dibatalkan"));
      }
      return out;
    }
    if (TransaksiReversal.SRC_INVENTARIS_SETTLE.equals(sourceTable)) {
      TransaksiInventaris header = inventarisRepository.findById(sourceId).orElse(null);
      if (header != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Status inventaris", header.getStatus(), TransaksiAmorStatuses.AKTIF));
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Jadwal yang dibatalkan penyelesaian ini", "CANCELLED", "PENDING"));
      }
      return out;
    }
    if (TransaksiReversal.SRC_TRANSAKSI_BDD.equals(sourceTable)) {
      TransaksiBdd header = bddRepository.findById(sourceId).orElse(null);
      if (header != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Status BDD", header.getStatus(), TransaksiAmorStatuses.REVERSED));
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Jadwal amortisasi", "PENDING / hidup", "dibatalkan"));
      }
    }
    return out;
  }

  @Transactional(readOnly = true)
  public String alasanTidakDapatDiundo(String sourceTable, Long sourceId) {
    if (TransaksiReversal.SRC_TRANSAKSI_INVENTARIS.equals(sourceTable)) {
      return alasanInventarisPengadaan(sourceId);
    }
    if (TransaksiReversal.SRC_INVENTARIS_SETTLE.equals(sourceTable)) {
      return alasanInventarisPenyelesaian(sourceId);
    }
    if (TransaksiReversal.SRC_TRANSAKSI_BDD.equals(sourceTable)) {
      return alasanBddPengadaan(sourceId);
    }
    return null;
  }

  @Transactional
  public void undo(String sourceTable, Long sourceId) {
    String alasan = alasanTidakDapatDiundo(sourceTable, sourceId);
    if (alasan != null) {
      throw new ApiException(HttpStatus.CONFLICT, alasan);
    }
    if (TransaksiReversal.SRC_TRANSAKSI_INVENTARIS.equals(sourceTable)) {
      undoInventarisPengadaan(sourceId);
      return;
    }
    if (TransaksiReversal.SRC_INVENTARIS_SETTLE.equals(sourceTable)) {
      undoInventarisPenyelesaian(sourceId);
      return;
    }
    if (TransaksiReversal.SRC_TRANSAKSI_BDD.equals(sourceTable)) {
      undoBddPengadaan(sourceId);
      return;
    }
    throw new ApiException(
        HttpStatus.CONFLICT, "Jenis sumber reversal tidak dikenali: " + sourceTable);
  }

  @Transactional(readOnly = true)
  public List<JournalEntry> loadJournals(String sourceTable, Long sourceId) {
    if (TransaksiReversal.SRC_TRANSAKSI_INVENTARIS.equals(sourceTable)) {
      return journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
          JournalEventTypes.SRC_TRANSAKSI_INVENTARIS, sourceId);
    }
    if (TransaksiReversal.SRC_TRANSAKSI_BDD.equals(sourceTable)) {
      return journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
          JournalEventTypes.SRC_TRANSAKSI_BDD, sourceId);
    }
    if (TransaksiReversal.SRC_INVENTARIS_SETTLE.equals(sourceTable)) {
      return loadSettleJournals(sourceId);
    }
    return List.of();
  }

  private AmorSource resolveInventarisPengadaan(TransaksiInventaris header) {
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_INVENTARIS, header.getId());
    JournalEntry journal = journals.isEmpty() ? null : journals.get(0);
    String status =
        TransaksiAmorStatuses.REVERSED.equals(header.getStatus()) ? "REVERSED" : "POSTED";
    LocalDate tanggal =
        journal != null ? journal.getBusinessDate() : header.getTanggalSet();
    String identifier =
        header.getNomorInventaris() != null && !header.getNomorInventaris().isBlank()
            ? header.getNomorInventaris()
            : "#" + header.getId();
    return new AmorSource(
        TransaksiReversal.SRC_TRANSAKSI_INVENTARIS,
        header.getId(),
        TransaksiReversal.JENIS_INVENTARIS_PENGADAAN,
        identifier,
        header.getUserTransaksiId(),
        status,
        tanggal,
        header.getNominal(),
        "Inventaris — pengadaan",
        header.getCreatedAt());
  }

  private AmorSource resolveInventarisPenyelesaian(TransaksiInventaris header) {
    InventarisPenyelesaianJejak jejak = liveJejak(header.getId());
    List<JournalEntry> journals = loadSettleJournals(header.getId());
    JournalEntry last = journals.isEmpty() ? null : journals.get(journals.size() - 1);
    boolean live =
        TransaksiAmorStatuses.SELESAI.equals(header.getStatus())
            && (jejak == null || !jejak.isReversed());
    String status = live ? "POSTED" : "REVERSED";
    LocalDate tanggal =
        last != null
            ? last.getBusinessDate()
            : jejak != null ? jejak.getTanggal() : header.getTanggalPenyelesaian();
    Long owner = pemilikPenyelesaian(header, jejak, last);
    String identifier =
        header.getNomorInventaris() != null && !header.getNomorInventaris().isBlank()
            ? header.getNomorInventaris()
            : "#" + header.getId();
    return new AmorSource(
        TransaksiReversal.SRC_INVENTARIS_SETTLE,
        header.getId(),
        TransaksiReversal.JENIS_INVENTARIS_PENYELESAIAN,
        identifier,
        owner,
        status,
        tanggal,
        header.getNominal(),
        "Inventaris — penyelesaian",
        header.getUpdatedAt());
  }

  private AmorSource resolveBddPengadaan(Long bddId) {
    TransaksiBdd header = requireBdd(bddId);
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_BDD, header.getId());
    JournalEntry journal = journals.isEmpty() ? null : journals.get(0);
    String status =
        TransaksiAmorStatuses.REVERSED.equals(header.getStatus()) ? "REVERSED" : "POSTED";
    LocalDate tanggal = journal != null ? journal.getBusinessDate() : header.getTanggalSet();
    return new AmorSource(
        TransaksiReversal.SRC_TRANSAKSI_BDD,
        header.getId(),
        TransaksiReversal.JENIS_BDD_PENGADAAN,
        "#" + header.getId(),
        header.getUserTransaksiId(),
        status,
        tanggal,
        header.getNominal(),
        "BDD — pengadaan",
        header.getCreatedAt());
  }

  private String alasanInventarisPengadaan(Long inventarisId) {
    TransaksiInventaris header = inventarisRepository.findById(inventarisId).orElse(null);
    if (header == null) {
      return MSG_INVENTARIS_TIDAK_DITEMUKAN;
    }
    if (TransaksiAmorStatuses.REVERSED.equals(header.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    if (adaPostedInventaris(header.getId())) {
      return MSG_EOD_AMORT;
    }
    if (TransaksiAmorStatuses.SELESAI.equals(header.getStatus())) {
      return MSG_SETTLE_HIDUP;
    }
    if (!TransaksiAmorStatuses.AKTIF.equals(header.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    return null;
  }

  private String alasanInventarisPenyelesaian(Long inventarisId) {
    TransaksiInventaris header = inventarisRepository.findById(inventarisId).orElse(null);
    if (header == null) {
      return MSG_INVENTARIS_TIDAK_DITEMUKAN;
    }
    if (!TransaksiAmorStatuses.SELESAI.equals(header.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    InventarisPenyelesaianJejak jejak = liveJejak(header.getId());
    if (jejak == null) {
      return MSG_JEJAK_SETTLE_HILANG;
    }
    if (jejak.isReversed()) {
      return MSG_SUDAH_REVERSED;
    }
    List<JournalEntry> journals = loadSettleJournals(header.getId());
    if (journals.isEmpty()) {
      return "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
    }
    if (jejak.getUserId() == null) {
      return MSG_PEMILIK_SETTLE;
    }
    LocalDate tanggalSettle =
        header.getTanggalPenyelesaian() != null
            ? header.getTanggalPenyelesaian()
            : journals.get(journals.size() - 1).getBusinessDate();
    if (tanggalSettle != null
        && eodRunRepository.existsByBusinessDateAndStatus(
            tanggalSettle, EodRun.STATUS_SUCCESS)) {
      return MSG_EOD_SETELAH_SETTLE;
    }
    if (cancelledLineIds(header, jejak) == null) {
      return MSG_SETTLE_TIDAK_PASTI;
    }
    return null;
  }

  private String alasanBddPengadaan(Long bddId) {
    TransaksiBdd header = bddRepository.findById(bddId).orElse(null);
    if (header == null) {
      return MSG_BDD_TIDAK_DITEMUKAN;
    }
    if (TransaksiAmorStatuses.REVERSED.equals(header.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    if (adaPostedBdd(header.getId())) {
      return MSG_EOD_AMORT;
    }
    if (!TransaksiAmorStatuses.AKTIF.equals(header.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    return null;
  }

  private void undoInventarisPengadaan(Long inventarisId) {
    TransaksiInventaris header = requireInventaris(inventarisId);
    for (TransaksiInventarisAmorLine line :
        inventarisAmorLineRepository.findByTransaksiInventarisIdOrderByNoBulanAsc(header.getId())) {
      if (AmorLineStatuses.PENDING.equals(line.getStatus())) {
        line.setStatus(AmorLineStatuses.CANCELLED);
        inventarisAmorLineRepository.save(line);
      }
    }
    header.setStatus(TransaksiAmorStatuses.REVERSED);
    header.touchUpdatedAt();
    inventarisRepository.save(header);
  }

  private void undoInventarisPenyelesaian(Long inventarisId) {
    TransaksiInventaris header = requireInventaris(inventarisId);
    InventarisPenyelesaianJejak jejak = liveJejak(header.getId());
    if (jejak == null) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JEJAK_SETTLE_HILANG);
    }
    List<Long> cancelled = cancelledLineIds(header, jejak);
    if (cancelled == null) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_SETTLE_TIDAK_PASTI);
    }
    Set<Long> restore = new LinkedHashSet<>(cancelled);
    for (TransaksiInventarisAmorLine line :
        inventarisAmorLineRepository.findByTransaksiInventarisIdOrderByNoBulanAsc(header.getId())) {
      if (line.getId() != null
          && restore.contains(line.getId())
          && AmorLineStatuses.CANCELLED.equals(line.getStatus())) {
        line.setStatus(AmorLineStatuses.PENDING);
        inventarisAmorLineRepository.save(line);
      }
    }
    header.setStatus(TransaksiAmorStatuses.AKTIF);
    header.setKeteranganPenyelesaian(null);
    header.setTanggalPenyelesaian(null);
    header.setSettlePair2JournalEntryId(null);
    header.setSettleSpecialJournalEntryId(null);
    header.setUserPenyelesaianId(null);
    header.touchUpdatedAt();
    inventarisRepository.save(header);
    if (jejak != null) {
      jejak.setReversed(true);
      penyelesaianJejakRepository.save(jejak);
    }
  }

  private void undoBddPengadaan(Long bddId) {
    TransaksiBdd header = requireBdd(bddId);
    for (TransaksiBddAmorLine line :
        bddAmorLineRepository.findByTransaksiBddIdOrderByNoBulanAsc(header.getId())) {
      if (AmorLineStatuses.PENDING.equals(line.getStatus())) {
        line.setStatus(AmorLineStatuses.CANCELLED);
        bddAmorLineRepository.save(line);
      }
    }
    header.setStatus(TransaksiAmorStatuses.REVERSED);
    header.touchUpdatedAt();
    bddRepository.save(header);
  }

  private List<JournalEntry> loadSettleJournals(Long inventarisId) {
    TransaksiInventaris header = inventarisRepository.findById(inventarisId).orElse(null);
    InventarisPenyelesaianJejak jejak = liveJejak(inventarisId);
    Long pair2Id =
        jejak != null
            ? jejak.getSettlePair2JournalEntryId()
            : header == null ? null : header.getSettlePair2JournalEntryId();
    Long specialId =
        jejak != null
            ? jejak.getSettleSpecialJournalEntryId()
            : header == null ? null : header.getSettleSpecialJournalEntryId();
    List<JournalEntry> loaded = new ArrayList<>();
    addJournal(loaded, pair2Id);
    addJournal(loaded, specialId);
    loaded.sort((a, b) -> Long.compare(a.getId(), b.getId()));
    return loaded;
  }

  private void addJournal(List<JournalEntry> loaded, Long journalId) {
    if (journalId == null) {
      return;
    }
    journalEntryRepository.findById(journalId).ifPresent(loaded::add);
  }

  /**
   * Null = tidak pasti. List kosong sah jika settle tidak membatalkan baris PENDING (semua sudah
   * POSTED EOD). Jejak wajib; data lama tanpa jejak ditolak.
   */
  private List<Long> cancelledLineIds(
      TransaksiInventaris header, InventarisPenyelesaianJejak jejak) {
    if (jejak == null) {
      return null;
    }
    return parseIds(jejak.getCancelledLineIds());
  }

  private Long pemilikPenyelesaian(
      TransaksiInventaris header, InventarisPenyelesaianJejak jejak, JournalEntry journal) {
    if (jejak != null && jejak.getUserId() != null) {
      return jejak.getUserId();
    }
    if (header.getUserPenyelesaianId() != null) {
      return header.getUserPenyelesaianId();
    }
    return journal == null ? null : journal.getCreatedByUserId();
  }

  private InventarisPenyelesaianJejak liveJejak(Long inventarisId) {
    return penyelesaianJejakRepository
        .findFirstByTransaksiInventarisIdAndReversedFalseOrderByIdDesc(inventarisId)
        .orElse(null);
  }

  private boolean adaPostedInventaris(Long inventarisId) {
    for (TransaksiInventarisAmorLine line :
        inventarisAmorLineRepository.findByTransaksiInventarisIdOrderByNoBulanAsc(inventarisId)) {
      if (AmorLineStatuses.POSTED.equals(line.getStatus())) {
        return true;
      }
    }
    return false;
  }

  private boolean adaPostedBdd(Long bddId) {
    for (TransaksiBddAmorLine line :
        bddAmorLineRepository.findByTransaksiBddIdOrderByNoBulanAsc(bddId)) {
      if (AmorLineStatuses.POSTED.equals(line.getStatus())) {
        return true;
      }
    }
    return false;
  }

  private TransaksiInventaris requireInventarisByNomor(String identifierRaw) {
    if (identifierRaw == null || identifierRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_IDENTIFIER_INVENTARIS);
    }
    String nomor = identifierRaw.trim().toUpperCase(Locale.ROOT);
    return inventarisRepository
        .findByNomorInventaris(nomor)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, MSG_INVENTARIS_TIDAK_DITEMUKAN));
  }

  private TransaksiInventaris requireInventaris(Long id) {
    return inventarisRepository
        .findById(id)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, MSG_INVENTARIS_TIDAK_DITEMUKAN));
  }

  private TransaksiBdd requireBdd(Long id) {
    return bddRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, MSG_BDD_TIDAK_DITEMUKAN));
  }

  private static Long parseBddId(String identifierRaw) {
    if (identifierRaw == null || identifierRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_IDENTIFIER_BDD);
    }
    String trimmed = identifierRaw.trim();
    if (trimmed.startsWith("#")) {
      trimmed = trimmed.substring(1).trim();
    }
    try {
      long id = Long.parseLong(trimmed);
      if (id < 1) {
        throw new NumberFormatException("id");
      }
      return id;
    } catch (NumberFormatException e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_IDENTIFIER_BDD);
    }
  }

  private static List<Long> parseIds(String raw) {
    List<Long> ids = new ArrayList<>();
    if (raw == null || raw.isBlank()) {
      return ids;
    }
    for (String part : raw.split(",")) {
      String token = part.trim();
      if (token.isEmpty()) {
        continue;
      }
      try {
        ids.add(Long.parseLong(token));
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return ids;
  }
}
