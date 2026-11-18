package com.notgae.backend.auth.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import jakarta.servlet.http.Cookie;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real servlet security chain and cookie/header exchange; no csrf() shortcut. */
@WebMvcTest(CsrfIntegrationTest.Probe.class)
@Import({SecurityConfig.class, CsrfController.class, CsrfIntegrationTest.Probe.class})
class CsrfIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired FilterChainProxy chain;
    @MockitoBean CustomOAuth2UserService users;
    @MockitoBean ClientRegistrationRepository registrations;
    static final AtomicInteger effects = new AtomicInteger();

    @RestController
    static class Probe {
        @RequestMapping("/api/csrf-probe")
        void mutate() { effects.incrementAndGet(); }
        @RequestMapping("/api/csrf-probe/forbidden")
        void forbidden() { throw new BusinessException(ErrorCode.ROOM_OWNER_ONLY); }
    }

    @BeforeEach void reset() { effects.set(0); }

    MockHttpSession signedIn() {
        var session = new MockHttpSession();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("fixture-user", null, java.util.List.of()));
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }

    Cookie token() throws Exception {
        var result = mvc.perform(get("/api/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(""))
                .andReturn();
        var cookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        assertThat(cookie.getValue()).isNotBlank();
        return cookie;
    }

    @Test void anonymousBootstrapIssuesReadableHostOnlyCookie() throws Exception {
        var cookie = token();
        assertThat(cookie.isHttpOnly()).isFalse();
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getDomain()).isNull();
    }

    @ParameterizedTest @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void missingTokenRejectsUnsafeRequestWithoutEffects(String method) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), "/api/csrf-probe").session(signedIn()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.title").value("CSRF_INVALID"));
        assertThat(effects).hasValue(0);
    }

    @ParameterizedTest @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void realCookieAndHeaderPermitUnsafeRequest(String method) throws Exception {
        var cookie = token();
        mvc.perform(request(HttpMethod.valueOf(method), "/api/csrf-probe").session(signedIn())
                        .cookie(cookie).header("X-XSRF-TOKEN", cookie.getValue()))
                .andExpect(status().isOk());
        assertThat(effects).hasValue(1);
    }

    @Test void mismatchedTokenDoesNotLeakValuesOrMutate() throws Exception {
        var cookie = token();
        var response = mvc.perform(post("/api/csrf-probe").session(signedIn()).cookie(cookie)
                        .header("X-XSRF-TOKEN", "fixture-mismatch"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.title").value("CSRF_INVALID"))
                .andExpect(jsonPath("$.status").value(403)).andReturn().getResponse();
        assertThat(response.getContentAsString()).doesNotContain(cookie.getValue(), "fixture-mismatch");
        assertThat(effects).hasValue(0);
    }

    @Test void businessForbiddenRemainsDistinct() throws Exception {
        var cookie = token();
        mvc.perform(post("/api/csrf-probe/forbidden").session(signedIn()).cookie(cookie)
                        .header("X-XSRF-TOKEN", cookie.getValue()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.title").value("ROOM_OWNER_ONLY"));
    }

    @Test void logoutRequiresTokenAndAllowsFreshBootstrap() throws Exception {
        var session = signedIn();
        var cookie = token();
        mvc.perform(post("/api/logout").session(session).cookie(cookie))
                .andExpect(status().isForbidden());
        assertThat(session.isInvalid()).isFalse();
        var response = mvc.perform(post("/api/logout").session(session).cookie(cookie)
                        .header("X-XSRF-TOKEN", cookie.getValue()))
                .andExpect(status().isNoContent()).andReturn().getResponse();
        assertThat(session.isInvalid()).isTrue();
        assertThat(response.getCookie("XSRF-TOKEN").getMaxAge()).isZero();
        assertThat(token().getValue()).isNotEqualTo(cookie.getValue());
    }

    @Test void getLogoutDoesNotTerminateSession() throws Exception {
        var session = signedIn();
        mvc.perform(get("/api/logout").session(session)).andReturn();
        assertThat(session.isInvalid()).isFalse();
        assertThat(session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)).isNotNull();
    }

    @Test void configuredOAuthLoginStrategyRotatesCookie() throws Exception {
        var old = token();
        var filter = chain.getFilterChains().stream().flatMap(c -> c.getFilters().stream())
                .filter(OAuth2LoginAuthenticationFilter.class::isInstance).findFirst().orElseThrow();
        var strategy = (SessionAuthenticationStrategy) ReflectionTestUtils.getField(filter, "sessionStrategy");
        var request = new MockHttpServletRequest();
        request.setSession(signedIn());
        request.setCookies(old);
        var response = new MockHttpServletResponse();
        // Exercise the strategy installed on the real OAuth filter, not an OAuth-provider round trip.
        strategy.onAuthentication(UsernamePasswordAuthenticationToken.authenticated("fixture-user", null, java.util.List.of()), request, response);
        var cookies = java.util.Arrays.stream(response.getCookies()).filter(c -> c.getName().equals("XSRF-TOKEN")).toList();
        assertThat(cookies).anyMatch(c -> c.getMaxAge() == 0);
        var fresh = cookies.stream().filter(c -> !c.getValue().isEmpty()).reduce((a, b) -> b).orElseGet(() -> {
            try { return token(); } catch (Exception e) { throw new AssertionError(e); }
        });
        assertThat(fresh.getValue()).isNotEqualTo(old.getValue());
        mvc.perform(post("/api/csrf-probe").session(signedIn()).cookie(fresh)
                        .header("X-XSRF-TOKEN", old.getValue()))
                .andExpect(status().isForbidden());
        assertThat(effects).hasValue(0);
    }

    @Test
    void configuredOAuthLoginStrategy_changesSessionIdAndPreservesAttributes()
            throws Exception {

        // 1. 로그인 이전의 HTTP 세션
        MockHttpSession session = new MockHttpSession();

        String oldSessionId = session.getId();

        // 기존 세션에 저장된 값
        session.setAttribute(
                "qa2.session.marker",
                "preserved"
        );

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setSession(session);

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        // 2. 실제 SecurityConfig에 등록된
        // OAuth2 로그인 필터 확인
        var filter = chain.getFilterChains()
                .stream()
                .flatMap(filters ->
                        filters.getFilters().stream()
                )
                .filter(
                        OAuth2LoginAuthenticationFilter.class::isInstance
                )
                .findFirst()
                .orElseThrow();

        var strategy = (SessionAuthenticationStrategy)
                ReflectionTestUtils.getField(
                        filter,
                        "sessionStrategy"
                );

        assertThat(strategy).isNotNull();

        // 3. 로그인 성공 시 실행되는 전략 호출
        strategy.onAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "fixture-user",
                        null,
                        java.util.List.of()
                ),
                request,
                response
        );

        // 4. 세션 ID가 변경되어야 한다.
        assertThat(session.getId())
                .isNotEqualTo(oldSessionId);

        // 5. 기존 세션 속성은 유지되어야 한다.
        assertThat(session.getAttribute(
                "qa2.session.marker"
        )).isEqualTo("preserved");

        // 6. 세션 자체가 폐기되는 것은 아니다.
        assertThat(session.isInvalid()).isFalse();

        assertThat(request.getSession(false))
                .isSameAs(session);
    }
}
