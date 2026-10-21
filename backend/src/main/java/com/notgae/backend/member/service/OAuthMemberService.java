package com.notgae.backend.member.service;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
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

        return memberRepository
                .findByProviderAndProviderId(
                        provider,
                        userInfo.getProviderId()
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
                                        userInfo.getProviderId()
                                )
                        )
                );
    }
}