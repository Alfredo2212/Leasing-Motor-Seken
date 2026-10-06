package com.motokredit.pembukuan.inventaris.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.inventaris.domain.InventarisJenis;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisPreviewRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transaksi Inventaris — Phase 2: dry-run preview + opsi COA. Persist/otorisasi menyusul.
 */
@Service
public class TransaksiInventarisService {

  private final AmorFlatTransaksiSupport amorSupport;

  public TransaksiInventarisService(AmorFlatTransaksiSupport amorSupport) {
    this.amorSupport = amorSupport;
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPair1DebetOptions(String jenisRaw) {
    InventarisJenis jenis = InventarisJenis.fromCode(jenisRaw);
    return amorSupport.listPair1DebetOptions(jenis.toMasterJenis());
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listFreeLeafOptions() {
    return amorSupport.listFreeLeafOptions();
  }

  @Transactional(readOnly = true)
  public AmorFlatPreviewResponse preview(InventarisPreviewRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request preview wajib diisi.");
    }
    InventarisJenis jenis = InventarisJenis.fromCode(request.jenis());
    return amorSupport.preview(
        jenis.toMasterJenis(),
        request.keterangan(),
        request.nominal(),
        request.jangkaWaktuBulan(),
        request.amorMulai(),
        request.coaPair1DebetId(),
        request.coaPair1KreditId(),
        request.coaPair2DebetId());
  }
}
