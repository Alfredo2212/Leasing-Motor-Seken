package com.motokredit.transaksi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanFoto;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.service.AgunanFileStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.repo.AgunanEodSnapshotRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.pembukuan.persediaan.domain.PersediaanConvertJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanMutasiJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanPengkinianJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanMutasiJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanPengkinianJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.web.dto.TransaksiReversalKandidatResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalKomplemenResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Undo komplemen persediaan. Reverse menunjuk posting/jurnal tertentu. Data lama tanpa jejak
 * hanya boleh jika state sebelum pasti; convert lama tanpa id agunan ditolak.
 */
@Service
public class TransaksiPersediaanReversalKomplemenService {

  public static final String MSG_TIDAK_DITEMUKAN = "Persediaan tidak ditemukan.";
  public static final String MSG_SUDAH_REVERSED =
      "Transaksi sudah di-reversal atau status tidak eligible.";
  public static final String MSG_HARGA_LAMA_HILANG =
      "Harga lama pengkinian tidak tersimpan; reversal ditolak.";
  public static final String MSG_BUKAN_TERAKHIR =
      "Tidak dapat di-reversal karena posting ini bukan yang terakhir pada unit.";
  public static final String MSG_FOTO_BERUBAH =
      "Pengkinian ini mengubah foto; foto tidak dapat dikembalikan dengan aman. Reverse ditolak.";
  public static final String MSG_FIELD_HILANG =
      "Jejak field pengkinian tidak lengkap; reversal ditolak.";
  public static final String MSG_MUTASI_BUKAN_TERAKHIR =
      "Tidak dapat di-reversal karena masih ada mutasi stok yang lebih baru. Reverse dulu mutasi terakhir.";
  public static final String MSG_MUTASI_TIDAK_PASTI =
      "State sebelum mutasi tidak dapat dipastikan; reversal ditolak.";
  public static final String MSG_CONVERT_TANPA_JEJAK =
      "Convert tidak menyimpan tautan unit ke agunan; agunan hasil convert tidak dapat ditemukan dengan pasti. Reverse ditolak.";
  public static final String MSG_UNIT_BUKAN_DIPINDAH =
      "Unit tidak berstatus dipindahkan ke agunan; reverse convert ditolak.";
  public static final String MSG_AGUNAN_HILANG =
      "Agunan hasil convert tidak ditemukan; reverse convert ditolak.";
  public static final String MSG_AGUNAN_DIPAKAI =
      "Tidak dapat di-reversal karena agunan hasil convert sudah dipakai atau diubah.";
  public static final String MSG_KONTRAK_BERUBAH =
      "Tidak dapat di-reversal karena kontrak convert sudah berubah.";
  public static final String MSG_PILIH_JURNAL =
      "Ditemukan lebih dari satu posting hari ini. Pilih jurnal yang akan di-reversal.";
  public static final String MSG_IDENTIFIER =
      "Identifier persediaan wajib diisi (id unit, atau id unit dan id jurnal).";

  private final TransaksiPersediaanRepository persediaanRepository;
  private final PersediaanPengkinianJejakRepository pengkinianRepository;
  private final PersediaanMutasiJejakRepository mutasiRepository;
  private final PersediaanConvertJejakRepository convertRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final JournalLineRepository journalLineRepository;
  private final OtorisasiRequestRepository otorisasiRequestRepository;
  private final TransaksiLedgerLokalLineRepository ledgerLineRepository;
  private final TransaksiLedgerLokalRepository ledgerRepository;
  private final PersediaanJualMenungguQuery jualMenungguQuery;
  private final AgunanRepository agunanRepository;
  private final AgunanFotoRepository agunanFotoRepository;
  private final AgunanFileStorageService agunanFileStorage;
  private final AgunanEodSnapshotRepository agunanEodSnapshotRepository;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final TransaksiReversalTurunanService turunanService;
  private final SystemDateService systemDateService;
  private final ObjectMapper objectMapper;

  public TransaksiPersediaanReversalKomplemenService(
      TransaksiPersediaanRepository persediaanRepository,
      PersediaanPengkinianJejakRepository pengkinianRepository,
      PersediaanMutasiJejakRepository mutasiRepository,
      PersediaanConvertJejakRepository convertRepository,
      JournalEntryRepository journalEntryRepository,
      JournalLineRepository journalLineRepository,
      OtorisasiRequestRepository otorisasiRequestRepository,
      TransaksiLedgerLokalLineRepository ledgerLineRepository,
      TransaksiLedgerLokalRepository ledgerRepository,
      PersediaanJualMenungguQuery jualMenungguQuery,
      AgunanRepository agunanRepository,
      AgunanFotoRepository agunanFotoRepository,
      AgunanFileStorageService agunanFileStorage,
      AgunanEodSnapshotRepository agunanEodSnapshotRepository,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      TransaksiReversalTurunanService turunanService,
      SystemDateService systemDateService,
      ObjectMapper objectMapper) {
    this.persediaanRepository = persediaanRepository;
    this.pengkinianRepository = pengkinianRepository;
    this.mutasiRepository = mutasiRepository;
    this.convertRepository = convertRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.journalLineRepository = journalLineRepository;
    this.otorisasiRequestRepository = otorisasiRequestRepository;
    this.ledgerLineRepository = ledgerLineRepository;
    this.ledgerRepository = ledgerRepository;
    this.jualMenungguQuery = jualMenungguQuery;
    this.agunanRepository = agunanRepository;
    this.agunanFotoRepository = agunanFotoRepository;
    this.agunanFileStorage = agunanFileStorage;
    this.agunanEodSnapshotRepository = agunanEodSnapshotRepository;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.turunanService = turunanService;
    this.systemDateService = systemDateService;
    this.objectMapper = objectMapper;
  }

  public static boolean isPersediaanSource(String sourceTable) {
    return TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN.equals(sourceTable)
        || TransaksiReversal.SRC_PERSEDIAAN_ADJUST.equals(sourceTable)
        || TransaksiReversal.SRC_PERSEDIAAN_CONVERT.equals(sourceTable)
        || TransaksiReversal.SRC_PERSEDIAAN_MUTASI.equals(sourceTable);
  }

  public static boolean isPersediaanJenis(String jenis) {
    return TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN.equals(jenis)
        || TransaksiReversal.JENIS_PERSEDIAAN_PENGKINIAN.equals(jenis)
        || TransaksiReversal.JENIS_PERSEDIAAN_CONVERT.equals(jenis)
        || TransaksiReversal.JENIS_PERSEDIAAN_MUTASI.equals(jenis);
  }

  @Transactional(readOnly = true)
  public PersediaanSource resolveJenis(String jenis, String identifierRaw) {
    ParsedId parsed = parseIdentifier(identifierRaw);
    return switch (jenis) {
      case TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN -> resolvePengadaan(parsed.persediaanId());
      case TransaksiReversal.JENIS_PERSEDIAAN_CONVERT -> resolveConvert(parsed.persediaanId());
      case TransaksiReversal.JENIS_PERSEDIAAN_PENGKINIAN ->
          resolvePengkinian(parsed.persediaanId(), parsed.journalEntryId());
      case TransaksiReversal.JENIS_PERSEDIAAN_MUTASI ->
          resolveMutasi(parsed.persediaanId(), parsed.journalEntryId());
      default ->
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Jenis transaksi tidak dapat di-reversal: " + jenis);
    };
  }

  @Transactional(readOnly = true)
  public PersediaanSource resolveBySource(String sourceTable, Long sourceId) {
    if (sourceId == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, MSG_TIDAK_DITEMUKAN);
    }
    if (TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN.equals(sourceTable)) {
      return resolvePengadaan(sourceId);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_ADJUST.equals(sourceTable)) {
      PersediaanPengkinianJejak jejak =
          pengkinianRepository
              .findById(sourceId)
              .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, MSG_HARGA_LAMA_HILANG));
      return sourceFromPengkinian(jejak);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_MUTASI.equals(sourceTable)) {
      PersediaanMutasiJejak jejak =
          mutasiRepository
              .findById(sourceId)
              .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, MSG_MUTASI_TIDAK_PASTI));
      return sourceFromMutasi(jejak);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_CONVERT.equals(sourceTable)) {
      var jejak = convertRepository.findById(sourceId);
      if (jejak.isPresent()) {
        return sourceFromConvert(jejak.get());
      }
      return resolveConvert(sourceId);
    }
    throw new ApiException(HttpStatus.NOT_FOUND, MSG_TIDAK_DITEMUKAN);
  }

  @Transactional(readOnly = true)
  public String alasanTidakDapatDiundo(String sourceTable, Long sourceId) {
    if (TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN.equals(sourceTable)) {
      return alasanPengadaan(sourceId);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_ADJUST.equals(sourceTable)) {
      return alasanPengkinian(sourceId);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_MUTASI.equals(sourceTable)) {
      return alasanMutasi(sourceId);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_CONVERT.equals(sourceTable)) {
      return alasanConvert(sourceId);
    }
    return null;
  }

  @Transactional
  public void undo(String sourceTable, Long sourceId) {
    String alasan = alasanTidakDapatDiundo(sourceTable, sourceId);
    if (alasan != null) {
      throw new ApiException(HttpStatus.CONFLICT, alasan);
    }
    if (TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN.equals(sourceTable)) {
      undoPengadaan(sourceId);
      return;
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_ADJUST.equals(sourceTable)) {
      undoPengkinian(sourceId);
      return;
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_MUTASI.equals(sourceTable)) {
      undoMutasi(sourceId);
      return;
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_CONVERT.equals(sourceTable)) {
      undoConvert(sourceId);
      return;
    }
    throw new ApiException(HttpStatus.CONFLICT, "Jenis sumber reversal tidak dikenali: " + sourceTable);
  }

  @Transactional(readOnly = true)
  public List<TransaksiReversalKandidatResponse> listKandidat(
      String jenis, String identifierRaw, Long loginUserId) {
    if (identifierRaw == null || identifierRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_IDENTIFIER);
    }
    ParsedId parsed;
    try {
      parsed = parseIdentifier(identifierRaw);
    } catch (ApiException ex) {
      return List.of();
    }
    LocalDate hariIni = systemDateService.current();
    List<TransaksiReversalKandidatResponse> out = new ArrayList<>();
    if (TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN.equals(jenis)) {
      PersediaanSource src = resolvePengadaan(parsed.persediaanId());
      if (milikHariIni(src.userId(), src.tanggal(), loginUserId, hariIni)) {
        out.add(kandidatOf(src));
      }
      return out;
    }
    if (TransaksiReversal.JENIS_PERSEDIAAN_CONVERT.equals(jenis)) {
      PersediaanSource src = resolveConvert(parsed.persediaanId());
      if (milikHariIni(src.userId(), src.tanggal(), loginUserId, hariIni)) {
        out.add(kandidatOf(src));
      }
      return out;
    }
    if (TransaksiReversal.JENIS_PERSEDIAAN_PENGKINIAN.equals(jenis)) {
      requireUnit(parsed.persediaanId());
      for (PersediaanPengkinianJejak row :
          safe(pengkinianRepository.findByPersediaanIdOrderByIdAsc(parsed.persediaanId()))) {
        if (row.getJournalEntryId() == null || !hariIni.equals(row.getTanggal())) {
          continue;
        }
        if (loginUserId != null && !loginUserId.equals(row.getUserId())) {
          continue;
        }
        if (parsed.journalEntryId() != null
            && !parsed.journalEntryId().equals(row.getJournalEntryId())) {
          continue;
        }
        out.add(kandidatOf(sourceFromPengkinian(row)));
      }
      return out;
    }
    if (TransaksiReversal.JENIS_PERSEDIAAN_MUTASI.equals(jenis)) {
      requireUnit(parsed.persediaanId());
      for (PersediaanMutasiJejak row :
          safe(mutasiRepository.findByPersediaanIdOrderByIdAsc(parsed.persediaanId()))) {
        if (!hariIni.equals(row.getTanggal())) {
          continue;
        }
        if (loginUserId != null && !loginUserId.equals(row.getUserId())) {
          continue;
        }
        if (parsed.journalEntryId() != null
            && !parsed.journalEntryId().equals(row.getJournalEntryId())) {
          continue;
        }
        out.add(kandidatOf(sourceFromMutasi(row)));
      }
      return out;
    }
    return out;
  }

  @Transactional(readOnly = true)
  public List<TransaksiReversalKomplemenResponse> previewKomplemen(String sourceTable, Long sourceId) {
    List<TransaksiReversalKomplemenResponse> out = new ArrayList<>();
    if (sourceTable == null || sourceId == null) {
      return out;
    }
    if (TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN.equals(sourceTable)) {
      TransaksiPersediaan unit = persediaanRepository.findById(sourceId).orElse(null);
      if (unit != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Status unit #" + unit.getId(), unit.getStatus(), PersediaanStatus.REVERSED));
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Stok aktif", "tampil sebagai stok", "tidak tampil sebagai stok aktif"));
      }
      return out;
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_ADJUST.equals(sourceTable)) {
      PersediaanPengkinianJejak jejak = pengkinianRepository.findById(sourceId).orElse(null);
      if (jejak != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Harga unit #" + jejak.getPersediaanId(),
                money(jejak.getHargaBaru()),
                money(jejak.getHargaLama())));
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Jejak pengkinian", jejak.isReversed() ? "REVERSED" : "POSTED", "REVERSED"));
      }
      return out;
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_MUTASI.equals(sourceTable)) {
      PersediaanMutasiJejak jejak = mutasiRepository.findById(sourceId).orElse(null);
      if (jejak != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Kuantitas unit #" + jejak.getPersediaanId(),
                jejak.getQtySesudah() == null ? "-" : String.valueOf(jejak.getQtySesudah()),
                jejak.getQtySebelum() == null ? "-" : String.valueOf(jejak.getQtySebelum())));
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Harga unit #" + jejak.getPersediaanId(),
                money(jejak.getHargaSesudah()),
                money(jejak.getHargaSebelum())));
      }
      return out;
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_CONVERT.equals(sourceTable)) {
      PersediaanConvertJejak jejak = convertRepository.findById(sourceId).orElse(null);
      Long unitId = jejak != null ? jejak.getPersediaanId() : sourceId;
      TransaksiPersediaan unit = persediaanRepository.findById(unitId).orElse(null);
      if (unit != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Status unit #" + unit.getId(), unit.getStatus(), PersediaanStatus.AKTIF));
      }
      if (jejak != null && jejak.getAgunanId() != null) {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Agunan hasil convert #" + jejak.getAgunanId(), "COMPLETE", "dibatalkan"));
      }
      if (jejak != null && jejak.isJalurTitipan() && jejak.getLoanContractId() != null) {
        ContractBalance bal = balanceRepository.findById(jejak.getLoanContractId()).orElse(null);
        String now = bal == null ? "-" : money(bal.getSaldoTitipan());
        String after =
            bal == null || jejak.getHarga() == null
                ? "-"
                : money(nz(bal.getSaldoTitipan()).add(jejak.getHarga()));
        out.add(new TransaksiReversalKomplemenResponse("Saldo titipan kontrak", now, after));
      }
    }
    return out;
  }

  private static boolean milikHariIni(
      Long userId, LocalDate tanggal, Long loginUserId, LocalDate hariIni) {
    if (loginUserId != null && (userId == null || !loginUserId.equals(userId))) {
      return false;
    }
    return tanggal != null && tanggal.equals(hariIni);
  }

  private static TransaksiReversalKandidatResponse kandidatOf(PersediaanSource src) {
    return new TransaksiReversalKandidatResponse(
        src.jenis(),
        src.identifier(),
        src.keterangan(),
        src.tanggal(),
        src.nominal(),
        src.sourceId(),
        src.journalEntryId(),
        src.status());
  }

  private static String money(BigDecimal value) {
    return value == null ? "-" : value.toPlainString();
  }

  private static BigDecimal nz(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  @Transactional(readOnly = true)
  public List<JournalEntry> loadJournals(String sourceTable, Long sourceId) {
    if (TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN.equals(sourceTable)) {
      return journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
          JournalEventTypes.SRC_TRANSAKSI_PERSEDIAAN, sourceId);
    }
    Long journalId = journalIdOf(sourceTable, sourceId);
    if (journalId == null) {
      return List.of();
    }
    return journalEntryRepository.findById(journalId).map(List::of).orElse(List.of());
  }

  private PersediaanSource resolvePengadaan(Long persediaanId) {
    TransaksiPersediaan unit = requireUnit(persediaanId);
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_PERSEDIAAN, unit.getId());
    JournalEntry journal = journals.isEmpty() ? null : journals.get(0);
    String status =
        PersediaanStatus.REVERSED.equals(unit.getStatus())
            ? "REVERSED"
            : "POSTED";
    LocalDate tanggal = journal != null ? journal.getBusinessDate() : unit.getTanggalSet();
    BigDecimal nominal = journal != null ? nominalJurnal(journal) : unit.getHarga();
    return new PersediaanSource(
        TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN,
        unit.getId(),
        TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN,
        "#" + unit.getId(),
        unit.getUserTransaksiId(),
        status,
        tanggal,
        nominal,
        "Persediaan — pengadaan",
        null,
        unit.getCreatedAt(),
        journal == null ? unit.getJournalEntryId() : journal.getId());
  }

  private PersediaanSource resolvePengkinian(Long persediaanId, Long journalEntryId) {
    requireUnit(persediaanId);
    PersediaanPengkinianJejak jejak = pilihPengkinian(persediaanId, journalEntryId);
    if (jejak == null) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_HARGA_LAMA_HILANG);
    }
    return sourceFromPengkinian(jejak);
  }

  private PersediaanSource resolveMutasi(Long persediaanId, Long journalEntryId) {
    requireUnit(persediaanId);
    PersediaanMutasiJejak jejak = pilihMutasi(persediaanId, journalEntryId);
    if (jejak == null) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_MUTASI_TIDAK_PASTI);
    }
    return sourceFromMutasi(jejak);
  }

  private PersediaanSource resolveConvert(Long persediaanId) {
    TransaksiPersediaan unit = requireUnit(persediaanId);
    PersediaanConvertJejak jejak =
        convertRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(persediaanId).orElse(null);
    if (jejak != null) {
      return sourceFromConvert(jejak);
    }
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_PERSEDIAAN_CONVERT, unit.getId());
    JournalEntry journal = journals.isEmpty() ? null : journals.get(journals.size() - 1);
    String status =
        PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(unit.getStatus()) ? "POSTED" : unit.getStatus();
    return new PersediaanSource(
        TransaksiReversal.SRC_PERSEDIAAN_CONVERT,
        unit.getId(),
        TransaksiReversal.JENIS_PERSEDIAAN_CONVERT,
        "#" + unit.getId(),
        journal == null ? null : journal.getCreatedByUserId(),
        status,
        journal == null ? null : journal.getBusinessDate(),
        unit.getHarga(),
        "Persediaan — convert agunan",
        journal == null ? null : journal.getLoanContractId(),
        unit.getUpdatedAt(),
        journal == null ? null : journal.getId());
  }

  private PersediaanSource sourceFromPengkinian(PersediaanPengkinianJejak jejak) {
    JournalEntry journal = journalOf(jejak.getJournalEntryId());
    BigDecimal nominal =
        journal != null
            ? nominalJurnal(journal)
            : delta(jejak.getHargaLama(), jejak.getHargaBaru());
    return new PersediaanSource(
        TransaksiReversal.SRC_PERSEDIAAN_ADJUST,
        jejak.getId(),
        TransaksiReversal.JENIS_PERSEDIAAN_PENGKINIAN,
        "#" + jejak.getPersediaanId() + " / jurnal " + jejak.getJournalEntryId(),
        jejak.getUserId(),
        jejak.isReversed() || jejak.getJournalEntryId() == null ? "REVERSED" : "POSTED",
        journal != null ? journal.getBusinessDate() : jejak.getTanggal(),
        nominal,
        "Persediaan — pengkinian harga",
        null,
        jejak.getCreatedAt(),
        jejak.getJournalEntryId());
  }

  private PersediaanSource sourceFromMutasi(PersediaanMutasiJejak jejak) {
    JournalEntry journal = journalOf(jejak.getJournalEntryId());
    return new PersediaanSource(
        TransaksiReversal.SRC_PERSEDIAAN_MUTASI,
        jejak.getId(),
        TransaksiReversal.JENIS_PERSEDIAAN_MUTASI,
        "#" + jejak.getPersediaanId() + " / jurnal " + jejak.getJournalEntryId(),
        jejak.getUserId(),
        jejak.isReversed() ? "REVERSED" : "POSTED",
        journal != null ? journal.getBusinessDate() : jejak.getTanggal(),
        jejak.getHargaTotal(),
        "Persediaan — tambah/jual stok",
        null,
        jejak.getCreatedAt(),
        jejak.getJournalEntryId());
  }

  private PersediaanSource sourceFromConvert(PersediaanConvertJejak jejak) {
    JournalEntry journal = journalOf(jejak.getJournalEntryId());
    return new PersediaanSource(
        TransaksiReversal.SRC_PERSEDIAAN_CONVERT,
        jejak.getId(),
        TransaksiReversal.JENIS_PERSEDIAAN_CONVERT,
        "#" + jejak.getPersediaanId(),
        jejak.getUserId(),
        jejak.isReversed() ? "REVERSED" : "POSTED",
        journal != null ? journal.getBusinessDate() : jejak.getTanggal(),
        jejak.getHarga(),
        "Persediaan — convert agunan",
        jejak.getLoanContractId(),
        jejak.getCreatedAt(),
        jejak.getJournalEntryId());
  }

  private String alasanPengadaan(Long persediaanId) {
    TransaksiPersediaan unit = persediaanRepository.findById(persediaanId).orElse(null);
    if (unit == null) {
      return MSG_TIDAK_DITEMUKAN;
    }
    if (PersediaanStatus.REVERSED.equals(unit.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    List<String> turunan = new ArrayList<>();
    if (aktivitasHidup(
        pengkinianRepository.findByPersediaanIdOrderByIdAsc(persediaanId).stream()
            .anyMatch(j -> !j.isReversed()),
        !pengkinianRepository.findByPersediaanIdOrderByIdAsc(persediaanId).isEmpty(),
        JournalEventTypes.SRC_PERSEDIAAN_ADJUST,
        persediaanId)) {
      turunan.add("Pengkinian harga (#" + persediaanId + ")");
    }
    if (PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(unit.getStatus())
        || aktivitasHidup(
            convertRepository.existsByPersediaanIdAndReversedFalse(persediaanId),
            !convertRepository.findByPersediaanIdOrderByIdDesc(persediaanId).isEmpty(),
            JournalEventTypes.SRC_PERSEDIAAN_CONVERT,
            persediaanId)) {
      turunan.add("Convert persediaan ke agunan (#" + persediaanId + ")");
    }
    if (PersediaanStatus.TERJUAL.equals(unit.getStatus()) || adaJualLedgerHidup(persediaanId)) {
      turunan.add("Jual kendaraan via Ledger (#" + persediaanId + ")");
    }
    if (aktivitasHidup(
        mutasiRepository.existsByPersediaanIdAndReversedFalse(persediaanId),
        !mutasiRepository.findByPersediaanIdOrderByIdAsc(persediaanId).isEmpty(),
        JournalEventTypes.SRC_PERSEDIAAN_MUTASI,
        persediaanId)) {
      turunan.add("Mutasi stok (#" + persediaanId + ")");
    }
    if (otorisasiRequestRepository.existsByPersediaanIdAndJenisAndStatus(
        persediaanId, HakOtorisasiCodes.OTOR_PERSEDIAAN, OtorisasiRequestStatus.MENUNGGU)) {
      turunan.add("Otorisasi persediaan menunggu (#" + persediaanId + ")");
    }
    if (jualMenungguQuery.isJualMenunggu(persediaanId, null)) {
      turunan.add("Jual Ledger menunggu (#" + persediaanId + ")");
    }
    if (!turunan.isEmpty()) {
      return TransaksiReversalTurunanService.MSG_PREFIX
          + String.join(", ", turunan)
          + TransaksiReversalTurunanService.MSG_SUFFIX;
    }
    if (!PersediaanStatus.AKTIF.equals(unit.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    return null;
  }

  private String alasanPengkinian(Long jejakId) {
    PersediaanPengkinianJejak jejak = pengkinianRepository.findById(jejakId).orElse(null);
    if (jejak == null || jejak.getHargaLama() == null || jejak.getJournalEntryId() == null) {
      return MSG_HARGA_LAMA_HILANG;
    }
    if (jejak.isReversed()) {
      return MSG_SUDAH_REVERSED;
    }
    TransaksiPersediaan unit = persediaanRepository.findById(jejak.getPersediaanId()).orElse(null);
    if (unit != null && PersediaanStatus.TERJUAL.equals(unit.getStatus())) {
      return TransaksiReversalTurunanService.MSG_PREFIX
          + "Jual kendaraan via Ledger (#"
          + unit.getId()
          + ")"
          + TransaksiReversalTurunanService.MSG_SUFFIX;
    }
    if (unit == null || !PersediaanStatus.AKTIF.equals(unit.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    PersediaanPengkinianJejak terakhir =
        pengkinianRepository
            .findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(jejak.getPersediaanId())
            .orElse(null);
    if (terakhir == null || !jejak.getId().equals(terakhir.getId())) {
      return MSG_BUKAN_TERAKHIR;
    }
    if (adaAktivitasSetelahPengkinian(jejak)) {
      return MSG_BUKAN_TERAKHIR;
    }
    if (jejak.isFotoBerubah()) {
      return MSG_FOTO_BERUBAH;
    }
    if (unit.getHarga() == null
        || jejak.getHargaBaru() == null
        || unit.getHarga().compareTo(jejak.getHargaBaru()) != 0) {
      return MSG_BUKAN_TERAKHIR;
    }
    if (!fieldJsonValid(jejak.getFieldSebelumJson())) {
      return MSG_FIELD_HILANG;
    }
    return null;
  }

  private String alasanMutasi(Long jejakId) {
    PersediaanMutasiJejak jejak = mutasiRepository.findById(jejakId).orElse(null);
    if (jejak == null
        || jejak.getQtySebelum() == null
        || jejak.getHargaSebelum() == null
        || jejak.getJournalEntryId() == null) {
      return MSG_MUTASI_TIDAK_PASTI;
    }
    if (jejak.isReversed()) {
      return MSG_SUDAH_REVERSED;
    }
    TransaksiPersediaan unit = persediaanRepository.findById(jejak.getPersediaanId()).orElse(null);
    if (unit == null || !PersediaanStatus.AKTIF.equals(unit.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    PersediaanMutasiJejak terakhir =
        mutasiRepository
            .findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(jejak.getPersediaanId())
            .orElse(null);
    if (terakhir == null || !jejak.getId().equals(terakhir.getId())) {
      return MSG_MUTASI_BUKAN_TERAKHIR;
    }
    if (adaPengkinianHargaHidupSetelah(jejak)) {
      return TransaksiReversalTurunanService.MSG_PREFIX
          + "Pengkinian harga (#"
          + jejak.getPersediaanId()
          + ")"
          + TransaksiReversalTurunanService.MSG_SUFFIX;
    }
    if (!samaQtyHarga(unit, jejak.getQtySesudah(), jejak.getHargaSesudah())) {
      return MSG_MUTASI_TIDAK_PASTI;
    }
    return null;
  }

  private String alasanConvert(Long sourceId) {
    PersediaanConvertJejak jejak = convertRepository.findById(sourceId).orElse(null);
    if (jejak == null) {
      return MSG_CONVERT_TANPA_JEJAK;
    }
    if (jejak.isReversed()) {
      return MSG_SUDAH_REVERSED;
    }
    if (jejak.getAgunanId() == null || jejak.getJournalEntryId() == null) {
      return MSG_CONVERT_TANPA_JEJAK;
    }
    TransaksiPersediaan unit = persediaanRepository.findById(jejak.getPersediaanId()).orElse(null);
    if (unit == null) {
      return MSG_TIDAK_DITEMUKAN;
    }
    if (!PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(unit.getStatus())) {
      return MSG_UNIT_BUKAN_DIPINDAH;
    }
    Agunan agunan = agunanRepository.findById(jejak.getAgunanId()).orElse(null);
    if (agunan == null) {
      return MSG_AGUNAN_HILANG;
    }
    if (!AgunanStatus.COMPLETE.equals(agunan.getStatus())
        || agunan.getLoanContractId() == null
        || !agunan.getLoanContractId().equals(jejak.getLoanContractId())) {
      return MSG_AGUNAN_DIPAKAI;
    }
    if (agunanBerubahSetelahConvert(agunan, jejak) || agunanDipakai(agunan.getId())) {
      return MSG_AGUNAN_DIPAKAI;
    }
    LoanContract loan = loanContractRepository.findById(jejak.getLoanContractId()).orElse(null);
    if (loan == null || !LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      return MSG_KONTRAK_BERUBAH;
    }
    if (jejak.isJalurTitipan()) {
      String titipan = turunanService.alasanTitipanSetelah(jejak.getLoanContractId(), jejak.getCreatedAt());
      if (titipan != null) {
        return titipan;
      }
    }
    return null;
  }

  private void undoPengadaan(Long persediaanId) {
    TransaksiPersediaan unit = requireUnit(persediaanId);
    unit.setStatus(PersediaanStatus.REVERSED);
    unit.touchUpdatedAt();
    persediaanRepository.save(unit);
  }

  private void undoPengkinian(Long jejakId) {
    PersediaanPengkinianJejak jejak =
        pengkinianRepository
            .findById(jejakId)
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_HARGA_LAMA_HILANG));
    TransaksiPersediaan unit = requireUnit(jejak.getPersediaanId());
    unit.setHarga(jejak.getHargaLama());
    restoreFields(unit, jejak.getFieldSebelumJson());
    unit.touchUpdatedAt();
    persediaanRepository.save(unit);
    jejak.setReversed(true);
    pengkinianRepository.save(jejak);
  }

  private void undoMutasi(Long jejakId) {
    PersediaanMutasiJejak jejak =
        mutasiRepository
            .findById(jejakId)
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_MUTASI_TIDAK_PASTI));
    TransaksiPersediaan unit = requireUnit(jejak.getPersediaanId());
    unit.setKuantitas(jejak.getQtySebelum());
    unit.setHarga(jejak.getHargaSebelum());
    unit.touchUpdatedAt();
    persediaanRepository.save(unit);
    jejak.setReversed(true);
    mutasiRepository.save(jejak);
  }

  private void undoConvert(Long jejakId) {
    PersediaanConvertJejak jejak =
        convertRepository
            .findById(jejakId)
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_CONVERT_TANPA_JEJAK));
    if (jejak.isJalurTitipan()) {
      ContractBalance bal =
          balanceRepository
              .findById(jejak.getLoanContractId())
              .orElseThrow(
                  () -> new ApiException(HttpStatus.CONFLICT, "Saldo kontrak tidak ditemukan."));
      bal.setSaldoTitipan(bal.getSaldoTitipan().add(jejak.getHarga()));
      bal.touchUpdatedAt();
      balanceRepository.save(bal);
    }
    Long agunanId = jejak.getAgunanId();
    jejak.setAgunanId(null);
    jejak.setReversed(true);
    convertRepository.save(jejak);
    hapusAgunan(agunanId);
    TransaksiPersediaan unit = requireUnit(jejak.getPersediaanId());
    unit.setStatus(PersediaanStatus.AKTIF);
    unit.touchUpdatedAt();
    persediaanRepository.save(unit);
  }

  private void hapusAgunan(Long agunanId) {
    if (agunanId == null) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_AGUNAN_HILANG);
    }
    for (AgunanFoto foto : agunanFotoRepository.findByAgunanIdOrderByUrutanAscIdAsc(agunanId)) {
      agunanFileStorage.deleteFotoFile(foto.getFilePath());
      agunanFotoRepository.delete(foto);
    }
    agunanRepository.deleteById(agunanId);
  }

  private boolean adaAktivitasSetelahPengkinian(PersediaanPengkinianJejak jejak) {
    Long unitId = jejak.getPersediaanId();
    if (adaMutasiHidupSejak(unitId, jejak.getCreatedAt())
        || convertRepository.existsByPersediaanIdAndReversedFalse(unitId)) {
      return true;
    }
    TransaksiPersediaan unit = persediaanRepository.findById(unitId).orElse(null);
    if (unit != null
        && (PersediaanStatus.TERJUAL.equals(unit.getStatus())
            || PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(unit.getStatus()))) {
      return true;
    }
    return adaJualLedgerHidup(unitId);
  }

  /** Waktu sama atau kosong berarti urutan tidak pasti, jadi tetap memblokir. */
  private boolean adaMutasiHidupSejak(Long unitId, Instant waktu) {
    return safe(mutasiRepository.findByPersediaanIdOrderByIdAsc(unitId)).stream()
        .filter(m -> !m.isReversed())
        .anyMatch(
            m -> waktu == null || m.getCreatedAt() == null || !m.getCreatedAt().isBefore(waktu));
  }

  /** Pengkinian tanpa jurnal (tanpa perubahan harga) tidak dihitung. */
  private boolean adaPengkinianHargaHidupSetelah(PersediaanMutasiJejak jejak) {
    Instant waktu = jejak.getCreatedAt();
    return safe(pengkinianRepository.findByPersediaanIdOrderByIdAsc(jejak.getPersediaanId())).stream()
        .filter(p -> !p.isReversed() && p.getJournalEntryId() != null)
        .anyMatch(
            p -> waktu == null || p.getCreatedAt() == null || p.getCreatedAt().isAfter(waktu));
  }

  private boolean adaJualLedgerHidup(Long persediaanId) {
    for (TransaksiLedgerLokalLine line : safe(ledgerLineRepository.findByPersediaanId(persediaanId))) {
      TransaksiLedgerLokal ledger = ledgerRepository.findById(line.getLedgerId()).orElse(null);
      if (ledger != null && TransaksiLedgerLokal.STATUS_POSTED.equals(ledger.getStatus())) {
        return true;
      }
    }
    return false;
  }

  /**
   * Jejak hidup memblokir. Jurnal lama tanpa jejak juga memblokir. Jurnal yang jejaknya sudah
   * di-reverse tidak memblokir.
   */
  private boolean aktivitasHidup(
      boolean jejakHidup, boolean adaJejak, String sourceType, Long persediaanId) {
    if (jejakHidup) {
      return true;
    }
    return !adaJejak && adaJurnal(sourceType, persediaanId);
  }

  private boolean adaJurnal(String sourceType, Long persediaanId) {
    List<JournalEntry> rows =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceType, persediaanId);
    return rows != null && !rows.isEmpty();
  }

  private boolean agunanDipakai(Long agunanId) {
    return otorisasiRequestRepository.existsByAgunanId(agunanId)
        || agunanEodSnapshotRepository.existsByAgunanId(agunanId);
  }

  private static boolean agunanBerubahSetelahConvert(Agunan agunan, PersediaanConvertJejak jejak) {
    if (agunan.getUpdatedAt() == null || jejak.getCreatedAt() == null) {
      return true;
    }
    return agunan.getUpdatedAt().isAfter(jejak.getCreatedAt().plusSeconds(2));
  }

  private void restoreFields(TransaksiPersediaan unit, String json) {
    if (json == null || json.isBlank()) {
      return;
    }
    try {
      JsonNode root = objectMapper.readTree(json);
      Iterator<String> names = root.fieldNames();
      while (names.hasNext()) {
        String field = names.next();
        applyScalar(unit, field, root.path(field).asText(""));
      }
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_FIELD_HILANG);
    }
  }

  private boolean fieldJsonValid(String json) {
    if (json == null || json.isBlank()) {
      return true;
    }
    try {
      objectMapper.readTree(json);
      return true;
    } catch (Exception ex) {
      return false;
    }
  }

  private static void applyScalar(TransaksiPersediaan live, String field, String sebelum) {
    if (field == null || field.isBlank()) {
      return;
    }
    switch (field) {
      case "nama" -> live.setNama(blankToNull(sebelum));
      case "kuantitas" ->
          live.setKuantitas(sebelum == null || sebelum.isBlank() ? null : Integer.valueOf(sebelum));
      case "keterangan" -> live.setKeterangan(blankToNull(sebelum));
      case "jenisKendaraan" -> live.setJenisKendaraan(blankToNull(sebelum));
      case "merk" -> live.setMerk(blankToNull(sebelum));
      case "tipe" -> live.setTipe(blankToNull(sebelum));
      case "tahunPembuatan" ->
          live.setTahunPembuatan(
              sebelum == null || sebelum.isBlank() ? null : Integer.valueOf(sebelum));
      case "nomorPolisi" -> live.setNomorPolisi(blankToNull(sebelum));
      case "nomorMesin" -> live.setNomorMesin(blankToNull(sebelum));
      case "nomorRangka" -> live.setNomorRangka(blankToNull(sebelum));
      case "warna" -> live.setWarna(blankToNull(sebelum));
      case "stnkNomor" -> live.setStnkNomor(blankToNull(sebelum));
      case "stnkBerlakuMulai" -> live.setStnkBerlakuMulai(parseDate(sebelum));
      case "stnkBerlakuSampai" -> live.setStnkBerlakuSampai(parseDate(sebelum));
      case "bpkbAtasNama" -> live.setBpkbAtasNama(blankToNull(sebelum));
      case "bpkbNomor" -> live.setBpkbNomor(blankToNull(sebelum));
      case "bpkbTanggalDikeluarkan" -> live.setBpkbTanggalDikeluarkan(parseDate(sebelum));
      case "bpkbPemilik" -> live.setBpkbPemilik(blankToNull(sebelum));
      default -> {
        // abaikan field tak dikenal
      }
    }
  }

  private PersediaanPengkinianJejak pilihPengkinian(Long persediaanId, Long journalEntryId) {
    if (journalEntryId != null) {
      PersediaanPengkinianJejak jejak =
          pengkinianRepository.findByJournalEntryId(journalEntryId).orElse(null);
      if (jejak == null || !persediaanId.equals(jejak.getPersediaanId())) {
        return null;
      }
      return jejak;
    }
    List<PersediaanPengkinianJejak> kandidat = new ArrayList<>();
    LocalDate hariIni = systemDateService.current();
    for (PersediaanPengkinianJejak row : safe(pengkinianRepository.findByPersediaanIdOrderByIdAsc(persediaanId))) {
      if (!row.isReversed()
          && row.getJournalEntryId() != null
          && hariIni.equals(row.getTanggal())) {
        kandidat.add(row);
      }
    }
    if (kandidat.size() > 1) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PILIH_JURNAL);
    }
    return kandidat.isEmpty() ? null : kandidat.get(0);
  }

  private PersediaanMutasiJejak pilihMutasi(Long persediaanId, Long journalEntryId) {
    if (journalEntryId != null) {
      PersediaanMutasiJejak jejak = mutasiRepository.findByJournalEntryId(journalEntryId).orElse(null);
      if (jejak == null || !persediaanId.equals(jejak.getPersediaanId())) {
        return null;
      }
      return jejak;
    }
    List<PersediaanMutasiJejak> kandidat = new ArrayList<>();
    LocalDate hariIni = systemDateService.current();
    for (PersediaanMutasiJejak row : safe(mutasiRepository.findByPersediaanIdOrderByIdAsc(persediaanId))) {
      if (!row.isReversed() && hariIni.equals(row.getTanggal())) {
        kandidat.add(row);
      }
    }
    if (kandidat.size() > 1) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PILIH_JURNAL);
    }
    return kandidat.isEmpty() ? null : kandidat.get(0);
  }

  private Long journalIdOf(String sourceTable, Long sourceId) {
    if (TransaksiReversal.SRC_PERSEDIAAN_ADJUST.equals(sourceTable)) {
      return pengkinianRepository.findById(sourceId).map(PersediaanPengkinianJejak::getJournalEntryId).orElse(null);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_MUTASI.equals(sourceTable)) {
      return mutasiRepository.findById(sourceId).map(PersediaanMutasiJejak::getJournalEntryId).orElse(null);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_CONVERT.equals(sourceTable)) {
      return convertRepository.findById(sourceId).map(PersediaanConvertJejak::getJournalEntryId).orElse(null);
    }
    return null;
  }

  private JournalEntry journalOf(Long journalEntryId) {
    if (journalEntryId == null) {
      return null;
    }
    return journalEntryRepository.findById(journalEntryId).orElse(null);
  }

  private BigDecimal nominalJurnal(JournalEntry journal) {
    BigDecimal sum = BigDecimal.ZERO;
    for (JournalLine line :
        journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(journal.getId())) {
      if (JournalLine.SIDE_DEBET.equals(line.getSide()) && line.getNominal() != null) {
        sum = sum.add(line.getNominal());
      }
    }
    return sum;
  }

  private static BigDecimal delta(BigDecimal lama, BigDecimal baru) {
    if (lama == null || baru == null) {
      return BigDecimal.ZERO;
    }
    return baru.subtract(lama).abs();
  }

  private static boolean samaQtyHarga(TransaksiPersediaan unit, Integer qty, BigDecimal harga) {
    if (qty == null || harga == null || unit.getKuantitas() == null || unit.getHarga() == null) {
      return false;
    }
    return qty.equals(unit.getKuantitas()) && harga.compareTo(unit.getHarga()) == 0;
  }

  private TransaksiPersediaan requireUnit(Long id) {
    return persediaanRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, MSG_TIDAK_DITEMUKAN));
  }

  private ParsedId parseIdentifier(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_IDENTIFIER);
    }
    String trimmed = raw.trim();
    if (trimmed.startsWith("#")) {
      trimmed = trimmed.substring(1).trim();
    }
    String unitPart = trimmed;
    Long journalId = null;
    int sep = indexSeparator(trimmed);
    if (sep >= 0) {
      unitPart = trimmed.substring(0, sep).trim();
      String journalPart = trimmed.substring(sep + 1).trim();
      if (journalPart.toLowerCase(Locale.ROOT).startsWith("jurnal")) {
        journalPart = journalPart.substring("jurnal".length()).trim();
      }
      journalId = parseLong(journalPart);
    }
    return new ParsedId(parseLong(unitPart), journalId);
  }

  private static int indexSeparator(String raw) {
    int colon = raw.indexOf(':');
    int slash = raw.indexOf('/');
    if (colon < 0) {
      return slash;
    }
    if (slash < 0) {
      return colon;
    }
    return Math.min(colon, slash);
  }

  private static Long parseLong(String raw) {
    if (raw == null || raw.isBlank() || !raw.chars().allMatch(Character::isDigit)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_IDENTIFIER);
    }
    try {
      return Long.parseLong(raw);
    } catch (NumberFormatException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_IDENTIFIER);
    }
  }

  private static String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private static LocalDate parseDate(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    return LocalDate.parse(raw.trim());
  }

  private static <T> List<T> safe(List<T> rows) {
    return rows == null ? List.of() : rows;
  }

  private record ParsedId(Long persediaanId, Long journalEntryId) {}

  public record PersediaanSource(
      String sourceTable,
      Long sourceId,
      String jenis,
      String identifier,
      Long userId,
      String status,
      LocalDate tanggal,
      BigDecimal nominal,
      String keterangan,
      Long loanContractId,
      Instant createdAt,
      Long journalEntryId) {}
}
