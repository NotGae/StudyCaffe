package com.notgae.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * POST-02 verification for default/development profile:
 * Swagger UI and OpenAPI JSON remain enabled and accessible.
 */
@Testcontainers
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
@Import(SwaggerDevExposureIntegrationTest.TestCacheConfig.class)
class SwaggerDevExposureIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("swagger_dev_test")
            .withUsername("test")
            .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestCacheConfig {
        @Bean
        @Primary
        CacheManager swaggerDevCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectProvider<OpenApiWebMvcResource> openApiResourceProvider;
    @Autowired ObjectProvider<SwaggerWelcomeWebMvc> swaggerWelcomeProvider;
    @MockitoBean RoomJoinAttemptLimiter joinAttemptLimiter;

    @Test
    void devProfile_swaggerUiAndOpenApiDocsAreEnabled() throws Exception {
        assertThat(openApiResourceProvider.getIfAvailable()).isNotNull();
        assertThat(swaggerWelcomeProvider.getIfAvailable()).isNotNull();

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.paths").exists());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Swagger UI")));

        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void devProfile_existingRestOauthCsrfAndWsUnaffected() throws Exception {
        mockMvc.perform(get("/api/study-rooms"))
                .andExpect(status().isOk());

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
