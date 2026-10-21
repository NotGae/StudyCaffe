package com.notgae.backend.auth.oauth2.userinfo;

public interface OAuth2UserInfo {
    String getProviderId();

    String getEmail();

    String getName();

    String getProfileImage();
}
