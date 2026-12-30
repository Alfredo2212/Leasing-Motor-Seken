package com.motokredit.addon;

import com.motokredit.common.web.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Satu pemeriksaan status modul add-on untuk menu, tab, dan endpoint. */
@FunctionalInterface
public interface AddonModuleCheck {

  String MESSAGE_NOT_ACTIVE = "Modul ini belum aktif di instalasi ini.";

  /** Semua modul mati. */
  AddonModuleCheck NONE = module -> false;

  boolean isActive(String module);

  default void requireModule(String module) {
    if (!isActive(module)) {
      throw new ApiException(HttpStatus.FORBIDDEN, MESSAGE_NOT_ACTIVE);
    }
  }

  default List<String> activeModules() {
    return AddonModules.ALL.stream().filter(this::isActive).toList();
  }
}
