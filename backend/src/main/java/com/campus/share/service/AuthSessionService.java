package com.campus.share.service;

import com.campus.share.entity.AuthSession;
import com.campus.share.entity.NguoiDung;
import com.campus.share.repository.AuthSessionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthSessionService {
    public record Issued(String secret, Instant expiresAt) {}
    private final AuthSessionRepository repository;
    private final long ttlSeconds;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    @Autowired
    public AuthSessionService(AuthSessionRepository repository, @Value("${app.session.ttl-seconds:86400}") long ttlSeconds) {
        this(repository, ttlSeconds, Clock.systemUTC());
    }
    public AuthSessionService(AuthSessionRepository repository, long ttlSeconds, Clock clock) {
        if (ttlSeconds <= 0 || ttlSeconds > 604800) throw new IllegalArgumentException("Session lifetime must be 1..604800 seconds");
        this.repository = repository; this.ttlSeconds = ttlSeconds; this.clock = clock;
    }
    @Transactional
    public Issued create(NguoiDung user) {
        Instant now = clock.instant();
        repository.deleteByExpiresAtLessThanEqual(now);
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expires = now.plusSeconds(ttlSeconds);
        repository.save(new AuthSession(hash(secret), user, expires));
        return new Issued(secret, expires);
    }
    @Transactional(readOnly = true)
    public Optional<AuthSession> authenticate(String secret) {
        if (!validShape(secret)) return Optional.empty();
        return repository.findById(hash(secret)).filter(row -> row.getExpiresAt().isAfter(clock.instant()));
    }
    @Transactional
    public void revoke(String secret) {
        if (validShape(secret)) repository.deleteByTokenHash(hash(secret));
    }
    private static boolean validShape(String secret) {
        return secret != null && secret.length() == 43 && secret.matches("[A-Za-z0-9_-]{43}");
    }
    private static String hash(String secret) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException("SHA-256 unavailable", impossible); }
    }
}
