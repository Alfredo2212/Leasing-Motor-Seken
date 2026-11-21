package com.xentrix.hq.repo;

import com.xentrix.hq.domain.HqUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HqUserRepository extends JpaRepository<HqUser, Long> {

  Optional<HqUser> findByUsernameIgnoreCase(String username);

  boolean existsByUsernameIgnoreCase(String username);
}
