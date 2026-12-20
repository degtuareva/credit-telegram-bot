package com.example.creditbot.web.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMillis;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms:86400000}")
            long expirationMillis
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT-секрет не настроен."
            );
        }

        if (expirationMillis <= 0) {
            throw new IllegalArgumentException(
                    "Срок действия JWT должен быть положительным."
            );
        }

        this.key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.expirationMillis = expirationMillis;
    }

    public String generateToken(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "Некорректный идентификатор пользователя."
            );
        }

        long now = System.currentTimeMillis();

        return Jwts.builder()
                .subject(userId.toString())
                .issuedAt(new Date(now))
                .expiration(
                        new Date(
                                Math.addExact(now, expirationMillis)
                        )
                )
                .signWith(key)
                .compact();
    }

    public Long extractUserId(String token) {
        if (token == null || token.isBlank()) {
            throw unauthorized(
                    "Требуется авторизация."
            );
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            if (claims.getExpiration() == null) {
                throw unauthorized(
                        "Недействительный токен авторизации."
                );
            }

            String subject = claims.getSubject();

            if (subject == null || subject.isBlank()) {
                throw unauthorized(
                        "Недействительный токен авторизации."
                );
            }

            long userId = Long.parseLong(subject);

            if (userId <= 0) {
                throw unauthorized(
                        "Недействительный токен авторизации."
                );
            }

            return userId;

        } catch (ExpiredJwtException exception) {
            throw unauthorized(
                    "Сессия истекла. Войдите в аккаунт снова."
            );

        } catch (JwtException | IllegalArgumentException exception) {
            throw unauthorized(
                    "Недействительный токен. Войдите в аккаунт снова."
            );
        }
    }

    private ResponseStatusException unauthorized(
            String message
    ) {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                message
        );
    }
}