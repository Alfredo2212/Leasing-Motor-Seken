package com.motokredit.access.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.domain.UserHakOtorisasi;
import com.motokredit.access.domain.UserLimits;
import com.motokredit.access.repo.UserHakOtorisasiRepository;
import com.motokredit.access.repo.UserLimitsRepository;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HakLimitService {

  /** Konsol UI fast-input saja — bukan jalur cek/persist runtime (Cabang §14). */
  public static final String KODE_KONSOL = "000";

  private final UserHakOtorisasiRepository hakRepository;
  private final UserLimitsRepository limitsRepository;
  private final PendingOtorisasiChecker pendingOtorisasiChecker;
  private final UserAccountRepository userAccountRepository;
  private final MasterCabangService masterCabangService;

  public HakLimitService(
      UserHakOtorisasiRepository hakRepository,
      UserLimitsRepository limitsRepository,
      PendingOtorisasiChecker pendingOtorisasiChecker,
      UserAccountRepository userAccountRepository,
      MasterCabangService masterCabangService) {
    this.hakRepository = hakRepository;
    this.limitsRepository = limitsRepository;
    this.pendingOtorisasiChecker = pendingOtorisasiChecker;
    this.userAccountRepository = userAccountRepository;
    this.masterCabangService = masterCabangService;
  }

  /** Union distinct jenis di semua cabang (SA = ALL). Untuk /me & gate kasar. */
  @Transactional(readOnly = true)
  public List<String> resolveHak(UserAccount user) {
    if (user == null) {
      return List.of();
    }
    if (user.isSa()) {
      return List.copyOf(HakOtorisasiCodes.ALL);
    }
    return hakRepository.findByUserId(user.getId()).stream()
        .map(UserHakOtorisasi::getJenisOtorisasi)
        .distinct()
        .sorted()
        .toList();
  }

  /** Map jenis → list kode_cabang konkret (sorted). SA: semua jenis × semua slot cabang. */
  @Transactional(readOnly = true)
  public Map<String, List<String>> resolveHakByCabang(UserAccount user) {
    Map<String, List<String>> out = new LinkedHashMap<>();
    if (user == null) {
      return out;
    }
    List<String> cabangs = listKodeCabangSemua();
    if (user.isSa()) {
      for (String jenis : HakOtorisasiCodes.ALL) {
        out.put(jenis, List.copyOf(cabangs));
      }
      return out;
    }
    Map<String, Set<String>> tmp = new LinkedHashMap<>();
    for (String jenis : HakOtorisasiCodes.ALL) {
      tmp.put(jenis, new TreeSet<>());
    }
    for (UserHakOtorisasi row : hakRepository.findByUserId(user.getId())) {
      tmp.computeIfAbsent(row.getJenisOtorisasi(), k -> new TreeSet<>()).add(row.getKodeCabang());
    }
    for (Map.Entry<String, Set<String>> e : tmp.entrySet()) {
      out.put(e.getKey(), List.copyOf(e.getValue()));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public boolean hasHak(UserAccount user, String jenis, String kodeCabang) {
    if (user == null || jenis == null || kodeCabang == null) {
      return false;
    }
    if (user.isSa()) {
      return HakOtorisasiCodes.isValid(jenis);
    }
    String kode = normalizeConcreteCabang(kodeCabang);
    return hakRepository.existsByUserIdAndJenisOtorisasiAndKodeCabang(user.getId(), jenis, kode);
  }

  @Transactional(readOnly = true)
  public boolean hasHak(Long userId, String jenis, String kodeCabang) {
    if (userId == null) {
      return false;
    }
    return userAccountRepository.findById(userId).map(u -> hasHak(u, jenis, kodeCabang)).orElse(false);
  }

  /** Limit di home cabang user (overlimit /me). */
  @Transactional(readOnly = true)
  public UserLimitsDto resolveLimits(Long userId) {
    if (userId == null) {
      return emptyLimits();
    }
    String home =
        userAccountRepository
            .findById(userId)
            .map(UserAccount::getHomeBranch)
            .orElse(MasterCabangService.KODE_PUSAT);
    return resolveLimits(userId, home);
  }

  @Transactional(readOnly = true)
  public UserLimitsDto resolveLimits(Long userId, String kodeCabang) {
    String kode = normalizeConcreteCabang(kodeCabang);
    return limitsRepository
        .findByUserIdAndKodeCabang(userId, kode)
        .map(this::toDto)
        .orElseGet(this::emptyLimits);
  }

  @Transactional(readOnly = true)
  public Map<String, UserLimitsDto> resolveLimitsByCabang(Long userId) {
    Map<String, UserLimitsDto> out = new TreeMap<>();
    if (userId == null) {
      return out;
    }
    for (String kode : listKodeCabangSemua()) {
      out.put(kode, emptyLimits());
    }
    for (UserLimits row : limitsRepository.findByUserId(userId)) {
      out.put(row.getKodeCabang(), toDto(row));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public BigDecimal resolveLimitByJenis(Long userId, String limitJenis) {
    return resolveLimitByJenis(userId, limitJenis, null);
  }

  /**
   * @param kodeCabang null → home user (pengaju / teller)
   */
  @Transactional(readOnly = true)
  public BigDecimal resolveLimitByJenis(Long userId, String limitJenis, String kodeCabang) {
    UserLimitsDto lim =
        kodeCabang == null || kodeCabang.isBlank()
            ? resolveLimits(userId)
            : resolveLimits(userId, kodeCabang);
    String key = limitJenis == null ? "" : limitJenis.trim().toUpperCase();
    return switch (key) {
      case LimitJenisCodes.SETORAN -> lim.limitSetoran();
      case LimitJenisCodes.PENARIKAN -> lim.limitPenarikan();
      case LimitJenisCodes.PEMINDAHBUKUAN -> lim.limitPemindahbukuan();
      case LimitJenisCodes.PENDAPATAN -> lim.limitPendapatan();
      case LimitJenisCodes.BIAYA -> lim.limitBiaya();
      case LimitJenisCodes.KAS_KASANAH -> lim.limitKasKasanah();
      case LimitJenisCodes.LEDGER -> lim.limitLedger();
      case LimitJenisCodes.REVERSAL -> lim.limitReversal();
      case LimitJenisCodes.INVENTARIS -> lim.limitInventaris();
      case LimitJenisCodes.BDD -> lim.limitBdd();
      case LimitJenisCodes.PERSEDIAAN -> lim.limitPersediaan();
      default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis limit tidak dikenal: " + limitJenis);
    };
  }

  /**
   * Replace HAK per cabang. Input: jenis → list kode konkret (`000` diganti jadi semua slot).
   * Cabut jenis X diblok jika tidak ada sisa cabang untuk X dan masih ada otorisasi MENUNGGU.
   */
  @Transactional
  public Map<String, List<String>> replaceHakByCabang(
      Long userId, Map<String, List<String>> hakByJenis) {
    Set<String> allCabang = new LinkedHashSet<>(listKodeCabangSemua());
    Map<String, Set<String>> desired = new LinkedHashMap<>();
    for (String jenis : HakOtorisasiCodes.ALL) {
      desired.put(jenis, new TreeSet<>());
    }

    if (hakByJenis != null) {
      for (Map.Entry<String, List<String>> e : hakByJenis.entrySet()) {
        String jenis = e.getKey() == null ? "" : e.getKey().trim();
        if (!HakOtorisasiCodes.isValid(jenis)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Jenis HAK OTORISASI tidak dikenal: " + jenis);
        }
        Set<String> codes = desired.get(jenis);
        if (e.getValue() == null) {
          continue;
        }
        boolean wantAll = false;
        for (String raw : e.getValue()) {
          if (raw == null || raw.isBlank()) {
            continue;
          }
          String kode = raw.trim();
          if (KODE_KONSOL.equals(kode)) {
            wantAll = true;
            break;
          }
          codes.add(normalizeConcreteCabang(kode));
        }
        if (wantAll) {
          codes.clear();
          codes.addAll(allCabang);
        }
      }
    }

    Map<String, Set<String>> current = new LinkedHashMap<>();
    for (String jenis : HakOtorisasiCodes.ALL) {
      current.put(jenis, new TreeSet<>());
    }
    for (UserHakOtorisasi row : hakRepository.findByUserId(userId)) {
      current
          .computeIfAbsent(row.getJenisOtorisasi(), k -> new TreeSet<>())
          .add(row.getKodeCabang());
    }

    for (String jenis : HakOtorisasiCodes.ALL) {
      Set<String> next = desired.get(jenis);
      Set<String> prev = current.get(jenis);
      if (prev != null && !prev.isEmpty() && (next == null || next.isEmpty())) {
        if (pendingOtorisasiChecker.hasPendingForAssignee(userId, jenis)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Tidak dapat mencabut HAK "
                  + jenis
                  + " karena masih ada otorisasi MENUNGGU untuk user ini");
        }
      }
    }

    hakRepository.deleteByUserId(userId);
    hakRepository.flush();
    List<UserHakOtorisasi> rows = new ArrayList<>();
    for (Map.Entry<String, Set<String>> e : desired.entrySet()) {
      for (String kode : e.getValue()) {
        if (!allCabang.contains(kode)) {
          throw new ApiException(HttpStatus.BAD_REQUEST, "Cabang " + kode + " tidak terdaftar.");
        }
        rows.add(new UserHakOtorisasi(userId, e.getKey(), kode));
      }
    }
    hakRepository.saveAll(rows);

    Map<String, List<String>> result = new LinkedHashMap<>();
    for (Map.Entry<String, Set<String>> e : desired.entrySet()) {
      result.put(e.getKey(), List.copyOf(e.getValue()));
    }
    return result;
  }

  /** Upsert limit per cabang konkret (`000` diabaikan / ditolak). */
  @Transactional
  public Map<String, UserLimitsDto> upsertLimitsByCabang(
      Long userId, Map<String, UserLimitsDto> limitsByCabang) {
    Set<String> allCabang = new LinkedHashSet<>(listKodeCabangSemua());
    Map<String, UserLimitsDto> result = new TreeMap<>();

    if (limitsByCabang == null || limitsByCabang.isEmpty()) {
      for (String kode : allCabang) {
        result.put(kode, upsertOne(userId, kode, emptyLimits()));
      }
      return result;
    }

    for (Map.Entry<String, UserLimitsDto> e : limitsByCabang.entrySet()) {
      if (e.getKey() == null || e.getKey().isBlank() || KODE_KONSOL.equals(e.getKey().trim())) {
        continue;
      }
      String kode = normalizeConcreteCabang(e.getKey());
      if (!allCabang.contains(kode)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Cabang " + kode + " tidak terdaftar.");
      }
      result.put(kode, upsertOne(userId, kode, e.getValue()));
    }
    // Pastikan setiap slot punya baris (null) bila belum dikirim
    for (String kode : allCabang) {
      result.putIfAbsent(kode, resolveLimits(userId, kode));
    }
    return result;
  }

  /**
   * Kompatibilitas create-user: tulis limit kosong di home (dan pastikan slot lain ada baris
   * kosong).
   */
  @Transactional
  public UserLimitsDto upsertLimits(Long userId, UserLimitsDto limits) {
    String home =
        userAccountRepository
            .findById(userId)
            .map(UserAccount::getHomeBranch)
            .orElse(MasterCabangService.KODE_PUSAT);
    UserLimitsDto homeDto = upsertOne(userId, home, limits == null ? emptyLimits() : limits);
    for (String kode : listKodeCabangSemua()) {
      if (!kode.equals(home)) {
        limitsRepository
            .findByUserIdAndKodeCabang(userId, kode)
            .orElseGet(() -> limitsRepository.save(new UserLimits(userId, kode)));
      }
    }
    return homeDto;
  }

  /**
   * Side-effect redeem BRANCH (Cabang §14): slot baru → user biasa kosong; SA auto-centang semua
   * jenis di kode baru.
   */
  @Transactional
  public void onBranchSlotCreated(String kodeBaru) {
    String kode = normalizeConcreteCabang(kodeBaru);
    for (UserAccount user : userAccountRepository.findAll()) {
      if (!user.isSa()) {
        continue;
      }
      for (String jenis : HakOtorisasiCodes.ALL) {
        if (!hakRepository.existsByUserIdAndJenisOtorisasiAndKodeCabang(
            user.getId(), jenis, kode)) {
          hakRepository.save(new UserHakOtorisasi(user.getId(), jenis, kode));
        }
      }
      limitsRepository
          .findByUserIdAndKodeCabang(user.getId(), kode)
          .orElseGet(() -> limitsRepository.save(new UserLimits(user.getId(), kode)));
    }
  }

  private UserLimitsDto upsertOne(Long userId, String kodeCabang, UserLimitsDto limits) {
    UserLimitsDto src = limits == null ? emptyLimits() : limits;
    validateNonNegative(src.limitSetoran(), "Limit setoran");
    validateNonNegative(src.limitPenarikan(), "Limit penarikan");
    validateNonNegative(src.limitPemindahbukuan(), "Limit pemindahbukuan");
    validateNonNegative(src.limitPendapatan(), "Limit pendapatan");
    validateNonNegative(src.limitBiaya(), "Limit biaya");
    validateNonNegative(src.limitKasKasanah(), "Limit Kas Kasanah");
    validateNonNegative(src.limitLedger(), "Limit Ledger");
    validateNonNegative(src.limitReversal(), "Limit reversal");
    validateNonNegative(src.limitInventaris(), "Limit inventaris");
    validateNonNegative(src.limitBdd(), "Limit BDD");
    validateNonNegative(src.limitPersediaan(), "Limit persediaan");

    UserLimits row =
        limitsRepository
            .findByUserIdAndKodeCabang(userId, kodeCabang)
            .orElseGet(() -> new UserLimits(userId, kodeCabang));
    row.setLimitSetoran(src.limitSetoran());
    row.setLimitPenarikan(src.limitPenarikan());
    row.setLimitPemindahbukuan(src.limitPemindahbukuan());
    row.setLimitPendapatan(src.limitPendapatan());
    row.setLimitBiaya(src.limitBiaya());
    row.setLimitKasKasanah(src.limitKasKasanah());
    row.setLimitLedger(src.limitLedger());
    row.setLimitReversal(src.limitReversal());
    row.setLimitInventaris(src.limitInventaris());
    row.setLimitBdd(src.limitBdd());
    row.setLimitPersediaan(src.limitPersediaan());
    row.touchUpdatedAt();
    return toDto(limitsRepository.save(row));
  }

  private List<String> listKodeCabangSemua() {
    return masterCabangService.listAll().stream().map(MasterCabang::getKodeCabang).sorted().toList();
  }

  private String normalizeConcreteCabang(String kodeCabang) {
    if (kodeCabang == null || kodeCabang.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang wajib diisi.");
    }
    String kode = kodeCabang.trim();
    if (KODE_KONSOL.equals(kode)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Kode 000 hanya untuk isi cepat UI, bukan penyimpanan.");
    }
    if (!kode.matches("^[0-9]{3}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang tidak valid: " + kode);
    }
    return kode;
  }

  private void validateNonNegative(BigDecimal value, String label) {
    if (value != null && value.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, label + " tidak boleh negatif");
    }
  }

  private UserLimitsDto emptyLimits() {
    return new UserLimitsDto(null, null, null, null, null, null, null, null, null, null, null);
  }

  private UserLimitsDto toDto(UserLimits row) {
    return new UserLimitsDto(
        row.getLimitSetoran(),
        row.getLimitPenarikan(),
        row.getLimitPemindahbukuan(),
        row.getLimitPendapatan(),
        row.getLimitBiaya(),
        row.getLimitKasKasanah(),
        row.getLimitLedger(),
        row.getLimitReversal(),
        row.getLimitInventaris(),
        row.getLimitBdd(),
        row.getLimitPersediaan());
  }
}
