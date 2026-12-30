package com.motokredit.suratpk.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.addon.AddonModuleCheck;
import com.motokredit.addon.AddonModules;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkMapping.Pilihan;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import com.motokredit.suratpk.model.SuratPkMappingTersimpan;
import com.motokredit.suratpk.model.SuratPkMappingTersimpan.Baris;
import com.motokredit.suratpk.model.SuratPkSumber;
import com.motokredit.suratpk.repo.SuratPkMappingRepository;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Mapping;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingBaris;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingPerubahan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingPilihan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingSimpanRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pengaturan mapping sumber Surat PK untuk seluruh perusahaan. Hanya baris yang berbeda dari
 * default paket yang disimpan.
 */
@Service
public class SuratPkMappingService {

  static final String MSG_BENTROK =
      "Pengaturan mapping sudah diubah oleh pengguna lain. Muat ulang untuk melihat data terbaru.";
  static final int MAKS_KONSTANTA = 200;

  private static final Logger log = LoggerFactory.getLogger(SuratPkMappingService.class);

  private final AddonModuleCheck addonModuleCheck;
  private final MenuAccessService menuAccessService;
  private final UserAccountRepository userAccountRepository;
  private final SuratPkPaket paket;
  private final SuratPkMappingRepository repository;

  public SuratPkMappingService(
      AddonModuleCheck addonModuleCheck,
      MenuAccessService menuAccessService,
      UserAccountRepository userAccountRepository,
      SuratPkPaket paket,
      SuratPkMappingRepository repository) {
    this.addonModuleCheck = addonModuleCheck;
    this.menuAccessService = menuAccessService;
    this.userAccountRepository = userAccountRepository;
    this.paket = paket;
    this.repository = repository;
  }

  /** Mapping yang berlaku. Pemanggil sudah memeriksa akses Surat PK. */
  SuratPkMapping berlaku() {
    return paket.mappingDefault().dengan(diatur(repository.baca()));
  }

  @Transactional(readOnly = true)
  public Mapping baca(UserAccount actor) {
    wajibAkses(actor);
    return susun(paket.mappingDefault(), repository.baca());
  }

  @Transactional
  public Mapping simpan(UserAccount actor, MappingSimpanRequest req) {
    wajibAkses(actor);
    if (req == null || req.versi() == null) {
      throw salah("Data pengaturan mapping tidak lengkap.");
    }
    SuratPkMapping bawaan = paket.mappingDefault();
    SuratPkMappingTersimpan lama = repository.baca();
    if (req.versi() != lama.versi()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BENTROK);
    }
    Map<SuratPkMappingKey, Pilihan> baru = diatur(lama);
    List<MappingPerubahan> perubahan = req.perubahan() == null ? List.of() : req.perubahan();
    for (MappingPerubahan p : perubahan) {
      SuratPkMappingKey key =
          SuratPkMappingKey.dariKode(p == null ? null : p.kode())
              .orElseThrow(() -> salah("Baris mapping Surat PK tidak dikenal."));
      Pilihan pilihan = p.bawaan() ? null : validasi(key, p);
      if (pilihan == null || sama(pilihan, bawaan.untuk(key))) {
        baru.remove(key);
      } else {
        baru.put(key, pilihan);
      }
    }
    List<Baris> baris = new ArrayList<>();
    baru.forEach((k, p) -> baris.add(new Baris(k.name(), p.sumber().name(), p.konstanta())));
    SuratPkMappingTersimpan data =
        new SuratPkMappingTersimpan(
            lama.versi() + 1, actor.getId(), Instant.now().truncatedTo(ChronoUnit.MILLIS), baris);
    if (!repository.simpan(data, lama.versi())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BENTROK);
    }
    return susun(bawaan, data);
  }

  private static Pilihan validasi(SuratPkMappingKey key, MappingPerubahan p) {
    SuratPkSumber sumber =
        SuratPkSumber.dariKode(p.sumber())
            .filter(key.pilihan()::contains)
            .orElseThrow(() -> salah("Sumber untuk " + key.label() + " tidak tersedia."));
    if (sumber != SuratPkSumber.KONSTANTA) {
      return new Pilihan(sumber, null);
    }
    String teks = p.konstanta() == null ? "" : p.konstanta().strip();
    if (teks.isEmpty()) {
      throw salah("Konstanta teks untuk " + key.label() + " wajib diisi.");
    }
    if (teks.length() > MAKS_KONSTANTA) {
      throw salah(
          "Konstanta teks untuk " + key.label() + " maksimal " + MAKS_KONSTANTA + " karakter.");
    }
    if (teks.indexOf('\0') >= 0) {
      throw salah("Konstanta teks untuk " + key.label() + " berisi karakter yang tidak didukung.");
    }
    return new Pilihan(sumber, teks);
  }

  private static boolean sama(Pilihan a, Pilihan b) {
    return a.sumber() == b.sumber() && Objects.equals(konstanta(a), konstanta(b));
  }

  private static String konstanta(Pilihan p) {
    return p.sumber() == SuratPkSumber.KONSTANTA && p.konstanta() != null
        ? p.konstanta().strip()
        : null;
  }

  /** Baris yang tidak lagi dikenal katalog dilewati, jadi baris itu memakai default paket. */
  private static Map<SuratPkMappingKey, Pilihan> diatur(SuratPkMappingTersimpan t) {
    Map<SuratPkMappingKey, Pilihan> hasil = new EnumMap<>(SuratPkMappingKey.class);
    for (Baris b : t.baris()) {
      SuratPkMappingKey key = SuratPkMappingKey.dariKode(b.kode()).orElse(null);
      SuratPkSumber sumber = SuratPkSumber.dariKode(b.sumber()).orElse(null);
      if (key == null || sumber == null || !key.pilihan().contains(sumber)) {
        log.warn("Mapping Surat PK tersimpan dilewati: {} = {}", b.kode(), b.sumber());
        continue;
      }
      hasil.put(key, new Pilihan(sumber, b.konstanta()));
    }
    return hasil;
  }

  private Mapping susun(SuratPkMapping bawaan, SuratPkMappingTersimpan t) {
    Map<SuratPkMappingKey, Pilihan> diatur = diatur(t);
    List<MappingBaris> baris =
        Arrays.stream(SuratPkMappingKey.values())
            .map(
                key -> {
                  Pilihan def = bawaan.untuk(key);
                  Pilihan p = diatur.getOrDefault(key, def);
                  return new MappingBaris(
                      key.name(),
                      key.label(),
                      key.fields().stream().map(SuratPkField::sel).collect(Collectors.joining(", ")),
                      p.sumber().name(),
                      konstanta(p),
                      sama(p, def),
                      def.sumber().name(),
                      konstanta(def),
                      key.pilihan().stream()
                          .map(
                              s ->
                                  new MappingPilihan(
                                      s.name(), s.label(), s == SuratPkSumber.KONSTANTA))
                          .toList());
                })
            .toList();
    String oleh =
        t.penyimpanId() == null
            ? null
            : userAccountRepository
                .findById(t.penyimpanId())
                .map(SuratPkMappingService::namaUser)
                .orElse(null);
    return new Mapping(t.versi(), oleh, t.disimpanPada(), baris);
  }

  static String namaUser(UserAccount u) {
    return u.getFullName() == null || u.getFullName().isBlank() ? u.getUsername() : u.getFullName();
  }

  private void wajibAkses(UserAccount actor) {
    addonModuleCheck.requireModule(AddonModules.SURAT_PK);
    menuAccessService.requireMenu(actor, MenuCodes.MASTER_KREDIT);
  }

  private static ApiException salah(String pesan) {
    return new ApiException(HttpStatus.BAD_REQUEST, pesan);
  }
}
