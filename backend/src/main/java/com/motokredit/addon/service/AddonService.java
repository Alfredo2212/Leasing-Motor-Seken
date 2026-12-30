package com.motokredit.addon.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.addon.AddonFiturHandler;
import com.motokredit.addon.AddonModules;
import com.motokredit.addon.LicensedAddonModuleCheck;
import com.motokredit.addon.LicensedAddonModuleCheck.StatusPaket;
import com.motokredit.addon.paket.AddonArsip;
import com.motokredit.addon.paket.AddonManifest;
import com.motokredit.addon.paket.AddonVersi;
import com.motokredit.addon.repo.AddonPaketRepository;
import com.motokredit.addon.repo.AddonPaketRepository.Terpasang;
import com.motokredit.addon.web.dto.AddonDtos.Fitur;
import com.motokredit.addon.web.dto.AddonDtos.Hasil;
import com.motokredit.addon.web.dto.AddonDtos.Paket;
import com.motokredit.addon.web.dto.AddonDtos.Ringkasan;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.license.ModuleLicense;
import com.motokredit.license.service.LicenseService;
import com.motokredit.version.AppVersionService;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Pengelolaan add-on di Setting → Lisensi. Hanya superadmin yang boleh mengubah. Pemasangan hanya
 * menulis ke tabel paket, jadi data yang disimpan klien tidak tersentuh.
 */
@Service
public class AddonService {

  private final LicenseService licenseService;
  private final MenuAccessService menuAccessService;
  private final LicensedAddonModuleCheck modul;
  private final AddonArsip arsip;
  private final AddonPaketRepository repository;
  private final AppVersionService appVersion;

  public AddonService(
      LicenseService licenseService,
      MenuAccessService menuAccessService,
      LicensedAddonModuleCheck modul,
      AddonArsip arsip,
      AddonPaketRepository repository,
      AppVersionService appVersion) {
    this.licenseService = licenseService;
    this.menuAccessService = menuAccessService;
    this.modul = modul;
    this.arsip = arsip;
    this.repository = repository;
    this.appVersion = appVersion;
  }

  public Ringkasan ringkasan(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.SETTING_LISENSI);
    return susun(actor);
  }

  public Hasil aktifkan(UserAccount actor, String token) {
    wajibSuperadmin(actor);
    ModuleLicense lisensi = licenseService.redeemModule(token);
    return new Hasil("Lisensi add-on " + lisensi.paket() + " berhasil diaktifkan.", susun(actor));
  }

  @Transactional
  public Hasil pasang(UserAccount actor, MultipartFile file) {
    wajibSuperadmin(actor);
    if (file == null || file.isEmpty()) {
      throw salah("Pilih file paket add-on terlebih dahulu.");
    }
    if (file.getSize() > AddonArsip.MAKS_ZIP) {
      throw salah("Ukuran paket add-on maksimal 5 MB.");
    }
    byte[] zip;
    try {
      zip = file.getBytes();
    } catch (IOException ex) {
      throw salah("File paket add-on tidak dapat dibaca.");
    }
    return pasang(actor, zip);
  }

  Hasil pasang(UserAccount actor, byte[] zip) {
    wajibSuperadmin(actor);
    AddonArsip.Isi isi = arsip.baca(zip);
    AddonManifest m = isi.manifest();

    if (!AddonVersi.memenuhi(appVersion.version(), m.minXentrix())) {
      throw salah(
          "Paket "
              + m.paket()
              + " "
              + m.versi()
              + " membutuhkan Xentrix versi "
              + m.minXentrix()
              + " atau lebih baru. Versi terpasang: "
              + appVersion.version()
              + ".");
    }
    ModuleLicense lisensi =
        licenseService.moduleLicenses().stream()
            .filter(l -> l.paket().equals(m.paket()))
            .findFirst()
            .orElseThrow(
                () ->
                    salah(
                        "Lisensi untuk paket "
                            + m.paket()
                            + " belum aktif di komputer ini. Aktifkan lisensinya terlebih dahulu."));
    if (m.fitur().stream().noneMatch(lisensi.fitur()::contains)) {
      throw salah("Tidak ada fitur di paket ini yang tercakup lisensi " + m.paket() + ".");
    }
    Map<String, Map<String, byte[]>> perFitur = kelompokkan(isi);

    repository.kunci();
    String versiLama = null;
    for (Terpasang t : repository.semua()) {
      if (t.nama().equals(m.paket())) {
        versiLama = t.versi();
        continue;
      }
      for (String f : t.fitur()) {
        if (m.fitur().contains(f)) {
          throw salah(
              "Fitur "
                  + AddonModules.label(f)
                  + " sudah disediakan oleh paket "
                  + t.nama()
                  + ". Satu fitur hanya boleh berasal dari satu paket.");
        }
      }
    }
    int banding =
        versiLama != null && AddonVersi.sah(versiLama) ? AddonVersi.banding(m.versi(), versiLama) : 1;
    if (banding < 0) {
      throw salah(
          "Paket "
              + m.paket()
              + " versi "
              + versiLama
              + " sudah terpasang. Versi "
              + m.versi()
              + " yang lebih lama tidak dapat dipasang.");
    }
    repository.simpan(
        new AddonPaketRepository.Baru(
            m.paket(),
            m.versi(),
            m.minXentrix(),
            isi.manifestMentah(),
            isi.tandaTangan(),
            Instant.now(),
            namaUser(actor),
            perFitur));
    String aksi = versiLama == null ? "dipasang" : banding == 0 ? "dipasang ulang" : "diperbarui";
    return new Hasil(
        "Paket " + m.paket() + " " + m.versi() + " berhasil " + aksi + ".", susun(actor));
  }

  private Map<String, Map<String, byte[]>> kelompokkan(AddonArsip.Isi isi) {
    Map<String, Map<String, byte[]>> hasil = new LinkedHashMap<>();
    Set<String> dipakai = new HashSet<>();
    for (String f : isi.manifest().fitur()) {
      AddonFiturHandler h =
          modul
              .handler(f)
              .orElseThrow(
                  () ->
                      salah(
                          "Fitur "
                              + f
                              + " belum dikenal versi Xentrix ini. Perbarui Xentrix terlebih dahulu."));
      Map<String, byte[]> berkas = new HashMap<>();
      for (String path : h.berkas()) {
        byte[] b = isi.berkas().get(path);
        if (b == null) {
          throw salah("File " + path + " wajib ada di paket add-on.");
        }
        berkas.put(path, b);
        dipakai.add(path);
      }
      h.periksa(berkas);
      hasil.put(f, berkas);
    }
    if (!dipakai.containsAll(isi.berkas().keySet())) {
      throw salah("Paket add-on berisi file yang tidak diizinkan.");
    }
    return hasil;
  }

  private Ringkasan susun(UserAccount actor) {
    List<Paket> paket =
        modul.status().stream()
            .filter(p -> actor.isSa() || p.lisensi() != null)
            .map(AddonService::dto)
            .toList();
    return new Ringkasan(actor.isSa(), paket);
  }

  private static Paket dto(StatusPaket p) {
    Terpasang t = p.terpasang();
    return new Paket(
        p.nama(),
        p.lisensi() == null ? null : p.lisensi().redeemedAt(),
        t == null ? null : t.versi(),
        t == null ? null : t.dipasangPada(),
        t == null ? null : t.dipasangOleh(),
        p.fitur().stream()
            .map(f -> new Fitur(f.kode(), AddonModules.label(f.kode()), f.aktif(), f.alasan()))
            .toList());
  }

  private static String namaUser(UserAccount u) {
    String nama =
        u.getFullName() == null || u.getFullName().isBlank() ? u.getUsername() : u.getFullName();
    return nama != null && nama.length() > 255 ? nama.substring(0, 255) : nama;
  }

  private static void wajibSuperadmin(UserAccount actor) {
    if (actor == null || !actor.isSa()) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Hanya superadmin yang dapat mengelola add-on.");
    }
  }

  private static ApiException salah(String pesan) {
    return new ApiException(HttpStatus.BAD_REQUEST, pesan);
  }
}
