package com.motokredit.auth.web.dto;

import java.util.List;

public record ChatMessagesResponse(List<ChatMessageResponse> messages) {
}
