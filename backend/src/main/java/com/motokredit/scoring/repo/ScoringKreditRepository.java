package com.motokredit.scoring.repo;

import com.motokredit.scoring.domain.ScoringKredit;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScoringKreditRepository
    extends JpaRepository<ScoringKredit, Long>, JpaSpecificationExecutor<ScoringKredit> {

  /** Dipakai ubah/finalkan/hapus agar perubahan tidak menyalip Finalkan yang berjalan. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from ScoringKredit s where s.id = :id")
  Optional<ScoringKredit> lockById(@Param("id") long id);
}
