package com.example.chat_backend.service;

import com.example.chat_backend.dto.*;
import com.example.chat_backend.entity.User;
import com.example.chat_backend.entity.VerificationCode;
import com.example.chat_backend.exception.ApiException;
import com.example.chat_backend.repository.UserRepository;
import com.example.chat_backend.repository.VerificationCodeRepository;
import com.example.chat_backend.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class AuthService {

    private static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    private static final Duration RESEND_WAIT = Duration.ofSeconds(60);
    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository users;
    private final VerificationCodeRepository codes;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final MailService mailService;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, VerificationCodeRepository codes, PasswordEncoder encoder,
                       JwtService jwtService, MailService mailService) {
        this.users = users;
        this.codes = codes;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.mailService = mailService;
    }

    /** Step 1: create the account (not verified yet) and email a code. */
    @Transactional
    public void register(RegisterRequest req) {
        String username = req.username().trim();
        String email = req.email().trim().toLowerCase();

        Optional<User> existing = users.findByUsername(username);
        if (existing.isPresent()) {
            User u = existing.get();
            // A verified account can't be taken over. An unverified one may be re-registered
            // only with the same password, so nobody can hijack someone else's pending signup.
            if (u.isVerified() || !encoder.matches(req.password(), u.getPassword())) {
                throw new ApiException(HttpStatus.CONFLICT, "Username already taken");
            }
            if (!email.equals(u.getEmail()) && users.existsByEmail(email)) {
                throw new ApiException(HttpStatus.CONFLICT, "Email already used");
            }
            u.setEmail(email);
            users.save(u);
        } else {
            if (users.existsByEmail(email)) {
                throw new ApiException(HttpStatus.CONFLICT, "Email already used");
            }
            users.save(new User(username, email, encoder.encode(req.password())));
        }
        sendNewCode(username, email);
    }

    /** Step 2: check the 6-digit code, mark the account verified, and log in. */
    @Transactional(noRollbackFor = ApiException.class) // keep the failed-attempt count
    public AuthResponse verify(VerifyRequest req) {
        String username = req.username().trim();
        User u = users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Wrong username or code"));

        if (u.isVerified()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This account is already verified. Log in.");
        }

        VerificationCode vc = codes.findTopByUsernameOrderByIdDesc(username)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No code found. Request a new one."));

        if (Instant.now().isAfter(vc.getExpiresAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Code expired. Request a new one.");
        }
        if (vc.getAttempts() >= MAX_ATTEMPTS) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many wrong attempts. Request a new code.");
        }
        if (!encoder.matches(req.code(), vc.getCodeHash())) {
            vc.recordFailedAttempt();
            codes.save(vc);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Wrong code");
        }

        u.setVerified(true);
        users.save(u);
        codes.deleteByUsername(username);
        return new AuthResponse(jwtService.generateToken(username), username);
    }

    /** Send another code, at most once per minute. */
    @Transactional
    public void resend(ResendRequest req) {
        String username = req.username().trim();
        User u = users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown user"));

        if (u.isVerified()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This account is already verified. Log in.");
        }

        codes.findTopByUsernameOrderByIdDesc(username).ifPresent(vc -> {
            if (vc.getCreatedAt().plus(RESEND_WAIT).isAfter(Instant.now())) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait a minute before requesting a new code.");
            }
        });

        sendNewCode(username, u.getEmail());
    }

    /** Log in: only verified accounts get a token. */
    public AuthResponse login(AuthRequest req) {
        User u = users.findByUsername(req.username().trim())
                .filter(x -> encoder.matches(req.password(), x.getPassword()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong username or password"));

        if (!u.isVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Email not verified. Enter the code we sent you.");
        }
        return new AuthResponse(jwtService.generateToken(u.getUsername()), u.getUsername());
    }

    private void sendNewCode(String username, String email) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.deleteByUsername(username);

        Instant now = Instant.now();
        codes.save(new VerificationCode(username, encoder.encode(code), now, now.plus(CODE_LIFETIME)));

        try {
            mailService.sendVerificationCode(email, code);
        } catch (MailException ex) {
            // Throwing rolls back the save above, so the user can simply try again
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not send the email. Please try again later.");
        }
    }
}