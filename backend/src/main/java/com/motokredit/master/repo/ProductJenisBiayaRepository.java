package com.motokredit.master.repo;

import com.motokredit.master.domain.ProductJenisBiaya;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

public interface ProductJenisBiayaRepository extends JpaRepository<ProductJenisBiaya, Long> {

  List<ProductJenisBiaya> findByProductIdOrderByIdAsc(Long productId);

  @Modifying
  @Transactional
  void deleteByProductId(Long productId);
}
