package com.motokredit.master.parameter;

/**
 * Stub hook ganti mode JTO — blueprint §12.11.
 * Blok jika masih ada baris angsuran dengan hari_tunggak_libur > 0.
 * Implementasi nyata setelah Module 4B punya installment_schedules.
 */
public interface HariTunggakLiburChecker {

  boolean existsHariTunggakLiburPositive();
}
