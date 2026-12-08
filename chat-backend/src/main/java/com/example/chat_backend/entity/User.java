package com.example.chat_backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(length = 255)
    private String email;

    @Column(nullable = false)
    private String password; // BCrypt hash

    @Column(nullable = false)
    private boolean verified;

    @Column(length = 50)
    private String displayName;

    @Column(length = 140)
    private String statusText;

    @Column(length = 500)
    private String avatarUrl;

    protected User() {} // required by JPA

    public User(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.verified = false;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public boolean isVerified() { return verified; }

    public String getDisplayName() { return displayName; }
    public String getStatusText() { return statusText; }
    public String getAvatarUrl() { return avatarUrl; }

    public void setEmail(String email) { this.email = email; }
    public void setPassword(String password) { this.password = password; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setStatusText(String statusText) { this.statusText = statusText; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
}