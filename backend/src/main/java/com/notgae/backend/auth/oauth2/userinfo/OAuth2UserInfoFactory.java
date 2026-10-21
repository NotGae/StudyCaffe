package com.notgae.backend.auth.oauth2.userinfo;

import java.util.Map;

public final class OAuth2UserInfoFactory {

    private OAuth2UserInfoFactory() {
    }

    public static OAuth2UserInfo create(
            String registrationId,
            Map<String, Object> attributes
    ) {

        return switch (registrationId.toLowerCase()) {

            case "google" ->
                    new GoogleOAuth2UserInfo(attributes);

            case "naver" ->
                    new NaverOAuth2UserInfo(attributes);

            default ->
                    throw new IllegalArgumentException(
                            "Unsupported OAuth provider: " + registrationId
                    );
        };
    }
}