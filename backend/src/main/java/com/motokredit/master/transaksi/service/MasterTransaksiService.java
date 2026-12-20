package com.motokredit.master.transaksi.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.transaksi.domain.MasterTransaksiCoaMap;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.domain.MasterTransaksiMappingCodes;
import com.motokredit.master.transaksi.repo.MasterTransaksiCoaMapRepository;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import com.motokredit.master.transaksi.web.dto.KasTellerSaldoResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiMappingItemResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiMappingResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiNonTunaiResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiTitipanResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiUserOptionResponse;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiMappingItem;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiMappingRequest;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiNonTunaiRequest;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiTitipanRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master Transaksi — mapping Kas Teller per user + Titipan Nasabah / Non Tunai global.
 * Kas Kasanah memakai leaf COA yang dicentang Khasanah; saldo = slice home cabang user.
 * Jurnal AUTO = Module 6.3.
 */
@Service
public class MasterTransaksiService {

  public static final String MSG_COA_BELUM_DIATUR = "COA Belum diatur";

  /** Gate Setuju dropping / teller — pesan spesifik Titipan Nasabah. */
  public static final String MSG_TITIPAN_COA_BELUM =
      "COA Belum diatur — lengkapi COA Titipan Nasabah di Master Transaksi.";

  public static final String MSG_NON_TUNAI_OVERLAP =
      "COA Tabungan/Giro/Deposito tidak boleh overlap.";

  /** Gate picker transaksi: Kas Teller sibling / assign orang lain. */
  public static final String MSG_KAS_TELLER_COA_TERLARANG =
      "COA Kas Teller milik teller lain tidak dapat dipilih.";

  /** Gate assign Kas Teller — leaf Khasanah tidak boleh dipakai sebagai Kas Teller. */
  public static final String MSG_KAS_TELLER_KHASANAH_TERLARANG =
      "Leaf Khasanah tidak dapat dipilih sebagai Kas Teller.";

  /** Gate Ledger Lokal — COA Titipan Nasabah global tidak boleh dipilih. */
  public static final String MSG_TITIPAN_COA_TERLARANG_LEDGER =
      "COA Titipan Nasabah tidak dapat dipilih di Ledger Lokal.";

  /**
   * Free COA slot Inventaris/BDD (Pair 1 Kredit / Pair 2 Debet / Pair 2 Kredit) — COA Master
   * Transaksi terlarang.
   */
  public static final String MSG_AMOR_FREE_COA_TERLARANG =
      "COA %s tidak boleh memakai akun Master Transaksi (Titipan Nasabah atau Kas Kasanah/Kas"
          + " Teller).";

  private final MasterTransaksiCoaMapRepository mapRepository;
  private final MasterTransaksiGlobalRepository globalRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;
  private final UserAccountRepository userAccountRepository;
  private final GlBalanceRepository glBalanceRepository;
  private final JournalLineRepository journalLineRepository;

  public MasterTransaksiService(
      MasterTransaksiCoaMapRepository mapRepository,
      MasterTransaksiGlobalRepository globalRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService,
      UserAccountRepository userAccountRepository,
      GlBalanceRepository glBalanceRepository,
      JournalLineRepository journalLineRepository) {
    this.mapRepository = mapRepository;
    this.globalRepository = globalRepository;
    this.coaRepository = coaRepository;
    this.coaService = coaService;
    this.userAccountRepository = userAccountRepository;
    this.glBalanceRepository = glBalanceRepository;
    this.journalLineRepository = journalLineRepository;
  }

  @Transactional(readOnly = true)
  public List<MasterTransaksiUserOptionResponse> listUsers() {
    return userAccountRepository.findAll().stream()
        .sorted(
            (a, b) -> {
              int byName = a.getFullName().compareToIgnoreCase(b.getFullName());
              return byName != 0 ? byName : a.getUsername().compareToIgnoreCase(b.getUsername());
            })
        .map(
            u ->
                new MasterTransaksiUserOptionResponse(
                    u.getId(), u.getUsername(), u.getFullName(), u.isActive()))
        .toList();
  }

  @Transactional(readOnly = true)
  public MasterTransaksiTitipanResponse getTitipanNasabah() {
    return toTitipanResponse(requireGlobal());
  }

  @Transactional
  public MasterTransaksiTitipanResponse updateTitipanNasabah(
      Long actorUserId, UpdateMasterTransaksiTitipanRequest request) {
    MasterTransaksiGlobal row = requireGlobal();
    Long coaId =
        request == null || request.titipanNasabahCoaId() == null
            ? null
            : coaService
                .requireLeafForMapping(request.titipanNasabahCoaId(), "Titipan Nasabah")
                .getId();
    row.setTitipanNasabahCoaId(coaId);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    globalRepository.save(row);
    if (coaId != null) {
      coaService.markUsed(coaId);
    }
    return toTitipanResponse(row);
  }

  /** COA Titipan Nasabah global — wajib untuk dropping Setuju, setoran/penarikan/pemindahbukuan. */
  @Transactional(readOnly = true)
  public Long requireTitipanNasabahCoaId() {
    Long id = requireGlobal().getTitipanNasabahCoaId();
    if (id == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_TITIPAN_COA_BELUM);
    }
    return id;
  }

  @Transactional(readOnly = true)
  public MasterTransaksiNonTunaiResponse getNonTunai() {
    return toNonTunaiResponse(requireGlobal());
  }

  @Transactional
  public MasterTransaksiNonTunaiResponse updateNonTunai(
      Long actorUserId, UpdateMasterTransaksiNonTunaiRequest request) {
    MasterTransaksiGlobal row = requireGlobal();
    Long tabunganId =
        resolveNonTunaiParentOrNull(
            request == null ? null : request.tabunganCoaId(), "Tabungan");
    Long giroId =
        resolveNonTunaiParentOrNull(request == null ? null : request.giroCoaId(), "Giro");
    Long depositoId =
        resolveNonTunaiParentOrNull(
            request == null ? null : request.depositoCoaId(), "Deposito");
    assertNonTunaiNoOverlap(tabunganId, giroId, depositoId);
    row.setNonTunaiTabunganCoaId(tabunganId);
    row.setNonTunaiGiroCoaId(giroId);
    row.setNonTunaiDepositoCoaId(depositoId);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    globalRepository.save(row);
    coaService.markUsed(tabunganId);
    coaService.markUsed(giroId);
    coaService.markUsed(depositoId);
    return toNonTunaiResponse(row);
  }

  /** Id induk Non Tunai global yang sudah terisi (urut: Tabungan, Giro, Deposito). */
  @Transactional(readOnly = true)
  public List<Long> listGlobalNonTunaiParentIds() {
    MasterTransaksiGlobal row = requireGlobal();
    List<Long> out = new ArrayList<>(3);
    if (row.getNonTunaiTabunganCoaId() != null) {
      out.add(row.getNonTunaiTabunganCoaId());
    }
    if (row.getNonTunaiGiroCoaId() != null) {
      out.add(row.getNonTunaiGiroCoaId());
    }
    if (row.getNonTunaiDepositoCoaId() != null) {
      out.add(row.getNonTunaiDepositoCoaId());
    }
    return out;
  }

  /** True hanya jika ketiga induk global terisi. */
  @Transactional(readOnly = true)
  public boolean isNonTunaiLengkap() {
    return requireGlobal().isNonTunaiLengkap();
  }

  /** Gate Non Tunai — 400 jika belum ketiga induk valid. */
  @Transactional(readOnly = true)
  public void requireNonTunaiLengkap() {
    if (!isNonTunaiLengkap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
  }

  /**
   * Leaf bank harus turunan salah satu dari tiga induk Non Tunai global.
   * Gate lengkap dulu; di luar pohon → reject.
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireLeafUnderAnyNonTunaiParent(Long leafId) {
    requireNonTunaiLengkap();
    if (leafId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Bank non tunai wajib dipilih.");
    }
    ChartOfAccount leaf = coaService.requireLeafForTransaksi(leafId, "Bank non tunai");
    for (Long parentId : listGlobalNonTunaiParentIds()) {
      if (!Objects.equals(parentId, leafId)
          && coaService.collectSelfAndDescendantIds(parentId).contains(leafId)) {
        return leaf;
      }
    }
    throw new ApiException(
        HttpStatus.BAD_REQUEST,
        "COA Bank non tunai harus turunan dari induk Tabungan/Giro/Deposito.");
  }

  /**
   * Union leaf L5 aktif di bawah ketiga induk Non Tunai global.
   * Kosong sampai Non Tunai lengkap.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listUnionBankLeaves() {
    if (!isNonTunaiLengkap()) {
      return List.of();
    }
    Map<Long, CoaNodeResponse> byId = new LinkedHashMap<>();
    for (Long parentId : listGlobalNonTunaiParentIds()) {
      for (CoaNodeResponse node : coaService.listDescendantLeavesForTransaksi(parentId)) {
        byId.putIfAbsent(node.id(), node);
      }
    }
    return byId.values().stream().sorted(Comparator.comparing(CoaNodeResponse::kode)).toList();
  }

  @Transactional
  public MasterTransaksiMappingResponse getForUser(Long userId) {
    UserAccount user = requireUser(userId);
    ensureRows(userId);
    return toResponse(user);
  }

  /** COA Kas Teller per user — dipakai semua transaksi Tunai. */
  @Transactional(readOnly = true)
  public Long requireKasTransaksiCoaId(Long userId) {
    MasterTransaksiCoaMap row =
        mapRepository
            .findByUserIdAndMappingCode(userId, MasterTransaksiMappingCodes.KAS_TELLER)
            .orElse(null);
    if (row == null || row.getCoaDebitId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return row.getCoaDebitId();
  }

  /**
   * Saldo net Kas Teller user (GlBalance + natureNet root COA). 0 jika belum ada baris GL.
   */
  @Transactional(readOnly = true)
  public BigDecimal saldoKasTeller(Long userId) {
    requireKasTransaksiCoaId(userId);
    BigDecimal saldo = getKasTellerSaldo(userId).saldo();
    return saldo == null ? BigDecimal.ZERO : saldo;
  }

  /**
   * Saldo Kas Teller + meta COA untuk UI teller. Jika user belum di-bind Kas Teller, kembalikan
   * coaId/saldo null (FE tampilkan "Tidak ada Kas Teller") — tidak throw.
   */
  @Transactional(readOnly = true)
  public KasTellerSaldoResponse getKasTellerSaldo(Long userId) {
    Long coaId = kasTellerCoaIdOrNull(userId);
    if (coaId == null) {
      return new KasTellerSaldoResponse(null, null, null, null, false);
    }
    ChartOfAccount coa = coaRepository.findById(coaId).orElse(null);
    return buildCoaSaldo(coaId, coa == null ? null : coa.getKode(), coa == null ? null : coa.getNama());
  }

  /** Gate uang keluar dari Kas Teller — 400 jika belum di-bind atau saldo kurang dari nominal. */
  @Transactional(readOnly = true)
  public void requireSaldoKasTellerCukup(Long userId, BigDecimal nominal) {
    Long coaId = requireKasTransaksiCoaId(userId);
    if (allowsTransaksiSaldoNol(coaId)) {
      return;
    }
    BigDecimal saldo = saldoKasTeller(userId);
    if (saldo.compareTo(nominal) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo kas teller anda tidak mencukupi. Saldo: "
              + saldo.toPlainString()
              + ", nominal: "
              + nominal.toPlainString()
              + ".");
    }
  }

  /**
   * Gate sumber dana: saldo COA setelah mutasi Debet/Kredit tidak boleh negatif (natureNet).
   * Kas Teller milik user + net Kredit memakai pesan Kas Teller yang sudah ada.
   */
  @Transactional(readOnly = true)
  public void requireSaldoTidakNegatifSetelahJurnal(
      Long userId, Long coaId, BigDecimal sumDebet, BigDecimal sumKredit) {
    if (coaId == null) {
      return;
    }
    if (allowsTransaksiSaldoNol(coaId)) {
      return;
    }
    BigDecimal d = sumDebet == null ? BigDecimal.ZERO : sumDebet;
    BigDecimal c = sumKredit == null ? BigDecimal.ZERO : sumKredit;
    if (d.compareTo(BigDecimal.ZERO) == 0 && c.compareTo(BigDecimal.ZERO) == 0) {
      return;
    }

    Long ownKas = userId == null ? null : kasTellerCoaIdOrNull(userId);
    if (ownKas != null && ownKas.equals(coaId)) {
      // Aset: delta = D − C; negatif hanya jika Kredit neto > saldo.
      BigDecimal netKredit = c.subtract(d);
      if (netKredit.compareTo(BigDecimal.ZERO) > 0) {
        requireSaldoKasTellerCukup(userId, netKredit);
      }
      return;
    }

    KasTellerSaldoResponse cur = getCoaLeafSaldo(coaId);
    BigDecimal saldo = cur.saldo() == null ? BigDecimal.ZERO : cur.saldo();
    char root = NeracaService.rootDigit(cur.kode());
    BigDecimal delta =
        switch (root) {
          case '1', '5' -> d.subtract(c);
          case '2', '3', '4' -> c.subtract(d);
          default -> d.subtract(c);
        };
    if (saldo.add(delta).compareTo(BigDecimal.ZERO) < 0) {
      BigDecimal needed = delta.signum() < 0 ? delta.negate() : BigDecimal.ZERO;
      String label =
          cur.nama() != null && !cur.nama().isBlank()
              ? cur.nama()
              : (cur.kode() != null ? cur.kode() : ("COA #" + coaId));
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo "
              + label
              + " tidak mencukupi. Saldo: "
              + saldo.toPlainString()
              + ", nominal: "
              + needed.toPlainString()
              + ".");
    }
  }

  /**
   * Agregasi mutasi per COA (sum Debet / sum Kredit) lalu gate saldo tidak negatif. Dipakai
   * Ledger Lokal multi-line.
   */
  @Transactional(readOnly = true)
  public void requireSaldoTidakNegatifUntukMutasiPerCoa(
      Long userId, Map<Long, BigDecimal> sumDebetByCoa, Map<Long, BigDecimal> sumKreditByCoa) {
    Set<Long> coaIds = new HashSet<>();
    if (sumDebetByCoa != null) {
      coaIds.addAll(sumDebetByCoa.keySet());
    }
    if (sumKreditByCoa != null) {
      coaIds.addAll(sumKreditByCoa.keySet());
    }
    for (Long coaId : coaIds) {
      BigDecimal d =
          sumDebetByCoa == null ? BigDecimal.ZERO : sumDebetByCoa.getOrDefault(coaId, BigDecimal.ZERO);
      BigDecimal c =
          sumKreditByCoa == null
              ? BigDecimal.ZERO
              : sumKreditByCoa.getOrDefault(coaId, BigDecimal.ZERO);
      requireSaldoTidakNegatifSetelahJurnal(userId, coaId, d, c);
    }
  }

  /**
   * Leaf Kas Kasanah = COA yang dicentang Khasanah (singleton). Mapping per user diabaikan.
   * {@code userId} dipertahankan agar pemanggil lama tidak berubah.
   */
  @Transactional(readOnly = true)
  public Long requireKasKasanahCoaId(Long userId) {
    return coaService.requireKhasanahLeaf().getId();
  }

  /**
   * Saldo Kas Kasanah slice home cabang {@code userId} + meta leaf tercentang. Bentuk sama
   * KasTellerSaldoResponse.
   */
  @Transactional(readOnly = true)
  public KasTellerSaldoResponse getKasKasanahSaldo(Long userId) {
    ChartOfAccount coa = coaService.requireKhasanahLeaf();
    UserAccount user = requireUser(userId);
    return buildKasKasanahSaldoSlice(coa, resolveHomeBranch(user));
  }

  /**
   * Gate uang keluar dari Kas Kasanah (Penerimaan) — 400 jika slice home cabang user kurang dari
   * nominal. Hormati Allow Negative Saldo pada leaf tercentang.
   */
  @Transactional(readOnly = true)
  public void requireSaldoKasKasanahCukup(Long userId, BigDecimal nominal) {
    Long coaId = requireKasKasanahCoaId(userId);
    if (allowsTransaksiSaldoNol(coaId)) {
      return;
    }
    BigDecimal saldo = getKasKasanahSaldo(userId).saldo();
    if (saldo == null) {
      saldo = BigDecimal.ZERO;
    }
    if (saldo.compareTo(nominal) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo kas kasanah tidak mencukupi. Saldo: "
              + saldo.toPlainString()
              + ", nominal: "
              + nominal.toPlainString()
              + ".");
    }
  }

  /**
   * Saldo net leaf COA (GlBalance + natureNet). 400 jika coaId bukan leaf aktif.
   * Dipakai bank/giro Non Tunai dan strip saldo dinamis.
   */
  @Transactional(readOnly = true)
  public KasTellerSaldoResponse getCoaLeafSaldo(Long coaId) {
    ChartOfAccount coa = coaService.requireLeaf(coaId, "COA");
    return buildCoaSaldo(coa.getId(), coa.getKode(), coa.getNama());
  }

  /** Gate uang keluar dari leaf bank/giro — 400 jika saldo kurang dari nominal. */
  @Transactional(readOnly = true)
  public void requireSaldoGiroCukup(Long coaId, BigDecimal nominal) {
    if (allowsTransaksiSaldoNol(coaId)) {
      return;
    }
    BigDecimal saldo = getCoaLeafSaldo(coaId).saldo();
    if (saldo.compareTo(nominal) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo giro tidak mencukupi. Saldo: "
              + saldo.toPlainString()
              + ", nominal: "
              + nominal.toPlainString()
              + ".");
    }
  }

  /** Saldo net leaf via GlBalance + natureNet. 0 jika belum ada baris GL. */
  private KasTellerSaldoResponse buildCoaSaldo(Long coaId, String kode, String nama) {
    GlBalance bal = glBalanceRepository.findById(coaId).orElse(null);
    BigDecimal debet = bal == null || bal.getSaldoDebet() == null ? BigDecimal.ZERO : bal.getSaldoDebet();
    BigDecimal kredit =
        bal == null || bal.getSaldoKredit() == null ? BigDecimal.ZERO : bal.getSaldoKredit();
    BigDecimal saldo = NeracaService.natureNet(NeracaService.rootDigit(kode), debet, kredit);
    boolean transaksiSaldoNol =
        coaId != null && coaRepository.findById(coaId).map(ChartOfAccount::isTransaksiSaldoNol).orElse(false);
    return new KasTellerSaldoResponse(coaId, saldo, kode, nama, transaksiSaldoNol);
  }

  /** Leaf dicentang Allow Negative Saldo: jurnal boleh meski saldo tidak cukup. */
  private boolean allowsTransaksiSaldoNol(Long coaId) {
    if (coaId == null) {
      return false;
    }
    return coaRepository.findById(coaId).map(ChartOfAccount::isTransaksiSaldoNol).orElse(false);
  }

  /** Gate mutasi Kas Kasanah ↔ Kas Teller. */
  @Transactional(readOnly = true)
  public void requireCompleteForKasKasanah(Long userId) {
    requireKasTransaksiCoaId(userId);
    requireKasKasanahCoaId(userId);
  }

  /**
   * Resolve pasangan jurnal Kas Kasanah.
   * Penerimaan: Dr Kas Teller, Cr Kas Kasanah.
   * Pengembalian: Dr Kas Kasanah, Cr Kas Teller.
   * Return {@code [coaDebitId, coaCreditId]}.
   */
  @Transactional(readOnly = true)
  public long[] resolveKasKasanahPair(Long userId, String jenis) {
    requireCompleteForKasKasanah(userId);
    Long kasTransaksi = requireKasTransaksiCoaId(userId);
    Long kasKasanah = requireKasKasanahCoaId(userId);
    String j = normalizeKasKasanahJenis(jenis);
    if ("PENERIMAAN".equals(j)) {
      return new long[] {kasTransaksi, kasKasanah};
    }
    return new long[] {kasKasanah, kasTransaksi};
  }

  public static String normalizeKasKasanahJenis(String jenis) {
    if (jenis == null || jenis.isBlank()) {
      throw new IllegalArgumentException("Jenis Kas Kasanah wajib (PENERIMAAN atau PENGEMBALIAN).");
    }
    String j = jenis.trim().toUpperCase();
    if ("PENERIMAAN".equals(j) || "PENGEMBALIAN".equals(j)) {
      return j;
    }
    throw new IllegalArgumentException("Jenis Kas Kasanah harus PENERIMAAN atau PENGEMBALIAN.");
  }

  /**
   * Gate setoran: Titipan + Kas Teller wajib; Non Tunai wajib ketiga induk global.
   */
  @Transactional(readOnly = true)
  public void requireCompleteForSetoran(Long userId, String metode) {
    requireTitipanNasabahCoaId();
    requireKasTransaksiCoaId(userId);
    if ("NON_TUNAI".equals(normalizeMetode(metode))) {
      requireNonTunaiLengkap();
    }
  }

  /**
   * Resolve pasangan postable setoran.
   * NON_TUNAI: Debet = leaf bank (turunan salah satu induk Non Tunai global), Kredit = Titipan.
   * TUNAI: Debet = Kas Teller, Kredit = Titipan Nasabah.
   */
  @Transactional(readOnly = true)
  public long[] resolveSetoranPostingPair(Long userId, String metode, Long coaBankLeafId) {
    Long titipanId = requireTitipanNasabahCoaId();
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      return new long[] {requireLeafUnderAnyNonTunaiParent(coaBankLeafId).getId(), titipanId};
    }
    return new long[] {requireKasTransaksiCoaId(userId), titipanId};
  }

  /**
   * Gate penarikan: Titipan + Kas Teller wajib; Non Tunai wajib ketiga induk global.
   */
  @Transactional(readOnly = true)
  public void requireCompleteForPenarikan(Long userId, String metode) {
    requireTitipanNasabahCoaId();
    requireKasTransaksiCoaId(userId);
    if ("NON_TUNAI".equals(normalizeMetode(metode))) {
      requireNonTunaiLengkap();
    }
  }

  /**
   * Resolve pasangan postable penarikan.
   * NON_TUNAI: Debet = Titipan Nasabah, Kredit = leaf bank (union Non Tunai global).
   * TUNAI: Debet = Titipan Nasabah, Kredit = Kas Teller.
   */
  @Transactional(readOnly = true)
  public long[] resolvePenarikanPostingPair(Long userId, String metode, Long coaBankLeafId) {
    Long titipanId = requireTitipanNasabahCoaId();
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      return new long[] {titipanId, requireLeafUnderAnyNonTunaiParent(coaBankLeafId).getId()};
    }
    return new long[] {titipanId, requireKasTransaksiCoaId(userId)};
  }

  /**
   * Leaf Kas Kasanah tercentang — null jika belum ada. Mapping per user diabaikan. {@code userId}
   * dipertahankan agar pemanggil lama tidak berubah.
   */
  @Transactional(readOnly = true)
  public Long kasKasanahCoaIdOrNull(Long userId) {
    return coaService.findKhasanahLeaf().map(ChartOfAccount::getId).orElse(null);
  }

  /** Kas Teller leaf per user — null jika belum di-mapping. */
  @Transactional(readOnly = true)
  public Long kasTellerCoaIdOrNull(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTransaksiMappingCodes.KAS_TELLER)
        .map(MasterTransaksiCoaMap::getCoaDebitId)
        .orElse(null);
  }

  /** Semua COA yang sudah di-assign sebagai KAS_TELLER ke user mana pun. */
  @Transactional(readOnly = true)
  public Set<Long> collectAssignedKasTellerCoaIds() {
    Set<Long> ids = new HashSet<>();
    for (MasterTransaksiCoaMap row :
        mapRepository.findByMappingCode(MasterTransaksiMappingCodes.KAS_TELLER)) {
      if (row.getCoaDebitId() != null) {
        ids.add(row.getCoaDebitId());
      }
    }
    return ids;
  }

  /** Leaf Khasanah tercentang (paling banyak satu). Mapping KAS_KASANAH per user diabaikan. */
  @Transactional(readOnly = true)
  public Set<Long> collectAssignedKasKasanahCoaIds() {
    Set<Long> ids = new HashSet<>();
    Long khasanahId = kasKasanahCoaIdOrNull(null);
    if (khasanahId != null) {
      ids.add(khasanahId);
    }
    return ids;
  }

  /**
   * COA terlarang untuk free slot Inventaris/BDD: Titipan Nasabah, leaf Khasanah tercentang, dan
   * semua Kas Teller (semua user). Non Tunai Tabungan/Giro/Deposito boleh dipilih.
   */
  @Transactional(readOnly = true)
  public Set<Long> collectReservedCoaIdsForAmorFreeSlots() {
    Set<Long> reserved = new HashSet<>();
    MasterTransaksiGlobal global = requireGlobal();
    if (global.getTitipanNasabahCoaId() != null) {
      reserved.add(global.getTitipanNasabahCoaId());
    }
    reserved.addAll(collectAssignedKasKasanahCoaIds());
    reserved.addAll(collectAssignedKasTellerCoaIds());
    return reserved;
  }

  @Transactional(readOnly = true)
  public boolean isReservedForAmorFreeSlot(Long coaId) {
    if (coaId == null) {
      return false;
    }
    return collectReservedCoaIdsForAmorFreeSlots().contains(coaId);
  }

  /** Double protection submit/preview free slot Inventaris/BDD. */
  @Transactional(readOnly = true)
  public void requireNotReservedForAmorFreeSlot(Long coaId, String label) {
    if (isReservedForAmorFreeSlot(coaId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, String.format(MSG_AMOR_FREE_COA_TERLARANG, label));
    }
  }

  /**
   * Leaf yang disembunyikan di picker Menu Transaksi terkait Kas Teller:
   *
   * <ul>
   *   <li>User belum assign KAS_TELLER — semua COA yang sudah di-assign sebagai KAS_TELLER ke
   *       user mana pun
   *   <li>User sudah assign — semua sibling leaf di bawah induk yang sama (kecuali leaf miliknya)
   * </ul>
   *
   * Master Transaksi (assign) tidak memakai gate ini.
   */
  @Transactional(readOnly = true)
  public Set<Long> collectHiddenKasTellerLeafIdsForUser(Long userId) {
    Long own = kasTellerCoaIdOrNull(userId);
    if (own == null) {
      return collectAssignedKasTellerCoaIds();
    }
    Set<Long> hidden = new HashSet<>();
    ChartOfAccount ownCoa = coaRepository.findById(own).orElse(null);
    if (ownCoa == null || ownCoa.getParent() == null) {
      return hidden;
    }
    Long parentId = ownCoa.getParent().getId();
    for (ChartOfAccount sibling : coaRepository.findByParentIdOrderByKodeAsc(parentId)) {
      if (!Objects.equals(own, sibling.getId())) {
        hidden.add(sibling.getId());
      }
    }
    return hidden;
  }

  @Transactional(readOnly = true)
  public boolean isHiddenKasTellerLeafForUser(Long userId, Long leafId) {
    if (leafId == null) {
      return true;
    }
    return collectHiddenKasTellerLeafIdsForUser(userId).contains(leafId);
  }

  /** Double protection submit — 400 jika leaf terlarang untuk user. */
  @Transactional(readOnly = true)
  public void requireKasTellerLeafAllowedForUser(Long userId, Long leafId) {
    if (isHiddenKasTellerLeafForUser(userId, leafId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_KAS_TELLER_COA_TERLARANG);
    }
  }

  /**
   * Leaf picker Ledger Lokal — gate Kas Teller sibling/assign orang lain, plus COA Titipan
   * Nasabah global (Master Transaksi) disembunyikan.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listLeavesForTransaksiPicker(Long userId) {
    Set<Long> hidden = new HashSet<>(collectHiddenKasTellerLeafIdsForUser(userId));
    Long titipan = requireGlobal().getTitipanNasabahCoaId();
    if (titipan != null) {
      hidden.add(titipan);
    }
    coaService.findKhasanahLeaf().ifPresent(k -> hidden.add(k.getId()));
    return coaService.listLeavesForTransaksi().stream()
        .filter(n -> !hidden.contains(n.id()))
        .toList();
  }

  @Transactional(readOnly = true)
  public boolean isTitipanNasabahLeaf(Long leafId) {
    if (leafId == null) {
      return false;
    }
    Long titipan = requireGlobal().getTitipanNasabahCoaId();
    return titipan != null && titipan.equals(leafId);
  }

  /** Double protection submit Ledger Lokal — 400 jika leaf Titipan Nasabah. */
  @Transactional(readOnly = true)
  public void requireTitipanNasabahLeafNotForLedgerLokal(Long leafId) {
    if (isTitipanNasabahLeaf(leafId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_TITIPAN_COA_TERLARANG_LEDGER);
    }
  }

  /**
   * Gate pendapatan menurut sumber: TITIPAN (norek) / NON_TUNAI (bank) / TUNAI (kas teller).
   */
  @Transactional(readOnly = true)
  public void requireCompleteForPendapatan(Long userId, String channel) {
    String ch = normalizePendapatanChannel(channel);
    if ("TITIPAN".equals(ch)) {
      requireTitipanNasabahCoaId();
      return;
    }
    if ("NON_TUNAI".equals(ch)) {
      requireNonTunaiLengkap();
      return;
    }
    requireKasTransaksiCoaId(userId);
  }

  /**
   * Resolve Debet sumber pendapatan + validasi.
   * Return coaDebitId — kredit = penempatan (dipilih terpisah).
   */
  @Transactional(readOnly = true)
  public Long resolvePendapatanSumberCoaId(Long userId, String channel, Long coaBankLeafId) {
    String ch = normalizePendapatanChannel(channel);
    if ("TITIPAN".equals(ch)) {
      return requireTitipanNasabahCoaId();
    }
    if ("NON_TUNAI".equals(ch)) {
      return requireLeafUnderAnyNonTunaiParent(coaBankLeafId).getId();
    }
    return requireKasTransaksiCoaId(userId);
  }

  /**
   * Leaf penempatan pendapatan: bebas kecuali Titipan, sumber, Kas Kasanah, dan pohon
   * Non Tunai (bank).
   */
  @Transactional(readOnly = true)
  public Long requirePendapatanPenempatanCoaId(
      Long userId, Long sumberCoaId, Long coaPenempatanId) {
    if (coaPenempatanId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA penempatan dana wajib dipilih.");
    }
    coaService.requireLeafForTransaksi(coaPenempatanId, "Penempatan dana");
    requireKasTellerLeafAllowedForUser(userId, coaPenempatanId);
    if (isExcludedPendapatanPenempatan(userId, sumberCoaId, coaPenempatanId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA penempatan tidak boleh Titipan Nasabah, COA sumber, Kas Kasanah, Kas Teller milik teller lain, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu.");
    }
    return coaPenempatanId;
  }

  @Transactional(readOnly = true)
  public boolean isExcludedPendapatanPenempatan(
      Long userId, Long sumberCoaId, Long leafId) {
    if (leafId == null) {
      return true;
    }
    if (sumberCoaId != null && sumberCoaId.equals(leafId)) {
      return true;
    }
    Long titipan = requireGlobal().getTitipanNasabahCoaId();
    if (titipan != null && titipan.equals(leafId)) {
      return true;
    }
    Long kasKasanah = kasKasanahCoaIdOrNull(userId);
    if (kasKasanah != null && kasKasanah.equals(leafId)) {
      return true;
    }
    if (isUnderAnyNonTunaiParent(leafId)) {
      return true;
    }
    return coaService.isLabaRugiExcludedFromTransaksi(leafId);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPendapatanPenempatanOptions(Long userId, Long sumberCoaId) {
    Set<Long> hiddenKasTeller = collectHiddenKasTellerLeafIdsForUser(userId);
    return coaService.listLeavesForTransaksi().stream()
        .filter(n -> !hiddenKasTeller.contains(n.id()))
        .filter(n -> !isExcludedPendapatanPenempatan(userId, sumberCoaId, n.id()))
        .toList();
  }

  public static String normalizePendapatanChannel(String channel) {
    if (channel == null || channel.isBlank()) {
      throw new IllegalArgumentException("Channel sumber pendapatan wajib.");
    }
    String c = channel.trim().toUpperCase();
    if ("TITIPAN".equals(c) || "TUNAI".equals(c) || "NON_TUNAI".equals(c)) {
      return c;
    }
    throw new IllegalArgumentException("Channel sumber harus TITIPAN, TUNAI, atau NON_TUNAI.");
  }

  /** Infer channel dari pasangan norek + bank (saling eksklusif). */
  public static String inferPendapatanChannel(String norek, Long coaBankLeafId) {
    boolean hasNorek = norek != null && !norek.isBlank();
    boolean hasBank = coaBankLeafId != null;
    if (hasNorek && hasBank) {
      throw new IllegalArgumentException(
          "Sumber dana tidak boleh mengisi norek dan bank sekaligus.");
    }
    if (hasNorek) {
      return "TITIPAN";
    }
    if (hasBank) {
      return "NON_TUNAI";
    }
    return "TUNAI";
  }

  /**
   * Gate biaya menurut channel penempatan: TITIPAN / NON_TUNAI / TUNAI.
   */
  @Transactional(readOnly = true)
  public void requireCompleteForBiaya(Long userId, String channel) {
    String ch = normalizeBiayaChannel(channel);
    if ("TITIPAN".equals(ch)) {
      requireTitipanNasabahCoaId();
      return;
    }
    if ("NON_TUNAI".equals(ch)) {
      requireNonTunaiLengkap();
      return;
    }
    requireKasTransaksiCoaId(userId);
  }

  /**
   * Resolve Kredit channel biaya (penempatan UI): Titipan / bank leaf / Kas Teller.
   */
  @Transactional(readOnly = true)
  public Long resolveBiayaChannelCoaId(Long userId, String channel, Long coaBankLeafId) {
    String ch = normalizeBiayaChannel(channel);
    if ("TITIPAN".equals(ch)) {
      return requireTitipanNasabahCoaId();
    }
    if ("NON_TUNAI".equals(ch)) {
      return requireLeafUnderAnyNonTunaiParent(coaBankLeafId).getId();
    }
    return requireKasTransaksiCoaId(userId);
  }

  /**
   * Leaf sumber biaya (Debet): bebas kecuali Titipan, channel, Kas Kasanah, dan pohon
   * Non Tunai (bank).
   */
  @Transactional(readOnly = true)
  public Long requireBiayaSumberCoaId(Long userId, Long channelCoaId, Long coaSumberId) {
    if (coaSumberId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA sumber dana wajib dipilih.");
    }
    coaService.requireLeafForTransaksi(coaSumberId, "Sumber dana");
    requireKasTellerLeafAllowedForUser(userId, coaSumberId);
    if (isExcludedBiayaSumber(userId, channelCoaId, coaSumberId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA sumber tidak boleh Titipan Nasabah, COA penempatan, Kas Kasanah, Kas Teller milik teller lain, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu.");
    }
    return coaSumberId;
  }

  @Transactional(readOnly = true)
  public boolean isExcludedBiayaSumber(Long userId, Long channelCoaId, Long leafId) {
    if (leafId == null) {
      return true;
    }
    if (channelCoaId != null && channelCoaId.equals(leafId)) {
      return true;
    }
    Long titipan = requireGlobal().getTitipanNasabahCoaId();
    if (titipan != null && titipan.equals(leafId)) {
      return true;
    }
    Long kasKasanah = kasKasanahCoaIdOrNull(userId);
    if (kasKasanah != null && kasKasanah.equals(leafId)) {
      return true;
    }
    if (isUnderAnyNonTunaiParent(leafId)) {
      return true;
    }
    return coaService.isLabaRugiExcludedFromTransaksi(leafId);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listBiayaSumberOptions(Long userId, Long channelCoaId) {
    Set<Long> hiddenKasTeller = collectHiddenKasTellerLeafIdsForUser(userId);
    return coaService.listLeavesForTransaksi().stream()
        .filter(n -> !hiddenKasTeller.contains(n.id()))
        .filter(n -> !isExcludedBiayaSumber(userId, channelCoaId, n.id()))
        .toList();
  }

  public static String normalizeBiayaChannel(String channel) {
    if (channel == null || channel.isBlank()) {
      throw new IllegalArgumentException("Channel penempatan biaya wajib.");
    }
    String c = channel.trim().toUpperCase();
    if ("TITIPAN".equals(c) || "TUNAI".equals(c) || "NON_TUNAI".equals(c)) {
      return c;
    }
    throw new IllegalArgumentException("Channel penempatan harus TITIPAN, TUNAI, atau NON_TUNAI.");
  }

  /** Infer channel penempatan biaya dari norek XOR bank (saling eksklusif). */
  public static String inferBiayaChannel(String norek, Long coaBankLeafId) {
    boolean hasNorek = norek != null && !norek.isBlank();
    boolean hasBank = coaBankLeafId != null;
    if (hasNorek && hasBank) {
      throw new IllegalArgumentException(
          "Penempatan dana tidak boleh mengisi norek dan bank sekaligus.");
    }
    if (hasNorek) {
      return "TITIPAN";
    }
    if (hasBank) {
      return "NON_TUNAI";
    }
    return "TUNAI";
  }

  @Transactional
  public MasterTransaksiMappingResponse update(
      Long userId, Long actorUserId, UpdateMasterTransaksiMappingRequest request) {
    UserAccount user = requireUser(userId);
    ensureRows(userId);

    if (request == null || request.mappings() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request mapping Master Transaksi wajib diisi.");
    }

    Map<String, MasterTransaksiCoaMap> byCode = new HashMap<>();
    for (MasterTransaksiCoaMap row : mapRepository.findByUserIdOrderByMappingCodeAsc(userId)) {
      byCode.put(row.getMappingCode(), row);
    }

    for (UpdateMasterTransaksiMappingItem item : request.mappings()) {
      if (item == null || item.mappingCode() == null || item.mappingCode().isBlank()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Kode mapping wajib diisi.");
      }
      String code = item.mappingCode().trim();
      if (!MasterTransaksiMappingCodes.ALL.contains(code)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Kode mapping tidak dikenal: " + code);
      }
      if (MasterTransaksiMappingCodes.KAS_KASANAH.equals(code)) {
        // Klien lama masih boleh mengirim KAS_KASANAH; runtime memakai leaf Khasanah tercentang.
        continue;
      }
      MasterTransaksiCoaMap row = byCode.get(code);
      if (row == null) {
        throw new ApiException(
            HttpStatus.INTERNAL_SERVER_ERROR, "Baris mapping " + code + " belum diinisialisasi.");
      }
      boolean debitReq = MasterTransaksiMappingCodes.debitRequired(code);
      boolean creditReq = MasterTransaksiMappingCodes.creditRequired(code);
      if (!debitReq && item.coaDebitId() != null) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Mapping " + MasterTransaksiMappingCodes.labelOf(code) + " tidak mengisi COA Debet di master.");
      }
      if (!creditReq && item.coaCreditId() != null) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Mapping "
                + MasterTransaksiMappingCodes.labelOf(code)
                + " tidak mengisi COA Kredit di master.");
      }
      row.setCoaDebitId(
          debitReq
              ? resolveSideOrNull(
                  item.coaDebitId(),
                  "Debet " + code,
                  MasterTransaksiMappingCodes.debitAllowsParent(code))
              : null);
      row.setCoaCreditId(
          creditReq
              ? resolveSideOrNull(
                  item.coaCreditId(),
                  "Kredit " + code,
                  MasterTransaksiMappingCodes.creditAllowsParent(code))
              : null);
      if (MasterTransaksiMappingCodes.KAS_TELLER.equals(code)
          && row.getCoaDebitId() != null
          && coaService.isKhasanahLeaf(row.getCoaDebitId())) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_KAS_TELLER_KHASANAH_TERLARANG);
      }
      row.setUpdatedBy(actorUserId);
      row.touchUpdatedAt();
      coaService.markUsed(row.getCoaDebitId());
      coaService.markUsed(row.getCoaCreditId());
      mapRepository.save(row);
    }

    return toResponse(user);
  }

  private Long resolveNonTunaiParentOrNull(Long coaId, String label) {
    if (coaId == null) {
      return null;
    }
    return coaService.requireHeaderParentLevel2to4(coaId, label).getId();
  }

  /**
   * Tolak jika dua induk sama, satu ancestor/descendant yang lain, atau set leaf keturunan
   * beririsan. Simpan dibatalkan seluruhnya.
   */
  private void assertNonTunaiNoOverlap(Long tabunganId, Long giroId, Long depositoId) {
    List<Long> ids = new ArrayList<>(3);
    if (tabunganId != null) {
      ids.add(tabunganId);
    }
    if (giroId != null) {
      ids.add(giroId);
    }
    if (depositoId != null) {
      ids.add(depositoId);
    }
    if (ids.size() < 2) {
      return;
    }
    Set<Long> seen = new HashSet<>();
    for (Long id : ids) {
      if (!seen.add(id)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NON_TUNAI_OVERLAP);
      }
    }
    List<Set<Long>> trees = new ArrayList<>(ids.size());
    List<Set<Long>> leafSets = new ArrayList<>(ids.size());
    for (Long id : ids) {
      Set<Long> tree = coaService.collectSelfAndDescendantIds(id);
      trees.add(tree);
      Set<Long> leaves = new HashSet<>();
      for (Long nodeId : tree) {
        ChartOfAccount coa = coaRepository.findById(nodeId).orElse(null);
        if (coa != null && coa.getLevel() == 5) {
          leaves.add(nodeId);
        }
      }
      leafSets.add(leaves);
    }
    for (int i = 0; i < ids.size(); i++) {
      for (int j = i + 1; j < ids.size(); j++) {
        if (trees.get(i).contains(ids.get(j)) || trees.get(j).contains(ids.get(i))) {
          throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NON_TUNAI_OVERLAP);
        }
        Set<Long> intersect = new HashSet<>(leafSets.get(i));
        intersect.retainAll(leafSets.get(j));
        if (!intersect.isEmpty()) {
          throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NON_TUNAI_OVERLAP);
        }
      }
    }
  }

  private boolean isUnderAnyNonTunaiParent(Long leafId) {
    if (leafId == null) {
      return false;
    }
    for (Long parentId : listGlobalNonTunaiParentIds()) {
      if (Objects.equals(parentId, leafId)
          || coaService.collectSelfAndDescendantIds(parentId).contains(leafId)) {
        return true;
      }
    }
    return false;
  }

  private void ensureRows(Long userId) {
    for (String code : MasterTransaksiMappingCodes.ALL) {
      if (mapRepository.findByUserIdAndMappingCode(userId, code).isEmpty()) {
        MasterTransaksiCoaMap row = new MasterTransaksiCoaMap();
        row.setUserId(userId);
        row.setMappingCode(code);
        mapRepository.save(row);
      }
    }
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

  private UserAccount requireUser(Long userId) {
    return userAccountRepository
        .findById(userId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan."));
  }

  private String normalizeMetode(String metode) {
    try {
      return MasterTransaksiMappingCodes.normalizeChannelMetode(metode);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
  }

  private Long resolveSideOrNull(Long coaId, String label, boolean allowsParent) {
    if (coaId == null) {
      return null;
    }
    if (allowsParent) {
      return coaService.requireHeaderParentLevel2to4(coaId, label).getId();
    }
    return coaService.requireLeaf(coaId, label).getId();
  }

  private MasterTransaksiTitipanResponse toTitipanResponse(MasterTransaksiGlobal row) {
    Long coaId = row.getTitipanNasabahCoaId();
    return new MasterTransaksiTitipanResponse(
        coaId, labelOf(coaId), row.isTitipanLengkap(), row.getUpdatedAt());
  }

  private MasterTransaksiNonTunaiResponse toNonTunaiResponse(MasterTransaksiGlobal row) {
    return new MasterTransaksiNonTunaiResponse(
        row.getNonTunaiTabunganCoaId(),
        labelOf(row.getNonTunaiTabunganCoaId()),
        row.getNonTunaiGiroCoaId(),
        labelOf(row.getNonTunaiGiroCoaId()),
        row.getNonTunaiDepositoCoaId(),
        labelOf(row.getNonTunaiDepositoCoaId()),
        row.isNonTunaiLengkap(),
        row.getUpdatedAt());
  }

  private MasterTransaksiMappingResponse toResponse(UserAccount user) {
    List<MasterTransaksiMappingItemResponse> items = new ArrayList<>();
    Instant latest = null;
    Map<String, MasterTransaksiCoaMap> byCode = new HashMap<>();
    for (MasterTransaksiCoaMap row : mapRepository.findByUserIdOrderByMappingCodeAsc(user.getId())) {
      byCode.put(row.getMappingCode(), row);
      if (latest == null || row.getUpdatedAt().isAfter(latest)) {
        latest = row.getUpdatedAt();
      }
    }
    Long khasanahId = kasKasanahCoaIdOrNull(user.getId());
    for (String code : MasterTransaksiMappingCodes.ALL) {
      MasterTransaksiCoaMap row = byCode.get(code);
      Long debitId = row == null ? null : row.getCoaDebitId();
      Long creditId = row == null ? null : row.getCoaCreditId();
      if (MasterTransaksiMappingCodes.KAS_KASANAH.equals(code)) {
        debitId = khasanahId;
        creditId = null;
      }
      boolean lengkap = MasterTransaksiMappingCodes.isLengkap(code, debitId, creditId);
      items.add(
          new MasterTransaksiMappingItemResponse(
              code,
              MasterTransaksiMappingCodes.labelOf(code),
              debitId,
              labelOf(debitId),
              creditId,
              labelOf(creditId),
              MasterTransaksiMappingCodes.debitRequired(code),
              MasterTransaksiMappingCodes.creditRequired(code),
              MasterTransaksiMappingCodes.debitAllowsParent(code),
              MasterTransaksiMappingCodes.creditAllowsParent(code),
              MasterTransaksiMappingCodes.debitUsesGlobalTitipan(code),
              MasterTransaksiMappingCodes.creditUsesGlobalTitipan(code),
              lengkap));
    }
    String homeBranch = resolveHomeBranch(user);
    BigDecimal kasKasanahSaldo = null;
    String kasKasanahKode = null;
    String kasKasanahNama = null;
    if (khasanahId != null) {
      ChartOfAccount khasanah = coaRepository.findById(khasanahId).orElse(null);
      if (khasanah != null) {
        KasTellerSaldoResponse slice = buildKasKasanahSaldoSlice(khasanah, homeBranch);
        kasKasanahSaldo = slice.saldo();
        kasKasanahKode = slice.kode();
        kasKasanahNama = slice.nama();
      }
    }
    return new MasterTransaksiMappingResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        items,
        latest == null ? Instant.now() : latest,
        homeBranch,
        kasKasanahSaldo,
        kasKasanahKode,
        kasKasanahNama);
  }

  /** Home cabang user; kosong → pusat {@code 001}. */
  private String resolveHomeBranch(UserAccount user) {
    if (user == null || user.getHomeBranch() == null || user.getHomeBranch().isBlank()) {
      return MasterCabangService.KODE_PUSAT;
    }
    return user.getHomeBranch().trim();
  }

  /**
   * Nature net leaf Khasanah hanya dari jurnal bertag {@code homeBranch}. Tidak memakai {@code
   * gl_balances} global.
   */
  private KasTellerSaldoResponse buildKasKasanahSaldoSlice(ChartOfAccount coa, String homeBranch) {
    BigDecimal[] dk = sumDebetKreditCurrentForCabang(coa.getId(), homeBranch);
    BigDecimal saldo =
        NeracaService.natureNet(NeracaService.rootDigit(coa.getKode()), dk[0], dk[1]);
    return new KasTellerSaldoResponse(
        coa.getId(), saldo, coa.getKode(), coa.getNama(), coa.isTransaksiSaldoNol());
  }

  private BigDecimal[] sumDebetKreditCurrentForCabang(Long coaId, String cabang) {
    if (coaId == null || cabang == null || cabang.isBlank()) {
      return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
    }
    List<Object[]> rows = journalLineRepository.sumDebetKreditCurrentForCabang(coaId, cabang);
    if (rows == null || rows.isEmpty() || rows.get(0) == null) {
      return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
    }
    Object[] row = rows.get(0);
    return new BigDecimal[] {toBigDecimal(row[0]), toBigDecimal(row[1])};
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

  private String labelOf(Long coaId) {
    if (coaId == null) {
      return null;
    }
    return coaRepository
        .findById(coaId)
        .map(c -> c.getKode() + " — " + c.getNama())
        .orElse(null);
  }
}
