package com.campus.share;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import com.campus.share.config.EphemeralDatabaseTestGuard;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.context.ContextConfiguration;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_EPHEMERAL_DB_TESTS", matches = "true")
@ContextConfiguration(initializers = EphemeralDatabaseTestGuard.class)
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
