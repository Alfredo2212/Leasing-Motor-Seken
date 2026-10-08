package com.motokredit.loan.service;

import com.motokredit.agunan.service.AgunanService;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractBiaya;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractBiayaRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.web.dto.ActivationStubJournalItemResponse;
import com.motokredit.loan.web.dto.CreateLoanContractRequest;
import com.motokredit.loan.web.dto.InstallmentScheduleItemResponse;
import com.motokredit.loan.web.dto.JadwalPreviewAngsuranRow;
import com.motokredit.loan.web.dto.LoanAgunanRingkasDto;
import com.motokredit.loan.web.dto.LoanBiayaStubDto;
import com.motokredit.loan.web.dto.LoanContractListItemResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.loan.web.dto.LoanJadwalPreviewResponse;
import com.motokredit.loan.web.dto.UpdateLoanContractRequest;
import com.motokredit.master.domain.Product;
import com.motokredit.master.kredit.domain.MasterKreditJenisBiaya;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.repo.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanContractService {

  private static final BigDecimal LTV_WARN_THRESHOLD = new BigDecimal("90");
  private static final int LOOKUP_ACTIVE_LIMIT = 30;

  private final LoanContractRepository loanContractRepository;
  private final LoanContractBiayaRepository biayaRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final ActivationStubJournalRepository stubJournalRepository;
  private final DebiturRepository debiturRepository;
  private final ProductRepository productRepository;
  private final AgunanService agunanService;
  private final SystemDateService systemDateService;
  private final MasterKreditJenisBiayaService jenisBiayaService;

  @PersistenceContext
  private EntityManager entityManager;

  public LoanContractService(
      LoanContractRepository loanContractRepository,
      LoanContractBiayaRepository biayaRepository,
      InstallmentScheduleRepository scheduleRepository,
      ActivationStubJournalRepository stubJournalRepository,
      DebiturRepository debiturRepository,
      ProductRepository productRepository,
      AgunanService agunanService,
      SystemDateService systemDateService,
      MasterKreditJenisBiayaService jenisBiayaService) {
    this.loanContractRepository = loanContractRepository;
    this.biayaRepository = biayaRepository;
    this.scheduleRepository = scheduleRepository;
    this.stubJournalRepository = stubJournalRepository;
    this.debiturRepository = debiturRepository;
    this.productRepository = productRepository;
    this.agunanService = agunanService;
    this.systemDateService = systemDateService;
    this.jenisBiayaService = jenisBiayaService;
  }

  @Transactional(readOnly = true)
  public List<LoanContractListItemResponse> list() {
    return loanContractRepository.findAllByOrderByCreatedAtDesc().stream()
        .map(this::toListItem)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<LoanContractListItemResponse> lookup(String q) {
    return lookup(q, false);
  }

  /**
   * @param activeOnly bila true: hanya ACTIVE, norek wajib terisi, max {@link #LOOKUP_ACTIVE_LIMIT}
   */
  @Transactional(readOnly = true)
  public List<LoanContractListItemResponse> lookup(String q, boolean activeOnly) {
    String trimmed = q == null ? "" : q.trim();
    if (activeOnly) {
      if (trimmed.isEmpty()) {
        return List.of();
      }
      return loanContractRepository
          .lookupActive(trimmed, LoanContractStatus.ACTIVE)
          .stream()
          .filter(
              l ->
                  l.getNomorRekeningKredit() != null
                      && !l.getNomorRekeningKredit().isBlank())
          .limit(LOOKUP_ACTIVE_LIMIT)
          .map(this::toListItem)
          .toList();
    }
    boolean qBlank = trimmed.isEmpty();
    return loanContractRepository.lookup(trimmed, qBlank).stream().map(this::toListItem).toList();
  }

  @Transactional(readOnly = true)
  public LoanContractResponse get(Long id) {
    return toResponse(requireLoan(id));
  }

  @Transactional(readOnly = true)
  public List<InstallmentScheduleItemResponse> listJadwal(Long loanId) {
    requireLoan(loanId);
    return scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loanId).stream()
        .map(
            s ->
                new InstallmentScheduleItemResponse(
                    s.getId(),
                    s.getNoAngsuran(),
                    s.getTglJatuhTempo(),
                    s.getPokok(),
                    s.getBunga(),
                    s.getTotal(),
                    s.getSisaPokok(),
                    s.getSisaBunga(),
                    s.getDenda(),
                    s.getHariTunggak(),
                    s.getHariTunggakLibur(),
                    s.getStatus()))
        .toList();
  }

  /**
   * Estimasi jadwal flat (generator sama dengan aktivasi) — read-only, tidak write DB / nomor.
   * Untuk Dropping Detail & Otorisasi Preview.
   */
  @Transactional(readOnly = true)
  public LoanJadwalPreviewResponse previewJadwal(Long loanId) {
    LoanContract loan = requireLoan(loanId);
    if (loan.getPlafon() == null
        || loan.getTenorBulan() == null
        || loan.getTenorBulan() <= 0
        || loan.getSukuBungaFlat() == null
        || loan.getTanggalMulai() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Preview membutuhkan plafon, tenor, suku bunga, dan tanggal mulai angsuran.");
    }

    Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    Product p =
        loan.getProductId() == null
            ? null
            : productRepository.findById(loan.getProductId()).orElse(null);
    List<LoanBiayaStubDto> biaya =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId()).stream()
            .map(
                b ->
                    new LoanBiayaStubDto(
                        b.getMasterKreditJenisBiayaId(), b.getNama(), b.getNominal()))
            .toList();
    List<LoanAgunanRingkasDto> agunan = agunanService.listRingkasByLoan(loan.getId());

    LocalDate tanggalSistem = systemDateService.current();
    List<InstallmentSchedule> generated =
        FlatScheduleGenerator.generate(
            loan.getId(),
            loan.getPlafon(),
            loan.getTenorBulan(),
            loan.getSukuBungaFlat(),
            loan.getTanggalMulai(),
            tanggalSistem);

    BigDecimal sisa = loan.getPlafon();
    List<JadwalPreviewAngsuranRow> rows = new ArrayList<>(generated.size());
    BigDecimal totalAngsuran = BigDecimal.ZERO;
    for (InstallmentSchedule s : generated) {
      sisa = sisa.subtract(s.getPokok());
      if (sisa.compareTo(BigDecimal.ZERO) < 0) {
        sisa = BigDecimal.ZERO;
      }
      totalAngsuran = totalAngsuran.add(s.getTotal());
      rows.add(
          new JadwalPreviewAngsuranRow(
              s.getNoAngsuran(),
              s.getTglJatuhTempo(),
              s.getPokok(),
              s.getBunga(),
              s.getTotal(),
              sisa,
              "Estimasi"));
    }

    BigDecimal pokokBulan =
        generated.isEmpty() ? BigDecimal.ZERO : generated.get(0).getPokok();
    BigDecimal bungaBulan =
        generated.isEmpty() ? BigDecimal.ZERO : generated.get(0).getBunga();
    BigDecimal totalBulan = pokokBulan.add(bungaBulan);

    return new LoanJadwalPreviewResponse(
        loan.getId(),
        loan.getNoReferensiInternal(),
        "Nomor kontrak terbit setelah otorisasi",
        d != null ? d.getCif() : null,
        d != null ? d.getNamaLengkap() : null,
        p != null ? p.getKode() : null,
        p != null ? p.getNama() : null,
        loan.getStatus(),
        loan.getMetodeBunga(),
        loan.getTujuanPenggunaan(),
        loan.getHargaKendaraan(),
        loan.getUangMuka(),
        loan.getPlafon(),
        loan.getTenorBulan(),
        loan.getSukuBungaFlat(),
        loan.getTanggalPengajuan(),
        loan.getTargetPencairan(),
        loan.getTanggalMulai(),
        tanggalSistem,
        biaya,
        agunan,
        totalAngsuran,
        pokokBulan,
        bungaBulan,
        totalBulan,
        rows,
        "Estimasi read-only — belum jadi jadwal resmi. Angka memakai rumus flat yang sama dengan aktivasi.");
  }

  @Transactional(readOnly = true)
  public List<ActivationStubJournalItemResponse> listActivationJournals(Long loanId) {
    requireLoan(loanId);
    return stubJournalRepository.findByLoanContractIdOrderByIdAsc(loanId).stream()
        .map(
            j ->
                new ActivationStubJournalItemResponse(
                    j.getId(),
                    j.getJenis(),
                    j.getKeterangan(),
                    j.getNominal(),
                    j.getCoaDebetId(),
                    j.getCoaKreditId(),
                    j.getMetaJson(),
                    j.getCreatedAt()))
        .toList();
  }

  @Transactional
  public LoanContractResponse create(CreateLoanContractRequest request) {
    if (request == null || request.debtorId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nasabah (debtor_id) wajib dipilih.");
    }

    Debitur debitur = requireAktifDebitur(request.debtorId());
    Product product = resolveProduct(request.productId());

    LoanContract loan = new LoanContract();
    loan.setNoReferensiInternal(nextNoReferensi());
    loan.setDebtorId(debitur.getId());
    loan.setStatus(LoanContractStatus.DRAFT_INPUT);
    loan.setMetodeBunga("FLAT");
    applyFields(
        loan,
        product != null ? product.getId() : null,
        request.tujuanPenggunaan(),
        request.hargaKendaraan(),
        request.uangMuka(),
        request.plafon(),
        request.tenorBulan(),
        request.sukuBungaFlat(),
        request.tanggalPengajuan(),
        request.targetPencairan(),
        request.tanggalMulai(),
        request.keterangan());

    LoanContract saved = loanContractRepository.save(loan);
    replaceBiaya(saved, request.biaya());
    return toResponse(saved);
  }

  @Transactional
  public LoanContractResponse update(Long id, UpdateLoanContractRequest request) {
    LoanContract loan = requireLoan(id);
    requireEditableDraft(loan);

    if (request == null || request.debtorId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nasabah (debtor_id) wajib dipilih.");
    }

    Debitur debitur = requireAktifDebitur(request.debtorId());
    Product product = resolveProduct(request.productId());

    loan.setDebtorId(debitur.getId());
    applyFields(
        loan,
        product != null ? product.getId() : null,
        request.tujuanPenggunaan(),
        request.hargaKendaraan(),
        request.uangMuka(),
        request.plafon(),
        request.tenorBulan(),
        request.sukuBungaFlat(),
        request.tanggalPengajuan(),
        request.targetPencairan(),
        request.tanggalMulai(),
        request.keterangan());
    loan.touchUpdatedAt();

    LoanContract saved = loanContractRepository.save(loan);
    // null = jangan ubah biaya; list (termasuk kosong) = replace
    if (request.biaya() != null) {
      replaceBiaya(saved, request.biaya());
    }
    return toResponse(saved);
  }

  @Transactional
  public void delete(Long id) {
    LoanContract loan = requireLoan(id);
    requireEditableDraft(loan);
    biayaRepository.deleteByLoanContractId(loan.getId());
    loanContractRepository.delete(loan);
  }

  private void replaceBiaya(LoanContract loan, List<LoanBiayaStubDto> rows) {
    Set<Long> previouslyLinked =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId()).stream()
            .map(LoanContractBiaya::getMasterKreditJenisBiayaId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());
    biayaRepository.deleteByLoanContractId(loan.getId());
    if (rows == null || rows.isEmpty()) {
      return;
    }
    int i = 0;
    List<LoanContractBiaya> toSave = new ArrayList<>();
    for (LoanBiayaStubDto row : rows) {
      if (row == null) {
        continue;
      }
      if (row.jenisBiayaId() == null) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Jenis biaya Master Kredit wajib dipilih.");
      }
      MasterKreditJenisBiaya jenis = jenisBiayaService.requireJenis(row.jenisBiayaId());
      if (!jenis.isAktif() && !previouslyLinked.contains(jenis.getId())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, MasterKreditJenisBiayaService.MSG_NONAKTIF);
      }
      BigDecimal nominal = row.nominal() == null ? BigDecimal.ZERO : row.nominal();
      if (nominal.compareTo(BigDecimal.ZERO) < 0) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal biaya tidak boleh negatif.");
      }
      LoanContractBiaya b = new LoanContractBiaya();
      b.setLoanContract(loan);
      b.setMasterKreditJenisBiayaId(jenis.getId());
      b.setNama(jenis.getNama());
      b.setNominal(nominal);
      b.setUrutan(i++);
      toSave.add(b);
      jenisBiayaService.markJenisUsed(jenis.getId());
    }
    biayaRepository.saveAll(toSave);
  }

  private void applyFields(
      LoanContract loan,
      Long productId,
      String tujuanPenggunaan,
      BigDecimal hargaKendaraan,
      BigDecimal uangMuka,
      BigDecimal plafon,
      Integer tenorBulan,
      BigDecimal sukuBungaFlat,
      LocalDate tanggalPengajuan,
      LocalDate targetPencairan,
      LocalDate tanggalMulai,
      String keterangan) {
    if (tenorBulan != null && tenorBulan <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tenor harus lebih dari 0 bulan.");
    }
    loan.setProductId(productId);
    loan.setTujuanPenggunaan(blankToNull(tujuanPenggunaan));
    loan.setHargaKendaraan(hargaKendaraan);
    loan.setUangMuka(uangMuka);
    loan.setPlafon(plafon);
    loan.setTenorBulan(tenorBulan);
    loan.setSukuBungaFlat(sukuBungaFlat);
    loan.setTanggalPengajuan(tanggalPengajuan);
    loan.setTargetPencairan(targetPencairan);
    loan.setTanggalMulai(tanggalMulai);
    String ket = blankToNull(keterangan);
    if (ket != null && ket.length() > 500) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan maksimal 500 karakter.");
    }
    loan.setKeterangan(ket);
  }

  private LoanContract requireLoan(Long id) {
    return loanContractRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
  }

  private void requireEditableDraft(LoanContract loan) {
    if (!LoanContractStatus.DRAFT_INPUT.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Kredit hanya bisa diubah/dihapus saat status DRAFT_INPUT.");
    }
  }

  private Debitur requireAktifDebitur(Long debtorId) {
    Debitur d = debiturRepository.findById(debtorId)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Nasabah tidak ditemukan."));
    if (!d.isAktif()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Nasabah nonaktif tidak boleh dipilih untuk draft kredit baru.");
    }
    return d;
  }

  private Product resolveProduct(Long productId) {
    if (productId == null) {
      return null;
    }
    Product p = productRepository.findById(productId)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Produk tidak ditemukan."));
    if (!p.isAktif()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Produk nonaktif tidak boleh dipilih.");
    }
    return p;
  }

  /** Format: REF/YYYY/XXXXX — unik, tidak di-recycle. */
  private String nextNoReferensi() {
    Number next = (Number) entityManager
        .createNativeQuery(
            "UPDATE loan_ref_seq SET next_value = next_value + 1 WHERE id = 1 RETURNING next_value - 1")
        .getSingleResult();
    long value = next.longValue();
    if (value < 1 || value > 99999) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Sequence No. Referensi Internal habis / tidak valid.");
    }
    int year = systemDateService.current().getYear();
    return String.format("REF/%d/%05d", year, value);
  }

  private LoanContractListItemResponse toListItem(LoanContract loan) {
    Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    Product p = loan.getProductId() == null
        ? null
        : productRepository.findById(loan.getProductId()).orElse(null);
    return new LoanContractListItemResponse(
        loan.getId(),
        loan.getNoReferensiInternal(),
        loan.getDebtorId(),
        d != null ? d.getCif() : null,
        d != null ? d.getNamaLengkap() : null,
        loan.getProductId(),
        p != null ? p.getKode() : null,
        loan.getStatus(),
        loan.getPlafon(),
        loan.getTenorBulan(),
        loan.getNomorKontrak(),
        loan.getNomorRekeningKredit(),
        loan.getCreatedAt());
  }

  private LoanContractResponse toResponse(LoanContract loan) {
    Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    Product p = loan.getProductId() == null
        ? null
        : productRepository.findById(loan.getProductId()).orElse(null);
    List<LoanBiayaStubDto> biaya =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId()).stream()
            .map(
                b ->
                    new LoanBiayaStubDto(
                        b.getMasterKreditJenisBiayaId(), b.getNama(), b.getNominal()))
            .toList();
    List<LoanAgunanRingkasDto> agunan = agunanService.listRingkasByLoan(loan.getId());
    BigDecimal ltv = agunanService.computeLtvPercent(loan.getId(), loan.getPlafon());
    Boolean ltvOver90 =
        ltv == null ? null : ltv.compareTo(LTV_WARN_THRESHOLD) > 0;
    return new LoanContractResponse(
        loan.getId(),
        loan.getNoReferensiInternal(),
        loan.getDebtorId(),
        d != null ? d.getCif() : null,
        d != null ? d.getNik() : null,
        d != null ? d.getNamaLengkap() : null,
        loan.getProductId(),
        p != null ? p.getKode() : null,
        p != null ? p.getNama() : null,
        loan.getStatus(),
        loan.getMetodeBunga(),
        loan.getTujuanPenggunaan(),
        loan.getHargaKendaraan(),
        loan.getUangMuka(),
        loan.getPlafon(),
        loan.getTenorBulan(),
        loan.getSukuBungaFlat(),
        loan.getTanggalPengajuan(),
        loan.getTargetPencairan(),
        loan.getTanggalMulai(),
        loan.getKeterangan(),
        loan.getLastOtorKeterangan(),
        loan.getNomorKontrak(),
        loan.getNomorRekeningKredit(),
        loan.getKolSaatIni(),
        loan.getKolCif(),
        loan.getSaldoPpkaTercatat(),
        biaya,
        agunan,
        ltv,
        ltvOver90,
        loan.getCreatedAt(),
        loan.getUpdatedAt());
  }

  private static String blankToNull(String s) {
    if (s == null) {
      return null;
    }
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
