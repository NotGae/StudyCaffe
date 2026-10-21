
package com.notgae.backend.realtime.chat.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatSendRequest;
import com.notgae.backend.realtime.chat.service.StudyRoomChatService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class StudyRoomChatController {

    private final StudyRoomChatService chatService;

    @MessageMapping("/rooms/{roomId}/chat.send")
    public void send(
            @DestinationVariable Long roomId,
            @Valid @Payload StudyRoomChatSendRequest request,
            Principal principal
    ) {

        if (!(principal instanceof Authentication authentication)
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof CustomOAuth2User user)) {

            throw new AccessDeniedException(
                    "STOMP authentication required"
            );
        }

        chatService.send(
                roomId,
                user.getMemberId(),
                request.content()
        );
    }
}
