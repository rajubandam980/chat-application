package com.example.chat_backend.repository;

import com.example.chat_backend.entity.VerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Long> {
    Optional<VerificationCode> findTopByUsernameOrderByIdDesc(String username);
    void deleteByUsername(String username);
}