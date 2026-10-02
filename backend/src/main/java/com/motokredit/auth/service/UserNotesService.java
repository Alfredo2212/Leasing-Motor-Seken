package com.motokredit.auth.service;

import com.motokredit.auth.domain.UserCalendarNote;
import com.motokredit.auth.domain.UserStickyNote;
import com.motokredit.auth.repo.UserCalendarNoteRepository;
import com.motokredit.auth.repo.UserStickyNoteRepository;
import com.motokredit.auth.web.dto.CalendarNoteItemResponse;
import com.motokredit.auth.web.dto.CalendarNotesResponse;
import com.motokredit.auth.web.dto.StickyNoteResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.parameter.service.ParameterService;
import com.motokredit.master.parameter.web.dto.HariLiburResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserNotesService {

  private final UserStickyNoteRepository stickyNoteRepository;
  private final UserCalendarNoteRepository calendarNoteRepository;
  private final ParameterService parameterService;

  public UserNotesService(
      UserStickyNoteRepository stickyNoteRepository,
      UserCalendarNoteRepository calendarNoteRepository,
      ParameterService parameterService) {
    this.stickyNoteRepository = stickyNoteRepository;
    this.calendarNoteRepository = calendarNoteRepository;
    this.parameterService = parameterService;
  }

  @Transactional(readOnly = true)
  public StickyNoteResponse getSticky(Long userId) {
    return stickyNoteRepository
        .findById(userId)
        .map(this::toStickyResponse)
        .orElse(new StickyNoteResponse("", null));
  }

  @Transactional
  public StickyNoteResponse upsertSticky(Long userId, String content) {
    String normalized = normalizeContent(content);
    UserStickyNote note = stickyNoteRepository.findById(userId).orElseGet(() -> new UserStickyNote(userId));
    note.setContent(normalized);
    note.touchUpdatedAt();
    return toStickyResponse(stickyNoteRepository.save(note));
  }

  @Transactional(readOnly = true)
  public CalendarNotesResponse listCalendar(Long userId, LocalDate from, LocalDate to) {
    if (from == null || to == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter from dan to wajib diisi (yyyy-MM-dd)");
    }
    if (to.isBefore(from)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter to tidak boleh sebelum from");
    }
    if (from.plusYears(2).isBefore(to)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Rentang kalender maksimal 2 tahun");
    }
    List<CalendarNoteItemResponse> notes =
        calendarNoteRepository.findByUserIdAndNoteDateBetweenOrderByNoteDateAsc(userId, from, to).stream()
            .map(this::toCalendarItem)
            .toList();
    return new CalendarNotesResponse(notes);
  }

  @Transactional
  public CalendarNoteItemResponse upsertCalendar(Long userId, LocalDate noteDate, String content) {
    if (noteDate == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal catatan tidak valid");
    }
    String normalized = normalizeContent(content);
    if (normalized.isEmpty()) {
      calendarNoteRepository.deleteByUserIdAndNoteDate(userId, noteDate);
      return new CalendarNoteItemResponse(noteDate, "", null);
    }
    UserCalendarNote note =
        calendarNoteRepository
            .findByUserIdAndNoteDate(userId, noteDate)
            .orElseGet(() -> new UserCalendarNote(userId, noteDate));
    note.setContent(normalized);
    note.touchUpdatedAt();
    return toCalendarItem(calendarNoteRepository.save(note));
  }

  @Transactional
  public void deleteCalendar(Long userId, LocalDate noteDate) {
    if (noteDate == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal catatan tidak valid");
    }
    calendarNoteRepository.deleteByUserIdAndNoteDate(userId, noteDate);
  }

  @Transactional(readOnly = true)
  public HariLiburResponse getCalendarMeta() {
    return parameterService.getHariLibur();
  }

  private StickyNoteResponse toStickyResponse(UserStickyNote note) {
    return new StickyNoteResponse(note.getContent(), note.getUpdatedAt());
  }

  private CalendarNoteItemResponse toCalendarItem(UserCalendarNote note) {
    return new CalendarNoteItemResponse(note.getNoteDate(), note.getContent(), note.getUpdatedAt());
  }

  private static String normalizeContent(String content) {
    return content == null ? "" : content.trim();
  }
}
