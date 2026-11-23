package com.notgae.backend.member.service;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OAuthMemberService {

    private final MemberRepository memberRepository;
    private final EntityManager entityManager;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Member getOrCreate(
            OAuthProvider provider,
            OAuth2UserInfo userInfo
    ) {
        String providerId = userInfo.getProviderId();

        if (providerId == null || providerId.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info"),
                    "OAuth2 사용자 식별자가 유효하지 않습니다."
            );
        }

        return memberRepository
                .findByProviderAndProviderId(provider, providerId)
                .map(member -> updateProfile(member, userInfo))
                .orElseGet(() -> {
                    lockIdentity(provider, providerId);

                    // 잠금 대기 중 다른 트랜잭션이
                    // 회원을 생성했을 수 있으므로 재조회한다.
                    return memberRepository
                            .findByProviderAndProviderId(provider, providerId)
                            .map(member -> updateProfile(member, userInfo))
                            .orElseGet(() -> {
                                // 기존 회원과 잠금 대기 중 생성된 회원은 검증 대상이 아니다.
                                if (provider == OAuthProvider.NAVER
                                        && (userInfo.getEmail() == null || userInfo.getEmail().isBlank()
                                        || userInfo.getName() == null || userInfo.getName().isBlank())) {
                                    throw new OAuth2AuthenticationException(
                                            new OAuth2Error("invalid_user_info"),
                                            "Naver 신규 가입에 필요한 이메일 또는 이름이 없습니다."
                                    );
                                }
                                return memberRepository.save(
                                            Member.createOAuthMember(
                                                    userInfo.getEmail(),
                                                    userInfo.getName(),
                                                    userInfo.getProfileImage(),
                                                    MemberRole.ROLE_USER,
                                                    provider,
                                                    providerId
                                            )
                                    );
                            });
                });
    }


    private Member updateProfile(
            Member member,
            OAuth2UserInfo userInfo
    ) {
        if (member.getProvider() == OAuthProvider.NAVER) {
            // Naver 선택 정보가 누락되면 기존 프로필 보존
            member.updateOAuthProfile(
                    preserveIfMissing(userInfo.getEmail(), member.getEmail()),
                    preserveIfMissing(userInfo.getName(), member.getName()),
                    preserveIfMissing(
                            userInfo.getProfileImage(),
                            member.getProfileImage()
                    )
            );
        } else {
            // Google은 기존 갱신 정책 유지
            member.updateOAuthProfile(
                    userInfo.getEmail(),
                    userInfo.getName(),
                    userInfo.getProfileImage()
            );
        }

        return member;
    }

    private String preserveIfMissing(String incoming, String existing) {
        return incoming == null || incoming.isBlank()
                ? existing
                : incoming;
    }


    private void lockIdentity(
            OAuthProvider provider,
            String providerId
    ) {
        String identity = "oauth-member:"
                + provider.name()
                + ":"
                + providerId.length()
                + ":"
                + providerId;

        entityManager.createNativeQuery(
                        """
                        SELECT pg_advisory_xact_lock(
                            hashtextextended(CAST(:identity AS text), 0)
                        )
                        """
                ).setParameter("identity", identity)
                .getSingleResult();
    }
}