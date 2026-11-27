package com.notgae.backend.auth.oauth2;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.service.OAuthMemberService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomOAuth2UserServiceTest {

    private static OAuth2UserRequest userRequest(String registrationId) {
        ClientRegistration registration = ClientRegistration.withRegistrationId(registrationId)
                .clientId("test-client")
                .clientSecret("test-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/" + registrationId)
                .authorizationUri("https://provider.example/auth")
                .tokenUri("https://provider.example/token")
                .userInfoUri("https://provider.example/userinfo")
                .userNameAttributeName(registrationId.equals("naver") ? "response" : "sub")
                .build();
        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "token",
                Instant.now(),
                Instant.now().plusSeconds(3600)
        );
        return new OAuth2UserRequest(registration, token);
    }

    private static CustomOAuth2UserService serviceReturning(
            OAuthMemberService memberService,
            OAuth2User delegateUser
    ) {
        return new CustomOAuth2UserService(memberService) {
            @Override
            public OAuth2User loadUser(OAuth2UserRequest userRequest) {
                return super.loadUser(userRequest);
            }
        };
    }

    @ParameterizedTest
    @EnumSource(MemberRole.class)
    @DisplayName("POST-13-A: DB Member.role(ROLE_USER/ROLE_MANAGER/ROLE_ADMIN)이 CustomOAuth2User 권한으로 매핑되고 외부 OAuth 권한은 제외된다")
    void loadUser_mapsDbMemberRoleAndIgnoresExternalProviderAuthorities(MemberRole role) {
        OAuthMemberService memberService = mock(OAuthMemberService.class);
        UUID memberId = UUID.randomUUID();
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(memberId);
        when(member.getRole()).thenReturn(role);
        when(memberService.getOrCreate(eq(OAuthProvider.GOOGLE), any())).thenReturn(member);

        OAuth2User externalUser = new DefaultOAuth2User(
                List.of(
                        new SimpleGrantedAuthority("OAUTH2_USER"),
                        new SimpleGrantedAuthority("SCOPE_email"),
                        new SimpleGrantedAuthority("ROLE_EXTERNAL_ADMIN")
                ),
                Map.of("sub", "google-123", "email", "user@test.local", "name", "테스터", "role", "ROLE_ADMIN"),
                "sub"
        );

        CustomOAuth2UserService service = new CustomOAuth2UserService(memberService) {
            @Override
            OAuth2User fetchOAuth2User(OAuth2UserRequest userRequest) {
                return externalUser;
            }
        };

        OAuth2User result = service.loadUser(userRequest("google"));

        assertThat(result).isInstanceOf(CustomOAuth2User.class);
        assertThat(result.getName()).isEqualTo(memberId.toString());
        assertThat(result.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly(role.name());
    }

    @Test
    @DisplayName("POST-13-A: Naver 로그인에서도 외부 프로필과 무관하게 DB Member.role이 적용된다")
    void naverLogin_usesDbMemberRole() {
        OAuthMemberService memberService = mock(OAuthMemberService.class);
        UUID memberId = UUID.randomUUID();
        Member member = mock(Member.class);
        when(member.getId()).thenReturn(memberId);
        when(member.getRole()).thenReturn(MemberRole.ROLE_USER);
        when(memberService.getOrCreate(eq(OAuthProvider.NAVER), any())).thenReturn(member);

        OAuth2User externalNaverUser = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("OAUTH2_USER"), new SimpleGrantedAuthority("ROLE_ADMIN")),
                Map.of("response", Map.of("id", "naver-1", "email", "naver@test.local", "name", "네이버회원")),
                "response"
        );
        CustomOAuth2UserService service = new CustomOAuth2UserService(memberService) {
            @Override
            OAuth2User fetchOAuth2User(OAuth2UserRequest userRequest) {
                return externalNaverUser;
            }
        };

        OAuth2User result = service.loadUser(userRequest("naver"));

        assertThat(result).isInstanceOf(CustomOAuth2User.class);
        assertThat(((CustomOAuth2User) result).getMemberId()).isEqualTo(memberId);
        assertThat(result.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }
}
