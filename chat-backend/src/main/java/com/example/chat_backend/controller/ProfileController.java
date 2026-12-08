package com.example.chat_backend.controller;

import com.example.chat_backend.dto.ProfileDto;
import com.example.chat_backend.dto.UpdateProfileRequest;
import com.example.chat_backend.entity.User;
import com.example.chat_backend.exception.ApiException;
import com.example.chat_backend.repository.UserRepository;
import com.example.chat_backend.service.CloudinaryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserRepository users;
    private final CloudinaryService cloudinary;

    public ProfileController(UserRepository users, CloudinaryService cloudinary) {
        this.users = users;
        this.cloudinary = cloudinary;
    }

    @GetMapping
    public ProfileDto me(Authentication auth) {
        return ProfileDto.of(current(auth));
    }

    @PutMapping
    public ProfileDto update(@Valid @RequestBody UpdateProfileRequest req, Authentication auth) {
        User u = current(auth);
        u.setDisplayName(blankToNull(req.displayName()));
        u.setStatusText(blankToNull(req.statusText()));
        users.save(u);
        return ProfileDto.of(u);
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileDto avatar(@RequestParam("file") MultipartFile file, Authentication auth) {
        User u = current(auth);
        u.setAvatarUrl(cloudinary.uploadAvatar(file, u.getUsername()));
        users.save(u);
        return ProfileDto.of(u);
    }

    private User current(Authentication auth) {
        return users.findByUsername(auth.getName())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in again."));
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}