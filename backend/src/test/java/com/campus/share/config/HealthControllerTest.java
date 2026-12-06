package com.campus.share.config;

import com.campus.share.controller.HealthController;
import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class HealthControllerTest {
    // Proxy-only mocks avoid instrumenting JDK 25 JDBC interfaces with the cached Byte Buddy version.
    private final DataSource dataSource = mock(DataSource.class, withSettings().mockMaker("mock-maker-proxy"));
    private final HealthController health = new HealthController(dataSource);

    @Test void livenessDoesNotBorrowADatabaseConnection() {
        var result = health.live();
        assertThat(result.getStatusCode().value()).isEqualTo(200);
        assertThat(result.getBody()).containsEntry("status", "UP");
        assertThat(result.getHeaders().getCacheControl()).isEqualTo("no-store");
        verifyNoInteractions(dataSource);
    }

    @Test void readinessChecksAndClosesTheConnection() throws Exception {
        Connection connection = mock(Connection.class, withSettings().mockMaker("mock-maker-proxy"));
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);
        assertThat(health.ready().getStatusCode().value()).isEqualTo(200);
        verify(connection).close();
    }

    @Test void invalidConnectionIsNotReadyAndIsClosed() throws Exception {
        Connection connection = mock(Connection.class, withSettings().mockMaker("mock-maker-proxy"));
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(false);
        assertThat(health.ready().getStatusCode().value()).isEqualTo(503);
        verify(connection).close();
    }

    @Test void databaseFailureDoesNotExposeConnectionDetails() throws Exception {
        when(dataSource.getConnection()).thenThrow(new SQLException("private-host credential-secret"));
        var result = health.ready();
        assertThat(result.getStatusCode().value()).isEqualTo(503);
        assertThat(result.getBody()).containsOnlyKeys("status").containsEntry("status", "DOWN");
        assertThat(result.getHeaders().getCacheControl()).isEqualTo("no-store");
    }
}
