package com.bookmate.backend;

import java.util.List;

public record AiChatRequest(
        String message,
        List<AiMessage> history
) {}
