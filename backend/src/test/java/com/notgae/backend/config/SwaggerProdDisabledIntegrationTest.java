package com.notgae.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.notgae.backend.studyroom.service.RoomJoinAttemptLimiter;
import org.junit.jupiter.api.Test;
import org.springdoc.webmvc.api.OpenApiWebMvcResource;
import org.springdoc.webmvc.ui.SwaggerWelcomeWebMvc;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * POST-02 verification for prod profile:
 * Springdoc OpenAPI & Swagger UI beans are genuinely disabled AND blocked by SecurityConfig,
 * while REST, OAuth, CSRF, and WebSocket endpoints remain intact.
 */
@Testcontainers
@ActiveProfiles("prod")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test-google-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-google-secret",
                "spring.security.oauth2.client.registration.naver.client-id=test-naver-id",
                "spring.security.oauth2.client.registration.naver.client-secret=test-naver-secret"
        }
)
@AutoConfigureMockMvc
@Import(SwaggerProdDisabledIntegrationTest.TestCacheConfig.class)
class SwaggerProdDisabledIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("swagger_prod_test")
            .withUsername("test")
            .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {
        @Bean
        @Primary
        CacheManager swaggerProdCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectProvider<OpenApiWebMvcResource> openApiResourceProvider;
    @Autowired ObjectProvider<SwaggerWelcomeWebMvc> swaggerWelcomeProvider;
    @MockitoBean RoomJoinAttemptLimiter joinAttemptLimiter;

    @Test
    void prodProfile_springdocBeansAreActuallyDisabled() {
        assertThat(openApiResourceProvider.getIfAvailable()).isNull();
        assertThat(swaggerWelcomeProvider.getIfAvailable()).isNull();
    }

    @Test
    void prodProfile_swaggerAndOpenApiPathsAndVariantsAreBlockedForAnonymousAndAuthenticated() throws Exception {
        String[] blockedPaths = {
                "/swagger-ui",
                "/swagger-ui/",
                "/swagger-ui/index.html",
                "/swagger-ui.html",
                "/v3/api-docs",
                "/v3/api-docs/",
                "/v3/api-docs/swagger-config",
                "/v3/api-docs.yaml"
        };

        for (String path : blockedPaths) {
            mockMvc.perform(get(path))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get(path).with(user("tester").roles("USER")))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void prodProfile_existingRestOauthCsrfAndWsRemainIntact() throws Exception {
        mockMvc.perform(get("/api/study-rooms"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/logout"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("CSRF_INVALID"));

        mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/ws"))
                .andExpect(status().isUnauthorized());
    }
}
