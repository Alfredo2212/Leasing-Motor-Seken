package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiEarlyPayoffSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiEarlyPayoffSnapshotRepository
    extends JpaRepository<TransaksiEarlyPayoffSnapshot, Long> {}
