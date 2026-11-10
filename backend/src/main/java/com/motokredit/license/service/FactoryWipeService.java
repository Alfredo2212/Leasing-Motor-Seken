package com.motokredit.license.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.MenuCodes;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.SystemBusinessDate;
import com.motokredit.license.domain.LicenseState;
import com.motokredit.license.repo.LicenseStateRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Factory wipe / reset tanpa drop schema. Mempertahankan {@code license_state} (anchor trial tidak
 * di-reset) + {@code flyway_schema_history} + katalog berat (COA, wilayah, produk, bank kas,
 * master_* global). Menghapus data transaksi/user/jurnal lalu mereset tanggal bisnis ke hari
 * kalender server Asia/Jakarta.
 *
 * <p>Di-wire dari {@link LicenseService}: expire wipe saat TRIAL→LOCKED, unlock wipe setelah token
 * valid.
 */
@Service
public class FactoryWipeService {

  /** BCrypt V2 seed untuk plaintext {@code Admin@123}. */
  public static final String SA_PASSWORD_HASH =
      "$2a$10$ePKwY.VRHurcxezvdmgHb.xYOtkxSoFFiKdbHgZNYQxNRDjLUhoK2";

  public static final String SA_USERNAME = "admin";
  public static final String SA_FULL_NAME = "Security Administrator";

  /**
   * Tabel bisnis/transaksi/user yang di-TRUNCATE (bukan katalog berat). Urutan tidak penting —
   * PostgreSQL menyelesaikan FK antar tabel yang disebut dalam satu pernyataan TRUNCATE.
   */
  public static final List<String> CLEAR_TABLES =
      List.of(
          // child / line tables first conceptually; TRUNCATE multi-table handles FKs
          "transaksi_inventaris_amor_lines",
          "transaksi_bdd_amor_lines",
          "transaksi_ledger_lokal_lines",
          "loan_fee_amort_steps",
          "agunan_foto",
          "debitur_kontak_darurat",
          "otorisasi_snapshots",
          "rincian_aba_deposito_perpanjangan",
          "journal_lines",
          "installment_eod_snapshots",
          "contract_eod_snapshots",
          "loan_fee_amort_states",
          "auto_debet_allocations",
          "eod_ppka_stub_journals",
          "activation_stub_journals",
          "installment_schedules",
          "contract_balances",
          "loan_contract_biaya",
          "agunan",
          "loan_contracts",
          "debitur",
          "transaksi_deposit_reversals",
          "transaksi_reversals",
          "transaksi_deposits",
          "transaksi_withdrawals",
          "transaksi_transfers",
          "transaksi_incomes",
          "transaksi_expenses",
          "transaksi_kas_kasanah",
          "transaksi_ledger_lokal",
          "transaksi_early_payoffs",
          "transaksi_inventaris",
          "transaksi_bdd",
          "journal_entries",
          "gl_balances",
          "otorisasi_requests",
          "eod_runs",
          "rincian_aba",
          "company_branding",
          "company_laporan_column_prefs",
          "libur_tambahan",
          "hari_masuk_override",
          "security_audit_events",
          "dashboard_chat_messages",
          "user_calendar_notes",
          "user_menus",
          "user_hak_otorisasi",
          "user_limits",
          // per-user mapping (FK ke users) — global masters tetap
          "master_transaksi_coa_maps",
          "penomoran_kontrak_seq",
          "users");

  private final JdbcTemplate jdbc;
  private final LicenseStateRepository licenseStateRepository;
  private final EntityManager entityManager;
  private final Clock clock;

  @Autowired
  public FactoryWipeService(
      JdbcTemplate jdbc,
      LicenseStateRepository licenseStateRepository,
      EntityManager entityManager) {
    this(jdbc, licenseStateRepository, entityManager, Clock.system(LicenseService.ZONE));
  }

  /** Constructor uji: jam dinding kalender bisa diganti. */
  public FactoryWipeService(
      JdbcTemplate jdbc,
      LicenseStateRepository licenseStateRepository,
      EntityManager entityManager,
      Clock clock) {
    this.jdbc = jdbc;
    this.licenseStateRepository = licenseStateRepository;
    this.entityManager = entityManager;
    this.clock = clock;
  }

  /**
   * Wipe setelah trial expire → LOCKED. Tidak membuat ulang SA (tidak ada login password sampai
   * unlock). Anchor {@code license_state} tidak diubah. Idempotent: jika {@code users} sudah kosong
   * (wipe sebelumnya), langsung return.
   */
  @Transactional
  public void wipeForLicenseExpired() {
    Long users = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
    if (users != null && users == 0L) {
      return;
    }
    wipeCore(false);
  }

  /**
   * Wipe setelah unlock sukses. Caller sudah set / mempertahankan status unlocked di {@code
   * license_state}. Membuat ulang SA {@code admin} / {@code Admin@123}.
   */
  @Transactional
  public void wipeForLicenseUnlocked() {
    wipeCore(true);
  }

  private void wipeCore(boolean recreateSa) {
    LicenseState licenseBefore = requireLicenseRow();
    InstantSnapshot anchors = InstantSnapshot.of(licenseBefore);

    detachPreservedUserFks();
    truncateClearTables();
    resetNumberingSingletons();
    resetPenomoranSettings();
    resetSecuritySettings();
    reseedCompanyBranding();
    resetSystemBusinessDate();

    if (recreateSa) {
      reseedSecurityAdministrator();
    }

    entityManager.clear();
    assertPostconditions(recreateSa, anchors);
  }

  private void detachPreservedUserFks() {
    jdbc.update("UPDATE master_transaksi_globals SET updated_by = NULL WHERE updated_by IS NOT NULL");
    jdbc.update("UPDATE master_pembukuan_globals SET updated_by = NULL WHERE updated_by IS NOT NULL");
  }

  private void truncateClearTables() {
    String joined =
        CLEAR_TABLES.stream().map(t -> "\"" + t + "\"").collect(Collectors.joining(", "));
    jdbc.execute("TRUNCATE TABLE " + joined + " RESTART IDENTITY");
  }

  private void resetNumberingSingletons() {
    jdbc.update("UPDATE loan_ref_seq SET next_value = 1 WHERE id = 1");
    jdbc.update("UPDATE debitur_cif_seq SET next_value = 1 WHERE id = 1");
    jdbc.update("UPDATE penomoran_rekening_seq SET next_value = 1 WHERE id = 1");
    jdbc.update("UPDATE inventaris_nomor_seq SET next_value = 1 WHERE id = 1");
  }

  private void resetPenomoranSettings() {
    jdbc.update(
        """
        UPDATE penomoran_settings
           SET kode_tengah_kontrak = 'KRD',
               prefix_rekening = '01',
               kontrak_pernah_terbit = FALSE,
               rekening_pernah_terbit = FALSE,
               updated_at = NOW()
         WHERE id = 1
        """);
  }

  private void resetSecuritySettings() {
    jdbc.update(
        """
        INSERT INTO security_settings (setting_key, setting_value, updated_at)
        VALUES ('session_idle_minutes', '15', NOW())
        ON CONFLICT (setting_key) DO UPDATE
        SET setting_value = EXCLUDED.setting_value,
            updated_at = NOW()
        """);
  }

  /** Singleton kosong seperti V92 — login/branding publik hard-fail jika baris hilang. */
  private void reseedCompanyBranding() {
    jdbc.update(
        """
        INSERT INTO company_branding (id, kop_surat_aktif, created_at, updated_at)
        VALUES (1, TRUE, NOW(), NOW())
        ON CONFLICT (id) DO NOTHING
        """);
  }

  private void resetSystemBusinessDate() {
    LocalDate today = LocalDate.now(clock);
    int updated =
        jdbc.update(
            """
            UPDATE system_business_date
               SET business_date = ?,
                   day_status = ?,
                   updated_at = NOW()
             WHERE id = 1
            """,
            java.sql.Date.valueOf(today),
            SystemBusinessDate.DAY_OPEN);
    if (updated != 1) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Tanggal sistem belum diinisialisasi. Jalankan migrasi V22.");
    }
  }

  private void reseedSecurityAdministrator() {
    Long userId =
        jdbc.queryForObject(
            """
            INSERT INTO users (username, password_hash, full_name, is_active, is_sa, account_status)
            VALUES (?, ?, ?, TRUE, TRUE, 'ACTIVE')
            RETURNING id
            """,
            Long.class,
            SA_USERNAME,
            SA_PASSWORD_HASH,
            SA_FULL_NAME);
    if (userId == null) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat ulang Security Administrator.");
    }

    for (String menu : MenuCodes.ASSIGNABLE) {
      jdbc.update(
          """
          INSERT INTO user_menus (user_id, menu_code)
          VALUES (?, ?)
          ON CONFLICT (user_id, menu_code) DO NOTHING
          """,
          userId,
          menu);
    }
    for (String hak : HakOtorisasiCodes.ALL) {
      jdbc.update(
          """
          INSERT INTO user_hak_otorisasi (user_id, jenis_otorisasi)
          VALUES (?, ?)
          ON CONFLICT (user_id, jenis_otorisasi) DO NOTHING
          """,
          userId,
          hak);
    }
    jdbc.update(
        """
        INSERT INTO user_limits (user_id, updated_at)
        VALUES (?, NOW())
        ON CONFLICT (user_id) DO NOTHING
        """,
        userId);
  }

  private void assertPostconditions(boolean expectSa, InstantSnapshot anchors) {
    Long licenseCount =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM license_state WHERE id = ?", Long.class, LicenseState.SINGLETON_ID);
    if (licenseCount == null || licenseCount != 1L) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Wipe gagal: baris license_state tidak utuh.");
    }

    LicenseState after = requireLicenseRow();
    if (!anchors.matches(after)) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Wipe gagal: anchor license_state berubah (trial tidak boleh di-refresh).");
    }

    Long users = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
    long expectedUsers = expectSa ? 1L : 0L;
    if (users == null || users != expectedUsers) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Wipe gagal: jumlah user tidak sesuai (" + users + ", diharapkan " + expectedUsers + ").");
    }

    if (expectSa) {
      Long sa =
          jdbc.queryForObject(
              "SELECT COUNT(*) FROM users WHERE username = ? AND is_sa = TRUE",
              Long.class,
              SA_USERNAME);
      if (sa == null || sa != 1L) {
        throw new ApiException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Wipe gagal: Security Administrator tidak tersedia setelah unlock.");
      }
    }

    LocalDate expectedDate = LocalDate.now(clock);
    LocalDate actualDate =
        jdbc.queryForObject(
            "SELECT business_date FROM system_business_date WHERE id = 1", LocalDate.class);
    String dayStatus =
        jdbc.queryForObject(
            "SELECT day_status FROM system_business_date WHERE id = 1", String.class);
    if (!expectedDate.equals(actualDate) || !SystemBusinessDate.DAY_OPEN.equals(dayStatus)) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Wipe gagal: tanggal sistem tidak di-reset ke hari server.");
    }
  }

  private LicenseState requireLicenseRow() {
    return licenseStateRepository
        .findById(LicenseState.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Status lisensi belum diinisialisasi. Jalankan migrasi V97."));
  }

  /** Snapshot anchor yang wajib sama sebelum/sesudah wipe. */
  private record InstantSnapshot(
      java.time.Instant firstLoginAt,
      LocalDate firstLoginBusinessDate,
      java.time.Instant unlockedAt,
      String redeemedNonce,
      String boundMachineCode,
      int successfulEodCount) {

    static InstantSnapshot of(LicenseState state) {
      return new InstantSnapshot(
          state.getFirstLoginAt(),
          state.getFirstLoginBusinessDate(),
          state.getUnlockedAt(),
          state.getRedeemedNonce(),
          state.getBoundMachineCode(),
          state.getSuccessfulEodCount());
    }

    boolean matches(LicenseState state) {
      return java.util.Objects.equals(firstLoginAt, state.getFirstLoginAt())
          && java.util.Objects.equals(firstLoginBusinessDate, state.getFirstLoginBusinessDate())
          && java.util.Objects.equals(unlockedAt, state.getUnlockedAt())
          && java.util.Objects.equals(redeemedNonce, state.getRedeemedNonce())
          && java.util.Objects.equals(boundMachineCode, state.getBoundMachineCode())
          && successfulEodCount == state.getSuccessfulEodCount();
    }
  }
}
