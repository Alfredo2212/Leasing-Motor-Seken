package com.motokredit.master.parameter.repo;

import com.motokredit.master.parameter.domain.Kolektibilitas;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KolektibilitasRepository extends JpaRepository<Kolektibilitas, Short> {

  List<Kolektibilitas> findAllByOrderByKolAsc();
}
