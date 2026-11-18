package com.notgae.backend.member.service;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuthMemberServiceTest {

    @Mock
    MemberRepository memberRepository;

    @Mock
    OAuth2UserInfo userInfo;

    @InjectMocks
    OAuthMemberService service;

    @Test
    void existingProviderIdentity_reusesMember() {

        Member existing = Member.createOAuthMember(
                "old@example.test",
                "기존 사용자",
                null,
                MemberRole.ROLE_USER,
                OAuthProvider.GOOGLE,
                "google-123"
        );

        when(userInfo.getProviderId())
                .thenReturn("google-123");
        when(userInfo.getEmail())
                .thenReturn("new@example.test");
        when(userInfo.getName())
                .thenReturn("수정된 사용자");

        when(memberRepository.findByProviderAndProviderId(
                OAuthProvider.GOOGLE,
                "google-123"
        )).thenReturn(Optional.of(existing));

        Member result = service.getOrCreate(
                OAuthProvider.GOOGLE,
                userInfo
        );

        // 기존 계정을 새로 생성하지 않는다.
        assertThat(result).isSameAs(existing);

        assertThat(result.getEmail())
                .isEqualTo("new@example.test");
        assertThat(result.getName())
                .isEqualTo("수정된 사용자");
        assertThat(result.getRole())
                .isEqualTo(MemberRole.ROLE_USER);

        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void sameProviderId_inDifferentProvider_isDistinctIdentity() {

        when(userInfo.getProviderId())
                .thenReturn("shared-123");
        when(userInfo.getEmail())
                .thenReturn("same@example.test");
        when(userInfo.getName())
                .thenReturn("네이버 사용자");

        when(memberRepository.findByProviderAndProviderId(
                OAuthProvider.NAVER,
                "shared-123"
        )).thenReturn(Optional.empty());

        when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        Member result = service.getOrCreate(
                OAuthProvider.NAVER,
                userInfo
        );

        assertThat(result.getProvider())
                .isEqualTo(OAuthProvider.NAVER);
        assertThat(result.getProviderId())
                .isEqualTo("shared-123");

        verify(memberRepository)
                .findByProviderAndProviderId(
                        OAuthProvider.NAVER,
                        "shared-123"
                );

        verify(memberRepository, never())
                .findByProviderAndProviderId(
                        eq(OAuthProvider.GOOGLE),
                        anyString()
                );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void invalidProviderId_isRejectedBeforeDatabaseAccess(
            String providerId
    ) {

        when(userInfo.getProviderId())
                .thenReturn(providerId);

        assertThatThrownBy(() ->
                service.getOrCreate(
                        OAuthProvider.GOOGLE,
                        userInfo
                )
        ).isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining(
                        "사용자 식별자가 유효하지 않습니다"
                );

        // 비정상 식별자로 회원 조회·생성하지 않는다.
        verifyNoInteractions(memberRepository);
    }
}
