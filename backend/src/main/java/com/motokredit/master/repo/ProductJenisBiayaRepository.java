package com.motokredit.master.repo;

import com.motokredit.master.domain.ProductJenisBiaya;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductJenisBiayaRepository extends JpaRepository<ProductJenisBiaya, Long> {

  List<ProductJenisBiaya> findByProductIdOrderByIdAsc(Long productId);
}
