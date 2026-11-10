package com.notgae.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(properties = {
		"spring.jpa.hibernate.ddl-auto=validate",
		"spring.flyway.enabled=true",
		"spring.security.oauth2.client.registration.google.client-id=test",
		"spring.security.oauth2.client.registration.google.client-secret=test",
		"spring.security.oauth2.client.registration.naver.client-id=test",
		"spring.security.oauth2.client.registration.naver.client-secret=test",
		"notgae.playlist.recovery.enabled=false"
})
class BackendApplicationTests {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres =
			new PostgreSQLContainer("postgres:16-alpine")
					.withDatabaseName("backend_context_test")
					.withUsername("test")
					.withPassword("test");

	@Test
	void contextLoads() {
		// Spring ApplicationContext 정상 생성 확인
	}
}