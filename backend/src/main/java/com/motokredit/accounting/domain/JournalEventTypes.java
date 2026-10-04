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

  public static final String SRC_TRANSAKSI_DEPOSIT = "TRANSAKSI_DEPOSIT";
  public static final String SRC_TRANSAKSI_WITHDRAWAL = "TRANSAKSI_WITHDRAWAL";
  public static final String SRC_TRANSAKSI_TRANSFER = "TRANSAKSI_TRANSFER";
  public static final String SRC_TRANSAKSI_INCOME = "TRANSAKSI_INCOME";
  public static final String SRC_TRANSAKSI_EXPENSE = "TRANSAKSI_EXPENSE";
  public static final String SRC_TRANSAKSI_KAS_KASANAH = "TRANSAKSI_KAS_KASANAH";
  public static final String SRC_TRANSAKSI_LEDGER_LOKAL = "TRANSAKSI_LEDGER_LOKAL";
  public static final String SRC_TRANSAKSI_REVERSAL = "TRANSAKSI_REVERSAL";
  public static final String SRC_EARLY_PAYOFF = "EARLY_PAYOFF";
  public static final String SRC_LOAN_ACTIVATION = "LOAN_ACTIVATION";
  public static final String SRC_LOAN_FEE_AMORT_STEP = "LOAN_FEE_AMORT_STEP";
  public static final String SRC_EOD_PPKA = "EOD_PPKA";
  public static final String SRC_AUTO_DEBET = "AUTO_DEBET";

  private JournalEventTypes() {}
}
