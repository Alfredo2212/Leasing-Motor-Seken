package com.motokredit.loan.repo;

import com.motokredit.loan.domain.LoanContractBiaya;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanContractBiayaRepository extends JpaRepository<LoanContractBiaya, Long> {

  List<LoanContractBiaya> findByLoanContractIdOrderByUrutanAscIdAsc(Long loanContractId);

  void deleteByLoanContractId(Long loanContractId);

  boolean existsByMasterKreditJenisBiayaId(Long masterKreditJenisBiayaId);
}
