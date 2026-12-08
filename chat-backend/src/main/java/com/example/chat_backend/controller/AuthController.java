package com.example.chat_backend.controller;

import com.example.chat_backend.dto.*;
import com.example.chat_backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public Map<String, String> register(@Valid @RequestBody RegisterRequest req) {
        auth.register(req);
        return Map.of("status", "CODE_SENT");
    }

    @PostMapping("/verify")
    public AuthResponse verify(@Valid @RequestBody VerifyRequest req) {
        return auth.verify(req);
    }

    @PostMapping("/resend")
    public Map<String, String> resend(@Valid @RequestBody ResendRequest req) {
        auth.resend(req);
        return Map.of("status", "CODE_SENT");
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest req) {
        return auth.login(req);
    }
}