package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapModelTrainFile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BapModelTrainFileRepository extends JpaRepository<BapModelTrainFile, Long> {

  List<BapModelTrainFile> findByFolderIdOrderByIdAsc(Long folderId);

  long countByFolderId(Long folderId);
}
