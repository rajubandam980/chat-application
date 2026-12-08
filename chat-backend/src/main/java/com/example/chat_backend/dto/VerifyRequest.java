package com.example.chat_backend.dto;

import jakarta.validation.constraints.*;

public record VerifyRequest(
        @NotBlank String username,
        @NotBlank @Pattern(regexp = "\\d{6}") String code) {}