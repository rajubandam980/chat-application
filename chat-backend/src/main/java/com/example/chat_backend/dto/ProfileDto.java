package com.example.chat_backend.dto;

import com.example.chat_backend.entity.User;

public record ProfileDto(String username, String displayName, String statusText, String avatarUrl) {
    public static ProfileDto of(User u) {
        return new ProfileDto(u.getUsername(), u.getDisplayName(), u.getStatusText(), u.getAvatarUrl());
    }
}