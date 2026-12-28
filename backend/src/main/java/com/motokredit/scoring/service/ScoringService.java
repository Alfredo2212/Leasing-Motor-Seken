package com.motokredit.scoring.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.scoring.domain.ScoringKredit;
import com.motokredit.scoring.domain.ScoringNomorCounter;
import com.motokredit.scoring.domain.ScoringStatus;
import com.motokredit.scoring.model.ScoringHasil;
import com.motokredit.scoring.model.ScoringHasil.RekapHasil;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringPesan;
import com.motokredit.scoring.repo.ScoringKreditRepository;
import com.motokredit.scoring.repo.ScoringNomorCounterRepository;
import com.motokredit.scoring.web.dto.ScoringDtos.Detail;
import com.motokredit.scoring.web.dto.ScoringDtos.HitungResponse;
import com.motokredit.scoring.web.dto.ScoringDtos.ListItem;
import com.motokredit.scoring.web.dto.ScoringDtos.PageResponse;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scoring Kredit: Draft → Final. Semua user bermenu {@code PENGAJUAN_SCORING} melihat semua record
 * (tanpa filter cabang). Hitung selalu memakai parameter snapshot milik record.
 */
@Service
public class ScoringService {

  static final ZoneId ZONE_WIB = ZoneId.of("Asia/Jakarta");
  static final String MSG_TIDAK_DITEMUKAN = "Scoring tidak ditemukan";
  static final String MSG_FINAL_UBAH = "Scoring sudah final dan tidak dapat diubah";
  static final String MSG_FINAL_HAPUS = "Scoring sudah final dan tidak dapat dihapus";
  static final String MSG_SUDAH_FINAL = "Scoring sudah final";
  static final String JUDUL_DRAFT = "Data scoring tidak valid";
  static final String JUDUL_FINAL = "Scoring belum dapat difinalkan";

  private final ScoringKreditRepository repository;
  private final ScoringNomorCounterRepository counterRepository;
  private final ScoringParameterService parameterService;
  private final ScoringCalculator calculator;
  private final ScoringValidator validator;
  private final UserAccountRepository userRepository;
  private final MenuAccessService menuAccessService;
  private final Clock clock;

  @Autowired
  public ScoringService(
      ScoringKreditRepository repository,
      ScoringNomorCounterRepository counterRepository,
      ScoringParameterService parameterService,
      ScoringCalculator calculator,
      ScoringValidator validator,
      UserAccountRepository userRepository,
      MenuAccessService menuAccessService) {
    this(
        repository,
        counterRepository,
        parameterService,
        calculator,
        validator,
        userRepository,
        menuAccessService,
        Clock.system(ZONE_WIB));
  }

  ScoringService(
      ScoringKreditRepository repository,
      ScoringNomorCounterRepository counterRepository,
      ScoringParameterService parameterService,
      ScoringCalculator calculator,
      ScoringValidator validator,
      UserAccountRepository userRepository,
      MenuAccessService menuAccessService,
      Clock clock) {
    this.repository = repository;
    this.counterRepository = counterRepository;
    this.parameterService = parameterService;
    this.calculator = calculator;
    this.validator = validator;
    this.userRepository = userRepository;
    this.menuAccessService = menuAccessService;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public PageResponse list(
      UserAccount actor,
      String q,
      String status,
      LocalDate from,
      LocalDate to,
      int page,
      int size) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    int safeSize = Math.min(100, Math.max(1, size));
    int safePage = Math.max(0, page);
    Page<ScoringKredit> result =
        repository.findAll(
            spec(q, normalStatus(status), from, to),
            PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
    Map<Long, String> names = names(result.getContent());
    List<ListItem> items = result.getContent().stream().map(row -> toItem(row, names)).toList();
    return new PageResponse(items, result.getTotalElements(), safePage, safeSize);
  }

  @Transactional(readOnly = true)
  public Detail get(UserAccount actor, long id) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    return toDetail(require(id));
  }

  @Transactional
  public Detail create(UserAccount actor, ScoringInput input) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    ScoringParameterData param = parameterService.current();
    tolakBilaBlocking(JUDUL_DRAFT, validator.validasiDraft(input, param));

    int tahun = LocalDate.now(clock).getYear();
    ScoringNomorCounter counter =
        counterRepository.lockByTahun(tahun).orElseGet(() -> new ScoringNomorCounter(tahun, 0));
    int next = counter.getLastUrut() + 1;
    counter.setLastUrut(next);
    counterRepository.save(counter);

    ScoringKredit row =
        new ScoringKredit(
            String.format("%04d/SCR/%d", next, tahun),
            tahun,
            next,
            param,
            kodeCabang(actor),
            actor.getId());
    terapkan(row, input, calculator.hitung(input, param));
    return toDetail(repository.save(row));
  }

  @Transactional
  public Detail update(UserAccount actor, long id, ScoringInput input) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    ScoringKredit row = lock(id);
    if (row.isFinal()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_FINAL_UBAH);
    }
    ScoringParameterData param = row.getParameterSnapshot();
    tolakBilaBlocking(JUDUL_DRAFT, validator.validasiDraft(input, param));
    terapkan(row, input, calculator.hitung(input, param));
    row.touchUpdatedAt();
    return toDetail(repository.save(row));
  }

  /** Validasi level final atas data tersimpan; Simpan Draft dulu bila ada perubahan di layar. */
  @Transactional
  public Detail finalkan(UserAccount actor, long id) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    ScoringKredit row = lock(id);
    if (row.isFinal()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_FINAL);
    }
    ScoringParameterData param = row.getParameterSnapshot();
    ScoringHasil hasil = calculator.hitung(row.getInput(), param);
    tolakBilaBlocking(JUDUL_FINAL, validator.validasiFinal(row.getInput(), param, hasil));
    terapkan(row, row.getInput(), hasil);
    row.setStatus(ScoringStatus.FINAL);
    row.setFinalizedAt(Instant.now(clock));
    row.touchUpdatedAt();
    return toDetail(repository.save(row));
  }

  @Transactional
  public void delete(UserAccount actor, long id) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    ScoringKredit row = lock(id);
    if (row.isFinal()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_FINAL_HAPUS);
    }
    repository.delete(row);
  }

  /**
   * Hitung + validasi level final tanpa menyimpan. Dengan {@code id}: parameter snapshot record
   * itu; tanpa {@code id}: parameter global saat ini (scoring baru).
   */
  @Transactional(readOnly = true)
  public HitungResponse hitung(UserAccount actor, ScoringInput input, Long id) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);
    ScoringParameterData param =
        id == null ? parameterService.current() : require(id).getParameterSnapshot();
    ScoringHasil hasil = calculator.hitung(input, param);
    List<ScoringPesan> pesan = validator.validasiFinal(input, param, hasil);
    return new HitungResponse(hasil, pesan, !ScoringValidator.adaBlocking(pesan));
  }

  private static void tolakBilaBlocking(String judul, List<ScoringPesan> pesan) {
    List<ScoringPesan> blocking = pesan.stream().filter(ScoringPesan::isBlocking).toList();
    if (!blocking.isEmpty()) {
      throw new ScoringValidasiException(judul, blocking);
    }
  }

  /** Simpan input + hasil dan kolom ringkasan. Skor/kesimpulan hanya bila Rekap lengkap. */
  private static void terapkan(ScoringKredit row, ScoringInput input, ScoringHasil hasil) {
    row.setInput(input);
    row.setHasil(hasil);
    row.setNamaPemohon(input.dataPemohon().namaPemohon().trim());
    row.setNominalPermohonan(hasil.konsumsi().rencanaUsulan().permohonanKredit());
    RekapHasil rekap = hasil.rekap();
    boolean lengkap = rekap.lengkap();
    row.setTotalSkor(lengkap ? rekap.totalSkor() : null);
    row.setKesimpulan(lengkap ? rekap.kesimpulan() : null);
  }

  private ScoringKredit require(long id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, MSG_TIDAK_DITEMUKAN));
  }

  private ScoringKredit lock(long id) {
    return repository
        .lockById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, MSG_TIDAK_DITEMUKAN));
  }

  private static String kodeCabang(UserAccount actor) {
    String kode = actor.getHomeBranch();
    return kode == null || kode.isBlank() ? null : kode.trim();
  }

  private static String normalStatus(String status) {
    if (status == null || status.isBlank()) {
      return null;
    }
    String s = status.trim().toUpperCase(Locale.ROOT);
    if (!ScoringStatus.DRAFT.equals(s) && !ScoringStatus.FINAL.equals(s)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Status scoring tidak dikenal: " + status);
    }
    return s;
  }

  private static Specification<ScoringKredit> spec(
      String q, String status, LocalDate from, LocalDate to) {
    return (root, query, cb) -> {
      List<Predicate> parts = new ArrayList<>();
      if (q != null && !q.isBlank()) {
        String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        parts.add(
            cb.or(
                cb.like(cb.lower(root.get("namaPemohon")), like),
                cb.like(cb.lower(root.get("nomorScoring")), like)));
      }
      if (status != null) {
        parts.add(cb.equal(root.get("status"), status));
      }
      if (from != null) {
        parts.add(
            cb.greaterThanOrEqualTo(
                root.get("createdAt"), from.atStartOfDay(ZONE_WIB).toInstant()));
      }
      if (to != null) {
        parts.add(
            cb.lessThan(
                root.get("createdAt"), to.plusDays(1).atStartOfDay(ZONE_WIB).toInstant()));
      }
      return cb.and(parts.toArray(Predicate[]::new));
    };
  }

  private ListItem toItem(ScoringKredit row, Map<Long, String> names) {
    return new ListItem(
        row.getId(),
        row.getNomorScoring(),
        row.getStatus(),
        row.getNamaPemohon(),
        row.getNominalPermohonan(),
        row.getTotalSkor(),
        row.getKesimpulan(),
        row.getKodeCabang(),
        row.getCreatedByUserId(),
        nama(row.getCreatedByUserId(), names),
        row.getCreatedAt(),
        row.getUpdatedAt(),
        row.getFinalizedAt());
  }

  private Detail toDetail(ScoringKredit row) {
    Map<Long, String> names = names(List.of(row));
    ScoringParameterData param = row.getParameterSnapshot();
    List<ScoringPesan> pesan = validator.validasiFinal(row.getInput(), param, row.getHasil());
    return new Detail(
        row.getId(),
        row.getNomorScoring(),
        row.getStatus(),
        row.getNamaPemohon(),
        row.getNominalPermohonan(),
        row.getTotalSkor(),
        row.getKesimpulan(),
        row.getKodeCabang(),
        row.getCreatedByUserId(),
        nama(row.getCreatedByUserId(), names),
        row.getCreatedAt(),
        row.getUpdatedAt(),
        row.getFinalizedAt(),
        row.getInput(),
        param,
        row.getHasil(),
        pesan);
  }

  private Map<Long, String> names(List<ScoringKredit> rows) {
    List<Long> ids =
        rows.stream().map(ScoringKredit::getCreatedByUserId).filter(Objects::nonNull).distinct()
            .toList();
    Map<Long, String> names = new HashMap<>();
    if (ids.isEmpty()) {
      return names;
    }
    for (UserAccount user : userRepository.findAllById(ids)) {
      names.put(user.getId(), user.getFullName());
    }
    return names;
  }

  private static String nama(Long userId, Map<Long, String> names) {
    return userId == null ? null : names.getOrDefault(userId, "User " + userId);
  }
}
