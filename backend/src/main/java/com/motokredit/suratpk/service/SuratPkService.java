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
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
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
import com.motokredit.suratpk.model.SuratPkBagian;
import com.motokredit.suratpk.model.SuratPkData;
import com.motokredit.suratpk.model.SuratPkData.WilayahKtp;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import com.motokredit.suratpk.model.SuratPkSumber;
import com.motokredit.suratpk.model.SuratPkTersimpan;
import com.motokredit.suratpk.model.SuratPkTersimpan.Nilai;
import com.motokredit.suratpk.repo.SuratPkRepository;
import com.motokredit.suratpk.web.dto.SuratPkDtos.AgunanPilihan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Bagian;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Detail;
import com.motokredit.suratpk.web.dto.SuratPkDtos.HariTanggal;
import com.motokredit.suratpk.web.dto.SuratPkDtos.KreditItem;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Perubahan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.RiwayatUnduhan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Salinan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.SalinanNilai;
import com.motokredit.suratpk.web.dto.SuratPkDtos.SimpanRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Surat PK: mencari kredit dalam cakupan cabang user, menyusun isiannya, dan menyimpan overwrite.
 * Data nasabah, kredit, dan agunan hanya dibaca.
 */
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
  static final int BATAS_RIWAYAT = 20;
  private static final List<String> KODE_SALIN =
      Arrays.stream(SuratPkField.values())
          .filter(SuratPkField::bisaDisalin)
          .map(SuratPkField::kode)
          .toList();
  static final String MSG_BENTROK =
      "Surat PK ini sudah disimpan oleh pengguna lain. Muat ulang untuk melihat data terbaru.";
  static final String MSG_NASABAH_DIGANTI =
      "Nasabah pada kredit ini telah diganti. Isian DATA PENYEWA milik nasabah sebelumnya sudah dihapus.";
  static final String MSG_AGUNAN_PINDAH =
      "Agunan yang dipilih sebelumnya sudah tidak terikat pada kredit ini.";
  static final String MSG_TANPA_AGUNAN =
      "Data kendaraan yang diisi sebelum ada agunan tidak dipakai lagi. Isian itu tetap tersimpan"
          + " dan dipakai kembali bila kredit ini tidak memiliki agunan.";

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
  private final SuratPkRepository repository;
  private final SuratPkMappingService mappingService;
  private final MasterCabangRepository cabangRepository;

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
      SuratPkExcelWriter excelWriter,
      SuratPkRepository repository,
      SuratPkMappingService mappingService,
      MasterCabangRepository cabangRepository) {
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
    this.repository = repository;
    this.mappingService = mappingService;
    this.cabangRepository = cabangRepository;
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
    return detail(actor, kreditId, null);
  }

  /** @param agunanId agunan yang sedang dipilih di layar tetapi belum disimpan, atau null */
  @Transactional(readOnly = true)
  public Detail detail(UserAccount actor, Long kreditId, Long agunanId) {
    Sumber s = muat(actor, kreditId);
    return susunDetail(actor, s, bacaTersimpan(s), agunanId);
  }

  @Transactional
  public Detail simpan(UserAccount actor, Long kreditId, SimpanRequest req) {
    Sumber s = muat(actor, kreditId);
    OperasionalListCabangSupport.assertMutasiHome(s.loan(), s.pembuat(), actor);
    if (req == null || req.versi() == null || req.nasabahId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Data Surat PK tidak lengkap.");
    }
    SuratPkTersimpan lama = bacaTersimpan(s);
    long versi = lama == null ? 0 : lama.versi();
    if (req.nasabahId() != s.nasabahId()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Nasabah pada kredit ini telah diganti. Muat ulang untuk melihat data terbaru.");
    }
    if (req.versi() != versi) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BENTROK);
    }
    AgunanResponse agunan = req.agunanId() == null ? null : cariAgunan(s, req.agunanId());
    if (agunan == null && s.agunan().size() == 1) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Agunan kredit ini telah berubah. Muat ulang untuk melihat data terbaru.");
    }
    Long agunanId = agunan == null ? null : agunan.id();
    SuratPkMapper.Hasil hasil = mapper.hitung(s.data(agunan, actor), s.mapping());
    boolean terkunci = agunan == null && s.agunan().size() > 1;
    Map<SuratPkField, Nilai> aktif = nilaiAktif(lama, agunanId, terkunci);
    SuratPkSusunan susunan = new SuratPkSusunan(hasil, aktif, terkunci);

    Map<SuratPkField, Nilai> baru = new EnumMap<>(SuratPkField.class);
    baru.putAll(aktif);
    List<Perubahan> perubahan = req.perubahan() == null ? List.of() : req.perubahan();
    for (Perubahan p : perubahan) {
      SuratPkField f =
          SuratPkField.dariKode(p == null ? null : p.kode())
              .orElseThrow(
                  () -> new ApiException(HttpStatus.BAD_REQUEST, "Field Surat PK tidak dikenal."));
      if (susunan.terkunci(f)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Pilih agunan terlebih dahulu sebelum mengisi data kendaraan.");
      }
      String nilai = p.revert() ? null : SuratPkIsian.validasi(f, p.nilai());
      if (p.revert() || (nilai == null && susunan.manual(f))) {
        baru.remove(f);
      } else {
        baru.put(
            f, new Nilai(f.kendaraan() ? agunanId : null, f.kode(), nilai, susunan.nilaiSumber(f)));
      }
    }

    // Nilai milik agunan lain dan kode yang tidak dikenal katalog tetap disimpan.
    List<Nilai> semua = new ArrayList<>();
    if (lama != null) {
      for (Nilai n : lama.nilai()) {
        SuratPkField f = SuratPkField.dariKode(n.kode()).orElse(null);
        if (f == null || !berlaku(f, n, agunanId, terkunci)) {
          semua.add(n);
        }
      }
    }
    semua.addAll(baru.values());
    SuratPkTersimpan data =
        new SuratPkTersimpan(
            kreditId,
            s.nasabahId(),
            agunanId,
            false,
            versi + 1,
            actor.getId(),
            Instant.now().truncatedTo(ChronoUnit.MILLIS),
            semua);
    if (!repository.simpan(data, versi)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BENTROK);
    }
    return susunDetail(actor, s, data, null);
  }

  /** Pratinjau J9 saat tanggal diubah di layar. */
  public HariTanggal hariTanggal(UserAccount actor, String tanggal) {
    wajibAkses(actor);
    String baku = SuratPkIsian.validasi(SuratPkField.TANGGAL, tanggal);
    return new HariTanggal(SuratPkFormatter.hariTanggal(LocalDate.parse(baku)));
  }

  public record Unduhan(String namaFile, byte[] isi) {}

  /**
   * Unduhan selalu berisi semua sheet template dan tetap boleh meski ada data kosong. Hanya
   * unduhan yang berhasil dibuat yang dicatat.
   */
  @Transactional
  public Unduhan unduh(UserAccount actor, Long kreditId) {
    Sumber s = muat(actor, kreditId);
    SuratPkSusunan susunan = susun(s, bacaTersimpan(s), null).susunan();
    byte[] isi = excelWriter.tulis(paket.template(), susunan.isian());
    repository.catatUnduhan(
        new SuratPkTersimpan.Unduhan(
            kreditId, actor.getId(), Instant.now().truncatedTo(ChronoUnit.MILLIS)));
    return new Unduhan(namaFile(s.kredit().namaNasabah(), s.kredit().noReferensi()), isi);
  }

  @Transactional(readOnly = true)
  public List<RiwayatUnduhan> riwayat(UserAccount actor, Long kreditId) {
    wajibAkses(actor);
    dalamCakupan(actor, kreditId);
    Map<Long, String> nama = new HashMap<>();
    return repository.riwayatUnduhan(kreditId, BATAS_RIWAYAT).stream()
        .map(
            u ->
                new RiwayatUnduhan(
                    u.userId() == null ? null : nama.computeIfAbsent(u.userId(), this::namaUser),
                    u.pada()))
        .toList();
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

  /** Data aplikasi untuk satu kredit. */
  private record Sumber(
      LoanContract loan,
      UserAccount pembuat,
      KreditItem kredit,
      LoanContractResponse isiKredit,
      DebiturResponse nasabah,
      WilayahKtp wilayah,
      List<AgunanResponse> agunan,
      LocalDate tanggalSistem,
      SuratPkMapping mapping,
      SuratPkData.Tambahan tambahan) {

    long nasabahId() {
      return isiKredit.debtorId();
    }

    SuratPkData data(AgunanResponse dipakai, UserAccount penyimpan) {
      SuratPkData.Tambahan t =
          new SuratPkData.Tambahan(
              tambahan.wilayahDomisili(),
              tambahan.namaCabang(),
              tambahan.pengunduh(),
              penyimpan == null ? null : SuratPkMappingService.namaUser(penyimpan));
      return new SuratPkData(isiKredit, nasabah, wilayah, dipakai, tanggalSistem, t);
    }
  }

  private record Rakitan(AgunanResponse agunan, SuratPkSusunan susunan) {}

  private record Akses(LoanContract loan, UserAccount pembuat, String cabang) {}

  private UserAccount pembuat(LoanContract loan) {
    return loan.getCreatedByUserId() == null
        ? null
        : userAccountRepository.findById(loan.getCreatedByUserId()).orElse(null);
  }

  private static String cabang(LoanContract loan, UserAccount pembuat) {
    return OperasionalListCabangSupport.resolveDimensiCabang(
        loan, OperasionalListCabangSupport.resolveCreatorHome(pembuat));
  }

  private Akses dalamCakupan(UserAccount actor, Long kreditId) {
    LoanContract loan =
        loanContractRepository
            .findById(kreditId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    UserAccount pembuat = pembuat(loan);
    String cabang = cabang(loan, pembuat);
    if (!OperasionalListCabangSupport.matchesCabangFilter(
        cabang, null, laporanScopeService.resolveScope(actor))) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Kredit berada di luar cakupan cabang Anda.");
    }
    return new Akses(loan, pembuat, cabang);
  }

  private Sumber muat(UserAccount actor, Long kreditId) {
    wajibAkses(actor);
    Akses akses = dalamCakupan(actor, kreditId);
    LoanContract loan = akses.loan();
    UserAccount pembuat = akses.pembuat();
    String cabang = akses.cabang();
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
    WilayahKtp wilayah =
        new WilayahKtp(
            namaWilayah(nasabah.ktpKelurahanId()),
            namaWilayah(nasabah.ktpKecamatanId()),
            namaWilayah(nasabah.ktpKabkotaId()));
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
    SuratPkMapping mapping = mappingService.berlaku();
    WilayahKtp domisili =
        nasabah.domisiliBerbedaKtp()
                && mapping.untuk(SuratPkMappingKey.ALAMAT_SEKARANG).sumber()
                    == SuratPkSumber.DOMISILI_JIKA_BEDA
            ? new WilayahKtp(
                namaWilayah(nasabah.domKelurahanId()),
                namaWilayah(nasabah.domKecamatanId()),
                namaWilayah(nasabah.domKabkotaId()))
            : WilayahKtp.KOSONG;
    String namaCabang =
        mapping.untuk(SuratPkMappingKey.BERTEMPAT).sumber() == SuratPkSumber.NAMA_CABANG
            ? cabangRepository.findById(cabang).map(MasterCabang::getNama).orElse(null)
            : null;
    return new Sumber(
        loan,
        pembuat,
        item,
        kredit,
        nasabah,
        wilayah,
        agunan,
        systemDateService.current(),
        mapping,
        new SuratPkData.Tambahan(
            domisili, namaCabang, SuratPkMappingService.namaUser(actor), null));
  }

  /** Membaca data tersimpan. Nilai DATA PENYEWA milik nasabah sebelumnya langsung dihapus. */
  private SuratPkTersimpan bacaTersimpan(Sumber s) {
    long kreditId = s.kredit().id();
    SuratPkTersimpan t = repository.cari(kreditId).orElse(null);
    if (t == null || t.nasabahId() == s.nasabahId()) {
      return t;
    }
    repository.buangNilaiNasabah(
        kreditId,
        t.versi(),
        s.nasabahId(),
        SuratPkField.perBagian(SuratPkBagian.DATA_PENYEWA).stream()
            .map(SuratPkField::kode)
            .toList());
    t = repository.cari(kreditId).orElse(null);
    if (t != null && t.nasabahId() != s.nasabahId()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BENTROK);
    }
    return t;
  }

  private Rakitan susun(Sumber s, SuratPkTersimpan t, Long diminta) {
    AgunanResponse agunan;
    if (diminta != null) {
      agunan = cariAgunan(s, diminta);
    } else {
      agunan = t == null ? null : agunanTersedia(s, t.agunanId());
      if (agunan == null && s.agunan().size() == 1) {
        agunan = s.agunan().get(0);
      }
    }
    boolean terkunci = agunan == null && s.agunan().size() > 1;
    Map<SuratPkField, Nilai> aktif =
        nilaiAktif(t, agunan == null ? null : agunan.id(), terkunci);
    return new Rakitan(
        agunan,
        new SuratPkSusunan(
            mapper.hitung(s.data(agunan, penyimpan(s, t)), s.mapping()), aktif, terkunci));
  }

  private UserAccount penyimpan(Sumber s, SuratPkTersimpan t) {
    if (t == null
        || t.penyimpanId() == null
        || s.mapping().untuk(SuratPkMappingKey.ADM).sumber() != SuratPkSumber.USER_PENYIMPAN) {
      return null;
    }
    return userAccountRepository.findById(t.penyimpanId()).orElse(null);
  }

  private Detail susunDetail(UserAccount actor, Sumber s, SuratPkTersimpan t, Long diminta) {
    Rakitan r = susun(s, t, diminta);
    boolean boleh = bolehSimpan(s, actor);
    String penyimpanBerikut = boleh ? SuratPkMappingService.namaUser(actor) : null;
    List<Bagian> bagian =
        Arrays.stream(SuratPkBagian.values())
            .map(
                b ->
                    new Bagian(
                        b.name(),
                        b.label(),
                        SuratPkField.perBagian(b).stream()
                            .map(f -> r.susunan().field(f, penyimpanBerikut))
                            .toList()))
            .toList();
    List<AgunanPilihan> pilihan =
        s.agunan().stream()
            .map(
                a ->
                    new AgunanPilihan(
                        a.id(),
                        SuratPkFormatter.merkTipe(a.merk(), a.tipe()),
                        a.nomorPolisi(),
                        a.bpkbNomor()))
            .toList();
    return new Detail(
        s.kredit(),
        s.tanggalSistem(),
        s.agunan().size(),
        r.agunan() == null ? null : r.agunan().id(),
        pilihan,
        s.nasabahId(),
        t == null ? 0 : t.versi(),
        boleh,
        t == null ? null : namaUser(t.penyimpanId()),
        t == null ? null : t.disimpanPada(),
        pemberitahuan(s, t),
        bagian,
        boleh ? cariSalinan(actor, s) : null);
  }

  /**
   * Surat PK terbaru milik nasabah yang sama pada kredit lain dalam cakupan cabang user, apa pun
   * status kreditnya. Hanya untuk mengisi form.
   */
  private Salinan cariSalinan(UserAccount actor, Sumber s) {
    List<Long> kandidat =
        repository.cariLainMilikNasabah(s.nasabahId(), s.kredit().id(), KODE_SALIN);
    if (kandidat.isEmpty()) {
      return null;
    }
    List<String> scope = laporanScopeService.resolveScope(actor);
    for (Long id : kandidat) {
      LoanContract loan = loanContractRepository.findById(id).orElse(null);
      // Nasabah pada draft sumber bisa sudah diganti tanpa Surat PK-nya dibuka lagi.
      if (loan == null
          || !Objects.equals(loan.getDebtorId(), s.nasabahId())
          || !OperasionalListCabangSupport.matchesCabangFilter(
              cabang(loan, pembuat(loan)), null, scope)) {
        continue;
      }
      SuratPkTersimpan t = repository.cari(id).orElse(null);
      if (t == null || t.nasabahId() != s.nasabahId()) {
        continue;
      }
      List<SalinanNilai> nilai = nilaiSalinan(t);
      if (!nilai.isEmpty()) {
        return new Salinan(id, loan.getNoReferensiInternal(), t.disimpanPada(), nilai);
      }
    }
    return null;
  }

  private static List<SalinanNilai> nilaiSalinan(SuratPkTersimpan t) {
    Map<SuratPkField, String> hasil = new EnumMap<>(SuratPkField.class);
    for (Nilai n : t.nilai()) {
      SuratPkField f = SuratPkField.dariKode(n.kode()).orElse(null);
      if (f == null || !f.bisaDisalin()) {
        continue;
      }
      try {
        String nilai = SuratPkIsian.validasi(f, n.nilai());
        if (nilai != null) {
          hasil.put(f, nilai);
        }
      } catch (ApiException ex) {
        // Nilai yang tidak valid tidak ditawarkan untuk disalin.
      }
    }
    return hasil.entrySet().stream()
        .map(e -> new SalinanNilai(e.getKey().kode(), e.getValue()))
        .toList();
  }

  /** Pemberitahuan tampil sampai Surat PK disimpan lagi. */
  private static List<String> pemberitahuan(Sumber s, SuratPkTersimpan t) {
    List<String> pesan = new ArrayList<>();
    if (t == null) {
      return pesan;
    }
    if (t.nasabahDiganti()) {
      pesan.add(MSG_NASABAH_DIGANTI);
    }
    if (t.agunanId() != null && agunanTersedia(s, t.agunanId()) == null) {
      pesan.add(MSG_AGUNAN_PINDAH);
    }
    if (t.agunanId() == null
        && !s.agunan().isEmpty()
        && t.nilai().stream()
            .anyMatch(
                n ->
                    n.agunanId() == null
                        && SuratPkField.dariKode(n.kode()).filter(SuratPkField::kendaraan).isPresent())) {
      pesan.add(MSG_TANPA_AGUNAN);
    }
    return pesan;
  }

  private static Map<SuratPkField, Nilai> nilaiAktif(
      SuratPkTersimpan t, Long agunanId, boolean terkunci) {
    Map<SuratPkField, Nilai> aktif = new EnumMap<>(SuratPkField.class);
    if (t != null) {
      for (Nilai n : t.nilai()) {
        SuratPkField.dariKode(n.kode())
            .filter(f -> berlaku(f, n, agunanId, terkunci))
            .ifPresent(f -> aktif.put(f, n));
      }
    }
    return aktif;
  }

  private static boolean berlaku(SuratPkField f, Nilai n, Long agunanId, boolean terkunci) {
    return !f.kendaraan() || (!terkunci && Objects.equals(n.agunanId(), agunanId));
  }

  private static AgunanResponse agunanTersedia(Sumber s, Long id) {
    return id == null
        ? null
        : s.agunan().stream().filter(a -> id.equals(a.id())).findFirst().orElse(null);
  }

  private static AgunanResponse cariAgunan(Sumber s, Long id) {
    AgunanResponse a = agunanTersedia(s, id);
    if (a == null) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Agunan yang dipilih tidak tersedia untuk kredit ini. Muat ulang untuk melihat data terbaru.");
    }
    return a;
  }

  private static boolean bolehSimpan(Sumber s, UserAccount actor) {
    try {
      OperasionalListCabangSupport.assertMutasiHome(s.loan(), s.pembuat(), actor);
      return true;
    } catch (ApiException ex) {
      return false;
    }
  }

  private String namaUser(Long id) {
    if (id == null) {
      return null;
    }
    return userAccountRepository
        .findById(id)
        .map(SuratPkMappingService::namaUser)
        .orElse(null);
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

  private String namaWilayah(Long id) {
    return id == null ? null : wilayahRepository.findById(id).map(Wilayah::getNama).orElse(null);
  }

  private static boolean cocok(LoanContractListItemResponse k, String cari) {
    return cari.isEmpty()
        || Stream.of(k.noReferensiInternal(), k.debtorCif(), k.debtorNama(), k.nomorKontrak())
            .anyMatch(v -> v != null && v.toLowerCase(Locale.ROOT).contains(cari));
  }
}
