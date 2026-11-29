
package com.notgae.backend.realtime.chat.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatSendRequest;
import com.notgae.backend.realtime.chat.dto.StudyRoomReactionMessage;
import com.notgae.backend.realtime.chat.dto.StudyRoomReactionRequest;
import com.notgae.backend.realtime.chat.service.StudyRoomChatService;
import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Set;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class StudyRoomChatController {

    private static final Set<String> ALLOWED_REACTIONS = Set.of("☕", "🔥", "👏");

    private final StudyRoomChatService chatService;
    private final StudyRoomAuthorizationService authorizationService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/rooms/{roomId}/chat.send")
    public void send(
            @DestinationVariable Long roomId,
            @Valid @Payload StudyRoomChatSendRequest request,
            Principal principal
    ) {
        UUID memberId = requireMemberId(principal);
        chatService.send(
                roomId,
                memberId,
                request.content()
        );
    }

    @MessageMapping("/rooms/{roomId}/reaction.send")
    public void sendReaction(
            @DestinationVariable Long roomId,
            @Valid @Payload StudyRoomReactionRequest request,
            Principal principal
    ) {
        UUID senderId = requireMemberId(principal);
        if (!ALLOWED_REACTIONS.contains(request.emoji()) || senderId.equals(request.targetMemberId())) {
            return;
        }

        authorizationService.verifyMembership(senderId, roomId);
        authorizationService.verifyMembership(request.targetMemberId(), roomId);

        messagingTemplate.convertAndSend(
                "/topic/rooms/" + roomId + "/reactions",
                new StudyRoomReactionMessage(roomId, senderId, request.targetMemberId(), request.emoji())
        );
    }

    private UUID requireMemberId(Principal principal) {
        if (!(principal instanceof Authentication authentication)
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof CustomOAuth2User user)) {

            throw new AccessDeniedException(
                    "STOMP authentication required"
            );
        }
        return user.getMemberId();
    }
}
