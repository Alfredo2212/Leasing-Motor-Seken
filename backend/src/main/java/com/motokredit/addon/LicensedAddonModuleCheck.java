package com.motokredit.addon;

import com.motokredit.addon.paket.AddonArsip;
import com.motokredit.addon.paket.AddonManifest;
import com.motokredit.addon.paket.AddonVersi;
import com.motokredit.addon.repo.AddonPaketRepository;
import com.motokredit.addon.repo.AddonPaketRepository.Terpasang;
import com.motokredit.common.web.ApiException;
import com.motokredit.license.ModuleLicense;
import com.motokredit.license.service.LicenseService;
import com.motokredit.version.AppVersionService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Modul aktif bila lisensi modul untuk mesin ini memberikannya dan paket terpasang dengan nama
 * yang sama menyediakan isinya secara utuh. Keadaan dibaca dari database setiap kali, karena
 * restore backup bisa menggantinya tanpa restart.
 */
@Component
public class LicensedAddonModuleCheck implements AddonModuleCheck {

  static final String MSG_RUSAK = "Isi paket rusak atau hilang. Pasang ulang paket ini.";

  private static final Logger log = LoggerFactory.getLogger(LicensedAddonModuleCheck.class);
  private static final int MAKS_CACHE = 50;

  /** @param alasan null bila fitur aktif */
  public record StatusFitur(String kode, String alasan) {
    public boolean aktif() {
      return alasan == null;
    }
  }

  /** {@code lisensi} atau {@code terpasang} bisa null. */
  public record StatusPaket(
      String nama, ModuleLicense lisensi, Terpasang terpasang, List<StatusFitur> fitur) {}

  private final LicenseService licenseService;
  private final AddonPaketRepository repository;
  private final AddonArsip arsip;
  private final AppVersionService appVersion;
  private final Map<String, AddonFiturHandler> handlers;
  /** Hasil pemeriksaan isi per checksum. Kosong berarti sah. */
  private final Map<String, String> hasilPeriksa = new ConcurrentHashMap<>();

  public LicensedAddonModuleCheck(
      LicenseService licenseService,
      AddonPaketRepository repository,
      AddonArsip arsip,
      AppVersionService appVersion,
      List<AddonFiturHandler> handlers) {
    this.licenseService = licenseService;
    this.repository = repository;
    this.arsip = arsip;
    this.appVersion = appVersion;
    this.handlers =
        handlers.stream()
            .collect(Collectors.toUnmodifiableMap(AddonFiturHandler::kode, Function.identity()));
  }

  @Override
  public boolean isActive(String module) {
    return AddonModules.dikenal(module) && activeModules().contains(module);
  }

  @Override
  public List<String> activeModules() {
    try {
      List<ModuleLicense> lisensi = licenseService.moduleLicenses();
      if (lisensi.isEmpty()) {
        return List.of();
      }
      List<String> aktif = new ArrayList<>();
      for (StatusPaket p : susun(lisensi, repository.semua())) {
        p.fitur().stream().filter(StatusFitur::aktif).forEach(f -> aktif.add(f.kode()));
      }
      return AddonModules.ALL.stream().filter(aktif::contains).toList();
    } catch (RuntimeException ex) {
      log.error("Status modul add-on tidak dapat dibaca; semua modul dianggap mati.", ex);
      return List.of();
    }
  }

  public List<StatusPaket> status() {
    return susun(licenseService.moduleLicenses(), repository.semua());
  }

  /** Isi berkas fitur yang aktif. */
  public Optional<Map<String, byte[]>> isi(String module) {
    for (StatusPaket p : status()) {
      if (p.fitur().stream().anyMatch(f -> f.kode().equals(module) && f.aktif())) {
        return Optional.of(repository.berkas(p.nama(), module));
      }
    }
    return Optional.empty();
  }

  public Optional<AddonFiturHandler> handler(String kode) {
    return Optional.ofNullable(handlers.get(kode));
  }

  private List<StatusPaket> susun(List<ModuleLicense> lisensi, List<Terpasang> terpasang) {
    Map<String, ModuleLicense> l = new HashMap<>();
    lisensi.forEach(x -> l.put(x.paket(), x));
    Map<String, Terpasang> t = new HashMap<>();
    terpasang.forEach(x -> t.put(x.nama(), x));
    Set<String> nama = new TreeSet<>(l.keySet());
    nama.addAll(t.keySet());
    return nama.stream().map(n -> susun(n, l.get(n), t.get(n))).toList();
  }

  private StatusPaket susun(String nama, ModuleLicense lisensi, Terpasang t) {
    Map<String, String> fitur = new LinkedHashMap<>();
    if (t == null) {
      lisensi.fitur().forEach(f -> fitur.put(f, "Paket belum dipasang."));
    } else {
      AddonManifest m = manifest(t);
      List<String> disediakan = m == null ? t.fitur() : m.fitur();
      for (String f : disediakan) {
        fitur.put(f, alasan(f, lisensi, t, m));
      }
      if (lisensi != null) {
        for (String f : lisensi.fitur()) {
          if (!fitur.containsKey(f)) {
            fitur.put(f, "Fitur ini tidak ada di paket versi " + t.versi() + ".");
          }
        }
      }
    }
    List<StatusFitur> status = new ArrayList<>();
    fitur.forEach((kode, alasan) -> status.add(new StatusFitur(kode, alasan)));
    return new StatusPaket(nama, lisensi, t, status);
  }

  private String alasan(String fitur, ModuleLicense lisensi, Terpasang t, AddonManifest m) {
    if (lisensi == null || !lisensi.fitur().contains(fitur)) {
      return "Lisensi untuk fitur ini belum aktif di komputer ini.";
    }
    if (m == null || !t.fitur().contains(fitur)) {
      return MSG_RUSAK;
    }
    if (!AddonVersi.memenuhi(appVersion.version(), m.minXentrix())) {
      return "Membutuhkan Xentrix versi " + m.minXentrix() + " atau lebih baru.";
    }
    AddonFiturHandler h = handlers.get(fitur);
    if (h == null) {
      return "Fitur ini tidak dikenal versi Xentrix ini.";
    }
    StringBuilder kunci = new StringBuilder(fitur);
    for (String path : h.berkas().stream().sorted().toList()) {
      String hash = m.berkas().get(path);
      if (hash == null || !hash.equals(t.hashBerkas().get(path))) {
        return MSG_RUSAK;
      }
      kunci.append('|').append(hash);
    }
    String hasil = hasilPeriksa.get(kunci.toString());
    if (hasil == null) {
      Map<String, byte[]> isi = repository.berkas(t.nama(), fitur);
      if (!isi.keySet().containsAll(h.berkas())) {
        return MSG_RUSAK;
      }
      hasil = periksa(h, isi);
      if (hasilPeriksa.size() >= MAKS_CACHE) {
        hasilPeriksa.clear();
      }
      hasilPeriksa.put(kunci.toString(), hasil);
    }
    return hasil.isEmpty() ? null : hasil;
  }

  private static String periksa(AddonFiturHandler h, Map<String, byte[]> isi) {
    try {
      h.periksa(isi);
      return "";
    } catch (ApiException ex) {
      log.warn("Fitur add-on {} dimatikan: {}", h.kode(), ex.getMessage());
      return ex.getMessage();
    } catch (RuntimeException ex) {
      log.warn("Fitur add-on {} dimatikan.", h.kode(), ex);
      return MSG_RUSAK;
    }
  }

  private AddonManifest manifest(Terpasang t) {
    try {
      AddonManifest m = arsip.manifest(t.manifest(), t.tandaTangan());
      return m.paket().equals(t.nama()) ? m : null;
    } catch (ApiException ex) {
      return null;
    }
  }
}
