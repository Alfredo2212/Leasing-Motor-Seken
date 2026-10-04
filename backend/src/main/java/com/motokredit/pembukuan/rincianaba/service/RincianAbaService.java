package com.motokredit.pembukuan.rincianaba.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.master.transaksi.web.dto.KasTellerSaldoResponse;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.repo.RincianAbaRepository;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoAktifOptionResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoLeafResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoTreeResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaRowResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaTabunganLeafResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaTabunganTreeResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.UpdateRincianAbaBungaRequest;
import com.motokredit.pembukuan.rincianaba.web.dto.UpdateRincianAbaDepositoRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RincianAbaService {

  public static final String MSG_SUDAH_AKTIF =
      "Rekening Tabungan untuk COA ini sudah aktif. Tidak dapat membuka lagi.";
  public static final String MSG_BELUM_AKTIF =
      "Tidak ada rekening Tabungan aktif untuk COA ini.";
  public static final String MSG_COA_BUKAN_TABUNGAN =
      "COA harus leaf di bawah induk Non Tunai Tabungan.";
  public static final String MSG_PARENT_BELUM =
      "COA Non Tunai Tabungan belum diatur di Master Transaksi.";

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

  public static final String KET_SISTEM_PENEMPATAN_DEPOSITO = "Penempatan Deposito";
  public static final String KET_SISTEM_PENCAIRAN_DEPOSITO = "Pencairan Deposito";

  private final RincianAbaRepository repository;
  private final MasterTransaksiGlobalRepository globalRepository;
  private final MasterTransaksiService masterTransaksiService;
  private final CoaService coaService;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;

  public RincianAbaService(
      RincianAbaRepository repository,
      MasterTransaksiGlobalRepository globalRepository,
      MasterTransaksiService masterTransaksiService,
      CoaService coaService,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService) {
    this.repository = repository;
    this.globalRepository = globalRepository;
    this.masterTransaksiService = masterTransaksiService;
    this.coaService = coaService;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
  }

  /**
   * Tree Tabungan: semua leaf di bawah induk global Tabungan + baris rincian (boleh kosong) +
   * saldo COA + flag balance.
   */
  @Transactional(readOnly = true)
  public RincianAbaTabunganTreeResponse listTabunganTree() {
    MasterTransaksiGlobal global = requireGlobal();
    Long parentId = global.getNonTunaiTabunganCoaId();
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
        repository.findByJenisAndCoaIdInOrderByTanggalBukaDescIdDesc(
            RincianAbaJenis.TABUNGAN, leafIds)) {
      rowsByCoa.computeIfAbsent(row.getCoaId(), k -> new ArrayList<>()).add(row);
    }

    List<RincianAbaTabunganLeafResponse> out = new ArrayList<>(leaves.size());
    for (CoaNodeResponse leaf : leaves) {
      KasTellerSaldoResponse saldo = masterTransaksiService.getCoaLeafSaldo(leaf.id());
      List<RincianAbaRowResponse> rows =
          rowsByCoa.getOrDefault(leaf.id(), List.of()).stream().map(this::toRow).toList();
      RincianAba aktif =
          rowsByCoa.getOrDefault(leaf.id(), List.of()).stream()
              .filter(RincianAba::isAktif)
              .findFirst()
              .orElse(null);
      Boolean balance = null;
      if (aktif != null) {
        BigDecimal nominal = aktif.getNominal() == null ? BigDecimal.ZERO : aktif.getNominal();
        balance = nominal.compareTo(saldo.saldo()) == 0;
      }
      out.add(
          new RincianAbaTabunganLeafResponse(
              leaf.id(), leaf.kode(), leaf.nama(), saldo.saldo(), balance, rows));
    }
    return new RincianAbaTabunganTreeResponse(parentId, parentLabel, true, out);
  }

  /**
   * Tree Deposito: semua leaf di bawah induk global Deposito + baris penempatan (boleh kosong) +
   * saldo COA + flag balance (sum nominal AKTIF vs saldo).
   */
  @Transactional(readOnly = true)
  public RincianAbaDepositoTreeResponse listDepositoTree() {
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

    List<RincianAbaDepositoLeafResponse> out = new ArrayList<>(leaves.size());
    for (CoaNodeResponse leaf : leaves) {
      KasTellerSaldoResponse saldo = masterTransaksiService.getCoaLeafSaldo(leaf.id());
      List<RincianAba> leafRows = rowsByCoa.getOrDefault(leaf.id(), List.of());
      List<RincianAbaRowResponse> rows = leafRows.stream().map(this::toRow).toList();
      BigDecimal sumAktif =
          leafRows.stream()
              .filter(RincianAba::isAktif)
              .map(r -> r.getNominal() == null ? BigDecimal.ZERO : r.getNominal())
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      boolean balance = sumAktif.compareTo(saldo.saldo()) == 0;
      out.add(
          new RincianAbaDepositoLeafResponse(
              leaf.id(), leaf.kode(), leaf.nama(), saldo.saldo(), balance, rows));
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
    assertNomorRekeningUniqueInLeaf(row.getCoaId(), norek, row.getId());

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
    row.setTanggalJatuhTempo(computeTanggalJatuhTempo(tanggalBuka, jangka));
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    return toRow(repository.save(row));
  }

  /** Edit publik — hanya bunga (% p.a.). */
  @Transactional
  public RincianAbaRowResponse updateBunga(
      Long id, UpdateRincianAbaBungaRequest request, Long actorUserId) {
    RincianAba row =
        repository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Rincian ABA tidak ditemukan."));
    if (!RincianAbaJenis.TABUNGAN.equals(row.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Edit bunga hanya untuk Tabungan.");
    }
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
   * Internal — buka rekening Tabungan setelah post Ledger Lokal (debit leaf tanpa AKTIF).
   * Nominal diisi dari saldo COA setelah posting.
   */
  @Transactional
  public RincianAba openFromLedger(
      Long coaId,
      String nomorRekening,
      BigDecimal bungaPa,
      String keteranganUser,
      String sourceTxnType,
      Long sourceTxnId,
      Long actorUserId) {
    ChartOfAccount leaf = requireLeafUnderTabungan(coaId);
    if (repository.existsByJenisAndCoaIdAndStatus(
        RincianAbaJenis.TABUNGAN, leaf.getId(), RincianAbaStatus.AKTIF)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_SUDAH_AKTIF);
    }
    String norek = nomorRekening == null ? "" : nomorRekening.trim();
    if (norek.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening wajib diisi.");
    }
    if (norek.length() > 64) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening maksimal 64 karakter.");
    }
    if (bungaPa == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga wajib diisi.");
    }
    if (bungaPa.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga tidak boleh negatif.");
    }

    BigDecimal saldo = masterTransaksiService.getCoaLeafSaldo(leaf.getId()).saldo();
    RincianAba row = new RincianAba();
    row.setCoaId(leaf.getId());
    row.setJenis(RincianAbaJenis.TABUNGAN);
    row.setNomorRekening(norek);
    row.setNominal(saldo);
    row.setBungaPa(bungaPa);
    row.setTanggalBuka(systemDateService.current());
    row.setKeteranganSistem(buildKetSistemBuka(norek));
    row.setKeteranganUser(trimToNull(keteranganUser));
    row.setStatus(RincianAbaStatus.AKTIF);
    row.setSourceTxnType(trimToNull(sourceTxnType));
    row.setSourceTxnId(sourceTxnId);
    row.setCreatedBy(actorUserId);
    row.setUpdatedBy(actorUserId);
    return repository.save(row);
  }

  /**
   * Internal — tutup rekening Tabungan setelah post Ledger Lokal (kredit = saldo, checkbox
   * penutupan).
   */
  @Transactional
  public RincianAba closeFromLedger(
      Long coaId, String sourceTxnType, Long sourceTxnId, Long actorUserId) {
    ChartOfAccount leaf = requireLeafUnderTabungan(coaId);
    RincianAba aktif =
        repository
            .findByJenisAndCoaIdAndStatus(
                RincianAbaJenis.TABUNGAN, leaf.getId(), RincianAbaStatus.AKTIF)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, MSG_BELUM_AKTIF));
    aktif.setStatus(RincianAbaStatus.NONAKTIF);
    aktif.setNominal(BigDecimal.ZERO);
    aktif.setSourceTxnType(trimToNull(sourceTxnType));
    aktif.setSourceTxnId(sourceTxnId);
    aktif.setUpdatedBy(actorUserId);
    aktif.touchUpdatedAt();
    return repository.save(aktif);
  }

  /**
   * Internal — sinkron nominal baris AKTIF Tabungan ke saldo COA berjalan. No-op jika tidak ada
   * AKTIF Tabungan. Tidak menyentuh baris DEPOSITO (nominal penempatan bersifat tetap).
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
      return;
    }
    BigDecimal saldo = masterTransaksiService.getCoaLeafSaldo(coaId).saldo();
    aktif.setNominal(saldo);
    aktif.touchUpdatedAt();
    repository.save(aktif);
  }

  /** Apakah leaf punya Tabungan AKTIF (bukan Deposito). */
  @Transactional(readOnly = true)
  public boolean hasAktif(Long coaId) {
    return coaId != null
        && repository.existsByJenisAndCoaIdAndStatus(
            RincianAbaJenis.TABUNGAN, coaId, RincianAbaStatus.AKTIF);
  }

  @Transactional(readOnly = true)
  public boolean isLeafUnderTabungan(Long leafId) {
    return isLeafUnderNonTunaiParent(leafId, requireGlobal().getNonTunaiTabunganCoaId());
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

  @Transactional(readOnly = true)
  public void assertNomorRekeningUniqueInLeaf(Long coaId, String nomorRekening) {
    assertNomorRekeningUniqueInLeaf(coaId, nomorRekening, null);
  }

  @Transactional(readOnly = true)
  public void assertNomorRekeningUniqueInLeaf(Long coaId, String nomorRekening, Long excludeId) {
    String norek = nomorRekening == null ? "" : nomorRekening.trim();
    if (coaId == null || norek.isBlank()) {
      return;
    }
    boolean dup =
        excludeId == null
            ? repository.existsByJenisAndCoaIdAndNomorRekening(
                RincianAbaJenis.DEPOSITO, coaId, norek)
            : repository.existsByJenisAndCoaIdAndNomorRekeningAndIdNot(
                RincianAbaJenis.DEPOSITO, coaId, norek, excludeId);
    if (dup) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DEPOSITO_NOREK_DUPLIKAT);
    }
  }

  /**
   * Internal — penempatan Deposito setelah post Ledger Lokal (setiap Debet leaf Deposito). Nominal
   * tetap = nominal Debet; tidak disinkron dari saldo COA.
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
      Long actorUserId) {
    ChartOfAccount leaf = requireLeafUnderDeposito(coaId);
    String norek = nomorRekening == null ? "" : nomorRekening.trim();
    if (norek.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening wajib diisi.");
    }
    if (norek.length() > 64) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening maksimal 64 karakter.");
    }
    assertNomorRekeningUniqueInLeaf(leaf.getId(), norek);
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

  private ChartOfAccount requireLeafUnderTabungan(Long coaId) {
    Long parentId = requireGlobal().getNonTunaiTabunganCoaId();
    if (parentId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_PARENT_BELUM);
    }
    ChartOfAccount leaf = coaService.requireLeafForTransaksi(coaId, "Tabungan");
    if (Objects.equals(parentId, leaf.getId())
        || !coaService.collectSelfAndDescendantIds(parentId).contains(leaf.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BUKAN_TABUNGAN);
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
    return new RincianAbaRowResponse(
        row.getId(),
        row.getCoaId(),
        row.getJenis(),
        row.getNomorRekening(),
        row.getNominal(),
        row.getBungaPa(),
        row.getTanggalBuka(),
        row.getJangkaWaktuBulan(),
        row.getTanggalJatuhTempo(),
        row.getKeteranganSistem(),
        row.getKeteranganUser(),
        row.getStatus(),
        row.getSourceTxnType(),
        row.getSourceTxnId(),
        row.getCreatedAt(),
        row.getUpdatedAt());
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

  private static String buildKetSistemBuka(String norek) {
    return "Pembukaan rekening Tabungan " + norek;
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String t = value.trim();
    return t.isEmpty() ? null : t;
  }
}
