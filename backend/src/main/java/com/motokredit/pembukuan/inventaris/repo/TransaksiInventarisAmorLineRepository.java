package com.motokredit.pembukuan.inventaris.repo;

import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiInventarisAmorLineRepository
    extends JpaRepository<TransaksiInventarisAmorLine, Long> {

  List<TransaksiInventarisAmorLine> findByTransaksiInventarisIdOrderByNoBulanAsc(
      Long transaksiInventarisId);

  List<TransaksiInventarisAmorLine> findByTransaksiInventarisIdInOrderByNoBulanAsc(
      Collection<Long> transaksiInventarisIds);

  List<TransaksiInventarisAmorLine> findByTglJatuhTempoAndStatusOrderByIdAsc(
      LocalDate tglJatuhTempo, String status);
}
