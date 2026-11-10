# backend-realtime 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.realtime.chat.controller

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomChatController.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatController.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomChatController @Controller @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomChatService chatService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@MessageMapping("/rooms/{roomId}/chat.send") public void send( @DestinationVariable Long roomId, @Valid @Payload StudyRoomChatSendRequest request, Principal principal )`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatController.java:26](../../backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatController.java#L26) | 호출 대상: `authentication.isAuthenticated`, `authentication.getPrincipal`, `chatService.send`, `user.getMemberId`, `request.content`<br>분기 조건: `(!(principal instanceof Authentication authentication) \|\| !authentication.isAuthenticated() \|\| !(authentication.getPrincipal() instanceof CustomOAuth2User user))`<br>예외: `new AccessDeniedException("STOMP authentication required")` |

### StudyRoomChatHistoryController.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatHistoryController.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatHistoryController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomChatHistoryController @Tag(name = "StudyRoomChat", description = "\uc2a4\ud130\ub514\ub8f8 \ucc44\ud305 \uae30\ub85d \uc870\ud68c API") @RestController @RequestMapping("/api/study-rooms") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomChatQueryService chatQueryService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "스터디룸 채팅 기록 커서 조회") @GetMapping("/{roomId}/chat-messages") public ResponseEntity<StudyRoomChatHistoryResponse> getHistory( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable @Positive Long roomId, @RequestParam(required = false) @Positive Long cursor, @RequestParam(defaultValue = "30") @Min(1) @Max(50) int size )`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatHistoryController.java:35](../../backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatHistoryController.java#L35) | 호출 대상: `chatQueryService.getHistory`, `principal.getMemberId`, `ResponseEntity.ok`<br>반환: `ResponseEntity.ok(response)` |

## 패키지 com.notgae.backend.realtime.chat.domain

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomChatMessage.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java)

방·발신자·내용·생성 시각을 영속화하는 채팅 엔티티다.

타입: `CLASS StudyRoomChatMessage @Entity @Table(name = "study_room_chat_messages", indexes = {@Index(name = "idx_study_room_chat_messages_room_id", columnList = "room_id, id")}) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false) private StudyRoom room`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "sender_id", nullable = false) private Member sender`
- `@Column(nullable = false, length = 500) private String content`
- `@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private StudyRoomChatMessage( StudyRoom room, Member sender, String content, Instant createdAt )`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java:48](../../backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java#L48) | 호출 대상: `content.isBlank`, `content.length`<br>분기 조건: `(room == null \|\| sender == null \|\| createdAt == null)`; `(content == null \|\| content.isBlank() \|\| content.length() > 500)`<br>값 변경: `this.room = room`; `this.sender = sender`; `this.content = content`; `this.createdAt = createdAt`<br>예외: `new IllegalArgumentException("\ucc44\ud305 \uba54\uc2dc\uc9c0 \ud544\uc218 \uc815\ubcf4\uac00 \ub204\ub77d\ub418\uc5c8\uc2b5\ub2c8\ub2e4.")`; `new IllegalArgumentException("\ucc44\ud305 \uba54\uc2dc\uc9c0\ub294 1~500\uc790\uc5ec\uc57c \ud569\ub2c8\ub2e4.")` |
| `public static StudyRoomChatMessage create( StudyRoom room, Member sender, String content, Instant createdAt )`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java:74](../../backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java#L74) | 반환: `new StudyRoomChatMessage(room, sender, content, createdAt)` |

## 패키지 com.notgae.backend.realtime.chat.dto

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomChatHistoryResponse.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatHistoryResponse.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatHistoryResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomChatHistoryResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final List<StudyRoomChatMessageResponse> messages`
- `private final Long nextCursor`
- `private final boolean hasNext`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomChatMessageResponse.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatMessageResponse.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatMessageResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomChatMessageResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long id`
- `private final Long roomId`
- `private final UUID senderId`
- `private final String senderName`
- `private final String content`
- `private final Instant createdAt`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static StudyRoomChatMessageResponse from( StudyRoomChatMessage message )`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatMessageResponse.java:17](../../backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatMessageResponse.java#L17) | 호출 대상: `message.getId`, `message.getRoom().getId`, `message.getRoom`, `message.getSender().getId`, `message.getSender`, `message.getSender().getName`, `message.getContent`, `message.getCreatedAt`<br>반환: `new StudyRoomChatMessageResponse(message.getId(), message.getRoom().getId(), message.getSender().getId(), message.getSender().getName(), message.getContent(), message.getCreatedAt())` |

### StudyRoomChatSendRequest.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatSendRequest.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatSendRequest.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomChatSendRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotBlank(message = "\ucc44\ud305 \ub0b4\uc6a9\uc744 \uc785\ub825\ud574\uc8fc\uc138\uc694.") @Size(max = 500, message = "\ucc44\ud305\uc740 \ucd5c\ub300 500\uc790\uae4c\uc9c0 \uac00\ub2a5\ud569\ub2c8\ub2e4.") private final String content`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.realtime.chat.event

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomChatEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS StudyRoomChatEventListener @Slf4j @Component @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final SimpMessagingTemplate messagingTemplate`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onChatSent(StudyRoomChatSentEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatEventListener.java:17](../../backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatEventListener.java#L17) | 호출 대상: `event.roomId`, `messagingTemplate.convertAndSend`, `event.message`, `log.error`, `event.message().id` |

### StudyRoomChatSentEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatSentEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatSentEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomChatSentEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final StudyRoomChatMessageResponse message`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.realtime.chat.repository

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomChatMessageRepository.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudyRoomChatMessageRepository public interface implements JpaRepository<StudyRoomChatMessage, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `List<StudyRoomChatMessage> findTop50ByRoomIdOrderByIdDesc(Long roomId);`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java:15](../../backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java#L15) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT cm FROM StudyRoomChatMessage cm JOIN FETCH cm.sender JOIN FETCH cm.room WHERE cm.room.id = :roomId ORDER BY cm.id DESC """) List<StudyRoomChatMessage> findLatestByRoomId( @Param("roomId") Long roomId, Pageable pageable );`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java:19](../../backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java#L19) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT cm FROM StudyRoomChatMessage cm JOIN FETCH cm.sender JOIN FETCH cm.room WHERE cm.room.id = :roomId AND cm.id < :cursor ORDER BY cm.id DESC """) List<StudyRoomChatMessage> findBeforeCursor( @Param("roomId") Long roomId, @Param("cursor") Long cursor, Pageable pageable );`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java:33](../../backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java#L33) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

## 패키지 com.notgae.backend.realtime.chat.service

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomChatQueryService.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryService.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryService.java)

가입·활성 상태를 검사하고 메시지 ID 커서로 채팅 이력을 조회한다.

타입: `CLASS StudyRoomChatQueryService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final int MAX_SIZE = 50`
- `private final StudyRoomChatMessageRepository chatRepository`
- `private final StudyRoomAuthorizationService authorizationService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomChatHistoryResponse getHistory( Long roomId, UUID memberId, Long cursor, int size )`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryService.java:31](../../backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryService.java#L31) | 호출 대상: `authorizationService.verifyMembership`, `PageRequest.of`, `chatRepository.findLatestByRoomId`, `chatRepository.findBeforeCursor`, `fetched.size`, `Math.min`, `fetched.subList`, `selected.get(selected.size() - 1).getId`, `selected.get`, `selected.size`, `Collections.reverse`, `selected.stream().map(StudyRoomChatMessageResponse::from).toList`, `selected.stream().map`, `selected.stream`<br>분기 조건: `(size < 1 \|\| size > MAX_SIZE)`; `(cursor != null && cursor <= 0)`; `(cursor == null)`; `(hasNext)`<br>값 변경: `fetched = chatRepository.findLatestByRoomId(roomId, pageable)`; `fetched = chatRepository.findBeforeCursor(roomId, cursor, pageable)`; `nextCursor = selected.get(selected.size() - 1).getId()`<br>예외: `new IllegalArgumentException("\uc870\ud68c \uac1c\uc218\ub294 1~50\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("\ucee4\uc11c\ub294 \uc591\uc218\uc5ec\uc57c \ud569\ub2c8\ub2e4.")`<br>반환: `new StudyRoomChatHistoryResponse(messages, nextCursor, hasNext)` |

### StudyRoomChatService.java

소스: [backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatService.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatService.java)

방 권한과 채팅 내용 검증 뒤 메시지를 저장하고 커밋 이후 전달할 이벤트를 발행한다.

타입: `CLASS StudyRoomChatService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final MemberRepository memberRepository`
- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final StudyRoomChatMessageRepository chatRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public void send( Long roomId, UUID memberId, String content )`<br>[backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatService.java:35](../../backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatService.java#L35) | 호출 대상: `content.strip`, `normalized.isEmpty`, `normalized.length`, `memberRepository.findByIdForUpdate(memberId).orElseThrow`, `memberRepository.findByIdForUpdate`, `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `room.getStatus`, `roomMemberRepository.existsByRoomIdAndMemberId`, `StudyRoomChatMessage.create`, `clock.instant`, `chatRepository.saveAndFlush`, `StudyRoomChatMessageResponse.from`, `eventPublisher.publishEvent`<br>분기 조건: `(normalized.isEmpty() \|\| normalized.length() > 500)`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`<br>예외: `new IllegalArgumentException("\ucc44\ud305 \uba54\uc2dc\uc9c0\ub294 1~500\uc790\uc5ec\uc57c \ud569\ub2c8\ub2e4.")`; `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new BusinessException(ErrorCode.ROOM_NOT_JOINED)` |

## 패키지 com.notgae.backend.realtime.config

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### WebSocketConfig.java

소스: [backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java)

/ws STOMP 진입점, /app 전송 접두사, /topic 메모리 브로커, 인바운드 권한 검사와 소켓 등록·정리를 연결한다.

타입: `CLASS WebSocketConfig @Configuration @EnableWebSocketMessageBroker @RequiredArgsConstructor public implements WebSocketMessageBrokerConfigurer` / `CLASS`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StompInboundGuard stompInboundGuard`
- `private final WebSocketSessionRegistry sessionRegistry`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Override public void registerStompEndpoints( StompEndpointRegistry registry )`<br>[backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java:28](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java#L28) | 호출 대상: `registry.addEndpoint` |
| `@Override public void configureMessageBroker( MessageBrokerRegistry registry )`<br>[backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java:36](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java#L36) | 호출 대상: `registry.setApplicationDestinationPrefixes`, `registry.enableSimpleBroker` |
| `@Override public void configureClientInboundChannel( ChannelRegistration registration )`<br>[backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java:47](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java#L47) | 호출 대상: `registration.interceptors` |
| `@Override public void configureWebSocketTransport( WebSocketTransportRegistration registration )`<br>[backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java:54](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java#L54) | 호출 대상: `registration.addDecoratorFactory`, `sessionRegistry.register`, `super.afterConnectionEstablished`, `sessionRegistry.unregister`, `super.afterConnectionClosed`<br>예외: `ex` |
| `@Override public void afterConnectionEstablished( WebSocketSession session ) throws Exception`<br>[backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java:62](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java#L62) | 호출 대상: `sessionRegistry.register`, `super.afterConnectionEstablished`, `sessionRegistry.unregister`<br>예외: `ex` |
| `@Override public void afterConnectionClosed( WebSocketSession session, CloseStatus closeStatus ) throws Exception`<br>[backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java:77](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java#L77) | 호출 대상: `super.afterConnectionClosed`, `sessionRegistry.unregister` |

## 패키지 com.notgae.backend.realtime.event

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomAccessRevokedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAccessRevokedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAccessRevokedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomAccessRevokedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final UUID memberId`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomAutoPlaybackSettingsChangedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAutoPlaybackSettingsChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAutoPlaybackSettingsChangedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomAutoPlaybackSettingsChangedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomOwnerConnectionChangedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomOwnerConnectionChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomOwnerConnectionChangedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomOwnerConnectionChangedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final UUID ownerId`
- `private final boolean online`
- `private final long generation`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomPlaybackChangedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaybackChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaybackChangedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomPlaybackChangedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final long revision`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomPlaylistChangedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaylistChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaylistChangedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomPlaylistChangedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomRosterChangedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomRosterChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomRosterChangedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomRosterChangedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomWatchSettingsChangedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomWatchSettingsChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomWatchSettingsChangedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD StudyRoomWatchSettingsChangedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final boolean watchEnabled`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.realtime.listener

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomAccessRevokedListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAccessRevokedListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAccessRevokedListener.java)

탈퇴·강퇴·밴·폐쇄 이후 접근 회수 이벤트를 받아 관련 구독/소켓을 정리한다.

타입: `CLASS StudyRoomAccessRevokedListener @Component @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final WebSocketSessionRegistry sessionRegistry`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onAccessRevoked( StudyRoomAccessRevokedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAccessRevokedListener.java:16](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAccessRevokedListener.java#L16) | 호출 대상: `sessionRegistry.closeAllForMember`, `event.memberId` |

### StudyRoomAutoPlaybackSettingsEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAutoPlaybackSettingsEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAutoPlaybackSettingsEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS StudyRoomAutoPlaybackSettingsEventListener @Component @RequiredArgsConstructor public` / `RECORD SettingsChangedMessage public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final SimpMessagingTemplate messagingTemplate`
- `private final Long roomId`
- `private final String type`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onSettingsChanged( StudyRoomAutoPlaybackSettingsChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAutoPlaybackSettingsEventListener.java:18](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAutoPlaybackSettingsEventListener.java#L18) | 호출 대상: `messagingTemplate.convertAndSend`, `event.roomId` |

### StudyRoomOwnerStompConnectionListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java)

STOMP 연결·해제 이벤트를 방장 온라인 registry와 연결한다.

타입: `CLASS StudyRoomOwnerStompConnectionListener @Slf4j @Component @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomOwnerConnectionRegistry registry`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final ApplicationEventPublisher eventPublisher`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@EventListener public void onConnected(SessionConnectedEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java:37](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java#L37) | 호출 대상: `StompHeaderAccessor.wrap(event.getMessage()).getSessionId`, `StompHeaderAccessor.wrap`, `event.getMessage`, `resolveMemberId`, `event.getUser`, `registry.connected(sessionId, memberId).ifPresent`, `registry.connected`<br>분기 조건: `(sessionId == null \|\| memberId == null)`<br>반환: `` |
| `@EventListener public void onDisconnected(SessionDisconnectEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java:60](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java#L60) | 호출 대상: `registry.disconnected(event.getSessionId()).ifPresent`, `registry.disconnected`, `event.getSessionId` |
| `private void publishOwnerChange(Transition transition)`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java:70](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java#L70) | 호출 대상: `transition.memberId`, `roomMemberRepository.findActiveOwnedRoomId`, `roomId.isEmpty`, `registry.isCurrent`, `eventPublisher.publishEvent`, `roomId.get`, `transition.online`, `transition.generation`, `log.debug`<br>분기 조건: `(roomId.isEmpty())`; `(!registry.isCurrent(transition))`<br>반환: `` |
| `private UUID resolveMemberId(Principal principal)`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java:106](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java#L106) | 호출 대상: `UUID.fromString`, `principal.getName`, `log.debug`, `principal.getClass().getName`, `principal.getClass`<br>분기 조건: `(principal == null)`<br>반환: `null`; `UUID.fromString(principal.getName())` |

### StudyRoomPlaybackChangedEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaybackChangedEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaybackChangedEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS StudyRoomPlaybackChangedEventListener @Slf4j @Component @RequiredArgsConstructor public` / `RECORD PlaybackChangedMessage public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final SimpMessagingTemplate messagingTemplate`
- `private final Long roomId`
- `private final String type`
- `private final long revision`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onPlaybackChanged( StudyRoomPlaybackChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaybackChangedEventListener.java:20](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaybackChangedEventListener.java#L20) | 호출 대상: `event.roomId`, `messagingTemplate.convertAndSend`, `event.revision`, `log.warn` |

### StudyRoomPlaylistEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS StudyRoomPlaylistEventListener @Slf4j @Component @RequiredArgsConstructor public` / `RECORD PlaylistChangedMessage public` / `RECORD WatchSettingsChangedMessage public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final SimpMessagingTemplate messagingTemplate`
- `private final Long roomId`
- `private final String type`
- `private final Long roomId`
- `private final String type`
- `private final boolean watchEnabled`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onPlaylistChanged( StudyRoomPlaylistChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java:21](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java#L21) | 호출 대상: `event.roomId`, `messagingTemplate.convertAndSend`, `log.warn` |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onWatchSettingsChanged( StudyRoomWatchSettingsChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java:50](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java#L50) | 호출 대상: `event.roomId`, `messagingTemplate.convertAndSend`, `event.watchEnabled`, `log.warn` |

### StudyRoomRosterChangedEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS StudyRoomRosterChangedEventListener @Slf4j @Component @RequiredArgsConstructor public` / `RECORD RosterChangedMessage public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final SimpMessagingTemplate messagingTemplate`
- `private final Long roomId`
- `private final String type`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onRosterChanged( StudyRoomRosterChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListener.java:18](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListener.java#L18) | 호출 대상: `event.roomId`, `messagingTemplate.convertAndSend`, `log.warn` |

### WebSocketSessionEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS WebSocketSessionEventListener @Slf4j @Component public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@EventListener public void handleConnected(SessionConnectedEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java:20](../../backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java#L20) | 호출 대상: `event.getUser`, `authentication.isAuthenticated`, `authentication.getPrincipal`, `log.info`, `oauthUser.getMemberId`, `log.warn`, `principal.getClass().getSimpleName`, `principal.getClass`<br>분기 조건: `(principal instanceof Authentication authentication && authentication.isAuthenticated() && authentication.getPrincipal() instanceof CustomOAuth2User oauthUser)`<br>반환: `` |
| `@EventListener public void handleDisconnected(SessionDisconnectEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java:46](../../backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java#L46) | 호출 대상: `log.info`, `event.getSessionId`, `event.getCloseStatus` |

## 패키지 com.notgae.backend.realtime.presence.controller

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomPresenceController.java

소스: [backend/src/main/java/com/notgae/backend/realtime/presence/controller/StudyRoomPresenceController.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/controller/StudyRoomPresenceController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomPresenceController @Tag(name = "StudyRoomPresence", description = "\uc2a4\ud130\ub514\ub8f8 \uc2e4\uc2dc\uac04 \uc811\uc18d\uc790 \uad00\ub9ac") @RestController @RequestMapping("/api/study-rooms") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomPresenceRegistry presenceRegistry`
- `private final StudyRoomAuthorizationService authorizationService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "스터디룸 현재 접속자 조회") @GetMapping("/{roomId}/presence") public ResponseEntity<StudyRoomPresenceResponse> getPresence( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/controller/StudyRoomPresenceController.java:32](../../backend/src/main/java/com/notgae/backend/realtime/presence/controller/StudyRoomPresenceController.java#L32) | 호출 대상: `authorizationService.verifyMembership`, `principal.getMemberId`, `ResponseEntity.ok`, `presenceRegistry.snapshot`<br>반환: `ResponseEntity.ok(presenceRegistry.snapshot(roomId))` |

## 패키지 com.notgae.backend.realtime.presence.dto

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomPresenceResponse.java

소스: [backend/src/main/java/com/notgae/backend/realtime/presence/dto/StudyRoomPresenceResponse.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/dto/StudyRoomPresenceResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomPresenceResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final long version`
- `private final List<UUID> onlineMemberIds`
- `private final int onlineCount`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomPresenceResponse`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/dto/StudyRoomPresenceResponse.java:12](../../backend/src/main/java/com/notgae/backend/realtime/presence/dto/StudyRoomPresenceResponse.java#L12) | 호출 대상: `List.copyOf`<br>값 변경: `onlineMemberIds = List.copyOf(onlineMemberIds)` |

## 패키지 com.notgae.backend.realtime.presence.listener

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomPresenceEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS StudyRoomPresenceEventListener @Slf4j @Component @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final Pattern PRESENCE_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/presence$")`
- `private final StudyRoomPresenceRegistry registry`
- `private final SimpMessagingTemplate messagingTemplate`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@EventListener public void onSubscribe(SessionSubscribeEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java:42](../../backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java#L42) | 호출 대상: `StompHeaderAccessor.wrap`, `event.getMessage`, `accessor.getDestination`, `accessor.getSessionId`, `accessor.getSubscriptionId`, `PRESENCE_TOPIC.matcher`, `matcher.matches`, `extractMemberId`, `event.getUser`, `Long.valueOf`, `matcher.group`, `registry.subscribe`, `publishIfChanged`<br>분기 조건: `(destination == null \|\| sessionId == null \|\| subscriptionId == null)`; `(!matcher.matches())`; `(memberId == null)`<br>값 변경: `roomId = Long.valueOf(matcher.group(1))`<br>반환: `` |
| `@EventListener public void onUnsubscribe(SessionUnsubscribeEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java:94](../../backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java#L94) | 호출 대상: `StompHeaderAccessor.wrap`, `event.getMessage`, `accessor.getSessionId`, `accessor.getSubscriptionId`, `registry.unsubscribe`, `publishIfChanged`<br>분기 조건: `(sessionId == null \|\| subscriptionId == null)`<br>반환: `` |
| `@EventListener public void onDisconnect(SessionDisconnectEvent event)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java:120](../../backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java#L120) | 호출 대상: `registry.disconnect`, `event.getSessionId`, `publishIfChanged` |
| `private UUID extractMemberId(Principal principal)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java:131](../../backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java#L131) | 호출 대상: `auth.isAuthenticated`, `auth.getPrincipal`, `user.getMemberId`<br>분기 조건: `(!(principal instanceof Authentication auth) \|\| !auth.isAuthenticated() \|\| !(auth.getPrincipal() instanceof CustomOAuth2User user))`<br>반환: `null`; `user.getMemberId()` |
| `private void publishIfChanged( StudyRoomPresenceResponse response )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java:143](../../backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java#L143) | 호출 대상: `response.roomId`, `messagingTemplate.convertAndSend`, `log.error`<br>분기 조건: `(response == null)`<br>반환: `` |

## 패키지 com.notgae.backend.realtime.presence.service

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StudyRoomOwnerConnectionRegistry.java

소스: [backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java)

회원의 활성 STOMP 연결과 온라인 실행 구간을 동기화한다. 방장 연결 상태 판단의 기준이다.

타입: `CLASS StudyRoomOwnerConnectionRegistry @Component public` / `RECORD Transition public` / `RECORD ConnectionSnapshot public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Map<String, UUID> sessionOwners = new HashMap<>()`
- `private final Map<UUID, Set<String>> memberSessions = new HashMap<>()`
- `private final Map<UUID, Long> generations = new HashMap<>()`
- `private final UUID memberId`
- `private final boolean online`
- `private final long generation`
- `private final UUID memberId`
- `private final boolean online`
- `private final int connectionCount`
- `private final long generation`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public synchronized Optional<Transition> connected( String sessionId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:33](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L33) | 호출 대상: `requireSessionId`, `Objects.requireNonNull`, `sessionOwners.get`, `memberId.equals`, `Optional.empty`, `memberSessions.computeIfAbsent`, `sessions.isEmpty`, `sessions.add`, `sessionOwners.put`, `Optional.of`, `nextGeneration`<br>분기 조건: `(memberId.equals(previousOwner))`; `(previousOwner != null)`; `(!wasOffline)`<br>예외: `new IllegalStateException("\uc774\ubbf8 \ub2e4\ub978 \ud68c\uc6d0\uc5d0\uac8c \ub4f1\ub85d\ub41c WebSocket \uc138\uc158\uc785\ub2c8\ub2e4.")`<br>반환: `Optional.empty()`; `Optional.of(new Transition(memberId, true, nextGeneration(memberId)))` |
| `public synchronized Optional<Transition> disconnected( String sessionId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:86](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L86) | 호출 대상: `requireSessionId`, `sessionOwners.remove`, `Optional.empty`, `memberSessions.get`, `sessions.remove`, `sessions.isEmpty`, `memberSessions.remove`, `Optional.of`, `nextGeneration`<br>분기 조건: `(memberId == null)`; `(sessions == null)`; `(!sessions.isEmpty())`<br>반환: `Optional.empty()`; `Optional.of(new Transition(memberId, false, nextGeneration(memberId)))` |
| `public synchronized boolean isOnline(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:122](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L122) | 호출 대상: `connectionCount`<br>반환: `connectionCount(memberId) > 0` |
| `public synchronized int connectionCount(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:126](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L126) | 호출 대상: `memberSessions.get`, `sessions.size`<br>반환: `sessions == null ? 0 : sessions.size()` |
| `public synchronized boolean isCurrent( Transition transition )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:138](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L138) | 호출 대상: `Objects.requireNonNull`, `generations.getOrDefault`, `transition.memberId`, `transition.generation`, `isOnline`, `transition.online`<br>반환: `currentGeneration == transition.generation() && isOnline(transition.memberId()) == transition.online()` |
| `public synchronized ConnectionSnapshot snapshot( UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:153](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L153) | 호출 대상: `Objects.requireNonNull`, `connectionCount`, `generations.getOrDefault`<br>반환: `new ConnectionSnapshot(memberId, count > 0, count, generations.getOrDefault(memberId, 0L))` |
| `private long nextGeneration(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:168](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L168) | 호출 대상: `generations.getOrDefault`, `Math.addExact`, `generations.put`<br>반환: `next` |
| `private void requireSessionId(String sessionId)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:181](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L181) | 호출 대상: `sessionId.isBlank`<br>분기 조건: `(sessionId == null \|\| sessionId.isBlank())`<br>예외: `new IllegalArgumentException("WebSocket sessionId\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")` |
| `public synchronized boolean runIfStillOffline( UUID memberId, long expectedGeneration, Runnable action )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:211](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L211) | 호출 대상: `Objects.requireNonNull`, `generations.getOrDefault`, `isOnline`, `action.run`<br>분기 조건: `(expectedGeneration <= 0)`; `(currentGeneration != expectedGeneration)`; `(isOnline(memberId))`<br>반환: `false`; `true` |
| `public synchronized boolean runIfOnline( UUID memberId, Runnable action )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:246](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java#L246) | 호출 대상: `Objects.requireNonNull`, `isOnline`, `action.run`<br>분기 조건: `(!isOnline(memberId))`<br>반환: `false`; `true` |

### StudyRoomOwnerOfflineGraceCoordinator.java

소스: [backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java)

방장 마지막 연결 해제 후 유예 작업을 예약하고 복귀 시 취소한다. 유예 만료 처리 실패 시 재시도한다.

타입: `CLASS StudyRoomOwnerOfflineGraceCoordinator @Slf4j @Component @ConditionalOnProperty(prefix = "notgae.playlist.owner-offline", name = "enabled", havingValue = "true") public` / `RECORD Pending private`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomOwnerConnectionRegistry registry`
- `private final StudyRoomOwnerOfflineTxService txService`
- `private final TaskScheduler taskScheduler`
- `private final Clock clock`
- `private final Duration gracePeriod`
- `private final Duration retryDelay`
- `private final Map<Long, Pending> pending = new HashMap<>()`
- `private final UUID ownerId`
- `private final long generation`
- `private final ScheduledFuture<?> future`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomOwnerOfflineGraceCoordinator( StudyRoomOwnerConnectionRegistry registry, StudyRoomOwnerOfflineTxService txService, @Qualifier("ownerOfflineGraceTaskScheduler") TaskScheduler taskScheduler, Clock clock, @Value("${notgae.playlist.owner-offline.grace-seconds:30}") long graceSeconds, @Value("${notgae.playlist.owner-offline.retry-seconds:2}") long retrySeconds )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java:45](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java#L45) | 호출 대상: `Duration.ofSeconds`<br>분기 조건: `(graceSeconds <= 0 \|\| retrySeconds <= 0)`<br>값 변경: `this.registry = registry`; `this.txService = txService`; `this.taskScheduler = taskScheduler`; `this.clock = clock`; `this.gracePeriod = Duration.ofSeconds(graceSeconds)`; `this.retryDelay = Duration.ofSeconds(retrySeconds)`<br>예외: `new IllegalArgumentException("\uc720\uc608 \ubc0f \uc7ac\uc2dc\ub3c4 \uc2dc\uac04\uc740 1\ucd08 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")` |
| `@EventListener public synchronized void onOwnerConnectionChanged( StudyRoomOwnerConnectionChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java:79](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java#L79) | 호출 대상: `event.online`, `cancelPending`, `isCurrentOffline`, `pending.get`, `event.roomId`, `existing.generation`, `event.generation`, `existing.future().cancel`, `existing.future`, `pending.remove`, `schedule`<br>분기 조건: `(event.online())`; `(!isCurrentOffline(event))`; `(existing != null && existing.generation() >= event.generation())`; `(existing != null)`<br>반환: `` |
| `private void cancelPending( StudyRoomOwnerConnectionChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java:115](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java#L115) | 호출 대상: `pending.get`, `event.roomId`, `event.generation`, `existing.generation`, `pending.remove`, `existing.future().cancel`, `existing.future`, `log.debug`<br>분기 조건: `(existing == null)`; `(event.generation() < existing.generation())`<br>반환: `` |
| `private void schedule( StudyRoomOwnerConnectionChangedEvent event, Duration delay )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java:148](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java#L148) | 호출 대상: `clock.instant().plus`, `clock.instant`, `taskScheduler.schedule`, `onGraceExpired`, `log.error`, `event.roomId`, `pending.put`, `event.ownerId`, `event.generation`, `log.debug`, `delay.toSeconds`<br>분기 조건: `(future == null)`<br>반환: `` |
| `private void onGraceExpired( StudyRoomOwnerConnectionChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java:202](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java#L202) | 호출 대상: `pending.get`, `event.roomId`, `current.generation`, `event.generation`, `current.ownerId().equals`, `current.ownerId`, `event.ownerId`, `pending.remove`, `registry.runIfStillOffline`, `txService.pauseForOwnerOffline`, `log.info`, `log.debug`, `log.error`, `pending.containsKey`, `isCurrentOffline`, `schedule`<br>분기 조건: `(current == null \|\| current.generation() != event.generation() \|\| !current.ownerId().equals(event.ownerId()))`; `(changed)`; `(!executed)`; `(!pending.containsKey(event.roomId()) && isCurrentOffline(event))`<br>반환: `` |
| `private boolean isCurrentOffline( StudyRoomOwnerConnectionChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java:274](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java#L274) | 호출 대상: `registry.isCurrent`, `event.ownerId`, `event.generation`<br>반환: `registry.isCurrent(new StudyRoomOwnerConnectionRegistry.Transition(event.ownerId(), false, event.generation()))` |
| `public synchronized boolean hasPending(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java:287](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java#L287) | 호출 대상: `pending.containsKey`<br>반환: `pending.containsKey(roomId)` |

### StudyRoomPresenceRegistry.java

소스: [backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java)

STOMP 세션·구독과 방별 온라인 회원을 메모리에서 관리한다. 중복 연결과 마지막 연결 해제를 구분한다.

타입: `CLASS StudyRoomPresenceRegistry @Service public` / `RECORD Subscription private`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Map<String, Map<String, Subscription>> subscriptions = new HashMap<>()`
- `private final Map<Long, Map<UUID, Integer>> onlineMembers = new HashMap<>()`
- `private long version = 0L`
- `private final Long roomId`
- `private final UUID memberId`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public synchronized StudyRoomPresenceResponse subscribe( String sessionId, String subscriptionId, Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java:36](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java#L36) | 호출 대상: `subscriptions.computeIfAbsent`, `sessionSubscriptions.containsKey`, `sessionSubscriptions.put`, `onlineMembers.computeIfAbsent`, `counts.getOrDefault`, `counts.put`, `createSnapshot`<br>분기 조건: `(sessionSubscriptions.containsKey(subscriptionId))`; `(previous > 0)`<br>반환: `null`; `createSnapshot(roomId)` |
| `public synchronized StudyRoomPresenceResponse unsubscribe( String sessionId, String subscriptionId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java:83](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java#L83) | 호출 대상: `subscriptions.get`, `sessionSubscriptions.remove`, `sessionSubscriptions.isEmpty`, `subscriptions.remove`, `decrement`<br>분기 조건: `(sessionSubscriptions == null)`; `(sessionSubscriptions.isEmpty())`; `(subscription == null)`<br>반환: `null`; `decrement(subscription)` |
| `public synchronized List<StudyRoomPresenceResponse> disconnect( String sessionId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java:112](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java#L112) | 호출 대상: `subscriptions.remove`, `List.of`, `sessionSubscriptions.values`, `decrement`, `changed.add`, `List.copyOf`<br>분기 조건: `(sessionSubscriptions == null)`; `(result != null)`<br>반환: `List.of()`; `List.copyOf(changed)` |
| `public synchronized StudyRoomPresenceResponse snapshot( Long roomId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java:143](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java#L143) | 호출 대상: `createSnapshot`<br>반환: `createSnapshot(roomId)` |
| `private StudyRoomPresenceResponse decrement( Subscription subscription )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java:153](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java#L153) | 호출 대상: `subscription.roomId`, `subscription.memberId`, `onlineMembers.get`, `counts.get`, `counts.put`, `counts.remove`, `counts.isEmpty`, `onlineMembers.remove`, `createSnapshot`<br>분기 조건: `(counts == null)`; `(current == null)`; `(current > 1)`; `(counts.isEmpty())`<br>반환: `null`; `createSnapshot(roomId)` |
| `private StudyRoomPresenceResponse createSnapshot( Long roomId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java:190](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java#L190) | 호출 대상: `onlineMembers.get`, `List.of`, `counts.keySet().stream().sorted().toList`, `counts.keySet().stream().sorted`, `counts.keySet().stream`, `counts.keySet`, `memberIds.size`<br>반환: `new StudyRoomPresenceResponse(roomId, version, memberIds, memberIds.size())` |
| `public synchronized int activeSubscriptionCount( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java:212](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java#L212) | 호출 대상: `onlineMembers.get`, `counts.getOrDefault`<br>반환: `counts == null ? 0 : counts.getOrDefault(memberId, 0)` |

## 패키지 com.notgae.backend.realtime.security

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### StompInboundGuard.java

소스: [backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java](../../backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java)

CONNECT/SUBSCRIBE/SEND 등 STOMP 인바운드 메시지에서 인증·방 접근·목적지 허용 여부를 검증한다.

타입: `CLASS StompInboundGuard @Component @RequiredArgsConstructor public implements ChannelInterceptor`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final Pattern ROOM_CHAT_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/chat$")`
- `private static final Pattern ROOM_CHAT_SEND = Pattern.compile("^/app/rooms/([1-9][0-9]*)/chat\\.send$")`
- `private static final Pattern ROOM_PRESENCE_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/presence$")`
- `private static final Pattern ROOM_STUDY_STATUS_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/study-status$")`
- `private static final Pattern ROOM_MEMBERS_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/members$")`
- `private static final Pattern ROOM_PLAYLIST_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/playlist$")`
- `private static final Pattern ROOM_WATCH_SETTINGS_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/watch-settings$")`
- `private static final Pattern ROOM_PLAYBACK_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/playback$")`
- `private static final Pattern ROOM_AUTO_PLAYBACK_TOPIC = Pattern.compile("^/topic/rooms/([1-9][0-9]*)/auto-playback$")`
- `private final StudyRoomAuthorizationService authorizationService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Override public Message<?> preSend( Message<?> message, MessageChannel channel )`<br>[backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java:62](../../backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java#L62) | 호출 대상: `MessageHeaderAccessor.getAccessor`, `accessor.getCommand`, `getAuthenticatedMemberId`, `accessor.getDestination`, `denied`, `ROOM_CHAT_TOPIC.matcher`, `ROOM_PRESENCE_TOPIC.matcher`, `ROOM_STUDY_STATUS_TOPIC.matcher`, `ROOM_MEMBERS_TOPIC.matcher`, `ROOM_PLAYLIST_TOPIC.matcher`, `ROOM_WATCH_SETTINGS_TOPIC.matcher`, `ROOM_PLAYBACK_TOPIC.matcher`, `ROOM_AUTO_PLAYBACK_TOPIC.matcher`, `chatMatcher.matches`, `chatMatcher.group`, `presenceMatcher.matches`, `presenceMatcher.group`, `studyStatusMatcher.matches`, `studyStatusMatcher.group`, `membersMatcher.matches`, `membersMatcher.group`, `playlistMatcher.matches`, `playlistMatcher.group`, `watchSettingsMatcher.matches`, `watchSettingsMatcher.group`, `playbackMatcher.matches`, `playbackMatcher.group`, `autoPlaybackMatcher.matches`, `autoPlaybackMatcher.group`, `Long.valueOf`, `authorizationService.verifyMembership`, `ROOM_CHAT_SEND.matcher`, `matcher.matches`, `matcher.group`<br>분기 조건: `(accessor == null \|\| accessor.getCommand() == null)`; `switch (command)`; `(destination == null)`; `(chatMatcher.matches())`; `(presenceMatcher.matches())`; `(studyStatusMatcher.matches())`; `(membersMatcher.matches())`; `(playlistMatcher.matches())`; `(watchSettingsMatcher.matches())`; `(playbackMatcher.matches())`; `(autoPlaybackMatcher.matches())`; `(!matcher.matches())`<br>값 변경: `roomIdValue = chatMatcher.group(1)`; `roomIdValue = presenceMatcher.group(1)`; `roomIdValue = studyStatusMatcher.group(1)`; `roomIdValue = membersMatcher.group(1)`; `roomIdValue = playlistMatcher.group(1)`; `roomIdValue = watchSettingsMatcher.group(1)`; `roomIdValue = playbackMatcher.group(1)`; `roomIdValue = autoPlaybackMatcher.group(1)`; `roomId = Long.valueOf(roomIdValue)`; `roomId = Long.valueOf(matcher.group(1))`<br>예외: `denied()`<br>반환: `message` |
| `private UUID getAuthenticatedMemberId( StompHeaderAccessor accessor )`<br>[backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java:214](../../backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java#L214) | 호출 대상: `accessor.getUser`, `denied`, `authentication.isAuthenticated`, `authentication.getPrincipal`, `oauthUser.getMemberId`<br>분기 조건: `(!(accessor.getUser() instanceof Authentication authentication))`; `(!authentication.isAuthenticated() \|\| authentication instanceof AnonymousAuthenticationToken)`; `(!(authentication.getPrincipal() instanceof CustomOAuth2User oauthUser))`<br>예외: `denied()`<br>반환: `oauthUser.getMemberId()` |
| `private AccessDeniedException denied()`<br>[backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java:236](../../backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java#L236) | 반환: `new AccessDeniedException("STOMP access denied")` |

### StudyRoomAuthorizationService.java

소스: [backend/src/main/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationService.java](../../backend/src/main/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationService.java)

실시간 방 접근에 필요한 활성 방·가입·회원 식별 검증을 제공한다.

타입: `CLASS StudyRoomAuthorizationService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository memberRepository`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional(readOnly = true) public void verifyMembership(UUID memberId, Long roomId)`<br>[backend/src/main/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationService.java:21](../../backend/src/main/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationService.java#L21) | 호출 대상: `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`, `room.getStatus`, `memberRepository.existsByRoomIdAndMemberId`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!joined)`<br>예외: `new AccessDeniedException("Access to study room denied")` |

## 패키지 com.notgae.backend.realtime.session

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### WebSocketSessionRegistry.java

소스: [backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java](../../backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java)

실제 WebSocketSession을 등록·해제하고 접근 회수 대상 연결을 닫을 수 있게 관리한다.

타입: `CLASS WebSocketSessionRegistry @Slf4j @Component public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final ConcurrentMap<UUID, ConcurrentMap<String, WebSocketSession>> sessions = new ConcurrentHashMap<>()`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public void register(WebSocketSession session)`<br>[backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java:28](../../backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java#L28) | 호출 대상: `resolveMemberId`, `sessions.compute`, `current.put`, `session.getId`, `log.debug`<br>분기 조건: `(memberId == null)`; `(current == null)`<br>값 변경: `current = new ConcurrentHashMap<>()`<br>반환: ``; `current` |
| `public void unregister(WebSocketSession session)`<br>[backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java:52](../../backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java#L52) | 호출 대상: `resolveMemberId`, `sessions.computeIfPresent`, `current.remove`, `session.getId`, `current.isEmpty`<br>분기 조건: `(memberId == null)`<br>반환: ``; `current.isEmpty() ? null : current` |
| `public void closeAllForMember(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java:69](../../backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java#L69) | 호출 대상: `sessions.get`, `List.copyOf`, `memberSessions.values`, `session.isOpen`, `session.close`, `log.warn`, `session.getId`<br>분기 조건: `(memberSessions == null)`; `(session.isOpen())`<br>반환: `` |
| `private UUID resolveMemberId(WebSocketSession session)`<br>[backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java:98](../../backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java#L98) | 호출 대상: `session.getPrincipal`, `authentication.getPrincipal`, `user.getMemberId`<br>분기 조건: `(principal instanceof Authentication authentication && authentication.getPrincipal() instanceof CustomOAuth2User user)`<br>반환: `user.getMemberId()`; `null` |

## 패키지 com.notgae.backend.realtime.studystatus.controller

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### RoomStudyStatusController.java

소스: [backend/src/main/java/com/notgae/backend/realtime/studystatus/controller/RoomStudyStatusController.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/controller/RoomStudyStatusController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS RoomStudyStatusController @Tag(name = "RoomStudyStatus", description = "\uc2a4\ud130\ub514\ub8f8 \ud68c\uc6d0\ubcc4 \uacf5\ubd80 \uc0c1\ud0dc \uc870\ud68c") @RestController @RequestMapping("/api/study-rooms") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final RoomStudyStatusQueryService queryService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "스터디룸 공부 상태 전체 조회") @GetMapping("/{roomId}/study-status") public ResponseEntity<RoomStudyStatusSnapshot> getSnapshot( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/controller/RoomStudyStatusController.java:30](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/controller/RoomStudyStatusController.java#L30) | 호출 대상: `ResponseEntity.ok`, `queryService.getSnapshot`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(queryService.getSnapshot(roomId, principal.getMemberId()))` |

## 패키지 com.notgae.backend.realtime.studystatus.dto

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### RoomMemberStudyStatus.java

소스: [backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD RoomMemberStudyStatus public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final UUID memberId`
- `private final Long sessionId`
- `private final RoomStudyState status`
- `private final long accumulatedSeconds`
- `private final Instant lastResumedAt`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static RoomMemberStudyStatus idle(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java:18](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java#L18) | 반환: `new RoomMemberStudyStatus(memberId, null, RoomStudyState.IDLE, 0L, null)` |
| `public static RoomMemberStudyStatus from( StudySessionResponse response )`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java:28](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java#L28) | 호출 대상: `response.status`, `idle`, `response.memberId`, `response.id`, `toRoomState`, `response.accumulatedSeconds`, `response.lastResumedAt`<br>분기 조건: `(response.status() == StudySessionStatus.COMPLETED)`<br>반환: `idle(response.memberId())`; `new RoomMemberStudyStatus(response.memberId(), response.id(), toRoomState(response.status()), response.accumulatedSeconds(), response.lastResumedAt())` |
| `public static RoomMemberStudyStatus fromActiveSession( StudySession session )`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java:44](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java#L44) | 호출 대상: `session.getMember().getId`, `session.getMember`, `session.getId`, `toRoomState`, `session.getStatus`, `session.getAccumulatedSeconds`, `session.getLastResumedAt`<br>반환: `new RoomMemberStudyStatus(session.getMember().getId(), session.getId(), toRoomState(session.getStatus()), session.getAccumulatedSeconds(), session.getLastResumedAt())` |
| `private static RoomStudyState toRoomState( StudySessionStatus status )`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java:56](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java#L56) | 예외: `new IllegalArgumentException("\uc644\ub8cc\ub41c \uc138\uc158\uc740 \ud65c\uc131 \uacf5\ubd80 \uc0c1\ud0dc\uac00 \uc544\ub2d9\ub2c8\ub2e4.")`<br>반환: `switch (status) { case STUDYING -> yield RoomStudyState.STUDYING; case PAUSED -> yield RoomStudyState.PAUSED; case COMPLETED -> throw new IllegalArgumentException("\uc644\ub8cc\ub41c \uc138\uc158\uc740 \ud65c\uc131 \uacf5\ubd80 \uc0c1\ud0dc\uac00 \uc544\ub2d9\ub2c8\ub2e4."); }` |

### RoomStudyState.java

소스: [backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyState.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyState.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `ENUM RoomStudyState public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ IDLE /* = new RoomStudyState() */ /*enum*/`
- `/*public static final*/ STUDYING /* = new RoomStudyState() */ /*enum*/`
- `/*public static final*/ PAUSED /* = new RoomStudyState() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### RoomStudyStatusSnapshot.java

소스: [backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyStatusSnapshot.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyStatusSnapshot.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD RoomStudyStatusSnapshot public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final Instant serverTime`
- `private final List<RoomMemberStudyStatus> members`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public RoomStudyStatusSnapshot`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyStatusSnapshot.java:11](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyStatusSnapshot.java#L11) | 호출 대상: `List.copyOf`<br>값 변경: `members = List.copyOf(members)` |

## 패키지 com.notgae.backend.realtime.studystatus.event

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### RoomStudyStatusChangedEvent.java

소스: [backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusChangedEvent.java)

상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.

타입: `RECORD RoomStudyStatusChangedEvent public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final Instant occurredAt`
- `private final RoomMemberStudyStatus member`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### RoomStudyStatusEventListener.java

소스: [backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java)

이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.

타입: `CLASS RoomStudyStatusEventListener @Slf4j @Component @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final SimpMessagingTemplate messagingTemplate`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@TransactionalEventListener( phase = TransactionPhase.AFTER_COMMIT ) public void onStatusChanged( RoomStudyStatusChangedEvent event )`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java:18](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java#L18) | 호출 대상: `event.roomId`, `messagingTemplate.convertAndSend`, `log.error`, `event.member().memberId`, `event.member` |

## 패키지 com.notgae.backend.realtime.studystatus.service

STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림.

### RoomStudyStatusQueryService.java

소스: [backend/src/main/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryService.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryService.java)

소속 회원의 공부 상태와 서버 시각을 조회해 방 전체 스냅샷을 만든다.

타입: `CLASS RoomStudyStatusQueryService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final List<StudySessionStatus> ACTIVE = List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED)`
- `private final StudyRoomAuthorizationService authorizationService`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final StudySessionRepository sessionRepository`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public RoomStudyStatusSnapshot getSnapshot( Long roomId, UUID requesterId )`<br>[backend/src/main/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryService.java:39](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryService.java#L39) | 호출 대상: `authorizationService.verifyMembership`, `roomMemberRepository.findAllByRoomIdOrderByIdAsc`, `sessionRepository.findActiveByRoomId`, `RoomMemberStudyStatus.fromActiveSession`, `activeByMember.put`, `status.memberId`, `memberships.stream().map((membership)->{ UUID memberId = membership.getMember().getId(); return activeByMember.getOrDefault(memberId, RoomMemberStudyStatus.idle(memberId)); }).toList`, `memberships.stream().map`, `memberships.stream`, `membership.getMember().getId`, `membership.getMember`, `activeByMember.getOrDefault`, `RoomMemberStudyStatus.idle`, `clock.instant`<br>반환: `activeByMember.getOrDefault(memberId, RoomMemberStudyStatus.idle(memberId))`; `new RoomStudyStatusSnapshot(roomId, clock.instant(), members)` |
