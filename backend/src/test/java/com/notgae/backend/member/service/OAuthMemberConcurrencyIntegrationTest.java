package com.notgae.backend.member.service;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test",
                "spring.security.oauth2.client.registration.google.client-secret=test",
                "spring.security.oauth2.client.registration.naver.client-id=test",
                "spring.security.oauth2.client.registration.naver.client-secret=test"
        }
)
@Import(OAuthMemberConcurrencyIntegrationTest.TestConfig.class)
class OAuthMemberConcurrencyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("oauth_concurrency_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired
    OAuthMemberService oauthMemberService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private OAuth2UserInfo userInfo(String providerId) {
        return new OAuth2UserInfo() {

            @Override
            public String getProviderId() {
                return providerId;
            }

            @Override
            public String getEmail() {
                return "concurrent@example.test";
            }

            @Override
            public String getName() {
                return "동시 가입 테스트";
            }

            @Override
            public String getProfileImage() {
                return null;
            }
        };
    }

    @Test
    void concurrentFirstLogin_createsOnlyOneMember()
            throws Exception {

        // 여러 번 반복하여 동시 가입 경합을 검증한다.
        for (int attempt = 0; attempt < 5; attempt++) {

            String providerId =
                    "concurrent-" + UUID.randomUUID();

            OAuth2UserInfo info = userInfo(providerId);

            ExecutorService executor =
                    Executors.newFixedThreadPool(2);

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            try {
                Future<Member> first = executor.submit(() -> {
                    ready.countDown();

                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new AssertionError(
                                "첫 번째 요청 준비 시간 초과"
                        );
                    }

                    return oauthMemberService.getOrCreate(
                            OAuthProvider.GOOGLE,
                            info
                    );
                });

                Future<Member> second = executor.submit(() -> {
                    ready.countDown();

                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new AssertionError(
                                "두 번째 요청 준비 시간 초과"
                        );
                    }

                    return oauthMemberService.getOrCreate(
                            OAuthProvider.GOOGLE,
                            info
                    );
                });

                assertThat(
                        ready.await(10, TimeUnit.SECONDS)
                ).isTrue();

                // 두 요청을 동시에 출발시킨다.
                start.countDown();

                Member memberA =
                        first.get(30, TimeUnit.SECONDS);

                Member memberB =
                        second.get(30, TimeUnit.SECONDS);

                // 두 요청 모두 같은 회원을 반환해야 한다.
                assertThat(memberA.getId()).isNotNull();

                assertThat(memberB.getId())
                        .isEqualTo(memberA.getId());

                // 실제 PostgreSQL에서 정확히 한 행만 존재해야 한다.
                Long count = jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM members
                        WHERE provider = ?
                          AND provider_id = ?
                        """,
                        Long.class,
                        OAuthProvider.GOOGLE.name(),
                        providerId
                );

                assertThat(count).isEqualTo(1L);

            } finally {
                start.countDown();
                executor.shutdownNow();

                assertThat(
                        executor.awaitTermination(
                                10, TimeUnit.SECONDS
                        )
                ).isTrue();
            }
        }
    }
}
