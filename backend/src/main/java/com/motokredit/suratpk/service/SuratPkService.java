package com.motokredit.suratpk.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.service.OperasionalListCabangSupport;
import com.motokredit.addon.AddonModuleCheck;
import com.motokredit.addon.AddonModules;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.service.AgunanService;
import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Wilayah;
import com.motokredit.debitur.repo.WilayahRepository;
import com.motokredit.debitur.service.DebiturService;
import com.motokredit.debitur.web.dto.DebiturListItemResponse;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.service.LoanContractService;
import com.motokredit.loan.web.dto.LoanAgunanRingkasDto;
import com.motokredit.loan.web.dto.LoanContractListItemResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.suratpk.model.SuratPkAturanRumus;
import com.motokredit.suratpk.model.SuratPkBagian;
import com.motokredit.suratpk.model.SuratPkData;
import com.motokredit.suratpk.model.SuratPkData.WilayahKtp;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Bagian;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Detail;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Field;
import com.motokredit.suratpk.web.dto.SuratPkDtos.KreditItem;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Surat PK: mencari kredit dalam cakupan cabang user dan menyusun isiannya. Hanya membaca. */
@Service
public class SuratPkService {

  static final Set<String> STATUS_BOLEH =
      Set.of(
          LoanContractStatus.DRAFT_INPUT,
          LoanContractStatus.MENUNGGU_OTORISASI_DROPPING,
          LoanContractStatus.ACTIVE);
  private static final String NASABAH_COMPLETE = "COMPLETE";
  private static final Pattern KARAKTER_TERLARANG = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
  private static final int MAKS_BAGIAN_NAMA_FILE = 80;

  private final AddonModuleCheck addonModuleCheck;
  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LoanContractService loanContractService;
  private final LoanContractRepository loanContractRepository;
  private final UserAccountRepository userAccountRepository;
  private final DebiturService debiturService;
  private final WilayahRepository wilayahRepository;
  private final AgunanService agunanService;
  private final SystemDateService systemDateService;
  private final SuratPkMapper mapper;
  private final SuratPkPaket paket;
  private final SuratPkExcelWriter excelWriter;

  public SuratPkService(
      AddonModuleCheck addonModuleCheck,
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LoanContractService loanContractService,
      LoanContractRepository loanContractRepository,
      UserAccountRepository userAccountRepository,
      DebiturService debiturService,
      WilayahRepository wilayahRepository,
      AgunanService agunanService,
      SystemDateService systemDateService,
      SuratPkMapper mapper,
      SuratPkPaket paket,
      SuratPkExcelWriter excelWriter) {
    this.addonModuleCheck = addonModuleCheck;
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.loanContractService = loanContractService;
    this.loanContractRepository = loanContractRepository;
    this.userAccountRepository = userAccountRepository;
    this.debiturService = debiturService;
    this.wilayahRepository = wilayahRepository;
    this.agunanService = agunanService;
    this.systemDateService = systemDateService;
    this.mapper = mapper;
    this.paket = paket;
    this.excelWriter = excelWriter;
  }

  /** Aturan filter cabang sama dengan daftar di menu Kredit. */
  @Transactional(readOnly = true)
  public List<KreditItem> cariKredit(UserAccount actor, String q, String cabang) {
    wajibAkses(actor);
    List<String> scope = laporanScopeService.resolveScope(actor);
    if (scope.isEmpty()) {
      return List.of();
    }
    String filter = filterCabang(actor, cabang, scope);
    String cari = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
    List<LoanContractListItemResponse> kandidat =
        loanContractService.list(filter, scope).stream()
            .filter(k -> k.status() != null && STATUS_BOLEH.contains(k.status()))
            .filter(k -> cocok(k, cari))
            .toList();
    if (kandidat.isEmpty()) {
      return List.of();
    }
    Set<Long> nasabahComplete =
        debiturService.list().stream()
            .filter(d -> NASABAH_COMPLETE.equals(d.status()))
            .map(DebiturListItemResponse::id)
            .collect(Collectors.toSet());
    return kandidat.stream()
        .filter(k -> nasabahComplete.contains(k.debtorId()))
        .map(
            k ->
                new KreditItem(
                    k.id(),
                    k.noReferensiInternal(),
                    k.nomorKontrak(),
                    k.debtorCif(),
                    k.debtorNama(),
                    k.productKode(),
                    k.status(),
                    k.listCabang()))
        .toList();
  }

  @Transactional(readOnly = true)
  public Detail detail(UserAccount actor, Long kreditId) {
    Muatan m = muat(actor, kreditId);
    List<Bagian> bagian =
        Arrays.stream(SuratPkBagian.values())
            .map(
                b ->
                    new Bagian(
                        b.name(),
                        b.label(),
                        SuratPkField.perBagian(b).stream().map(f -> field(f, m.hasil())).toList()))
            .toList();
    AgunanResponse agunan = m.data().agunan();
    return new Detail(
        m.kredit(),
        m.data().tanggalSistem(),
        m.jumlahAgunan(),
        agunan == null ? null : agunan.id(),
        bagian);
  }

  public record Unduhan(String namaFile, byte[] isi) {}

  /** Unduhan selalu berisi semua sheet template dan tetap boleh meski ada data kosong. */
  @Transactional(readOnly = true)
  public Unduhan unduh(UserAccount actor, Long kreditId) {
    Muatan m = muat(actor, kreditId);
    return new Unduhan(
        namaFile(m.kredit().namaNasabah(), m.kredit().noReferensi()),
        excelWriter.tulis(paket.template(), m.hasil().isian()));
  }

  static String namaFile(String nama, String noReferensi) {
    StringBuilder hasil = new StringBuilder("Surat-PK");
    for (String bagian : new String[] {nama, noReferensi}) {
      String aman = bagianNamaFile(bagian);
      if (!aman.isEmpty()) {
        hasil.append('-').append(aman);
      }
    }
    return hasil.append(".xlsx").toString();
  }

  private static String bagianNamaFile(String nilai) {
    if (nilai == null) {
      return "";
    }
    String aman = KARAKTER_TERLARANG.matcher(nilai.strip()).replaceAll("-").replaceAll("\\s+", " ");
    if (aman.length() > MAKS_BAGIAN_NAMA_FILE) {
      aman = aman.substring(0, MAKS_BAGIAN_NAMA_FILE);
    }
    return aman.replaceAll("^[\\s.]+|[\\s.]+$", "");
  }

  private record Muatan(
      KreditItem kredit, SuratPkData data, int jumlahAgunan, SuratPkMapper.Hasil hasil) {}

  private Muatan muat(UserAccount actor, Long kreditId) {
    wajibAkses(actor);
    LoanContract loan =
        loanContractRepository
            .findById(kreditId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    String cabang = cabangKredit(loan);
    if (!OperasionalListCabangSupport.matchesCabangFilter(
        cabang, null, laporanScopeService.resolveScope(actor))) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Kredit berada di luar cakupan cabang Anda.");
    }
    if (loan.getStatus() == null || !STATUS_BOLEH.contains(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Surat PK hanya tersedia untuk kredit berstatus Draft, Menunggu otorisasi, atau Aktif.");
    }
    LoanContractResponse kredit = loanContractService.get(kreditId);
    DebiturResponse nasabah = debiturService.get(kredit.debtorId());
    if (!NASABAH_COMPLETE.equals(nasabah.status())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Data nasabah kredit ini masih Draft. Lengkapi data nasabah dulu.");
    }

    List<LoanAgunanRingkasDto> ringkas = kredit.agunan() == null ? List.of() : kredit.agunan();
    List<AgunanResponse> agunan =
        ringkas.stream()
            .map(r -> agunanService.get(r.id()))
            .filter(a -> AgunanStatus.COMPLETE.equals(a.status()))
            .toList();
    // Pemilihan untuk lebih dari satu agunan menyusul; sementara bagian kendaraan dibiarkan kosong.
    AgunanResponse dipakai = agunan.size() == 1 ? agunan.get(0) : null;

    SuratPkData data =
        new SuratPkData(
            kredit,
            nasabah,
            new WilayahKtp(
                namaWilayah(nasabah.ktpKelurahanId()),
                namaWilayah(nasabah.ktpKecamatanId()),
                namaWilayah(nasabah.ktpKabkotaId())),
            dipakai,
            systemDateService.current());
    KreditItem item =
        new KreditItem(
            kredit.id(),
            kredit.noReferensiInternal(),
            kredit.nomorKontrak(),
            nasabah.cif(),
            nasabah.namaLengkap(),
            kredit.productKode(),
            kredit.status(),
            cabang);
    return new Muatan(item, data, agunan.size(), mapper.hitung(data, paket.mappingDefault()));
  }

  private static Field field(SuratPkField f, SuratPkMapper.Hasil hasil) {
    SuratPkIsian isian = hasil.isian();
    boolean rumus = f.aturanRumus() == SuratPkAturanRumus.TIMPA_JIKA_DIISI && !isian.ada(f);
    // Satu-satunya rumus jenis ini adalah J18 = J16.
    String nilai = isian.bentukBaku(rumus ? SuratPkField.ALAMAT_KTP : f);
    return new Field(
        f.kode(),
        f.label(),
        f.sel(),
        f.tipe().name(),
        f.jenis().name(),
        nilai,
        hasil.sumber().get(f),
        rumus);
  }

  private void wajibAkses(UserAccount actor) {
    addonModuleCheck.requireModule(AddonModules.SURAT_PK);
    menuAccessService.requireMenu(actor, MenuCodes.PENGAJUAN_SURAT_PK);
  }

  private String filterCabang(UserAccount actor, String cabang, List<String> scope) {
    if (cabang == null || cabang.isBlank()) {
      String def = laporanScopeService.defaultFilterCabang(actor);
      return def != null ? def : scope.get(0);
    }
    String kode = cabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(kode)) {
      if (!laporanScopeService.hasKonsol000(actor)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Mode 000 tidak ada di scope Master Laporan.");
      }
      return kode;
    }
    if (!laporanScopeService.inScope(actor, kode)) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Cabang di luar scope Master Laporan.");
    }
    return kode;
  }

  private String cabangKredit(LoanContract loan) {
    UserAccount pembuat =
        loan.getCreatedByUserId() == null
            ? null
            : userAccountRepository.findById(loan.getCreatedByUserId()).orElse(null);
    return OperasionalListCabangSupport.resolveDimensiCabang(
        loan, OperasionalListCabangSupport.resolveCreatorHome(pembuat));
  }

  private String namaWilayah(Long id) {
    return id == null ? null : wilayahRepository.findById(id).map(Wilayah::getNama).orElse(null);
  }

  private static boolean cocok(LoanContractListItemResponse k, String cari) {
    return cari.isEmpty()
        || Stream.of(k.noReferensiInternal(), k.debtorCif(), k.debtorNama(), k.nomorKontrak())
            .anyMatch(v -> v != null && v.toLowerCase(Locale.ROOT).contains(cari));
  }
}
