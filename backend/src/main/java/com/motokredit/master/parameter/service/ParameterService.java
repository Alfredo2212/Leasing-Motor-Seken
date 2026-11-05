package com.motokredit.master.parameter.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.parameter.HariTunggakLiburChecker;
import com.motokredit.master.parameter.domain.AutoDebetSettings;
import com.motokredit.master.parameter.domain.HariMasukOverride;
import com.motokredit.master.parameter.domain.JtoSettings;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.domain.LiburFix;
import com.motokredit.master.parameter.domain.LiburTambahan;
import com.motokredit.master.parameter.domain.PelunasanDipercepatSettings;
import com.motokredit.master.parameter.domain.PeringatanKreditSettings;
import com.motokredit.master.parameter.repo.AutoDebetSettingsRepository;
import com.motokredit.master.parameter.repo.HariMasukOverrideRepository;
import com.motokredit.master.parameter.repo.JtoSettingsRepository;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import com.motokredit.master.parameter.repo.LiburFixRepository;
import com.motokredit.master.parameter.repo.LiburTambahanRepository;
import com.motokredit.master.parameter.repo.PelunasanDipercepatSettingsRepository;
import com.motokredit.master.parameter.repo.PeringatanKreditSettingsRepository;
import com.motokredit.master.parameter.web.dto.AutoDebetResponse;
import com.motokredit.master.parameter.web.dto.HariLiburResponse;
import com.motokredit.master.parameter.web.dto.JtoResponse;
import com.motokredit.master.parameter.web.dto.KolekRowDto;
import com.motokredit.master.parameter.web.dto.KolektibilitasResponse;
import com.motokredit.master.parameter.web.dto.PelunasanResponse;
import com.motokredit.master.parameter.web.dto.PeringatanKreditResponse;
import com.motokredit.master.parameter.web.dto.UpdateAutoDebetRequest;
import com.motokredit.master.parameter.web.dto.UpdateHariLiburRequest;
import com.motokredit.master.parameter.web.dto.UpdateJtoRequest;
import com.motokredit.master.parameter.web.dto.UpdateKolektibilitasRequest;
import com.motokredit.master.parameter.web.dto.UpdatePelunasanRequest;
import com.motokredit.master.parameter.web.dto.UpdatePeringatanKreditRequest;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParameterService {

  private static final short SINGLETON = 1;
  private static final Set<String> MODE_DENDA = Set.of(
      "SISA_PB", "FULL_SAMPAI_SALAH_SATU_NOL", "FULL_SAMPAI_KEDUANYA_NOL");
  private static final Set<String> MODE_JTO = Set.of(
      "HITUNG_LIBUR_NORMAL", "WADAH_TUNGGAK_LIBUR");
  private static final Set<String> MODE_BUNGA = Set.of(
      "BUNGA_SAMPAI_JTO_LEWAT", "BUNGA_SAMPAI_AKHIR_KONTRAK", "BUNGA_PROPORSIONAL");
  private static final Set<String> URUTAN = Set.of(
      "P-B-D", "P-D-B", "B-P-D", "B-D-P", "D-P-B", "D-B-P");

  private final AutoDebetSettingsRepository autoDebetRepo;
  private final JtoSettingsRepository jtoRepo;
  private final LiburFixRepository liburFixRepo;
  private final LiburTambahanRepository liburTambahanRepo;
  private final HariMasukOverrideRepository hariMasukRepo;
  private final KolektibilitasRepository kolekRepo;
  private final PelunasanDipercepatSettingsRepository pelunasanRepo;
  private final PeringatanKreditSettingsRepository peringatanKreditRepo;
  private final HariTunggakLiburChecker hariTunggakLiburChecker;

  public ParameterService(
      AutoDebetSettingsRepository autoDebetRepo,
      JtoSettingsRepository jtoRepo,
      LiburFixRepository liburFixRepo,
      LiburTambahanRepository liburTambahanRepo,
      HariMasukOverrideRepository hariMasukRepo,
      KolektibilitasRepository kolekRepo,
      PelunasanDipercepatSettingsRepository pelunasanRepo,
      PeringatanKreditSettingsRepository peringatanKreditRepo,
      HariTunggakLiburChecker hariTunggakLiburChecker) {
    this.autoDebetRepo = autoDebetRepo;
    this.jtoRepo = jtoRepo;
    this.liburFixRepo = liburFixRepo;
    this.liburTambahanRepo = liburTambahanRepo;
    this.hariMasukRepo = hariMasukRepo;
    this.kolekRepo = kolekRepo;
    this.pelunasanRepo = pelunasanRepo;
    this.peringatanKreditRepo = peringatanKreditRepo;
    this.hariTunggakLiburChecker = hariTunggakLiburChecker;
  }

  // --- Auto Debet ---

  @Transactional(readOnly = true)
  public AutoDebetResponse getAutoDebet() {
    AutoDebetSettings s = requireAutoDebet();
    return new AutoDebetResponse(s.getThreshDendaPct(), s.getModeDenda());
  }

  @Transactional
  public AutoDebetResponse updateAutoDebet(UpdateAutoDebetRequest req) {
    String mode = req.modeDenda().trim().toUpperCase();
    if (!MODE_DENDA.contains(mode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Mode denda tidak valid.");
    }
    AutoDebetSettings s = requireAutoDebet();
    s.setThreshDendaPct(req.threshDendaPct());
    s.setModeDenda(mode);
    s.touchUpdatedAt();
    autoDebetRepo.save(s);
    return getAutoDebet();
  }

  // --- JTO ---

  @Transactional(readOnly = true)
  public JtoResponse getJto() {
    return new JtoResponse(requireJto().getModeJto());
  }

  @Transactional
  public JtoResponse updateJto(UpdateJtoRequest req) {
    String mode = req.modeJto().trim().toUpperCase();
    if (!MODE_JTO.contains(mode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Mode JTO tidak valid.");
    }
    JtoSettings s = requireJto();
    if (!Objects.equals(s.getModeJto(), mode) && hariTunggakLiburChecker.existsHariTunggakLiburPositive()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Masih ada hari tunggak libur tidak dapat melakukan pergantian mode JTO, silahkan coba lagi setelah eod hari kerja");
    }
    s.setModeJto(mode);
    s.touchUpdatedAt();
    jtoRepo.save(s);
    return getJto();
  }

  // --- Hari Libur ---

  @Transactional(readOnly = true)
  public HariLiburResponse getHariLibur() {
    List<Integer> fix = liburFixRepo.findAll().stream()
        .map(LiburFix::getDayOfWeek)
        .map(Short::intValue)
        .sorted()
        .toList();
    List<LocalDate> tambahan = liburTambahanRepo.findAll().stream()
        .map(LiburTambahan::getTanggal)
        .sorted()
        .toList();
    List<LocalDate> masuk = hariMasukRepo.findAll().stream()
        .map(HariMasukOverride::getTanggal)
        .sorted()
        .toList();
    return new HariLiburResponse(fix, tambahan, masuk);
  }

  @Transactional
  public HariLiburResponse updateHariLibur(UpdateHariLiburRequest req) {
    Set<Short> fixDays = new HashSet<>();
    for (Integer d : req.liburFixDays()) {
      if (d == null || d < 1 || d > 7) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Hari libur fix harus antara 1 (Senin) sampai 7 (Minggu).");
      }
      fixDays.add(d.shortValue());
    }

    liburFixRepo.deleteAllInBatch();
    liburFixRepo.saveAll(fixDays.stream().map(LiburFix::new).toList());

    liburTambahanRepo.deleteAllInBatch();
    if (req.liburTambahan() != null) {
      Set<LocalDate> unique = new HashSet<>(req.liburTambahan());
      liburTambahanRepo.saveAll(unique.stream().map(LiburTambahan::new).toList());
    }

    hariMasukRepo.deleteAllInBatch();
    if (req.hariMasukOverride() != null) {
      Set<LocalDate> unique = new HashSet<>(req.hariMasukOverride());
      hariMasukRepo.saveAll(unique.stream().map(HariMasukOverride::new).toList());
    }

    return getHariLibur();
  }

  /**
   * Helper resolusi libur (§12.11) — engine EOD belum; siap dipakai Module 4B.
   */
  @Transactional(readOnly = true)
  public boolean isLibur(LocalDate date) {
    if (hariMasukRepo.existsById(date)) {
      return false;
    }
    if (liburTambahanRepo.existsById(date)) {
      return true;
    }
    DayOfWeek dow = date.getDayOfWeek();
    short iso = (short) dow.getValue(); // MON=1 … SUN=7
    return liburFixRepo.existsById(iso);
  }

  // --- Kolektibilitas ---

  @Transactional(readOnly = true)
  public KolektibilitasResponse getKolektibilitas() {
    List<KolekRowDto> rows = kolekRepo.findAllByOrderByKolAsc().stream()
        .map(k -> new KolekRowDto(
            k.getKol(),
            k.getHariMin(),
            k.getHariMax(),
            k.getPpkaPct(),
            k.getUrutanPemotongan()))
        .toList();
    return new KolektibilitasResponse(rows);
  }

  @Transactional
  public KolektibilitasResponse updateKolektibilitas(UpdateKolektibilitasRequest req) {
    List<KolekRowDto> rows = new ArrayList<>(req.rows());
    rows.sort(Comparator.comparingInt(KolekRowDto::kol));
    validateMece(rows);

    for (KolekRowDto dto : rows) {
      String urutan = dto.urutanPemotongan().trim().toUpperCase();
      if (!URUTAN.contains(urutan)) {
        throw new ApiException(HttpStatus.BAD_REQUEST,
            "Urutan pemotongan tidak valid. Gunakan kombinasi P/B/D (contoh P-B-D).");
      }
      Kolektibilitas entity = kolekRepo.findById(dto.kol())
          .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
              "Baris KOL tidak dapat ditambah/dihapus. Hanya KOL1–5 yang ada."));
      entity.setHariMin(dto.hariMin());
      entity.setHariMax(dto.hariMax());
      entity.setPpkaPct(dto.ppkaPct());
      entity.setUrutanPemotongan(urutan);
      entity.touchUpdatedAt();
      kolekRepo.save(entity);
    }
    return getKolektibilitas();
  }

  // --- Pelunasan ---

  @Transactional(readOnly = true)
  public PelunasanResponse getPelunasan() {
    PelunasanDipercepatSettings s = requirePelunasan();
    return new PelunasanResponse(s.getModeBunga(), s.getPenaltyPctDefault());
  }

  @Transactional
  public PelunasanResponse updatePelunasan(UpdatePelunasanRequest req) {
    String mode = req.modeBunga().trim().toUpperCase();
    if (!MODE_BUNGA.contains(mode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Mode bunga pelunasan tidak valid.");
    }
    PelunasanDipercepatSettings s = requirePelunasan();
    s.setModeBunga(mode);
    s.setPenaltyPctDefault(req.penaltyPctDefault());
    s.touchUpdatedAt();
    pelunasanRepo.save(s);
    return getPelunasan();
  }

  // --- Peringatan Kredit ---

  @Transactional(readOnly = true)
  public PeringatanKreditResponse getPeringatanKredit() {
    PeringatanKreditSettings s = requirePeringatanKredit();
    return new PeringatanKreditResponse(s.isPeringatanAgunanGanda(), s.isPeringatanKolGrup());
  }

  @Transactional
  public PeringatanKreditResponse updatePeringatanKredit(UpdatePeringatanKreditRequest req) {
    PeringatanKreditSettings s = requirePeringatanKredit();
    s.setPeringatanAgunanGanda(req.peringatanAgunanGanda());
    s.setPeringatanKolGrup(req.peringatanKolGrup());
    s.touchUpdatedAt();
    peringatanKreditRepo.save(s);
    return getPeringatanKredit();
  }

  private void validateMece(List<KolekRowDto> rows) {
    if (rows.size() != 5) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "Kolektibilitas harus tepat 5 baris KOL1–5.");
    }
    for (int i = 0; i < 5; i++) {
      if (rows.get(i).kol() != (i + 1)) {
        throw new ApiException(HttpStatus.BAD_REQUEST,
            "Baris KOL harus berurutan 1 sampai 5 tanpa tambah/hapus.");
      }
    }

    KolekRowDto first = rows.get(0);
    if (first.hariMin() == null || first.hariMin() != 0) {
      throw gapOrOverlap();
    }

    for (int i = 0; i < rows.size(); i++) {
      KolekRowDto row = rows.get(i);
      Integer min = row.hariMin();
      Integer max = row.hariMax();
      boolean last = i == rows.size() - 1;

      if (min == null) {
        throw gapOrOverlap();
      }
      if (!last) {
        if (max == null || max < min) {
          throw gapOrOverlap();
        }
        KolekRowDto next = rows.get(i + 1);
        if (next.hariMin() == null || next.hariMin() != max + 1) {
          throw gapOrOverlap();
        }
      } else {
        // KOL terakhir: hari_max null = ∞, atau harus >= min
        if (max != null && max < min) {
          throw gapOrOverlap();
        }
        if (max != null) {
          // finite last band would leave gap to infinity — tolak
          throw gapOrOverlap();
        }
      }
    }
  }

  private ApiException gapOrOverlap() {
    return new ApiException(
        HttpStatus.BAD_REQUEST,
        "Maaf kombinasi hari kolek tidak dapat menyisakan jumlah hari yang kosong");
  }

  private AutoDebetSettings requireAutoDebet() {
    return autoDebetRepo.findById(SINGLETON)
        .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
            "Pengaturan auto debet belum di-seed."));
  }

  private JtoSettings requireJto() {
    return jtoRepo.findById(SINGLETON)
        .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
            "Pengaturan JTO belum di-seed."));
  }

  private PelunasanDipercepatSettings requirePelunasan() {
    return pelunasanRepo.findById(SINGLETON)
        .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
            "Pengaturan pelunasan dipercepat belum di-seed."));
  }

  private PeringatanKreditSettings requirePeringatanKredit() {
    return peringatanKreditRepo.findById(SINGLETON)
        .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
            "Pengaturan peringatan kredit belum di-seed."));
  }
}
