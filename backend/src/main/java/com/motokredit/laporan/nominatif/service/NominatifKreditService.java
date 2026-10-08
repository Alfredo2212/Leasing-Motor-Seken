package com.motokredit.laporan.nominatif.service;

import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.service.AgunanService;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.nominatif.repo.NominatifKreditRepository;
import com.motokredit.laporan.nominatif.web.dto.NominatifAgunanDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifAngsuranRiwayatDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifDetailResponse;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalBerjalanBarisDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalBerjalanDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalBerjalanPosisiDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalRingkasDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifListResponse;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.domain.Product;
import com.motokredit.master.repo.ProductRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NominatifKreditService {

  private static final List<String> DEFAULT_STATUSES =
      List.of(
          LoanContractStatus.ACTIVE,
          LoanContractStatus.PAID_OFF,
          LoanContractStatus.MENUNGGU_OTORISASI_DROPPING,
          LoanContractStatus.DITOLAK);

  private static final Set<String> ALLOWED_STATUSES = new HashSet<>(DEFAULT_STATUSES);

  private static final DateTimeFormatter JT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  private final NominatifKreditRepository nominatifKreditRepository;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository contractBalanceRepository;
  private final InstallmentScheduleRepository installmentScheduleRepository;
  private final AutoDebetAllocationRepository autoDebetAllocationRepository;
  private final DebiturRepository debiturRepository;
  private final ProductRepository productRepository;
  private final AgunanRepository agunanRepository;
  private final AgunanService agunanService;
  private final SystemDateService systemDateService;

  public NominatifKreditService(
      NominatifKreditRepository nominatifKreditRepository,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository contractBalanceRepository,
      InstallmentScheduleRepository installmentScheduleRepository,
      AutoDebetAllocationRepository autoDebetAllocationRepository,
      DebiturRepository debiturRepository,
      ProductRepository productRepository,
      AgunanRepository agunanRepository,
      AgunanService agunanService,
      SystemDateService systemDateService) {
    this.nominatifKreditRepository = nominatifKreditRepository;
    this.loanContractRepository = loanContractRepository;
    this.contractBalanceRepository = contractBalanceRepository;
    this.installmentScheduleRepository = installmentScheduleRepository;
    this.autoDebetAllocationRepository = autoDebetAllocationRepository;
    this.debiturRepository = debiturRepository;
    this.productRepository = productRepository;
    this.agunanRepository = agunanRepository;
    this.agunanService = agunanService;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public NominatifListResponse list(
      String q,
      List<String> statuses,
      Long productId,
      List<Short> kols,
      List<Short> kolCifs,
      LocalDate tglFrom,
      LocalDate tglTo,
      boolean outstandingOnly) {
    if (tglFrom != null && tglTo != null && tglFrom.isAfter(tglTo)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal mulai 'dari' tidak boleh setelah 'sampai'.");
    }
    if (kols != null) {
      for (Short kol : kols) {
        if (kol != null && (kol < 1 || kol > 5)) {
          throw new ApiException(HttpStatus.BAD_REQUEST, "KOL harus antara 1–5.");
        }
      }
    }
    if (kolCifs != null) {
      for (Short kolCif : kolCifs) {
        if (kolCif != null && (kolCif < 1 || kolCif > 5)) {
          throw new ApiException(HttpStatus.BAD_REQUEST, "KOL CIF harus antara 1–5.");
        }
      }
    }

    Collection<String> statusFilter = resolveStatuses(statuses);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<Short> kolFilter =
        kols == null
            ? List.of()
            : kols.stream().filter(k -> k != null).distinct().toList();
    boolean kolBlank = kolFilter.isEmpty();
    // Hibernate IN (:kols) butuh minimal 1 elemen meski kolBlank=true
    Collection<Short> kolParam = kolBlank ? List.of((short) -1) : kolFilter;

    List<Short> kolCifFilter =
        kolCifs == null
            ? List.of()
            : kolCifs.stream().filter(k -> k != null).distinct().toList();
    boolean kolCifBlank = kolCifFilter.isEmpty();
    Collection<Short> kolCifParam = kolCifBlank ? List.of((short) -1) : kolCifFilter;

    var asOf = systemDateService.current();
    var items =
        nominatifKreditRepository.findNominatifList(
            statusFilter,
            InstallmentStatus.PAID,
            asOf,
            qBlank,
            like,
            productId,
            kolBlank,
            kolParam,
            kolCifBlank,
            kolCifParam,
            tglFrom,
            tglTo,
            outstandingOnly);
    return new NominatifListResponse(asOf, items);
  }

  @Transactional(readOnly = true)
  public NominatifDetailResponse detail(Long loanContractId) {
    LoanContract loan =
        loanContractRepository
            .findById(loanContractId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    if (LoanContractStatus.DRAFT_INPUT.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Kredit draft tidak termasuk dalam laporan nominatif.");
    }

    Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    Product p =
        loan.getProductId() == null
            ? null
            : productRepository.findById(loan.getProductId()).orElse(null);
    ContractBalance bal = contractBalanceRepository.findById(loan.getId()).orElse(null);

    List<InstallmentSchedule> schedules =
        installmentScheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());

    LocalDate asOf = systemDateService.current();
    BigDecimal sisaPokokEff = BigDecimal.ZERO;
    BigDecimal sisaPokok = BigDecimal.ZERO;
    BigDecimal sisaBunga = BigDecimal.ZERO;
    BigDecimal denda = BigDecimal.ZERO;
    int maxHari = 0;
    int lunas = 0;
    int before = 0;
    int due = 0;
    int overdue = 0;
    int partial = 0;
    BigDecimal totalKewajiban = BigDecimal.ZERO;

    for (InstallmentSchedule s : schedules) {
      totalKewajiban = totalKewajiban.add(nz(s.getTotal()));
      String st = s.getStatus();
      if (InstallmentStatus.PAID.equals(st)) {
        lunas++;
      } else {
        sisaPokok = sisaPokok.add(nz(s.getSisaPokok()));
        sisaBunga = sisaBunga.add(nz(s.getSisaBunga()));
        denda = denda.add(nz(s.getDenda()));
        // Sisa Pokok Ef.: unpaid + JTO > asOf (hari ini tidak dihitung)
        if (s.getTglJatuhTempo() != null && s.getTglJatuhTempo().isAfter(asOf)) {
          sisaPokokEff = sisaPokokEff.add(nz(s.getSisaPokok()));
        }
        if (InstallmentStatus.BEFOREDUE.equals(st)) {
          before++;
        } else if (InstallmentStatus.DUE.equals(st)) {
          due++;
        } else if (InstallmentStatus.OVERDUE.equals(st)) {
          overdue++;
        } else if (InstallmentStatus.PARTIAL.equals(st)) {
          partial++;
        }
      }
      if (s.getHariTunggak() > maxHari) {
        maxHari = s.getHariTunggak();
      }
    }

    InstallmentSchedule first = schedules.isEmpty() ? null : schedules.get(0);
    NominatifJadwalRingkasDto jadwalRingkas =
        new NominatifJadwalRingkasDto(
            schedules.size(),
            lunas,
            before,
            due,
            overdue,
            partial,
            first == null ? BigDecimal.ZERO : nz(first.getPokok()),
            first == null ? BigDecimal.ZERO : nz(first.getBunga()),
            first == null ? BigDecimal.ZERO : nz(first.getTotal()),
            totalKewajiban);

    NominatifJadwalBerjalanDto jadwalBerjalan = buildJadwalBerjalan(loan.getId(), schedules);

    List<NominatifAgunanDto> agunan =
        agunanRepository.findByLoanContractIdOrderByCreatedAtDesc(loan.getId()).stream()
            .filter(a -> AgunanStatus.COMPLETE.equals(a.getStatus()))
            .map(this::toAgunanDto)
            .toList();

    BigDecimal ltv = agunanService.computeLtvPercent(loan.getId(), loan.getPlafon());

    return new NominatifDetailResponse(
        asOf,
        loan.getId(),
        loan.getNoReferensiInternal(),
        loan.getNomorKontrak(),
        loan.getNomorRekeningKredit(),
        loan.getStatus(),
        d == null ? null : d.getCif(),
        d == null ? null : d.getNik(),
        d == null ? null : d.getNamaLengkap(),
        loan.getProductId(),
        p == null ? null : p.getKode(),
        p == null ? null : p.getNama(),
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
        loan.getKolSaatIni(),
        loan.getKolCif(),
        maxHari,
        sisaPokokEff,
        bal == null ? BigDecimal.ZERO : nz(bal.getSaldoTitipan()),
        sisaPokok,
        sisaBunga,
        denda,
        nz(loan.getSaldoPpkaTercatat()),
        ltv,
        jadwalRingkas,
        jadwalBerjalan,
        agunan);
  }

  /**
   * Full living schedule + nested allocations. Posisi = angsuran unpaid terkecil (arrears /
   * next unpaid). Kontrak lunas penuh → posisi null, riwayat boleh kosong.
   */
  private NominatifJadwalBerjalanDto buildJadwalBerjalan(
      Long loanContractId, List<InstallmentSchedule> schedules) {
    List<AutoDebetAllocation> allocs =
        autoDebetAllocationRepository.findByLoanContractIdOrderByBusinessDateAscIdAsc(
            loanContractId);

    Map<Long, List<NominatifAngsuranRiwayatDto>> byScheduleId = new HashMap<>();
    for (AutoDebetAllocation a : allocs) {
      byScheduleId
          .computeIfAbsent(a.getInstallmentScheduleId(), k -> new ArrayList<>())
          .add(toRiwayatDto(a));
    }

    InstallmentSchedule aktifRow = resolvePosisiAktif(schedules);
    Long aktifId = aktifRow == null ? null : aktifRow.getId();
    NominatifJadwalBerjalanPosisiDto posisi =
        aktifRow == null ? null : toPosisiDto(aktifRow);

    List<NominatifJadwalBerjalanBarisDto> baris = new ArrayList<>(schedules.size());
    for (InstallmentSchedule s : schedules) {
      List<NominatifAngsuranRiwayatDto> riwayat =
          byScheduleId.getOrDefault(s.getId(), List.of());
      boolean aktif = aktifId != null && aktifId.equals(s.getId());
      baris.add(
          new NominatifJadwalBerjalanBarisDto(
              s.getId(),
              s.getNoAngsuran(),
              s.getTglJatuhTempo(),
              nz(s.getPokok()),
              nz(s.getBunga()),
              nz(s.getTotal()),
              nz(s.getSisaPokok()),
              nz(s.getSisaBunga()),
              nz(s.getDenda()),
              s.getHariTunggak(),
              s.getHariTunggakLibur(),
              s.getStatus(),
              aktif,
              riwayat));
    }

    return new NominatifJadwalBerjalanDto(posisi, baris);
  }

  /** First non-PAID by noAngsuran (= next unpaid / active arrears). */
  private static InstallmentSchedule resolvePosisiAktif(List<InstallmentSchedule> schedules) {
    for (InstallmentSchedule s : schedules) {
      if (!InstallmentStatus.PAID.equals(s.getStatus())) {
        return s;
      }
    }
    return null;
  }

  private static NominatifJadwalBerjalanPosisiDto toPosisiDto(InstallmentSchedule s) {
    String status = s.getStatus();
    String ringkas =
        "Angsuran ke-"
            + s.getNoAngsuran()
            + " · "
            + labelStatusAngsuran(status)
            + " · JT "
            + (s.getTglJatuhTempo() == null ? "—" : JT_FMT.format(s.getTglJatuhTempo()));
    return new NominatifJadwalBerjalanPosisiDto(
        s.getNoAngsuran(), status, s.getTglJatuhTempo(), ringkas);
  }

  private static NominatifAngsuranRiwayatDto toRiwayatDto(AutoDebetAllocation a) {
    return new NominatifAngsuranRiwayatDto(
        a.getId(),
        a.getSumber(),
        a.getBusinessDate(),
        nz(a.getPotongPokok()),
        nz(a.getPotongBunga()),
        nz(a.getPotongDenda()),
        nz(a.getTotalPotong()),
        nz(a.getSaldoTitipanSebelum()),
        nz(a.getSaldoTitipanSesudah()),
        a.getStatusBarisSebelum(),
        a.getStatusBarisSesudah(),
        a.getUrutanPemotongan(),
        a.getEodRunId(),
        a.getKeterangan());
  }

  private static String labelStatusAngsuran(String status) {
    if (status == null) {
      return "—";
    }
    return switch (status) {
      case InstallmentStatus.BEFOREDUE -> "Belum Jatuh Tempo";
      case InstallmentStatus.DUE -> "Jatuh Tempo";
      case InstallmentStatus.OVERDUE -> "Tunggak";
      case InstallmentStatus.PARTIAL -> "Sebagian";
      case InstallmentStatus.PAID -> "Lunas";
      default -> status;
    };
  }

  private Collection<String> resolveStatuses(List<String> statuses) {
    if (statuses == null || statuses.isEmpty()) {
      return DEFAULT_STATUSES;
    }
    List<String> cleaned = new ArrayList<>();
    for (String raw : statuses) {
      if (raw == null || raw.isBlank()) {
        continue;
      }
      String s = raw.trim().toUpperCase(Locale.ROOT);
      if (LoanContractStatus.DRAFT_INPUT.equals(s)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Status draft tidak boleh dipilih di laporan nominatif.");
      }
      if (!ALLOWED_STATUSES.contains(s)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Status tidak dikenali: " + s);
      }
      if (!cleaned.contains(s)) {
        cleaned.add(s);
      }
    }
    if (cleaned.isEmpty()) {
      return DEFAULT_STATUSES;
    }
    return cleaned;
  }

  private NominatifAgunanDto toAgunanDto(Agunan a) {
    return new NominatifAgunanDto(
        a.getId(),
        a.getJenisKendaraan(),
        a.getMerk(),
        a.getTipe(),
        a.getTahunPembuatan(),
        a.getNomorPolisi(),
        a.getNomorMesin(),
        a.getNomorRangka(),
        a.getNilaiTaksasi());
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
