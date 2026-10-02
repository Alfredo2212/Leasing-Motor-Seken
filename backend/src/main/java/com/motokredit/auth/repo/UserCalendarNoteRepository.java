package com.motokredit.auth.repo;

import com.motokredit.auth.domain.UserCalendarNote;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserCalendarNoteRepository extends JpaRepository<UserCalendarNote, Long> {

  List<UserCalendarNote> findByUserIdAndNoteDateBetweenOrderByNoteDateAsc(
      Long userId, LocalDate from, LocalDate to);

  Optional<UserCalendarNote> findByUserIdAndNoteDate(Long userId, LocalDate noteDate);

  void deleteByUserIdAndNoteDate(Long userId, LocalDate noteDate);
}
