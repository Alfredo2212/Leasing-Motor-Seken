package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeUserRepository extends JpaRepository<EdgeUser, Long> {

  Optional<EdgeUser> findByUsernameIgnoreCase(String username);
}
