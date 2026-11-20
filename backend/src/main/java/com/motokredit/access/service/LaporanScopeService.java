package com.motokredit.access.service;

import com.motokredit.access.LaporanScopeKeys;
import com.motokredit.access.domain.UserLaporanScope;
import com.motokredit.access.repo.UserLaporanScopeRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared scope resolver Master Laporan (Cabang §17 / playbook PHASE 15.2).
 *
 * <p>Persist hanya {@code 00X}; {@code 000} = turunan (semua cabang aktif tercentang).
 */
@Service
public class LaporanScopeService {

  public static final String KODE_KONSOL = "000";

  private final UserLaporanScopeRepository scopeRepository;
  private final UserAccountRepository userAccountRepository;
  private final MasterCabangService masterCabangService;

  public LaporanScopeService(
      UserLaporanScopeRepository scopeRepository,
      UserAccountRepository userAccountRepository,
      MasterCabangService masterCabangService) {
    this.scopeRepository = scopeRepository;
    this.userAccountRepository = userAccountRepository;
    this.masterCabangService = masterCabangService;
  }

  /** List kode cabang konkret dalam scope user (sorted). SA = semua slot. */
  @Transactional(readOnly = true)
  public List<String> resolveScope(UserAccount user) {
    if (user == null) {
      return List.of();
    }
    if (user.isSa()) {
      return listKodeCabangSemua();
    }
    return scopeRepository.findByUserId(user.getId()).stream()
        .map(UserLaporanScope::getKodeCabang)
        .sorted()
        .toList();
  }

  @Transactional(readOnly = true)
  public List<String> resolveScope(Long userId) {
    if (userId == null) {
      return List.of();
    }
    return userAccountRepository
        .findById(userId)
        .map(this::resolveScope)
        .orElse(List.of());
  }

  /**
   * Apakah user punya mode konsolidasi {@code 000}: semua cabang <em>aktif</em> tercentang (atau
   * SA).
   */
  @Transactional(readOnly = true)
  public boolean hasKonsol000(UserAccount user) {
    if (user == null) {
      return false;
    }
    if (user.isSa()) {
      return true;
    }
    Set<String> aktif = new LinkedHashSet<>(listKodeCabangAktif());
    if (aktif.isEmpty()) {
      return false;
    }
    Set<String> scope = new LinkedHashSet<>(resolveScope(user));
    return scope.containsAll(aktif);
  }

  @Transactional(readOnly = true)
  public boolean inScope(UserAccount user, String kodeCabang) {
    if (user == null || kodeCabang == null) {
      return false;
    }
    if (KODE_KONSOL.equals(kodeCabang.trim())) {
      return hasKonsol000(user);
    }
    String kode = normalizeConcreteCabang(kodeCabang);
    if (user.isSa()) {
      return listKodeCabangSemua().contains(kode);
    }
    return scopeRepository.existsByUserIdAndKodeCabang(user.getId(), kode);
  }

  /**
   * Default filter Cabang (§17.4 / §18.2): home bila ∈ scope; else kode terkecil dalam scope; scope
   * kosong → {@code null}.
   */
  @Transactional(readOnly = true)
  public String defaultFilterCabang(UserAccount user) {
    List<String> scope = resolveScope(user);
    if (scope.isEmpty()) {
      return null;
    }
    String home = user.getHomeBranch();
    if (home != null && scope.contains(home)) {
      return home;
    }
    return scope.get(0);
  }

  @Transactional(readOnly = true)
  public boolean isScopeEmpty(UserAccount user) {
    return resolveScope(user).isEmpty();
  }

  public String emptyScopeMessage() {
    return LaporanScopeKeys.MSG_SCOPE_KOSONG;
  }

  /**
   * Ganti scope user. Payload boleh berisi {@code 000} (= semua slot). SA: innate semua cabang —
   * tidak boleh dikosongkan.
   */
  @Transactional
  public List<String> replaceScope(Long userId, List<String> kodeCabangList) {
    UserAccount user =
        userAccountRepository
            .findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));

    Set<String> allCabang = new LinkedHashSet<>(listKodeCabangSemua());
    Set<String> desired = new TreeSet<>();

    if (user.isSa()) {
      // SA innate 000 — selalu semua slot
      desired.addAll(allCabang);
    } else if (kodeCabangList != null) {
      boolean wantAll = false;
      for (String raw : kodeCabangList) {
        if (raw == null || raw.isBlank()) {
          continue;
        }
        String kode = raw.trim();
        if (KODE_KONSOL.equals(kode)) {
          wantAll = true;
          break;
        }
        desired.add(normalizeConcreteCabang(kode));
      }
      if (wantAll) {
        desired.clear();
        desired.addAll(allCabang);
      }
    }

    for (String kode : desired) {
      if (!allCabang.contains(kode)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Cabang " + kode + " tidak terdaftar.");
      }
    }

    if (user.isSa() && desired.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Scope Super Admin tidak boleh dikosongkan (000 innate).");
    }

    scopeRepository.deleteByUserId(userId);
    scopeRepository.flush();
    List<UserLaporanScope> rows = new ArrayList<>();
    for (String kode : desired) {
      rows.add(new UserLaporanScope(userId, kode));
    }
    scopeRepository.saveAll(rows);
    return List.copyOf(desired);
  }

  /** User baru non-SA → centang HOME saja. SA → semua slot. */
  @Transactional
  public void onUserCreated(UserAccount user) {
    if (user == null || user.getId() == null) {
      return;
    }
    if (user.isSa()) {
      replaceScope(user.getId(), List.of(KODE_KONSOL));
      return;
    }
    String home =
        user.getHomeBranch() == null || user.getHomeBranch().isBlank()
            ? MasterCabangService.KODE_PUSAT
            : user.getHomeBranch().trim();
    replaceScope(user.getId(), List.of(home));
  }

  /**
   * Redeem BRANCH: SA auto-centang {@code 00X} baru; user biasa — centang lama tetap, kode baru
   * kosong (tidak diisi).
   */
  @Transactional
  public void onBranchSlotCreated(String kodeBaru) {
    String kode = normalizeConcreteCabang(kodeBaru);
    for (UserAccount user : userAccountRepository.findAll()) {
      if (!user.isSa()) {
        continue;
      }
      if (!scopeRepository.existsByUserIdAndKodeCabang(user.getId(), kode)) {
        scopeRepository.save(new UserLaporanScope(user.getId(), kode));
      }
    }
  }

  private List<String> listKodeCabangSemua() {
    return masterCabangService.listAll().stream().map(MasterCabang::getKodeCabang).sorted().toList();
  }

  private List<String> listKodeCabangAktif() {
    return masterCabangService.listAll().stream()
        .filter(MasterCabang::isAktif)
        .map(MasterCabang::getKodeCabang)
        .sorted()
        .toList();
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
}
