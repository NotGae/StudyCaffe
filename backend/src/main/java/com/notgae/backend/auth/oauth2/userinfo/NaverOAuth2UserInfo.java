package com.notgae.backend.auth.oauth2.userinfo;

import java.util.Map;
import java.util.Objects;

public class NaverOAuth2UserInfo implements OAuth2UserInfo {

    private final Map<String, Object> response;

    @SuppressWarnings("unchecked")
    public NaverOAuth2UserInfo(Map<String, Object> attributes) {

        Object responseObject = attributes.get("response");

        if (!(responseObject instanceof Map<?, ?>)) {
            throw new IllegalArgumentException(
                    "Invalid Naver OAuth2 response"
            );
        }

        this.response = (Map<String, Object>) responseObject;
    }

    @Override
    public String getProviderId() {
        return Objects.toString(response.get("id"), null);
    }

    @Override
    public String getEmail() {
        return Objects.toString(response.get("email"), null);
    }

    @Override
    public String getName() {
        String nickname = Objects.toString(response.get("nickname"), null);
        if (nickname != null && !nickname.isBlank()) {
            return nickname;
        }
        return Objects.toString(response.get("name"), null);
    }

    @Override
    public String getProfileImage() {
        return Objects.toString(response.get("profile_image"), null);
    }
}