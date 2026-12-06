package com.campus.share.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;

@Entity
@Table(name = "auth_session", indexes = @Index(name = "ix_auth_session_expires", columnList = "expires_at"))
@Getter
@NoArgsConstructor
public class AuthSession {
    @Id @Column(name = "token_hash", length = 64, nullable = false)
    private String tokenHash;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private NguoiDung user;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    public AuthSession(String tokenHash, NguoiDung user, Instant expiresAt) {
        this.tokenHash = tokenHash; this.user = user; this.expiresAt = expiresAt;
    }
}
