package com.motokredit.master.transaksi.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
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
import com.motokredit.master.transaksi.web.dto.MasterTransaksiTitipanResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiUserOptionResponse;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiMappingItem;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiMappingRequest;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiTitipanRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master Transaksi — mapping per user + Titipan Nasabah global.
 * Jurnal AUTO = Module 6.3.
 */
@Service
public class MasterTransaksiService {

  public static final String MSG_COA_BELUM_DIATUR = "COA Belum diatur";

  /** Gate Setuju dropping / teller — pesan spesifik Titipan Nasabah. */
  public static final String MSG_TITIPAN_COA_BELUM =
      "COA Belum diatur — lengkapi COA Titipan Nasabah di Master Transaksi.";

  private final MasterTransaksiCoaMapRepository mapRepository;
  private final MasterTransaksiGlobalRepository globalRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;
  private final UserAccountRepository userAccountRepository;
  private final GlBalanceRepository glBalanceRepository;

  public MasterTransaksiService(
      MasterTransaksiCoaMapRepository mapRepository,
      MasterTransaksiGlobalRepository globalRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService,
      UserAccountRepository userAccountRepository,
      GlBalanceRepository glBalanceRepository) {
    this.mapRepository = mapRepository;
    this.globalRepository = globalRepository;
    this.coaRepository = coaRepository;
    this.coaService = coaService;
    this.userAccountRepository = userAccountRepository;
    this.glBalanceRepository = glBalanceRepository;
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
            : coaService.requireLeaf(request.titipanNasabahCoaId(), "Titipan Nasabah").getId();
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
    return getKasTellerSaldo(userId).saldo();
  }

  /** Saldo Kas Teller + meta COA untuk UI teller. */
  @Transactional(readOnly = true)
  public KasTellerSaldoResponse getKasTellerSaldo(Long userId) {
    Long coaId = requireKasTransaksiCoaId(userId);
    ChartOfAccount coa = coaRepository.findById(coaId).orElse(null);
    return buildCoaSaldo(coaId, coa == null ? null : coa.getKode(), coa == null ? null : coa.getNama());
  }

  /** Gate uang keluar dari Kas Teller — 400 jika saldo kurang dari nominal. */
  @Transactional(readOnly = true)
  public void requireSaldoKasTellerCukup(Long userId, BigDecimal nominal) {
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

  /** COA Kas Kasanah per user — mutasi Penerimaan/Pengembalian. */
  @Transactional(readOnly = true)
  public Long requireKasKasanahCoaId(Long userId) {
    MasterTransaksiCoaMap row =
        mapRepository
            .findByUserIdAndMappingCode(userId, MasterTransaksiMappingCodes.KAS_KASANAH)
            .orElse(null);
    if (row == null || row.getCoaDebitId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return row.getCoaDebitId();
  }

  /** Saldo Kas Kasanah + meta COA untuk UI teller (bentuk sama KasTellerSaldoResponse). */
  @Transactional(readOnly = true)
  public KasTellerSaldoResponse getKasKasanahSaldo(Long userId) {
    Long coaId = requireKasKasanahCoaId(userId);
    ChartOfAccount coa = coaRepository.findById(coaId).orElse(null);
    return buildCoaSaldo(coaId, coa == null ? null : coa.getKode(), coa == null ? null : coa.getNama());
  }

  /** Gate uang keluar dari Kas Kasanah (Penerimaan) — 400 jika saldo kurang dari nominal. */
  @Transactional(readOnly = true)
  public void requireSaldoKasKasanahCukup(Long userId, BigDecimal nominal) {
    BigDecimal saldo = getKasKasanahSaldo(userId).saldo();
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
    return new KasTellerSaldoResponse(coaId, saldo, kode, nama);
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
   * Gate setoran: Titipan + Kas Teller wajib; Non Tunai tambahan induk Non Tunai bersama.
   * Return mapping Non Tunai (boleh null untuk jalur Tunai).
   */
  @Transactional(readOnly = true)
  public MasterTransaksiCoaMap requireCompleteForSetoran(Long userId, String metode) {
    requireTitipanNasabahCoaId();
    requireKasTransaksiCoaId(userId);
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      return requireNonTunaiMapping(userId);
    }
    return null;
  }

  /**
   * Resolve pasangan postable setoran.
   * NON_TUNAI: Debet = leaf bank (turunan induk Non Tunai), Kredit = Titipan Nasabah.
   * TUNAI: Debet = Kas Teller, Kredit = Titipan Nasabah.
   */
  @Transactional(readOnly = true)
  public long[] resolveSetoranPostingPair(
      Long userId, MasterTransaksiCoaMap nonTunaiMapping, String metode, Long coaBankLeafId) {
    Long titipanId = requireTitipanNasabahCoaId();
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      Long bankLeaf =
          coaService
              .requireDescendantLeafOf(
                  requireBankParentId(nonTunaiMapping), coaBankLeafId, "Bank non tunai")
              .getId();
      return new long[] {bankLeaf, titipanId};
    }
    return new long[] {requireKasTransaksiCoaId(userId), titipanId};
  }

  /** Induk L2–L4 bank Non Tunai bersama per user — null jika mapping belum lengkap. */
  @Transactional(readOnly = true)
  public Long nonTunaiBankParentId(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTransaksiMappingCodes.NON_TUNAI)
        .filter(MasterTransaksiCoaMap::isLengkapForCode)
        .map(MasterTransaksiCoaMap::getCoaDebitId)
        .orElse(null);
  }

  /** @deprecated gunakan {@link #nonTunaiBankParentId(Long)} */
  @Transactional(readOnly = true)
  public Long transferBankParentId(Long userId) {
    return nonTunaiBankParentId(userId);
  }

  /**
   * Gate penarikan: Titipan + Kas Teller wajib; Non Tunai tambahan induk Non Tunai bersama.
   * Return mapping Non Tunai (boleh null untuk jalur Tunai).
   */
  @Transactional(readOnly = true)
  public MasterTransaksiCoaMap requireCompleteForPenarikan(Long userId, String metode) {
    requireTitipanNasabahCoaId();
    requireKasTransaksiCoaId(userId);
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      return requireNonTunaiMapping(userId);
    }
    return null;
  }

  /**
   * Resolve pasangan postable penarikan.
   * NON_TUNAI: Debet = Titipan Nasabah, Kredit = leaf bank (turunan induk Non Tunai bersama).
   * TUNAI: Debet = Titipan Nasabah, Kredit = Kas Teller.
   */
  @Transactional(readOnly = true)
  public long[] resolvePenarikanPostingPair(
      Long userId, MasterTransaksiCoaMap nonTunaiMapping, String metode, Long coaBankLeafId) {
    Long titipanId = requireTitipanNasabahCoaId();
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      Long bankLeaf =
          coaService
              .requireDescendantLeafOf(
                  requireBankParentId(nonTunaiMapping), coaBankLeafId, "Bank non tunai")
              .getId();
      return new long[] {titipanId, bankLeaf};
    }
    return new long[] {titipanId, requireKasTransaksiCoaId(userId)};
  }

  /** Alias — induk L2–L4 bank Non Tunai bersama. */
  @Transactional(readOnly = true)
  public Long penarikanNonTunaiBankParentId(Long userId) {
    return nonTunaiBankParentId(userId);
  }

  /** Kas Kasanah leaf per user — null jika belum di-mapping (exclude opsional). */
  @Transactional(readOnly = true)
  public Long kasKasanahCoaIdOrNull(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTransaksiMappingCodes.KAS_KASANAH)
        .map(MasterTransaksiCoaMap::getCoaDebitId)
        .orElse(null);
  }

  /** Alias — induk L2–L4 bank Non Tunai bersama. */
  @Transactional(readOnly = true)
  public Long pendapatanNonTunaiBankParentId(Long userId) {
    return nonTunaiBankParentId(userId);
  }

  /**
   * Gate pendapatan menurut sumber: TITIPAN (norek) / NON_TUNAI (bank) / TUNAI (kas teller).
   * Return mapping Non Tunai hanya jika channel NON_TUNAI.
   */
  @Transactional(readOnly = true)
  public MasterTransaksiCoaMap requireCompleteForPendapatan(Long userId, String channel) {
    String ch = normalizePendapatanChannel(channel);
    if ("TITIPAN".equals(ch)) {
      requireTitipanNasabahCoaId();
      return null;
    }
    if ("NON_TUNAI".equals(ch)) {
      return requireNonTunaiMapping(userId);
    }
    requireKasTransaksiCoaId(userId);
    return null;
  }

  /**
   * Resolve Debet sumber pendapatan + validasi.
   * Return {@code [coaDebitId]} — kredit = penempatan (dipilih terpisah).
   */
  @Transactional(readOnly = true)
  public Long resolvePendapatanSumberCoaId(
      Long userId,
      MasterTransaksiCoaMap nonTunaiMapping,
      String channel,
      Long coaBankLeafId) {
    String ch = normalizePendapatanChannel(channel);
    if ("TITIPAN".equals(ch)) {
      return requireTitipanNasabahCoaId();
    }
    if ("NON_TUNAI".equals(ch)) {
      return coaService
          .requireDescendantLeafOf(
              requireBankParentId(nonTunaiMapping), coaBankLeafId, "Bank non tunai")
          .getId();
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
    if (isExcludedPendapatanPenempatan(userId, sumberCoaId, coaPenempatanId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA penempatan tidak boleh Titipan Nasabah, COA sumber, Kas Kasanah, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu.");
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
    Long nonTunaiL4 = nonTunaiBankParentId(userId);
    if (nonTunaiL4 != null
        && coaService.collectSelfAndDescendantIds(nonTunaiL4).contains(leafId)) {
      return true;
    }
    return coaService.isLabaRugiExcludedFromTransaksi(leafId);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPendapatanPenempatanOptions(Long userId, Long sumberCoaId) {
    return coaService.listLeavesForTransaksi().stream()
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

  /** Alias — induk L2–L4 bank Non Tunai bersama. */
  @Transactional(readOnly = true)
  public Long biayaNonTunaiBankParentId(Long userId) {
    return nonTunaiBankParentId(userId);
  }

  /**
   * Gate biaya menurut channel penempatan: TITIPAN / NON_TUNAI / TUNAI.
   * Return mapping Non Tunai hanya jika channel NON_TUNAI.
   */
  @Transactional(readOnly = true)
  public MasterTransaksiCoaMap requireCompleteForBiaya(Long userId, String channel) {
    String ch = normalizeBiayaChannel(channel);
    if ("TITIPAN".equals(ch)) {
      requireTitipanNasabahCoaId();
      return null;
    }
    if ("NON_TUNAI".equals(ch)) {
      return requireNonTunaiMapping(userId);
    }
    requireKasTransaksiCoaId(userId);
    return null;
  }

  /**
   * Resolve Kredit channel biaya (penempatan UI): Titipan / bank leaf / Kas Teller.
   */
  @Transactional(readOnly = true)
  public Long resolveBiayaChannelCoaId(
      Long userId,
      MasterTransaksiCoaMap nonTunaiMapping,
      String channel,
      Long coaBankLeafId) {
    String ch = normalizeBiayaChannel(channel);
    if ("TITIPAN".equals(ch)) {
      return requireTitipanNasabahCoaId();
    }
    if ("NON_TUNAI".equals(ch)) {
      return coaService
          .requireDescendantLeafOf(
              requireBankParentId(nonTunaiMapping), coaBankLeafId, "Bank non tunai")
          .getId();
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
    if (isExcludedBiayaSumber(userId, channelCoaId, coaSumberId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA sumber tidak boleh Titipan Nasabah, COA penempatan, Kas Kasanah, pohon Non Tunai (bank), atau Laba / Rugi Tahun Berjalan/Lalu.");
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
    Long nonTunaiL4 = nonTunaiBankParentId(userId);
    if (nonTunaiL4 != null
        && coaService.collectSelfAndDescendantIds(nonTunaiL4).contains(leafId)) {
      return true;
    }
    return coaService.isLabaRugiExcludedFromTransaksi(leafId);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listBiayaSumberOptions(Long userId, Long channelCoaId) {
    return coaService.listLeavesForTransaksi().stream()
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
      row.setUpdatedBy(actorUserId);
      row.touchUpdatedAt();
      coaService.markUsed(row.getCoaDebitId());
      coaService.markUsed(row.getCoaCreditId());
      mapRepository.save(row);
    }

    return toResponse(user);
  }

  private MasterTransaksiCoaMap requireNonTunaiMapping(Long userId) {
    MasterTransaksiCoaMap row =
        mapRepository
            .findByUserIdAndMappingCode(userId, MasterTransaksiMappingCodes.NON_TUNAI)
            .orElse(null);
    if (row == null || !row.isLengkapForCode()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return row;
  }

  /** Induk L2–L4 bank dari baris NON_TUNAI (disimpan di coa_debit_id). */
  private Long requireBankParentId(MasterTransaksiCoaMap nonTunaiMapping) {
    if (nonTunaiMapping == null || nonTunaiMapping.getCoaDebitId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return nonTunaiMapping.getCoaDebitId();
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
    for (String code : MasterTransaksiMappingCodes.ALL) {
      MasterTransaksiCoaMap row = byCode.get(code);
      Long debitId = row == null ? null : row.getCoaDebitId();
      Long creditId = row == null ? null : row.getCoaCreditId();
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
    return new MasterTransaksiMappingResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        items,
        latest == null ? Instant.now() : latest);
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
