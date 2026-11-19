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
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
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

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void csrfCookieWithoutHeader_isRejected(String method)
            throws Exception {

        Cookie cookie = token();

        // 브라우저가 쿠키는 자동 전송하지만
        // CSRF 헤더를 보내지 않는 상황
        mvc.perform(
                        request(
                                HttpMethod.valueOf(method),
                                "/api/csrf-probe"
                        )
                                .session(signedIn())
                                .cookie(cookie)
                )
                .andExpect(status().isForbidden())
                .andExpect(
                        jsonPath("$.title").value("CSRF_INVALID")
                )
                .andExpect(
                        jsonPath("$.status").value(403)
                );

        // 요청이 Controller까지 도달하면 안 된다.
        assertThat(effects).hasValue(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void csrfHeaderWithoutCookie_isRejected(String method)
            throws Exception {

        Cookie cookie = token();

        // 토큰 문자열을 헤더로 전달하지만
        // 대응되는 CSRF 쿠키는 전달하지 않는다.
        mvc.perform(
                        request(
                                HttpMethod.valueOf(method),
                                "/api/csrf-probe"
                        )
                                .session(signedIn())
                                .header(
                                        "X-XSRF-TOKEN",
                                        cookie.getValue()
                                )
                )
                .andExpect(status().isForbidden())
                .andExpect(
                        jsonPath("$.title").value("CSRF_INVALID")
                )
                .andExpect(
                        jsonPath("$.status").value(403)
                );

        // 헤더 문자열만으로 보호를 우회할 수 없어야 한다.
        assertThat(effects).hasValue(0);
    }

    @Test
    void oauth2TamperedState_rejectsCallbackBeforeLogin()
            throws Exception {

        stubGoogleRegistration();

        MockHttpSession session = new MockHttpSession();

        String originalState = beginGoogleLogin(session);

        // 로그인 요청 때 생성한 state와 다른 값을 전달
        var result = mvc.perform(
                        get("/login/oauth2/code/google")
                                .session(session)
                                .param("code", "fake-authorization-code")
                                .param("state", originalState + "-tampered")
                )
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertOAuthStateMismatchRejected(
                session,
                originalState
        );

        // 인증 실패 경로로 이동
        assertThat(result.getResponse().getRedirectedUrl())
                .contains("error");

        // 잘못된 콜백 이후에도 로그인되지 않아야 한다.
        mvc.perform(
                        get("/api/me").session(session)
                )
                .andExpect(status().isUnauthorized());

        // 사용자 정보 조회 및 회원 생성 단계에 도달하지 않음
        verify(users, never()).loadUser(any());
    }

    @Test
    void oauth2StateFromAnotherSession_cannotAuthenticate()
            throws Exception {

        stubGoogleRegistration();

        MockHttpSession firstSession = new MockHttpSession();
        MockHttpSession secondSession = new MockHttpSession();

        // 각각 독립적으로 OAuth2 로그인 시작
        String firstState = beginGoogleLogin(firstSession);
        String secondState = beginGoogleLogin(secondSession);

        assertThat(firstState).isNotEqualTo(secondState);

        // 첫 번째 세션의 state로 두 번째 세션에 콜백 전송
        var result = mvc.perform(
                        get("/login/oauth2/code/google")
                                .session(secondSession)
                                .param("code", "fake-authorization-code")
                                .param("state", firstState)
                )
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertOAuthStateMismatchRejected(
                secondSession,
                secondState
        );

        assertThat(result.getResponse().getRedirectedUrl())
                .contains("error");

        // 다른 세션의 state를 사용해도 인증되지 않음
        mvc.perform(
                        get("/api/me").session(secondSession)
                )
                .andExpect(status().isUnauthorized());

        verify(users, never()).loadUser(any());
    }

    private void stubGoogleRegistration() {

        ClientRegistration google =
                ClientRegistration.withRegistrationId("google")
                        .clientId("qa2-test-client")
                        .clientSecret("qa2-test-secret")
                        .clientAuthenticationMethod(
                                ClientAuthenticationMethod.CLIENT_SECRET_BASIC
                        )
                        .authorizationGrantType(
                                AuthorizationGrantType.AUTHORIZATION_CODE
                        )
                        .redirectUri(
                                "{baseUrl}/login/oauth2/code/{registrationId}"
                        )
                        .scope("email", "profile")
                        .authorizationUri(
                                "https://accounts.google.com/o/oauth2/v2/auth"
                        )
                        .tokenUri(
                                "https://oauth2.googleapis.com/token"
                        )
                        .userInfoUri(
                                "https://www.googleapis.com/oauth2/v3/userinfo"
                        )
                        .userNameAttributeName("sub")
                        .clientName("Google")
                        .build();

        when(registrations.findByRegistrationId("google"))
                .thenReturn(google);
    }

    private String beginGoogleLogin(MockHttpSession session)
            throws Exception {

        var result = mvc.perform(
                        get("/oauth2/authorization/google")
                                .session(session)
                )
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String redirect = result.getResponse().getRedirectedUrl();

        assertThat(redirect)
                .isNotNull()
                .startsWith(
                        "https://accounts.google.com/o/oauth2/v2/auth"
                );

        String encodedState = UriComponentsBuilder
                .fromUriString(redirect)
                .build()
                .getQueryParams()
                .getFirst("state");

        assertThat(encodedState).isNotBlank();

        // URL 인코딩된 OAuth2 state를 원래 값으로 복원한다.
        String state = java.net.URLDecoder.decode(
                encodedState,
                java.nio.charset.StandardCharsets.UTF_8
        );

        assertThat(state).isNotBlank();

        // Spring Security가 해당 state를 실제 세션에
        // 보관했는지도 검사한다.
        MockHttpServletRequest callback =
                new MockHttpServletRequest(
                        "GET",
                        "/login/oauth2/code/google"
                );

        callback.setSession(session);
        callback.setParameter("state", state);

        var storedRequest =
                new HttpSessionOAuth2AuthorizationRequestRepository()
                        .loadAuthorizationRequest(callback);

        assertThat(storedRequest).isNotNull();
        assertThat(storedRequest.getState()).isEqualTo(state);

        return state;
    }

    private void assertOAuthStateMismatchRejected(
            MockHttpSession session,
            String originalState
    ) {
        // 실제 OAuth2 인증 필터의 실패 원인 검증
        Object failure = session.getAttribute(
                WebAttributes.AUTHENTICATION_EXCEPTION
        );

        assertThat(failure)
                .isInstanceOfSatisfying(
                        OAuth2AuthenticationException.class,
                        exception -> assertThat(
                                exception.getError().getErrorCode()
                        ).isEqualTo(
                                "authorization_request_not_found"
                        )
                );

        // 위조된 state 때문에 원래 인증 요청이
        // 소비되지 않았는지 확인
        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/login/oauth2/code/google"
                );

        request.setSession(session);
        request.setParameter("state", originalState);

        var remaining =
                new HttpSessionOAuth2AuthorizationRequestRepository()
                        .loadAuthorizationRequest(request);

        assertThat(remaining).isNotNull();
        assertThat(remaining.getState())
                .isEqualTo(originalState);
    }
}
