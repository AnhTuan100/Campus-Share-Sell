package com.campus.share.config;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

/** Runs before bean refresh so a rejected target cannot initialize a datasource. */
public final class EphemeralDatabaseTestGuard implements ApplicationContextInitializer<ConfigurableApplicationContext> {
    @Override public void initialize(ConfigurableApplicationContext context) {
        var env = context.getEnvironment();
        if (!"true".equals(System.getenv("RUN_EPHEMERAL_DB_TESTS"))
                || !"jdbc:postgresql://127.0.0.1:5432/campus_share_ci".equals(env.getProperty("spring.datasource.url"))
                || !"campus_share_ci".equals(env.getProperty("spring.datasource.username"))) {
            throw new IllegalStateException("Integration tests require the explicitly enabled loopback CI database");
        }
    }
}
