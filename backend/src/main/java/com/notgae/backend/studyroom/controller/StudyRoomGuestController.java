package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.studyroom.dto.StudyRoomGuestJoinRequest;
import com.notgae.backend.studyroom.dto.StudyRoomResponse;
import com.notgae.backend.studyroom.service.StudyRoomGuestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Tag(name = "StudyRoom", description = "게스트 스터디룸 입장 API")
@RestController
@RequestMapping("/api/study-rooms")
@RequiredArgsConstructor
public class StudyRoomGuestController {

    private final StudyRoomGuestService guestService;
    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    @Operation(summary = "게스트로 스터디룸 입장")
    @PostMapping("/{roomId}/guest-join")
    public ResponseEntity<StudyRoomResponse> joinAsGuest(
            @PathVariable Long roomId,
            @Valid @RequestBody StudyRoomGuestJoinRequest request,
            Authentication existingAuth,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        if (existingAuth != null
                && existingAuth.isAuthenticated()
                && existingAuth.getPrincipal() instanceof CustomOAuth2User) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "이미 로그인된 상태에서는 일반 입장을 이용해 주세요."
            );
        }

        StudyRoomGuestService.GuestJoinResult result = guestService.joinAsGuest(
                roomId,
                request.nickname(),
                request.password(),
                servletRequest.getRemoteAddr()
        );

        Member guest = result.guest();
        CustomOAuth2User principal = new CustomOAuth2User(
                guest.getId(),
                Map.of("guest", true, "name", guest.getName()),
                List.of(new SimpleGrantedAuthority(MemberRole.ROLE_GUEST.name()))
        );
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                principal.getAuthorities()
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, servletRequest, servletResponse);

        return ResponseEntity.ok(result.room());
    }
}
