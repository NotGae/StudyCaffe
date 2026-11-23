
package com.notgae.backend.member.service;

import com.notgae.backend.auth.oauth2.userinfo.NaverOAuth2UserInfo;
import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import java.util.Map;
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

    @Mock
    EntityManager entityManager;

    @Mock
    Query lockQuery;

    @InjectMocks
    OAuthMemberService service;

    private void mockAdvisoryLock() {
        when(entityManager.createNativeQuery(anyString()))
                .thenReturn(lockQuery);

        when(lockQuery.setParameter(eq("identity"), anyString()))
                .thenReturn(lockQuery);
    }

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

        assertThat(result).isSameAs(existing);
        assertThat(result.getEmail())
                .isEqualTo("new@example.test");
        assertThat(result.getName())
                .isEqualTo("수정된 사용자");
        assertThat(result.getRole())
                .isEqualTo(MemberRole.ROLE_USER);

        verify(memberRepository, never()).save(any(Member.class));

        // 기존 회원은 advisory lock 불필요
        verifyNoInteractions(entityManager);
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

        mockAdvisoryLock();

        when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Member result = service.getOrCreate(
                OAuthProvider.NAVER,
                userInfo
        );

        assertThat(result.getProvider())
                .isEqualTo(OAuthProvider.NAVER);
        assertThat(result.getProviderId())
                .isEqualTo("shared-123");

        // 신규 회원은 잠금 전후로 두 번 조회
        verify(memberRepository, times(2))
                .findByProviderAndProviderId(
                        OAuthProvider.NAVER,
                        "shared-123"
                );

        verify(memberRepository, never())
                .findByProviderAndProviderId(
                        eq(OAuthProvider.GOOGLE),
                        anyString()
                );

        verify(memberRepository).save(any(Member.class));
        verify(lockQuery).getSingleResult();
    }

    @Test
    void concurrentCreationAfterLock_reusesExistingMember() {
        Member createdByOtherTransaction = Member.createOAuthMember(
                "created@example.test",
                "먼저 가입한 사용자",
                null,
                MemberRole.ROLE_USER,
                OAuthProvider.GOOGLE,
                "google-concurrent"
        );

        when(userInfo.getProviderId())
                .thenReturn("google-concurrent");

        // 첫 조회: 회원 없음
        // 잠금 이후 재조회: 다른 요청이 생성한 회원 존재
        when(memberRepository.findByProviderAndProviderId(
                OAuthProvider.GOOGLE,
                "google-concurrent"
        )).thenReturn(
                Optional.empty(),
                Optional.of(createdByOtherTransaction)
        );

        mockAdvisoryLock();

        Member result = service.getOrCreate(
                OAuthProvider.GOOGLE,
                userInfo
        );

        assertThat(result).isSameAs(createdByOtherTransaction);

        // 중복 회원 INSERT 금지
        verify(memberRepository, never()).save(any(Member.class));

        verify(memberRepository, times(2))
                .findByProviderAndProviderId(
                        OAuthProvider.GOOGLE,
                        "google-concurrent"
                );

        verify(lockQuery).getSingleResult();
    }

    @Test
    void newMember_acquiresLockBeforeSaving() {
        when(userInfo.getProviderId())
                .thenReturn("new-google-user");
        when(userInfo.getEmail())
                .thenReturn("new@example.test");
        when(userInfo.getName())
                .thenReturn("신규 회원");

        when(memberRepository.findByProviderAndProviderId(
                OAuthProvider.GOOGLE,
                "new-google-user"
        )).thenReturn(Optional.empty());

        mockAdvisoryLock();

        when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Member result = service.getOrCreate(
                OAuthProvider.GOOGLE,
                userInfo
        );

        assertThat(result.getProviderId())
                .isEqualTo("new-google-user");

        var order = inOrder(
                memberRepository,
                entityManager,
                lockQuery
        );

        order.verify(memberRepository)
                .findByProviderAndProviderId(
                        OAuthProvider.GOOGLE,
                        "new-google-user"
                );

        order.verify(entityManager)
                .createNativeQuery(anyString());

        order.verify(lockQuery)
                .setParameter(eq("identity"), anyString());

        order.verify(lockQuery)
                .getSingleResult();

        order.verify(memberRepository)
                .findByProviderAndProviderId(
                        OAuthProvider.GOOGLE,
                        "new-google-user"
                );

        order.verify(memberRepository)
                .save(any(Member.class));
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

        verifyNoInteractions(memberRepository, entityManager);
    }

    @Test
    void existingNaverMember_missingProfileFields_preservesExistingValues() {
        Member existing = Member.createOAuthMember(
                "saved@example.test",
                "기존 네이버 사용자",
                "https://example.test/old.png",
                MemberRole.ROLE_USER,
                OAuthProvider.NAVER,
                "naver-123"
        );

        OAuth2UserInfo naverInfo = new NaverOAuth2UserInfo(
                Map.of("response", Map.of(
                        "id", "naver-123"
                ))
        );

        when(memberRepository.findByProviderAndProviderId(
                OAuthProvider.NAVER,
                "naver-123"
        )).thenReturn(Optional.of(existing));

        Member result = service.getOrCreate(
                OAuthProvider.NAVER,
                naverInfo
        );

        assertThat(result).isSameAs(existing);
        assertThat(result.getEmail()).isEqualTo("saved@example.test");
        assertThat(result.getName()).isEqualTo("기존 네이버 사용자");
        assertThat(result.getProfileImage())
                .isEqualTo("https://example.test/old.png");

        verify(memberRepository, never()).save(any(Member.class));
        verifyNoInteractions(entityManager);
    }

    @Test
    void existingNaverMember_partialProfile_updatesOnlyValidFields() {
        Member existing = Member.createOAuthMember(
                "old@example.test",
                "기존 이름",
                "https://example.test/old.png",
                MemberRole.ROLE_USER,
                OAuthProvider.NAVER,
                "naver-456"
        );

        OAuth2UserInfo naverInfo = new NaverOAuth2UserInfo(
                Map.of("response", Map.of(
                        "id", "naver-456",
                        "email", "new@example.test",
                        "name", "   ",
                        "profile_image", ""
                ))
        );

        when(memberRepository.findByProviderAndProviderId(
                OAuthProvider.NAVER,
                "naver-456"
        )).thenReturn(Optional.of(existing));

        Member result = service.getOrCreate(
                OAuthProvider.NAVER,
                naverInfo
        );

        assertThat(result.getEmail()).isEqualTo("new@example.test");
        assertThat(result.getName()).isEqualTo("기존 이름");
        assertThat(result.getProfileImage())
                .isEqualTo("https://example.test/old.png");

        verify(memberRepository, never()).save(any(Member.class));
        verifyNoInteractions(entityManager);
    }

    @Test
    void naverMemberFoundAfterLock_missingProfile_preservesExistingValues() {
        Member existing = Member.createOAuthMember(
                "saved@example.test", "Saved name", "https://example.test/avatar.png",
                OAuthProvider.NAVER, "naver-concurrent");
        OAuth2UserInfo info = new NaverOAuth2UserInfo(
                Map.of("response", Map.of("id", "naver-concurrent")));
        when(memberRepository.findByProviderAndProviderId(OAuthProvider.NAVER, "naver-concurrent"))
                .thenReturn(Optional.empty(), Optional.of(existing));
        mockAdvisoryLock();

        Member result = service.getOrCreate(OAuthProvider.NAVER, info);

        assertThat(result).isSameAs(existing);
        assertThat(result.getEmail()).isEqualTo("saved@example.test");
        assertThat(result.getName()).isEqualTo("Saved name");
        assertThat(result.getProfileImage()).isEqualTo("https://example.test/avatar.png");
        verify(memberRepository, never()).save(any(Member.class));
        var order = inOrder(memberRepository, lockQuery);
        order.verify(memberRepository).findByProviderAndProviderId(OAuthProvider.NAVER, "naver-concurrent");
        order.verify(lockQuery).getSingleResult();
        order.verify(memberRepository).findByProviderAndProviderId(OAuthProvider.NAVER, "naver-concurrent");
    }

}
