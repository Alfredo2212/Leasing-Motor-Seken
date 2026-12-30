package com.motokredit.license.repo;

import java.time.Instant;
import java.util.List;

/** Catatan token MODULE yang sudah ditukar. */
public interface LicenseModuleRedeemRepository {

  LicenseModuleRedeemRepository NONE =
      new LicenseModuleRedeemRepository() {
        @Override
        public boolean existsByNonce(String nonce) {
          return false;
        }

        @Override
        public void save(Redeem redeem) {
          throw new IllegalStateException("Penyimpanan lisensi modul tidak tersedia.");
        }

        @Override
        public List<Redeem> latestPerPaket(String machineCode) {
          return List.of();
        }
      };

  record Redeem(String paket, String machineCode, String nonce, String token, Instant redeemedAt) {}

  boolean existsByNonce(String nonce);

  void save(Redeem redeem);

  /** Catatan terakhir tiap paket untuk satu mesin, urut nama paket. */
  List<Redeem> latestPerPaket(String machineCode);
}
