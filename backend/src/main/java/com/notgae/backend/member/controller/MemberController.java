package com.notgae.backend.member.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.dto.MemberProfileUpdateRequest;
import com.notgae.backend.member.dto.MemberResponse;
import com.notgae.backend.member.service.MemberAccountService;
import com.notgae.backend.member.service.MemberQueryService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MemberController {

    private final MemberQueryService memberQueryService;
    private final MemberAccountService memberAccountService;

    @GetMapping("/me")
    public MemberResponse me(
            @AuthenticationPrincipal CustomOAuth2User principal
    ) {
        return memberQueryService.getMember(
                principal.getMemberId()
        );
    }

    @PatchMapping("/me")
    public MemberResponse updateProfile(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @Valid @RequestBody MemberProfileUpdateRequest request
    ) {
        return memberAccountService.updateNickname(
                principal.getMemberId(),
                request.name()
        );
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(
            @AuthenticationPrincipal CustomOAuth2User principal,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        memberAccountService.withdraw(principal.getMemberId());

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        Cookie jsession = new Cookie("JSESSIONID", "");
        jsession.setPath("/");
        jsession.setHttpOnly(true);
        jsession.setMaxAge(0);
        response.addCookie(jsession);

        return ResponseEntity.noContent().build();
    }
}