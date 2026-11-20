package com.motokredit.laporan.nominatif.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.domain.AgunanEodSnapshot;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.domain.ContractEodSnapshot;
import com.motokredit.eod.domain.InstallmentEodSnapshot;
import com.motokredit.eod.repo.AgunanEodSnapshotRepository;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.repo.ContractEodSnapshotRepository;
import com.motokredit.eod.repo.InstallmentEodSnapshotRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.common.LaporanCabangSlice;
import com.motokredit.laporan.nominatif.repo.NominatifKreditRepository;
import com.motokredit.laporan.nominatif.repo.NominatifSnapshotRow;
import com.motokredit.laporan.nominatif.web.dto.NominatifAgunanDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifAngsuranRiwayatDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifDetailResponse;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalBerjalanBarisDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalBerjalanDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalBerjalanPosisiDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifJadwalRingkasDto;
import com.motokredit.laporan.nominatif.web.dto.NominatifListItemResponse;
import com.motokredit.laporan.nominatif.web.dto.NominatifListResponse;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.domain.Product;
import com.motokredit.master.repo.ProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NominatifKreditService {

  private static final List<String> DEFAULT_STATUSES = List.of(LoanContractStatus.ACTIVE);

  private static final Set<String> ALLOWED_STATUSES =
      Set.of(
          LoanContractStatus.ACTIVE,
          LoanContractStatus.PAID_OFF,
          LoanContractStatus.MENUNGGU_OTORISASI_DROPPING,
          LoanContractStatus.DITOLAK);

  private static final Set<String> RIWAYAT_SUMBER =
      Set.of(
          AutoDebetAllocation.SUMBER_AUTO_DEBET,
          AutoDebetAllocation.SUMBER_MANUAL_DEBET,
          AutoDebetAllocation.SUMBER_PELUNASAN_DIPERCEPAT);

  private static final DateTimeFormatter JT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  private final NominatifKreditRepository nominatifKreditRepository;
  private final LoanContractRepository loanContractRepository;
  private final InstallmentEodSnapshotRepository installmentEodSnapshotRepository;
  private final ContractEodSnapshotRepository contractEodSnapshotRepository;
  private final AgunanEodSnapshotRepository agunanEodSnapshotRepository;
  private final AutoDebetAllocationRepository autoDebetAllocationRepository;
  private final DebiturRepository debiturRepository;
  private final ProductRepository productRepository;
  private final SystemDateService systemDateService;

  public NominatifKreditService(
      NominatifKreditRepository nominatifKreditRepository,
      LoanContractRepository loanContractRepository,
      InstallmentEodSnapshotRepository installmentEodSnapshotRepository,
      ContractEodSnapshotRepository contractEodSnapshotRepository,
      AgunanEodSnapshotRepository agunanEodSnapshotRepository,
      AutoDebetAllocationRepository autoDebetAllocationRepository,
      DebiturRepository debiturRepository,
      ProductRepository productRepository,
      SystemDateService systemDateService) {
    this.nominatifKreditRepository = nominatifKreditRepository;
    this.loanContractRepository = loanContractRepository;
    this.installmentEodSnapshotRepository = installmentEodSnapshotRepository;
    this.contractEodSnapshotRepository = contractEodSnapshotRepository;
    this.agunanEodSnapshotRepository = agunanEodSnapshotRepository;
    this.autoDebetAllocationRepository = autoDebetAllocationRepository;
    this.debiturRepository = debiturRepository;
    this.productRepository = productRepository;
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
      boolean outstandingOnly,
      LocalDate posisi,
      String cabangFilter,
      List<String> mlScope) {
    if (mlScope == null || mlScope.isEmpty()) {
      PosisiWindow windowEarly = resolvePosisi(posisi);
      return new NominatifListResponse(
          windowEarly.tanggalSistem(), List.of(), windowEarly.posisi(), windowEarly.tanggalTutupBuku());
    }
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
    PosisiWindow window = resolvePosisi(posisi);
    if (!statusFilter.contains(LoanContractStatus.ACTIVE)) {
      return new NominatifListResponse(
          window.tanggalSistem(), List.of(), window.posisi(), window.tanggalTutupBuku());
    }

    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<Short> kolFilter =
        kols == null ? List.of() : kols.stream().filter(k -> k != null).distinct().toList();
    boolean kolBlank = kolFilter.isEmpty();
    Collection<Short> kolParam = kolBlank ? List.of((short) -1) : kolFilter;

    List<Short> kolCifFilter =
        kolCifs == null ? List.of() : kolCifs.stream().filter(k -> k != null).distinct().toList();
    boolean kolCifBlank = kolCifFilter.isEmpty();
    Collection<Short> kolCifParam = kolCifBlank ? List.of((short) -1) : kolCifFilter;

    List<String> cabangs = LaporanCabangSlice.concreteBranches(cabangFilter, mlScope);
    boolean cabangBlank = cabangs.isEmpty();
    Collection<String> cabangParam = cabangBlank ? List.of("") : cabangs;

    List<NominatifSnapshotRow> rows =
        nominatifKreditRepository.findNominatifSnapshotRows(
            window.tanggalTutupBuku(),
            qBlank,
            like,
            productId,
            kolBlank,
            kolParam,
            kolCifBlank,
            kolCifParam,
            tglFrom,
            tglTo,
            cabangBlank,
            cabangParam);

    Map<Long, List<InstallmentEodSnapshot>> byLoan = loadInstallments(window.tanggalTutupBuku(), rows);
    List<NominatifListItemResponse> items = new ArrayList<>();
    for (NominatifSnapshotRow row : rows) {
      SnapshotTotals totals =
          totals(byLoan.getOrDefault(row.loanContractId(), List.of()), window.posisi());
      if (outstandingOnly && totals.sisaPokok.signum() <= 0) {
        continue;
      }
      items.add(toItem(row, totals));
    }
    return new NominatifListResponse(
        window.tanggalSistem(), items, window.posisi(), window.tanggalTutupBuku());
  }

  @Transactional(readOnly = true)
  public NominatifDetailResponse detail(Long loanContractId, LocalDate posisi) {
    PosisiWindow window = resolvePosisi(posisi);
    LoanContract loan =
        loanContractRepository
            .findById(loanContractId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    ContractEodSnapshot snap =
        contractEodSnapshotRepository
            .findByLoanContractIdAndBusinessDate(loan.getId(), window.tanggalTutupBuku())
            .orElseThrow(
                () -> new ApiException(HttpStatus.BAD_REQUEST, "Rekening tidak ada pada posisi ini."));

    Debitur d =
        loan.getDebtorId() == null
            ? null
            : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    Product p =
        loan.getProductId() == null
            ? null
            : productRepository.findById(loan.getProductId()).orElse(null);

    List<InstallmentEodSnapshot> schedules =
        ordered(
            installmentEodSnapshotRepository.findByLoanContractIdAndBusinessDateOrderByNoAngsuranAsc(
                loan.getId(), window.tanggalTutupBuku()));
    SnapshotTotals totals = totals(schedules, window.posisi());

    InstallmentEodSnapshot first = schedules.isEmpty() ? null : schedules.get(0);
    NominatifJadwalRingkasDto jadwalRingkas =
        new NominatifJadwalRingkasDto(
            schedules.size(),
            totals.lunas,
            totals.before,
            totals.due,
            totals.overdue,
            totals.partial,
            first == null ? BigDecimal.ZERO : nz(first.getPokok()),
            first == null ? BigDecimal.ZERO : nz(first.getBunga()),
            first == null ? BigDecimal.ZERO : nz(first.getTotal()),
            totals.totalKewajiban);

    NominatifJadwalBerjalanDto jadwalBerjalan =
        buildJadwalBerjalan(loan.getId(), schedules, window.tanggalTutupBuku());

    List<NominatifAgunanDto> agunan;
    BigDecimal ltv;
    if (!snap.isAgunanDisalin()) {
      agunan = List.of();
      ltv = null;
    } else {
      List<AgunanEodSnapshot> copied =
          agunanEodSnapshotRepository.findByLoanContractIdAndBusinessDateOrderByAgunanIdAsc(
              loan.getId(), window.tanggalTutupBuku());
      agunan = copied.stream().map(NominatifKreditService::toAgunanDto).toList();
      ltv = ltvPercent(loan.getPlafon(), copied);
    }

    return new NominatifDetailResponse(
        window.tanggalSistem(),
        loan.getId(),
        loan.getNoReferensiInternal(),
        loan.getNomorKontrak(),
        loan.getNomorRekeningKredit(),
        LoanContractStatus.ACTIVE,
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
        snap.getKolSaatItu(),
        snap.getKolCifSaatItu(),
        totals.maxHari,
        totals.sisaPokokEff,
        snap.getSaldoTitipan(),
        totals.sisaPokok,
        totals.sisaBunga,
        totals.denda,
        snap.getSaldoPpka(),
        ltv,
        jadwalRingkas,
        jadwalBerjalan,
        agunan,
        window.posisi(),
        window.tanggalTutupBuku(),
        snap.isAgunanDisalin());
  }

  private PosisiWindow resolvePosisi(LocalDate requested) {
    LocalDate system = systemDateService.current();
    LocalDate posisi = requested == null ? system : requested;
    if (posisi.isAfter(system)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tanggal posisi tidak boleh setelah tanggal sistem.");
    }
    LocalDate tutupBuku = posisi.minusDays(1);
    if (!contractEodSnapshotRepository.existsByBusinessDate(tutupBuku)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Posisi tanggal ini belum tersedia. Tutup buku sehari sebelumnya belum ada.");
    }
    return new PosisiWindow(system, posisi, tutupBuku);
  }

  private Map<Long, List<InstallmentEodSnapshot>> loadInstallments(
      LocalDate tutupBuku, List<NominatifSnapshotRow> rows) {
    List<Long> ids = new ArrayList<>();
    for (NominatifSnapshotRow row : rows) {
      if (row.loanContractId() != null) {
        ids.add(row.loanContractId());
      }
    }
    Map<Long, List<InstallmentEodSnapshot>> byLoan = new HashMap<>();
    if (ids.isEmpty()) {
      return byLoan;
    }
    for (InstallmentEodSnapshot snap :
        installmentEodSnapshotRepository.findByBusinessDateAndLoanContractIdIn(tutupBuku, ids)) {
      byLoan.computeIfAbsent(snap.getLoanContractId(), k -> new ArrayList<>()).add(snap);
    }
    return byLoan;
  }

  /**
   * Jadwal dari snapshot angsuran. Riwayat hanya AUTO_DEBET, MANUAL_DEBET, dan
   * PELUNASAN_DIPERCEPAT dengan business_date pada atau sebelum tanggal tutup buku.
   */
  private NominatifJadwalBerjalanDto buildJadwalBerjalan(
      Long loanContractId, List<InstallmentEodSnapshot> schedules, LocalDate tutupBuku) {
    List<AutoDebetAllocation> allocs =
        autoDebetAllocationRepository.findByLoanContractIdOrderByBusinessDateAscIdAsc(
            loanContractId);

    Map<Long, List<NominatifAngsuranRiwayatDto>> byScheduleId = new HashMap<>();
    for (AutoDebetAllocation a : allocs) {
      if (!riwayatTermasuk(a, tutupBuku)) {
        continue;
      }
      byScheduleId
          .computeIfAbsent(a.getInstallmentScheduleId(), k -> new ArrayList<>())
          .add(toRiwayatDto(a));
    }

    InstallmentEodSnapshot aktifRow = resolvePosisiAktif(schedules);
    Long aktifId = aktifRow == null ? null : aktifRow.getInstallmentScheduleId();
    NominatifJadwalBerjalanPosisiDto posisi = aktifRow == null ? null : toPosisiDto(aktifRow);

    List<NominatifJadwalBerjalanBarisDto> baris = new ArrayList<>(schedules.size());
    for (InstallmentEodSnapshot s : schedules) {
      List<NominatifAngsuranRiwayatDto> riwayat =
          byScheduleId.getOrDefault(s.getInstallmentScheduleId(), List.of());
      boolean aktif = aktifId != null && aktifId.equals(s.getInstallmentScheduleId());
      baris.add(
          new NominatifJadwalBerjalanBarisDto(
              s.getInstallmentScheduleId(),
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

  private static boolean riwayatTermasuk(AutoDebetAllocation a, LocalDate tutupBuku) {
    if (a.getBusinessDate() == null || a.getBusinessDate().isAfter(tutupBuku)) {
      return false;
    }
    return RIWAYAT_SUMBER.contains(a.getSumber());
  }

  /** First non-PAID by noAngsuran (= next unpaid / active arrears). */
  private static InstallmentEodSnapshot resolvePosisiAktif(List<InstallmentEodSnapshot> schedules) {
    for (InstallmentEodSnapshot s : schedules) {
      if (!InstallmentStatus.PAID.equals(s.getStatus())) {
        return s;
      }
    }
    return null;
  }

  private static NominatifJadwalBerjalanPosisiDto toPosisiDto(InstallmentEodSnapshot s) {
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

  private static NominatifListItemResponse toItem(NominatifSnapshotRow row, SnapshotTotals totals) {
    return new NominatifListItemResponse(
        row.loanContractId(),
        row.nomorRekeningKredit(),
        row.nomorKontrak(),
        row.noReferensiInternal(),
        row.debtorCif(),
        row.debtorNama(),
        row.productId(),
        row.productKode(),
        row.productNama(),
        LoanContractStatus.ACTIVE,
        row.plafon(),
        totals.sisaPokokEff,
        totals.sisaPokok,
        totals.sisaBunga,
        totals.denda,
        row.saldoTitipan(),
        row.kolSaatItu(),
        row.kolCifSaatItu(),
        totals.maxHari,
        row.tenorBulan(),
        row.tanggalMulai(),
        row.kodeCabang());
  }

  private static SnapshotTotals totals(List<InstallmentEodSnapshot> rows, LocalDate posisi) {
    SnapshotTotals t = new SnapshotTotals();
    for (InstallmentEodSnapshot s : rows) {
      t.totalKewajiban = t.totalKewajiban.add(nz(s.getTotal()));
      String st = s.getStatus();
      if (InstallmentStatus.PAID.equals(st)) {
        t.lunas++;
      } else {
        t.sisaPokok = t.sisaPokok.add(nz(s.getSisaPokok()));
        t.sisaBunga = t.sisaBunga.add(nz(s.getSisaBunga()));
        t.denda = t.denda.add(nz(s.getDenda()));
        if (s.getTglJatuhTempo() != null && s.getTglJatuhTempo().isAfter(posisi)) {
          t.sisaPokokEff = t.sisaPokokEff.add(nz(s.getSisaPokok()));
        }
        if (InstallmentStatus.BEFOREDUE.equals(st)) {
          t.before++;
        } else if (InstallmentStatus.DUE.equals(st)) {
          t.due++;
        } else if (InstallmentStatus.OVERDUE.equals(st)) {
          t.overdue++;
        } else if (InstallmentStatus.PARTIAL.equals(st)) {
          t.partial++;
        }
      }
      if (s.getHariTunggak() > t.maxHari) {
        t.maxHari = s.getHariTunggak();
      }
    }
    return t;
  }

  /**
   * Sama dengan {@code AgunanService.computeLtvPercent}: plafon × 100 / Σ nilai taksasi, skala 2,
   * HALF_UP. Σ hanya dari snapshot. Null bila plafon atau jumlah taksasi kosong atau ≤ 0.
   */
  private static BigDecimal ltvPercent(BigDecimal plafon, List<AgunanEodSnapshot> rows) {
    if (plafon == null || plafon.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }
    BigDecimal sum = null;
    for (AgunanEodSnapshot row : rows) {
      if (row.getNilaiTaksasi() == null) {
        continue;
      }
      sum = sum == null ? row.getNilaiTaksasi() : sum.add(row.getNilaiTaksasi());
    }
    if (sum == null || sum.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }
    return plafon.multiply(BigDecimal.valueOf(100)).divide(sum, 2, RoundingMode.HALF_UP);
  }

  private static NominatifAgunanDto toAgunanDto(AgunanEodSnapshot a) {
    return new NominatifAgunanDto(
        a.getAgunanId(),
        a.getJenisKendaraan(),
        a.getMerk(),
        a.getTipe(),
        a.getTahunPembuatan(),
        a.getNomorPolisi(),
        a.getNomorMesin(),
        a.getNomorRangka(),
        a.getNilaiTaksasi());
  }

  private static List<InstallmentEodSnapshot> ordered(List<InstallmentEodSnapshot> rows) {
    List<InstallmentEodSnapshot> copy = new ArrayList<>(rows);
    copy.sort(
        Comparator.comparingInt(InstallmentEodSnapshot::getNoAngsuran)
            .thenComparing(
                InstallmentEodSnapshot::getInstallmentScheduleId,
                Comparator.nullsLast(Long::compareTo)));
    return copy;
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

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private record PosisiWindow(LocalDate tanggalSistem, LocalDate posisi, LocalDate tanggalTutupBuku) {}

  private static final class SnapshotTotals {
    private BigDecimal sisaPokokEff = BigDecimal.ZERO;
    private BigDecimal sisaPokok = BigDecimal.ZERO;
    private BigDecimal sisaBunga = BigDecimal.ZERO;
    private BigDecimal denda = BigDecimal.ZERO;
    private int maxHari;
    private int lunas;
    private int before;
    private int due;
    private int overdue;
    private int partial;
    private BigDecimal totalKewajiban = BigDecimal.ZERO;
  }
}
