package com.campus.share.service;

import com.campus.share.entity.AuthSession;
import com.campus.share.entity.NguoiDung;
import com.campus.share.repository.AuthSessionRepository;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthSessionServiceTest {
    private final AuthSessionRepository repository = mock(AuthSessionRepository.class);
    private final Instant now = Instant.parse("2026-12-06T00:00:00Z");
    private final NguoiDung user = new NguoiDung();
    private AuthSessionService service(Instant instant) {
        return new AuthSessionService(repository, 60, Clock.fixed(instant, ZoneOffset.UTC));
    }
    private Map<String, AuthSession> storage() {
        var rows = new HashMap<String, AuthSession>();
        when(repository.save(any(AuthSession.class))).thenAnswer(call -> {
            var row = (AuthSession) call.getArgument(0); rows.put(row.getTokenHash(), row); return row;
        });
        when(repository.findById(anyString())).thenAnswer(call -> Optional.ofNullable(rows.get(call.getArgument(0))));
        when(repository.deleteByTokenHash(anyString())).thenAnswer(call -> rows.remove(call.getArgument(0)) == null ? 0 : 1);
        return rows;
    }
    @Test void issuesDistinctSecretsAndStoresOnlyDigestsWithExpiry() {
        var rows = storage(); var service = service(now);
        var first = service.create(user); var second = service.create(user);
        assertThat(first.secret()).matches("[A-Za-z0-9_-]{43}").isNotEqualTo(second.secret());
        assertThat(first.expiresAt()).isEqualTo(now.plusSeconds(60));
        assertThat(rows).hasSize(2);
        assertThat(rows.keySet()).allSatisfy(hash -> assertThat(hash).matches("[a-f0-9]{64}").isNotEqualTo(first.secret()));
        assertThat(service.authenticate(first.secret())).get().extracting(AuthSession::getUser).isSameAs(user);
    }
    @Test void rejectsExpiredSessionsAtExactBoundary() {
        storage(); var token = service(now).create(user);
        assertThat(service(now.plusSeconds(59)).authenticate(token.secret())).isPresent();
        assertThat(service(now.plusSeconds(60)).authenticate(token.secret())).isEmpty();
    }
    @Test void logoutRevokesOnlyPresentedSessionAcrossServiceInstances() {
        storage(); var service = service(now);
        var first = service.create(user); var other = service.create(user);
        service.revoke(first.secret());
        assertThat(service(now).authenticate(first.secret())).isEmpty();
        assertThat(service(now).authenticate(other.secret())).isPresent();
        service.revoke(first.secret());
    }
    @Test void malformedSecretsNeverReachTheDatabase() {
        for (String secret : Arrays.asList(null, "", "Bearer old-token", "x".repeat(5000))) {
            assertThat(service(now).authenticate(secret)).isEmpty(); service(now).revoke(secret);
        }
        verifyNoInteractions(repository);
    }
    @Test void invalidLifetimeFailsStartup() {
        assertThatIllegalArgumentException().isThrownBy(() -> new AuthSessionService(repository, 0, Clock.systemUTC()));
        assertThatIllegalArgumentException().isThrownBy(() -> new AuthSessionService(repository, -1, Clock.systemUTC()));
    }
}
