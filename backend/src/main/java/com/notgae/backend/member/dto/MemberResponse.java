package com.notgae.backend.member.dto;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;

import java.util.UUID;

public record MemberResponse(
        UUID id,
        String email,
        String name,
        String profileImage,
        OAuthProvider provider
) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(
                member.getId(),
                member.getEmail(),
                member.getName(),
                member.getProfileImage(),
                member.getProvider()
        );
    }
}