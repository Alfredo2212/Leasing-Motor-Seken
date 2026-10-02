package com.motokredit.accounting.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.web.dto.GlRowResponse;
import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 6.3.1 — Saldo GL per leaf + cek neraca {@code Σ Aset = Σ Kewajiban + Σ Modal efektif}.
 * Modal efektif = Modal + Pendapatan − Beban (laba berjalan, tanpa closing period).
 */
@Service
public class NeracaService {

  public static final String MSG_NERACA_TIDAK_KLOP =
      "Neraca tidak seimbang (Aset ≠ Kewajiban + Modal). EOD ditolak.";

  private final GlBalanceRepository glRepository;
  private final ChartOfAccountRepository coaRepository;

  public NeracaService(GlBalanceRepository glRepository, ChartOfAccountRepository coaRepository) {
    this.glRepository = glRepository;
    this.coaRepository = coaRepository;
  }

  @Transactional(readOnly = true)
  public List<GlRowResponse> listGlLeaves() {
    List<ChartOfAccount> leaves = coaRepository.findByLevelOrderByKodeAsc((short) 5);
    Map<Long, GlBalance> byId = new HashMap<>();
    for (GlBalance g : glRepository.findAll()) {
      byId.put(g.getCoaId(), g);
    }
    List<GlRowResponse> out = new ArrayList<>();
    for (ChartOfAccount c : leaves) {
      GlBalance g = byId.get(c.getId());
      BigDecimal debet = g == null ? BigDecimal.ZERO : nz(g.getSaldoDebet());
      BigDecimal kredit = g == null ? BigDecimal.ZERO : nz(g.getSaldoKredit());
      char root = rootDigit(c.getKode());
      BigDecimal saldo = natureNet(root, debet, kredit);
      out.add(
          new GlRowResponse(
              c.getId(), c.getKode(), c.getNama(), rootLabel(root), debet, kredit, saldo));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public NeracaCheckResponse check() {
    BigDecimal aset = BigDecimal.ZERO;
    BigDecimal kewajiban = BigDecimal.ZERO;
    BigDecimal modal = BigDecimal.ZERO;
    BigDecimal pendapatan = BigDecimal.ZERO;
    BigDecimal beban = BigDecimal.ZERO;

    Map<Long, ChartOfAccount> coaById = new HashMap<>();
    for (ChartOfAccount c : coaRepository.findAll()) {
      coaById.put(c.getId(), c);
    }

    for (GlBalance g : glRepository.findAll()) {
      ChartOfAccount c = coaById.get(g.getCoaId());
      if (c == null || c.getLevel() != 5) {
        continue;
      }
      char root = rootDigit(c.getKode());
      BigDecimal net = natureNet(root, nz(g.getSaldoDebet()), nz(g.getSaldoKredit()));
      switch (root) {
        case '1' -> aset = aset.add(net);
        case '2' -> kewajiban = kewajiban.add(net);
        case '3' -> modal = modal.add(net);
        case '4' -> pendapatan = pendapatan.add(net);
        case '5' -> beban = beban.add(net);
        default -> {
          /* ignore */
        }
      }
    }

    BigDecimal modalEfektif = modal.add(pendapatan).subtract(beban);
    BigDecimal kanan = kewajiban.add(modalEfektif);
    BigDecimal selisih = aset.subtract(kanan);
    boolean balanced = selisih.compareTo(BigDecimal.ZERO) == 0;

    return new NeracaCheckResponse(
        aset, kewajiban, modal, pendapatan, beban, modalEfektif, selisih, balanced);
  }

  /** Gagal EOD jika neraca tidak klop. */
  @Transactional(readOnly = true)
  public NeracaCheckResponse requireBalanced() {
    NeracaCheckResponse r = check();
    if (!r.balanced()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          MSG_NERACA_TIDAK_KLOP
              + " Aset="
              + r.totalAset().toPlainString()
              + " K+M="
              + r.kewajiban().add(r.modalEfektif()).toPlainString()
              + " selisih="
              + r.selisih().toPlainString());
    }
    return r;
  }

  /** Aset/Beban: Debet−Kredit; Kewajiban/Modal/Pendapatan: Kredit−Debet. */
  public static BigDecimal natureNet(char root, BigDecimal debet, BigDecimal kredit) {
    return switch (root) {
      case '1', '5' -> debet.subtract(kredit);
      case '2', '3', '4' -> kredit.subtract(debet);
      default -> debet.subtract(kredit);
    };
  }

  public static char rootDigit(String kode) {
    if (kode == null || kode.isEmpty()) {
      return '?';
    }
    return kode.charAt(0);
  }

  public static String rootLabel(char root) {
    return switch (root) {
      case '1' -> "ASET";
      case '2' -> "KEWAJIBAN";
      case '3' -> "EKUITAS";
      case '4' -> "PENDAPATAN";
      case '5' -> "BEBAN";
      default -> "LAIN";
    };
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
