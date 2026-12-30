package com.motokredit.suratpk.service;

import com.motokredit.addon.AddonModules;
import com.motokredit.addon.LicensedAddonModuleCheck;
import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Template dan default Surat PK dari paket add-on yang terpasang. */
@Component
public class AddonSuratPkPaket implements SuratPkPaket {

  private final LicensedAddonModuleCheck modul;

  public AddonSuratPkPaket(LicensedAddonModuleCheck modul) {
    this.modul = modul;
  }

  @Override
  public SuratPkMapping mappingDefault() {
    return SuratPkAddonFitur.mapping(berkas(SuratPkAddonFitur.DEFAULT));
  }

  @Override
  public byte[] template() {
    return berkas(SuratPkAddonFitur.TEMPLATE);
  }

  private byte[] berkas(String path) {
    return modul
        .isi(AddonModules.SURAT_PK)
        .map(isi -> isi.get(path))
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Paket Surat PK belum tersedia atau rusak. Hubungi admin."));
  }
}
