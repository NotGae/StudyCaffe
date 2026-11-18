package com.notgae.backend.member.service;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OAuthMemberService {

    private final MemberRepository memberRepository;

    @Transactional
    public Member getOrCreate(
            OAuthProvider provider,
            OAuth2UserInfo userInfo
    ) {
        String providerId = userInfo.getProviderId();

        // 사용자 식별자가 없는 OAuth2 응답은 회원과 연결하지 않는다.
        if (providerId == null || providerId.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info"),
                    "OAuth2 사용자 식별자가 유효하지 않습니다."
            );
        }

        return memberRepository
                .findByProviderAndProviderId(
                        provider,
                        providerId
                )
                .map(member -> {
                    member.updateOAuthProfile(
                            userInfo.getEmail(),
                            userInfo.getName(),
                            userInfo.getProfileImage()
                    );

                    return member;
                })
                .orElseGet(() ->
                        memberRepository.save(
                                Member.createOAuthMember(
                                        userInfo.getEmail(),
                                        userInfo.getName(),
                                        userInfo.getProfileImage(),
                                        MemberRole.ROLE_USER,
                                        provider,
                                        providerId
                                )
                        )
                );
    }
}
