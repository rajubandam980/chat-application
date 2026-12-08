package com.example.chat_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record ResendRequest(@NotBlank String username) {}