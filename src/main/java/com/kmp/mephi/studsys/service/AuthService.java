package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.dto.AuthResponse;
import com.kmp.mephi.studsys.entity.Role;
import com.kmp.mephi.studsys.entity.User;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtService tokens;
    private final JwtDecoder decoder;

    @Transactional
    public AuthResponse register(String name, String email, String password) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(normalized)) throw new ConflictException("Email is already in use");
        User user = users.save(User.builder().name(name.trim()).email(normalized)
                .passwordHash(passwords.encode(password)).role(Role.STUDENT).build());
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(String email, String password) {
        User user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).orElseThrow(this::unauthorized);
        if (!passwords.matches(password, user.getPasswordHash())) throw unauthorized();
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(String refreshToken) {
        Jwt decoded;
        try { decoded = decoder.decode(refreshToken); }
        catch (JwtException exception) { throw unauthorized(); }
        if (!"refresh".equals(decoded.getClaimAsString("typ"))) throw unauthorized();
        User user = users.findByEmail(decoded.getSubject()).orElseThrow(this::unauthorized);
        if (!(decoded.getClaim("uid") instanceof Number id) || id.longValue() != user.getId()) throw unauthorized();
        return issueTokens(user);
    }

    private AuthResponse issueTokens(User user) {
        return new AuthResponse(tokens.issueAccess(user), tokens.issueRefresh(user));
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bad credentials or token");
    }
}
