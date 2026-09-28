package com.motokredit.access.repo;

import com.motokredit.access.domain.UserMenu;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserMenuRepository extends JpaRepository<UserMenu, Long> {

  List<UserMenu> findByUserId(Long userId);

  boolean existsByUserIdAndMenuCode(Long userId, String menuCode);

  void deleteByUserId(Long userId);
}
