package com.notgae.backend.member.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.dto.MemberResponse;
import com.notgae.backend.member.service.MemberQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MemberController {

    private final MemberQueryService memberQueryService;

    @GetMapping("/me")
    public MemberResponse me(
            @AuthenticationPrincipal CustomOAuth2User principal
    ) {

        return memberQueryService.getMember(
                principal.getMemberId()
        );
    }
}