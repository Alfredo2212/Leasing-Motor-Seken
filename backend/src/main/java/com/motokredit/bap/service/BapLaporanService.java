package com.motokredit.bap.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.bap.domain.BapCetakGrup;
import com.motokredit.bap.domain.BapCetakGrupAnggota;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapNomorCounter;
import com.motokredit.bap.domain.BapRecord;
import com.motokredit.bap.repo.BapCetakGrupAnggotaRepository;
import com.motokredit.bap.repo.BapCetakGrupRepository;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapNomorCounterRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.bap.web.dto.BapDtos.Detail;
import com.motokredit.bap.web.dto.BapDtos.ListItem;
import com.motokredit.bap.web.dto.BapDtos.PageResponse;
import com.motokredit.bap.web.dto.BapDtos.UserOption;
import com.motokredit.bap.web.dto.BapFormRequest;
import com.motokredit.branding.domain.CompanyBranding;
import com.motokredit.branding.repo.CompanyBrandingRepository;
import com.motokredit.branding.service.CompanyBrandingStorageService;
import com.motokredit.common.web.ApiException;
import jakarta.persistence.criteria.Predicate;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BapLaporanService {

  static final ZoneId ZONE_WIB = BapPdfWriter.ZONE_WIB;
  static final String MSG_NAMA = "Nama Debitur wajib diisi.";
  static final String MSG_CETAK_KUNCI =
      "BAP yang sudah dicetak tidak bisa dinonaktifkan.";

  private final BapRecordRepository bapRepository;
  private final BapFotoAgunanRepository fotoRepository;
  private final BapNomorCounterRepository counterRepository;
  private final BapCetakGrupRepository grupRepository;
  private final BapCetakGrupAnggotaRepository anggotaRepository;
  private final UserAccountRepository userRepository;
  private final CompanyBrandingRepository brandingRepository;
  private final CompanyBrandingStorageService brandingStorage;
  private final MenuAccessService menuAccessService;

  public BapLaporanService(
      BapRecordRepository bapRepository,
      BapFotoAgunanRepository fotoRepository,
      BapNomorCounterRepository counterRepository,
      BapCetakGrupRepository grupRepository,
      BapCetakGrupAnggotaRepository anggotaRepository,
      UserAccountRepository userRepository,
      CompanyBrandingRepository brandingRepository,
      CompanyBrandingStorageService brandingStorage,
      MenuAccessService menuAccessService) {
    this.bapRepository = bapRepository;
    this.fotoRepository = fotoRepository;
    this.counterRepository = counterRepository;
    this.grupRepository = grupRepository;
    this.anggotaRepository = anggotaRepository;
    this.userRepository = userRepository;
    this.brandingRepository = brandingRepository;
    this.brandingStorage = brandingStorage;
    this.menuAccessService = menuAccessService;
  }

  @Transactional(readOnly = true)
  public PageResponse list(
      UserAccount actor,
      String q,
      LocalDate from,
      LocalDate to,
      Long submitterId,
      boolean tampilkanNonaktif,
      String cetak,
      int page,
      int size) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    int safeSize = Math.min(100, Math.max(1, size));
    int safePage = Math.max(0, page);
    Page<BapRecord> result =
        bapRepository.findAll(
            spec(q, from, to, submitterId, tampilkanNonaktif, cetak),
            PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "submittedAt")));
    Map<Long, String> names = names(result.getContent());
    List<ListItem> items = result.getContent().stream().map(row -> toItem(row, names)).toList();
    return new PageResponse(items, result.getTotalElements(), safePage, safeSize);
  }

  @Transactional(readOnly = true)
  public List<ListItem> export(
      UserAccount actor,
      String q,
      LocalDate from,
      LocalDate to,
      Long submitterId,
      boolean tampilkanNonaktif,
      String cetak) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    List<BapRecord> rows =
        bapRepository.findAll(
            spec(q, from, to, submitterId, tampilkanNonaktif, cetak),
            Sort.by(Sort.Direction.DESC, "submittedAt"));
    if (rows.size() > 5000) {
      rows = rows.subList(0, 5000);
    }
    Map<Long, String> names = names(rows);
    return rows.stream().map(row -> toItem(row, names)).toList();
  }

  @Transactional(readOnly = true)
  public List<UserOption> submitters(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    List<Long> ids = bapRepository.findDistinctSubmitterIds();
    return userRepository.findAllById(ids).stream().map(this::userOption).toList();
  }

  @Transactional(readOnly = true)
  public Detail get(UserAccount actor, long id) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    return toDetail(require(id));
  }

  @Transactional
  public Detail create(UserAccount actor, BapFormRequest request) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = new BapRecord(null, actor.getId(), requireNama(request), Instant.now());
    apply(row, request);
    BapRecord saved = bapRepository.save(row);
    fotoRepository.save(new BapFotoAgunan(saved.getId(), true));
    return toDetail(saved);
  }

  @Transactional
  public Detail update(UserAccount actor, long id, BapFormRequest request) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = require(id);
    row.setNamaDebitur(requireNama(request));
    apply(row, request);
    return toDetail(bapRepository.save(row));
  }

  @Transactional
  public Detail setAktif(UserAccount actor, long id, boolean aktif) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = require(id);
    if (!aktif && row.getNomorBap() != null && !row.getNomorBap().isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_CETAK_KUNCI);
    }
    row.setAktif(aktif);
    bapRepository.save(row);
    BapFotoAgunan foto =
        fotoRepository.findById(row.getId()).orElseGet(() -> new BapFotoAgunan(row.getId(), aktif));
    foto.setAktif(aktif);
    fotoRepository.save(foto);
    return toDetail(row);
  }

  @Transactional
  public byte[] print(UserAccount actor, long id) {
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_BAP);
    BapRecord row = require(id);
    assignNomorIfAbsent(row);
    CompanyBranding branding =
        brandingRepository.findById(CompanyBranding.SINGLETON_ID).orElse(null);
    byte[] logo = logoBytes(branding);
    BapCetakGrup grup = grupFor(actor.getId());
    String kota = grup == null ? "" : grup.getKota();
    UserAccount kiri = grup == null ? null : userRepository.findById(grup.getDisetujuiKiriUserId()).orElse(null);
    UserAccount kanan =
        grup == null ? null : userRepository.findById(grup.getDisetujuiKananUserId()).orElse(null);
    return BapPdfWriter.write(
        row, branding, logo, kota, actor, kiri, kanan, LocalDate.now(ZONE_WIB));
  }

  /** Nomor terbit sekali. Reprint memakai nomor yang sama. */
  public String assignNomorIfAbsent(BapRecord row) {
    if (row.getNomorBap() != null && !row.getNomorBap().isBlank()) {
      return row.getNomorBap();
    }
    int tahun = LocalDate.now(ZONE_WIB).getYear();
    BapNomorCounter counter =
        counterRepository.lockByTahun(tahun).orElseGet(() -> new BapNomorCounter(tahun, 0));
    int next = counter.getLastUrut() + 1;
    counter.setLastUrut(next);
    counterRepository.save(counter);
    String nomor = String.format("%04d/BAP/%d", next, tahun);
    row.setNomorBap(nomor);
    row.setNomorTahun(tahun);
    row.setNomorUrut(next);
    row.setDicetakAt(Instant.now());
    bapRepository.save(row);
    return nomor;
  }

  private BapCetakGrup grupFor(Long userId) {
    return anggotaRepository
        .findByUserId(userId)
        .flatMap(anggota -> grupRepository.findById(anggota.getGrupId()))
        .orElse(null);
  }

  private byte[] logoBytes(CompanyBranding branding) {
    if (branding == null || !branding.isKopSuratAktif()) {
      return null;
    }
    if (branding.getLogoPath() == null || branding.getLogoPath().isBlank()) {
      return null;
    }
    try {
      Resource resource = brandingStorage.load(branding.getLogoPath());
      return resource.getContentAsByteArray();
    } catch (IOException | RuntimeException ex) {
      return null;
    }
  }

  private BapRecord require(long id) {
    return bapRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BAP tidak ditemukan."));
  }

  private void apply(BapRecord row, BapFormRequest request) {
    row.setJenisKendaraan(optional(request.jenisKendaraan(), 64));
    row.setMerk(optional(request.merk(), 64));
    row.setType(optional(request.type(), 64));
    row.setTahunPembuatan(optional(request.tahunPembuatan(), 16));
    row.setNomorPolisi(optional(request.nomorPolisi(), 32));
    row.setNomorMesin(optional(request.nomorMesin(), 64));
    row.setNomorRangka(optional(request.nomorRangka(), 64));
    row.setWarna(optional(request.warna(), 32));
    row.setNomorStnk(optional(request.nomorStnk(), 64));
    row.setTanggalBerlakuStnkMulai(optionalDate(request.tanggalBerlakuStnkMulai()));
    row.setTanggalBerlakuStnkAkhir(optionalDate(request.tanggalBerlakuStnkAkhir()));
    row.setBpkbAtasNama(optional(request.bpkbAtasNama(), 160));
    row.setBpkbNomor(optional(request.bpkbNomor(), 64));
    row.setBpkbTanggalDikeluarkan(optionalDate(request.bpkbTanggalDikeluarkan()));
    row.setPemilik(optional(request.pemilik(), 160));
    row.setNilaiTaksasiHargaPasar(optionalMoney(request.nilaiTaksasiHargaPasar()));
    row.setNilaiTaksasiInternet(optionalMoney(request.nilaiTaksasiInternet()));
    row.setNilaiTaksasiShowroom(optionalMoney(request.nilaiTaksasiShowroom()));
    row.setNamaShowroom(optional(request.namaShowroom(), 160));
    row.setNilaiTaksasiPenjual(optionalMoney(request.nilaiTaksasiPenjual()));
    row.setKeteranganLainnya(optional(request.keteranganLainnya(), 4000));
  }

  private ListItem toItem(BapRecord row, Map<Long, String> names) {
    String merkType =
        join(row.getMerk(), row.getType());
    return new ListItem(
        row.getId(),
        row.getNomorBap(),
        row.getNamaDebitur(),
        row.getSubmittedAt(),
        row.getCoreUserId(),
        names.getOrDefault(row.getCoreUserId(), "User " + row.getCoreUserId()),
        row.getNomorPolisi(),
        merkType,
        row.isAktif());
  }

  private Detail toDetail(BapRecord row) {
    String name =
        userRepository
            .findById(row.getCoreUserId())
            .map(UserAccount::getFullName)
            .orElse("User " + row.getCoreUserId());
    return new Detail(
        row.getId(),
        row.getBapEdgeId(),
        row.getNomorBap(),
        row.isAktif(),
        row.getSubmittedAt(),
        row.getDicetakAt(),
        row.getCoreUserId(),
        name,
        row.getNamaDebitur(),
        row.getJenisKendaraan(),
        row.getMerk(),
        row.getType(),
        row.getTahunPembuatan(),
        row.getNomorPolisi(),
        row.getNomorMesin(),
        row.getNomorRangka(),
        row.getWarna(),
        row.getNomorStnk(),
        row.getTanggalBerlakuStnkMulai(),
        row.getTanggalBerlakuStnkAkhir(),
        row.getBpkbAtasNama(),
        row.getBpkbNomor(),
        row.getBpkbTanggalDikeluarkan(),
        row.getPemilik(),
        row.getNilaiTaksasiHargaPasar(),
        row.getNilaiTaksasiInternet(),
        row.getNilaiTaksasiShowroom(),
        row.getNamaShowroom(),
        row.getNilaiTaksasiPenjual(),
        row.getKeteranganLainnya());
  }

  private Map<Long, String> names(List<BapRecord> rows) {
    List<Long> ids = rows.stream().map(BapRecord::getCoreUserId).distinct().toList();
    Map<Long, String> names = new HashMap<>();
    for (UserAccount user : userRepository.findAllById(ids)) {
      names.put(user.getId(), user.getFullName());
    }
    return names;
  }

  private UserOption userOption(UserAccount user) {
    return new UserOption(
        user.getId(), user.getFullName(), user.getUsername(), user.getJabatan(), user.getRoleLabel());
  }

  private static Specification<BapRecord> spec(
      String q,
      LocalDate from,
      LocalDate to,
      Long submitterId,
      boolean tampilkanNonaktif,
      String cetak) {
    return (root, query, cb) -> {
      List<Predicate> parts = new ArrayList<>();
      if (!tampilkanNonaktif) {
        parts.add(cb.isTrue(root.get("aktif")));
      }
      if (q != null && !q.isBlank()) {
        String like = "%" + q.trim().toLowerCase() + "%";
        parts.add(
            cb.or(
                cb.like(cb.lower(root.get("namaDebitur")), like),
                cb.like(cb.lower(cb.coalesce(root.get("nomorBap"), "")), like),
                cb.like(cb.lower(cb.coalesce(root.get("nomorPolisi"), "")), like)));
      }
      if (from != null) {
        parts.add(cb.greaterThanOrEqualTo(root.get("submittedAt"), from.atStartOfDay(ZONE_WIB).toInstant()));
      }
      if (to != null) {
        parts.add(cb.lessThan(root.get("submittedAt"), to.plusDays(1).atStartOfDay(ZONE_WIB).toInstant()));
      }
      if (submitterId != null) {
        parts.add(cb.equal(root.get("coreUserId"), submitterId));
      }
      if ("belum".equalsIgnoreCase(cetak)) {
        parts.add(cb.isNull(root.get("nomorBap")));
      } else if ("sudah".equalsIgnoreCase(cetak)) {
        parts.add(cb.isNotNull(root.get("nomorBap")));
      }
      return cb.and(parts.toArray(Predicate[]::new));
    };
  }

  private static String requireNama(BapFormRequest request) {
    if (request == null || request.namaDebitur() == null || request.namaDebitur().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NAMA);
    }
    String nama = request.namaDebitur().trim();
    if (nama.length() > 160) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Isian terlalu panjang.");
    }
    return nama;
  }

  private static String optional(String raw, int max) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String text = raw.trim();
    if (text.length() > max) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Isian terlalu panjang.");
    }
    return text;
  }

  private static LocalDate optionalDate(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return LocalDate.parse(raw.trim());
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal tidak valid.");
    }
  }

  private static BigDecimal optionalMoney(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String normalized = raw.trim().replace(" ", "").replace("Rp", "").replace("rp", "");
    if (!normalized.matches("\\d+(\\.\\d{1,2})?")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nilai taksasi harus berupa angka.");
    }
    return new BigDecimal(normalized);
  }

  private static String join(String a, String b) {
    String left = a == null ? "" : a.trim();
    String right = b == null ? "" : b.trim();
    if (left.isEmpty()) {
      return right;
    }
    if (right.isEmpty()) {
      return left;
    }
    return left + " / " + right;
  }
}
