package com.motokredit.master.transaksi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.transaksi.web.dto.CreateKasKasanahDenominasiRequest;
import com.motokredit.master.transaksi.web.dto.MasterDenominasiCabangOptionResponse;
import com.motokredit.master.transaksi.web.dto.MasterKasKasanahDenominasiStateResponse;
import com.motokredit.master.transaksi.web.dto.SetKasKasanahDenominasiItemRequest;
import com.motokredit.master.transaksi.web.dto.SetKasKasanahDenominasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.KasKasanahDenominasiStok;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.KasKasanahDenominasiStokRepository;
import com.motokredit.transaksi.service.KasKasanahDenominasiStokService;
import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master Transaksi → tab Denominasi. Pecahan global; qty dan Set Denominasi per cabang. Recount
 * tidak mengubah GL.
 */
@Service
public class MasterKasKasanahDenominasiService {

  public static final String MSG_PENDING_OTOR =
      "Cabang ini memiliki otorisasi Kas Kasanah yang masih menunggu. Qty denominasi tidak dapat diubah.";

  public static final String MSG_HAPUS_QTY_ADA =
      "Pecahan tidak dapat dihapus karena masih ada qty di salah satu cabang.";

  public static final String MSG_NILAI_TIDAK_VALID =
      "Nilai pecahan harus bilangan bulat lebih dari 0.";

  public static final String MSG_NILAI_SUDAH_ADA = "Nilai pecahan sudah ada.";

  public static final String MSG_CABANG_000 =
      "Cabang 000 tidak dapat dipilih di Master Denominasi.";

  public static final String MSG_CABANG_TIDAK_VALID =
      "Cabang harus unit aktif yang sudah ber-nama.";

  public static final String MSG_QTY_TIDAK_VALID = "Qty denominasi tidak boleh negatif.";

  public static final String MSG_QTY_WAJIB = "Qty setiap pecahan wajib diisi.";

  public static final String MSG_PECAHAN_TIDAK_DITEMUKAN = "Pecahan denominasi tidak ditemukan.";

  private final KasKasanahDenominasiRepository denominasiRepository;
  private final KasKasanahDenominasiStokRepository stokRepository;
  private final KasKasanahDenominasiStokService stokService;
  private final MasterCabangService masterCabangService;
  private final OtorisasiRequestRepository otorisasiRequestRepository;
  private final UserAccountRepository userAccountRepository;
  private final ObjectMapper objectMapper;

  public MasterKasKasanahDenominasiService(
      KasKasanahDenominasiRepository denominasiRepository,
      KasKasanahDenominasiStokRepository stokRepository,
      KasKasanahDenominasiStokService stokService,
      MasterCabangService masterCabangService,
      OtorisasiRequestRepository otorisasiRequestRepository,
      UserAccountRepository userAccountRepository,
      ObjectMapper objectMapper) {
    this.denominasiRepository = denominasiRepository;
    this.stokRepository = stokRepository;
    this.stokService = stokService;
    this.masterCabangService = masterCabangService;
    this.otorisasiRequestRepository = otorisasiRequestRepository;
    this.userAccountRepository = userAccountRepository;
    this.objectMapper = objectMapper;
  }

  @Transactional(readOnly = true)
  public List<MasterDenominasiCabangOptionResponse> listCabangPicker() {
    return masterCabangService.listAktifBerNama().stream()
        .filter(c -> c.getKodeCabang() != null && !"000".equals(c.getKodeCabang()))
        .map(c -> new MasterDenominasiCabangOptionResponse(c.getKodeCabang(), c.getNama()))
        .toList();
  }

  @Transactional(readOnly = true)
  public MasterKasKasanahDenominasiStateResponse getState(String kodeCabang) {
    String kode = requireCabangPicker(kodeCabang);
    return buildState(kode);
  }

  @Transactional
  public KasKasanahDenominasiQtyResponse tambahPecahan(CreateKasKasanahDenominasiRequest request) {
    if (request == null || request.nilai() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NILAI_TIDAK_VALID);
    }
    int nilai = request.nilai();
    if (nilai <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NILAI_TIDAK_VALID);
    }
    if (denominasiRepository.existsByNilai(nilai)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NILAI_SUDAH_ADA);
    }
    KasKasanahDenominasi row = new KasKasanahDenominasi();
    row.setNilai(nilai);
    KasKasanahDenominasi saved = denominasiRepository.save(row);
    return new KasKasanahDenominasiQtyResponse(saved.getId(), saved.getNilai(), 0);
  }

  @Transactional
  public void hapusPecahan(Long denominasiId) {
    KasKasanahDenominasi row = requirePecahan(denominasiId);
    if (stokRepository.existsByDenominasiIdAndQtyGreaterThan(row.getId(), 0)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_HAPUS_QTY_ADA);
    }
    stokRepository.deleteByDenominasiId(row.getId());
    denominasiRepository.delete(row);
  }

  @Transactional
  public MasterKasKasanahDenominasiStateResponse setDenominasi(
      SetKasKasanahDenominasiRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Set Denominasi wajib diisi.");
    }
    String kode = requireCabangPicker(request.kodeCabang());
    requireTidakPending(kode);

    List<KasKasanahDenominasi> pecahan = denominasiRepository.findAllByOrderByNilaiDesc();
    Map<Long, Integer> qtyById = parseQtyItems(request.items(), pecahan);

    BigDecimal total = BigDecimal.ZERO;
    for (KasKasanahDenominasi row : pecahan) {
      int qty = qtyById.get(row.getId());
      total = total.add(BigDecimal.valueOf(row.getNilai()).multiply(BigDecimal.valueOf(qty)));
    }
    BigDecimal saldo = stokService.saldoGlKasKasanahCabang(kode);
    if (total.compareTo(saldo) != 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, KasKasanahDenominasiStokService.MSG_STOK_TIDAK_KLOP);
    }

    for (KasKasanahDenominasi row : pecahan) {
      upsertQty(kode, row.getId(), qtyById.get(row.getId()));
    }
    return buildState(kode);
  }

  private MasterKasKasanahDenominasiStateResponse buildState(String kodeCabang) {
    return new MasterKasKasanahDenominasiStateResponse(
        kodeCabang,
        stokService.saldoGlKasKasanahCabang(kodeCabang),
        adaPendingOtorKasKasanah(kodeCabang),
        stokService.bacaQtyCabang(kodeCabang));
  }

  private Map<Long, Integer> parseQtyItems(
      List<SetKasKasanahDenominasiItemRequest> items, List<KasKasanahDenominasi> pecahan) {
    Map<Long, Integer> qtyById = new HashMap<>();
    if (pecahan.isEmpty()) {
      if (items != null) {
        for (SetKasKasanahDenominasiItemRequest item : items) {
          if (item != null && item.denominasiId() != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, MSG_PECAHAN_TIDAK_DITEMUKAN);
          }
        }
      }
      return qtyById;
    }
    if (items == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_WAJIB);
    }
    Set<Long> expected = new HashSet<>();
    for (KasKasanahDenominasi row : pecahan) {
      expected.add(row.getId());
    }
    for (SetKasKasanahDenominasiItemRequest item : items) {
      if (item == null || item.denominasiId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_WAJIB);
      }
      if (!expected.contains(item.denominasiId())) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_PECAHAN_TIDAK_DITEMUKAN);
      }
      if (qtyById.containsKey(item.denominasiId())) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_WAJIB);
      }
      if (item.qty() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_WAJIB);
      }
      if (item.qty() < 0) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_TIDAK_VALID);
      }
      qtyById.put(item.denominasiId(), item.qty());
    }
    if (qtyById.size() != expected.size()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_WAJIB);
    }
    return qtyById;
  }

  private void upsertQty(String kodeCabang, Long denominasiId, int qty) {
    KasKasanahDenominasiStok row =
        stokRepository
            .findByKodeCabangAndDenominasiId(kodeCabang, denominasiId)
            .orElseGet(KasKasanahDenominasiStok::new);
    row.setKodeCabang(kodeCabang);
    row.setDenominasiId(denominasiId);
    row.setQty(qty);
    row.touchUpdatedAt();
    stokRepository.save(row);
  }

  private void requireTidakPending(String kodeCabang) {
    if (adaPendingOtorKasKasanah(kodeCabang)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PENDING_OTOR);
    }
  }

  /** True jika ada OTOR_TRANSAKSI Kas Kasanah berstatus MENUNGGU dari pengaju home cabang ini. */
  public boolean adaPendingOtorKasKasanah(String kodeCabang) {
    List<OtorisasiRequest> pending =
        otorisasiRequestRepository.findByJenisAndStatus(
            HakOtorisasiCodes.OTOR_TRANSAKSI, OtorisasiRequestStatus.MENUNGGU);
    for (OtorisasiRequest req : pending) {
      if (!isKasKasanahSnapshot(req.getSnapshotRingkas())) {
        continue;
      }
      if (kodeCabang.equals(homeCabangPengaju(req.getUserPengajuId()))) {
        return true;
      }
    }
    return false;
  }

  private boolean isKasKasanahSnapshot(String json) {
    if (json == null || json.isBlank()) {
      return false;
    }
    try {
      JsonNode node = objectMapper.readTree(json);
      return LimitJenisCodes.KAS_KASANAH.equals(node.path("limitJenis").asText(null));
    } catch (Exception ex) {
      return false;
    }
  }

  private String homeCabangPengaju(Long userId) {
    if (userId == null) {
      return MasterCabangService.KODE_PUSAT;
    }
    UserAccount user = userAccountRepository.findById(userId).orElse(null);
    if (user == null || user.getHomeBranch() == null || user.getHomeBranch().isBlank()) {
      return MasterCabangService.KODE_PUSAT;
    }
    return user.getHomeBranch().trim();
  }

  private String requireCabangPicker(String kodeCabang) {
    if (kodeCabang == null || kodeCabang.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang wajib diisi.");
    }
    String kode = kodeCabang.trim();
    if ("000".equals(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_CABANG_000);
    }
    MasterCabang row;
    try {
      row = masterCabangService.require(kode);
    } catch (ApiException ex) {
      throw ex;
    }
    boolean named = row.getNama() != null && !row.getNama().isBlank();
    if (!row.isAktif() || !named) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_CABANG_TIDAK_VALID);
    }
    return row.getKodeCabang();
  }

  private KasKasanahDenominasi requirePecahan(Long denominasiId) {
    if (denominasiId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_PECAHAN_TIDAK_DITEMUKAN);
    }
    return denominasiRepository
        .findById(denominasiId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, MSG_PECAHAN_TIDAK_DITEMUKAN));
  }
}
