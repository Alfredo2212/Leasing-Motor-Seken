package com.motokredit.auth.web.dto;

import java.util.List;

public record CalendarNotesResponse(List<CalendarNoteItemResponse> notes) {
}
