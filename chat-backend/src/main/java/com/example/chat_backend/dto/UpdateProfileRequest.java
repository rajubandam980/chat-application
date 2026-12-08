package com.example.chat_backend.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 50) String displayName,
        @Size(max = 140) String statusText) {}