package com.motokredit.accounting.service;

import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContract;
import org.springframework.stereotype.Component;

/**
 * Format keterangan sistem jurnal yang menyertakan identitas debitur.
 *
 * <p>Contoh: {@code a/n BUDI SANTOSO (00001/1234567890)}, {@code kredit a/n BUDI SANTOSO
 * (00001/1234567890)}.
 */
@Component
public class JurnalKeteranganHelper {

  private final DebiturRepository debiturRepository;

  public JurnalKeteranganHelper(DebiturRepository debiturRepository) {
    this.debiturRepository = debiturRepository;
  }

  /** Contoh: {@code a/n BUDI SANTOSO (00001/1234567890)} */
  public String anDebitur(LoanContract loan) {
    DebiturParts p = resolve(loan);
    return "a/n " + p.nama + " (" + p.cif + "/" + p.norek + ")";
  }

  /** Contoh: {@code kredit a/n BUDI SANTOSO (00001/1234567890)} */
  public String kreditAnDebitur(LoanContract loan) {
    DebiturParts p = resolve(loan);
    return "kredit a/n " + p.nama + " (" + p.cif + "/" + p.norek + ")";
  }

  private DebiturParts resolve(LoanContract loan) {
    Debitur d =
        loan == null || loan.getDebtorId() == null
            ? null
            : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    String nama =
        d != null && d.getNamaLengkap() != null && !d.getNamaLengkap().isBlank()
            ? d.getNamaLengkap().trim()
            : "-";
    String cif =
        d != null && d.getCif() != null && !d.getCif().isBlank() ? d.getCif().trim() : "-";
    String norek =
        loan != null
                && loan.getNomorRekeningKredit() != null
                && !loan.getNomorRekeningKredit().isBlank()
            ? loan.getNomorRekeningKredit().trim()
            : "-";
    return new DebiturParts(nama, cif, norek);
  }

  private record DebiturParts(String nama, String cif, String norek) {}
}
