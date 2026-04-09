package com.financeassistant.ai;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.financeassistant.context.ContextBuilderService;
import com.financeassistant.shared.exception.ResourceNotFoundException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private static final String MODEL = "claude-sonnet-4-6";
    private static final int MAX_TOKENS = 1024;

    private final AiConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final ContextBuilderService contextBuilderService;
    private final WebClient anthropicClient;
    private final ObjectMapper objectMapper;

    @Transactional
    public SseEmitter chat(UUID userId, String message, UUID conversationId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        AiConversation conversation = resolveConversation(user, conversationId);
        ArrayNode messages = parseMessages(conversation.getMessages());
        appendMessage(messages, "user", message);

        UUID householdId = user.getHouseholdId();
        String context = householdId != null
                ? contextBuilderService.buildContext(householdId)
                : "";
        String systemPrompt = buildSystemPrompt(context);

        SseEmitter emitter = new SseEmitter(30_000L);
        StringBuilder responseBuffer = new StringBuilder();

        String requestBody = buildRequestBody(systemPrompt, messages);

        anthropicClient.post()
                .uri("/v1/messages")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class)
                .subscribe(
                        line -> handleStreamLine(line, responseBuffer, emitter),
                        error -> {
                            log.error("Anthropic stream error: {}", error.getMessage());
                            emitter.completeWithError(error);
                        },
                        () -> finalizeStream(conversation, messages, responseBuffer, emitter)
                );

        return emitter;
    }

    public java.util.List<com.financeassistant.ai.dto.ConversationSummary> listHistory(UUID userId) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                .stream()
                .map(com.financeassistant.ai.dto.ConversationSummary::from)
                .toList();
    }

    // --- private helpers ---

    private AiConversation resolveConversation(User user, UUID conversationId) {
        if (conversationId != null) {
            return conversationRepository.findByIdAndUserId(conversationId, user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        }
        AiConversation conv = AiConversation.builder().user(user).build();
        return conversationRepository.save(conv);
    }

    private ArrayNode parseMessages(String json) {
        try {
            JsonNode node = objectMapper.readTree(json);
            return node instanceof ArrayNode arr ? arr : objectMapper.createArrayNode();
        } catch (Exception e) {
            return objectMapper.createArrayNode();
        }
    }

    private void appendMessage(ArrayNode messages, String role, String content) {
        ObjectNode msg = objectMapper.createObjectNode();
        msg.put("role", role);
        msg.put("content", content);
        messages.add(msg);
    }

    private String buildSystemPrompt(String context) {
        return "You are a personal finance assistant. Use the following financial snapshot to give helpful, specific advice.\n\n" + context;
    }

    private String buildRequestBody(String systemPrompt, ArrayNode messages) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", MODEL);
            body.put("max_tokens", MAX_TOKENS);
            body.put("stream", true);
            body.put("system", systemPrompt);
            body.set("messages", messages);
            return objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build request body", e);
        }
    }

    private void handleStreamLine(String line, StringBuilder buffer, SseEmitter emitter) {
        if (!line.startsWith("data: ")) return;
        String data = line.substring(6).trim();
        if (data.equals("[DONE]") || data.isEmpty()) return;

        try {
            JsonNode event = objectMapper.readTree(data);
            String type = event.path("type").asText();
            if ("content_block_delta".equals(type)) {
                String text = event.path("delta").path("text").asText("");
                if (!text.isEmpty()) {
                    buffer.append(text);
                    emitter.send(SseEmitter.event().data(text));
                }
            }
        } catch (Exception e) {
            log.debug("Failed to parse SSE line: {}", line);
        }
    }

    private void finalizeStream(AiConversation conversation, ArrayNode messages,
                                 StringBuilder responseBuffer, SseEmitter emitter) {
        try {
            appendMessage(messages, "assistant", responseBuffer.toString());
            conversation.setMessages(objectMapper.writeValueAsString(messages));
            conversationRepository.save(conversation);
            emitter.complete();
        } catch (Exception e) {
            emitter.completeWithError(e);
        }
    }
}
