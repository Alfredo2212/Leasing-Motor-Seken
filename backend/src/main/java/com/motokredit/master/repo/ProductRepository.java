package com.motokredit.master.repo;

import com.motokredit.master.domain.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

  boolean existsByKodeIgnoreCase(String kode);

  boolean existsByKodeIgnoreCaseAndIdNot(String kode, Long id);

  List<Product> findAllByOrderByKodeAsc();
}
