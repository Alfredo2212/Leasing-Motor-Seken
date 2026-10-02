package com.motokredit.auth.repo;

import com.motokredit.auth.domain.UserStickyNote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserStickyNoteRepository extends JpaRepository<UserStickyNote, Long> {
}
