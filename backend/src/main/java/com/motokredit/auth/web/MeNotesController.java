package com.motokredit.auth.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.service.UserNotesService;
import com.motokredit.auth.web.dto.CalendarNoteItemResponse;
import com.motokredit.auth.web.dto.CalendarNoteMutationResponse;
import com.motokredit.auth.web.dto.CalendarNotesResponse;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.auth.web.dto.StickyNoteMutationResponse;
import com.motokredit.auth.web.dto.StickyNoteResponse;
import com.motokredit.auth.web.dto.UpdateCalendarNoteRequest;
import com.motokredit.auth.web.dto.UpdateStickyNoteRequest;
import com.motokredit.master.parameter.web.dto.HariLiburResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeNotesController {

  private final UserNotesService userNotesService;

  public MeNotesController(UserNotesService userNotesService) {
    this.userNotesService = userNotesService;
  }

  @GetMapping("/notes/sticky")
  public ResponseEntity<?> getSticky(@AuthenticationPrincipal AppUserDetails principal) {
    Long userId = requireUserId(principal);
    if (userId == null) {
      return unauthorized();
    }
    return ResponseEntity.ok(userNotesService.getSticky(userId));
  }

  @PutMapping("/notes/sticky")
  public ResponseEntity<?> putSticky(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateStickyNoteRequest request) {
    Long userId = requireUserId(principal);
    if (userId == null) {
      return unauthorized();
    }
    StickyNoteResponse data = userNotesService.upsertSticky(userId, request.content());
    return ResponseEntity.ok(new StickyNoteMutationResponse("Catatan tempel disimpan", data));
  }

  @GetMapping("/notes/calendar")
  public ResponseEntity<?> listCalendar(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    Long userId = requireUserId(principal);
    if (userId == null) {
      return unauthorized();
    }
    return ResponseEntity.ok(userNotesService.listCalendar(userId, from, to));
  }

  @PutMapping("/notes/calendar/{date}")
  public ResponseEntity<?> putCalendar(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @Valid @RequestBody UpdateCalendarNoteRequest request) {
    Long userId = requireUserId(principal);
    if (userId == null) {
      return unauthorized();
    }
    CalendarNoteItemResponse data =
        userNotesService.upsertCalendar(userId, date, request.content());
    String message =
        data.content() == null || data.content().isBlank()
            ? "Catatan tanggal dihapus"
            : "Catatan tanggal disimpan";
    return ResponseEntity.ok(new CalendarNoteMutationResponse(message, data));
  }

  @DeleteMapping("/notes/calendar/{date}")
  public ResponseEntity<?> deleteCalendar(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
    Long userId = requireUserId(principal);
    if (userId == null) {
      return unauthorized();
    }
    userNotesService.deleteCalendar(userId, date);
    return ResponseEntity.ok(new MessageResponse("Catatan tanggal dihapus"));
  }

  @GetMapping("/calendar-meta")
  public ResponseEntity<?> getCalendarMeta(@AuthenticationPrincipal AppUserDetails principal) {
    if (requireUserId(principal) == null) {
      return unauthorized();
    }
    HariLiburResponse data = userNotesService.getCalendarMeta();
    return ResponseEntity.ok(data);
  }

  private static Long requireUserId(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      return null;
    }
    return principal.getUser().getId();
  }

  private static ResponseEntity<MessageResponse> unauthorized() {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(new MessageResponse("Belum login atau sesi berakhir"));
  }
}
