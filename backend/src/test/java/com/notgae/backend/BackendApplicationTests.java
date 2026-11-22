package com.notgae.backend;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.service.MemberQueryService;
import com.notgae.backend.member.service.OAuthMemberService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

	@Autowired OAuthMemberService oauthMembers;
	@Autowired MemberQueryService memberQueries;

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

	@ParameterizedTest
	@EnumSource(value = OAuthProvider.class, names = {"GOOGLE", "NAVER"})
	void oauthMemberCreationUpdateAndLookupUseExistingServices(OAuthProvider provider) {
		var profile = mock(OAuth2UserInfo.class);
		when(profile.getProviderId()).thenReturn("ref-r1-" + UUID.randomUUID());
		when(profile.getEmail()).thenReturn("created@example.invalid");
		when(profile.getName()).thenReturn("Synthetic member");
		when(profile.getProfileImage()).thenReturn("https://example.invalid/created.png");

		// Real Spring services and PostgreSQL; each service call uses its own transaction.
		var created = oauthMembers.getOrCreate(provider, profile);
		assertThat(created.getId()).isNotNull();
		assertThat(created.getRole()).isEqualTo(MemberRole.ROLE_USER);
		var initial = memberQueries.getMember(created.getId());
		assertThat(initial.email()).isEqualTo("created@example.invalid");
		assertThat(initial.name()).isEqualTo("Synthetic member");
		assertThat(initial.profileImage()).isEqualTo("https://example.invalid/created.png");
		assertThat(initial.provider()).isEqualTo(provider);

		when(profile.getEmail()).thenReturn("updated@example.invalid");
		when(profile.getName()).thenReturn("Updated synthetic member");
		when(profile.getProfileImage()).thenReturn(null);
		var updated = oauthMembers.getOrCreate(provider, profile);
		assertThat(updated.getId()).isEqualTo(created.getId());
		var persisted = memberQueries.getMember(created.getId());
		assertThat(persisted.id()).isEqualTo(created.getId());
		assertThat(persisted.email()).isEqualTo("updated@example.invalid");
		assertThat(persisted.name()).isEqualTo("Updated synthetic member");
		if (provider == OAuthProvider.NAVER) {
			assertThat(persisted.profileImage())
					.isEqualTo("https://example.invalid/created.png");
		} else {
			assertThat(persisted.profileImage()).isNull();
		}
		assertThat(persisted.provider()).isEqualTo(provider);
	}
}
