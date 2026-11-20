package com.motokredit.license.repo;

import com.motokredit.license.domain.LicenseBranchRedeem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LicenseBranchRedeemRepository extends JpaRepository<LicenseBranchRedeem, Long> {

  boolean existsByNonce(String nonce);

  boolean existsBySeat(int seat);
}
