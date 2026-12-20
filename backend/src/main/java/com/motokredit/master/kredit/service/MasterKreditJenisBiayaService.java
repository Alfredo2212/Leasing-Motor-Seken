package com.motokredit.master.kredit.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractBiaya;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractBiayaRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.kredit.domain.MasterKreditJenisBiaya;
import com.motokredit.master.kredit.repo.MasterKreditJenisBiayaRepository;
import com.motokredit.master.kredit.web.dto.MasterKreditJenisBiayaResponse;
import com.motokredit.master.kredit.web.dto.UpsertMasterKreditJenisBiayaRequest;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 6.2.2 — jenis biaya global + Pair 1/2 (§12.15). Jurnal AUTO Pair 1/2 = Module 6.3.
 */
@Service
public class MasterKreditJenisBiayaService {

  public static final String MSG_COA_BELUM_DIATUR = "COA Belum diatur";
  public static final String MSG_DUA_AMOR =
      "Hanya satu COA amortisasi yang diizinkan per jenis biaya.";
  public static final String MSG_MAX_SATU_TINGKAT = "Amortisasi maksimal satu tingkat.";
  public static final String MSG_HAPUS_TERPAKAI =
      "Jenis biaya sudah pernah dipakai, tidak dapat dihapus.";
  public static final String MSG_NONAKTIF =
      "Jenis biaya sudah nonaktif dan tidak dapat dipakai.";
  public static final String MSG_TITIPAN_KURANG =
      "Saldo titipan tidak mencukupi untuk biaya kredit.";

  private final MasterKreditJenisBiayaRepository jenisRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;
  private final LoanContractBiayaRepository kontrakBiayaRepository;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final MasterTransaksiGlobalRepository tellerGlobalRepository;

  public MasterKreditJenisBiayaService(
      MasterKreditJenisBiayaRepository jenisRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService,
      LoanContractBiayaRepository kontrakBiayaRepository,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      MasterTransaksiGlobalRepository tellerGlobalRepository) {
    this.jenisRepository = jenisRepository;
    this.coaRepository = coaRepository;
    this.coaService = coaService;
    this.kontrakBiayaRepository = kontrakBiayaRepository;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.tellerGlobalRepository = tellerGlobalRepository;
  }

  @Transactional(readOnly = true)
  public List<MasterKreditJenisBiayaResponse> list(boolean aktifOnly) {
    List<MasterKreditJenisBiaya> rows =
        aktifOnly
            ? jenisRepository.findByAktifTrueOrderByNamaAsc()
            : jenisRepository.findAllByOrderByNamaAsc();
    return rows.stream().map(this::toResponse).toList();
  }

  @Transactional(readOnly = true)
  public MasterKreditJenisBiaya requireJenis(Long id) {
    return jenisRepository
        .findById(id)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, "Jenis biaya tidak ditemukan."));
  }

  /** Untuk binding baru (form kredit / produk) — histori kontrak tetap lewat {@link #requireJenis}. */
  @Transactional(readOnly = true)
  public MasterKreditJenisBiaya requireJenisAktif(Long id) {
    MasterKreditJenisBiaya row = requireJenis(id);
    if (!row.isAktif()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NONAKTIF);
    }
    return row;
  }

  @Transactional
  public MasterKreditJenisBiayaResponse create(UpsertMasterKreditJenisBiayaRequest request) {
    MasterKreditJenisBiaya row = new MasterKreditJenisBiaya();
    applyAndValidate(row, request, null);
    return toResponse(jenisRepository.save(row));
  }

  @Transactional
  public MasterKreditJenisBiayaResponse update(Long id, UpsertMasterKreditJenisBiayaRequest request) {
    MasterKreditJenisBiaya row = requireJenis(id);
    applyAndValidate(row, request, id);
    row.touchUpdatedAt();
    return toResponse(jenisRepository.save(row));
  }

  @Transactional
  public MasterKreditJenisBiayaResponse setAktif(Long id, boolean aktif) {
    MasterKreditJenisBiaya row = requireJenis(id);
    if (row.isAktif() == aktif) {
      return toResponse(row);
    }
    row.setAktif(aktif);
    row.touchUpdatedAt();
    return toResponse(jenisRepository.save(row));
  }

  @Transactional
  public void delete(Long id) {
    MasterKreditJenisBiaya row = requireJenis(id);
    if (row.isUsedFlag()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_HAPUS_TERPAKAI);
    }
    if (kontrakBiayaRepository.existsByMasterKreditJenisBiayaId(id)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_HAPUS_TERPAKAI);
    }
    jenisRepository.delete(row);
  }

  /** Tandai jenis terpakai saat tersimpan di form kredit (satu arah). */
  @Transactional
  public void markJenisUsed(Long jenisId) {
    if (jenisId == null) {
      return;
    }
    MasterKreditJenisBiaya row = jenisRepository.findById(jenisId).orElse(null);
    if (row != null && !row.isUsedFlag()) {
      row.setUsedFlag(true);
      row.touchUpdatedAt();
      jenisRepository.save(row);
    }
  }

  /**
   * Gate dropping / Setuju: tiap biaya nominal &gt; 0 wajib jenis + Pair 1 (dan Pair 2 jika
   * mode amor) lengkap; cek saldo titipan jika Pair 1 Debet = leaf titipan (Cr setoran Master
   * Transaksi).
   *
   * <p>Sebelum ACTIVE, saldo efektif = saldo berjalan + plafon (karena {@code LOAN_DISBURSED}
   * mengkredit titipan sebelum Pair 1).
   */
  @Transactional(readOnly = true)
  public void requireCompleteForLoanBiaya(Long loanContractId) {
    List<LoanContractBiaya> rows =
        kontrakBiayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loanContractId);
    Set<Long> titipanLeafIds = resolveTitipanLeafIds();
    BigDecimal available = projectedSaldoTitipanForDropGate(loanContractId);

    for (LoanContractBiaya b : rows) {
      if (b.getNominal() == null || b.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      if (b.getMasterKreditJenisBiayaId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      MasterKreditJenisBiaya jenis = requireJenis(b.getMasterKreditJenisBiayaId());
      if (!isMappingLengkap(jenis)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      if (titipanLeafIds.contains(jenis.getPair1CoaDebitId())) {
        if (available.compareTo(b.getNominal()) < 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              MSG_TITIPAN_KURANG
                  + " ("
                  + jenis.getNama()
                  + " "
                  + b.getNominal().toPlainString()
                  + ")");
        }
        available = available.subtract(b.getNominal());
      }
    }
  }

  /** Mode amor live: Pair 1 punya persis 1 sisi leaf {@code is_amortisasi}. */
  @Transactional(readOnly = true)
  public boolean isModeAmorLive(Long jenisId) {
    if (jenisId == null) {
      return false;
    }
    return jenisRepository.findById(jenisId).map(this::computeModeAmor).orElse(false);
  }

  @Transactional(readOnly = true)
  public boolean isModeAmorLiveByBiayaId(Long loanContractBiayaId) {
    if (loanContractBiayaId == null) {
      return false;
    }
    return kontrakBiayaRepository
        .findById(loanContractBiayaId)
        .map(LoanContractBiaya::getMasterKreditJenisBiayaId)
        .map(this::isModeAmorLive)
        .orElse(false);
  }

  /**
   * Resolve Pair 2 live untuk step amortisasi. Gate: Pair 2 lengkap atau {@link
   * #MSG_COA_BELUM_DIATUR}.
   */
  @Transactional(readOnly = true)
  public MasterKreditJenisBiaya requirePair2ForBiayaId(Long loanContractBiayaId) {
    if (loanContractBiayaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    LoanContractBiaya biaya =
        kontrakBiayaRepository
            .findById(loanContractBiayaId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR));
    if (biaya.getMasterKreditJenisBiayaId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    MasterKreditJenisBiaya jenis = requireJenis(biaya.getMasterKreditJenisBiayaId());
    if (!jenis.isPair2Complete()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return jenis;
  }

  private void applyAndValidate(
      MasterKreditJenisBiaya row, UpsertMasterKreditJenisBiayaRequest request, Long excludeId) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request jenis biaya wajib diisi.");
    }
    String nama = request.nama() == null ? null : request.nama().trim();
    if (nama == null || nama.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama biaya wajib diisi.");
    }
    if (nama.length() > 128) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama biaya maksimal 128 karakter.");
    }
    if (jenisRepository.existsByNamaIgnoreCase(nama, excludeId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama jenis biaya sudah dipakai.");
    }

    Long p1Dr = resolveLeafOrNull(request.pair1CoaDebitId(), "Pair 1 Debet");
    Long p1Cr = resolveLeafOrNull(request.pair1CoaCreditId(), "Pair 1 Kredit");
    Long p2Dr = resolveLeafOrNull(request.pair2CoaDebitId(), "Pair 2 Debet");
    Long p2Cr = resolveLeafOrNull(request.pair2CoaCreditId(), "Pair 2 Kredit");

    int amorCount = countAmor(p1Dr, p1Cr);
    if (amorCount >= 2) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_DUA_AMOR);
    }
    boolean modeAmor = amorCount == 1;
    if (modeAmor) {
      if (p2Dr == null || p2Cr == null) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Pair 2 wajib diisi jika Pair 1 menyentuh COA amortisasi.");
      }
      validatePair2Amor(p1Dr, p1Cr, p2Dr, p2Cr);
    } else {
      // Non-amor: Pair 2 tidak dipakai — kosongkan agar tidak menyesatkan
      p2Dr = null;
      p2Cr = null;
    }

    row.setNama(nama);
    row.setPair1CoaDebitId(p1Dr);
    row.setPair1CoaCreditId(p1Cr);
    row.setPair2CoaDebitId(p2Dr);
    row.setPair2CoaCreditId(p2Cr);

    coaService.markUsed(p1Dr);
    coaService.markUsed(p1Cr);
    coaService.markUsed(p2Dr);
    coaService.markUsed(p2Cr);
  }

  private void validatePair2Amor(Long p1Dr, Long p1Cr, Long p2Dr, Long p2Cr) {
    Long amorLeaf = isAmor(p1Dr) ? p1Dr : p1Cr;
    boolean p2DrAmor = isAmor(p2Dr);
    boolean p2CrAmor = isAmor(p2Cr);
    int p2AmorCount = (p2DrAmor ? 1 : 0) + (p2CrAmor ? 1 : 0);
    if (p2AmorCount != 1) {
      // Pair 2 harus persis 1 sisi = leaf amor yang sama (ulang), sisi lain non-amor
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_MAX_SATU_TINGKAT);
    }
    Long p2AmorLeaf = p2DrAmor ? p2Dr : p2Cr;
    if (!amorLeaf.equals(p2AmorLeaf)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_MAX_SATU_TINGKAT);
    }
  }

  private int countAmor(Long debitId, Long creditId) {
    return (isAmor(debitId) ? 1 : 0) + (isAmor(creditId) ? 1 : 0);
  }

  private boolean isAmor(Long coaId) {
    if (coaId == null) {
      return false;
    }
    return coaRepository.findById(coaId).map(ChartOfAccount::isAmortisasi).orElse(false);
  }

  private boolean computeModeAmor(MasterKreditJenisBiaya jenis) {
    return countAmor(jenis.getPair1CoaDebitId(), jenis.getPair1CoaCreditId()) == 1;
  }

  private boolean isMappingLengkap(MasterKreditJenisBiaya jenis) {
    if (!jenis.isPair1Complete()) {
      return false;
    }
    if (computeModeAmor(jenis) && !jenis.isPair2Complete()) {
      return false;
    }
    return true;
  }

  private Long resolveLeafOrNull(Long coaId, String label) {
    if (coaId == null) {
      return null;
    }
    return coaService.requireLeafForMapping(coaId, label).getId();
  }

  /**
   * Leaf titipan operasional = Master Transaksi Titipan Nasabah (global).
   * Pair 1 Debet ke leaf ini = mengurangi saldo titipan.
   */
  private Set<Long> resolveTitipanLeafIds() {
    Set<Long> out = new HashSet<>();
    tellerGlobalRepository
        .findById(MasterTransaksiGlobal.SINGLETON_ID)
        .map(MasterTransaksiGlobal::getTitipanNasabahCoaId)
        .ifPresent(out::add);
    return out;
  }

  private BigDecimal saldoTitipanOf(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .map(ContractBalance::getSaldoTitipan)
        .orElse(BigDecimal.ZERO);
  }

  /** Saldo titipan + plafon jika kredit belum ACTIVE (proyeksi LOAN_DISBURSED). */
  private BigDecimal projectedSaldoTitipanForDropGate(Long loanContractId) {
    BigDecimal saldo = saldoTitipanOf(loanContractId);
    LoanContract loan = loanContractRepository.findById(loanContractId).orElse(null);
    if (loan == null) {
      return saldo;
    }
    if (LoanContractStatus.ACTIVE.equals(loan.getStatus())
        || LoanContractStatus.PAID_OFF.equals(loan.getStatus())) {
      return saldo;
    }
    if (loan.getPlafon() == null || loan.getPlafon().compareTo(BigDecimal.ZERO) <= 0) {
      return saldo;
    }
    return saldo.add(loan.getPlafon());
  }

  private MasterKreditJenisBiayaResponse toResponse(MasterKreditJenisBiaya j) {
    boolean modeAmor = computeModeAmor(j);
    boolean p1 = j.isPair1Complete();
    boolean p2 = j.isPair2Complete();
    boolean lengkap = p1 && (!modeAmor || p2);
    return new MasterKreditJenisBiayaResponse(
        j.getId(),
        j.getNama(),
        j.getPair1CoaDebitId(),
        labelOf(j.getPair1CoaDebitId()),
        j.getPair1CoaCreditId(),
        labelOf(j.getPair1CoaCreditId()),
        j.getPair2CoaDebitId(),
        labelOf(j.getPair2CoaDebitId()),
        j.getPair2CoaCreditId(),
        labelOf(j.getPair2CoaCreditId()),
        modeAmor,
        p1,
        p2,
        lengkap,
        j.isUsedFlag(),
        j.isAktif(),
        j.getUpdatedAt());
  }

  private String labelOf(Long coaId) {
    if (coaId == null) {
      return null;
    }
    return coaRepository
        .findById(coaId)
        .map(c -> c.getKode() + " — " + c.getNama())
        .orElse(null);
  }
}
