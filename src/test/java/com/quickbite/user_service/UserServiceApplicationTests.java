package com.quickbite.user_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

@SpringBootTest
@ActiveProfiles("ci-test")
@ContextConfiguration(initializers = PostgreSqlReadiness.class)
class UserServiceApplicationTests {

	@Test
	void contextLoads() {
	}
}
