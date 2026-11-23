package com.notgae.backend.member.service;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.auth.oauth2.userinfo.NaverOAuth2UserInfo;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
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
                "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.notgae.backend.member.service.OAuthMemberConcurrencyIntegrationTest$InsertInspector",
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
        static org.springframework.beans.factory.config.BeanPostProcessor observeMemberLookups() {
            return new org.springframework.beans.factory.config.BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String beanName) {
                    if (!beanName.equals("memberRepository")) return bean;
                    org.springframework.aop.framework.ProxyFactory proxy = new org.springframework.aop.framework.ProxyFactory(bean);
                    proxy.addAdvice((org.aopalliance.intercept.MethodInterceptor) invocation -> {
                        Object result = invocation.proceed();
                        var observer = lookupObserver.get();
                        if (observer != null && invocation.getMethod().getName().equals("findByProviderAndProviderId")) {
                            @SuppressWarnings("unchecked")
                            Optional<Member> found = (Optional<Member>) result;
                            observer.accept(found);
                        }
                        return result;
                    });
                    return proxy.getProxy();
                }
            };
        }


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

    private static final ThreadLocal<java.util.function.Consumer<Optional<Member>>> lookupObserver = new ThreadLocal<>();

    @Autowired
    jakarta.persistence.EntityManager entityManager;

    @Autowired
    PlatformTransactionManager transactionManager;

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
    public static class InsertInspector implements StatementInspector {
        static final AtomicInteger memberInserts = new AtomicInteger();

        @Override
        public String inspect(String sql) {
            if (sql.toLowerCase(java.util.Locale.ROOT).contains("insert into members")) {
                memberInserts.incrementAndGet();
            }
            return sql;
        }
    }

    static Stream<Arguments> missingProfiles() {
        return Stream.of(
                Arguments.of(null, null),
                Arguments.of(null, "Valid name"),
                Arguments.of("", "Valid name"),
                Arguments.of(" \t", "Valid name"),
                Arguments.of("valid@example.test", null),
                Arguments.of("valid@example.test", ""),
                Arguments.of("valid@example.test", " \t")
        );
    }

    private OAuth2UserInfo naverInfo(String id, String email, String name, String image) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", id);
        response.put("email", email);
        response.put("name", name);
        response.put("profile_image", image);
        return new NaverOAuth2UserInfo(Map.of("response", response));
    }

    @ParameterizedTest
    @MethodSource("missingProfiles")
    void newNaverMember_missingRequiredProfile_rejectsWithoutInsert(String email, String name) {
        String id = "missing-" + UUID.randomUUID();
        InsertInspector.memberInserts.set(0);

        assertThatThrownBy(() -> oauthMemberService.getOrCreate(
                OAuthProvider.NAVER, naverInfo(id, email, name, null)))
                .isInstanceOfSatisfying(OAuth2AuthenticationException.class,
                        error -> assertThat(error.getError().getErrorCode()).isEqualTo("invalid_user_info"));

        assertThat(InsertInspector.memberInserts.get()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM members WHERE provider = 'NAVER' AND provider_id = ?",
                Long.class, id)).isZero();
    }

    @ParameterizedTest
    @MethodSource("missingProfiles")
    void existingNaverMember_missingRequiredProfile_preservesStoredValues(String email, String name) {
        String id = "existing-" + UUID.randomUUID();
        Member original = oauthMemberService.getOrCreate(OAuthProvider.NAVER,
                naverInfo(id, "saved@example.test", "Saved name", "https://example.test/avatar.png"));
        InsertInspector.memberInserts.set(0);

        Member result = oauthMemberService.getOrCreate(OAuthProvider.NAVER,
                naverInfo(id, email, name, null));

        assertThat(result.getId()).isEqualTo(original.getId());
        assertThat(result.getEmail()).isEqualTo(email == null || email.isBlank() ? "saved@example.test" : email);
        assertThat(result.getName()).isEqualTo(name == null || name.isBlank() ? "Saved name" : name);
        assertThat(result.getProfileImage()).isEqualTo("https://example.test/avatar.png");
        assertThat(InsertInspector.memberInserts.get()).isZero();
        Map<String, Object> stored = jdbcTemplate.queryForMap(
                "SELECT email, name, profile_image FROM members WHERE id = ?", original.getId());
        assertThat(stored.get("email")).isEqualTo(result.getEmail());
        assertThat(stored.get("name")).isEqualTo(result.getName());
        assertThat(stored.get("profile_image")).isEqualTo(result.getProfileImage());
    }

    @Test
    void newNaverMember_validRequiredProfile_allowsMissingImage() {
        String id = "valid-" + UUID.randomUUID();
        InsertInspector.memberInserts.set(0);
        Member member = oauthMemberService.getOrCreate(OAuthProvider.NAVER,
                naverInfo(id, "valid@example.test", "Valid name", null));
        assertThat(member.getId()).isNotNull();
        assertThat(member.getProfileImage()).isNull();
        assertThat(InsertInspector.memberInserts.get()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM members WHERE provider = 'NAVER' AND provider_id = ?",
                Long.class, id)).isEqualTo(1L);
    }

    static Stream<Arguments> forcedRaceCases() {
        return Stream.of(
                Arguments.of(OAuthProvider.GOOGLE, false),
                Arguments.of(OAuthProvider.GOOGLE, true),
                Arguments.of(OAuthProvider.NAVER, false),
                Arguments.of(OAuthProvider.NAVER, true)
        );
    }

    @ParameterizedTest
    @MethodSource("forcedRaceCases")
    void forcedInitialMiss_waitsForAdvisoryLockAndRecoversAfterCompletion(
            OAuthProvider provider, boolean rollbackFirst) throws Exception {
        String id = "forced-" + UUID.randomUUID();
        CountDownLatch bothMissed = new CountDownLatch(2);
        CountDownLatch holderReady = new CountDownLatch(1);
        CountDownLatch releaseHolder = new CountDownLatch(1);
        Set<Long> initialReaders = ConcurrentHashMap.newKeySet();
        Set<Integer> databasePids = ConcurrentHashMap.newKeySet();
        AtomicBoolean holderChosen = new AtomicBoolean();
        AtomicInteger postLockReads = new AtomicInteger();
        InsertInspector.memberInserts.set(0);

        // Keep the real repository query. Only pause AFTER both actual initial SELECTs miss.
        java.util.function.Consumer<Optional<Member>> afterLookup = found -> {
            if (initialReaders.add(Thread.currentThread().threadId())) {
                assertThat(found).isEmpty();
                assertThat(jdbcTemplate.queryForObject("SHOW transaction_isolation", String.class))
                        .isEqualTo("read committed");
                databasePids.add(jdbcTemplate.queryForObject("SELECT pg_backend_pid()", Integer.class));
                bothMissed.countDown();
                try {
                    assertThat(bothMissed.await(20, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(error);
                }
            } else {
                postLockReads.incrementAndGet();
            }
        };

        ExecutorService executor = Executors.newFixedThreadPool(3);
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        try {
            java.util.concurrent.Callable<Member> login = () -> {
                lookupObserver.set(afterLookup);
                try {
                    return transaction.execute(status -> {
                Member result = oauthMemberService.getOrCreate(provider, userInfo(id));
                if (holderChosen.compareAndSet(false, true)) {
                    // Exercise rollback of a real INSERT as well as transaction-lock release.
                    entityManager.flush();
                    holderReady.countDown();
                    try {
                        if (!releaseHolder.await(30, TimeUnit.SECONDS)) {
                            throw new AssertionError("Timed out waiting to complete lock holder");
                        }
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(error);
                    }
                    if (rollbackFirst) {
                        status.setRollbackOnly();
                    }
                }
                return result;
                    });
                } finally {
                    lookupObserver.remove();
                }
            };
            Future<Member> first = executor.submit(login);
            Future<Member> second = executor.submit(login);
            boolean ready = holderReady.await(25, TimeUnit.SECONDS);
            if (!ready) {
                if (first.isDone()) first.get();
                if (second.isDone()) second.get();
            }
            assertThat(ready).isTrue();
            assertThat(initialReaders).hasSize(2);
            assertThat(databasePids).hasSize(2);

            // Observe a real ungranted PostgreSQL lock; timing alone is not evidence of waiting.
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            Long waiters;
            do {
                waiters = jdbcTemplate.queryForObject(
                        "SELECT count(*) FROM pg_locks WHERE locktype = 'advisory' AND NOT granted AND pid IN (?, ?)",
                        Long.class, databasePids.toArray()[0], databasePids.toArray()[1]);
                if (waiters == 1L) break;
                Thread.sleep(25);
            } while (System.nanoTime() < deadline);
            assertThat(waiters).isEqualTo(1L);
            assertThat(first.isDone()).isFalse();
            assertThat(second.isDone()).isFalse();

            // A different id, or the same id at another provider, must not wait on this lock.
            Member otherId = executor.submit(() -> oauthMemberService.getOrCreate(
                    provider, userInfo(id + "-other"))).get(10, TimeUnit.SECONDS);
            OAuthProvider otherProvider = provider == OAuthProvider.GOOGLE ? OAuthProvider.NAVER : OAuthProvider.GOOGLE;
            Member otherProviderMember = executor.submit(() -> oauthMemberService.getOrCreate(
                    otherProvider, userInfo(id))).get(10, TimeUnit.SECONDS);
            assertThat(otherId.getId()).isNotNull();
            assertThat(otherProviderMember.getId()).isNotNull();

            releaseHolder.countDown();
            Member a = first.get(20, TimeUnit.SECONDS);
            Member b = second.get(20, TimeUnit.SECONDS);
            assertThat(a.getId()).isNotNull();
            assertThat(b.getId()).isNotNull();
            if (rollbackFirst) {
                assertThat(a.getId()).isNotEqualTo(b.getId());
            } else {
                assertThat(a.getId()).isEqualTo(b.getId());
            }
            assertThat(postLockReads.get()).isEqualTo(2);
            // Includes two independent identity INSERTs made while the holder was paused.
            assertThat(InsertInspector.memberInserts.get()).isEqualTo(rollbackFirst ? 4 : 3);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM members WHERE provider = ? AND provider_id = ?",
                    Long.class, provider.name(), id)).isEqualTo(1L);
            UUID storedId = jdbcTemplate.queryForObject(
                    "SELECT id FROM members WHERE provider = ? AND provider_id = ?",
                    UUID.class, provider.name(), id);
            assertThat(storedId).isIn(a.getId(), b.getId());
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM pg_locks WHERE locktype = 'advisory' AND pid IN (?, ?)",
                    Long.class, databasePids.toArray()[0], databasePids.toArray()[1])).isZero();
        } finally {
            releaseHolder.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
        }
    }

}
