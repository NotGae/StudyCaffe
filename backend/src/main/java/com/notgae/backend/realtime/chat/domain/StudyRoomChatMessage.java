package com.notgae.backend.realtime.chat.domain;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(
        name = "study_room_chat_messages",
        indexes = {
                @Index(
                        name = "idx_study_room_chat_messages_room_id",
                        columnList = "room_id, id"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyRoomChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private StudyRoom room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private Member sender;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    private StudyRoomChatMessage(
            StudyRoom room,
            Member sender,
            String content,
            Instant createdAt
    ) {
        if (room == null || sender == null || createdAt == null) {
            throw new IllegalArgumentException(
                    "채팅 메시지 필수 정보가 누락되었습니다."
            );
        }

        if (content == null
                || content.isBlank()
                || content.length() > 500) {
            throw new IllegalArgumentException(
                    "채팅 메시지는 1~500자여야 합니다."
            );
        }

        this.room = room;
        this.sender = sender;
        this.content = content;
        this.createdAt = createdAt;
    }

    public static StudyRoomChatMessage create(
            StudyRoom room,
            Member sender,
            String content,
            Instant createdAt
    ) {
        return new StudyRoomChatMessage(
                room, sender, content, createdAt
        );
    }
}
