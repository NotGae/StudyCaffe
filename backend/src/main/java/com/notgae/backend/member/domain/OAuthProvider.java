package com.notgae.backend.member.domain;

public enum OAuthProvider {
    GOOGLE,
    NAVER,
    GUEST;

    public static OAuthProvider from(String registrationId) {
        return switch (registrationId.toLowerCase()) {
            case "google" -> GOOGLE;
            case "naver" -> NAVER;
            default -> throw new IllegalArgumentException(
                    "Unsupported OAuth provider: " + registrationId
            );
        };
    }
}
