package com.motokredit.loan.repo;

import com.motokredit.loan.domain.ActivationStubJournal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivationStubJournalRepository
    extends JpaRepository<ActivationStubJournal, Long> {

  List<ActivationStubJournal> findByLoanContractIdOrderByIdAsc(Long loanContractId);

  List<ActivationStubJournal> findByOtorisasiRequestIdOrderByIdAsc(Long otorisasiRequestId);

  long countByLoanContractIdAndJenis(Long loanContractId, String jenis);
}
