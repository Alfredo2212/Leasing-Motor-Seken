package com.motokredit.accounting.domain;

/** Kode event jurnal AUTO — Phase 6.3.1. */
public final class JournalEventTypes {

  public static final String TELLER_DEPOSIT = "TELLER_DEPOSIT";
  public static final String TELLER_DEPOSIT_REVERSED = "TELLER_DEPOSIT_REVERSED";
  public static final String TELLER_WITHDRAWAL = "TELLER_WITHDRAWAL";
  public static final String TELLER_TRANSFER = "TELLER_TRANSFER";
  public static final String TELLER_INCOME = "TELLER_INCOME";
  public static final String TELLER_EXPENSE = "TELLER_EXPENSE";
  public static final String TELLER_KAS_KASANAH = "TELLER_KAS_KASANAH";
  public static final String TELLER_REVERSAL = "TELLER_REVERSAL";
  public static final String EARLY_PAYOFF_POKOK = "EARLY_PAYOFF_POKOK";
  public static final String EARLY_PAYOFF_BUNGA = "EARLY_PAYOFF_BUNGA";
  public static final String EARLY_PAYOFF_PENALTY = "EARLY_PAYOFF_PENALTY";
  public static final String EARLY_PAYOFF_DENDA = "EARLY_PAYOFF_DENDA";
  public static final String LOAN_FEE_PAIR1 = "LOAN_FEE_PAIR1";
  public static final String LOAN_FEE_AMORT = "LOAN_FEE_AMORT";
  public static final String PPKA_FORM = "PPKA_FORM";
  public static final String PPKA_ADJUST = "PPKA_ADJUST";

  public static final String SRC_TELLER_DEPOSIT = "TELLER_DEPOSIT";
  public static final String SRC_TELLER_WITHDRAWAL = "TELLER_WITHDRAWAL";
  public static final String SRC_TELLER_TRANSFER = "TELLER_TRANSFER";
  public static final String SRC_TELLER_INCOME = "TELLER_INCOME";
  public static final String SRC_TELLER_EXPENSE = "TELLER_EXPENSE";
  public static final String SRC_TELLER_KAS_KASANAH = "TELLER_KAS_KASANAH";
  public static final String SRC_TELLER_REVERSAL = "TELLER_REVERSAL";
  public static final String SRC_EARLY_PAYOFF = "EARLY_PAYOFF";
  public static final String SRC_LOAN_ACTIVATION = "LOAN_ACTIVATION";
  public static final String SRC_LOAN_FEE_AMORT_STEP = "LOAN_FEE_AMORT_STEP";
  public static final String SRC_EOD_PPKA = "EOD_PPKA";

  private JournalEventTypes() {}
}
