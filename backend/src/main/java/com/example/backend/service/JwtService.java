package com.example.backend.service;

import com.example.backend.entity.NguoiDung;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${jwt.secret:}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Thiếu jwt.secret — tạo application-local.properties từ application-local.properties.example"
            );
        }
        if (secret.length() < 32) {
            throw new IllegalStateException("jwt.secret phải có ít nhất 32 ký tự");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(NguoiDung nguoiDung) {
        return Jwts.builder()
                .subject(nguoiDung.getTaiKhoan())
                .claim("role", nguoiDung.getRole())
                .claim("id", nguoiDung.getId())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 86400000))
                .signWith(key)
                .compact();
    }

    public String extractTaiKhoan(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public boolean isTokenValid(String token) {
        try {
            extractTaiKhoan(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
