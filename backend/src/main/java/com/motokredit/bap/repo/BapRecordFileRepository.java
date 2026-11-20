package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapRecordFile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BapRecordFileRepository extends JpaRepository<BapRecordFile, Long> {

  List<BapRecordFile> findByBap_IdOrderByIdAsc(Long bapId);
}
