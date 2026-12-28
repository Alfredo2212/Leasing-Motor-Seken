package com.motokredit.pembukuan.rincianaba.service;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaDepositoPerpanjangan;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.repo.RincianAbaDepositoPerpanjanganRepository;
import com.motokredit.pembukuan.rincianaba.repo.RincianAbaRepository;
import com.motokredit.pembukuan.rincianaba.web.dto.PerpanjangRincianAbaDepositoRequest;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoAktifOptionResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoLeafResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoPerpanjanganItemResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoPerpanjanganListResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoPerpanjanganMutationResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoTreeResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaRowResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaTabunganLeafResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaTabunganTreeResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.UpdateRincianAbaBungaRequest;
import com.motokredit.pembukuan.rincianaba.web.dto.UpdateRincianAbaDepositoRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RincianAbaService {

  // --- Tabungan-specific message constants (kept for callers / tests) ---
  public static final String MSG_SUDAH_AKTIF =
      "Rekening Tabungan untuk COA ini sudah aktif. Tidak dapat membuka lagi.";
  public static final String MSG_BELUM_AKTIF =
      "Tidak ada rekening Tabungan aktif untuk COA ini.";
  public static final String MSG_COA_BUKAN_TABUNGAN =
      "COA harus leaf di bawah induk Non Tunai Tabungan.";
  public static final String MSG_PARENT_BELUM =
      "COA Non Tunai Tabungan belum diatur di Master Transaksi.";

  // --- shared by Tabungan & Giro ---
  public static final String MSG_DEMAND_NOREK_DUPLIKAT =
      "Nomor rekening sudah dipakai pada COA ini.";
  public static final String MSG_EDIT_BUNGA_JENIS =
      "Edit bunga hanya untuk Tabungan atau Giro.";
  public static final String MSG_EDIT_BUNGA_NONAKTIF =
      "Hanya rekening aktif yang dapat diubah bunganya.";

  public static final String MSG_COA_BUKAN_DEPOSITO =
      "COA harus leaf di bawah induk Non Tunai Deposito.";
  public static final String MSG_PARENT_DEPOSITO_BELUM =
      "COA Non Tunai Deposito belum diatur di Master Transaksi.";
  public static final String MSG_DEPOSITO_NOREK_DUPLIKAT =
      "Nomor rekening Deposito sudah dipakai pada COA ini.";
  public static final String MSG_DEPOSITO_TIDAK_AKTIF =
      "Deposito aktif tidak ditemukan untuk COA ini.";
  public static final String MSG_DEPOSITO_BUKAN_LEAF =
      "Deposito tidak berada pada COA leaf yang dimaksud.";
  public static final String MSG_DEPOSITO_EDIT_NONAKTIF =
      "Deposito nonaktif tidak dapat diubah.";
  public static final String MSG_DEPOSITO_EDIT_BUKAN_JENIS =
      "Edit Deposito hanya untuk jenis Deposito.";
  public static final String MSG_DEPOSITO_PERPANJANG_BELUM_JTO =
      "Perpanjangan hanya dapat dilakukan jika tanggal sistem sudah mencapai atau melewati jatuh tempo.";
  public static final String MSG_DEPOSITO_PERPANJANG_JTO_KOSONG =
      "Tanggal jatuh tempo Deposito belum tersedia.";
  public static final String MSG_DEPOSITO_PERPANJANG_JKW_KOSONG =
      "Jangka waktu Deposito belum tersedia.";

  public static final String MSG_MUTASI_NON_HOME =
      "Kartu ABA bukan cabang home Anda — hanya dapat dilihat.";

  public static final String KET_SISTEM_PENEMPATAN_DEPOSITO = "Penempatan Deposito";
  public static final String KET_SISTEM_PENCAIRAN_DEPOSITO = "Pencairan Deposito";

  private final RincianAbaRepository repository;
  private final RincianAbaDepositoPerpanjanganRepository perpanjanganRepository;
  private final MasterTransaksiGlobalRepository globalRepository;
  private final MasterTransaksiService masterTransaksiService;
  private final CoaService coaService;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final UserAccountRepository userAccountRepository;
  private final JournalLineRepository journalLineRepository;

  public RincianAbaService(
      RincianAbaRepository repository,
      RincianAbaDepositoPerpanjanganRepository perpanjanganRepository,
      MasterTransaksiGlobalRepository globalRepository,
      MasterTransaksiService masterTransaksiService,
      CoaService coaService,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService,
      @Lazy CabangTrxJurnalService cabangTrxJurnalService,
      UserAccountRepository userAccountRepository,
      JournalLineRepository journalLineRepository) {
    this.repository = repository;
    this.perpanjanganRepository = perpanjanganRepository;
    this.globalRepository = globalRepository;
    this.masterTransaksiService = masterTransaksiService;
    this.coaService = coaService;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.userAccountRepository = userAccountRepository;
    this.journalLineRepository = journalLineRepository;
  }

  /** Thin wrapper — tree Tabungan. */
  @Transactional(readOnly = true)
  public RincianAbaTabunganTreeResponse listTabunganTree(String filterCabang, List<String> scope) {
    return listDemandTree(RincianAbaJenis.TABUNGAN, filterCabang, scope);
  }

  /** Thin wrapper — tree Giro. Reuses Tabungan response shape (identical demand-deposit model). */
  @Transactional(readOnly = true)
  public RincianAbaTabunganTreeResponse listGiroTree(String filterCabang, List<String> scope) {
    return listDemandTree(RincianAbaJenis.GIRO, filterCabang, scope);
  }

  /**
   * Tree demand-deposit (shared by Tabungan & Giro): leaf yang punya ≥1 baris di slice cabang +
   * saldo COA tag filter + flag balance. Nominal AKTIF tampil = saldo slice yang sama.
   */
  @Transactional(readOnly = true)
  public RincianAbaTabunganTreeResponse listDemandTree(
      String jenis, String filterCabang, List<String> scope) {
    requireDemandJenis(jenis);
    MasterTransaksiGlobal global = requireGlobal();
    Long parentId = demandParentCoaId(global, jenis);
    if (parentId == null) {
      return new RincianAbaTabunganTreeResponse(null, null, false, List.of());
    }
    String parentLabel = labelOf(parentId);
    List<CoaNodeResponse> leaves = coaService.listDescendantLeavesForTransaksi(parentId);
    if (leaves.isEmpty()) {
      return new RincianAbaTabunganTreeResponse(parentId, parentLabel, true, List.of());
    }

    Set<Long> leafIds = leaves.stream().map(CoaNodeResponse::id).collect(Collectors.toSet());
    Map<Long, List<RincianAba>> rowsByCoa = new LinkedHashMap<>();
    for (RincianAba row :
        repository.findByJenisAndCoaIdInOrderByTanggalBukaDescIdDesc(jenis, leafIds)) {
      rowsByCoa.computeIfAbsent(row.getCoaId(), k -> new ArrayList<>()).add(row);
    }

    Map<Long, BigDecimal> saldoByCoa = saldoSliceByLeaves(leaves, filterCabang, scope);
    List<RincianAbaTabunganLeafResponse> out = new ArrayList<>();
    for (CoaNodeResponse leaf : leaves) {
      List<RincianAba> sliced =
          sliceCabang(rowsByCoa.getOrDefault(leaf.id(), List.of()), filterCabang, scope);
      if (sliced.isEmpty()) {
        continue;
      }
      BigDecimal coaSaldo = saldoByCoa.getOrDefault(leaf.id(), BigDecimal.ZERO);
      List<RincianAbaRowResponse> rows =
          sliced.stream().map(r -> toDemandDisplayRow(r, coaSaldo)).toList();
      RincianAba aktif = sliced.stream().filter(RincianAba::isAktif).findFirst().orElse(null);
      Boolean balance = aktif != null ? Boolean.TRUE : null;
      out.add(
          new RincianAbaTabunganLeafResponse(
              leaf.id(), leaf.kode(), leaf.nama(), coaSaldo, balance, rows));
    }
    return new RincianAbaTabunganTreeResponse(parentId, parentLabel, true, out);
  }

  /**
   * Tree Deposito: leaf yang punya ≥1 penempatan di slice cabang + saldo COA tag filter + flag
   * balance (sum nominal AKTIF slice vs saldo slice).
   */
  @Transactional(readOnly = true)
  public RincianAbaDepositoTreeResponse listDepositoTree(String filterCabang, List<String> scope) {
    MasterTransaksiGlobal global = requireGlobal();
    Long parentId = global.getNonTunaiDepositoCoaId();
    if (parentId == null) {
      return new RincianAbaDepositoTreeResponse(null, null, false, List.of());
    }
    String parentLabel = labelOf(parentId);
    List<CoaNodeResponse> leaves = coaService.listDescendantLeavesForTransaksi(parentId);
    if (leaves.isEmpty()) {
      return new RincianAbaDepositoTreeResponse(parentId, parentLabel, true, List.of());
    }

    Set<Long> leafIds = leaves.stream().map(CoaNodeResponse::id).collect(Collectors.toSet());
    Map<Long, List<RincianAba>> rowsByCoa = new LinkedHashMap<>();
    for (RincianAba row :
        repository.findByJenisAndCoaIdInOrderByTanggalBukaDescIdDesc(
            RincianAbaJenis.DEPOSITO, leafIds)) {
      rowsByCoa.computeIfAbsent(row.getCoaId(), k -> new ArrayList<>()).add(row);
    }

    Map<Long, BigDecimal> saldoByCoa = saldoSliceByLeaves(leaves, filterCabang, scope);
    List<RincianAbaDepositoLeafResponse> out = new ArrayList<>();
    for (CoaNodeResponse leaf : leaves) {
      List<RincianAba> sliced =
          sliceCabang(rowsByCoa.getOrDefault(leaf.id(), List.of()), filterCabang, scope);
      if (sliced.isEmpty()) {
        continue;
      }
      BigDecimal coaSaldo = saldoByCoa.getOrDefault(leaf.id(), BigDecimal.ZERO);
      List<RincianAbaRowResponse> rows = sliced.stream().map(this::toRow).toList();
      BigDecimal sumAktif =
          sliced.stream()
              .filter(RincianAba::isAktif)
              .map(r -> r.getNominal() == null ? BigDecimal.ZERO : r.getNominal())
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      boolean balance = sumAktif.compareTo(coaSaldo) == 0;
      out.add(
          new RincianAbaDepositoLeafResponse(
              leaf.id(), leaf.kode(), leaf.nama(), coaSaldo, balance, rows));
    }
    return new RincianAbaDepositoTreeResponse(parentId, parentLabel, true, out);
  }

  /** Opsi pencairan: penempatan Deposito AKTIF pada satu leaf COA. */
  @Transactional(readOnly = true)
  public List<RincianAbaDepositoAktifOptionResponse> listDepositoAktifOptions(Long coaId) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA wajib dipilih.");
    }
    coaService.requireLeafForTransaksi(coaId, "Deposito");
    return listAktifByCoa(coaId).stream().map(this::toAktifOption).toList();
  }

  /** Edit publik Deposito AKTIF — norek, bunga, jangka, tgl buka; jatuh tempo dihitung ulang. */
  @Transactional
  public RincianAbaRowResponse updateDeposito(
      Long id, UpdateRincianAbaDepositoRequest request, Long actorUserId) {
    RincianAba row =
        repository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Rincian ABA tidak ditemukan."));
    if (!RincianAbaJenis.DEPOSITO.equals(row.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_EDIT_BUKAN_JENIS);
    }
    if (!row.isAktif()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_EDIT_NONAKTIF);
    }
    assertMutasiHome(row, actorUserId);
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Data Deposito wajib diisi.");
    }

    String norek = request.nomorRekening() == null ? "" : request.nomorRekening().trim();
    if (norek.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening wajib diisi.");
    }
    if (norek.length() > 64) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening maksimal 64 karakter.");
    }
    assertNomorRekeningUniqueInLeaf(row.getCoaId(), norek, row.getId(), RincianAbaJenis.DEPOSITO);

    BigDecimal bunga = request.bungaPa();
    if (bunga == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga wajib diisi.");
    }
    if (bunga.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga tidak boleh negatif.");
    }
    Integer jangka = request.jangkaWaktuBulan();
    if (jangka == null || jangka < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jangka waktu minimal 1 bulan.");
    }
    LocalDate tanggalBuka = request.tanggalBuka();
    if (tanggalBuka == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal buka wajib diisi.");
    }

    row.setNomorRekening(norek);
    row.setBungaPa(bunga);
    row.setJangkaWaktuBulan(jangka);
    row.setTanggalBuka(tanggalBuka);
    // Jika sudah ada riwayat perpanjangan, JTO tetap mengikuti JTO terakhir (jangan dihitung ulang).
    if (perpanjanganRepository.countByRincianAbaId(row.getId()) == 0) {
      row.setTanggalJatuhTempo(computeTanggalJatuhTempo(tanggalBuka, jangka));
    }
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    return toRow(repository.save(row));
  }

  /**
   * Riwayat perpanjangan Deposito + status tombol (tanggal sistem >= JTO). Boleh dibaca untuk
   * AKTIF maupun NONAKTIF (view-only history).
   */
  @Transactional(readOnly = true)
  public RincianAbaDepositoPerpanjanganListResponse listDepositoPerpanjangan(Long id) {
    RincianAba row = requireDeposito(id);
    return toPerpanjanganList(row);
  }

  /**
   * Perpanjang Deposito AKTIF: append riwayat (bunga di riwayat saja), update hanya
   * tanggal_jatuh_tempo baris utama. JKW mengikuti tenor awal.
   */
  @Transactional
  public RincianAbaDepositoPerpanjanganMutationResponse perpanjangDeposito(
      Long id, PerpanjangRincianAbaDepositoRequest request, Long actorUserId) {
    RincianAba row = requireAktifDeposito(id);
    assertMutasiHome(row, actorUserId);
    if (request == null || request.bungaPa() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga wajib diisi.");
    }
    BigDecimal bunga = request.bungaPa();
    if (bunga.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga tidak boleh negatif.");
    }

    LocalDate jtoAwal = row.getTanggalJatuhTempo();
    if (jtoAwal == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_PERPANJANG_JTO_KOSONG);
    }
    Integer jangka = row.getJangkaWaktuBulan();
    if (jangka == null || jangka < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_PERPANJANG_JKW_KOSONG);
    }

    LocalDate tanggalSistem = systemDateService.current();
    if (tanggalSistem.isBefore(jtoAwal)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_PERPANJANG_BELUM_JTO);
    }

    LocalDate jtoBaru = computeTanggalJatuhTempo(jtoAwal, jangka);
    int nextUrutan = perpanjanganRepository.findMaxUrutanByRincianAbaId(row.getId()) + 1;

    RincianAbaDepositoPerpanjangan perp = new RincianAbaDepositoPerpanjangan();
    perp.setRincianAbaId(row.getId());
    perp.setUrutan(nextUrutan);
    perp.setTanggalJtoAwal(jtoAwal);
    perp.setTanggalJtoBaru(jtoBaru);
    perp.setBungaPa(bunga);
    perp.setCreatedBy(actorUserId);
    perpanjanganRepository.save(perp);

    // Hanya JTO yang di-update; bungaPa baris utama tidak diganti.
    row.setTanggalJatuhTempo(jtoBaru);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    RincianAba saved = repository.save(row);

    return new RincianAbaDepositoPerpanjanganMutationResponse(
        "Perpanjangan Deposito ke-" + nextUrutan + " berhasil.",
        toRow(saved),
        toPerpanjanganList(saved));
  }

  /**
   * Edit publik — hanya bunga (% p.a.) untuk baris AKTIF Tabungan atau Giro (shared by Tabungan &
   * Giro).
   */
  @Transactional
  public RincianAbaRowResponse updateBunga(
      Long id, UpdateRincianAbaBungaRequest request, Long actorUserId) {
    RincianAba row =
        repository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Rincian ABA tidak ditemukan."));
    if (!isDemandJenis(row.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_EDIT_BUNGA_JENIS);
    }
    if (!row.isAktif()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_EDIT_BUNGA_NONAKTIF);
    }
    assertMutasiHome(row, actorUserId);
    BigDecimal bunga = request == null ? null : request.bungaPa();
    if (bunga == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga wajib diisi");
    }
    if (bunga.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga tidak boleh negatif");
    }
    row.setBungaPa(bunga);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    return toRow(repository.save(row));
  }

  /**
   * Thin wrapper Tabungan — buka rekening setelah post Ledger Lokal. Prefer {@link
   * #openFromLedger(Long, String, String, BigDecimal, String, String, Long, Long, String)}.
   */
  @Transactional
  public RincianAba openFromLedger(
      Long coaId,
      String nomorRekening,
      BigDecimal bungaPa,
      String keteranganUser,
      String sourceTxnType,
      Long sourceTxnId,
      Long actorUserId,
      String kodeCabang) {
    return openFromLedger(
        coaId,
        RincianAbaJenis.TABUNGAN,
        nomorRekening,
        bungaPa,
        keteranganUser,
        sourceTxnType,
        sourceTxnId,
        actorUserId,
        kodeCabang);
  }

  /**
   * Internal — buka rekening demand-deposit setelah post Ledger Lokal (debit leaf tanpa AKTIF).
   * Nominal diisi dari saldo COA setelah posting. Cap cabang kartu = {@code kodeCabang} baris Debet
   * (bukan home pengaju). shared by Tabungan & Giro.
   */
  @Transactional
  public RincianAba openFromLedger(
      Long coaId,
      String jenis,
      String nomorRekening,
      BigDecimal bungaPa,
      String keteranganUser,
      String sourceTxnType,
      Long sourceTxnId,
      Long actorUserId,
      String kodeCabang) {
    requireDemandJenis(jenis);
    ChartOfAccount leaf = requireLeafUnderDemand(coaId, jenis);
    if (repository.existsByJenisAndCoaIdAndStatus(jenis, leaf.getId(), RincianAbaStatus.AKTIF)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, msgSudahAktif(jenis));
    }
    String norek = nomorRekening == null ? "" : nomorRekening.trim();
    if (norek.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening wajib diisi.");
    }
    if (norek.length() > 64) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening maksimal 64 karakter.");
    }
    assertNomorRekeningUniqueInLeaf(leaf.getId(), norek, jenis);
    if (bungaPa == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga wajib diisi.");
    }
    if (bungaPa.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga tidak boleh negatif.");
    }

    BigDecimal saldo = masterTransaksiService.getCoaLeafSaldo(leaf.getId()).saldo();
    RincianAba row = new RincianAba();
    row.setCoaId(leaf.getId());
    row.setJenis(jenis);
    row.setNomorRekening(norek);
    row.setNominal(saldo);
    row.setBungaPa(bungaPa);
    row.setTanggalBuka(systemDateService.current());
    row.setKeteranganSistem(buildKetSistemBuka(jenis, norek));
    row.setKeteranganUser(trimToNull(keteranganUser));
    row.setStatus(RincianAbaStatus.AKTIF);
    row.setSourceTxnType(trimToNull(sourceTxnType));
    row.setSourceTxnId(sourceTxnId);
    row.setCreatedBy(actorUserId);
    row.setUpdatedBy(actorUserId);
    row.setKodeCabang(requireKodeCabangCapFromLine(kodeCabang));
    return repository.save(row);
  }

  /**
   * Thin wrapper Tabungan — tutup rekening setelah post Ledger Lokal. Prefer {@link
   * #closeFromLedger(Long, String, String, Long, Long)}.
   */
  @Transactional
  public RincianAba closeFromLedger(
      Long coaId, String sourceTxnType, Long sourceTxnId, Long actorUserId) {
    return closeFromLedger(coaId, RincianAbaJenis.TABUNGAN, sourceTxnType, sourceTxnId, actorUserId);
  }

  /**
   * Internal — tutup rekening demand-deposit setelah post Ledger Lokal (kredit = saldo, checkbox
   * penutupan). shared by Tabungan & Giro.
   */
  @Transactional
  public RincianAba closeFromLedger(
      Long coaId, String jenis, String sourceTxnType, Long sourceTxnId, Long actorUserId) {
    requireDemandJenis(jenis);
    ChartOfAccount leaf = requireLeafUnderDemand(coaId, jenis);
    RincianAba aktif =
        repository
            .findByJenisAndCoaIdAndStatus(jenis, leaf.getId(), RincianAbaStatus.AKTIF)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, msgBelumAktif(jenis)));
    assertMutasiHome(aktif, actorUserId);
    aktif.setStatus(RincianAbaStatus.NONAKTIF);
    aktif.setNominal(BigDecimal.ZERO);
    aktif.setSourceTxnType(trimToNull(sourceTxnType));
    aktif.setSourceTxnId(sourceTxnId);
    aktif.setUpdatedBy(actorUserId);
    aktif.touchUpdatedAt();
    return repository.save(aktif);
  }

  /**
   * Reverse pembukaan Tabungan/Giro: rekening jadi NONAKTIF, nominal 0. Bukan hapus baris —
   * norek tetap unik lintas status. Keputusan Phase R2.
   */
  @Transactional
  public RincianAba nonaktifkanPembukaanDariReversal(RincianAba row, Long actorUserId) {
    if (row == null || row.getId() == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Rekening ABA pembukaan tidak ditemukan.");
    }
    if (!isDemandJenis(row.getJenis())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Reverse pembukaan hanya untuk rekening Tabungan atau Giro.");
    }
    if (!row.isAktif()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Rekening yang dibuka transaksi ini sudah tidak aktif; reverse ditolak.");
    }
    row.setStatus(RincianAbaStatus.NONAKTIF);
    row.setNominal(BigDecimal.ZERO);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    return repository.save(row);
  }

  /**
   * Reverse penutupan Tabungan/Giro: kembali AKTIF. Nominal di-sync setelah jurnal lawan.
   * Ditolak jika leaf sudah punya rekening AKTIF baru.
   */
  @Transactional
  public RincianAba aktifkanKembaliDariReversalPenutupan(RincianAba row, Long actorUserId) {
    if (row == null || row.getId() == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Rekening ABA penutupan tidak ditemukan.");
    }
    if (!isDemandJenis(row.getJenis())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Reverse penutupan hanya untuk rekening Tabungan atau Giro.");
    }
    if (row.isAktif()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Rekening yang ditutup transaksi ini sudah aktif kembali.");
    }
    if (repository.existsByJenisAndCoaIdAndStatus(
        row.getJenis(), row.getCoaId(), RincianAbaStatus.AKTIF)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Tidak dapat di-reversal: sudah ada rekening aktif baru pada COA yang sama.");
    }
    row.setStatus(RincianAbaStatus.AKTIF);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    return repository.save(row);
  }

  /** Reverse penempatan Deposito: deposito jadi NONAKTIF; nominal historis tetap. */
  @Transactional
  public RincianAba nonaktifkanDepositoDariReversal(RincianAba row, Long actorUserId) {
    if (row == null || !RincianAbaJenis.DEPOSITO.equals(row.getJenis())) {
      throw new ApiException(HttpStatus.CONFLICT, "Deposito penempatan tidak ditemukan.");
    }
    if (!row.isAktif()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Deposito yang ditempatkan transaksi ini sudah tidak aktif. Reverse pencairan terlebih dahulu.");
    }
    row.setStatus(RincianAbaStatus.NONAKTIF);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    return repository.save(row);
  }

  /** Reverse pencairan Deposito: kembali AKTIF dengan nominal penempatan yang tersimpan. */
  @Transactional
  public RincianAba aktifkanDepositoDariReversal(RincianAba row, Long actorUserId) {
    if (row == null || !RincianAbaJenis.DEPOSITO.equals(row.getJenis())) {
      throw new ApiException(HttpStatus.CONFLICT, "Deposito pencairan tidak ditemukan.");
    }
    if (row.isAktif()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Deposito yang dicairkan transaksi ini sudah aktif kembali.");
    }
    if (row.getNominal() == null || row.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Nominal Deposito tidak tersimpan; reverse pencairan ditolak.");
    }
    row.setStatus(RincianAbaStatus.AKTIF);
    row.setKeteranganSistem(KET_SISTEM_PENEMPATAN_DEPOSITO);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    return repository.save(row);
  }

  @Transactional(readOnly = true)
  public RincianAba requireById(Long id) {
    if (id == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Rincian ABA tidak ditemukan.");
    }
    return repository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Rincian ABA tidak ditemukan."));
  }

  @Transactional(readOnly = true)
  public List<RincianAba> findByLedgerSource(Long ledgerId) {
    if (ledgerId == null) {
      return List.of();
    }
    return repository.findBySourceTxnTypeAndSourceTxnId(
        com.motokredit.accounting.domain.JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL, ledgerId);
  }

  @Transactional(readOnly = true)
  public RincianAba findAktifDemand(Long coaId, String jenis) {
    if (coaId == null || jenis == null) {
      return null;
    }
    return repository
        .findByJenisAndCoaIdAndStatus(jenis, coaId, RincianAbaStatus.AKTIF)
        .orElse(null);
  }

  /**
   * Internal — sinkron nominal baris AKTIF Tabungan atau Giro ke saldo COA berjalan. No-op jika
   * tidak ada AKTIF demand-deposit. Tidak menyentuh baris DEPOSITO (nominal penempatan bersifat
   * tetap). shared by Tabungan & Giro.
   */
  @Transactional
  public void syncNominalFromCoaSaldo(Long coaId) {
    if (coaId == null) {
      return;
    }
    RincianAba aktif =
        repository
            .findByJenisAndCoaIdAndStatus(
                RincianAbaJenis.TABUNGAN, coaId, RincianAbaStatus.AKTIF)
            .orElse(null);
    if (aktif == null) {
      aktif =
          repository
              .findByJenisAndCoaIdAndStatus(RincianAbaJenis.GIRO, coaId, RincianAbaStatus.AKTIF)
              .orElse(null);
    }
    if (aktif == null) {
      return;
    }
    BigDecimal saldo = masterTransaksiService.getCoaLeafSaldo(coaId).saldo();
    aktif.setNominal(saldo);
    aktif.touchUpdatedAt();
    repository.save(aktif);
  }

  /** Thin wrapper — apakah leaf punya Tabungan AKTIF. Prefer {@link #hasAktif(Long, String)}. */
  @Transactional(readOnly = true)
  public boolean hasAktif(Long coaId) {
    return hasAktif(coaId, RincianAbaJenis.TABUNGAN);
  }

  /** Apakah leaf punya baris AKTIF untuk jenis demand-deposit. shared by Tabungan & Giro. */
  @Transactional(readOnly = true)
  public boolean hasAktif(Long coaId, String jenis) {
    requireDemandJenis(jenis);
    return coaId != null
        && repository.existsByJenisAndCoaIdAndStatus(jenis, coaId, RincianAbaStatus.AKTIF);
  }

  @Transactional(readOnly = true)
  public boolean isLeafUnderTabungan(Long leafId) {
    return isLeafUnderDemand(leafId, RincianAbaJenis.TABUNGAN);
  }

  @Transactional(readOnly = true)
  public boolean isLeafUnderGiro(Long leafId) {
    return isLeafUnderDemand(leafId, RincianAbaJenis.GIRO);
  }

  /**
   * Resolve jenis demand-deposit untuk leaf (TABUNGAN | GIRO), atau null jika di luar keduanya.
   * Mutual exclusive via master no-overlap. shared by Tabungan & Giro.
   */
  @Transactional(readOnly = true)
  public String resolveDemandJenis(Long leafId) {
    if (leafId == null) {
      return null;
    }
    if (isLeafUnderTabungan(leafId)) {
      return RincianAbaJenis.TABUNGAN;
    }
    if (isLeafUnderGiro(leafId)) {
      return RincianAbaJenis.GIRO;
    }
    return null;
  }

  /** Leaf di bawah induk Non Tunai untuk jenis demand-deposit. shared by Tabungan & Giro. */
  @Transactional(readOnly = true)
  public boolean isLeafUnderDemand(Long leafId, String jenis) {
    requireDemandJenis(jenis);
    return isLeafUnderNonTunaiParent(leafId, demandParentCoaId(requireGlobal(), jenis));
  }

  @Transactional(readOnly = true)
  public boolean isLeafUnderDeposito(Long leafId) {
    return isLeafUnderNonTunaiParent(leafId, requireGlobal().getNonTunaiDepositoCoaId());
  }

  /** Daftar penempatan Deposito AKTIF pada satu leaf COA. */
  @Transactional(readOnly = true)
  public List<RincianAba> listAktifByCoa(Long coaId) {
    if (coaId == null) {
      return List.of();
    }
    return repository.findByJenisAndCoaIdAndStatusOrderByTanggalBukaDescIdDesc(
        RincianAbaJenis.DEPOSITO, coaId, RincianAbaStatus.AKTIF);
  }

  /** Cari Deposito AKTIF by id yang wajib berada di leaf COA yang sama. */
  @Transactional(readOnly = true)
  public RincianAba requireAktifDepositoOnCoa(Long rincianAbaId, Long coaId) {
    if (rincianAbaId == null || coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_TIDAK_AKTIF);
    }
    return repository
        .findByIdAndJenisAndCoaIdAndStatus(
            rincianAbaId, RincianAbaJenis.DEPOSITO, coaId, RincianAbaStatus.AKTIF)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_TIDAK_AKTIF));
  }

  /**
   * Legacy Deposito overload — prefer jenis-aware overload. Kept so existing Ledger Deposito call
   * sites compile unchanged.
   */
  @Transactional(readOnly = true)
  public void assertNomorRekeningUniqueInLeaf(Long coaId, String nomorRekening) {
    assertNomorRekeningUniqueInLeaf(coaId, nomorRekening, null, RincianAbaJenis.DEPOSITO);
  }

  /**
   * Legacy Deposito overload (exclude id) — prefer jenis-aware overload.
   */
  @Transactional(readOnly = true)
  public void assertNomorRekeningUniqueInLeaf(Long coaId, String nomorRekening, Long excludeId) {
    assertNomorRekeningUniqueInLeaf(coaId, nomorRekening, excludeId, RincianAbaJenis.DEPOSITO);
  }

  /**
   * Unique norek per (jenis, coa_id) lintas semua status. shared by Tabungan & Giro; juga dipakai
   * Deposito.
   */
  @Transactional(readOnly = true)
  public void assertNomorRekeningUniqueInLeaf(Long coaId, String nomorRekening, String jenis) {
    assertNomorRekeningUniqueInLeaf(coaId, nomorRekening, null, jenis);
  }

  /**
   * Unique norek per (jenis, coa_id) lintas semua status (reuse NONAKTIF dilarang). shared by
   * Tabungan & Giro; juga dipakai Deposito.
   */
  @Transactional(readOnly = true)
  public void assertNomorRekeningUniqueInLeaf(
      Long coaId, String nomorRekening, Long excludeId, String jenis) {
    String norek = nomorRekening == null ? "" : nomorRekening.trim();
    if (coaId == null || norek.isBlank() || jenis == null || jenis.isBlank()) {
      return;
    }
    boolean dup =
        excludeId == null
            ? repository.existsByJenisAndCoaIdAndNomorRekening(jenis, coaId, norek)
            : repository.existsByJenisAndCoaIdAndNomorRekeningAndIdNot(
                jenis, coaId, norek, excludeId);
    if (dup) {
      throw new ApiException(HttpStatus.BAD_REQUEST, msgNorekDuplikat(jenis));
    }
  }

  /**
   * Internal — penempatan Deposito setelah post Ledger Lokal (setiap Debet leaf Deposito). Nominal
   * tetap = nominal Debet; tidak disinkron dari saldo COA. Cap cabang kartu = {@code kodeCabang}
   * baris Debet (bukan home pengaju).
   */
  @Transactional
  public RincianAba openDepositoFromLedger(
      Long coaId,
      String nomorRekening,
      BigDecimal bungaPa,
      Integer jangkaWaktuBulan,
      LocalDate tanggalBuka,
      BigDecimal nominal,
      String keteranganUser,
      String sourceTxnType,
      Long sourceTxnId,
      Long actorUserId,
      String kodeCabang) {
    ChartOfAccount leaf = requireLeafUnderDeposito(coaId);
    String norek = nomorRekening == null ? "" : nomorRekening.trim();
    if (norek.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening wajib diisi.");
    }
    if (norek.length() > 64) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening maksimal 64 karakter.");
    }
    assertNomorRekeningUniqueInLeaf(leaf.getId(), norek, RincianAbaJenis.DEPOSITO);
    if (bungaPa == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga wajib diisi.");
    }
    if (bungaPa.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga tidak boleh negatif.");
    }
    if (jangkaWaktuBulan == null || jangkaWaktuBulan < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jangka waktu minimal 1 bulan.");
    }
    if (tanggalBuka == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal buka wajib diisi.");
    }
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal penempatan harus lebih dari 0.");
    }

    RincianAba row = new RincianAba();
    row.setCoaId(leaf.getId());
    row.setJenis(RincianAbaJenis.DEPOSITO);
    row.setNomorRekening(norek);
    row.setNominal(nominal);
    row.setBungaPa(bungaPa);
    row.setTanggalBuka(tanggalBuka);
    row.setJangkaWaktuBulan(jangkaWaktuBulan);
    row.setTanggalJatuhTempo(computeTanggalJatuhTempo(tanggalBuka, jangkaWaktuBulan));
    row.setKeteranganSistem(KET_SISTEM_PENEMPATAN_DEPOSITO);
    row.setKeteranganUser(trimToNull(keteranganUser));
    row.setStatus(RincianAbaStatus.AKTIF);
    row.setSourceTxnType(trimToNull(sourceTxnType));
    row.setSourceTxnId(sourceTxnId);
    row.setCreatedBy(actorUserId);
    row.setUpdatedBy(actorUserId);
    row.setKodeCabang(requireKodeCabangCapFromLine(kodeCabang));
    return repository.save(row);
  }

  /**
   * Internal — pencairan Deposito setelah post Ledger Lokal (Kredit leaf Deposito). Status →
   * NONAKTIF; nominal historis tetap dipertahankan.
   */
  @Transactional
  public RincianAba closeDepositoFromLedger(
      Long rincianAbaId,
      Long coaId,
      String sourceTxnType,
      Long sourceTxnId,
      Long actorUserId) {
    requireLeafUnderDeposito(coaId);
    RincianAba aktif = requireAktifDepositoOnCoa(rincianAbaId, coaId);
    if (!Objects.equals(aktif.getCoaId(), coaId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_BUKAN_LEAF);
    }
    assertMutasiHome(aktif, actorUserId);
    aktif.setStatus(RincianAbaStatus.NONAKTIF);
    // Nominal penempatan tetap (tidak di-nol-kan); saldo Balance mengabaikan NONAKTIF.
    aktif.setKeteranganSistem(KET_SISTEM_PENCAIRAN_DEPOSITO);
    aktif.setSourceTxnType(trimToNull(sourceTxnType));
    aktif.setSourceTxnId(sourceTxnId);
    aktif.setUpdatedBy(actorUserId);
    aktif.touchUpdatedAt();
    return repository.save(aktif);
  }

  /** Jatuh tempo = tanggal buka + N bulan kalender. */
  public static LocalDate computeTanggalJatuhTempo(LocalDate tanggalBuka, int jangkaWaktuBulan) {
    if (tanggalBuka == null) {
      return null;
    }
    return tanggalBuka.plusMonths(jangkaWaktuBulan);
  }

  private boolean isLeafUnderNonTunaiParent(Long leafId, Long parentId) {
    if (leafId == null || parentId == null) {
      return false;
    }
    if (Objects.equals(parentId, leafId)) {
      return false;
    }
    return coaService.collectSelfAndDescendantIds(parentId).contains(leafId);
  }

  /** shared by Tabungan & Giro */
  private ChartOfAccount requireLeafUnderDemand(Long coaId, String jenis) {
    requireDemandJenis(jenis);
    Long parentId = demandParentCoaId(requireGlobal(), jenis);
    if (parentId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, msgParentBelum(jenis));
    }
    String label = demandLabel(jenis);
    ChartOfAccount leaf = coaService.requireLeafForTransaksi(coaId, label);
    if (Objects.equals(parentId, leaf.getId())
        || !coaService.collectSelfAndDescendantIds(parentId).contains(leaf.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, msgCoaBukanDemand(jenis));
    }
    return leaf;
  }

  private ChartOfAccount requireLeafUnderDeposito(Long coaId) {
    Long parentId = requireGlobal().getNonTunaiDepositoCoaId();
    if (parentId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_PARENT_DEPOSITO_BELUM);
    }
    ChartOfAccount leaf = coaService.requireLeafForTransaksi(coaId, "Deposito");
    if (Objects.equals(parentId, leaf.getId())
        || !coaService.collectSelfAndDescendantIds(parentId).contains(leaf.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BUKAN_DEPOSITO);
    }
    return leaf;
  }

  private MasterTransaksiGlobal requireGlobal() {
    return globalRepository
        .findById(MasterTransaksiGlobal.SINGLETON_ID)
        .orElseGet(
            () -> {
              MasterTransaksiGlobal created = new MasterTransaksiGlobal();
              created.setId(MasterTransaksiGlobal.SINGLETON_ID);
              return globalRepository.save(created);
            });
  }

  private String labelOf(Long coaId) {
    if (coaId == null) {
      return null;
    }
    return coaRepository
        .findById(coaId)
        .map(c -> c.getKode() + " — " + c.getNama())
        .orElse(null);
  }

  private RincianAbaRowResponse toRow(RincianAba row) {
    return toRow(row, row.getNominal());
  }

  /** Tabungan/Giro AKTIF: Nominal tampil = saldo COA slice filter (selaras kolom Saldo COA). */
  private RincianAbaRowResponse toDemandDisplayRow(RincianAba row, BigDecimal sliceSaldo) {
    BigDecimal nominal = row.isAktif() ? sliceSaldo : row.getNominal();
    return toRow(row, nominal);
  }

  private RincianAbaRowResponse toRow(RincianAba row, BigDecimal nominal) {
    return new RincianAbaRowResponse(
        row.getId(),
        row.getCoaId(),
        row.getJenis(),
        row.getNomorRekening(),
        nominal,
        row.getBungaPa(),
        row.getTanggalBuka(),
        row.getJangkaWaktuBulan(),
        row.getTanggalJatuhTempo(),
        row.getKeteranganSistem(),
        row.getKeteranganUser(),
        row.getStatus(),
        row.getKodeCabang(),
        row.getSourceTxnType(),
        row.getSourceTxnId(),
        row.getCreatedAt(),
        row.getUpdatedAt());
  }

  /**
   * Saldo nature leaf per tag jurnal: satu {@code 00X}, atau jumlah tag dalam scope saat mode {@code
   * 000}.
   */
  private Map<Long, BigDecimal> saldoSliceByLeaves(
      List<CoaNodeResponse> leaves, String filterCabang, List<String> scope) {
    Set<String> tags = saldoCabangTags(filterCabang, scope);
    Map<Long, BigDecimal[]> dkByCoa = new HashMap<>();
    if (!tags.isEmpty() && journalLineRepository != null) {
      for (Object[] row : journalLineRepository.sumDebetKreditByCoaAndCabang()) {
        if (row == null || row.length < 4 || row[0] == null) {
          continue;
        }
        Long coaId = ((Number) row[0]).longValue();
        String tag = row[1] == null ? "" : row[1].toString().trim();
        if (!tags.contains(tag)) {
          continue;
        }
        BigDecimal[] dk =
            dkByCoa.computeIfAbsent(
                coaId, k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
        dk[0] = dk[0].add(toBigDecimal(row[2]));
        dk[1] = dk[1].add(toBigDecimal(row[3]));
      }
    }
    Map<Long, BigDecimal> out = new HashMap<>();
    for (CoaNodeResponse leaf : leaves) {
      BigDecimal[] dk =
          dkByCoa.getOrDefault(leaf.id(), new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
      out.put(
          leaf.id(),
          NeracaService.natureNet(NeracaService.rootDigit(leaf.kode()), dk[0], dk[1]));
    }
    return out;
  }

  private static Set<String> saldoCabangTags(String filterCabang, List<String> scope) {
    Set<String> tags = new LinkedHashSet<>();
    if (filterCabang == null || filterCabang.isBlank() || scope == null || scope.isEmpty()) {
      return tags;
    }
    if (LaporanScopeService.KODE_KONSOL.equals(filterCabang.trim())) {
      for (String kode : scope) {
        if (kode != null && !kode.isBlank()) {
          tags.add(kode.trim());
        }
      }
      return tags;
    }
    tags.add(filterCabang.trim());
    return tags;
  }

  private static BigDecimal toBigDecimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal bd) {
      return bd;
    }
    if (value instanceof Number n) {
      return new BigDecimal(n.toString());
    }
    return new BigDecimal(String.valueOf(value));
  }

  private List<RincianAba> sliceCabang(
      List<RincianAba> rows, String filterCabang, List<String> scope) {
    if (rows == null || rows.isEmpty()) {
      return List.of();
    }
    if (filterCabang == null || filterCabang.isBlank() || scope == null || scope.isEmpty()) {
      return List.of();
    }
    if (LaporanScopeService.KODE_KONSOL.equals(filterCabang.trim())) {
      Set<String> allowed = new LinkedHashSet<>(scope);
      return rows.stream().filter(r -> allowed.contains(r.getKodeCabang())).toList();
    }
    String kode = filterCabang.trim();
    return rows.stream().filter(r -> kode.equals(r.getKodeCabang())).toList();
  }

  /**
   * Cap kartu ABA dari tag cabang baris Debet pembukaan/penempatan (bukan home pengaju). Sumber dana
   * di sisi Kredit boleh beda cabang.
   */
  private String requireKodeCabangCapFromLine(String kodeCabang) {
    if (kodeCabang == null || kodeCabang.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Cabang baris Debet wajib diisi — menjadi cabang kartu Rincian ABA.");
    }
    String kode = kodeCabang.trim();
    cabangTrxJurnalService.assertCabangSiapUntukTag(kode);
    return kode;
  }

  /** Home pengaju — dipakai gate mutasi (edit/tutup/perpanjang) vs cap kartu. */
  private String resolveKodeCabangCap(Long actorUserId) {
    if (actorUserId == null) {
      return cabangTrxJurnalService.resolveHomePoster(null);
    }
    UserAccount actor =
        userAccountRepository
            .findById(actorUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan."));
    return cabangTrxJurnalService.resolveHomePoster(actor);
  }

  private void assertMutasiHome(RincianAba row, Long actorUserId) {
    if (row == null) {
      return;
    }
    String cap = row.getKodeCabang() == null ? "" : row.getKodeCabang().trim();
    String home = resolveKodeCabangCap(actorUserId);
    if (!home.equals(cap)) {
      throw new ApiException(HttpStatus.FORBIDDEN, MSG_MUTASI_NON_HOME);
    }
  }

  private RincianAbaDepositoAktifOptionResponse toAktifOption(RincianAba row) {
    return new RincianAbaDepositoAktifOptionResponse(
        row.getId(),
        row.getNomorRekening(),
        row.getNominal(),
        row.getBungaPa(),
        row.getJangkaWaktuBulan(),
        row.getTanggalBuka(),
        row.getTanggalJatuhTempo());
  }

  /** Deposito apa pun statusnya (untuk baca riwayat). */
  private RincianAba requireDeposito(Long id) {
    RincianAba row =
        repository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Rincian ABA tidak ditemukan."));
    if (!RincianAbaJenis.DEPOSITO.equals(row.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_EDIT_BUKAN_JENIS);
    }
    return row;
  }

  private RincianAba requireAktifDeposito(Long id) {
    RincianAba row = requireDeposito(id);
    if (!row.isAktif()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_EDIT_NONAKTIF);
    }
    return row;
  }

  private RincianAbaDepositoPerpanjanganListResponse toPerpanjanganList(RincianAba row) {
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate jto = row.getTanggalJatuhTempo();
    Integer jangka = row.getJangkaWaktuBulan();
    int nextUrutan = perpanjanganRepository.findMaxUrutanByRincianAbaId(row.getId()) + 1;
    boolean canPerpanjang =
        row.isAktif()
            && jto != null
            && jangka != null
            && jangka >= 1
            && !tanggalSistem.isBefore(jto);
    List<RincianAbaDepositoPerpanjanganItemResponse> items =
        perpanjanganRepository.findByRincianAbaIdOrderByUrutanAsc(row.getId()).stream()
            .map(
                p ->
                    new RincianAbaDepositoPerpanjanganItemResponse(
                        p.getId(),
                        p.getUrutan(),
                        p.getTanggalJtoAwal(),
                        p.getTanggalJtoBaru(),
                        p.getBungaPa(),
                        p.getCreatedAt()))
            .toList();
    return new RincianAbaDepositoPerpanjanganListResponse(
        tanggalSistem, jto, jangka, nextUrutan, canPerpanjang, items);
  }

  /** shared by Tabungan & Giro */
  private static boolean isDemandJenis(String jenis) {
    return RincianAbaJenis.TABUNGAN.equals(jenis) || RincianAbaJenis.GIRO.equals(jenis);
  }

  /** shared by Tabungan & Giro */
  private static void requireDemandJenis(String jenis) {
    if (!isDemandJenis(jenis)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jenis harus Tabungan atau Giro untuk operasi demand-deposit.");
    }
  }

  /** shared by Tabungan & Giro */
  private static Long demandParentCoaId(MasterTransaksiGlobal global, String jenis) {
    if (RincianAbaJenis.GIRO.equals(jenis)) {
      return global.getNonTunaiGiroCoaId();
    }
    return global.getNonTunaiTabunganCoaId();
  }

  /** Label Bahasa Indonesia untuk jenis demand-deposit. shared by Tabungan & Giro. */
  public static String demandJenisLabel(String jenis) {
    return RincianAbaJenis.GIRO.equals(jenis) ? "Giro" : "Tabungan";
  }

  /** shared by Tabungan & Giro */
  private static String demandLabel(String jenis) {
    return demandJenisLabel(jenis);
  }

  /** shared by Tabungan & Giro */
  private static String msgSudahAktif(String jenis) {
    return "Rekening "
        + demandLabel(jenis)
        + " untuk COA ini sudah aktif. Tidak dapat membuka lagi.";
  }

  /** shared by Tabungan & Giro */
  private static String msgBelumAktif(String jenis) {
    return "Tidak ada rekening " + demandLabel(jenis) + " aktif untuk COA ini.";
  }

  /** shared by Tabungan & Giro */
  private static String msgParentBelum(String jenis) {
    return "COA Non Tunai " + demandLabel(jenis) + " belum diatur di Master Transaksi.";
  }

  /** shared by Tabungan & Giro */
  private static String msgCoaBukanDemand(String jenis) {
    return "COA harus leaf di bawah induk Non Tunai " + demandLabel(jenis) + ".";
  }

  private static String msgNorekDuplikat(String jenis) {
    if (RincianAbaJenis.DEPOSITO.equals(jenis)) {
      return MSG_DEPOSITO_NOREK_DUPLIKAT;
    }
    // shared by Tabungan & Giro
    return MSG_DEMAND_NOREK_DUPLIKAT;
  }

  /** shared by Tabungan & Giro */
  private static String buildKetSistemBuka(String jenis, String norek) {
    return "Pembukaan rekening " + demandLabel(jenis) + " " + norek;
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String t = value.trim();
    return t.isEmpty() ? null : t;
  }
}
