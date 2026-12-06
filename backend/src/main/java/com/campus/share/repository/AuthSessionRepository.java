package com.campus.share.repository;

import com.campus.share.entity.AuthSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;
import java.util.Optional;

public interface AuthSessionRepository extends JpaRepository<AuthSession, String> {
    @Override @EntityGraph(attributePaths = "user")
    Optional<AuthSession> findById(String hash);
    @Modifying
    @Query("delete from AuthSession s where s.expiresAt <= :now")
    int deleteByExpiresAtLessThanEqual(Instant now);
    @Modifying
    @Query("delete from AuthSession s where s.tokenHash = :hash")
    int deleteByTokenHash(String hash);
}
