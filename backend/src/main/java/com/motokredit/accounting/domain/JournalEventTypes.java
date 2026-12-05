package com.motokredit.accounting.domain;

/** Kode event jurnal AUTO — Phase 6.3.1. */
public final class JournalEventTypes {

  public static final String TRANSAKSI_DEPOSIT = "TRANSAKSI_DEPOSIT";
  public static final String TRANSAKSI_DEPOSIT_REVERSED = "TRANSAKSI_DEPOSIT_REVERSED";
  public static final String TRANSAKSI_WITHDRAWAL = "TRANSAKSI_WITHDRAWAL";
  public static final String TRANSAKSI_TRANSFER = "TRANSAKSI_TRANSFER";
  public static final String TRANSAKSI_INCOME = "TRANSAKSI_INCOME";
  public static final String TRANSAKSI_EXPENSE = "TRANSAKSI_EXPENSE";
  public static final String TRANSAKSI_KAS_KASANAH = "TRANSAKSI_KAS_KASANAH";
  public static final String TRANSAKSI_LEDGER_LOKAL = "TRANSAKSI_LEDGER_LOKAL";
  public static final String TRANSAKSI_INVENTARIS = "TRANSAKSI_INVENTARIS";
  public static final String TRANSAKSI_BDD = "TRANSAKSI_BDD";
  /** Create Persediaan — Pair Dr/Cr = harga. */
  public static final String TRANSAKSI_PERSEDIAAN = "TRANSAKSI_PERSEDIAAN";
  /** Pengkinian Δ harga Persediaan (PHASE 9.3). */
  public static final String PERSEDIAAN_ADJUST = "PERSEDIAAN_ADJUST";
  /** Convert Persediaan Kendaraan → Agunan (PHASE 9.4). */
  public static final String PERSEDIAAN_CONVERT = "PERSEDIAAN_CONVERT";
  /** Tambah / jual stok Persediaan Lainnya. Jurnal baru, bukan edit create. */
  public static final String PERSEDIAAN_MUTASI = "PERSEDIAAN_MUTASI";
  /** EOD Pair 2 — amortisasi flat Inventaris (per baris jadwal JT). */
  public static final String INVENTARIS_AMORT = "INVENTARIS_AMORT";
  /** Penyelesaian Inventaris — catch-up / residual Pair 2 (bukan EOD). */
  public static final String INVENTARIS_SETTLE_PAIR2 = "INVENTARIS_SETTLE_PAIR2";
  /** Penyelesaian Inventaris — jurnal khusus Dr Pair2 Kredit / Cr Pair1 Debet = nominal. */
  public static final String INVENTARIS_SETTLE = "INVENTARIS_SETTLE";
  /** EOD Pair 2 — amortisasi flat BDD (per baris jadwal JT). */
  public static final String BDD_AMORT = "BDD_AMORT";
  public static final String TRANSAKSI_REVERSAL = "TRANSAKSI_REVERSAL";
  public static final String EARLY_PAYOFF_POKOK = "EARLY_PAYOFF_POKOK";
  public static final String EARLY_PAYOFF_BUNGA = "EARLY_PAYOFF_BUNGA";
  public static final String EARLY_PAYOFF_PENALTY = "EARLY_PAYOFF_PENALTY";
  public static final String EARLY_PAYOFF_DENDA = "EARLY_PAYOFF_DENDA";
  public static final String LOAN_DISBURSED = "LOAN_DISBURSED";
  public static final String LOAN_FEE_PAIR1 = "LOAN_FEE_PAIR1";
  public static final String LOAN_FEE_AMORT = "LOAN_FEE_AMORT";
  public static final String PPKA_FORM = "PPKA_FORM";
  public static final String PPKA_ADJUST = "PPKA_ADJUST";
  public static final String AUTO_DEBET_POKOK = "AUTO_DEBET_POKOK";
  public static final String AUTO_DEBET_BUNGA = "AUTO_DEBET_BUNGA";
  public static final String AUTO_DEBET_DENDA = "AUTO_DEBET_DENDA";
  /** SOD 1 Jan — penutupan laba/rugi ke COA Tahun Lalu (idempotent per business_date). */
  public static final String SOD_LABA_RUGI_TUTUP = "SOD_LABA_RUGI_TUTUP";

  public static final String SRC_TRANSAKSI_DEPOSIT = "TRANSAKSI_DEPOSIT";
  public static final String SRC_TRANSAKSI_WITHDRAWAL = "TRANSAKSI_WITHDRAWAL";
  public static final String SRC_TRANSAKSI_TRANSFER = "TRANSAKSI_TRANSFER";
  public static final String SRC_TRANSAKSI_INCOME = "TRANSAKSI_INCOME";
  public static final String SRC_TRANSAKSI_EXPENSE = "TRANSAKSI_EXPENSE";
  public static final String SRC_TRANSAKSI_KAS_KASANAH = "TRANSAKSI_KAS_KASANAH";
  public static final String SRC_TRANSAKSI_LEDGER_LOKAL = "TRANSAKSI_LEDGER_LOKAL";
  public static final String SRC_TRANSAKSI_INVENTARIS = "TRANSAKSI_INVENTARIS";
  public static final String SRC_TRANSAKSI_BDD = "TRANSAKSI_BDD";
  public static final String SRC_TRANSAKSI_PERSEDIAAN = "TRANSAKSI_PERSEDIAAN";
  public static final String SRC_PERSEDIAAN_ADJUST = "PERSEDIAAN_ADJUST";
  public static final String SRC_PERSEDIAAN_CONVERT = "PERSEDIAAN_CONVERT";
  public static final String SRC_PERSEDIAAN_MUTASI = "PERSEDIAAN_MUTASI";
  public static final String SRC_INVENTARIS_AMOR_LINE = "INVENTARIS_AMOR_LINE";
  /** Source = transaksi_inventaris.id — penyelesaian (Pair 2 catch-up / residual). */
  public static final String SRC_INVENTARIS_SETTLE_PAIR2 = "INVENTARIS_SETTLE_PAIR2";
  /** Source = transaksi_inventaris.id — penyelesaian jurnal khusus Dr B / Cr X. */
  public static final String SRC_INVENTARIS_SETTLE = "INVENTARIS_SETTLE";
  public static final String SRC_BDD_AMOR_LINE = "BDD_AMOR_LINE";
  public static final String SRC_TRANSAKSI_REVERSAL = "TRANSAKSI_REVERSAL";
  public static final String SRC_EARLY_PAYOFF = "EARLY_PAYOFF";
  public static final String SRC_LOAN_ACTIVATION = "LOAN_ACTIVATION";
  public static final String SRC_LOAN_FEE_AMORT_STEP = "LOAN_FEE_AMORT_STEP";
  public static final String SRC_EOD_PPKA = "EOD_PPKA";
  /** EOD (1b) closeout lunas alami — PPKA muntah + penutup Pair 2. */
  public static final String SRC_EOD_CLOSEOUT = "EOD_CLOSEOUT";
  public static final String SRC_AUTO_DEBET = "AUTO_DEBET";
  public static final String SRC_SOD_LABA_RUGI = "SOD_LABA_RUGI";

  private JournalEventTypes() {}
}
