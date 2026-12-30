package com.motokredit.license.service;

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
 * di-reset), {@code flyway_schema_history}, seluruh {@code users} (termasuk SA), dan katalog master
 * (COA + flag RAK, {@code master_cabang}, wilayah, produk, bank kas, master_* global, mapping COA
 * per user, titik Kehadiran). Menghapus transaksi, jurnal, kontrak, debitur, persediaan trx, dan
 * agunan, lalu mereset tanggal bisnis ke hari kalender server Asia/Jakarta.
 *
 * <p>Cabang §9.10 / PHASE 18.3: <strong>jangan</strong> truncate {@code master_cabang} atau COA RAK
 * ({@code chart_of_accounts.is_rak}).
 *
 * <p>Di-wire dari {@link LicenseService} hanya setelah kode lisensi pertama kali diterima. Trial
 * yang habis tidak memanggil wipe ini. {@code users} tidak di-truncate: master yang dipertahankan
 * masih mereferensi user, sehingga mengosongkan user lalu menyemai ulang SA gagal di server.
 */
@Service
public class FactoryWipeService {

  /**
   * Katalog / fondasi multi-cabang yang wajib tetap ada setelah wipe (Cabang §9.10). Dipakai assertion
   * tes + dokumentasi — bukan daftar TRUNCATE.
   */
  public static final List<String> PRESERVE_CABANG_RAK_TABLES =
      List.of(
          "master_cabang",
          "chart_of_accounts",
          "kehadiran_points",
          "license_branch_redeems",
          "user_laporan_scope");

  /**
   * Tabel transaksi, jurnal, dan agunan yang di-TRUNCATE. Bukan user dan bukan katalog master.
   * Urutan tidak penting — PostgreSQL menyelesaikan FK antar tabel dalam satu pernyataan TRUNCATE.
   */
  public static final List<String> CLEAR_TABLES =
      List.of(
          // child / line tables first conceptually; TRUNCATE multi-table handles FKs
          "persediaan_pengkinian_jejak",
          "persediaan_mutasi_jejak",
          "persediaan_convert_jejak",
          "inventaris_penyelesaian_jejak",
          "transaksi_early_payoff_snapshots",
          "transaksi_kas_kasanah_denominasi",
          // tanpa FK ke transaksi, tetapi harus nol bersama jurnal agar stok = saldo GL
          "kas_kasanah_denominasi_stok",
          "kas_kasanah_denominasi_eod_snapshots",
          "transaksi_inventaris_amor_lines",
          "transaksi_bdd_amor_lines",
          "transaksi_ledger_lokal_lines",
          "loan_fee_amort_steps",
          "agunan_foto",
          "debitur_kontak_darurat",
          "denah_lokasi_titik",
          "otorisasi_snapshots",
          "otorisasi_edge_sync",
          "rincian_aba_deposito_perpanjangan",
          "journal_lines",
          "installment_eod_snapshots",
          "contract_eod_snapshots",
          "agunan_eod_snapshots",
          "loan_fee_amort_states",
          "auto_debet_allocations",
          "eod_ppka_stub_journals",
          "activation_stub_journals",
          "installment_schedules",
          "contract_balances",
          "loan_contract_biaya",
          "surat_pk_mapping",
          "surat_pk_mapping_versi",
          "surat_pk_unduhan",
          "surat_pk_nilai",
          "surat_pk",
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
          "transaksi_persediaan_foto",
          "transaksi_persediaan",
          "journal_entries",
          "gl_balances",
          "otorisasi_requests",
          "eod_runs",
          "rincian_aba",
          "penomoran_kontrak_seq");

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
   * Bersihkan data operasional setelah unlock sukses. Caller sudah set status unlocked di {@code
   * license_state}. Transaksi, jurnal, kontrak, dan agunan dihapus. User dan master COA tidak
   * diubah. Tanggal sistem kembali ke hari ini.
   */
  @Transactional
  public void wipeForLicenseUnlocked() {
    // Tulis unlock dulu, lalu baca ulang agar presisi waktu database jadi patokan.
    // clear() membuang perubahan yang belum di-flush; tanpa ini anchor terlihat berubah.
    entityManager.flush();
    LicenseState licenseBefore = requireLicenseRow();
    entityManager.refresh(licenseBefore);
    InstantSnapshot anchors = InstantSnapshot.of(licenseBefore);

    truncateClearTables();
    resetNumberingSingletons();
    resetPenomoranSettings();
    resetSystemBusinessDate();

    entityManager.flush();
    entityManager.clear();
    assertPostconditions(anchors);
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

  private void assertPostconditions(InstantSnapshot anchors) {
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

    Long cabangCount = jdbc.queryForObject("SELECT COUNT(*) FROM master_cabang", Long.class);
    if (cabangCount == null || cabangCount < 1L) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Wipe gagal: master cabang hilang (harus tetap ada setelah factory wipe).");
    }

    Long coaCount = jdbc.queryForObject("SELECT COUNT(*) FROM chart_of_accounts", Long.class);
    if (coaCount == null || coaCount < 1L) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Wipe gagal: Chart of Accounts hilang (termasuk flag RAK).");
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
