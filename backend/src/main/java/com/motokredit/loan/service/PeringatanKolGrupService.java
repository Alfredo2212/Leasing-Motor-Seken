package com.motokredit.loan.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.web.dto.PeringatanKolGrupResponse;
import com.motokredit.master.parameter.domain.PeringatanKreditSettings;
import com.motokredit.master.parameter.repo.PeringatanKreditSettingsRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Peringatan KOL grup sebelum dropping. KOL yang ditampilkan = KOL CIF yang sudah dipakai sistem:
 * MAX({@code kol_saat_ini}) antar kontrak ACTIVE debitur yang sama, selain kontrak yang sedang
 * dicek. {@code kol_saat_ini} kosong dihitung 1, sama seperti saat aktivasi. Tidak menulis data
 * dan tidak menolak dropping.
 */
@Service
public class PeringatanKolGrupService {

  private static final short PERINGATAN_KREDIT_ID = 1;
  private static final short KOL_LANCAR = 1;

  private final LoanContractRepository loanContractRepository;
  private final DebiturRepository debiturRepository;
  private final PeringatanKreditSettingsRepository peringatanKreditRepo;

  public PeringatanKolGrupService(
      LoanContractRepository loanContractRepository,
      DebiturRepository debiturRepository,
      PeringatanKreditSettingsRepository peringatanKreditRepo) {
    this.loanContractRepository = loanContractRepository;
    this.debiturRepository = debiturRepository;
    this.peringatanKreditRepo = peringatanKreditRepo;
  }

  @Transactional(readOnly = true)
  public PeringatanKolGrupResponse cek(Long loanId) {
    LoanContract loan =
        loanContractRepository
            .findById(loanId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));

    Debitur debitur =
        loan.getDebtorId() == null
            ? null
            : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    String cif = debitur == null ? null : teks(debitur.getCif());
    String nama = debitur == null ? null : teks(debitur.getNamaLengkap());

    Short kol = kolCifAktifLain(loan);
    boolean perlu = peringatanKolGrupAktif() && kol != null && kol.shortValue() != KOL_LANCAR;
    return new PeringatanKolGrupResponse(perlu, kol, cif, nama);
  }

  /**
   * Null jika debitur tidak punya kontrak ACTIVE lain. Ada kontrak ACTIVE → nilai tertinggi,
   * termasuk 1.
   */
  private Short kolCifAktifLain(LoanContract loan) {
    if (loan.getDebtorId() == null) {
      return null;
    }
    List<LoanContract> milikDebitur =
        loanContractRepository.findByDebtorIdOrderByIdAsc(loan.getDebtorId());
    Short max = null;
    for (LoanContract row : milikDebitur) {
      if (row.getId() != null && row.getId().equals(loan.getId())) {
        continue;
      }
      if (!LoanContractStatus.ACTIVE.equals(row.getStatus())) {
        continue;
      }
      short nilai = row.getKolSaatIni() != null ? row.getKolSaatIni() : KOL_LANCAR;
      if (max == null || nilai > max) {
        max = nilai;
      }
    }
    return max;
  }

  /** Baris pengaturan belum ada: sakelar dianggap nyala (default produk ON). */
  private boolean peringatanKolGrupAktif() {
    return peringatanKreditRepo
        .findById(PERINGATAN_KREDIT_ID)
        .map(PeringatanKreditSettings::isPeringatanKolGrup)
        .orElse(true);
  }

  private static String teks(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
