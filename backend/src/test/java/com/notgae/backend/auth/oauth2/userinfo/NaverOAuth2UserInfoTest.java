package com.notgae.backend.auth.oauth2.userinfo;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NaverOAuth2UserInfoTest {

    @Test
    void usesNicknameAndProfileImageWhenNameIsOmitted() {
        NaverOAuth2UserInfo userInfo = new NaverOAuth2UserInfo(Map.of(
                "response", Map.of(
                        "id", "naver-123",
                        "email", "user@naver.com",
                        "nickname", "공부하는곰",
                        "profile_image", "https://ssl.pstatic.net/static/pwe/address/img_profile.png"
                )
        ));

        assertThat(userInfo.getProviderId()).isEqualTo("naver-123");
        assertThat(userInfo.getEmail()).isEqualTo("user@naver.com");
        assertThat(userInfo.getName()).isEqualTo("공부하는곰");
        assertThat(userInfo.getProfileImage())
                .isEqualTo("https://ssl.pstatic.net/static/pwe/address/img_profile.png");
    }

    @Test
    void prefersNicknameOverNameWhenBothExist() {
        NaverOAuth2UserInfo userInfo = new NaverOAuth2UserInfo(Map.of(
                "response", Map.of(
                        "id", "naver-123",
                        "nickname", "별명우선",
                        "name", "실명이름"
                )
        ));

        assertThat(userInfo.getName()).isEqualTo("별명우선");
    }

    @Test
    void fallsBackToNameWhenNicknameIsBlankOrMissing() {
        NaverOAuth2UserInfo blankNickname = new NaverOAuth2UserInfo(Map.of(
                "response", Map.of(
                        "id", "naver-123",
                        "nickname", "   ",
                        "name", "실명이름"
                )
        ));
        NaverOAuth2UserInfo missingNickname = new NaverOAuth2UserInfo(Map.of(
                "response", Map.of(
                        "id", "naver-123",
                        "name", "실명이름"
                )
        ));

        assertThat(blankNickname.getName()).isEqualTo("실명이름");
        assertThat(missingNickname.getName()).isEqualTo("실명이름");
    }
}
