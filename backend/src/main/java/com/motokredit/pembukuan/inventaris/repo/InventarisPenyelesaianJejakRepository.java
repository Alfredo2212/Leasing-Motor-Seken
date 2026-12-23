package com.motokredit.pembukuan.inventaris.repo;

import com.motokredit.pembukuan.inventaris.domain.InventarisPenyelesaianJejak;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventarisPenyelesaianJejakRepository
    extends JpaRepository<InventarisPenyelesaianJejak, Long> {

  Optional<InventarisPenyelesaianJejak>
      findFirstByTransaksiInventarisIdAndReversedFalseOrderByIdDesc(Long transaksiInventarisId);

  Optional<InventarisPenyelesaianJejak> findFirstByTransaksiInventarisIdOrderByIdDesc(
      Long transaksiInventarisId);
}
