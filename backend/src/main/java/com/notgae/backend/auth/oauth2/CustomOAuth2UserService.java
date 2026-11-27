package com.notgae.backend.auth.oauth2;

import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfo;
import com.notgae.backend.auth.oauth2.userinfo.OAuth2UserInfoFactory;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.service.OAuthMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService
        extends DefaultOAuth2UserService {

    private final OAuthMemberService oauthMemberService;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest)
            throws OAuth2AuthenticationException {
        OAuth2User oauth2User = fetchOAuth2User(userRequest);

        String registrationId =
                userRequest
                        .getClientRegistration()
                        .getRegistrationId();

        OAuth2UserInfo userInfo =
                OAuth2UserInfoFactory.create(
                        registrationId,
                        oauth2User.getAttributes()
                );

        OAuthProvider provider =
                OAuthProvider.from(registrationId);

        Member member =
                oauthMemberService.getOrCreate(
                        provider,
                        userInfo
                );

        return new CustomOAuth2User(
                member.getId(),
                oauth2User.getAttributes(),
                List.of(new SimpleGrantedAuthority(member.getRole().name()))
        );
    }

    OAuth2User fetchOAuth2User(OAuth2UserRequest userRequest) {
        return super.loadUser(userRequest);
    }
}