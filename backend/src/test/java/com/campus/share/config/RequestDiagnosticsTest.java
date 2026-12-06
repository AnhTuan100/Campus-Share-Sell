package com.campus.share.config;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;

import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class RequestDiagnosticsTest {
    @Test void generatesAnIdAndDoesNotLogUntrustedIdQueryPathOrBody() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(RequestDiagnosticsFilter.class);
        var appender = new ListAppender<ILoggingEvent>(); appender.start(); logger.addAppender(appender);
        try {
            var request = new MockHttpServletRequest("POST", "/private-personal-value");
            request.addHeader("X-Request-ID", "untrusted-id-secret");
            request.addHeader("Authorization", "Bearer header-secret");
            request.setQueryString("password=query-secret");
            request.setContent("body-secret".getBytes());
            request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/items/{id}");
            var response = new MockHttpServletResponse();
            new RequestDiagnosticsFilter().doFilter(request, response, (req, res) -> {
                assertThat(MDC.get("requestId")).isEqualTo(response.getHeader("X-Request-ID"));
                response.setStatus(201);
            });
            assertThat(UUID.fromString(response.getHeader("X-Request-ID"))).isNotNull();
            assertThat(MDC.get("requestId")).isNull();
            String logs = appender.list.stream().map(ILoggingEvent::getFormattedMessage)
                    .reduce("", (a, b) -> a + b);
            assertThat(logs).contains("route=/api/items/{id}", "status=201")
                    .doesNotContain("personal-value", "secret", "password");
        } finally { logger.detachAppender(appender); appender.stop(); MDC.remove("requestId"); }
    }

    @Test void restoresMdcAndLogsFailureWithoutItsSensitiveMessage() {
        Logger logger = (Logger) LoggerFactory.getLogger(RequestDiagnosticsFilter.class);
        var appender = new ListAppender<ILoggingEvent>(); appender.start(); logger.addAppender(appender);
        MDC.put("requestId", "outer-context");
        try {
            var request = new MockHttpServletRequest("GET", "/");
            var response = new MockHttpServletResponse();
            assertThatThrownBy(() -> new RequestDiagnosticsFilter().doFilter(request, response,
                    (req, res) -> { throw new ServletException("credential-secret"); }))
                    .isInstanceOf(ServletException.class);
            assertThat(MDC.get("requestId")).isEqualTo("outer-context");
            assertThat(appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList())
                    .anyMatch(message -> message.contains("status=500"))
                    .noneMatch(message -> message.contains("credential-secret"));
        } finally { logger.detachAppender(appender); appender.stop(); MDC.remove("requestId"); }
    }

    @Test void separateRequestsReceiveDifferentIds() throws Exception {
        var first = new MockHttpServletResponse(); var second = new MockHttpServletResponse();
        var filter = new RequestDiagnosticsFilter();
        filter.doFilter(new MockHttpServletRequest(), first, (req, res) -> {});
        filter.doFilter(new MockHttpServletRequest(), second, (req, res) -> {});
        assertThat(first.getHeader("X-Request-ID")).isNotEqualTo(second.getHeader("X-Request-ID"));
    }

    @Test void internalErrorReasonsAndExceptionMessagesStayOutOfResponseAndLogs() {
        Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        var appender = new ListAppender<ILoggingEvent>(); appender.start(); logger.addAppender(appender);
        try {
            var handler = new GlobalExceptionHandler();
            var generic = handler.handleGeneral(new IllegalStateException("password-secret",
                    new IllegalArgumentException("email-personal-value")));
            var explicit = handler.handleResponseStatus(new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "database-credential-secret"));
            assertThat(generic.getStatusCode().value()).isEqualTo(500);
            assertThat(explicit.getStatusCode().value()).isEqualTo(503);
            assertThat(generic.getBody()).isEqualTo(explicit.getBody());
            assertThat(generic.getBody().toString()).doesNotContain("secret", "personal-value");
            assertThat(appender.list).hasSize(2);
            assertThat(appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList())
                    .allMatch(message -> !message.contains("secret") && !message.contains("personal-value"));
            assertThat(appender.list).allMatch(event -> event.getThrowableProxy() == null);
        } finally { logger.detachAppender(appender); appender.stop(); }
    }
}
