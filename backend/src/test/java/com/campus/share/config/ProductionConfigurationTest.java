package com.campus.share.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.*;

class ProductionConfigurationTest {
    private ApplicationContextRunner productionDefaults() {
        // Test file defaults independently of CI's intentionally disposable datasource overrides.
        return new ApplicationContextRunner().withInitializer(context -> {
            var sources = context.getEnvironment().getPropertySources();
            sources.remove("systemEnvironment");
            sources.remove("systemProperties");
            new ConfigDataApplicationContextInitializer().initialize(context);
        }).withPropertyValues("spring.profiles.active=production");
    }

    @Test void productionValidatesSchemaAndDoesNotImportLocalCredentials() {
        productionDefaults()
                .run(context -> {
                    var env = context.getEnvironment();
                    assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
                    assertThat(env.getProperty("spring.config.import", "")).doesNotContain("application-local");
                    assertThat(env.getProperty("app.cors.allowed-origins")).isEmpty();
                    assertThat(env.getProperty("server.error.include-stacktrace")).isEqualTo("never");
                    assertThat(env.getProperty("server.error.include-message")).isEqualTo("never");
                    assertThat(env.getProperty("server.forward-headers-strategy")).isEqualTo("none");
                    assertThat(env.getProperty("app.auth.rate-limit.login-requests")).isEqualTo("30");
                    assertThat(env.getProperty("app.auth.rate-limit.register-requests")).isEqualTo("5");
                    assertThat(env.getProperty("app.session.cookie-secure")).isEqualTo("true");
                });
    }

    @Test void productionResolvesExplicitOriginAndPortConfiguration() {
        productionDefaults().withPropertyValues("CORS_ALLOWED_ORIGINS=https://campus.example", "PORT=9090")
                .run(context -> {
                    assertThat(context.getEnvironment().getProperty("app.cors.allowed-origins"))
                            .isEqualTo("https://campus.example");
                    assertThat(context.getEnvironment().getProperty("server.port")).isEqualTo("9090");
                });
    }
    @Test void parsesAnExactAllowlistAndRemovesDuplicates() {
        assertThat(SecurityConfig.parseAllowedOrigins(" https://campus.example, http://localhost:4200,https://campus.example "))
                .containsExactly("https://campus.example", "http://localhost:4200");
        assertThat(SecurityConfig.parseAllowedOrigins("  ")).isEmpty();
    }
    @ParameterizedTest
    @ValueSource(strings = {"*", "https://*.example", "null", "https://campus.example/", "https://campus.example/path",
            "https://user:secret@campus.example", "https://campus.example?x=1", "https://campus.example#x", 
            "ftp://campus.example", "https://campus.example,", "https://campus.example:99999"})
    void rejectsUnsafeOrMalformedCorsOrigins(String origin) {
        assertThatThrownBy(() -> SecurityConfig.parseAllowedOrigins(origin))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("CORS_ALLOWED_ORIGINS");
    }
}
