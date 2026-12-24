package com.notgae.backend.config;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.studyroom.service.StudyRoomGuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomOAuth2UserService customOAuth2UserService;
    private final ObjectProvider<StudyRoomGuestService> guestServiceProvider;

    private static final AuthorizationManager<RequestAuthorizationContext> NON_GUEST_AUTHENTICATED =
            (authentication, context) -> {
                Authentication auth = authentication.get();
                boolean allowed = auth != null
                        && auth.isAuthenticated()
                        && !(auth instanceof AnonymousAuthenticationToken)
                        && auth.getAuthorities().stream()
                                .noneMatch(a -> "ROLE_GUEST".equals(a.getAuthority()));
                return new AuthorizationDecision(allowed);
            };

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${springdoc.swagger-ui.enabled:true}") boolean swaggerUiEnabled,
            @Value("${springdoc.api-docs.enabled:true}") boolean apiDocsEnabled,
            @Value("${server.port:8080}") int serverPort,
            @Value("${management.server.port:-1}") int managementPort
    ) throws Exception {

        http
                .csrf(csrf -> csrf.spa())

                .requestCache(cache -> cache
                        .requestCache(new NullRequestCache())
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(request ->
                                managementPort > 0
                                        && managementPort != serverPort
                                        && request.getLocalPort() == managementPort
                                        && ("/actuator/health".equals(request.getRequestURI())
                                        || "/actuator/prometheus".equals(request.getRequestURI()))
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/csrf").permitAll()
                        // OAuth 시작 / callback
                        .requestMatchers(
                                "/oauth2/**",
                                "/login/oauth2/**",
                                "/error"
                        ).permitAll()

                        .requestMatchers("/ws", "/ws/**")
                        .authenticated()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/study-rooms/members/me"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/study-rooms",
                                "/api/study-rooms/*"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/study-rooms/*/guest-join"
                        ).permitAll()

                        // 게스트(ROLE_GUEST)는 공부 세션·통계·방 생성·프로필 수정/탈퇴 불가
                        .requestMatchers(
                                "/api/study-sessions/**",
                                "/api/study-statistics/**"
                        ).access(NON_GUEST_AUTHENTICATED)

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/study-rooms"
                        ).access(NON_GUEST_AUTHENTICATED)

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/me"
                        ).access(NON_GUEST_AUTHENTICATED)

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/me"
                        ).access(NON_GUEST_AUTHENTICATED)

                        .requestMatchers(
                                "/swagger-ui",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).access((authentication, context) ->
                                new org.springframework.security.authorization.AuthorizationDecision(swaggerUiEnabled)
                        )

                        .requestMatchers(
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml"
                        ).access((authentication, context) ->
                                new org.springframework.security.authorization.AuthorizationDecision(apiDocsEnabled)
                        )

                        .requestMatchers("/api/study-rooms/**")
                        .authenticated()

                        // 나머지 API 로그인 필요
                        .requestMatchers("/api/**").authenticated()

                        // 명시적으로 허용·인증된 경로 외에는 기본 차단
                        .anyRequest().denyAll()
                )

                .oauth2Login(oauth -> oauth
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService)
                        )
                        .defaultSuccessUrl("/", true)
                )
                .logout(logout -> logout
                        .logoutUrl("/api/logout")
                        .addLogoutHandler((request, response, authentication) -> {
                            if (authentication != null
                                    && authentication.getPrincipal() instanceof CustomOAuth2User user
                                    && authentication.getAuthorities().stream()
                                            .anyMatch(a -> "ROLE_GUEST".equals(a.getAuthority()))) {
                                StudyRoomGuestService guestService = guestServiceProvider.getIfAvailable();
                                if (guestService != null) {
                                    guestService.cleanupGuestOnLogout(user.getMemberId());
                                }
                            }
                        })
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            response.setStatus(HttpStatus.NO_CONTENT.value());
                        })
                )

                // 인증 안 된 API 요청은 redirect하지 않고 401
                .exceptionHandling(exception -> exception
                        .accessDeniedHandler((request, response, denied) -> {
                            if (denied instanceof CsrfException) {
                                response.setStatus(HttpStatus.FORBIDDEN.value());
                                response.setContentType("application/problem+json");
                                response.setCharacterEncoding("UTF-8");
                                response.setHeader("Cache-Control", "no-store");
                                // Fixed ProblemDetail fields: never serialize the exception's token values.
                                response.getWriter().write("""
                                        {"type":"about:blank","title":"CSRF_INVALID","status":403,"detail":"CSRF token is missing or invalid."}
                                        """);
                            } else {
                                new AccessDeniedHandlerImpl().handle(request, response, denied);
                            }
                        })
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )
                );

        return http.build();
    }
}
