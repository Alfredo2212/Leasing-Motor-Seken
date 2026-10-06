package com.motokredit.pembukuan.bdd.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.bdd.web.dto.BddPreviewRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transaksi BDD — Phase 2: dry-run preview + opsi COA. Persist/otorisasi menyusul. */
@Service
public class TransaksiBddService {

  private final AmorFlatTransaksiSupport amorSupport;

  public TransaksiBddService(AmorFlatTransaksiSupport amorSupport) {
    this.amorSupport = amorSupport;
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPair1DebetOptions() {
    return amorSupport.listPair1DebetOptions(MasterPembukuanJenis.BDD);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listFreeLeafOptions() {
    return amorSupport.listFreeLeafOptions();
  }

  @Transactional(readOnly = true)
  public AmorFlatPreviewResponse preview(BddPreviewRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request preview wajib diisi.");
    }
    return amorSupport.preview(
        MasterPembukuanJenis.BDD,
        request.keterangan(),
        request.nominal(),
        request.jangkaWaktuBulan(),
        request.amorMulai(),
        request.coaPair1DebetId(),
        request.coaPair1KreditId(),
        request.coaPair2DebetId());
  }
}
