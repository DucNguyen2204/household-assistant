package com.financeassistant.ai.dto;

import java.time.Instant;
import java.util.UUID;

import com.financeassistant.ai.AiConversation;

public record ConversationSummary(UUID id, Instant createdAt, Instant updatedAt) {
    public static ConversationSummary from(AiConversation c) {
        return new ConversationSummary(c.getId(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
