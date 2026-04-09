package com.financeassistant.ai.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record ChatRequest(
        @NotBlank String message,
        UUID conversationId // null = start new conversation
) {}
