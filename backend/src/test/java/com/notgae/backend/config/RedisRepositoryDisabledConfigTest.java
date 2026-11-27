package com.notgae.backend.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.convert.RedisConverter;
import org.springframework.beans.factory.ObjectProvider;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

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
class RedisRepositoryDisabledConfigTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("redis_config_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired Environment environment;
    @Autowired RedisConnectionFactory redisConnectionFactory;
    @Autowired StringRedisTemplate stringRedisTemplate;
    @Autowired CacheManager cacheManager;
    @Autowired ObjectProvider<RedisConverter> redisConverterProvider;

    @Test
    @DisplayName("POST-13-B: spring.data.redis.repositories.enabled=false가 바인딩되고 RedisTemplate/CacheManager는 유지된다")
    void redisRepositoriesDisabled_andRedisTemplateAndCachePreserved() {
        assertThat(environment.getProperty("spring.data.redis.repositories.enabled"))
                .isEqualTo("false");
        assertThat(environment.getProperty("spring.cache.redis.repositories.enabled"))
                .isNull();
        assertThat(environment.getProperty("spring.cache.type"))
                .isEqualTo("redis");
        assertThat(environment.getProperty("spring.cache.redis.time-to-live"))
                .isEqualTo("10m");
        assertThat(environment.getProperty("spring.cache.redis.cache-null-values"))
                .isEqualTo("false");

        assertThat(redisConnectionFactory).isNotNull();
        assertThat(stringRedisTemplate).isNotNull();
        assertThat(cacheManager).isNotNull();
        // Redis Repository 자동설정이 비활성화되어 불필요한 RedisConverter/Repository 빈이 생성되지 않아야 함
        assertThat(redisConverterProvider.getIfAvailable()).isNull();
    }
}
