package com.example.chat_backend.dto;

public record UserDto(
        Long id,
        String username,
        String displayName,
        String statusText,
        String avatarUrl,
        boolean online,
        ChatMessageDto lastMessage,
        long unreadCount) {}