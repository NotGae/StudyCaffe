package com.notgae.backend.auth.oauth2.userinfo;

import java.util.Map;
import java.util.Objects;

public class GoogleOAuth2UserInfo implements OAuth2UserInfo{
    private final Map<String, Object> attributes;

    public GoogleOAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    @Override
    public String getProviderId() {
        return Objects.toString(attributes.get("sub"), null);
    }

    @Override
    public String getEmail() {
        return Objects.toString(attributes.get("email"), null);
    }

    @Override
    public String getName() {
        return Objects.toString(attributes.get("name"), null);
    }

    @Override
    public String getProfileImage() {
        return Objects.toString(attributes.get("picture"), null);
    }
}
