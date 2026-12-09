package com.example.chat_backend.dto;

import com.example.chat_backend.entity.ChatMessage;
import java.time.Instant;

public record ChatMessageDto(Long id, String sender, String recipient, Long groupId, boolean systemMessage,
                             String content, Instant sentAt, Instant readAt) {

    public static ChatMessageDto from(ChatMessage m) {
        return new ChatMessageDto(m.getId(), m.getSender(), m.getRecipient(), m.getGroupId(),
                m.isSystemMessage(), m.getContent(), m.getSentAt(), m.getReadAt());
    }
}