package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapModelFolder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BapModelFolderRepository extends JpaRepository<BapModelFolder, Long> {

  List<BapModelFolder> findAllByOrderByLabelAsc();

  Optional<BapModelFolder> findByLabelIgnoreCase(String label);
}
