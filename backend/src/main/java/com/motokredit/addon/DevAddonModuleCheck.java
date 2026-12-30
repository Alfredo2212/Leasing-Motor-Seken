package com.motokredit.addon;

import java.net.URL;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Saklar modul sementara khusus dev, sampai pemeriksaan lisensi modul tersedia. Default mati.
 * Saklar hanya dihormati bila aplikasi berjalan dari folder kelas ({@code target/classes} atau
 * IDE). Build produksi berjalan dari jar, jadi saklar diabaikan di sana.
 */
@Component
public class DevAddonModuleCheck implements AddonModuleCheck {

  private static final Logger log = LoggerFactory.getLogger(DevAddonModuleCheck.class);

  private final Set<String> aktif;

  @Autowired
  public DevAddonModuleCheck(@Value("${app.addon.dev-modules:}") String modules) {
    this(modules, berjalanDariFolderKelas());
  }

  DevAddonModuleCheck(String modules, boolean modeDev) {
    Set<String> diminta =
        Arrays.stream((modules == null ? "" : modules).split(","))
            .map(m -> m.strip().toUpperCase(Locale.ROOT))
            .filter(m -> !m.isEmpty())
            .collect(Collectors.toUnmodifiableSet());
    if (!modeDev) {
      if (!diminta.isEmpty()) {
        log.warn("Saklar modul dev diabaikan karena aplikasi berjalan dari jar.");
      }
      this.aktif = Set.of();
      return;
    }
    this.aktif =
        diminta.stream().filter(AddonModules.ALL::contains).collect(Collectors.toUnmodifiableSet());
    if (!aktif.isEmpty()) {
      log.warn("Modul add-on diaktifkan lewat saklar dev: {}", aktif);
    }
  }

  @Override
  public boolean isActive(String module) {
    return module != null && aktif.contains(module);
  }

  /** True hanya bila kelas ini dimuat langsung dari disk, bukan dari dalam jar. */
  public static boolean berjalanDariFolderKelas() {
    URL lokasi = DevAddonModuleCheck.class.getResource("DevAddonModuleCheck.class");
    return lokasi != null && "file".equals(lokasi.getProtocol());
  }
}
