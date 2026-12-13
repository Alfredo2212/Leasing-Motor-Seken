package com.motokredit.otorisasi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalAttributionHelper;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.service.DroppingAktivasiService;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.web.dto.OtorisasiJurnalBlockResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiJurnalLineResponse;
import com.motokredit.pembukuan.bdd.service.TransaksiBddService;
import com.motokredit.pembukuan.inventaris.service.TransaksiInventarisService;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.transaksi.service.TransaksiBiayaService;
import com.motokredit.transaksi.service.TransaksiKasKasanahService;
import com.motokredit.transaksi.service.TransaksiLedgerLokalService;
import com.motokredit.transaksi.service.TransaksiPelunasanService;
import com.motokredit.transaksi.service.TransaksiPemindahbukuanService;
import com.motokredit.transaksi.service.TransaksiPenarikanService;
import com.motokredit.transaksi.service.TransaksiPendapatanService;
import com.motokredit.transaksi.service.TransaksiReversalService;
import com.motokredit.transaksi.service.TransaksiSetoranService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dry-run / blok jurnal untuk detail otorisasi.
 *
 * <p>Dipilih extend {@code GET /api/otorisasi/{id}} (bukan endpoint sibling) agar auth/menu +
 * assertCanView detail dipakai ulang tanpa duplikasi. Soft-fail: gagal bangun preview → {@code
 * available=false} + pesan Indonesia; HTTP detail tetap 200.
 *
 * <p>MENUNGGU → mode {@code PREVIEW} (dry-run). Status lain → {@link
 * OtorisasiJurnalActualService} ({@code ACTUAL} jika DISETUJUI + jurnal ada, selainnya {@code
 * NONE}).
 */
@Service
public class OtorisasiJurnalPreviewService {

  private final DroppingAktivasiService droppingAktivasiService;
  private final TransaksiSetoranService setoranService;
  private final TransaksiPenarikanService penarikanService;
  private final TransaksiPemindahbukuanService pemindahbukuanService;
  private final TransaksiPendapatanService pendapatanService;
  private final TransaksiBiayaService biayaService;
  private final TransaksiKasKasanahService kasKasanahService;
  private final TransaksiLedgerLokalService ledgerLokalService;
  private final TransaksiInventarisService inventarisService;
  private final TransaksiBddService bddService;
  private final TransaksiReversalService reversalService;
  private final TransaksiPelunasanService pelunasanService;
  private final OtorisasiJurnalActualService jurnalActualService;
  private final UserAccountRepository userAccountRepository;
  private final ObjectMapper objectMapper;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final TransaksiPersediaanRepository persediaanRepository;

  public OtorisasiJurnalPreviewService(
      DroppingAktivasiService droppingAktivasiService,
      TransaksiSetoranService setoranService,
      TransaksiPenarikanService penarikanService,
      TransaksiPemindahbukuanService pemindahbukuanService,
      TransaksiPendapatanService pendapatanService,
      TransaksiBiayaService biayaService,
      TransaksiKasKasanahService kasKasanahService,
      TransaksiLedgerLokalService ledgerLokalService,
      TransaksiInventarisService inventarisService,
      TransaksiBddService bddService,
      TransaksiReversalService reversalService,
      TransaksiPelunasanService pelunasanService,
      OtorisasiJurnalActualService jurnalActualService,
      UserAccountRepository userAccountRepository,
      ObjectMapper objectMapper,
      JurnalPreviewHelper jurnalPreviewHelper,
      CabangTrxJurnalService cabangTrxJurnalService,
      TransaksiPersediaanRepository persediaanRepository) {
    this.droppingAktivasiService = droppingAktivasiService;
    this.setoranService = setoranService;
    this.penarikanService = penarikanService;
    this.pemindahbukuanService = pemindahbukuanService;
    this.pendapatanService = pendapatanService;
    this.biayaService = biayaService;
    this.kasKasanahService = kasKasanahService;
    this.ledgerLokalService = ledgerLokalService;
    this.inventarisService = inventarisService;
    this.bddService = bddService;
    this.reversalService = reversalService;
    this.pelunasanService = pelunasanService;
    this.jurnalActualService = jurnalActualService;
    this.userAccountRepository = userAccountRepository;
    this.objectMapper = objectMapper;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.persediaanRepository = persediaanRepository;
  }

  @Transactional(readOnly = true)
  public OtorisasiJurnalBlockResponse buildForDetail(OtorisasiRequest req) {
    if (req == null) {
      return OtorisasiJurnalBlockResponse.none("Request otorisasi tidak valid.");
    }
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(req.getJenis())) {
      return OtorisasiJurnalBlockResponse.none("Pengkinian data tidak menghasilkan jurnal.");
    }
    if (HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(req.getJenis())
        && OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
      return previewPersediaan(req);
    }
    if (!OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
      return jurnalActualService.buildForDetail(req);
    }
    try {
      return toPreviewBlock(req, buildPreviewLines(req));
    } catch (ApiException ex) {
      String msg = ex.getMessage();
      if (msg == null || msg.isBlank()) {
        msg = "Preview jurnal tidak dapat dibangun.";
      }
      return OtorisasiJurnalBlockResponse.previewUnavailable(msg);
    } catch (RuntimeException ex) {
      String msg = ex.getMessage();
      if (msg == null || msg.isBlank()) {
        msg = "Preview jurnal gagal dibangun karena data tidak lengkap.";
      }
      return OtorisasiJurnalBlockResponse.previewUnavailable(msg);
    }
  }

  /**
   * MENUNGGU Persediaan: pasangan Dr/Cr seperti mutasi Ledger. Pengkinian tanpa Δ harga tetap
   * {@code NONE}.
   */
  private OtorisasiJurnalBlockResponse previewPersediaan(OtorisasiRequest req) {
    try {
      if (req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
        return OtorisasiJurnalBlockResponse.previewUnavailable(
            "Snapshot otorisasi Persediaan tidak valid.");
      }
      Map<String, Object> map =
          objectMapper.readValue(req.getSnapshotRingkas(), new TypeReference<>() {});
      PersediaanJurnalPreviewPlan.Outcome outcome =
          PersediaanJurnalPreviewPlan.fromSnapshot(map, mutasiKeterangan(map));
      if (!outcome.hasPair()) {
        String message = outcome.noneMessage();
        return OtorisasiJurnalBlockResponse.none(
            message == null || message.isBlank()
                ? PersediaanJurnalPreviewPlan.NONE_TANPA_DELTA
                : message);
      }
      PersediaanJurnalPreviewPlan.Pair pair = outcome.pair();
      if ("PERSEDIAAN_CONVERT".equals(String.valueOf(map.get("subjek")))
          && PersediaanJurnalPreviewPlan.toLong(map.get("coaTitipanId")) != null) {
        String home = textCabang(map.get("kodeCabangPersediaan"));
        String norek = textCabang(map.get("kodeCabangNorek"));
        if (home != null && norek != null) {
          List<JurnalService.MultiLineSpec> lines =
              cabangTrxJurnalService.buildPenarikanLines(
                  home,
                  norek,
                  pair.kreditId(),
                  pair.debetId(),
                  pair.nominal(),
                  pair.keteranganSistem(),
                  pair.keteranganUser());
          return toPreviewBlock(
              req,
              jurnalPreviewHelper.fromMulti(
                  lines, pair.eventType(), PersediaanJurnalPreviewPlan.GROUP_KEY));
        }
      }
      return toPreviewBlock(
          req,
          jurnalPreviewHelper.fromPair(
              pair.debetId(),
              pair.kreditId(),
              pair.nominal(),
              pair.keteranganSistem(),
              pair.keteranganUser(),
              pair.eventType(),
              PersediaanJurnalPreviewPlan.GROUP_KEY,
              false,
              persediaanPreviewCabang(map)));
    } catch (ApiException ex) {
      String msg = ex.getMessage();
      if (msg == null || msg.isBlank()) {
        msg = "Preview jurnal tidak dapat dibangun.";
      }
      return OtorisasiJurnalBlockResponse.previewUnavailable(msg);
    } catch (Exception ex) {
      return OtorisasiJurnalBlockResponse.previewUnavailable(
          "Preview jurnal gagal dibangun karena data tidak lengkap.");
    }
  }

  private static String textCabang(Object raw) {
    if (raw == null) {
      return null;
    }
    String text = String.valueOf(raw).trim();
    return text.isEmpty() ? null : text;
  }

  /** Tag cabang stok: snapshot bila ada, selain itu cabang baris persediaan yang akan diposting. */
  private String persediaanPreviewCabang(Map<String, Object> map) {
    String tagged = textCabang(map.get("kodeCabangPersediaan"));
    if (tagged != null) {
      return tagged;
    }
    Long persediaanId = PersediaanJurnalPreviewPlan.toLong(map.get("persediaanId"));
    if (persediaanId == null) {
      return null;
    }
    return persediaanRepository
        .findById(persediaanId)
        .map(TransaksiPersediaan::getKodeCabang)
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .orElse(null);
  }

  private String mutasiKeterangan(Map<String, Object> map) {
    if (!"PERSEDIAAN_MUTASI".equals(String.valueOf(map.get("subjek")))) {
      return null;
    }
    Long id = PersediaanJurnalPreviewPlan.toLong(map.get("persediaanId"));
    if (id == null) {
      return null;
    }
    return persediaanRepository.findById(id).map(TransaksiPersediaan::getKeterangan).orElse(null);
  }

  /** PREVIEW: User = pengaju, Otor = assignee (kandidat otor). */
  private OtorisasiJurnalBlockResponse toPreviewBlock(
      OtorisasiRequest req, List<JurnalPreviewHelper.PreviewLine> drafts) {
    if (drafts == null || drafts.isEmpty()) {
      return OtorisasiJurnalBlockResponse.previewUnavailable(
          "Tidak ada baris jurnal yang dapat di-preview untuk permintaan ini.");
    }
    Long createdByUserId = req.getUserPengajuId();
    Long authorizedByUserId = req.getAssigneeUserId();
    Map<Long, String> usernameById = loadUsernames(createdByUserId, authorizedByUserId);
    return OtorisasiJurnalBlockResponse.preview(
        toResponseLines(drafts),
        createdByUserId,
        JurnalAttributionHelper.createdByUsername(createdByUserId, usernameById),
        authorizedByUserId,
        JurnalAttributionHelper.authorizedByUsername(
            createdByUserId, authorizedByUserId, usernameById));
  }

  private List<JurnalPreviewHelper.PreviewLine> buildPreviewLines(OtorisasiRequest req) {
    String jenis = req.getJenis() == null ? "" : req.getJenis().trim();
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(jenis)
        || HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(jenis)) {
      return List.of();
    }
    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(jenis)) {
      if (req.getLoanContractId() == null) {
        throw new ApiException(
            HttpStatus.CONFLICT, "Kredit tidak terhubung ke permintaan otorisasi dropping.");
      }
      return droppingAktivasiService.previewJurnalAktivasi(
          req.getLoanContractId(), req.getUserPengajuId());
    }
    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(jenis)) {
      return buildOtorTransaksiPreview(req);
    }
    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(jenis)) {
      return reversalService.previewJurnalFromOtor(req);
    }
    if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(jenis)) {
      return pelunasanService.previewJurnalFromOtor(req);
    }
    throw new ApiException(
        HttpStatus.CONFLICT, "Jenis otorisasi belum didukung untuk preview jurnal: " + jenis + ".");
  }

  private List<JurnalPreviewHelper.PreviewLine> buildOtorTransaksiPreview(OtorisasiRequest req) {
    String limitJenis = resolveTransaksiLimitJenis(req);
    return switch (limitJenis) {
      case LimitJenisCodes.PENARIKAN -> penarikanService.previewJurnalFromOtor(req);
      case LimitJenisCodes.PEMINDAHBUKUAN -> pemindahbukuanService.previewJurnalFromOtor(req);
      case LimitJenisCodes.PENDAPATAN -> pendapatanService.previewJurnalFromOtor(req);
      case LimitJenisCodes.BIAYA -> biayaService.previewJurnalFromOtor(req);
      case LimitJenisCodes.KAS_KASANAH -> kasKasanahService.previewJurnalFromOtor(req);
      case LimitJenisCodes.LEDGER -> ledgerLokalService.previewJurnalFromOtor(req);
      case LimitJenisCodes.INVENTARIS -> inventarisService.previewJurnalFromOtor(req);
      case LimitJenisCodes.BDD -> bddService.previewJurnalFromOtor(req);
      case LimitJenisCodes.SETORAN -> setoranService.previewJurnalFromOtor(req);
      default -> throw new ApiException(
          HttpStatus.CONFLICT,
          "Jenis transaksi belum didukung untuk preview jurnal: " + limitJenis + ".");
    };
  }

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
            HttpStatus.CONFLICT,
            "Snapshot otorisasi transaksi punya limitJenis tidak valid: " + key);
      }
      return key;
    } catch (ApiException ex) {
      throw ex;
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot otorisasi transaksi tidak valid.");
    }
  }

  private Map<Long, String> loadUsernames(Long createdByUserId, Long authorizedByUserId) {
    Set<Long> ids = new HashSet<>();
    if (createdByUserId != null) {
      ids.add(createdByUserId);
    }
    if (authorizedByUserId != null) {
      ids.add(authorizedByUserId);
    }
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, String> out = new HashMap<>();
    for (UserAccount u : userAccountRepository.findAllById(ids)) {
      if (u.getId() != null && u.getUsername() != null && !u.getUsername().isBlank()) {
        out.put(u.getId(), u.getUsername().trim());
      }
    }
    return out;
  }

  private static List<OtorisasiJurnalLineResponse> toResponseLines(
      List<JurnalPreviewHelper.PreviewLine> drafts) {
    List<OtorisasiJurnalLineResponse> out = new ArrayList<>(drafts.size());
    for (JurnalPreviewHelper.PreviewLine d : drafts) {
      BigDecimal debit =
          JournalLine.SIDE_DEBET.equals(d.side()) ? d.nominal() : BigDecimal.ZERO.setScale(2);
      BigDecimal kredit =
          JournalLine.SIDE_KREDIT.equals(d.side()) ? d.nominal() : BigDecimal.ZERO.setScale(2);
      out.add(
          new OtorisasiJurnalLineResponse(
              d.coaId(),
              d.coaKode(),
              d.coaNama(),
              d.side(),
              debit,
              kredit,
              d.nominal(),
              d.keteranganSistem(),
              d.keteranganUser(),
              d.eventType(),
              d.groupKey(),
              d.kodeCabang()));
    }
    return out;
  }
}
