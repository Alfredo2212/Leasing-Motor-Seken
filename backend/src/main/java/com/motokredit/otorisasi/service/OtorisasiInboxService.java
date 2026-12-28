package com.motokredit.otorisasi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.service.DroppingAktivasiHook;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.parameter.service.KolektibilitasPpkaService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.web.dto.OtorisasiDetailResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiJurnalBlockResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiListFilter;
import com.motokredit.otorisasi.web.dto.OtorisasiListItemResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiMutationResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiSnapshotItemResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiTimelineStepResponse;
import com.motokredit.pembukuan.bdd.service.TransaksiBddService;
import com.motokredit.pembukuan.inventaris.service.TransaksiInventarisService;
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.transaksi.service.TransaksiBiayaService;
import com.motokredit.transaksi.service.TransaksiKasKasanahService;
import com.motokredit.transaksi.service.TransaksiLedgerLokalService;
import com.motokredit.transaksi.service.TransaksiPelunasanService;
import com.motokredit.transaksi.service.TransaksiPemindahbukuanService;
import com.motokredit.transaksi.service.TransaksiPenarikanService;
import com.motokredit.transaksi.service.TransaksiPendapatanService;
import com.motokredit.transaksi.service.TransaksiReversalService;
import com.motokredit.transaksi.service.TransaksiSetoranService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inbox/Outbox riwayat + Pending bersama + putusan assignee Setuju/Tolak/Revisi.
 * Setuju dropping → aktivasi ACTIVE langsung. Setuju OTOR_TRANSAKSI → POST + saldo.
 * Setuju OTOR_REVERSAL → deposit REVERSED. Setuju OTOR_PELUNASAN_DIPERCEPAT → PAID_OFF.
 */
@Service
public class OtorisasiInboxService {

  /** Zona tanggal filter — selaras jam server (Asia/Jakarta). */
  public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

  private static final Set<String> STATUS_SELESAI =
      Set.of(
          OtorisasiRequestStatus.DISETUJUI,
          OtorisasiRequestStatus.DITOLAK,
          OtorisasiRequestStatus.REVISI,
          OtorisasiRequestStatus.DIBATALKAN);
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final LoanContractRepository loanContractRepository;
  private final UserAccountRepository userAccountRepository;
  private final DebiturRepository debiturRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final KolektibilitasPpkaService ppkaService;
  private final MasterKreditJenisBiayaService jenisBiayaService;
  private final MasterTransaksiService masterTransaksiService;
  private final DroppingAktivasiHook aktivasiHook;
  private final TransaksiSetoranService tellerSetoranService;
  private final TransaksiPenarikanService tellerPenarikanService;
  private final TransaksiPemindahbukuanService tellerPemindahbukuanService;
  private final TransaksiPendapatanService tellerPendapatanService;
  private final TransaksiBiayaService tellerBiayaService;
  private final TransaksiKasKasanahService tellerKasKasanahService;
  private final TransaksiLedgerLokalService tellerLedgerLokalService;
  private final TransaksiInventarisService inventarisService;
  private final TransaksiBddService bddService;
  private final TransaksiReversalService tellerReversalService;
  private final TransaksiPelunasanService tellerPelunasanService;
  private final OtorisasiJurnalPreviewService jurnalPreviewService;
  private final OtorisasiPengkinianService pengkinianService;
  private final OtorisasiPersediaanService persediaanOtorService;
  private final OtorisasiEmailService otorisasiEmailService;
  private final ObjectMapper objectMapper;
  private final PrintValidasiService printValidasiService;

  public OtorisasiInboxService(
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      LoanContractRepository loanContractRepository,
      UserAccountRepository userAccountRepository,
      DebiturRepository debiturRepository,
      PasswordAuthGuard passwordAuthGuard,
      KolektibilitasPpkaService ppkaService,
      MasterKreditJenisBiayaService jenisBiayaService,
      MasterTransaksiService masterTransaksiService,
      DroppingAktivasiHook aktivasiHook,
      TransaksiSetoranService tellerSetoranService,
      TransaksiPenarikanService tellerPenarikanService,
      TransaksiPemindahbukuanService tellerPemindahbukuanService,
      TransaksiPendapatanService tellerPendapatanService,
      TransaksiBiayaService tellerBiayaService,
      TransaksiKasKasanahService tellerKasKasanahService,
      TransaksiLedgerLokalService tellerLedgerLokalService,
      TransaksiInventarisService inventarisService,
      TransaksiBddService bddService,
      TransaksiReversalService tellerReversalService,
      TransaksiPelunasanService tellerPelunasanService,
      OtorisasiJurnalPreviewService jurnalPreviewService,
      OtorisasiPengkinianService pengkinianService,
      OtorisasiPersediaanService persediaanOtorService,
      OtorisasiEmailService otorisasiEmailService,
      ObjectMapper objectMapper,
      PrintValidasiService printValidasiService) {
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.loanContractRepository = loanContractRepository;
    this.userAccountRepository = userAccountRepository;
    this.debiturRepository = debiturRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.ppkaService = ppkaService;
    this.jenisBiayaService = jenisBiayaService;
    this.masterTransaksiService = masterTransaksiService;
    this.aktivasiHook = aktivasiHook;
    this.tellerSetoranService = tellerSetoranService;
    this.tellerPenarikanService = tellerPenarikanService;
    this.tellerPemindahbukuanService = tellerPemindahbukuanService;
    this.tellerPendapatanService = tellerPendapatanService;
    this.tellerBiayaService = tellerBiayaService;
    this.tellerKasKasanahService = tellerKasKasanahService;
    this.tellerLedgerLokalService = tellerLedgerLokalService;
    this.inventarisService = inventarisService;
    this.bddService = bddService;
    this.tellerReversalService = tellerReversalService;
    this.tellerPelunasanService = tellerPelunasanService;
    this.jurnalPreviewService = jurnalPreviewService;
    this.pengkinianService = pengkinianService;
    this.persediaanOtorService = persediaanOtorService;
    this.otorisasiEmailService = otorisasiEmailService;
    this.objectMapper = objectMapper;
    this.printValidasiService = printValidasiService;
  }

  /**
   * Pending — MENUNGGU di mana saya pengaju atau assignee.
   *
   * <p>Tanpa {@code dateFrom}/{@code dateTo}: tanpa batasan tanggal (popup assignee). Halaman UI
   * mengirim rentang (default hari ini server). Tanggal memakai {@code createdAt}.
   */
  @Transactional(readOnly = true)
  public List<OtorisasiListItemResponse> pending(UserAccount me, OtorisasiListFilter filter) {
    DateBound bound = resolveDateBound(filter);
    String jenis = blankToNull(filter == null ? null : filter.jenis());
    String jalur = blankToNull(filter == null ? null : filter.jalur());
    String qRaw = normalizeQ(filter == null ? null : filter.q());
    boolean qEmpty = qRaw == null;
    String qLike = qEmpty ? "%" : "%" + qRaw.toLowerCase(Locale.ROOT) + "%";
    String qId = qEmpty ? "%" : "%" + qRaw + "%";
    return requestRepository
        .findPendingForUserFiltered(
            me.getId(),
            OtorisasiRequestStatus.MENUNGGU,
            bound.active(),
            bound.from(),
            bound.to(),
            jenis == null,
            jenis == null ? "" : jenis,
            jalur == null,
            jalur == null ? "" : jalur,
            qEmpty,
            qLike,
            qId)
        .stream()
        .map(this::toListItem)
        .toList();
  }

  /** Inbox riwayat — yang pernah saya otor (assignee), status selesai. Tanggal = decidedAt. */
  @Transactional(readOnly = true)
  public List<OtorisasiListItemResponse> inbox(UserAccount me, OtorisasiListFilter filter) {
    DateBound bound = resolveDateBound(filter);
    Collection<String> statuses = resolveStatuses(filter == null ? null : filter.statuses());
    String jenis = blankToNull(filter == null ? null : filter.jenis());
    String jalur = blankToNull(filter == null ? null : filter.jalur());
    String qRaw = normalizeQ(filter == null ? null : filter.q());
    boolean qEmpty = qRaw == null;
    String qLike = qEmpty ? "%" : "%" + qRaw.toLowerCase(Locale.ROOT) + "%";
    String qId = qEmpty ? "%" : "%" + qRaw + "%";
    return requestRepository
        .findInboxFiltered(
            me.getId(),
            statuses,
            bound.active(),
            bound.from(),
            bound.to(),
            jenis == null,
            jenis == null ? "" : jenis,
            jalur == null,
            jalur == null ? "" : jalur,
            qEmpty,
            qLike,
            qId)
        .stream()
        .map(this::toListItem)
        .toList();
  }

  /** Outbox riwayat — yang pernah saya ajukan (pengaju), status selesai. Tanggal = decidedAt. */
  @Transactional(readOnly = true)
  public List<OtorisasiListItemResponse> outbox(UserAccount me, OtorisasiListFilter filter) {
    DateBound bound = resolveDateBound(filter);
    Collection<String> statuses = resolveStatuses(filter == null ? null : filter.statuses());
    String jenis = blankToNull(filter == null ? null : filter.jenis());
    String jalur = blankToNull(filter == null ? null : filter.jalur());
    String qRaw = normalizeQ(filter == null ? null : filter.q());
    boolean qEmpty = qRaw == null;
    String qLike = qEmpty ? "%" : "%" + qRaw.toLowerCase(Locale.ROOT) + "%";
    String qId = qEmpty ? "%" : "%" + qRaw + "%";
    return requestRepository
        .findOutboxFiltered(
            me.getId(),
            statuses,
            bound.active(),
            bound.from(),
            bound.to(),
            jenis == null,
            jenis == null ? "" : jenis,
            jalur == null,
            jalur == null ? "" : jalur,
            qEmpty,
            qLike,
            qId)
        .stream()
        .map(this::toListItem)
        .toList();
  }

  /**
   * Jika salah satu tanggal diisi → filter aktif; tanggal kosong diisi hari ini (zona server). Jika
   * keduanya kosong → tanpa filter tanggal.
   */
  private static DateBound resolveDateBound(OtorisasiListFilter filter) {
    LocalDate from = filter == null ? null : filter.dateFrom();
    LocalDate to = filter == null ? null : filter.dateTo();
    if (from == null && to == null) {
      Instant epoch = Instant.EPOCH;
      return new DateBound(false, epoch, epoch);
    }
    LocalDate today = LocalDate.now(ZONE);
    LocalDate start = from != null ? from : today;
    LocalDate end = to != null ? to : today;
    if (end.isBefore(start)) {
      LocalDate tmp = start;
      start = end;
      end = tmp;
    }
    Instant fromInst = start.atStartOfDay(ZONE).toInstant();
    Instant toInst = end.plusDays(1).atStartOfDay(ZONE).toInstant();
    return new DateBound(true, fromInst, toInst);
  }

  private static Collection<String> resolveStatuses(List<String> requested) {
    if (requested == null || requested.isEmpty()) {
      return STATUS_SELESAI;
    }
    List<String> out = new ArrayList<>();
    for (String s : requested) {
      if (s == null || s.isBlank()) {
        continue;
      }
      String v = s.trim().toUpperCase(Locale.ROOT);
      if (STATUS_SELESAI.contains(v)) {
        out.add(v);
      }
    }
    return out.isEmpty() ? STATUS_SELESAI : out;
  }

  private static String normalizeQ(String q) {
    String t = blankToNull(q);
    if (t == null) {
      return null;
    }
    return t.length() > 80 ? t.substring(0, 80) : t;
  }

  private record DateBound(boolean active, Instant from, Instant to) {}

  @Transactional(readOnly = true)
  public OtorisasiDetailResponse detail(Long requestId, UserAccount me) {
    OtorisasiRequest req = requireRequest(requestId);
    assertCanView(req, me);
    return toDetail(req, me);
  }

  /**
   * Pengaju cabut permintaan MENUNGGU (semua jenis). Dropping → kredit kembali DRAFT_INPUT.
   */
  @Transactional
  public OtorisasiMutationResponse cabut(Long requestId, UserAccount actor) {
    OtorisasiRequest req = requireRequest(requestId);
    if (!OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Request sudah diputus (status: " + req.getStatus() + ").");
    }
    if (!req.getUserPengajuId().equals(actor.getId()) && !actor.isSa()) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, "Hanya pengaju (atau SA) yang boleh mencabut permintaan otorisasi.");
    }

    req.setStatus(OtorisasiRequestStatus.DIBATALKAN);
    req.setDecidedAt(Instant.now());
    req.touchUpdatedAt();
    requestRepository.save(req);

    // Lepas bukti MENUNGGU_OTOR agar pengaju bisa mengajukan ulang.
    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      tellerReversalService.applyOtorCabut(req);
    } else if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(req.getJenis())) {
      tellerPelunasanService.applyOtorCabut(req);
    }

    OtorisasiMutationResponse response;
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(req.getJenis())) {
      boolean agunan = pengkinianService.isSubjekAgunan(req);
      pengkinianService.discardStagedFiles(req);
      response =
          new OtorisasiMutationResponse(
              agunan
                  ? "Permintaan pengkinian data dicabut. Data agunan tidak berubah."
                  : "Permintaan pengkinian data dicabut. Data nasabah tidak berubah.",
              toRequestResponse(req),
              null);
    } else if (HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(req.getJenis())) {
      boolean convert = persediaanOtorService.isConvert(req);
      boolean mutasi = persediaanOtorService.isMutasi(req);
      persediaanOtorService.discardStaged(req);
      response =
          new OtorisasiMutationResponse(
              convert
                  ? "Permintaan convert Persediaan → Agunan dicabut. Stok tidak berubah."
                  : mutasi
                      ? "Permintaan posting stok Persediaan dicabut. Stok tidak berubah."
                      : "Permintaan pengkinian Persediaan dicabut. Data tidak berubah.",
              toRequestResponse(req),
              null);
    } else {
      LoanContract loan =
          req.getLoanContractId() == null
              ? null
              : loanContractRepository.findById(req.getLoanContractId()).orElse(null);

      if (HakOtorisasiCodes.DROPPING_KREDIT.equals(req.getJenis()) && loan != null) {
        loan.setStatus(LoanContractStatus.DRAFT_INPUT);
        loan.touchUpdatedAt();
        loanContractRepository.save(loan);
        response =
            new OtorisasiMutationResponse(
                "Permintaan otorisasi dicabut. Kredit kembali dapat diedit.",
                toRequestResponse(req),
                loan.getStatus());
      } else {
        response =
            new OtorisasiMutationResponse(
                "Permintaan otorisasi dicabut.",
                toRequestResponse(req),
                loan != null ? loan.getStatus() : null);
      }
    }
    otorisasiEmailService.sendStatusCore(req);
    return response;
  }

  /**
   * Putusan assignee: Setuju / Tolak / Revisi + password login diri.
   * Tolak/Revisi → keterangan wajib. Setuju → keterangan opsional.
   */
  @Transactional
  public OtorisasiMutationResponse putusan(
      Long requestId, String aksiRaw, String password, String keterangan, UserAccount actor) {
    OtorisasiRequest req = requireRequest(requestId);
    if (!OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Request sudah diputus (status: " + req.getStatus() + ").");
    }
    if (!req.getAssigneeUserId().equals(actor.getId())) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, "Hanya assignee yang ditunjuk yang boleh memutus.");
    }
    verifyPassword(actor, password);

    OtorisasiMutationResponse response = applyPutusan(req, aksiRaw, keterangan, actor, false);
    otorisasiEmailService.sendStatusCore(req);
    return attachPrintValidasiIfSetuju(req, aksiRaw, response);
  }

  /**
   * Putusan dari Edge (password sudah diverifikasi di Edge). Race: jika bukan MENUNGGU → conflict
   * (Core-wins ditangani pemanggil).
   */
  @Transactional
  public OtorisasiMutationResponse putusanDariEdge(
      Long requestId, String aksiRaw, String keterangan, Long assigneeUserId) {
    OtorisasiRequest req = requireRequest(requestId);
    if (!OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Request sudah diputus (status: " + req.getStatus() + ").");
    }
    if (!req.getAssigneeUserId().equals(assigneeUserId)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, "Hanya assignee yang ditunjuk yang boleh memutus.");
    }
    UserAccount actor =
        userAccountRepository
            .findById(assigneeUserId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "User assignee tidak ditemukan."));
    OtorisasiMutationResponse response = applyPutusan(req, aksiRaw, keterangan, actor, true);
    otorisasiEmailService.sendStatusEdge(req, null);
    return attachPrintValidasiIfSetuju(req, aksiRaw, response);
  }

  private OtorisasiMutationResponse applyPutusan(
      OtorisasiRequest req,
      String aksiRaw,
      String keterangan,
      UserAccount actor,
      boolean viaEdge) {
    if (viaEdge) {
      req.setViaEdge(true);
      requestRepository.save(req);
    }
    String aksi = aksiRaw == null ? "" : aksiRaw.trim().toUpperCase();
    LoanContract loan =
        req.getLoanContractId() == null
            ? null
            : loanContractRepository.findById(req.getLoanContractId()).orElse(null);
    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(req.getJenis()) && loan == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan.");
    }

    return switch (aksi) {
      case "SETUJU" -> putusanSetuju(req, loan, actor, keterangan);
      case "TOLAK" -> putusanTolak(req, loan, actor, keterangan);
      case "REVISI" -> putusanRevisi(req, loan, actor, keterangan);
      default -> throw new ApiException(
          HttpStatus.BAD_REQUEST, "Aksi tidak dikenal. Gunakan SETUJU / TOLAK / REVISI.");
    };
  }

  private OtorisasiMutationResponse putusanSetuju(
      OtorisasiRequest req, LoanContract loan, UserAccount actor, String keterangan) {
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(req.getJenis())) {
      return putusanSetujuPengkinian(req, actor, keterangan);
    }
    if (HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(req.getJenis())) {
      return putusanSetujuPersediaan(req, actor, keterangan);
    }
    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(req.getJenis())) {
      ppkaService.requireCompleteForDropping();
      jenisBiayaService.requireCompleteForLoanBiaya(loan.getId());
      masterTransaksiService.requireTitipanNasabahCoaId();
    }

    Instant now = Instant.now();
    req.setStatus(OtorisasiRequestStatus.DISETUJUI);
    req.setKeterangan(blankToNull(keterangan));
    req.setDecidedAt(now);
    req.touchUpdatedAt();
    requestRepository.save(req);

    writeSnapshot(req, OtorisasiKeputusan.SETUJU, req.getUserPengajuId(), actor.getId(), blankToNull(keterangan));

    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(req.getJenis())) {
      loan.setStatus(LoanContractStatus.MENUNGGU_OTORISASI_DROPPING);
      if (blankToNull(keterangan) != null) {
        loan.setLastOtorKeterangan(formatKeterangan(actor.getFullName(), "Setuju", keterangan));
      }
      loan.touchUpdatedAt();
      loanContractRepository.save(loan);
      aktivasiHook.onDroppingDisetujui(loan.getId(), req.getId());

      LoanContract aktif = loanContractRepository.findById(loan.getId()).orElse(loan);
      return new OtorisasiMutationResponse(
          "Otorisasi disetujui. Kredit aktif. No. kontrak: "
              + aktif.getNomorKontrak()
              + ", rekening: "
              + aktif.getNomorRekeningKredit()
              + ".",
          toRequestResponse(req),
          aktif.getStatus(),
          aktif.getNomorKontrak(),
          aktif.getNomorRekeningKredit());
    }

    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      String limitJenis = resolveTransaksiLimitJenis(req);
      if (LimitJenisCodes.PENARIKAN.equals(limitJenis)) {
        var withdrawal = tellerPenarikanService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi penarikan disetujui. Penarikan POSTED; saldo titipan diperbarui.",
            toRequestResponse(req),
            loan != null ? loan.getStatus() : null,
            null,
            withdrawal.nomorRekeningKredit());
      }
      if (LimitJenisCodes.PEMINDAHBUKUAN.equals(limitJenis)) {
        var transfer = tellerPemindahbukuanService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi pemindahbukuan disetujui. Transfer POSTED; saldo titipan diperbarui.",
            toRequestResponse(req),
            loan != null ? loan.getStatus() : null,
            null,
            transfer.nomorRekeningSumber());
      }
      if (LimitJenisCodes.PENDAPATAN.equals(limitJenis)) {
        var income = tellerPendapatanService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi pendapatan disetujui. Pendapatan POSTED.",
            toRequestResponse(req),
            loan != null ? loan.getStatus() : null,
            null,
            income.nomorRekeningKredit());
      }
      if (LimitJenisCodes.BIAYA.equals(limitJenis)) {
        var expense = tellerBiayaService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi biaya disetujui. Biaya POSTED.",
            toRequestResponse(req),
            loan != null ? loan.getStatus() : null,
            null,
            expense.nomorRekeningKredit());
      }
      if (LimitJenisCodes.KAS_KASANAH.equals(limitJenis)) {
        var movement = tellerKasKasanahService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi Kas Kasanah disetujui. Transaksi POSTED.",
            toRequestResponse(req),
            loan != null ? loan.getStatus() : null,
            null,
            movement.jenis());
      }
      if (LimitJenisCodes.LEDGER.equals(limitJenis)) {
        var movement = tellerLedgerLokalService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi Ledger Lokal disetujui. Transaksi POSTED.",
            toRequestResponse(req),
            loan != null ? loan.getStatus() : null,
            null,
            movement.kodeTransaksi());
      }
      if (LimitJenisCodes.INVENTARIS.equals(limitJenis)) {
        var inventaris = inventarisService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi Inventaris disetujui. Pair 1 POSTED. Nomor: "
                + inventaris.nomorInventaris()
                + ".",
            toRequestResponse(req),
            null,
            inventaris.nomorInventaris(),
            inventaris.jenis());
      }
      if (LimitJenisCodes.BDD.equals(limitJenis)) {
        bddService.applyOtorSetuju(req);
        return new OtorisasiMutationResponse(
            "Otorisasi BDD disetujui. Pair 1 POSTED.",
            toRequestResponse(req),
            null,
            null,
            "BDD");
      }
      if (!LimitJenisCodes.SETORAN.equals(limitJenis)) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Jenis transaksi belum didukung untuk otorisasi: " + limitJenis + ".");
      }
      var deposit = tellerSetoranService.applyOtorSetuju(req);
      return new OtorisasiMutationResponse(
          "Otorisasi setoran disetujui. Setoran POSTED; saldo titipan diperbarui.",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null,
          null,
          deposit.nomorRekeningKredit());
    }

    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      tellerReversalService.applyOtorSetuju(req);
      return new OtorisasiMutationResponse(
          "Otorisasi reversal disetujui. Transaksi sumber REVERSED.",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null,
          null,
          null);
    }

    if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(req.getJenis())) {
      var payoff = tellerPelunasanService.applyOtorSetuju(req);
      LoanContract lunas =
          loanContractRepository.findById(payoff.loanContractId()).orElse(loan);
      return new OtorisasiMutationResponse(
          "Otorisasi pelunasan disetujui. Kredit lunas (PAID_OFF); saldo titipan dipotong.",
          toRequestResponse(req),
          lunas != null ? lunas.getStatus() : LoanContractStatus.PAID_OFF,
          lunas != null ? lunas.getNomorKontrak() : null,
          payoff.nomorRekeningKredit());
    }

    return new OtorisasiMutationResponse(
        "Otorisasi disetujui.",
        toRequestResponse(req),
        loan != null ? loan.getStatus() : null);
  }

  private OtorisasiMutationResponse putusanTolak(
      OtorisasiRequest req, LoanContract loan, UserAccount actor, String keterangan) {
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(req.getJenis())) {
      return putusanTolakPengkinian(req, actor, keterangan);
    }
    if (HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(req.getJenis())) {
      return putusanTolakPersediaan(req, actor, keterangan);
    }
    String ket = requireKeterangan(keterangan, "Tolak");

    Instant now = Instant.now();
    req.setStatus(OtorisasiRequestStatus.DITOLAK);
    req.setKeterangan(ket);
    req.setDecidedAt(now);
    req.touchUpdatedAt();
    requestRepository.save(req);

    writeSnapshot(req, OtorisasiKeputusan.TOLAK, req.getUserPengajuId(), actor.getId(), ket);

    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(req.getJenis())) {
      loan.setStatus(LoanContractStatus.DITOLAK);
      loan.setLastOtorKeterangan(formatKeterangan(actor.getFullName(), "Tolak", ket));
      loan.touchUpdatedAt();
      loanContractRepository.save(loan);
      return new OtorisasiMutationResponse(
          "Otorisasi ditolak. Kredit berstatus DITOLAK (terminal).",
          toRequestResponse(req),
          loan.getStatus());
    }

    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      String limitJenis = resolveTransaksiLimitJenis(req);
      String label =
          LimitJenisCodes.INVENTARIS.equals(limitJenis)
              ? "Inventaris"
              : LimitJenisCodes.BDD.equals(limitJenis) ? "BDD" : "transaksi";
      return new OtorisasiMutationResponse(
          "Otorisasi " + label + " ditolak. Tidak ada posting.",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null);
    }

    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      tellerReversalService.applyOtorTolak(req);
      return new OtorisasiMutationResponse(
          "Otorisasi reversal ditolak. Transaksi sumber tetap POSTED.",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null);
    }

    if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(req.getJenis())) {
      tellerPelunasanService.applyOtorTolak(req);
      return new OtorisasiMutationResponse(
          "Otorisasi pelunasan ditolak. Kredit tetap ACTIVE.",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null);
    }

    return new OtorisasiMutationResponse(
        "Otorisasi ditolak.",
        toRequestResponse(req),
        loan != null ? loan.getStatus() : null);
  }

  private OtorisasiMutationResponse putusanRevisi(
      OtorisasiRequest req, LoanContract loan, UserAccount actor, String keterangan) {
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(req.getJenis())) {
      return putusanRevisiPengkinian(req, actor, keterangan);
    }
    if (HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(req.getJenis())) {
      return putusanRevisiPersediaan(req, actor, keterangan);
    }
    String ket = requireKeterangan(keterangan, "Revisi");

    Instant now = Instant.now();
    req.setStatus(OtorisasiRequestStatus.REVISI);
    req.setKeterangan(ket);
    req.setDecidedAt(now);
    req.touchUpdatedAt();
    requestRepository.save(req);

    writeSnapshot(req, OtorisasiKeputusan.REVISI, req.getUserPengajuId(), actor.getId(), ket);

    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(req.getJenis())) {
      loan.setStatus(LoanContractStatus.DRAFT_INPUT);
      loan.setLastOtorKeterangan(formatKeterangan(actor.getFullName(), "Revisi", ket));
      loan.touchUpdatedAt();
      loanContractRepository.save(loan);
      return new OtorisasiMutationResponse(
          "Otorisasi minta revisi. Kredit kembali DRAFT_INPUT.",
          toRequestResponse(req),
          loan.getStatus());
    }

    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      return new OtorisasiMutationResponse(
          "Otorisasi minta revisi. Form setoran dapat diajukan ulang.",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null);
    }

    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      tellerReversalService.applyOtorRevisi(req);
      return new OtorisasiMutationResponse(
          "Otorisasi minta revisi. Form reversal dapat diajukan ulang.",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null);
    }

    if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(req.getJenis())) {
      tellerPelunasanService.applyOtorRevisi(req);
      return new OtorisasiMutationResponse(
          "Otorisasi minta revisi. Form pelunasan dapat diajukan ulang (penalty boleh diubah).",
          toRequestResponse(req),
          loan != null ? loan.getStatus() : null);
    }

    return new OtorisasiMutationResponse(
        "Otorisasi minta revisi.",
        toRequestResponse(req),
        loan != null ? loan.getStatus() : null);
  }

  private OtorisasiMutationResponse putusanSetujuPengkinian(
      OtorisasiRequest req, UserAccount actor, String keterangan) {
    if (pengkinianService.isSubjekNasabah(req)) {
      Instant now = Instant.now();
      req.setStatus(OtorisasiRequestStatus.DISETUJUI);
      req.setKeterangan(blankToNull(keterangan));
      req.setDecidedAt(now);
      req.touchUpdatedAt();
      requestRepository.save(req);
      writeSnapshot(
          req, OtorisasiKeputusan.SETUJU, req.getUserPengajuId(), actor.getId(), blankToNull(keterangan));
      pengkinianService.applyNasabah(req);
      return new OtorisasiMutationResponse(
          "Pengkinian data nasabah disetujui. Data nasabah diperbarui.",
          toRequestResponse(req),
          null);
    }
    if (pengkinianService.isSubjekAgunan(req)) {
      Instant now = Instant.now();
      req.setStatus(OtorisasiRequestStatus.DISETUJUI);
      req.setKeterangan(blankToNull(keterangan));
      req.setDecidedAt(now);
      req.touchUpdatedAt();
      requestRepository.save(req);
      writeSnapshot(
          req, OtorisasiKeputusan.SETUJU, req.getUserPengajuId(), actor.getId(), blankToNull(keterangan));
      pengkinianService.applyAgunan(req);
      return new OtorisasiMutationResponse(
          "Pengkinian data agunan disetujui. Data agunan diperbarui.",
          toRequestResponse(req),
          null);
    }
    throw new ApiException(HttpStatus.CONFLICT, "Pengkinian selain nasabah dan agunan belum dapat diproses.");
  }

  private OtorisasiMutationResponse putusanSetujuPersediaan(
      OtorisasiRequest req, UserAccount actor, String keterangan) {
    boolean convert = persediaanOtorService.isConvert(req);
    boolean mutasi = persediaanOtorService.isMutasi(req);
    Instant now = Instant.now();
    req.setStatus(OtorisasiRequestStatus.DISETUJUI);
    req.setKeterangan(blankToNull(keterangan));
    req.setDecidedAt(now);
    req.touchUpdatedAt();
    requestRepository.save(req);
    writeSnapshot(
        req, OtorisasiKeputusan.SETUJU, req.getUserPengajuId(), actor.getId(), blankToNull(keterangan));
    persediaanOtorService.apply(req);
    return new OtorisasiMutationResponse(
        convert
            ? "Convert Persediaan → Agunan disetujui. Jurnal keluar diposting; Agunan COMPLETE dibuat."
            : mutasi
                ? "Posting stok Persediaan disetujui. Jurnal diposting dan stok diperbarui."
                : "Pengkinian Persediaan disetujui. Data dan jurnal Δ harga (bila ada) diterapkan.",
        toRequestResponse(req),
        null);
  }

  private OtorisasiMutationResponse putusanTolakPersediaan(
      OtorisasiRequest req, UserAccount actor, String keterangan) {
    boolean convert = persediaanOtorService.isConvert(req);
    boolean mutasi = persediaanOtorService.isMutasi(req);
    String ket = requireKeterangan(keterangan, "Tolak");
    Instant now = Instant.now();
    req.setStatus(OtorisasiRequestStatus.DITOLAK);
    req.setKeterangan(ket);
    req.setDecidedAt(now);
    req.touchUpdatedAt();
    requestRepository.save(req);
    writeSnapshot(req, OtorisasiKeputusan.TOLAK, req.getUserPengajuId(), actor.getId(), ket);
    persediaanOtorService.discardStaged(req);
    return new OtorisasiMutationResponse(
        convert
            ? "Convert Persediaan → Agunan ditolak. Stok tidak berubah."
            : mutasi
                ? "Posting stok Persediaan ditolak. Stok tidak berubah."
                : "Pengkinian Persediaan ditolak. Data tidak berubah.",
        toRequestResponse(req),
        null);
  }

  private OtorisasiMutationResponse putusanRevisiPersediaan(
      OtorisasiRequest req, UserAccount actor, String keterangan) {
    boolean convert = persediaanOtorService.isConvert(req);
    boolean mutasi = persediaanOtorService.isMutasi(req);
    String ket = requireKeterangan(keterangan, "Revisi");
    Instant now = Instant.now();
    req.setStatus(OtorisasiRequestStatus.REVISI);
    req.setKeterangan(ket);
    req.setDecidedAt(now);
    req.touchUpdatedAt();
    requestRepository.save(req);
    writeSnapshot(req, OtorisasiKeputusan.REVISI, req.getUserPengajuId(), actor.getId(), ket);
    persediaanOtorService.discardStaged(req);
    return new OtorisasiMutationResponse(
        convert
            ? "Convert Persediaan → Agunan diminta revisi. Stok tidak berubah."
            : mutasi
                ? "Posting stok Persediaan diminta revisi. Stok tidak berubah."
                : "Pengkinian Persediaan diminta revisi. Data tidak berubah.",
        toRequestResponse(req),
        null);
  }

  private OtorisasiMutationResponse putusanTolakPengkinian(
      OtorisasiRequest req, UserAccount actor, String keterangan) {
    if (pengkinianService.isSubjekNasabah(req)) {
      String ket = requireKeterangan(keterangan, "Tolak");
      Instant now = Instant.now();
      req.setStatus(OtorisasiRequestStatus.DITOLAK);
      req.setKeterangan(ket);
      req.setDecidedAt(now);
      req.touchUpdatedAt();
      requestRepository.save(req);
      writeSnapshot(req, OtorisasiKeputusan.TOLAK, req.getUserPengajuId(), actor.getId(), ket);
      pengkinianService.discardStagedFiles(req);
      return new OtorisasiMutationResponse(
          "Pengkinian data ditolak. Data nasabah tidak berubah.",
          toRequestResponse(req),
          null);
    }
    if (pengkinianService.isSubjekAgunan(req)) {
      String ket = requireKeterangan(keterangan, "Tolak");
      Instant now = Instant.now();
      req.setStatus(OtorisasiRequestStatus.DITOLAK);
      req.setKeterangan(ket);
      req.setDecidedAt(now);
      req.touchUpdatedAt();
      requestRepository.save(req);
      writeSnapshot(req, OtorisasiKeputusan.TOLAK, req.getUserPengajuId(), actor.getId(), ket);
      pengkinianService.discardStagedFiles(req);
      return new OtorisasiMutationResponse(
          "Pengkinian data ditolak. Data agunan tidak berubah.",
          toRequestResponse(req),
          null);
    }
    throw new ApiException(HttpStatus.CONFLICT, "Pengkinian selain nasabah dan agunan belum dapat diproses.");
  }

  private OtorisasiMutationResponse putusanRevisiPengkinian(
      OtorisasiRequest req, UserAccount actor, String keterangan) {
    if (pengkinianService.isSubjekNasabah(req)) {
      String ket = requireKeterangan(keterangan, "Revisi");
      Instant now = Instant.now();
      req.setStatus(OtorisasiRequestStatus.REVISI);
      req.setKeterangan(ket);
      req.setDecidedAt(now);
      req.touchUpdatedAt();
      requestRepository.save(req);
      writeSnapshot(req, OtorisasiKeputusan.REVISI, req.getUserPengajuId(), actor.getId(), ket);
      pengkinianService.discardStagedFiles(req);
      return new OtorisasiMutationResponse(
          "Pengkinian data diminta revisi. Data nasabah tidak berubah.",
          toRequestResponse(req),
          null);
    }
    if (pengkinianService.isSubjekAgunan(req)) {
      String ket = requireKeterangan(keterangan, "Revisi");
      Instant now = Instant.now();
      req.setStatus(OtorisasiRequestStatus.REVISI);
      req.setKeterangan(ket);
      req.setDecidedAt(now);
      req.touchUpdatedAt();
      requestRepository.save(req);
      writeSnapshot(req, OtorisasiKeputusan.REVISI, req.getUserPengajuId(), actor.getId(), ket);
      pengkinianService.discardStagedFiles(req);
      return new OtorisasiMutationResponse(
          "Pengkinian data diminta revisi. Data agunan tidak berubah.",
          toRequestResponse(req),
          null);
    }
    throw new ApiException(HttpStatus.CONFLICT, "Pengkinian selain nasabah dan agunan belum dapat diproses.");
  }

  /**
   * Header cetak opsional: gagal menyusun tidak membatalkan SETUJU yang sudah memposting jurnal.
   * TOLAK / REVISI / PENGKINIAN_DATA / pengkinian tanpa jurnal → {@code null}.
   */
  private OtorisasiMutationResponse attachPrintValidasiIfSetuju(
      OtorisasiRequest req, String aksiRaw, OtorisasiMutationResponse response) {
    if (response == null) {
      return null;
    }
    String aksi = aksiRaw == null ? "" : aksiRaw.trim().toUpperCase();
    if (!"SETUJU".equals(aksi) || req == null) {
      return response;
    }
    return response.withPrintValidasi(resolvePrintValidasiAfterSetuju(req));
  }

  private PrintValidasiHeader resolvePrintValidasiAfterSetuju(OtorisasiRequest req) {
    if (printValidasiService == null || req == null) {
      return null;
    }
    try {
      return printValidasiService.resolvePostedFromOtorisasi(
          req.getJenis(),
          req.getId(),
          req.getLoanContractId(),
          req.getPersediaanId(),
          persediaanOtorService.isConvert(req),
          persediaanOtorService.isMutasi(req));
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private void writeSnapshot(
      OtorisasiRequest req, String keputusan, Long pengajuId, Long otorId, String catatan) {
    OtorisasiSnapshot snap = new OtorisasiSnapshot();
    snap.setOtorisasiRequestId(req.getId());
    snap.setKeputusan(keputusan);
    snap.setUserPengajuId(pengajuId);
    snap.setUserOtorId(otorId);
    snap.setCatatan(catatan);
    snap.setPayloadJson(
        req.getSnapshotRingkas() != null ? req.getSnapshotRingkas() : "{}");
    snapshotRepository.save(snap);
  }

  private void assertCanView(OtorisasiRequest req, UserAccount me) {
    if (me.isSa()
        || req.getAssigneeUserId().equals(me.getId())
        || req.getUserPengajuId().equals(me.getId())) {
      return;
    }
    throw new ApiException(HttpStatus.FORBIDDEN, "Anda tidak berhak melihat request ini.");
  }

  private OtorisasiRequest requireRequest(Long id) {
    return requestRepository
        .findById(id)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, "Request otorisasi tidak ditemukan."));
  }

  private void verifyPassword(UserAccount user, String password) {
    passwordAuthGuard.requirePassword(
        user,
        password,
        "Password wajib diisi.",
        "Password salah.");
  }

  private String requireKeterangan(String keterangan, String aksi) {
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Keterangan wajib diisi untuk " + aksi + ".");
    }
    return keterangan.trim();
  }

  private static String formatKeterangan(String nama, String aksi, String teks) {
    String n = nama == null || nama.isBlank() ? "-" : nama.trim();
    String t = teks == null ? "" : teks.trim();
    return n + " " + aksi + " " + t;
  }

  /**
   * Snapshot OTOR_TRANSAKSI: {@code limitJenis} membedakan setoran/penarikan/….
   * Kosong (histori lama) → SETORAN.
   */
  private String resolveTransaksiLimitJenis(OtorisasiRequest req) {
    String json = req.getSnapshotRingkas();
    if (json == null || json.isBlank()) {
      return LimitJenisCodes.SETORAN;
    }
    try {
      Map<String, Object> map = objectMapper.readValue(json, new TypeReference<>() {});
      Object v = map.get("limitJenis");
      if (v == null || String.valueOf(v).isBlank()) {
        return LimitJenisCodes.SETORAN;
      }
      String key = String.valueOf(v).trim().toUpperCase();
      if (!LimitJenisCodes.isValid(key) || LimitJenisCodes.REVERSAL.equals(key)) {
        throw new ApiException(
            HttpStatus.CONFLICT, "Snapshot otorisasi transaksi punya limitJenis tidak valid: " + key);
      }
      return key;
    } catch (ApiException ex) {
      throw ex;
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot otorisasi transaksi tidak valid.");
    }
  }

  private static String blankToNull(String s) {
    if (s == null || s.isBlank()) {
      return null;
    }
    return s.trim();
  }

  private OtorisasiListItemResponse toListItem(OtorisasiRequest r) {
    LoanContract loan =
        r.getLoanContractId() == null
            ? null
            : loanContractRepository.findById(r.getLoanContractId()).orElse(null);
    UserAccount pengaju = userAccountRepository.findById(r.getUserPengajuId()).orElse(null);
    UserAccount assignee = userAccountRepository.findById(r.getAssigneeUserId()).orElse(null);
    String ref = loan != null ? loan.getNoReferensiInternal() : null;
    if (ref == null && HakOtorisasiCodes.PENGKINIAN_DATA.equals(r.getJenis())) {
      ref = pengkinianService.listCaption(r);
    }
    if (ref == null && HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(r.getJenis())) {
      ref = persediaanOtorService.listCaption(r);
    }
    return new OtorisasiListItemResponse(
        r.getId(),
        r.getJenis(),
        r.getStatus(),
        r.getJalur(),
        r.getLoanContractId(),
        ref,
        loan != null ? loan.getPlafon() : null,
        r.getUserPengajuId(),
        pengaju != null ? pengaju.getFullName() : null,
        r.getAssigneeUserId(),
        assignee != null ? assignee.getFullName() : null,
        r.getKeterangan(),
        r.getCreatedAt(),
        r.getDecidedAt(),
        r.isViaEdge());
  }

  private OtorisasiDetailResponse toDetail(OtorisasiRequest r, UserAccount me) {
    LoanContract loan =
        r.getLoanContractId() == null
            ? null
            : loanContractRepository.findById(r.getLoanContractId()).orElse(null);
    Debitur debitur =
        loan == null
            ? null
            : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    UserAccount pengaju = userAccountRepository.findById(r.getUserPengajuId()).orElse(null);
    UserAccount assignee = userAccountRepository.findById(r.getAssigneeUserId()).orElse(null);
    List<OtorisasiSnapshotItemResponse> snaps =
        snapshotRepository.findByOtorisasiRequestIdOrderByCreatedAtAsc(r.getId()).stream()
            .map(
                s ->
                    new OtorisasiSnapshotItemResponse(
                        s.getId(),
                        s.getKeputusan(),
                        s.getCatatan(),
                        s.getUserOtorId(),
                        s.getCreatedAt()))
            .toList();

    boolean viewerIsAssignee = me != null && r.getAssigneeUserId().equals(me.getId());
    boolean viewerIsPengaju = me != null && r.getUserPengajuId().equals(me.getId());
    boolean menunggu = OtorisasiRequestStatus.MENUNGGU.equals(r.getStatus());
    boolean canPutus = menunggu && viewerIsAssignee;
    boolean canCabut = menunggu && (viewerIsPengaju || (me != null && me.isSa()));
    OtorisasiJurnalBlockResponse jurnal = jurnalPreviewService.buildForDetail(r);

    String ref = loan != null ? loan.getNoReferensiInternal() : null;
    Long debtorId = loan != null ? loan.getDebtorId() : null;
    String debtorNama = debitur != null ? debitur.getNamaLengkap() : null;
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(r.getJenis()) && loan == null) {
      OtorisasiPengkinianService.ListIdentity idn = pengkinianService.readIdentity(r);
      if (idn != null) {
        if (debtorId == null) {
          debtorId = idn.debiturId();
        }
        if (debtorNama == null || debtorNama.isBlank()) {
          debtorNama = idn.label();
        }
      }
      if (ref == null) {
        ref = pengkinianService.listCaption(r);
      }
    }
    if (ref == null && HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(r.getJenis())) {
      ref = persediaanOtorService.listCaption(r);
    }

    return new OtorisasiDetailResponse(
        r.getId(),
        r.getJenis(),
        r.getStatus(),
        r.getJalur(),
        r.getLoanContractId(),
        ref,
        debtorId,
        debtorNama,
        loan != null ? loan.getPlafon() : null,
        loan != null ? loan.getTenorBulan() : null,
        loan != null ? loan.getSukuBungaFlat() : null,
        loan != null ? loan.getStatus() : null,
        loan != null ? loan.getLastOtorKeterangan() : null,
        r.getSnapshotRingkas(),
        r.getUserPengajuId(),
        pengaju != null ? pengaju.getFullName() : null,
        r.getAssigneeUserId(),
        assignee != null ? assignee.getFullName() : null,
        r.getKeterangan(),
        r.getCreatedAt(),
        r.getDecidedAt(),
        r.isViaEdge(),
        snaps,
        viewerIsAssignee,
        viewerIsPengaju,
        canPutus,
        canCabut,
        buildTimeline(r, pengaju, assignee),
        jurnal);
  }

  private List<OtorisasiTimelineStepResponse> buildTimeline(
      OtorisasiRequest r, UserAccount pengaju, UserAccount assignee) {
    List<OtorisasiTimelineStepResponse> steps = new ArrayList<>();
    String pengajuNama = pengaju != null ? pengaju.getFullName() : null;
    String assigneeNama = assignee != null ? assignee.getFullName() : null;

    steps.add(
        new OtorisasiTimelineStepResponse(
            "DIAJUKAN",
            "Diajukan",
            "DONE",
            r.getCreatedAt(),
            pengajuNama,
            null));

    boolean menunggu = OtorisasiRequestStatus.MENUNGGU.equals(r.getStatus());
    if (menunggu) {
      steps.add(
          new OtorisasiTimelineStepResponse(
              "MENUNGGU",
              "Menunggu Otorisasi",
              "CURRENT",
              null,
              assigneeNama,
              null));
      steps.add(
          new OtorisasiTimelineStepResponse(
              "SELESAI", "Selesai", "WAITING", null, null, null));
      return steps;
    }

    steps.add(
        new OtorisasiTimelineStepResponse(
            "MENUNGGU",
            "Menunggu Otorisasi",
            "DONE",
            r.getCreatedAt(),
            assigneeNama,
            null));

    String selesaiLabel =
        switch (r.getStatus()) {
          case OtorisasiRequestStatus.DISETUJUI -> "Disetujui";
          case OtorisasiRequestStatus.DITOLAK -> "Ditolak";
          case OtorisasiRequestStatus.REVISI -> "Revisi";
          case OtorisasiRequestStatus.DIBATALKAN -> "Dibatalkan";
          default -> "Selesai";
        };
    steps.add(
        new OtorisasiTimelineStepResponse(
            "SELESAI",
            selesaiLabel,
            "DONE",
            r.getDecidedAt(),
            OtorisasiRequestStatus.DIBATALKAN.equals(r.getStatus()) ? pengajuNama : assigneeNama,
            r.getKeterangan()));
    return steps;
  }

  private OtorisasiRequestResponse toRequestResponse(OtorisasiRequest r) {
    return new OtorisasiRequestResponse(
        r.getId(),
        r.getJenis(),
        r.getStatus(),
        r.getJalur(),
        r.getLoanContractId(),
        r.getUserPengajuId(),
        r.getAssigneeUserId(),
        r.getKeterangan(),
        r.getCreatedAt(),
        r.getDecidedAt(),
        r.isViaEdge());
  }
}
