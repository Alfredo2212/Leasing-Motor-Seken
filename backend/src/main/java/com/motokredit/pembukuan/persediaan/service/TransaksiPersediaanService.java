package com.motokredit.pembukuan.persediaan.service;

import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.service.OperasionalListCabangSupport;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiTitipanResponse;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaanFoto;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanFotoRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.otorisasi.service.OtorisasiPersediaanService;
import com.motokredit.pembukuan.persediaan.web.dto.ConvertPersediaanRequest;
import com.motokredit.pembukuan.persediaan.web.dto.CreatePersediaanRequest;
import com.motokredit.pembukuan.persediaan.web.dto.PostPersediaanMutasiRequest;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanConvertTitipanResponse;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanIndukResponse;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanFotoItem;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanListItemResponse;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanMutationResponse;
import com.motokredit.pembukuan.persediaan.web.dto.TransaksiPersediaanResponse;
import com.motokredit.pembukuan.persediaan.web.dto.UpdatePersediaanRequest;
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiJenis;
import com.motokredit.printvalidasi.PrintValidasiService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * PHASE 13.12 — tag {@code kode_cabang} = home pengaju via {@link CabangTrxJurnalService}.
 */
@Service
public class TransaksiPersediaanService {

  private static final String KET_SISTEM = "Persediaan — create Dr/Cr";
  private static final int MAX_FOTO = 12;

  private final TransaksiPersediaanRepository persediaanRepository;
  private final TransaksiPersediaanFotoRepository fotoRepository;
  private final AmorFlatTransaksiSupport amorSupport;
  private final MasterPembukuanService masterPembukuanService;
  private final MasterTransaksiService masterTransaksiService;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;
  private final JurnalService jurnalService;
  private final PersediaanFileStorageService fileStorage;
  private final OtorisasiPersediaanService otorisasiPersediaanService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final HakLimitService hakLimitService;
  private final PersediaanMutasiPoster persediaanMutasiPoster;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final PrintValidasiService printValidasiService;

  public TransaksiPersediaanService(
      TransaksiPersediaanRepository persediaanRepository,
      TransaksiPersediaanFotoRepository fotoRepository,
      AmorFlatTransaksiSupport amorSupport,
      MasterPembukuanService masterPembukuanService,
      MasterTransaksiService masterTransaksiService,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService,
      JurnalService jurnalService,
      PersediaanFileStorageService fileStorage,
      OtorisasiPersediaanService otorisasiPersediaanService,
      CabangTrxJurnalService cabangTrxJurnalService,
      HakLimitService hakLimitService,
      PersediaanMutasiPoster persediaanMutasiPoster,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      PrintValidasiService printValidasiService) {
    this.persediaanRepository = persediaanRepository;
    this.fotoRepository = fotoRepository;
    this.amorSupport = amorSupport;
    this.masterPembukuanService = masterPembukuanService;
    this.masterTransaksiService = masterTransaksiService;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
    this.jurnalService = jurnalService;
    this.fileStorage = fileStorage;
    this.otorisasiPersediaanService = otorisasiPersediaanService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.hakLimitService = hakLimitService;
    this.persediaanMutasiPoster = persediaanMutasiPoster;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public PersediaanConvertTitipanResponse lookupConvertTitipan(Long loanContractId) {
    if (loanContractId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kontrak kredit wajib dipilih.");
    }
    LoanContract loan =
        loanContractRepository
            .findById(loanContractId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kontrak tidak ditemukan."));
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kontrak harus berstatus ACTIVE.");
    }
    ContractBalance balance =
        balanceRepository
            .findById(loan.getId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT, "Saldo titipan belum tersedia untuk kredit ini."));
    Long titipanCoaId = masterTransaksiService.requireTitipanNasabahCoaId();
    MasterTransaksiTitipanResponse titipan = masterTransaksiService.getTitipanNasabah();
    Debitur debitur =
        loan.getDebtorId() == null
            ? null
            : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    return new PersediaanConvertTitipanResponse(
        loan.getId(),
        loan.getNomorRekeningKredit(),
        debitur == null ? null : debitur.getNamaLengkap(),
        balance.getSaldoTitipan(),
        titipanCoaId,
        titipan.titipanNasabahCoaLabel(),
        loan.getKodeCabang() == null || loan.getKodeCabang().isBlank()
            ? null
            : loan.getKodeCabang().trim());
  }

  @Transactional(readOnly = true)
  public PersediaanIndukResponse indukStatus() {
    return new PersediaanIndukResponse(
        masterPembukuanService.isPersediaanKendaraanLengkap(),
        masterPembukuanService.isPersediaanLainnyaLengkap());
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listDebetOptions(String jenisRaw) {
    PersediaanJenis jenis = PersediaanJenis.fromCode(jenisRaw);
    return amorSupport.listPair1DebetOptions(jenis.toMasterJenis());
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listKreditOptions() {
    return amorSupport.listFreeLeafOptions();
  }

  @Transactional(readOnly = true)
  public List<PersediaanListItemResponse> list(String jenisRaw, String statusRaw) {
    String status =
        statusRaw == null || statusRaw.isBlank() ? PersediaanStatus.AKTIF : statusRaw.trim();
    List<TransaksiPersediaan> rows;
    if (jenisRaw == null || jenisRaw.isBlank()) {
      rows = persediaanRepository.findByStatusOrderByIdDesc(status);
    } else {
      PersediaanJenis jenis = PersediaanJenis.fromCode(jenisRaw);
      rows = persediaanRepository.findByJenisAndStatusOrderByIdDesc(jenis.name(), status);
    }
    List<PersediaanListItemResponse> out = new ArrayList<>(rows.size());
    for (TransaksiPersediaan row : rows) {
      int fotoCount = (int) fotoRepository.countByPersediaanId(row.getId());
      out.add(
          new PersediaanListItemResponse(
              row.getId(),
              row.getJenis(),
              row.getStatus(),
              row.getHarga(),
              row.getTanggalSet(),
              ringkasan(row),
              row.getKodeCabang(),
              fotoCount,
              row.getKuantitas()));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public TransaksiPersediaanResponse get(Long id) {
    TransaksiPersediaan row =
        persediaanRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan."));
    return toResponse(row);
  }

  @Transactional
  public PersediaanMutationResponse create(UserAccount teller, CreatePersediaanRequest request) {
    return create(teller, request, null);
  }

  @Transactional
  public PersediaanMutationResponse create(
      UserAccount teller, CreatePersediaanRequest request, MultipartFile[] fotos) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Persediaan wajib diisi.");
    }
    PersediaanJenis jenis = PersediaanJenis.fromCode(request.jenis());
    MasterPembukuanJenis masterJenis = jenis.toMasterJenis();
    Long parentId = masterPembukuanService.requireParentCoaId(masterJenis);
    BigDecimal harga = AmorFlatTransaksiSupport.requireIntegerRupiah(request.harga());
    ChartOfAccount debet =
        amorSupport.requireLeafUnderParent(parentId, request.coaDebetId(), "Debet");
    ChartOfAccount kredit = amorSupport.requireFreeLeaf(request.coaKreditId(), "Kredit");
    if (Objects.equals(debet.getId(), kredit.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Debet dan Kredit tidak boleh sama.");
    }

    gateSaldo(teller.getId(), debet.getId(), kredit.getId(), harga);
    String homeCabang = cabangTrxJurnalService.resolveHomePoster(teller);
    cabangTrxJurnalService.assertCabangSiapUntukTag(homeCabang);

    TransaksiPersediaan row = new TransaksiPersediaan();
    row.setJenis(jenis.name());
    row.setStatus(PersediaanStatus.AKTIF);
    row.setUserTransaksiId(teller.getId());
    row.setKodeCabang(homeCabang);
    row.setHarga(harga);
    row.setCoaDebetId(debet.getId());
    row.setCoaKreditId(kredit.getId());
    row.setMasterParentCoaId(parentId);
    row.setTanggalSet(systemDateService.current());

    if (jenis == PersediaanJenis.KENDARAAN) {
      applyKendaraanFields(row, request);
    } else {
      applyLainnyaFields(row, request);
    }

    TransaksiPersediaan saved = persediaanRepository.save(row);

    if (fotos != null) {
      if (fotos.length > MAX_FOTO) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Maksimal " + MAX_FOTO + " foto.");
      }
      int urutan = 0;
      for (MultipartFile file : fotos) {
        if (file == null || file.isEmpty()) {
          continue;
        }
        fileStorage.assertUploadableImage(file);
        String path = fileStorage.storeFoto(saved.getId(), file);
        if (path == null) {
          continue;
        }
        TransaksiPersediaanFoto foto = new TransaksiPersediaanFoto();
        foto.setPersediaanId(saved.getId());
        foto.setFilePath(path);
        foto.setOriginalFilename(file.getOriginalFilename());
        foto.setUrutan(urutan++);
        fotoRepository.save(foto);
      }
    }

    String ketUser = buildKeteranganUser(saved);
    JournalEntry entry =
        jurnalService.postPair(
            saved.getTanggalSet(),
            JournalEventTypes.TRANSAKSI_PERSEDIAAN,
            KET_SISTEM,
            ketUser,
            saved.getCoaDebetId(),
            saved.getCoaKreditId(),
            saved.getHarga(),
            JournalEventTypes.SRC_TRANSAKSI_PERSEDIAAN,
            saved.getId(),
            null,
            null,
            teller.getId(),
            null,
            false,
            homeCabang);
    if (entry == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal posting jurnal Persediaan.");
    }
    saved.setJournalEntryId(entry.getId());
    saved.touchUpdatedAt();
    persediaanRepository.save(saved);

    TransaksiPersediaanResponse body = toResponse(saved);
    return PersediaanMutationResponse.posted(
        "Persediaan berhasil dicatat.", body, resolvePrintValidasi(PrintValidasiJenis.PERSEDIAAN, saved.getId()));
  }

  @Transactional
  public PersediaanMutationResponse update(
      UserAccount pengaju,
      Long id,
      UpdatePersediaanRequest request,
      MultipartFile[] fotosBaru) {
    TransaksiPersediaan live =
        persediaanRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan."));
    if (!PersediaanStatus.AKTIF.equals(live.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Hanya Persediaan AKTIF yang dapat dikinikan.");
    }
    if (PersediaanJenis.LAINNYA.name().equals(live.getJenis())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Pengkinian tidak tersedia untuk Persediaan Lainnya. Gunakan Posting untuk menambah atau menjual stok.");
    }
    assertMutasiHomePersediaan(live, pengaju);
    OtorisasiPersediaanService.AjukanResult result =
        otorisasiPersediaanService.ajukan(live, request, fotosBaru, pengaju);
    TransaksiPersediaan refreshed =
        persediaanRepository.findById(id).orElse(live);
    return mutationSetelahOtor(
        result,
        refreshed,
        PrintValidasiJenis.PERSEDIAAN_PENGKINIAN,
        true);
  }

  @Transactional
  public PersediaanMutationResponse convert(
      UserAccount pengaju, Long id, ConvertPersediaanRequest request) {
    TransaksiPersediaan live =
        persediaanRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan."));
    assertMutasiHomePersediaan(live, pengaju);
    OtorisasiPersediaanService.AjukanResult result =
        otorisasiPersediaanService.ajukanConvert(live, request, pengaju);
    TransaksiPersediaan refreshed = persediaanRepository.findById(id).orElse(live);
    return mutationSetelahOtor(
        result, refreshed, PrintValidasiJenis.PERSEDIAAN_CONVERT, false);
  }

  @Transactional
  public PersediaanMutationResponse postMutasi(
      UserAccount teller, Long id, PostPersediaanMutasiRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request posting Persediaan wajib diisi.");
    }
    TransaksiPersediaan live =
        persediaanRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan."));
    if (!PersediaanJenis.LAINNYA.name().equals(live.getJenis())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Posting tambah/jual hanya untuk Persediaan Lainnya.");
    }
    if (!PersediaanStatus.AKTIF.equals(live.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Hanya Persediaan AKTIF yang dapat diposting.");
    }
    assertMutasiHomePersediaan(live, teller);
    if (otorisasiPersediaanService.isMenunggu(live.getId())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Sudah ada permintaan otorisasi Persediaan yang menunggu untuk baris ini.");
    }

    PersediaanLainnyaMutasi.Arah arah = PersediaanLainnyaMutasi.parseArah(request.arah());
    PersediaanLainnyaMutasi.hitung(
        live.getKuantitas(), live.getHarga(), arah, request.kuantitas(), request.hargaTotal());
    BigDecimal hargaTotal = request.hargaTotal().stripTrailingZeros();
    boolean otor =
        PersediaanLainnyaMutasi.wajibOtorisasi(
            hakLimitService.resolveLimits(teller.getId()).limitPersediaan(), hargaTotal);
    if (otor) {
      OtorisasiPersediaanService.AjukanResult result =
          otorisasiPersediaanService.ajukanMutasi(
              live,
              arah.name(),
              request.kuantitas(),
              hargaTotal,
              request.coaLawanId(),
              teller,
              request.assigneeUserId(),
              request.jalur(),
              request.password());
      TransaksiPersediaan refreshed = persediaanRepository.findById(id).orElse(live);
      return mutationSetelahOtor(
          result, refreshed, PrintValidasiJenis.PERSEDIAAN_MUTASI, false);
    }

    persediaanMutasiPoster.apply(
        live,
        arah.name(),
        request.kuantitas(),
        hargaTotal,
        request.coaLawanId(),
        teller.getId(),
        null);
    TransaksiPersediaan refreshed = persediaanRepository.findById(id).orElse(live);
    String message =
        arah == PersediaanLainnyaMutasi.Arah.TAMBAH
            ? "Penambahan stok berhasil diposting."
            : "Penjualan stok berhasil diposting.";
    TransaksiPersediaanResponse body = toResponse(refreshed);
    return PersediaanMutationResponse.posted(
        message, body, resolvePrintValidasi(PrintValidasiJenis.PERSEDIAAN_MUTASI, refreshed.getId()));
  }

  @Transactional(readOnly = true)
  public Resource loadFoto(Long persediaanId, Long fotoId) {
    TransaksiPersediaanFoto foto =
        fotoRepository
            .findById(fotoId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan."));
    if (!Objects.equals(foto.getPersediaanId(), persediaanId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
    }
    return fileStorage.loadFoto(foto.getFilePath());
  }

  private void applyKendaraanFields(TransaksiPersediaan row, CreatePersediaanRequest request) {
    row.setJenisKendaraan(trimToNull(request.jenisKendaraan()));
    row.setMerk(trimToNull(request.merk()));
    row.setTipe(trimToNull(request.tipe()));
    row.setTahunPembuatan(request.tahunPembuatan());
    row.setNomorPolisi(trimToNull(request.nomorPolisi()));
    row.setNomorMesin(trimToNull(request.nomorMesin()));
    row.setNomorRangka(trimToNull(request.nomorRangka()));
    row.setWarna(trimToNull(request.warna()));
    row.setStnkNomor(trimToNull(request.stnkNomor()));
    row.setStnkBerlakuMulai(request.stnkBerlakuMulai());
    row.setStnkBerlakuSampai(request.stnkBerlakuSampai());
    row.setBpkbAtasNama(trimToNull(request.bpkbAtasNama()));
    row.setBpkbNomor(trimToNull(request.bpkbNomor()));
    row.setBpkbTanggalDikeluarkan(request.bpkbTanggalDikeluarkan());
    row.setBpkbPemilik(trimToNull(request.bpkbPemilik()));
    row.setKeterangan(trimToNull(request.keterangan()));
    row.setNama(null);
    row.setKuantitas(null);
  }

  private void applyLainnyaFields(TransaksiPersediaan row, CreatePersediaanRequest request) {
    String nama = trimToNull(request.nama());
    if (nama == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama wajib diisi.");
    }
    if (request.kuantitas() == null || request.kuantitas() < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kuantitas wajib diisi (minimal 1).");
    }
    row.setNama(nama);
    row.setKuantitas(request.kuantitas());
    row.setKeterangan(trimToNull(request.keterangan()));
  }

  /** Mutasi hanya di cabang record (= home pengaju saat create); selaras Persediaan §7 / Inventaris. */
  private static void assertMutasiHomePersediaan(TransaksiPersediaan row, UserAccount actor) {
    if (actor == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sesi login tidak valid.");
    }
    if (actor.isSa()) {
      return;
    }
    String home = OperasionalListCabangSupport.resolveCreatorHome(actor);
    String cap =
        row.getKodeCabang() == null || row.getKodeCabang().isBlank()
            ? home
            : row.getKodeCabang().trim();
    if (!home.equals(cap)) {
      throw new ApiException(HttpStatus.FORBIDDEN, OperasionalListCabangSupport.MSG_MUTASI_NON_HOME);
    }
  }

  private void gateSaldo(Long userId, Long debetId, Long kreditId, BigDecimal harga) {
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, debetId, harga, BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, kreditId, BigDecimal.ZERO, harga);
  }

  private TransaksiPersediaanResponse toResponse(TransaksiPersediaan row) {
    List<PersediaanFotoItem> foto =
        fotoRepository.findByPersediaanIdOrderByUrutanAscIdAsc(row.getId()).stream()
            .map(f -> new PersediaanFotoItem(f.getId(), f.getOriginalFilename(), f.getUrutan()))
            .toList();
    return new TransaksiPersediaanResponse(
        row.getId(),
        row.getJenis(),
        row.getStatus(),
        row.getUserTransaksiId(),
        row.getKodeCabang(),
        row.getHarga(),
        row.getCoaDebetId(),
        labelOf(row.getCoaDebetId()),
        row.getCoaKreditId(),
        labelOf(row.getCoaKreditId()),
        row.getMasterParentCoaId(),
        row.getJournalEntryId(),
        row.getTanggalSet(),
        row.getJenisKendaraan(),
        row.getMerk(),
        row.getTipe(),
        row.getTahunPembuatan(),
        row.getNomorPolisi(),
        row.getNomorMesin(),
        row.getNomorRangka(),
        row.getWarna(),
        row.getStnkNomor(),
        row.getStnkBerlakuMulai(),
        row.getStnkBerlakuSampai(),
        row.getBpkbAtasNama(),
        row.getBpkbNomor(),
        row.getBpkbTanggalDikeluarkan(),
        row.getBpkbPemilik(),
        row.getKeterangan(),
        row.getNama(),
        row.getKuantitas(),
        foto,
        otorisasiPersediaanService.isMenunggu(row.getId()),
        row.getCreatedAt(),
        row.getUpdatedAt());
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

  private static String ringkasan(TransaksiPersediaan row) {
    if (PersediaanJenis.LAINNYA.name().equals(row.getJenis())) {
      return row.getNama() == null ? "—" : row.getNama();
    }
    String joined =
        String.join(
            " ",
            nullToEmpty(row.getJenisKendaraan()),
            nullToEmpty(row.getMerk()),
            nullToEmpty(row.getTipe()),
            nullToEmpty(row.getNomorPolisi()));
    String trimmed = joined.trim();
    return trimmed.isEmpty() ? "Kendaraan #" + row.getId() : trimmed;
  }

  private static String buildKeteranganUser(TransaksiPersediaan row) {
    if (PersediaanJenis.LAINNYA.name().equals(row.getJenis())) {
      String base = "Persediaan Lainnya: " + row.getNama() + " (qty " + row.getKuantitas() + ")";
      if (row.getKeterangan() != null && !row.getKeterangan().isBlank()) {
        return base + " — " + row.getKeterangan().trim();
      }
      return base;
    }
    String ringkas = ringkasan(row);
    if (row.getKeterangan() != null && !row.getKeterangan().isBlank()) {
      return "Persediaan Kendaraan: " + ringkas + " — " + row.getKeterangan().trim();
    }
    return "Persediaan Kendaraan: " + ringkas;
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan jurnal yang sudah
   * terposting.
   */
  private PersediaanMutationResponse mutationSetelahOtor(
      OtorisasiPersediaanService.AjukanResult result,
      TransaksiPersediaan refreshed,
      String printJenis,
      boolean pengkinianBolehTanpaJurnal) {
    TransaksiPersediaanResponse body = toResponse(refreshed);
    if (otorisasiPersediaanService.isMenunggu(refreshed.getId())) {
      return PersediaanMutationResponse.menunggu(result.message(), body);
    }
    PrintValidasiHeader header = resolvePrintValidasi(printJenis, refreshed.getId());
    if (header != null) {
      return PersediaanMutationResponse.posted(result.message(), body, header);
    }
    if (pengkinianBolehTanpaJurnal
        && printValidasiService != null
        && !printValidasiService.pengkinianHasPostedJournal(refreshed.getId())) {
      return PersediaanMutationResponse.tanpaJurnal(result.message(), body);
    }
    return PersediaanMutationResponse.posted(result.message(), body, null);
  }

  private PrintValidasiHeader resolvePrintValidasi(String jenis, Long persediaanId) {
    if (printValidasiService == null || persediaanId == null) {
      return null;
    }
    try {
      return printValidasiService.resolvePosted(jenis, persediaanId);
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String t = value.trim();
    return t.isEmpty() ? null : t;
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value.trim();
  }
}
