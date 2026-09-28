package com.motokredit.master.repo;

import com.motokredit.master.domain.BankKas;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankKasRepository extends JpaRepository<BankKas, Long> {

  boolean existsByKodeIgnoreCase(String kode);

  boolean existsByKodeIgnoreCaseAndIdNot(String kode, Long id);

  List<BankKas> findAllByOrderByTipeAscKodeAsc();
}
