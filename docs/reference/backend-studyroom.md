# backend-studyroom 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.studyroom.controller

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### StudyRoomAutoPlaybackController.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomAutoPlaybackController @RestController @RequiredArgsConstructor @Validated @RequestMapping("/api/study-rooms/{roomId}/auto-playback") public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomAutoPlaybackControlService controlService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@GetMapping public StudyRoomAutoPlaybackResponse get( @PathVariable @Positive Long roomId, @AuthenticationPrincipal CustomOAuth2User user )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java:33](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java#L33) | 호출 대상: `controlService.get`, `memberId`<br>반환: `controlService.get(roomId, memberId(user))` |
| `@PostMapping("/start") public StudyRoomAutoPlaybackResponse start( @PathVariable @Positive Long roomId, @AuthenticationPrincipal CustomOAuth2User user, @RequestHeader("X-Playback-Revision") @Min(0) long expectedRevision, @RequestHeader("X-Auto-Playback-Revision") @Min(0) long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java:48](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java#L48) | 호출 대상: `controlService.start`, `memberId`<br>반환: `controlService.start(roomId, memberId(user), expectedRevision, expectedAutoRevision)` |
| `@PostMapping("/stop") public StudyRoomAutoPlaybackResponse stop( @PathVariable @Positive Long roomId, @AuthenticationPrincipal CustomOAuth2User user, @RequestHeader("X-Playback-Revision") @Min(0) long expectedRevision, @RequestHeader("X-Auto-Playback-Revision") @Min(0) long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java:71](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java#L71) | 호출 대상: `controlService.stop`, `memberId`<br>반환: `controlService.stop(roomId, memberId(user), expectedRevision, expectedAutoRevision)` |
| `@PostMapping("/skip") public StudyRoomAutoPlaybackResponse skip( @PathVariable @Positive Long roomId, @AuthenticationPrincipal CustomOAuth2User user, @RequestHeader("X-Playback-Revision") @Min(0) long expectedRevision, @RequestHeader("X-Auto-Playback-Revision") @Min(0) long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java:94](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java#L94) | 호출 대상: `controlService.skip`, `memberId`<br>반환: `controlService.skip(roomId, memberId(user), expectedRevision, expectedAutoRevision)` |
| `private UUID memberId(CustomOAuth2User user)`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java:117](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java#L117) | 호출 대상: `user.getMemberId`<br>분기 조건: `(user == null)`<br>예외: `new ResponseStatusException(HttpStatus.UNAUTHORIZED, "\ub85c\uadf8\uc778\uc774 \ud544\uc694\ud569\ub2c8\ub2e4.")`<br>반환: `user.getMemberId()` |

### StudyRoomBanController.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomBanController @Tag(name = "StudyRoomModeration", description = "\uc2a4\ud130\ub514\ub8f8 \ubc29\uc7a5 \uac15\ud1f4 \ubc0f \ucc28\ub2e8 \uad00\ub9ac API") @RestController @RequestMapping("/api/study-rooms/{roomId}/bans") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomModerationService moderationService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation( summary = "스터디룸 회원 차단", description = """ 방장만 사용할 수 있습니다. 현재 가입 중인 회원은 자동 강퇴되며, 활성 공부 세션은 시간 정산 후 종료됩니다. 차단된 회원은 해당 스터디룸에 재가입할 수 없습니다. """ ) @ApiResponse( responseCode = "204", description = "회원 차단 성공" ) @PostMapping("/{memberId}") public ResponseEntity<Void> ban( @AuthenticationPrincipal CustomOAuth2User authentication, @PathVariable Long roomId, @PathVariable UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java:34](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java#L34) | 호출 대상: `moderationService.ban`, `authentication.getMemberId`, `ResponseEntity.noContent().build`, `ResponseEntity.noContent`<br>반환: `ResponseEntity.noContent().build()` |
| `@Operation( summary = "스터디룸 회원 차단 해제", description = """ 방장만 사용할 수 있습니다. 차단을 해제해도 회원이 자동으로 재가입하지는 않습니다. """ ) @ApiResponse( responseCode = "204", description = "회원 차단 해제 성공" ) @DeleteMapping("/{memberId}") public ResponseEntity<Void> unban( @AuthenticationPrincipal CustomOAuth2User authentication, @PathVariable Long roomId, @PathVariable UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java:67](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java#L67) | 호출 대상: `moderationService.unban`, `authentication.getMemberId`, `ResponseEntity.noContent().build`, `ResponseEntity.noContent`<br>반환: `ResponseEntity.noContent().build()` |
| `@Operation( summary = "스터디룸 차단 회원 목록 조회", description = "방장만 차단 회원 목록을 조회할 수 있습니다." ) @ApiResponse( responseCode = "200", description = "차단 회원 목록 조회 성공" ) @GetMapping public ResponseEntity<StudyRoomBanListResponse> getBans( @AuthenticationPrincipal CustomOAuth2User authentication, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java:98](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java#L98) | 호출 대상: `moderationService.getBans`, `authentication.getMemberId`, `ResponseEntity.ok`<br>반환: `ResponseEntity.ok(response)` |

### StudyRoomController.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomController @Tag(name = "StudyRoom", description = "\uc0c1\uc124 \uc2a4\ud130\ub514\ub8f8 \uad00\ub9ac API") @RestController @RequestMapping("/api/study-rooms") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomService studyRoomService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "스터디룸 생성") @PostMapping public ResponseEntity<StudyRoomResponse> create( @AuthenticationPrincipal CustomOAuth2User principal, @Valid @RequestBody StudyRoomCreateRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:43](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L43) | 호출 대상: `principal.getMemberId`, `studyRoomService.create`, `ResponseEntity.created(URI.create("/api/study-rooms/" + response.id())).body`, `ResponseEntity.created`, `URI.create`, `response.id`<br>반환: `ResponseEntity.created(URI.create("/api/study-rooms/" + response.id())).body(response)` |
| `@Operation(summary = "공개 스터디룸 목록 조회") @GetMapping public ResponseEntity<Page<StudyRoomResponse>> findAll( Pageable pageable )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:65](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L65) | 호출 대상: `ResponseEntity.ok`, `studyRoomService.findAll`<br>반환: `ResponseEntity.ok(studyRoomService.findAll(pageable))` |
| `@Operation(summary = "스터디룸 상세 조회") @GetMapping("/{roomId}") public ResponseEntity<StudyRoomResponse> findById( @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:79](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L79) | 호출 대상: `ResponseEntity.ok`, `studyRoomService.findById`<br>반환: `ResponseEntity.ok(studyRoomService.findById(roomId))` |
| `@Operation(summary = "스터디룸 가입") @PostMapping("/{roomId}/join") public ResponseEntity<StudyRoomResponse> join( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @Valid @RequestBody(required = false) StudyRoomJoinRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:93](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L93) | 호출 대상: `principal.getMemberId`, `request.password`, `studyRoomService.join`, `ResponseEntity.ok`<br>반환: `ResponseEntity.ok(response)` |
| `@Operation(summary = "스터디룸 탈퇴") @DeleteMapping("/{roomId}/members/me") public ResponseEntity<Void> leave( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:121](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L121) | 호출 대상: `principal.getMemberId`, `studyRoomService.leave`, `ResponseEntity.noContent().build`, `ResponseEntity.noContent`<br>반환: `ResponseEntity.noContent().build()` |
| `@Operation(summary = "스터디룸 수정") @PatchMapping("/{roomId}") public ResponseEntity<StudyRoomResponse> update( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @Valid @RequestBody StudyRoomUpdateRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:138](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L138) | 호출 대상: `principal.getMemberId`, `ResponseEntity.ok`, `studyRoomService.update`<br>반환: `ResponseEntity.ok(studyRoomService.update(roomId, memberId, request))` |
| `@Operation(summary = "스터디룸 폐쇄") @DeleteMapping("/{roomId}") public ResponseEntity<Void> close( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:160](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L160) | 호출 대상: `principal.getMemberId`, `studyRoomService.close`, `ResponseEntity.noContent().build`, `ResponseEntity.noContent`<br>반환: `ResponseEntity.noContent().build()` |
| `@Operation(summary = "내가 소속된 스터디룸 조회") @GetMapping("/members/me") public ResponseEntity<MyStudyRoomResponse> getMyRoom( @AuthenticationPrincipal CustomOAuth2User principal )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:177](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L177) | 호출 대상: `principal.getMemberId`, `ResponseEntity.ok`, `studyRoomService.getMyRoom`<br>반환: `ResponseEntity.ok(studyRoomService.getMyRoom(memberId))` |
| `@Operation(summary = "스터디룸 공개 범위 변경") @PatchMapping("/{roomId}/visibility") public ResponseEntity<StudyRoomResponse> changeVisibility( @AuthenticationPrincipal CustomOAuth2User authentication, @PathVariable Long roomId, @Valid @RequestBody StudyRoomVisibilityChangeRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:189](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L189) | 호출 대상: `authentication.getMemberId`, `studyRoomService.changeVisibility`, `ResponseEntity.ok`<br>반환: `ResponseEntity.ok(response)` |
| `@Operation(summary = "스터디룸 비밀번호 변경") @PatchMapping("/{roomId}/password") public ResponseEntity<Void> changePassword( @AuthenticationPrincipal CustomOAuth2User authentication, @PathVariable Long roomId, @Valid @RequestBody StudyRoomPasswordChangeRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java:215](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java#L215) | 호출 대상: `authentication.getMemberId`, `studyRoomService.changePassword`, `ResponseEntity.noContent().build`, `ResponseEntity.noContent`<br>반환: `ResponseEntity.noContent().build()` |

### StudyRoomMemberQueryController.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomMemberQueryController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomMemberQueryController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomMemberQueryController @Tag(name = "StudyRoomMember", description = "\uc2a4\ud130\ub514\ub8f8 \ucc38\uc5ec\uc790 \uc870\ud68c API") @RestController @RequestMapping("/api/study-rooms") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomMemberQueryService memberQueryService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "스터디룸 참여자 목록 조회") @GetMapping("/{roomId}/members") public ResponseEntity<StudyRoomMembersResponse> getMembers( @AuthenticationPrincipal CustomOAuth2User authentication, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomMemberQueryController.java:30](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomMemberQueryController.java#L30) | 호출 대상: `authentication.getMemberId`, `memberQueryService.getMembers`, `ResponseEntity.ok`<br>반환: `ResponseEntity.ok(response)` |

### StudyRoomModerationController.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomModerationController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomModerationController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomModerationController @Tag(name = "StudyRoomModeration", description = "\uc2a4\ud130\ub514\ub8f8 \ubc29\uc7a5 \uad00\ub9ac API") @RestController @RequestMapping("/api/study-rooms") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomModerationService moderationService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation( summary = "스터디룸 회원 강퇴", description = "방장만 사용 가능하며, 강퇴된 회원은 재가입할 수 있습니다." ) @ApiResponse( responseCode = "204", description = "강퇴 성공" ) @PostMapping("/{roomId}/members/{targetMemberId}/kick") public ResponseEntity<Void> kick( @AuthenticationPrincipal CustomOAuth2User authentication, @PathVariable Long roomId, @PathVariable UUID targetMemberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomModerationController.java:29](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomModerationController.java#L29) | 호출 대상: `authentication.getMemberId`, `moderationService.kick`, `ResponseEntity.noContent().build`, `ResponseEntity.noContent`<br>반환: `ResponseEntity.noContent().build()` |

### StudyRoomPlaybackController.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomPlaybackController @RestController @RequiredArgsConstructor @RequestMapping("/api/study-rooms/{roomId}/playback") @Tag(name = "StudyRoomPlayback", description = "\uc2a4\ud130\ub514\ub8f8 \uac19\uc774\ubcf4\uae30 \uc7ac\uc0dd \uc81c\uc5b4 API") public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final String REVISION_HEADER = "X-Playback-Revision"`
- `private final StudyRoomPlaybackService playbackService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "현재 재생 상태 조회") @GetMapping public ResponseEntity<StudyRoomPlaybackSnapshot> getPlayback( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java:39](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java#L39) | 호출 대상: `ResponseEntity.ok().cacheControl(CacheControl.noStore()).body`, `ResponseEntity.ok().cacheControl`, `ResponseEntity.ok`, `CacheControl.noStore`, `playbackService.getPlayback`, `principal.getMemberId`<br>반환: `ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(playbackService.getPlayback(roomId, principal.getMemberId()))` |
| `@Operation(summary = "영상 선택 및 재생") @PostMapping("/play") public ResponseEntity<StudyRoomPlaybackSnapshot> play( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @RequestHeader(REVISION_HEADER) @Parameter(description = "현재 재생 상태 revision") long expectedRevision, @Valid @RequestBody PlayRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java:59](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java#L59) | 호출 대상: `ResponseEntity.ok`, `playbackService.play`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playbackService.play(roomId, principal.getMemberId(), request, expectedRevision))` |
| `@Operation(summary = "영상 일시정지") @PostMapping("/pause") public ResponseEntity<StudyRoomPlaybackSnapshot> pause( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @RequestHeader(REVISION_HEADER) long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java:83](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java#L83) | 호출 대상: `ResponseEntity.ok`, `playbackService.pause`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playbackService.pause(roomId, principal.getMemberId(), expectedRevision))` |
| `@Operation(summary = "영상 재개") @PostMapping("/resume") public ResponseEntity<StudyRoomPlaybackSnapshot> resume( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @RequestHeader(REVISION_HEADER) long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java:104](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java#L104) | 호출 대상: `ResponseEntity.ok`, `playbackService.resume`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playbackService.resume(roomId, principal.getMemberId(), expectedRevision))` |
| `@Operation(summary = "재생 위치 변경") @PostMapping("/seek") public ResponseEntity<StudyRoomPlaybackSnapshot> seek( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @RequestHeader(REVISION_HEADER) long expectedRevision, @Valid @RequestBody SeekRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java:125](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java#L125) | 호출 대상: `ResponseEntity.ok`, `playbackService.seek`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playbackService.seek(roomId, principal.getMemberId(), request, expectedRevision))` |
| `@Operation(summary = "영상 정지") @PostMapping("/stop") public ResponseEntity<StudyRoomPlaybackSnapshot> stop( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @RequestHeader(REVISION_HEADER) long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java:148](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java#L148) | 호출 대상: `ResponseEntity.ok`, `playbackService.stop`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playbackService.stop(roomId, principal.getMemberId(), expectedRevision))` |

### StudyRoomPlaylistController.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudyRoomPlaylistController @RestController @RequiredArgsConstructor @RequestMapping("/api/study-rooms/{roomId}") @Tag(name = "StudyRoomPlaylist", description = "\uc2a4\ud130\ub514\ub8f8 \uacf5\ub3d9 \uc720\ud29c\ube0c \uc7ac\uc0dd\ubaa9\ub85d") public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomPlaylistService playlistService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "재생목록 조회") @GetMapping("/playlist") public ResponseEntity<PlaylistResponse> getPlaylist( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java:33](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java#L33) | 호출 대상: `ResponseEntity.ok`, `playlistService.getPlaylist`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playlistService.getPlaylist(roomId, principal.getMemberId()))` |
| `@Operation(summary = "재생목록에 영상 추가") @ApiResponse(responseCode = "201", description = "영상 등록 성공") @PostMapping("/playlist/items") public ResponseEntity<ItemResponse> add( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @Valid @RequestBody AddRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java:47](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java#L47) | 호출 대상: `playlistService.add`, `principal.getMemberId`, `ResponseEntity.created(URI.create("/api/study-rooms/" + roomId + "/playlist/items/" + response.id())).body`, `ResponseEntity.created`, `URI.create`, `response.id`<br>반환: `ResponseEntity.created(URI.create("/api/study-rooms/" + roomId + "/playlist/items/" + response.id())).body(response)` |
| `@Operation(summary = "재생목록 영상 삭제") @ApiResponse(responseCode = "204", description = "삭제 성공") @DeleteMapping("/playlist/items/{itemId}") public ResponseEntity<Void> delete( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @PathVariable Long itemId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java:69](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java#L69) | 호출 대상: `playlistService.delete`, `principal.getMemberId`, `ResponseEntity.noContent().build`, `ResponseEntity.noContent`<br>반환: `ResponseEntity.noContent().build()` |
| `@Operation(summary = "재생목록 순서 변경") @PatchMapping("/playlist/items/order") public ResponseEntity<PlaylistResponse> reorder( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @Valid @RequestBody ReorderRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java:86](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java#L86) | 호출 대상: `ResponseEntity.ok`, `playlistService.reorder`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playlistService.reorder(roomId, principal.getMemberId(), request))` |
| `@Operation(summary = "같이보기 활성화 설정 변경") @PatchMapping("/watch-settings") public ResponseEntity<WatchSettingsResponse> changeSettings( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long roomId, @Valid @RequestBody WatchSettingsRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java:102](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java#L102) | 호출 대상: `ResponseEntity.ok`, `playlistService.changeWatchSettings`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(playlistService.changeWatchSettings(roomId, principal.getMemberId(), request))` |

## 패키지 com.notgae.backend.studyroom.domain

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### StudyRoom.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java)

방의 소유자·정원·공개범위·비밀번호·같이보기·자동재생·revision과 재생 상태를 관리하는 도메인 엔티티다.

타입: `CLASS StudyRoom @Entity @Table(name = "study_rooms", indexes = {@Index(name = "idx_study_rooms_owner", columnList = "owner_id"), @Index(name = "idx_study_rooms_status_created", columnList = "status, created_at")}) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public extends BaseTimeEntity`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", nullable = false) private Member owner`
- `@Column(nullable = false, length = 100) private String name`
- `@Column(length = 500) private String description`
- `@Column(nullable = false) private Integer capacity = 10`
- `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private StudyRoomStatus status = StudyRoomStatus.ACTIVE`
- `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private StudyRoomVisibility visibility = StudyRoomVisibility.PUBLIC`
- `@Column(name = "password_hash", length = 255) private String passwordHash`
- `@Column(name = "watch_enabled", nullable = false) private boolean watchEnabled = false`
- `@Column(name = "auto_playback_enabled", nullable = false) private boolean autoPlaybackEnabled = false`
- `@Enumerated(EnumType.STRING) @Column(name = "playback_stop_reason", nullable = false, length = 20) private StudyRoomPlaybackStopReason playbackStopReason = StudyRoomPlaybackStopReason.NONE`
- `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "playback_item_id") private StudyRoomPlaylistItem playbackItem`
- `@Embedded private StudyRoomPlayback playback = StudyRoomPlayback.stopped()`
- `@Column(name = "auto_playback_revision", nullable = false) private long autoPlaybackRevision = 0L`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Builder private StudyRoom( Member owner, String name, String description, Integer capacity, StudyRoomVisibility visibility, String passwordHash )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:89](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L89) | 호출 대상: `validateVisibility`<br>분기 조건: `(capacity == null \|\| capacity < 2 \|\| capacity > 50)`<br>값 변경: `this.owner = owner`; `this.name = name`; `this.description = description`; `this.capacity = capacity`; `this.visibility = resolvedVisibility`; `this.passwordHash = passwordHash`<br>예외: `new IllegalArgumentException("\uc2a4\ud130\ub514\ub8f8 \uc815\uc6d0\uc740 2~50\uba85\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")` |
| `public void enableAutoPlayback()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:122](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L122) | 호출 대상: `isWatchEnabled`, `Math.addExact`<br>분기 조건: `(!isWatchEnabled())`; `(changed)`<br>값 변경: `this.autoPlaybackEnabled = true`; `this.playbackStopReason = StudyRoomPlaybackStopReason.NONE`; `this.autoPlaybackRevision = Math.addExact(this.autoPlaybackRevision, 1L)`<br>예외: `new IllegalStateException("\uac19\uc774\ubcf4\uae30\uac00 \ube44\ud65c\uc131\ud654\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `public void disableAutoPlayback( StudyRoomPlaybackStopReason reason )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:145](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L145) | 호출 대상: `Math.addExact`<br>분기 조건: `(reason == null \|\| reason == StudyRoomPlaybackStopReason.NONE)`; `(changed)`<br>값 변경: `this.autoPlaybackEnabled = false`; `this.playbackStopReason = reason`; `this.autoPlaybackRevision = Math.addExact(this.autoPlaybackRevision, 1L)`<br>예외: `new IllegalArgumentException("\uc720\ud6a8\ud55c \uc790\ub3d9\uc7ac\uc0dd \uc911\uc9c0 \uc0ac\uc720\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")` |
| `public void changePlaybackItem( StudyRoomPlaylistItem item )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:169](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L169) | 호출 대상: `java.util.Objects.equals`, `item.getRoom().getId`, `item.getRoom`<br>분기 조건: `(item != null && !java.util.Objects.equals(this.id, item.getRoom().getId()))`<br>값 변경: `this.playbackItem = item`<br>예외: `new IllegalArgumentException("\ub2e4\ub978 \uc2a4\ud130\ub514\ub8f8\uc758 \uc601\uc0c1\uc740 \uc7ac\uc0dd\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `public void changeWatchEnabled(boolean enabled)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:194](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L194) | 호출 대상: `playback.getVideoId`, `changeWatchEnabled`<br>분기 조건: `(!enabled && playback.getVideoId() != null)`<br>예외: `new IllegalStateException("\uc7ac\uc0dd \uc601\uc0c1\uc774 \uc874\uc7ac\ud558\uba74 \ud604\uc7ac \uc2dc\uac01\uc744 \uc804\ub2ec\ud574\uc57c \ud569\ub2c8\ub2e4.")` |
| `public void changeWatchEnabled( boolean enabled, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:217](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L217) | 호출 대상: `requireNonNull`, `playbackSnapshot(now).status`, `playbackSnapshot`, `playback.pause`, `disableAutoPlayback`<br>분기 조건: `(this.status != StudyRoomStatus.ACTIVE)`; `(!enabled)`; `(wasPlaying)`; `(this.autoPlaybackEnabled \|\| wasPlaying)`<br>값 변경: `this.watchEnabled = enabled`<br>예외: `new IllegalStateException("\ud3d0\uc1c4\ub41c \uc2a4\ud130\ub514\ub8f8\uc5d0\uc11c\ub294 \uac19\uc774\ubcf4\uae30 \uc124\uc815\uc744 \ubcc0\uacbd\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `public void update(String name, String description)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:255](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L255) | 값 변경: `this.name = name`; `this.description = description` |
| `public void changeVisibility( StudyRoomVisibility visibility, String passwordHash )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:261](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L261) | 호출 대상: `validateVisibility`<br>값 변경: `this.visibility = visibility`; `this.passwordHash = passwordHash` |
| `public void changePassword(String newPasswordHash)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:271](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L271) | 호출 대상: `isPrivate`, `validateVisibility`<br>분기 조건: `(!isPrivate())`<br>값 변경: `this.passwordHash = newPasswordHash`<br>예외: `new IllegalStateException("\ube44\uacf5\uac1c \uc2a4\ud130\ub514\ub8f8\uc5d0\uc11c\ub9cc \ube44\ubc00\ubc88\ud638\ub97c \ubcc0\uacbd\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `private void validateVisibility( StudyRoomVisibility visibility, String passwordHash )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:287](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L287) | 호출 대상: `passwordHash.isBlank`<br>분기 조건: `(visibility == null)`; `(visibility == StudyRoomVisibility.PRIVATE && (passwordHash == null \|\| passwordHash.isBlank()))`; `(visibility == StudyRoomVisibility.PUBLIC && passwordHash != null)`<br>예외: `new IllegalArgumentException("\uc2a4\ud130\ub514\ub8f8 \uacf5\uac1c \ubc94\uc704\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("\ube44\uacf5\uac1c\ubc29\uc5d0\ub294 \ube44\ubc00\ubc88\ud638 \ud574\uc2dc\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uacf5\uac1c\ubc29\uc5d0\ub294 \ube44\ubc00\ubc88\ud638\ub97c \uc124\uc815\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `public void close()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:313](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L313) | 호출 대상: `playback.stop`, `disableAutoPlayback`<br>분기 조건: `(this.status == StudyRoomStatus.CLOSED)`; `(autoPlaybackEnabled)`<br>값 변경: `this.playbackItem = null`; `this.status = StudyRoomStatus.CLOSED`<br>예외: `new IllegalStateException("\uc774\ubbf8 \ud3d0\uc1c4\ub41c \uc2a4\ud130\ub514\ub8f8\uc785\ub2c8\ub2e4.")` |
| `public boolean isPublic ()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:328](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L328) | 반환: `this.visibility == StudyRoomVisibility.PUBLIC` |
| `public boolean isPrivate()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:331](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L331) | 반환: `this.visibility == StudyRoomVisibility.PRIVATE` |
| `public boolean isOwner(UUID id)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:334](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L334) | 호출 대상: `this.getOwner().getId().equals`, `this.getOwner().getId`, `this.getOwner`<br>반환: `this.getOwner().getId().equals(id)` |
| `public StudyRoomPlaybackSnapshot playbackSnapshot( Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:337](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L337) | 호출 대상: `playback.snapshot`<br>반환: `playback.snapshot(this.id, now)` |
| `public void startPlayback( String videoId, long startPositionMs, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:343](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L343) | 호출 대상: `validatePlaybackAvailable`, `playback.play` |
| `public void pausePlayback(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:352](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L352) | 호출 대상: `validatePlaybackAvailable`, `playback.pause` |
| `public void resumePlayback(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:357](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L357) | 호출 대상: `validatePlaybackAvailable`, `playback.resume` |
| `public void seekPlayback( long positionMs, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:362](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L362) | 호출 대상: `validatePlaybackAvailable`, `playback.seek` |
| `public void stopPlayback()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:370](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L370) | 호출 대상: `playback.stop` |
| `private void validatePlaybackAvailable()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:374](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L374) | 분기 조건: `(this.status != StudyRoomStatus.ACTIVE)`; `(!this.watchEnabled)`<br>예외: `new IllegalStateException("\ud3d0\uc1c4\ub41c \ubc29\uc5d0\uc11c\ub294 \uc7ac\uc0dd\uc744 \uc81c\uc5b4\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new IllegalStateException("\uac19\uc774\ubcf4\uae30\uac00 \ube44\ud65c\uc131\ud654\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `public boolean stopPlaybackIfVideo(String videoId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:389](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L389) | 호출 대상: `videoId.equals`, `playback.getVideoId`, `playback.stop`<br>분기 조건: `(videoId == null \|\| !videoId.equals(playback.getVideoId()))`<br>반환: `false`; `true` |
| `public long playbackRevision()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:400](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L400) | 호출 대상: `playback.getRevision`<br>반환: `playback.getRevision()` |
| `public boolean pauseForOwnerOffline(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:404](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L404) | 호출 대상: `requireNonNull`, `playbackSnapshot(now).status`, `playbackSnapshot`, `pausePlayback`, `disableAutoPlayback`<br>분기 조건: `(this.status != StudyRoomStatus.ACTIVE)`; `(!wasPlaying && !wasAutoEnabled)`; `(wasPlaying)`<br>반환: `false`; `true` |
| `public boolean recoverAfterServerRestart(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java:449](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java#L449) | 호출 대상: `requireNonNull`, `playbackSnapshot`, `snapshot.status`, `snapshot.anchorAt`, `pausePlayback`, `disableAutoPlayback`<br>분기 조건: `(this.status != StudyRoomStatus.ACTIVE)`; `(!wasPlaying && !wasAutoEnabled)`; `(wasPlaying)`; `(persistedAnchor == null)`<br>예외: `new IllegalStateException("PLAYING \uc0c1\ud0dc\uc5d0 \uc7ac\uc0dd \uae30\uc900 \uc2dc\uac01\uc774 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `false`; `true` |

### StudyRoomBan.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java)

방별 입장 금지 회원 관계를 저장한다.

타입: `CLASS StudyRoomBan @Entity @Table(name = "study_room_bans", uniqueConstraints = @UniqueConstraint(name = "uk_study_room_bans_room_member", columnNames = {"room_id", "member_id"}), indexes = @Index(name = "idx_study_room_bans_member", columnList = "member_id")) @EntityListeners(AuditingEntityListener.class) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false) private StudyRoom room`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id", nullable = false) private Member member`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "banned_by_id", nullable = false) private Member bannedBy`
- `@CreatedDate @Column(name = "banned_at", nullable = false, updatable = false) private Instant bannedAt`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private StudyRoomBan( StudyRoom room, Member member, Member bannedBy )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java:51](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java#L51) | 호출 대상: `Objects.requireNonNull`<br>값 변경: `this.room = Objects.requireNonNull(room)`; `this.member = Objects.requireNonNull(member)`; `this.bannedBy = Objects.requireNonNull(bannedBy)` |
| `public static StudyRoomBan of( StudyRoom room, Member member, Member bannedBy )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java:61](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java#L61) | 반환: `new StudyRoomBan(room, member, bannedBy)` |

### StudyRoomMember.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomMember.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomMember.java)

회원과 스터디룸의 소속 관계 및 가입 시각을 저장한다.

타입: `CLASS StudyRoomMember @Entity @Table(name = "study_room_members", uniqueConstraints = {@UniqueConstraint(name = "uk_study_room_members", columnNames = {"room_id", "member_id"}), @UniqueConstraint(name = "uk_study_room_members_member", columnNames = {"member_id"})}) @EntityListeners(AuditingEntityListener.class) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false) private StudyRoom room`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id", nullable = false) private Member member`
- `@CreatedDate @Column(name = "joined_at", nullable = false, updatable = false) private Instant joinedAt`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Builder private StudyRoomMember(StudyRoom room, Member member)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomMember.java:49](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomMember.java#L49) | 값 변경: `this.room = room`; `this.member = member` |

### StudyRoomPlayback.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java)

재생 상태, 영상, 기준 위치, anchorAt, revision을 관리하고 서버 시각에 따른 현재 위치를 계산하는 값 객체다.

타입: `CLASS StudyRoomPlayback @Embeddable @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final Pattern VIDEO_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{11}$")`
- `@Enumerated(EnumType.STRING) @Column(name = "playback_status", nullable = false, length = 16) private StudyRoomPlaybackStatus status = StudyRoomPlaybackStatus.STOPPED`
- `@Column(name = "playback_video_id", length = 11) private String videoId`
- `@Column(name = "playback_position_ms", nullable = false) private long positionMs = 0L`
- `@Column(name = "playback_anchor_at") private Instant anchorAt`
- `@Column(name = "playback_revision", nullable = false) private long revision = 0L`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static StudyRoomPlayback stopped()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:55](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L55) | 반환: `new StudyRoomPlayback()` |
| `void play( String videoId, long startPositionMs, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:63](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L63) | 호출 대상: `validateVideoId`, `validatePosition`, `Objects.requireNonNull`, `incrementRevision`<br>값 변경: `this.status = StudyRoomPlaybackStatus.PLAYING`; `this.videoId = videoId`; `this.positionMs = startPositionMs`; `this.anchorAt = now` |
| `void pause(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:84](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L84) | 호출 대상: `Objects.requireNonNull`, `positionAt`, `incrementRevision`<br>분기 조건: `(status != StudyRoomPlaybackStatus.PLAYING)`<br>값 변경: `this.positionMs = currentPosition`; `this.anchorAt = null`; `this.status = StudyRoomPlaybackStatus.PAUSED`<br>예외: `new IllegalStateException("\uc7ac\uc0dd \uc911\uc778 \uc601\uc0c1\ub9cc \uc77c\uc2dc\uc815\uc9c0\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `void resume(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:107](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L107) | 호출 대상: `Objects.requireNonNull`, `incrementRevision`<br>분기 조건: `(status != StudyRoomPlaybackStatus.PAUSED)`<br>값 변경: `this.status = StudyRoomPlaybackStatus.PLAYING`; `this.anchorAt = now`<br>예외: `new IllegalStateException("\uc77c\uc2dc\uc815\uc9c0\ub41c \uc601\uc0c1\ub9cc \uc7ac\uac1c\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `void seek( long newPositionMs, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:127](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L127) | 호출 대상: `validatePosition`, `Objects.requireNonNull`, `incrementRevision`<br>분기 조건: `(status == StudyRoomPlaybackStatus.STOPPED)`<br>값 변경: `this.positionMs = newPositionMs`; `this.anchorAt = status == StudyRoomPlaybackStatus.PLAYING ? now : null`<br>예외: `new IllegalStateException("\uc815\uc9c0 \uc0c1\ud0dc\uc5d0\uc11c\ub294 \ud0d0\uc0c9\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `void stop()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:156](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L156) | 호출 대상: `incrementRevision`<br>분기 조건: `(status == StudyRoomPlaybackStatus.STOPPED)`<br>값 변경: `this.status = StudyRoomPlaybackStatus.STOPPED`; `this.videoId = null`; `this.positionMs = 0L`; `this.anchorAt = null`<br>반환: `` |
| `public long positionAt(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:175](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L175) | 호출 대상: `Objects.requireNonNull`, `Math.max`, `Duration.between(anchorAt, now).toMillis`, `Duration.between`, `now.isBefore`<br>분기 조건: `(status == StudyRoomPlaybackStatus.STOPPED)`; `(status == StudyRoomPlaybackStatus.PAUSED)`; `(elapsedMs >= Long.MAX_VALUE - positionMs)`<br>값 변경: `elapsedMs = Math.max(0L, Duration.between(anchorAt, now).toMillis())`; `elapsedMs = now.isBefore(anchorAt) ? 0L : Long.MAX_VALUE`<br>반환: `0L`; `positionMs`; `Long.MAX_VALUE`; `positionMs + elapsedMs` |
| `StudyRoomPlaybackSnapshot snapshot( Long roomId, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:212](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L212) | 호출 대상: `positionAt`<br>반환: `new StudyRoomPlaybackSnapshot(roomId, status, videoId, positionMs, anchorAt, positionAt(now), revision, now)` |
| `private void incrementRevision()`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:232](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L232) | 분기 조건: `(revision == Long.MAX_VALUE)`<br>예외: `new IllegalStateException("\uc7ac\uc0dd \uc0c1\ud0dc \ubc84\uc804 \ud55c\ub3c4\ub97c \ucd08\uacfc\ud588\uc2b5\ub2c8\ub2e4.")` |
| `private static void validateVideoId(String videoId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:243](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L243) | 호출 대상: `VIDEO_ID_PATTERN.matcher(videoId).matches`, `VIDEO_ID_PATTERN.matcher`<br>분기 조건: `(videoId == null \|\| !VIDEO_ID_PATTERN.matcher(videoId).matches())`<br>예외: `new IllegalArgumentException("\uc62c\ubc14\ub974\uc9c0 \uc54a\uc740 YouTube videoId\uc785\ub2c8\ub2e4.")` |
| `private static void validatePosition(long positionMs)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java:253](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java#L253) | 분기 조건: `(positionMs < 0)`<br>예외: `new IllegalArgumentException("\uc7ac\uc0dd \uc704\uce58\ub294 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")` |

### StudyRoomPlaybackSnapshot.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackSnapshot.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackSnapshot.java)

영속 도메인/값 객체. 저장 필드, 제약 및 상태 전환 메소드가 아래에 정리되어 있다.

타입: `RECORD StudyRoomPlaybackSnapshot public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final StudyRoomPlaybackStatus status`
- `private final String videoId`
- `private final long basePositionMs`
- `private final Instant anchorAt`
- `private final long currentPositionMs`
- `private final long revision`
- `private final Instant serverTime`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomPlaybackStatus.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStatus.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM StudyRoomPlaybackStatus public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ STOPPED /* = new StudyRoomPlaybackStatus() */ /*enum*/`
- `/*public static final*/ PLAYING /* = new StudyRoomPlaybackStatus() */ /*enum*/`
- `/*public static final*/ PAUSED /* = new StudyRoomPlaybackStatus() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomPlaybackStopReason.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStopReason.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStopReason.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM StudyRoomPlaybackStopReason public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ NONE /* = new StudyRoomPlaybackStopReason() */ /*enum*/`
- `/*public static final*/ MANUAL /* = new StudyRoomPlaybackStopReason() */ /*enum*/`
- `/*public static final*/ OWNER_OFFLINE /* = new StudyRoomPlaybackStopReason() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomPlaylistHistory.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java)

완료·건너뛰기·취소 항목을 활성 대기열과 분리해 최종 상태와 원본 정보를 보관한다.

타입: `CLASS StudyRoomPlaylistHistory @Entity @Table(name = "study_room_playlist_history") @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false) private StudyRoom room`
- `@Column(name = "original_item_id", nullable = false, unique = true) private Long originalItemId`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "requested_by_id", nullable = false) private Member requestedBy`
- `@Column(name = "video_id", nullable = false, length = 20) private String videoId`
- `@Column(name = "video_title", length = 255) private String videoTitle`
- `@Column(name = "channel_title", length = 255) private String channelTitle`
- `@Column(name = "duration_ms") private Long durationMs`
- `@Enumerated(EnumType.STRING) @Column(name = "final_status", nullable = false, length = 20) private StudyRoomQueueFinalStatus finalStatus`
- `@Column(name = "requested_at", nullable = false) private Instant requestedAt`
- `@Column(name = "started_at") private Instant startedAt`
- `@Column(name = "finished_at", nullable = false) private Instant finishedAt`
- `@Column(name = "failure_reason", length = 500) private String failureReason`
- `@Column(name = "cancellation_reason", length = 20) private String cancellationReason`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private StudyRoomPlaylistHistory( StudyRoomPlaylistItem item, StudyRoomQueueFinalStatus finalStatus, Instant finishedAt, String failureReason )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java:71](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java#L71) | 호출 대상: `Objects.requireNonNull`, `item.getId`, `item.getQueueStatus`, `failureReason.isBlank`, `failureReason.length`, `item.getCreatedAt`, `finishedAt.isBefore`, `item.getStartedAt`, `item.getRoom`, `item.getAddedBy`, `item.getVideoId`, `item.getVideoTitle`, `item.getChannelTitle`, `item.getDurationMs`<br>분기 조건: `(item.getId() == null)`; `(queueStatus == null)`; `((finalStatus == StudyRoomQueueFinalStatus.COMPLETED \|\| finalStatus == StudyRoomQueueFinalStatus.SKIPPED) && queueStatus != StudyRoomQueueStatus.PLAYING)`; `(finalStatus == StudyRoomQueueFinalStatus.FAILED)`; `(failureReason == null \|\| failureReason.isBlank())`; `(failureReason.length() > 500)`; `(failureReason != null)`; `(finishedAt.isBefore(requestedAt))`; `(item.getStartedAt() != null && finishedAt.isBefore(item.getStartedAt()))`<br>값 변경: `this.room = Objects.requireNonNull(item.getRoom())`; `this.originalItemId = item.getId()`; `this.requestedBy = Objects.requireNonNull(item.getAddedBy())`; `this.videoId = Objects.requireNonNull(item.getVideoId())`; `this.videoTitle = item.getVideoTitle()`; `this.channelTitle = item.getChannelTitle()`; `this.durationMs = item.getDurationMs()`; `this.finalStatus = finalStatus`; `this.requestedAt = requestedAt`; `this.startedAt = item.getStartedAt()`; `this.finishedAt = finishedAt`; `this.failureReason = failureReason`<br>예외: `new IllegalArgumentException("\uc800\uc7a5\ub418\uc9c0 \uc54a\uc740 \uc601\uc0c1\uc740 \uc774\ub825\uc73c\ub85c \uc804\ud658\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new IllegalStateException("\uc601\uc0c1 \ub300\uae30\uc5f4 \uc0c1\ud0dc\uac00 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new IllegalStateException("\uc7ac\uc0dd \uc911\uc778 \uc601\uc0c1\ub9cc \uc644\ub8cc \ub610\ub294 \uac74\ub108\ub6f0\uae30 \ucc98\ub9ac\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc7ac\uc0dd \uc2e4\ud328 \uc0ac\uc720\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc2e4\ud328 \uc0ac\uc720\uac00 \ub108\ubb34 \uae41\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc2e4\ud328 \uc774\ub825\uc774 \uc544\ub2cc \uacbd\uc6b0 \uc2e4\ud328 \uc0ac\uc720\ub97c \uc800\uc7a5\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc885\ub8cc \uc2dc\uac01\uc774 \uc2e0\uccad \uc2dc\uac01\ubcf4\ub2e4 \ube60\ub97c \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc885\ub8cc \uc2dc\uac01\uc774 \uc7ac\uc0dd \uc2dc\uc791 \uc2dc\uac01\ubcf4\ub2e4 \ube60\ub97c \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `public static StudyRoomPlaylistHistory cancelledOnRoomClose( StudyRoomPlaylistItem item, Instant finishedAt )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java:157](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java#L157) | 값 변경: `history.cancellationReason = "ROOM_CLOSED"`<br>반환: `history` |
| `public static StudyRoomPlaylistHistory completed( StudyRoomPlaylistItem item, Instant finishedAt )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java:165](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java#L165) | 반환: `new StudyRoomPlaylistHistory(item, StudyRoomQueueFinalStatus.COMPLETED, finishedAt, null)` |
| `public static StudyRoomPlaylistHistory skipped( StudyRoomPlaylistItem item, Instant finishedAt )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java:177](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java#L177) | 반환: `new StudyRoomPlaylistHistory(item, StudyRoomQueueFinalStatus.SKIPPED, finishedAt, null)` |
| `public static StudyRoomPlaylistHistory failed( StudyRoomPlaylistItem item, Instant finishedAt, String reason )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java:189](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java#L189) | 반환: `new StudyRoomPlaylistHistory(item, StudyRoomQueueFinalStatus.FAILED, finishedAt, reason)` |

### StudyRoomPlaylistItem.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java)

활성 대기열 항목. 영상 메타데이터·신청자·정렬 순서·QUEUED/PLAYING 및 상태 전환을 관리한다.

타입: `CLASS StudyRoomPlaylistItem @Entity @Table(name = "study_room_playlist_items", uniqueConstraints = {@UniqueConstraint(name = "uk_room_playlist_video", columnNames = {"room_id", "video_id"}), @UniqueConstraint(name = "uk_room_playlist_sort_order", columnNames = {"room_id", "sort_order"})}) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public extends BaseTimeEntity`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final Pattern VIDEO_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{11}$")`
- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false, foreignKey = @ForeignKey(name = "fk_room_playlist_room")) private StudyRoom room`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "added_by", nullable = false, foreignKey = @ForeignKey(name = "fk_room_playlist_added_by")) private Member addedBy`
- `@Column(name = "video_id", nullable = false, length = 11) private String videoId`
- `@Column(name = "sort_order", nullable = false) private long sortOrder`
- `@Enumerated(EnumType.STRING) @Column(name = "queue_status", nullable = false, length = 20) private StudyRoomQueueStatus queueStatus = StudyRoomQueueStatus.QUEUED`
- `@Column(name = "duration_ms") private Long durationMs`
- `@Column(name = "video_title", length = 255) private String videoTitle`
- `@Column(name = "channel_title", length = 255) private String channelTitle`
- `@Column(name = "started_at") private Instant startedAt`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private StudyRoomPlaylistItem( StudyRoom room, Member addedBy, String videoId, long sortOrder )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java:102](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java#L102) | 값 변경: `this.room = room`; `this.addedBy = addedBy`; `this.videoId = videoId`; `this.sortOrder = sortOrder` |
| `public static StudyRoomPlaylistItem of( StudyRoom room, Member addedBy, String videoId, long sortOrder )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java:114](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java#L114) | 호출 대상: `room.getStatus`, `room.isWatchEnabled`, `VIDEO_ID_PATTERN.matcher(videoId).matches`, `VIDEO_ID_PATTERN.matcher`<br>분기 조건: `(room == null \|\| addedBy == null)`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!room.isWatchEnabled())`; `(videoId == null \|\| !VIDEO_ID_PATTERN.matcher(videoId).matches())`; `(sortOrder < 0)`<br>예외: `new IllegalArgumentException("\uc2a4\ud130\ub514\ub8f8\uacfc \ub4f1\ub85d\uc790\ub294 \ud544\uc218\uc785\ub2c8\ub2e4.")`; `new IllegalStateException("\ud65c\uc131\ud654\ub41c \uc2a4\ud130\ub514\ub8f8\uc5d0\ub9cc \uc601\uc0c1\uc744 \ucd94\uac00\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`; `new IllegalStateException("\uac19\uc774\ubcf4\uae30\uac00 \ube44\ud65c\uc131\ud654\ub418\uc5b4 \uc601\uc0c1\uc744 \ucd94\uac00\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc62c\ubc14\ub974\uc9c0 \uc54a\uc740 YouTube videoId\uc785\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc7ac\uc0dd\ubaa9\ub85d \uc21c\uc11c\ub294 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`<br>반환: `new StudyRoomPlaylistItem(room, addedBy, videoId, sortOrder)` |
| `public void changeSortOrder(long newSortOrder)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java:162](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java#L162) | 분기 조건: `(newSortOrder < 0)`<br>값 변경: `this.sortOrder = newSortOrder`<br>예외: `new IllegalArgumentException("\uc7ac\uc0dd\ubaa9\ub85d \uc21c\uc11c\ub294 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")` |
| `public void setValidatedMetadata( long durationMs, String title, String channelTitle )`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java:173](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java#L173) | 호출 대상: `title.isBlank`, `title.length`, `channelTitle.length`<br>분기 조건: `(this.queueStatus != StudyRoomQueueStatus.QUEUED)`; `(durationMs <= 0)`; `(title == null \|\| title.isBlank() \|\| title.length() > 255)`; `(channelTitle != null && channelTitle.length() > 255)`<br>값 변경: `this.durationMs = durationMs`; `this.videoTitle = title`; `this.channelTitle = channelTitle`<br>예외: `new IllegalStateException("\ub300\uae30 \uc911\uc778 \uc601\uc0c1\ub9cc \uba54\ud0c0\ub370\uc774\ud130\ub97c \ubcc0\uacbd\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc601\uc0c1 \uae38\uc774\ub294 \uc591\uc218\uc5ec\uc57c \ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc601\uc0c1 \uc81c\ubaa9\uc774 \uc720\ud6a8\ud558\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")`; `new IllegalArgumentException("\ucc44\ub110\uba85\uc774 \ub108\ubb34 \uae41\ub2c8\ub2e4.")` |
| `public void markPlaying(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java:210](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java#L210) | 호출 대상: `java.util.Objects.requireNonNull`<br>분기 조건: `(this.queueStatus != StudyRoomQueueStatus.QUEUED)`; `(durationMs == null \|\| durationMs <= 0)`<br>값 변경: `this.queueStatus = StudyRoomQueueStatus.PLAYING`; `this.startedAt = java.util.Objects.requireNonNull(now)`<br>예외: `new IllegalStateException("\uc774\ubbf8 \uc7ac\uc0dd \ub300\uc0c1\uc73c\ub85c \uc120\ud0dd\ub41c \uc601\uc0c1\uc785\ub2c8\ub2e4.")`; `new IllegalStateException("\uc601\uc0c1 \uba54\ud0c0\ub370\uc774\ud130 \uac80\uc99d\uc774 \ud544\uc694\ud569\ub2c8\ub2e4.")` |

### StudyRoomQueueFinalStatus.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueFinalStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueFinalStatus.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM StudyRoomQueueFinalStatus public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ COMPLETED /* = new StudyRoomQueueFinalStatus() */ /*enum*/`
- `/*public static final*/ SKIPPED /* = new StudyRoomQueueFinalStatus() */ /*enum*/`
- `/*public static final*/ CANCELLED /* = new StudyRoomQueueFinalStatus() */ /*enum*/`
- `/*public static final*/ FAILED /* = new StudyRoomQueueFinalStatus() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomQueueStatus.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueStatus.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM StudyRoomQueueStatus public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ QUEUED /* = new StudyRoomQueueStatus() */ /*enum*/`
- `/*public static final*/ PLAYING /* = new StudyRoomQueueStatus() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomStatus.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomStatus.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM StudyRoomStatus public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ ACTIVE /* = new StudyRoomStatus() */ /*enum*/`
- `/*public static final*/ CLOSED /* = new StudyRoomStatus() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomVisibility.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomVisibility.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomVisibility.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM StudyRoomVisibility public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ PUBLIC /* = new StudyRoomVisibility() */ /*enum*/`
- `/*public static final*/ PRIVATE /* = new StudyRoomVisibility() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.studyroom.dto

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### MyStudyRoomResponse.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/MyStudyRoomResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/MyStudyRoomResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD MyStudyRoomResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomAutoPlaybackResponse.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomAutoPlaybackResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomAutoPlaybackResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomAutoPlaybackResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final boolean autoPlaybackEnabled`
- `private final StudyRoomPlaybackStopReason stopReason`
- `private final StudyRoomPlaybackStatus status`
- `private final Long playbackItemId`
- `private final String videoId`
- `private final long currentPositionMs`
- `private final long revision`
- `private final long autoPlaybackRevision`
- `private final Instant serverTime`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static StudyRoomAutoPlaybackResponse from( StudyRoom room, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomAutoPlaybackResponse.java:19](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomAutoPlaybackResponse.java#L19) | 호출 대상: `room.playbackSnapshot`, `room.getId`, `room.isAutoPlaybackEnabled`, `room.getPlaybackStopReason`, `snapshot.status`, `room.getPlaybackItem`, `room.getPlaybackItem().getId`, `snapshot.videoId`, `snapshot.currentPositionMs`, `snapshot.revision`, `room.getAutoPlaybackRevision`<br>반환: `new StudyRoomAutoPlaybackResponse(room.getId(), room.isAutoPlaybackEnabled(), room.getPlaybackStopReason(), snapshot.status(), room.getPlaybackItem() == null ? null : room.getPlaybackItem().getId(), snapshot.videoId(), snapshot.currentPositionMs(), snapshot.revision(), room.getAutoPlaybackRevision(), now)` |

### StudyRoomBanListResponse.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomBanListResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomBanListResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomBanListResponse public` / `RECORD BannedMember public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final List<BannedMember> members`
- `private final UUID memberId`
- `private final String name`
- `private final Instant bannedAt`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomCreateRequest.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomCreateRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomCreateRequest.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomCreateRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotBlank @Size(max = 100) private final String name`
- `@Size(max = 500) private final String description`
- `@Min(2) @Max(50) private final Integer capacity`
- `private final StudyRoomVisibility visibility`
- `private final String password`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomCreateRequest( String name, String description, Integer capacity )`<br>[backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomCreateRequest.java:27](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomCreateRequest.java#L27) | 호출 대상: `this` |

### StudyRoomJoinRequest.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomJoinRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomJoinRequest.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomJoinRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final String password`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomMembersResponse.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomMembersResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomMembersResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomMembersResponse public` / `RECORD MemberItem public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long roomId`
- `private final List<MemberItem> members`
- `private final UUID memberId`
- `private final String name`
- `private final String profileImage`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomPasswordChangeRequest.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPasswordChangeRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPasswordChangeRequest.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomPasswordChangeRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotBlank private final String newPassword`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomPlaybackRequests.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaybackRequests.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaybackRequests.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `CLASS StudyRoomPlaybackRequests public final` / `RECORD PlayRequest public` / `RECORD SeekRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotNull @Positive private final Long itemId`
- `@NotNull @PositiveOrZero private final Long positionMs`
- `@NotNull @PositiveOrZero private final Long positionMs`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private StudyRoomPlaybackRequests()`<br>[backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaybackRequests.java:9](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaybackRequests.java#L9) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### StudyRoomPlaylistDtos.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `CLASS StudyRoomPlaylistDtos public final` / `RECORD AddRequest public` / `RECORD ReorderRequest public` / `RECORD WatchSettingsRequest public` / `RECORD ItemResponse public` / `RECORD PlaylistResponse public` / `RECORD WatchSettingsResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotBlank private final String url`
- `@NotNull private final List<@NotNull Long> itemIds`
- `@NotNull private final Boolean enabled`
- `private final Long id`
- `private final String videoId`
- `private final long sortOrder`
- `private final UUID addedBy`
- `private final Instant createdAt`
- `private final Long roomId`
- `private final boolean watchEnabled`
- `private final List<ItemResponse> items`
- `private final Long roomId`
- `private final boolean watchEnabled`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private StudyRoomPlaylistDtos()`<br>[backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java:14](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java#L14) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `public static ItemResponse from( StudyRoomPlaylistItem item )`<br>[backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java:35](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java#L35) | 호출 대상: `item.getId`, `item.getVideoId`, `item.getSortOrder`, `item.getAddedBy().getId`, `item.getAddedBy`, `item.getCreatedAt`<br>반환: `new ItemResponse(item.getId(), item.getVideoId(), item.getSortOrder(), item.getAddedBy().getId(), item.getCreatedAt())` |

### StudyRoomResponse.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long id`
- `private final UUID ownerId`
- `private final String name`
- `private final String description`
- `private final Integer capacity`
- `private final long memberCount`
- `private final StudyRoomStatus status`
- `private final Instant createdAt`
- `private final StudyRoomVisibility visibility`
- `private final boolean passwordRequired`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static StudyRoomResponse from( StudyRoom room, long memberCount )`<br>[backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomResponse.java:23](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomResponse.java#L23) | 호출 대상: `room.getId`, `room.getOwner().getId`, `room.getOwner`, `room.getName`, `room.getDescription`, `room.getCapacity`, `room.getStatus`, `room.getCreatedAt`, `room.getVisibility`, `room.isPrivate`<br>반환: `new StudyRoomResponse(room.getId(), room.getOwner().getId(), room.getName(), room.getDescription(), room.getCapacity(), memberCount, room.getStatus(), room.getCreatedAt(), room.getVisibility(), room.isPrivate())` |

### StudyRoomUpdateRequest.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomUpdateRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomUpdateRequest.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomUpdateRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotBlank @Size(max = 100) private final String name`
- `@Size(max = 500) private final String description`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudyRoomVisibilityChangeRequest.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomVisibilityChangeRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomVisibilityChangeRequest.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudyRoomVisibilityChangeRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotNull private final StudyRoomVisibility visibility`
- `private final String password`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.studyroom.filter

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### StudyRoomRecoveryGateFilter.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java](../../backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java)

복구가 끝나기 전 보호 대상 HTTP 요청을 거절하는 필터다.

타입: `CLASS StudyRoomRecoveryGateFilter @Component @Order(Ordered.HIGHEST_PRECEDENCE + 20) @RequiredArgsConstructor @ConditionalOnProperty(prefix = "notgae.playlist.recovery", name = "enabled", havingValue = "true") public extends OncePerRequestFilter`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRecoveryGate recoveryGate`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Override protected boolean shouldNotFilter( HttpServletRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java:34](../../backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java#L34) | 호출 대상: `request.getRequestURI`, `request.getContextPath`, `path.equals`, `path.startsWith`<br>반환: `!path.equals(prefix) && !path.startsWith(prefix + "/")` |
| `@Override protected void doFilterInternal( HttpServletRequest request, HttpServletResponse response, FilterChain filterChain ) throws ServletException, IOException`<br>[backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java:47](../../backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java#L47) | 호출 대상: `recoveryGate.isReady`, `response.setStatus`, `response.setHeader`, `response.setContentType`, `response.getWriter().write`, `response.getWriter`, `filterChain.doFilter`<br>분기 조건: `(!recoveryGate.isReady())`<br>반환: `` |

## 패키지 com.notgae.backend.studyroom.repository.projection

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### RoomMemberCount.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

타입: `INTERFACE RoomMemberCount public interface`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `Long getRoomId();`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java:4](../../backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java#L4) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Long getMemberCount();`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java:5](../../backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java#L5) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

## 패키지 com.notgae.backend.studyroom.repository

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### StudyRoomBanRepository.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudyRoomBanRepository public interface implements JpaRepository<StudyRoomBan, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `boolean existsByRoom_IdAndMember_Id( Long roomId, UUID memberId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java:15](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java#L15) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Optional<StudyRoomBan> findByRoom_IdAndMember_Id( Long roomId, UUID memberId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java:20](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java#L20) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT b FROM StudyRoomBan b JOIN FETCH b.member WHERE b.room.id = :roomId ORDER BY b.bannedAt DESC, b.id DESC """) List<StudyRoomBan> findAllForRoom( @Param("roomId") Long roomId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java:25](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java#L25) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### StudyRoomMemberRepository.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudyRoomMemberRepository public interface implements JpaRepository<StudyRoomMember, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `boolean existsByRoomIdAndMemberId( Long roomId, UUID memberId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:18](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L18) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT rm.room.id AS roomId, COUNT(rm.id) AS memberCount FROM StudyRoomMember rm WHERE rm.room.id IN :roomIds GROUP BY rm.room.id """) List<RoomMemberCount> countMembersByRoomIds( @Param("roomIds") List<Long> roomIds );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:23](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L23) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `long countByRoomId(Long roomId);`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:34](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L34) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Optional<StudyRoomMember> findByRoomIdAndMemberId( Long roomId, UUID memberId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:36](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L36) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `long deleteByRoomIdAndMemberId( Long roomId, UUID memberId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:41](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L41) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Optional<StudyRoomMember> findByMemberId(UUID memberId);`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:46](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L46) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@EntityGraph(attributePaths = {"member"}) List<StudyRoomMember> findAllByRoomIdOrderByIdAsc( Long roomId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:48](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L48) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT rm FROM StudyRoomMember rm JOIN FETCH rm.member WHERE rm.room.id = :roomId ORDER BY rm.joinedAt ASC, rm.id ASC """) List<StudyRoomMember> findAllWithMemberByRoomId( @Param("roomId") Long roomId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:53](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L53) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT r.id FROM StudyRoomMember membership JOIN membership.room r WHERE membership.member.id = :memberId AND r.owner.id = :memberId AND r.status = :status """) Optional<Long> findActiveOwnedRoomId( @Param("memberId") UUID memberId, @Param("status") StudyRoomStatus status );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java:64](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java#L64) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### StudyRoomPlaylistHistoryRepository.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudyRoomPlaylistHistoryRepository public interface implements JpaRepository<StudyRoomPlaylistHistory, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `Optional<StudyRoomPlaylistHistory> findByOriginalItemId( Long originalItemId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java:15](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java#L15) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `boolean existsByOriginalItemId( Long originalItemId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java:20](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java#L20) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Page<StudyRoomPlaylistHistory> findByRoom_IdOrderByFinishedAtDescIdDesc( Long roomId, Pageable pageable );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java:25](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java#L25) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### StudyRoomPlaylistItemRepository.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudyRoomPlaylistItemRepository public interface implements JpaRepository<StudyRoomPlaylistItem, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `List<StudyRoomPlaylistItem> findByRoom_IdOrderBySortOrderAscIdAsc(Long roomId);`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:18](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L18) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `boolean existsByRoom_IdAndVideoId( Long roomId, String videoId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:22](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Optional<StudyRoomPlaylistItem> findByIdAndRoom_Id( Long itemId, Long roomId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:28](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L28) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT MAX(item.sortOrder) FROM StudyRoomPlaylistItem item WHERE item.room.id = :roomId """) Long findMaxSortOrderByRoomId( @Param("roomId") Long roomId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:35](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L35) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Optional<StudyRoomPlaylistItem> findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc( Long roomId, StudyRoomQueueStatus queueStatus );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:49](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L49) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `List<StudyRoomPlaylistItem> findByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc( Long roomId, StudyRoomQueueStatus queueStatus );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:56](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L56) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `long countByRoom_Id(Long roomId);`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:63](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L63) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `long countByRoom_IdAndAddedBy_Id( Long roomId, UUID memberId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java:66](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java#L66) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### StudyRoomRepository.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudyRoomRepository public interface implements JpaRepository<StudyRoom, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `Page<StudyRoom> findByStatus( StudyRoomStatus status, Pageable pageable );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java:22](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Lock(LockModeType.PESSIMISTIC_WRITE) @Query(""" SELECT r FROM StudyRoom r WHERE r.id = :roomId """) Optional<StudyRoom> findByIdForUpdate( @Param("roomId") Long roomId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java:27](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java#L27) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT r FROM StudyRoom r JOIN FETCH r.playbackItem item WHERE r.id > :afterId AND r.status = :status ORDER BY r.id ASC """) List<StudyRoom> findPlaybackItemRoomsAfter( @Param("afterId") Long afterId, @Param("status") StudyRoomStatus status, Pageable pageable );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java:37](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java#L37) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT r.owner.id FROM StudyRoom r WHERE r.id = :roomId """) Optional<UUID> findOwnerIdForQueueStart( @Param("roomId") Long roomId );`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java:51](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java#L51) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### StudyRoomStartupRecoveryScanRepository.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomStartupRecoveryScanRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomStartupRecoveryScanRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `CLASS StudyRoomStartupRecoveryScanRepository @Repository @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final JdbcTemplate jdbcTemplate`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public List<Long> scanAfter( long afterRoomId, int batchSize )`<br>[backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomStartupRecoveryScanRepository.java:23](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomStartupRecoveryScanRepository.java#L23) | 호출 대상: `jdbcTemplate.queryForList`<br>분기 조건: `(afterRoomId < 0)`; `(batchSize < 1 \|\| batchSize > 1000)`<br>예외: `new IllegalArgumentException("afterRoomId\ub294 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("batchSize\ub294 1~1000\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`<br>반환: `jdbcTemplate.queryForList("SELECT r.id\nFROM study_rooms r\nWHERE r.id > ?\n AND r.status = \'ACTIVE\'\n AND (\n r.playback_status = \'PLAYING\'\n OR r.auto_playback_enabled = true\n )\nORDER BY r.id ASC\nLIMIT ?\n", Long.class, afterRoomId, batchSize)` |

## 패키지 com.notgae.backend.studyroom.scheduler

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### StudyRoomPlaybackCompletionScheduler.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java](../../backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java)

완료 후보 처리 및 유휴 방 다음 항목 시작을 주기적으로 조정한다. 기능 플래그와 복구 게이트를 확인한다.

타입: `CLASS StudyRoomPlaybackCompletionScheduler @Slf4j @Component @ConditionalOnProperty(prefix = "notgae.playlist.completion", name = "enabled", havingValue = "true") public` / `RECORD TickResult public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomPlaybackCompletionScanService completionScanService`
- `private final StudyRoomPlaylistFinishService finishService`
- `private final StudyRoomIdleAutoPlaybackScanService idleScanService`
- `private final StudyRoomOnlineQueuePlaybackService onlineQueueService`
- `private final StudyRoomRecoveryGate recoveryGate`
- `private final int batchSize`
- `private long lastCompletionRoomId = 0L`
- `private long lastIdleRoomId = 0L`
- `private final int scannedCount`
- `private final int dueCount`
- `private final int completedCount`
- `private final int startedCount`
- `private final int failedCount`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomPlaybackCompletionScheduler( StudyRoomPlaybackCompletionScanService completionScanService, StudyRoomPlaylistFinishService finishService, StudyRoomIdleAutoPlaybackScanService idleScanService, StudyRoomOnlineQueuePlaybackService onlineQueueService, @Value("${notgae.playlist.completion.batch-size:100}") int batchSize, StudyRoomRecoveryGate recoveryGate )`<br>[backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java:32](../../backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java#L32) | 분기 조건: `(batchSize < 1 \|\| batchSize > 1000)`<br>값 변경: `this.completionScanService = completionScanService`; `this.finishService = finishService`; `this.idleScanService = idleScanService`; `this.onlineQueueService = onlineQueueService`; `this.batchSize = batchSize`; `this.recoveryGate = recoveryGate`<br>예외: `new IllegalArgumentException("batch-size\ub294 1~1000\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")` |
| `@Scheduled( fixedDelayString = "${notgae.playlist.completion.fixed-delay-ms:1000}", initialDelayString = "${notgae.playlist.completion.initial-delay-ms:10000}" ) public void scheduledTick()`<br>[backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java:57](../../backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java#L57) | 호출 대상: `runOnce`, `result.completedCount`, `result.startedCount`, `result.failedCount`, `log.info`, `result.dueCount`<br>분기 조건: `(result.completedCount() > 0 \|\| result.startedCount() > 0 \|\| result.failedCount() > 0)` |
| `public synchronized TickResult runOnce()`<br>[backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java:81](../../backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java#L81) | 호출 대상: `recoveryGate.isReady`, `log.debug`, `completionScanService.scanAfter`, `completionBatch.scannedCount`, `completionBatch.lastScannedId`, `completionBatch.duePlaybacks`, `finishService.completeIfElapsed`, `due.roomId`, `due.expectedRevision`, `result.isPresent`, `due.itemId`, `result.get().revision`, `result.get`, `log.error`, `idleScanService.scanAfter`, `idleBatch.scannedCount`, `idleBatch.lastScannedId`, `idleBatch.candidates`, `onlineQueueService.startNextIfOwnerOnline`, `candidate.roomId`, `candidate.expectedRevision`, `result.get().itemId`, `completionBatch.duePlaybacks().size`<br>분기 조건: `(!recoveryGate.isReady())`; `(result.isPresent())`<br>값 변경: `lastCompletionRoomId = completionBatch.scannedCount() < batchSize ? 0L : completionBatch.lastScannedId()`; `lastIdleRoomId = idleBatch.scannedCount() < batchSize ? 0L : idleBatch.lastScannedId()`<br>반환: `new TickResult(0, 0, 0, 0, 0)`; `new TickResult(completionBatch.scannedCount(), completionBatch.duePlaybacks().size(), completed, started, failed)` |

## 패키지 com.notgae.backend.studyroom.service

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### RoomJoinAttemptLimiter.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiter.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiter.java)

비공개 방 비밀번호 가입 시도의 횟수·대기 시간을 관리해 반복 입력을 제한한다.

타입: `CLASS RoomJoinAttemptLimiter @Component @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final long MAX_ATTEMPTS = 5`
- `private static final long WINDOW_SECONDS = 600`
- `private static final RedisScript<Long> ATTEMPT_SCRIPT = new DefaultRedisScript<>("local count = redis.call(\'INCR\', KEYS[1])\n\nif count == 1 then\n redis.call(\'EXPIRE\', KEYS[1], ARGV[1])\nend\n\nreturn count\n", Long.class)`
- `private final StringRedisTemplate redisTemplate`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public void acquire(UUID memberId, Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiter.java:37](../../backend/src/main/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiter.java#L37) | 호출 대상: `redisTemplate.execute`, `List.of`, `String.valueOf`<br>분기 조건: `(attempts == null)`; `(attempts > MAX_ATTEMPTS)`<br>예외: `new IllegalStateException("\ube44\ubc00\ubc88\ud638 \uc2dc\ub3c4 \ud69f\uc218\ub97c \ud655\uc778\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "\ube44\ubc00\ubc88\ud638 \uc2dc\ub3c4 \ud69f\uc218\ub97c \ucd08\uacfc\ud588\uc2b5\ub2c8\ub2e4. \uc7a0\uc2dc \ud6c4 \ub2e4\uc2dc \uc2dc\ub3c4\ud574\uc8fc\uc138\uc694.")` |

### StudyRoomAutoPlaybackControlService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java)

방장 온라인 상태를 보장하는 실행 구간에서 자동재생 명령을 위임한다. skip 이력 확정 후 다음 영상 시작을 별도 트랜잭션에서 시도한다.

타입: `CLASS StudyRoomAutoPlaybackControlService @Slf4j @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomOwnerConnectionRegistry registry`
- `private final StudyRoomAutoPlaybackTxService txService`
- `private final StudyRoomQueuePlaybackService queuePlaybackService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomAutoPlaybackResponse start( Long roomId, UUID ownerId, long expectedRevision, long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java:31](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java#L31) | 호출 대상: `executeWhileOwnerOnline`, `txService.start`<br>반환: `executeWhileOwnerOnline(roomId, ownerId, ()->txService.start(roomId, ownerId, expectedRevision, expectedAutoRevision))` |
| `public StudyRoomAutoPlaybackResponse stop( Long roomId, UUID ownerId, long expectedRevision, long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java:49](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java#L49) | 호출 대상: `executeWhileOwnerOnline`, `txService.stop`<br>반환: `executeWhileOwnerOnline(roomId, ownerId, ()->txService.stop(roomId, ownerId, expectedRevision, expectedAutoRevision))` |
| `public StudyRoomAutoPlaybackResponse skip( Long roomId, UUID ownerId, long expectedRevision, long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java:67](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java#L67) | 호출 대상: `executeWhileOwnerOnline`, `txService.skip`, `skipped.autoPlaybackEnabled`, `queuePlaybackService.startNextIfIdle`, `skipped.revision`, `log.error`, `skipped.skippedItemId`, `txService.get`<br>분기 조건: `(skipped.autoPlaybackEnabled())`<br>반환: `executeWhileOwnerOnline(roomId, ownerId, ()->{ /*missing*/ skipped = txService.skip(roomId, ownerId, expectedRevision, expectedAutoRevision); if (skipped.autoPlaybackEnabled()) { try { queuePlaybackService.startNextIfIdle(roomId, skipped.revision()); } catch (RuntimeException ex) { log.error("Next video start failed after skip: roomId={}, itemId={}", roomId, skipped.skippedItemId(), ex); } } return txService.get(roomId, ownerId); })`; `txService.get(roomId, ownerId)` |
| `public StudyRoomAutoPlaybackResponse get( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java:109](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java#L109) | 호출 대상: `txService.get`<br>반환: `txService.get(roomId, memberId)` |
| `private <T> T executeWhileOwnerOnline( Long roomId, UUID ownerId, Supplier<T> operation )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java:116](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java#L116) | 호출 대상: `Objects.requireNonNull`, `roomRepository.findOwnerIdForQueueStart(roomId).orElseThrow`, `roomRepository.findOwnerIdForQueueStart`, `actualOwnerId.equals`, `registry.runIfOnline`, `result.set`, `operation.get`, `result.get`<br>분기 조건: `(!actualOwnerId.equals(ownerId))`; `(!executed)`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`; `new ResponseStatusException(HttpStatus.CONFLICT, "\ubc29\uc7a5\uc774 \uc2a4\ud130\ub514\ub8f8\uc5d0 \uc628\ub77c\uc778\uc73c\ub85c \uc5f0\uacb0\ub418\uc5b4 \uc788\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")`<br>반환: `result.get()` |

### StudyRoomAutoPlaybackTxService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java)

자동재생 시작·중지·건너뛰기·조회. 방 잠금, 방장 권한, playback revision과 autoPlaybackRevision을 검사하며 상태 변경과 이벤트를 확정한다.

타입: `CLASS StudyRoomAutoPlaybackTxService @Service @RequiredArgsConstructor public` / `RECORD FinishCommandResult public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomQueuePlaybackService queuePlaybackService`
- `private final StudyRoomPlaylistFinishService finishService`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final Long skippedItemId`
- `private final long revision`
- `private final boolean autoPlaybackEnabled`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public StudyRoomAutoPlaybackResponse start( Long roomId, UUID ownerId, long expectedRevision, long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:34](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L34) | 호출 대상: `lockedAndValidated`, `room.isWatchEnabled`, `conflict`, `Instant.now`, `room.playbackSnapshot`, `snapshot.status`, `room.isAutoPlaybackEnabled`, `hasMatchingCurrentItem`, `StudyRoomAutoPlaybackResponse.from`, `room.getAutoPlaybackRevision`, `room.enableAutoPlayback`, `room.resumePlayback`, `publishSettingsChanged`, `publishPlaybackChanged`, `room.getPlaybackItem`, `queuePlaybackService.startNextIfIdle`<br>분기 조건: `(!room.isWatchEnabled())`; `(snapshot.status() == StudyRoomPlaybackStatus.PLAYING)`; `(!room.isAutoPlaybackEnabled() \|\| !hasMatchingCurrentItem(room, now))`; `(snapshot.status() == StudyRoomPlaybackStatus.PAUSED)`; `(!hasMatchingCurrentItem(room, now))`; `(room.getAutoPlaybackRevision() != oldAutoRevision)`; `(room.getPlaybackItem() != null)`<br>예외: `conflict("\uac19\uc774\ubcf4\uae30\uac00 \ube44\ud65c\uc131\ud654\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.")`; `conflict("\ub2e4\ub978 \uc601\uc0c1\uc774 \uc774\ubbf8 \uc7ac\uc0dd \uc911\uc785\ub2c8\ub2e4.")`; `conflict("\uc7ac\uac1c \uac00\ub2a5\ud55c \ub300\uae30\uc5f4 \uc601\uc0c1\uc774 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `conflict("\ud604\uc7ac \uc7ac\uc0dd \ud56d\ubaa9\uc774 \uc815\ub9ac\ub418\uc9c0 \uc54a\uc558\uc2b5\ub2c8\ub2e4.")`<br>반환: `StudyRoomAutoPlaybackResponse.from(room, now)`; `StudyRoomAutoPlaybackResponse.from(room, Instant.now(clock))` |
| `@Transactional public StudyRoomAutoPlaybackResponse stop( Long roomId, UUID ownerId, long expectedRevision, long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:112](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L112) | 호출 대상: `lockedAndValidated`, `Instant.now`, `room.playbackSnapshot`, `room.isAutoPlaybackEnabled`, `snapshot.status`, `conflict`, `StudyRoomAutoPlaybackResponse.from`, `room.getAutoPlaybackRevision`, `room.pausePlayback`, `room.disableAutoPlayback`, `publishSettingsChanged`, `publishPlaybackChanged`<br>분기 조건: `(!room.isAutoPlaybackEnabled())`; `(snapshot.status() == StudyRoomPlaybackStatus.PLAYING)`; `(wasPlaying)`; `(room.getAutoPlaybackRevision() != oldAutoRevision)`<br>예외: `conflict("\uc218\ub3d9 \uc7ac\uc0dd \uc911\uc778 \uc601\uc0c1\uc785\ub2c8\ub2e4.")`<br>반환: `StudyRoomAutoPlaybackResponse.from(room, now)` |
| `@Transactional public FinishCommandResult skip( Long roomId, UUID ownerId, long expectedRevision, long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:162](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L162) | 호출 대상: `lockedAndValidated`, `hasMatchingCurrentItem`, `Instant.now`, `conflict`, `room.isAutoPlaybackEnabled`, `finishService.skipCurrent`, `finished.itemId`, `finished.revision`<br>분기 조건: `(!hasMatchingCurrentItem(room, Instant.now(clock)))`<br>예외: `conflict("\uac74\ub108\ub6f8 \ub300\uae30\uc5f4 \uc601\uc0c1\uc774 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `new FinishCommandResult(finished.itemId(), finished.revision(), autoEnabled)` |
| `@Transactional(readOnly = true) public StudyRoomAutoPlaybackResponse get( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:195](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L195) | 호출 대상: `Objects.requireNonNull`, `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`, `room.getStatus`, `roomMemberRepository.existsByRoomIdAndMemberId`, `StudyRoomAutoPlaybackResponse.from`, `Instant.now`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new BusinessException(ErrorCode.ROOM_NOT_JOINED)`<br>반환: `StudyRoomAutoPlaybackResponse.from(room, Instant.now(clock))` |
| `private StudyRoom lockedAndValidated( Long roomId, UUID ownerId, long expectedRevision, long expectedAutoRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:225](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L225) | 호출 대상: `Objects.requireNonNull`, `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `room.getStatus`, `room.isOwner`, `room.playbackRevision`, `conflict`, `room.getAutoPlaybackRevision`<br>분기 조건: `(expectedRevision < 0 \|\| expectedAutoRevision < 0)`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!room.isOwner(ownerId))`; `(room.playbackRevision() != expectedRevision)`; `(room.getAutoPlaybackRevision() != expectedAutoRevision)`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "revision\uc740 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`; `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`; `conflict("\uc7ac\uc0dd \uc0c1\ud0dc revision\uc774 \ubcc0\uacbd\ub418\uc5c8\uc2b5\ub2c8\ub2e4.")`; `conflict("\uc790\ub3d9\uc7ac\uc0dd \uc124\uc815 revision\uc774 \ubcc0\uacbd\ub418\uc5c8\uc2b5\ub2c8\ub2e4.")`<br>반환: `room` |
| `private boolean hasMatchingCurrentItem( StudyRoom room, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:266](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L266) | 호출 대상: `room.getPlaybackItem`, `item.getQueueStatus`, `room.playbackSnapshot`, `snapshot.status`, `Objects.equals`, `item.getVideoId`, `snapshot.videoId`<br>분기 조건: `(item == null \|\| item.getQueueStatus() != StudyRoomQueueStatus.PLAYING)`<br>반환: `false`; `active && Objects.equals(item.getVideoId(), snapshot.videoId())` |
| `private void publishSettingsChanged(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:289](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L289) | 호출 대상: `eventPublisher.publishEvent` |
| `private void publishPlaybackChanged(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:295](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L295) | 호출 대상: `eventPublisher.publishEvent`, `room.getId`, `room.playbackRevision` |
| `private ResponseStatusException conflict(String message)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java:304](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java#L304) | 반환: `new ResponseStatusException(HttpStatus.CONFLICT, message)` |

### StudyRoomIdleAutoPlaybackScanService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomIdleAutoPlaybackScanService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomIdleAutoPlaybackScanService.java)

같이보기·자동재생이 켜지고 STOPPED이며 QUEUED 항목이 남은 방을 커서 방식으로 스캔한다.

타입: `CLASS StudyRoomIdleAutoPlaybackScanService @Service @RequiredArgsConstructor public` / `RECORD IdleCandidate public` / `RECORD ScanBatch public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final JdbcTemplate jdbcTemplate`
- `private final Long roomId`
- `private final long expectedRevision`
- `private final int scannedCount`
- `private final long lastScannedId`
- `private final List<IdleCandidate> candidates`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional(readOnly = true) public ScanBatch scanAfter(long afterId, int batchSize)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomIdleAutoPlaybackScanService.java:17](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomIdleAutoPlaybackScanService.java#L17) | 호출 대상: `jdbcTemplate.query`, `rs.getLong`, `candidates.isEmpty`, `candidates.getLast().roomId`, `candidates.getLast`, `candidates.size`, `List.copyOf`<br>분기 조건: `(afterId < 0 \|\| batchSize < 1 \|\| batchSize > 1000)`<br>예외: `new IllegalArgumentException("\uc2a4\uce94 \ubc94\uc704\uac00 \uc62c\ubc14\ub974\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")`<br>반환: `new ScanBatch(candidates.size(), lastId, List.copyOf(candidates))` |

### StudyRoomMemberQueryService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryService.java)

방 소속과 접근 조건을 검증한 뒤 회원 프로필 목록을 응답한다.

타입: `CLASS StudyRoomMemberQueryService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomMembersResponse getMembers( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryService.java:30](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryService.java#L30) | 호출 대상: `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`, `room.getStatus`, `roomMemberRepository.existsByRoomIdAndMemberId`, `roomMemberRepository.findAllWithMemberByRoomId(roomId).stream().map((roomMember)->{ Member member = roomMember.getMember(); return new StudyRoomMembersResponse.MemberItem(member.getId(), member.getName(), member.getProfileImage()); }).toList`, `roomMemberRepository.findAllWithMemberByRoomId(roomId).stream().map`, `roomMemberRepository.findAllWithMemberByRoomId(roomId).stream`, `roomMemberRepository.findAllWithMemberByRoomId`, `roomMember.getMember`, `member.getId`, `member.getName`, `member.getProfileImage`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new BusinessException(ErrorCode.ROOM_NOT_JOINED)`<br>반환: `new StudyRoomMembersResponse.MemberItem(member.getId(), member.getName(), member.getProfileImage())`; `new StudyRoomMembersResponse(roomId, members)` |

### StudyRoomModerationService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java)

방장의 강퇴·밴·밴 해제와 밴 목록을 처리한다. 소속·공부 상태·자기 자신 대상 여부 등 서버 정책을 검사하고 접근 회수 이벤트를 발행한다.

타입: `CLASS StudyRoomModerationService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final List<StudySessionStatus> ACTIVE_STATUSES = List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED)`
- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final MemberRepository memberRepository`
- `private final StudySessionRepository sessionRepository`
- `private final StudyRoomBanRepository banRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public void kick( Long roomId, UUID ownerId, UUID targetMemberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java:51](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java#L51) | 호출 대상: `memberRepository.findByIdForUpdate(targetMemberId).orElseThrow`, `memberRepository.findByIdForUpdate`, `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `room.isOwner`, `room.getStatus`, `roomMemberRepository.findByRoomIdAndMemberId(roomId, targetMemberId).orElseThrow`, `roomMemberRepository.findByRoomIdAndMemberId`, `evictJoinedMember`<br>분기 조건: `(!room.isOwner(ownerId))`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(room.isOwner(targetMemberId))`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`; `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uc2a4\ud130\ub514\ub8f8 \ubc29\uc7a5\uc740 \uac15\ud1f4\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public void ban( Long roomId, UUID ownerId, UUID targetMemberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java:113](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java#L113) | 호출 대상: `memberRepository.findByIdForUpdate(targetMemberId).orElseThrow`, `memberRepository.findByIdForUpdate`, `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `room.isOwner`, `room.getStatus`, `ownerId.equals`, `banRepository.existsByRoom_IdAndMember_Id`, `StudyRoomBan.of`, `room.getOwner`, `banRepository.save`, `roomMemberRepository.findByRoomIdAndMemberId(roomId, targetMemberId).ifPresent`, `roomMemberRepository.findByRoomIdAndMemberId`, `evictJoinedMember`<br>분기 조건: `(!room.isOwner(ownerId))`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(ownerId.equals(targetMemberId))`; `(banRepository.existsByRoom_IdAndMember_Id(roomId, targetMemberId))`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`; `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\ubc29\uc7a5\uc740 \uc790\uc2e0\uc744 \ucc28\ub2e8\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.CONFLICT, "\uc774\ubbf8 \ucc28\ub2e8\ub41c \ud68c\uc6d0\uc785\ub2c8\ub2e4.")` |
| `@Transactional public void unban( Long roomId, UUID ownerId, UUID targetMemberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java:187](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java#L187) | 호출 대상: `memberRepository.findByIdForUpdate(targetMemberId).orElseThrow`, `memberRepository.findByIdForUpdate`, `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `room.isOwner`, `room.getStatus`, `banRepository.findByRoom_IdAndMember_Id(roomId, targetMemberId).orElseThrow`, `banRepository.findByRoom_IdAndMember_Id`, `banRepository.delete`<br>분기 조건: `(!room.isOwner(ownerId))`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`; `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)` |
| `@Transactional(readOnly = true) public StudyRoomBanListResponse getBans( Long roomId, UUID ownerId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java:226](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java#L226) | 호출 대상: `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`, `room.isOwner`, `room.getStatus`, `banRepository.findAllForRoom(roomId).stream().map((ban)->new StudyRoomBanListResponse.BannedMember(ban.getMember().getId(), ban.getMember().getName(), ban.getBannedAt())).toList`, `banRepository.findAllForRoom(roomId).stream().map`, `banRepository.findAllForRoom(roomId).stream`, `banRepository.findAllForRoom`, `ban.getMember().getId`, `ban.getMember`, `ban.getMember().getName`, `ban.getBannedAt`<br>분기 조건: `(!room.isOwner(ownerId))`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`; `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`<br>반환: `new StudyRoomBanListResponse(roomId, members)` |
| `private void evictJoinedMember( Long roomId, UUID targetMemberId, StudyRoomMember membership )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java:257](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java#L257) | 호출 대상: `sessionRepository.findByMemberIdAndStatusIn(targetMemberId, ACTIVE_STATUSES).ifPresent`, `sessionRepository.findByMemberIdAndStatusIn`, `session.getRoom().getId().equals`, `session.getRoom().getId`, `session.getRoom`, `session.finish`, `clock.instant`, `roomMemberRepository.delete`, `eventPublisher.publishEvent`<br>분기 조건: `(!session.getRoom().getId().equals(roomId))`<br>예외: `new IllegalStateException("\uacf5\ubd80 \uc138\uc158\uc758 \uc2a4\ud130\ub514\ub8f8 \uc815\ubcf4\uac00 \uc77c\uce58\ud558\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")` |

### StudyRoomOnlineQueuePlaybackService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackService.java)

방장이 온라인인 조건에서만 다음 대기열 항목을 시작하도록 registry와 queue 서비스를 연결한다.

타입: `CLASS StudyRoomOnlineQueuePlaybackService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomOwnerConnectionRegistry connectionRegistry`
- `private final StudyRoomQueuePlaybackService queuePlaybackService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public Optional<StudyRoomQueuePlaybackService.QueueStartResult> startNextIfOwnerOnline( Long roomId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackService.java:34](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackService.java#L34) | 호출 대상: `Objects.requireNonNull`, `roomRepository.findOwnerIdForQueueStart(roomId).orElseThrow`, `roomRepository.findOwnerIdForQueueStart`, `Optional.empty`, `connectionRegistry.runIfOnline`, `result.set`, `queuePlaybackService.startNextIfIdle`, `result.get`<br>분기 조건: `(expectedRevision < 0)`<br>예외: `new IllegalArgumentException("expectedRevision\uc740 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`<br>반환: `result.get()` |

### StudyRoomOwnerOfflineTxService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxService.java)

방장 오프라인 유예 만료 후 방을 잠그고 재생 위치를 보존하며 OWNER_OFFLINE 중지 상태를 반영한다.

타입: `CLASS StudyRoomOwnerOfflineTxService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public boolean pauseForOwnerOffline( Long roomId, UUID ownerId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxService.java:28](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxService.java#L28) | 호출 대상: `Objects.requireNonNull`, `roomRepository.findByIdForUpdate(roomId).orElse`, `roomRepository.findByIdForUpdate`, `room.getStatus`, `room.isOwner`, `room.playbackRevision`, `room.getAutoPlaybackRevision`, `room.pauseForOwnerOffline`, `Instant.now`, `eventPublisher.publishEvent`<br>분기 조건: `(room == null \|\| room.getStatus() != StudyRoomStatus.ACTIVE \|\| !room.isOwner(ownerId))`; `(!changed)`; `(room.getAutoPlaybackRevision() != previousAutoRevision)`; `(room.playbackRevision() != previousRevision)`<br>반환: `false`; `true` |

### StudyRoomPlaybackCompletionScanService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanService.java)

재생 중인 방을 ID 커서와 배치 크기로 스캔하고 서버 재생 위치가 영상 길이에 도달한 후보를 반환한다.

타입: `CLASS StudyRoomPlaybackCompletionScanService @Service @RequiredArgsConstructor public` / `RECORD DuePlayback public` / `RECORD ScanBatch public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final Clock clock`
- `private final Long roomId`
- `private final Long itemId`
- `private final long expectedRevision`
- `private final int scannedCount`
- `private final long lastScannedId`
- `private final List<DuePlayback> duePlaybacks`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional(readOnly = true) public ScanBatch scanAfter( long afterId, int batchSize )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanService.java:36](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanService.java#L36) | 호출 대상: `roomRepository.findPlaybackItemRoomsAfter`, `PageRequest.of`, `rooms.isEmpty`, `List.of`, `Instant.now`, `room.getPlaybackItem`, `item.getQueueStatus`, `item.getDurationMs`, `room.playbackSnapshot`, `snapshot.status`, `Objects.equals`, `snapshot.videoId`, `item.getVideoId`, `snapshot.currentPositionMs`, `duePlaybacks.add`, `room.getId`, `item.getId`, `room.playbackRevision`, `rooms.get(rooms.size() - 1).getId`, `rooms.get`, `rooms.size`, `List.copyOf`<br>분기 조건: `(afterId < 0)`; `(batchSize < 1 \|\| batchSize > 1000)`; `(rooms.isEmpty())`; `(item == null)`; `(item.getQueueStatus() != StudyRoomQueueStatus.PLAYING)`; `(durationMs == null \|\| durationMs <= 0)`; `(snapshot.status() != StudyRoomPlaybackStatus.PLAYING)`; `(!Objects.equals(snapshot.videoId(), item.getVideoId()))`; `(snapshot.currentPositionMs() < durationMs)`<br>예외: `new IllegalArgumentException("afterId\ub294 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("batchSize\ub294 1~1000\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`<br>반환: `new ScanBatch(0, afterId, List.of())`; `new ScanBatch(rooms.size(), lastScannedId, List.copyOf(duePlaybacks))` |

### StudyRoomPlaybackService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java)

수동 play/pause/resume/seek/stop을 방장 권한과 예상 revision 검사 뒤 적용한다. 자동 대기열과의 충돌을 방지하고 새 스냅샷을 발행한다.

타입: `CLASS StudyRoomPlaybackService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final StudyRoomPlaylistItemRepository playlistRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomPlaybackSnapshot getPlayback( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:40](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L40) | 호출 대상: `getRoom`, `validateActive`, `validateMember`, `room.playbackSnapshot`, `clock.instant`<br>반환: `room.playbackSnapshot(clock.instant())` |
| `@Transactional public StudyRoomPlaybackSnapshot play( Long roomId, UUID memberId, PlayRequest request, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:56](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L56) | 호출 대상: `request.itemId`, `request.positionMs`, `badRequest`, `getRoomForUpdate`, `validateControlPermission`, `validateRevision`, `playlistRepository.findByIdAndRoom_Id(request.itemId(), roomId).orElseThrow`, `playlistRepository.findByIdAndRoom_Id`, `item.getQueueStatus`, `clock.instant`, `requireManualPlaybackMode`, `room.startPlayback`, `item.getVideoId`, `room.playbackSnapshot`, `publishPlaybackChanged`<br>분기 조건: `(request == null \|\| request.itemId() == null \|\| request.itemId() <= 0 \|\| request.positionMs() == null \|\| request.positionMs() < 0)`; `(item.getQueueStatus() == StudyRoomQueueStatus.QUEUED \|\| item.getQueueStatus() == StudyRoomQueueStatus.PLAYING)`<br>예외: `badRequest("\uc7ac\uc0dd \ud56d\ubaa9\uacfc \uc704\uce58\uac00 \uc62c\ubc14\ub974\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.CONFLICT, "\ub300\uae30\uc5f4 \uc601\uc0c1\uc740 \uc218\ub3d9 \uc120\ud0dd \uc7ac\uc0dd\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4. \uc790\ub3d9\uc7ac\uc0dd \uc2dc\uc791 API\ub97c \uc0ac\uc6a9\ud558\uc138\uc694.")`<br>반환: `snapshot` |
| `@Transactional public StudyRoomPlaybackSnapshot pause( Long roomId, UUID memberId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:130](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L130) | 호출 대상: `getRoomForUpdate`, `validateControlPermission`, `validateRevision`, `clock.instant`, `requireStatus`, `requireManualPlaybackMode`, `rejectQueueManagedPlayback`, `room.pausePlayback`, `room.playbackSnapshot`, `publishPlaybackChanged`<br>반환: `snapshot` |
| `@Transactional public StudyRoomPlaybackSnapshot resume( Long roomId, UUID memberId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:168](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L168) | 호출 대상: `getRoomForUpdate`, `validateControlPermission`, `validateRevision`, `clock.instant`, `requireStatus`, `requireManualPlaybackMode`, `rejectQueueManagedPlayback`, `room.resumePlayback`, `room.playbackSnapshot`, `publishPlaybackChanged`<br>반환: `snapshot` |
| `@Transactional public StudyRoomPlaybackSnapshot seek( Long roomId, UUID memberId, SeekRequest request, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:206](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L206) | 호출 대상: `request.positionMs`, `badRequest`, `getRoomForUpdate`, `validateControlPermission`, `validateRevision`, `clock.instant`, `room.playbackSnapshot(now).status`, `room.playbackSnapshot`, `conflict`, `requireManualPlaybackMode`, `rejectQueueManagedPlayback`, `room.seekPlayback`, `publishPlaybackChanged`<br>분기 조건: `(request == null \|\| request.positionMs() == null \|\| request.positionMs() < 0)`; `(room.playbackSnapshot(now).status() == StudyRoomPlaybackStatus.STOPPED)`<br>예외: `badRequest("\uc7ac\uc0dd \uc704\uce58\ub294 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`; `conflict("\uc7ac\uc0dd \uc911\uc774\uac70\ub098 \uc77c\uc2dc\uc815\uc9c0\ub41c \uc601\uc0c1\uc774 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `snapshot` |
| `@Transactional public StudyRoomPlaybackSnapshot stop( Long roomId, UUID memberId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:251](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L251) | 호출 대상: `getRoomForUpdate`, `validateControlPermission`, `validateRevision`, `room.playbackRevision`, `requireManualPlaybackMode`, `rejectQueueManagedPlayback`, `room.stopPlayback`, `room.playbackSnapshot`, `clock.instant`, `snapshot.revision`, `publishPlaybackChanged`<br>분기 조건: `(snapshot.revision() != beforeRevision)`<br>반환: `snapshot` |
| `private StudyRoom getRoom(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:284](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L284) | 호출 대상: `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`<br>반환: `roomRepository.findById(roomId).orElseThrow(()->new BusinessException(ErrorCode.ROOM_NOT_FOUND))` |
| `private StudyRoom getRoomForUpdate(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:293](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L293) | 호출 대상: `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`<br>반환: `roomRepository.findByIdForUpdate(roomId).orElseThrow(()->new BusinessException(ErrorCode.ROOM_NOT_FOUND))` |
| `private void validateActive(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:302](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L302) | 호출 대상: `room.getStatus`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)` |
| `private void validateMember( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:310](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L310) | 호출 대상: `roomMemberRepository.existsByRoomIdAndMemberId`<br>분기 조건: `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`<br>예외: `new ResponseStatusException(HttpStatus.FORBIDDEN, "\ud574\ub2f9 \uc2a4\ud130\ub514\ub8f8\uc758 \uac00\uc785 \ud68c\uc6d0\ub9cc \uc774\uc6a9\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `private void validateControlPermission( StudyRoom room, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:325](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L325) | 호출 대상: `validateActive`, `validateMember`, `room.getId`, `room.isOwner`, `room.isWatchEnabled`<br>분기 조건: `(!room.isOwner(memberId))`; `(!room.isWatchEnabled())`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`; `new ResponseStatusException(HttpStatus.FORBIDDEN, "\uac19\uc774\ubcf4\uae30\uac00 \ube44\ud65c\uc131\ud654\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `private void requireStatus( StudyRoom room, Instant now, StudyRoomPlaybackStatus expected, String message )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:346](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L346) | 호출 대상: `room.playbackSnapshot(now).status`, `room.playbackSnapshot`, `conflict`<br>분기 조건: `(room.playbackSnapshot(now).status() != expected)`<br>예외: `conflict(message)` |
| `private void publishPlaybackChanged( StudyRoomPlaybackSnapshot snapshot )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:357](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L357) | 호출 대상: `eventPublisher.publishEvent`, `snapshot.roomId`, `snapshot.revision` |
| `private static ResponseStatusException badRequest( String message )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:368](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L368) | 반환: `new ResponseStatusException(HttpStatus.BAD_REQUEST, message)` |
| `private static ResponseStatusException conflict( String message )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:377](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L377) | 반환: `new ResponseStatusException(HttpStatus.CONFLICT, message)` |
| `private void validateRevision( StudyRoom room, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:386](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L386) | 호출 대상: `room.playbackRevision`<br>분기 조건: `(expectedRevision < 0)`; `(currentRevision != expectedRevision)`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uc7ac\uc0dd \uc0c1\ud0dc revision\uc740 0 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.CONFLICT, "\uc7ac\uc0dd \uc0c1\ud0dc\uac00 \ubcc0\uacbd\ub418\uc5c8\uc2b5\ub2c8\ub2e4. \ucd5c\uc2e0 \uc0c1\ud0dc\ub97c \ub2e4\uc2dc \uc870\ud68c\ud558\uc138\uc694.")` |
| `private void requireManualPlaybackMode(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:407](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L407) | 호출 대상: `room.isAutoPlaybackEnabled`<br>분기 조건: `(room.isAutoPlaybackEnabled())`<br>예외: `new ResponseStatusException(HttpStatus.CONFLICT, "\uc790\ub3d9\uc7ac\uc0dd \ubaa8\ub4dc\uc5d0\uc11c\ub294 \uae30\uc874 \uc218\ub3d9 \uc7ac\uc0dd \uba85\ub839\uc744 \uc0ac\uc6a9\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `private void rejectQueueManagedPlayback(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java:417](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java#L417) | 호출 대상: `room.isAutoPlaybackEnabled`, `room.getPlaybackItem`<br>분기 조건: `(room.isAutoPlaybackEnabled() \|\| room.getPlaybackItem() != null)`<br>예외: `new ResponseStatusException(HttpStatus.CONFLICT, "\ub300\uae30\uc5f4 \uc601\uc0c1\uc740 \uc790\ub3d9\uc7ac\uc0dd API\ub85c \uc81c\uc5b4\ud574\uc57c \ud569\ub2c8\ub2e4.")` |

### StudyRoomPlaylistAddTxService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java)

사전 검사와 외부 API 이후의 최종 추가를 분리한다. 최종 추가는 방 행 잠금 안에서 자격·중복·신청 정책을 재검사하고 항목·쿨다운·변경 이벤트를 함께 기록한다.

타입: `CLASS StudyRoomPlaylistAddTxService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final StudyRoomPlaylistItemRepository playlistRepository`
- `private final MemberRepository memberRepository`
- `private final StudyRoomVideoRequestLimiter requestLimiter`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional(readOnly = true) public void preflight( Long roomId, UUID memberId, String videoId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java:50](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java#L50) | 호출 대상: `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`, `validateEligibility`, `validateDuplicate`, `requestLimiter.validatePreflight`, `Instant.now` |
| `@Transactional public ItemResponse addValidated( Long roomId, UUID memberId, ValidatedYoutubeVideo video )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java:79](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java#L79) | 호출 대상: `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `validateEligibility`, `validateDuplicate`, `video.videoId`, `Instant.now`, `requestLimiter.validateLocked`, `playlistRepository.findMaxSortOrderByRoomId`, `Long.valueOf(Long.MAX_VALUE).equals`, `Long.valueOf`, `memberRepository.getReferenceById`, `StudyRoomPlaylistItem.of`, `item.setValidatedMetadata`, `video.durationMs`, `video.title`, `video.channelTitle`, `playlistRepository.saveAndFlush`, `requestLimiter.recordAcceptedLocked`, `eventPublisher.publishEvent`, `ItemResponse.from`<br>분기 조건: `(Long.valueOf(Long.MAX_VALUE).equals(maxOrder))`<br>예외: `new ResponseStatusException(HttpStatus.CONFLICT, "\uc7ac\uc0dd\ubaa9\ub85d \uc21c\uc11c\ub97c \ub354 \uc774\uc0c1 \uc99d\uac00\uc2dc\ud0ac \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `ItemResponse.from(saved)` |
| `private void validateEligibility( StudyRoom room, Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java:183](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java#L183) | 호출 대상: `room.getStatus`, `roomMemberRepository.existsByRoomIdAndMemberId`, `room.isWatchEnabled`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`; `(!room.isWatchEnabled())`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new ResponseStatusException(HttpStatus.FORBIDDEN, "\ud574\ub2f9 \uc2a4\ud130\ub514\ub8f8\uc758 \uac00\uc785 \ud68c\uc6d0\ub9cc \uc774\uc6a9\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.FORBIDDEN, "\uac19\uc774\ubcf4\uae30\uac00 \ube44\ud65c\uc131\ud654\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `private void validateDuplicate( Long roomId, String videoId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java:217](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java#L217) | 호출 대상: `playlistRepository.existsByRoom_IdAndVideoId`<br>분기 조건: `(playlistRepository.existsByRoom_IdAndVideoId(roomId, videoId))`<br>예외: `new ResponseStatusException(HttpStatus.CONFLICT, "\uc774\ubbf8 \uc7ac\uc0dd\ubaa9\ub85d\uc5d0 \ub4f1\ub85d\ub41c \uc601\uc0c1\uc785\ub2c8\ub2e4.")` |

### StudyRoomPlaylistFinishService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java)

현재 항목과 revision/길이 조건을 확인해 종료·건너뛰기 이력을 확정하고 활성 대기열에서 제거한다.

타입: `CLASS StudyRoomPlaylistFinishService @Service @RequiredArgsConstructor public` / `RECORD FinishResult public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final StudyRoomPlaylistItemRepository playlistRepository`
- `private final StudyRoomPlaylistHistoryRepository historyRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`
- `private final Long itemId`
- `private final StudyRoomQueueFinalStatus finalStatus`
- `private final long revision`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public Optional<FinishResult> completeIfElapsed( Long roomId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:45](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L45) | 호출 대상: `validateInput`, `getLockedRoom`, `room.playbackRevision`, `Optional.empty`, `room.getPlaybackItem`, `item.getQueueStatus`, `Instant.now`, `room.playbackSnapshot`, `snapshot.status`, `Objects.equals`, `snapshot.videoId`, `item.getVideoId`, `item.getDurationMs`, `snapshot.currentPositionMs`, `Optional.of`, `finishCurrent`<br>분기 조건: `(room.playbackRevision() != expectedRevision)`; `(item == null)`; `(item.getQueueStatus() != StudyRoomQueueStatus.PLAYING)`; `(snapshot.status() != StudyRoomPlaybackStatus.PLAYING)`; `(!Objects.equals(snapshot.videoId(), item.getVideoId()))`; `(durationMs == null \|\| durationMs <= 0)`; `(snapshot.currentPositionMs() < durationMs)`<br>반환: `Optional.empty()`; `Optional.of(finishCurrent(room, item, StudyRoomQueueFinalStatus.COMPLETED, now, null))` |
| `@Transactional public FinishResult skipCurrent( Long roomId, UUID memberId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:113](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L113) | 호출 대상: `validateInput`, `Objects.requireNonNull`, `getLockedRoom`, `roomMemberRepository.existsByRoomIdAndMemberId`, `room.isOwner`, `requireRevision`, `requireCurrentPlayingItem`, `Instant.now`, `finishCurrent`<br>분기 조건: `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`; `(!room.isOwner(memberId))`<br>예외: `new ResponseStatusException(HttpStatus.FORBIDDEN, "\uc2a4\ud130\ub514\ub8f8 \uac00\uc785 \ud68c\uc6d0\ub9cc \uc774\uc6a9\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`; `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)`<br>반환: `finishCurrent(room, item, StudyRoomQueueFinalStatus.SKIPPED, Instant.now(clock), null)` |
| `@Transactional public Optional<FinishResult> failCurrent( Long roomId, long expectedRevision, String failureReason )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:164](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L164) | 호출 대상: `validateInput`, `validateFailureReason`, `getLockedRoom`, `room.playbackRevision`, `Optional.empty`, `room.getPlaybackItem`, `item.getQueueStatus`, `Instant.now`, `isCurrentPlayback`, `Optional.of`, `finishCurrent`<br>분기 조건: `(room.playbackRevision() != expectedRevision)`; `(item == null \|\| item.getQueueStatus() != StudyRoomQueueStatus.PLAYING)`; `(!isCurrentPlayback(room, item, now))`<br>반환: `Optional.empty()`; `Optional.of(finishCurrent(room, item, StudyRoomQueueFinalStatus.FAILED, now, failureReason))` |
| `@Transactional public FinishResult failQueued( Long roomId, Long itemId, String failureReason )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:207](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L207) | 호출 대상: `Objects.requireNonNull`, `validateFailureReason`, `getLockedRoom`, `playlistRepository.findByIdAndRoom_Id(itemId, roomId).orElseThrow`, `playlistRepository.findByIdAndRoom_Id`, `item.getQueueStatus`, `room.getPlaybackItem`, `Objects.equals`, `room.getPlaybackItem().getId`, `Instant.now`, `StudyRoomPlaylistHistory.failed`, `historyRepository.saveAndFlush`, `playlistRepository.delete`, `playlistRepository.flush`, `publishPlaylistChanged`, `room.playbackRevision`<br>분기 조건: `(item.getQueueStatus() != StudyRoomQueueStatus.QUEUED)`; `(room.getPlaybackItem() != null && Objects.equals(room.getPlaybackItem().getId(), itemId))`<br>예외: `new ResponseStatusException(HttpStatus.CONFLICT, "\ub300\uae30 \uc911\uc778 \uc601\uc0c1\ub9cc \ucc98\ub9ac\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`; `new IllegalStateException("\ud604\uc7ac \uc7ac\uc0dd \ub300\uc0c1\uc73c\ub85c \uc120\ud0dd\ub41c \uc601\uc0c1\uc744 QUEUED \uc2e4\ud328 \ucc98\ub9ac\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `new FinishResult(itemId, StudyRoomQueueFinalStatus.FAILED, room.playbackRevision())` |
| `private FinishResult finishCurrent( StudyRoom room, StudyRoomPlaylistItem item, StudyRoomQueueFinalStatus finalStatus, Instant finishedAt, String failureReason )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:276](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L276) | 호출 대상: `room.getId`, `item.getId`, `StudyRoomPlaylistHistory.completed`, `StudyRoomPlaylistHistory.skipped`, `StudyRoomPlaylistHistory.failed`, `historyRepository.saveAndFlush`, `room.stopPlaybackIfVideo`, `item.getVideoId`, `room.changePlaybackItem`, `roomRepository.flush`, `playlistRepository.delete`, `playlistRepository.flush`, `publishPlaylistChanged`, `eventPublisher.publishEvent`, `room.playbackRevision`<br>분기 조건: `(!playbackStopped)`<br>예외: `new IllegalArgumentException("Cancellation requires room closure")`; `new IllegalStateException("\ud604\uc7ac \uc601\uc0c1\uc758 \uc7ac\uc0dd \uc0c1\ud0dc\ub97c \uc885\ub8cc\ud558\uc9c0 \ubabb\ud588\uc2b5\ub2c8\ub2e4.")`<br>반환: `new FinishResult(itemId, finalStatus, room.playbackRevision())` |
| `private StudyRoom getLockedRoom(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:354](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L354) | 호출 대상: `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `room.getStatus`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`<br>반환: `room` |
| `private void validateInput( Long roomId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:373](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L373) | 분기 조건: `(roomId == null \|\| expectedRevision < 0)`<br>예외: `new IllegalArgumentException("roomId \ub610\ub294 expectedRevision\uc774 \uc62c\ubc14\ub974\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")` |
| `private void requireRevision( StudyRoom room, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:384](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L384) | 호출 대상: `room.playbackRevision`<br>분기 조건: `(room.playbackRevision() != expectedRevision)`<br>예외: `new ResponseStatusException(HttpStatus.CONFLICT, "\uc7ac\uc0dd \uc0c1\ud0dc\uac00 \ub2e4\ub978 \uc694\uccad\uc5d0 \uc758\ud574 \ubcc0\uacbd\ub418\uc5c8\uc2b5\ub2c8\ub2e4.")` |
| `private StudyRoomPlaylistItem requireCurrentPlayingItem( StudyRoom room, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:396](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L396) | 호출 대상: `room.getPlaybackItem`, `item.getQueueStatus`, `isCurrentPlayback`<br>분기 조건: `(item == null \|\| item.getQueueStatus() != StudyRoomQueueStatus.PLAYING \|\| !isCurrentPlayback(room, item, now))`<br>예외: `new ResponseStatusException(HttpStatus.CONFLICT, "\ud604\uc7ac \uc885\ub8cc\ud560 \uc218 \uc788\ub294 \uc7ac\uc0dd \uc601\uc0c1\uc774 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `item` |
| `private boolean isCurrentPlayback( StudyRoom room, StudyRoomPlaylistItem item, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:415](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L415) | 호출 대상: `room.playbackSnapshot`, `snapshot.status`, `Objects.equals`, `snapshot.videoId`, `item.getVideoId`<br>반환: `active && Objects.equals(snapshot.videoId(), item.getVideoId())` |
| `private void validateFailureReason(String failureReason)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:434](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L434) | 호출 대상: `failureReason.isBlank`, `failureReason.length`<br>분기 조건: `(failureReason == null \|\| failureReason.isBlank() \|\| failureReason.length() > 500)`<br>예외: `new IllegalArgumentException("\uc2e4\ud328 \uc0ac\uc720\ub294 1~500\uc790\uc5ec\uc57c \ud569\ub2c8\ub2e4.")` |
| `private void publishPlaylistChanged(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java:445](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java#L445) | 호출 대상: `eventPublisher.publishEvent` |

### StudyRoomPlaylistService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java)

재생목록 조회, YouTube URL 추출·외부 검증, 추가 트랜잭션 위임, 삭제·순서 변경·같이보기 설정을 담당한다.

타입: `CLASS StudyRoomPlaylistService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final StudyRoomPlaylistItemRepository playlistRepository`
- `private final StudyRoomPlaylistAddTxService addTxService`
- `private final YoutubeVideoMetadataClient youtubeClient`
- `private final MemberRepository memberRepository`
- `private final JdbcTemplate jdbcTemplate`
- `private final ApplicationEventPublisher eventPublisher`
- `private final StudyRoomPlaylistFinishService finishService`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public PlaylistResponse getPlaylist( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:55](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L55) | 호출 대상: `getRoom`, `validateActive`, `validateMember`, `snapshot`<br>반환: `snapshot(room)` |
| `@Transactional(propagation = Propagation.NOT_SUPPORTED) public ItemResponse add( Long roomId, UUID memberId, AddRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:70](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L70) | 호출 대상: `request.url`, `request.url().isBlank`, `YoutubeVideoIdParser.extract`, `addTxService.preflight`, `youtubeClient.validate`, `videoId.equals`, `video.videoId`, `addTxService.addValidated`<br>분기 조건: `(request == null \|\| request.url() == null \|\| request.url().isBlank())`; `(video == null \|\| !videoId.equals(video.videoId()))`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "YouTube \uc601\uc0c1 URL\uc774 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_GATEWAY, "YouTube \uc601\uc0c1 \uac80\uc99d \uacb0\uacfc\uac00 \uc77c\uce58\ud558\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")`<br>반환: `addTxService.addValidated(roomId, memberId, video)` |
| `@Transactional public void delete( Long roomId, Long itemId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:129](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L129) | 호출 대상: `getRoomForUpdate`, `validateActive`, `validateMember`, `playlistRepository.findByIdAndRoom_Id(itemId, roomId).orElseThrow`, `playlistRepository.findByIdAndRoom_Id`, `room.isOwner`, `item.getAddedBy().getId().equals`, `item.getAddedBy().getId`, `item.getAddedBy`, `room.getPlaybackItem`, `java.util.Objects.equals`, `room.getPlaybackItem().getId`, `item.getId`, `item.getQueueStatus`, `playlistRepository.delete`, `publishPlaylistChanged`<br>분기 조건: `(!isOwner && !isAdder)`; `(isCurrentItem \|\| item.getQueueStatus() != StudyRoomQueueStatus.QUEUED)`<br>예외: `new ResponseStatusException(HttpStatus.FORBIDDEN, "\uc601\uc0c1\uc744 \uc0ad\uc81c\ud560 \uad8c\ud55c\uc774 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.CONFLICT, "\uc7ac\uc0dd \uc911\uc774\uac70\ub098 \uc885\ub8cc\ub41c \uc601\uc0c1\uc740 \uc0ad\uc81c\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4. \ud604\uc7ac \uc601\uc0c1\uc740 \ubc29\uc7a5\uc774 \uac74\ub108\ub6f0\uae30\ub85c \ucc98\ub9ac\ud574\uc57c \ud569\ub2c8\ub2e4.")` |
| `@Transactional public PlaylistResponse reorder( Long roomId, UUID memberId, ReorderRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:195](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L195) | 호출 대상: `getRoomForUpdate`, `validateActive`, `validateMember`, `validateOwner`, `playlistRepository.findByRoom_IdOrderBySortOrderAscIdAsc`, `request.itemIds`, `requestedIds.stream().anyMatch`, `requestedIds.stream`, `byId.put`, `item.getId`, `requestedIds.size`, `current.size`, `new HashSet<>(requestedIds).size`, `byId.keySet().equals`, `byId.keySet`, `jdbcTemplate.execute`, `requestedIds.get`, `byId.get(itemId).changeSortOrder`, `byId.get`, `playlistRepository.flush`, `current.get`, `item.getQueueStatus`, `Objects.equals`, `publishPlaylistChanged`, `requestedIds.stream().map((id)->ItemResponse.from(byId.get(id))).toList`, `requestedIds.stream().map`, `ItemResponse.from`, `room.isWatchEnabled`<br>분기 조건: `(requestedIds == null \|\| requestedIds.stream().anyMatch((id)->id == null))`; `(requestedIds.size() != current.size() \|\| new HashSet<>(requestedIds).size() != requestedIds.size() \|\| !byId.keySet().equals(new HashSet<>(requestedIds)))`; `(item.getQueueStatus() != StudyRoomQueueStatus.PLAYING)`; `(!Objects.equals(item.getId(), requestedId))`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uc7ac\uc0dd\ubaa9\ub85d \ud56d\ubaa9 ID\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\ud604\uc7ac \uc7ac\uc0dd\ubaa9\ub85d\uc758 \uc804\uccb4 \ud56d\ubaa9 ID\ub97c \uc815\ud655\ud788 \uc804\ub2ec\ud574\uc57c \ud569\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.CONFLICT, "\ud604\uc7ac \uc7ac\uc0dd \uc911\uc778 \uc601\uc0c1\uc758 \uc21c\uc11c\ub294 \ubcc0\uacbd\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `new PlaylistResponse(roomId, room.isWatchEnabled(), result)` |
| `@Transactional public WatchSettingsResponse changeWatchSettings( Long roomId, UUID memberId, WatchSettingsRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:299](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L299) | 호출 대상: `getRoomForUpdate`, `validateActive`, `validateMember`, `validateOwner`, `request.enabled`, `room.isWatchEnabled`, `room.playbackRevision`, `room.getAutoPlaybackRevision`, `room.changeWatchEnabled`, `clock.instant`, `eventPublisher.publishEvent`, `publishPlaybackChanged`<br>분기 조건: `(request == null \|\| request.enabled() == null)`; `(previousWatchEnabled != room.isWatchEnabled())`; `(previousAutoRevision != room.getAutoPlaybackRevision())`; `(previousPlaybackRevision != room.playbackRevision())`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uac19\uc774\ubcf4\uae30 \ud65c\uc131\ud654 \uc5ec\ubd80\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`<br>반환: `new WatchSettingsResponse(roomId, room.isWatchEnabled())` |
| `private StudyRoom getRoom(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:369](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L369) | 호출 대상: `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`<br>반환: `roomRepository.findById(roomId).orElseThrow(()->new BusinessException(ErrorCode.ROOM_NOT_FOUND))` |
| `private StudyRoom getRoomForUpdate(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:378](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L378) | 호출 대상: `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`<br>반환: `roomRepository.findByIdForUpdate(roomId).orElseThrow(()->new BusinessException(ErrorCode.ROOM_NOT_FOUND))` |
| `private void validateActive(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:387](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L387) | 호출 대상: `room.getStatus`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)` |
| `private void validateMember( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:395](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L395) | 호출 대상: `roomMemberRepository.existsByRoomIdAndMemberId`<br>분기 조건: `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`<br>예외: `new ResponseStatusException(HttpStatus.FORBIDDEN, "\ud574\ub2f9 \uc2a4\ud130\ub514\ub8f8\uc758 \uac00\uc785 \ud68c\uc6d0\ub9cc \uc774\uc6a9\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")` |
| `private void validateOwner( StudyRoom room, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:410](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L410) | 호출 대상: `room.isOwner`<br>분기 조건: `(!room.isOwner(memberId))`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)` |
| `private PlaylistResponse snapshot(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:421](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L421) | 호출 대상: `playlistRepository.findByRoom_IdOrderBySortOrderAscIdAsc(room.getId()).stream().map(ItemResponse::from).toList`, `playlistRepository.findByRoom_IdOrderBySortOrderAscIdAsc(room.getId()).stream().map`, `playlistRepository.findByRoom_IdOrderBySortOrderAscIdAsc(room.getId()).stream`, `playlistRepository.findByRoom_IdOrderBySortOrderAscIdAsc`, `room.getId`, `room.isWatchEnabled`<br>반환: `new PlaylistResponse(room.getId(), room.isWatchEnabled(), items)` |
| `private void publishPlaybackChanged(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:438](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L438) | 호출 대상: `eventPublisher.publishEvent`, `room.getId`, `room.playbackRevision` |
| `private void publishPlaylistChanged(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:447](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java#L447) | 호출 대상: `eventPublisher.publishEvent` |

### StudyRoomQueuePlaybackService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackService.java)

유휴 상태의 방에서 FIFO 다음 항목을 선택하고 PLAYING 상태와 방의 재생 스냅샷을 일치시킨다.

타입: `CLASS StudyRoomQueuePlaybackService @Service @RequiredArgsConstructor public` / `RECORD QueueStartResult public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomPlaylistItemRepository playlistRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`
- `private final Long itemId`
- `private final String videoId`
- `private final long revision`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public Optional<QueueStartResult> startNextIfIdle( Long roomId, long expectedRevision )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackService.java:49](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackService.java#L49) | 호출 대상: `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`, `room.getStatus`, `room.isWatchEnabled`, `room.isAutoPlaybackEnabled`, `Optional.empty`, `room.playbackRevision`, `Instant.now`, `room.getPlaybackItem`, `room.playbackSnapshot(now).status`, `room.playbackSnapshot`, `playlistRepository.findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc`, `candidate.isEmpty`, `candidate.get`, `item.getDurationMs`, `item.markPlaying`, `room.changePlaybackItem`, `room.startPlayback`, `item.getVideoId`, `playlistRepository.flush`, `eventPublisher.publishEvent`, `Optional.of`, `item.getId`<br>분기 조건: `(roomId == null \|\| expectedRevision < 0)`; `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!room.isWatchEnabled() \|\| !room.isAutoPlaybackEnabled())`; `(room.playbackRevision() != expectedRevision)`; `(room.getPlaybackItem() != null)`; `(room.playbackSnapshot(now).status() != StudyRoomPlaybackStatus.STOPPED)`; `(candidate.isEmpty())`; `(item.getDurationMs() == null \|\| item.getDurationMs() <= 0)`<br>예외: `new IllegalArgumentException("roomId \ubc0f expectedRevision\uc774 \uc62c\ubc14\ub974\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")`; `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`<br>반환: `Optional.empty()`; `Optional.of(new QueueStartResult(item.getId(), item.getVideoId(), room.playbackRevision()))` |

### StudyRoomRecoveryGate.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java)

시작 복구 완료 여부를 공유해 요청과 스케줄러의 진입을 제어한다.

타입: `CLASS StudyRoomRecoveryGate @Component public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final AtomicBoolean ready`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomRecoveryGate( @Value("${notgae.playlist.recovery.enabled:false}") boolean recoveryEnabled )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java:13](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java#L13) | 값 변경: `this.ready = new AtomicBoolean(!recoveryEnabled)` |
| `public boolean isReady()`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java:22](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java#L22) | 호출 대상: `ready.get`<br>반환: `ready.get()` |
| `public void markCompleted()`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java:26](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java#L26) | 호출 대상: `ready.set` |

### StudyRoomService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java)

방 조회·생성·가입·탈퇴·수정·폐쇄·공개범위·비밀번호 변경을 처리한다. 회원/방 잠금, 단일 소속, 정원, 진행 중 세션, 밴과 비밀번호를 검사하고 캐시 및 실시간 이벤트를 갱신한다.

타입: `CLASS StudyRoomService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final MemberRepository memberRepository`
- `private final StudySessionRepository sessionRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final PasswordEncoder passwordEncoder`
- `private final RoomJoinAttemptLimiter joinAttemptLimiter`
- `private final StudyRoomBanRepository banRepository`
- `private final StudyRoomPlaylistItemRepository playlistRepository`
- `private final StudyRoomPlaylistHistoryRepository historyRepository`
- `private final Clock clock`
- `private static final List<StudySessionStatus> ACTIVE_STATUSES = List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED)`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public MyStudyRoomResponse getMyRoom(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:79](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L79) | 호출 대상: `roomMemberRepository.findByMemberId(memberId).map((membership)->membership.getRoom().getId()).orElse`, `roomMemberRepository.findByMemberId(memberId).map`, `roomMemberRepository.findByMemberId`, `membership.getRoom().getId`, `membership.getRoom`<br>반환: `new MyStudyRoomResponse(roomId)` |
| `@Transactional public StudyRoomResponse create( UUID memberId, StudyRoomCreateRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:94](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L94) | 호출 대상: `request.visibility`, `encodeRoomPassword`, `request.password`, `getMemberForUpdate`, `roomMemberRepository.findByMemberId(memberId).isPresent`, `roomMemberRepository.findByMemberId`, `request.capacity`, `StudyRoom.builder().owner(member).name(request.name()).description(request.description()).capacity(capacity).visibility(visibility).passwordHash(passwordHash).build`, `StudyRoom.builder().owner(member).name(request.name()).description(request.description()).capacity(capacity).visibility(visibility).passwordHash`, `StudyRoom.builder().owner(member).name(request.name()).description(request.description()).capacity(capacity).visibility`, `StudyRoom.builder().owner(member).name(request.name()).description(request.description()).capacity`, `StudyRoom.builder().owner(member).name(request.name()).description`, `StudyRoom.builder().owner(member).name`, `StudyRoom.builder().owner`, `StudyRoom.builder`, `request.name`, `request.description`, `roomRepository.save`, `StudyRoomMember.builder().room(room).member(member).build`, `StudyRoomMember.builder().room(room).member`, `StudyRoomMember.builder().room`, `StudyRoomMember.builder`, `roomMemberRepository.save`, `StudyRoomResponse.from`<br>분기 조건: `(roomMemberRepository.findByMemberId(memberId).isPresent())`<br>예외: `new BusinessException(ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM)`<br>반환: `StudyRoomResponse.from(room, 1)` |
| `public Page<StudyRoomResponse> findAll(Pageable pageable)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:151](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L151) | 호출 대상: `roomRepository.findByStatus`, `rooms.isEmpty`, `rooms.map`, `StudyRoomResponse.from`, `rooms.getContent().stream().map(StudyRoom::getId).toList`, `rooms.getContent().stream().map`, `rooms.getContent().stream`, `rooms.getContent`, `roomMemberRepository.countMembersByRoomIds(roomIds).stream().collect`, `roomMemberRepository.countMembersByRoomIds(roomIds).stream`, `roomMemberRepository.countMembersByRoomIds`, `Collectors.toMap`, `memberCounts.getOrDefault`, `room.getId`<br>분기 조건: `(rooms.isEmpty())`<br>반환: `rooms.map((room)->StudyRoomResponse.from(room, 0))`; `rooms.map((room)->StudyRoomResponse.from(room, memberCounts.getOrDefault(room.getId(), 0L)))` |
| `@Cacheable( cacheNames = "studyRoomDetail", key = "#roomId" ) public StudyRoomResponse findById(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:189](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L189) | 호출 대상: `getRoom`, `roomMemberRepository.countByRoomId`, `StudyRoomResponse.from`<br>반환: `StudyRoomResponse.from(room, count)` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public StudyRoomResponse join( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:206](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L206) | 호출 대상: `join`<br>반환: `join(roomId, memberId, null)` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public StudyRoomResponse join( Long roomId, UUID memberId, String password )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:218](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L218) | 호출 대상: `getMemberForUpdate`, `getRoomForUpdate`, `validateActive`, `banRepository.existsByRoom_IdAndMember_Id`, `roomMemberRepository.findByMemberId`, `membership.isPresent`, `membership.get().getRoom().getId`, `membership.get().getRoom`, `membership.get`, `currentRoomId.equals`, `room.isPrivate`, `joinAttemptLimiter.acquire`, `verifyJoinPassword`, `roomMemberRepository.countByRoomId`, `room.getCapacity`, `StudyRoomMember.builder().room(room).member(member).build`, `StudyRoomMember.builder().room(room).member`, `StudyRoomMember.builder().room`, `StudyRoomMember.builder`, `roomMemberRepository.save`, `eventPublisher.publishEvent`, `StudyRoomResponse.from`<br>분기 조건: `(banRepository.existsByRoom_IdAndMember_Id(roomId, memberId))`; `(membership.isPresent())`; `(currentRoomId.equals(roomId))`; `(room.isPrivate())`; `(memberCount >= room.getCapacity())`<br>예외: `new ResponseStatusException(HttpStatus.FORBIDDEN, "\uc774 \uc2a4\ud130\ub514\ub8f8\uc5d0 \uc785\uc7a5\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new BusinessException(ErrorCode.ROOM_ALREADY_JOINED)`; `new BusinessException(ErrorCode.ROOM_ALREADY_IN_ANOTHER_ROOM)`; `new BusinessException(ErrorCode.ROOM_FULL)`<br>반환: `StudyRoomResponse.from(room, memberCount + 1)` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public void leave(Long roomId, UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:299](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L299) | 호출 대상: `getMemberForUpdate`, `getRoomForUpdate`, `room.getOwner().getId().equals`, `room.getOwner().getId`, `room.getOwner`, `roomMemberRepository.findByRoomIdAndMemberId(roomId, memberId).orElseThrow`, `roomMemberRepository.findByRoomIdAndMemberId`, `sessionRepository.existsByMemberIdAndStatusIn`, `roomMemberRepository.delete`, `eventPublisher.publishEvent`<br>분기 조건: `(room.getOwner().getId().equals(memberId))`; `(hasActiveSession)`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_CANNOT_LEAVE)`; `new BusinessException(ErrorCode.ACTIVE_SESSION_EXISTS)` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public StudyRoomResponse update( Long roomId, UUID memberId, StudyRoomUpdateRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:357](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L357) | 호출 대상: `getRoomForUpdate`, `validateOwner`, `validateActive`, `room.update`, `request.name`, `request.description`, `roomMemberRepository.countByRoomId`, `StudyRoomResponse.from`<br>반환: `StudyRoomResponse.from(room, count)` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public void close(Long roomId, UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:386](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L386) | 호출 대상: `getMemberForUpdate`, `getRoomForUpdate`, `validateOwner`, `validateActive`, `roomMemberRepository.countByRoomId`, `sessionRepository.existsByMemberIdAndStatusIn`, `roomMemberRepository.findByRoomIdAndMemberId(roomId, memberId).orElseThrow`, `roomMemberRepository.findByRoomIdAndMemberId`, `room.playbackRevision`, `playlistRepository.findByRoom_IdOrderBySortOrderAscIdAsc`, `room.close`, `activeItems.isEmpty`, `clock.instant`, `historyRepository.saveAll`, `activeItems.stream().map((item)->StudyRoomPlaylistHistory.cancelledOnRoomClose(item, closedAt)).toList`, `activeItems.stream().map`, `activeItems.stream`, `StudyRoomPlaylistHistory.cancelledOnRoomClose`, `roomRepository.flush`, `playlistRepository.deleteAll`, `eventPublisher.publishEvent`, `roomMemberRepository.delete`<br>분기 조건: `(memberCount > 1)`; `(sessionRepository.existsByMemberIdAndStatusIn(memberId, ACTIVE_STATUSES))`; `(!activeItems.isEmpty())`; `(beforeRevision != room.playbackRevision())`<br>예외: `new BusinessException(ErrorCode.ROOM_HAS_MEMBERS)`; `new BusinessException(ErrorCode.ACTIVE_SESSION_EXISTS)` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public StudyRoomResponse changeVisibility( Long roomId, UUID memberId, StudyRoomVisibilityChangeRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:466](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L466) | 호출 대상: `getRoomForUpdate`, `validateOwner`, `validateActive`, `request.visibility`, `room.getVisibility`, `request.password`, `encodeRoomPassword`, `room.changeVisibility`, `roomMemberRepository.countByRoomId`, `StudyRoomResponse.from`<br>분기 조건: `(target == null)`; `(room.getVisibility() == target)`; `(target == StudyRoomVisibility.PUBLIC)`; `(request.password() != null)`; `(target == StudyRoomVisibility.PRIVATE)`<br>값 변경: `passwordHash = null`; `passwordHash = encodeRoomPassword(StudyRoomVisibility.PRIVATE, request.password())`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\ubcc0\uacbd\ud560 \uacf5\uac1c \ubc94\uc704\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uc774\ubbf8 \ud574\ub2f9 \uacf5\uac1c \ubc94\uc704\ub85c \uc124\uc815\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uacf5\uac1c\ubc29 \uc804\ud658 \uc2dc \ube44\ubc00\ubc88\ud638\ub97c \uc804\ub2ec\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uc9c0\uc6d0\ud558\uc9c0 \uc54a\ub294 \uacf5\uac1c \ubc94\uc704\uc785\ub2c8\ub2e4.")`<br>반환: `StudyRoomResponse.from(room, memberCount)` |
| `@Transactional @CacheEvict( cacheNames = "studyRoomDetail", key = "#roomId" ) public void changePassword( Long roomId, UUID memberId, StudyRoomPasswordChangeRequest request )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:549](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L549) | 호출 대상: `getRoomForUpdate`, `validateOwner`, `validateActive`, `room.isPrivate`, `encodeRoomPassword`, `request.newPassword`, `room.changePassword`<br>분기 조건: `(!room.isPrivate())`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uacf5\uac1c \uc2a4\ud130\ub514\ub8f8\uc5d0\ub294 \ube44\ubc00\ubc88\ud638\ub97c \uc124\uc815\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")` |
| `private Member getMemberForUpdate(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:589](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L589) | 호출 대상: `memberRepository.findByIdForUpdate(memberId).orElseThrow`, `memberRepository.findByIdForUpdate`<br>반환: `memberRepository.findByIdForUpdate(memberId).orElseThrow(()->new BusinessException(ErrorCode.MEMBER_NOT_FOUND))` |
| `private StudyRoom getRoom(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:596](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L596) | 호출 대상: `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`<br>반환: `roomRepository.findById(roomId).orElseThrow(()->new BusinessException(ErrorCode.ROOM_NOT_FOUND))` |
| `private StudyRoom getRoomForUpdate(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:603](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L603) | 호출 대상: `roomRepository.findByIdForUpdate(roomId).orElseThrow`, `roomRepository.findByIdForUpdate`<br>반환: `roomRepository.findByIdForUpdate(roomId).orElseThrow(()->new BusinessException(ErrorCode.ROOM_NOT_FOUND))` |
| `private void validateActive(StudyRoom room)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:610](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L610) | 호출 대상: `room.getStatus`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)` |
| `private void validateOwner( StudyRoom room, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:616](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L616) | 호출 대상: `room.getOwner().getId().equals`, `room.getOwner().getId`, `room.getOwner`<br>분기 조건: `(!room.getOwner().getId().equals(memberId))`<br>예외: `new BusinessException(ErrorCode.ROOM_OWNER_ONLY)` |
| `private String encodeRoomPassword( StudyRoomVisibility visibility, String rawPassword )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:625](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L625) | 호출 대상: `rawPassword.isBlank`, `rawPassword.codePointCount`, `rawPassword.length`, `rawPassword.getBytes`, `passwordEncoder.encode`<br>분기 조건: `(visibility == StudyRoomVisibility.PUBLIC)`; `(rawPassword != null && !rawPassword.isBlank())`; `(rawPassword == null \|\| rawPassword.isBlank())`; `(codePoints < 8)`; `(bytes > 72)`<br>예외: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uacf5\uac1c\ubc29\uc5d0\ub294 \ube44\ubc00\ubc88\ud638\ub97c \uc124\uc815\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\ube44\uacf5\uac1c\ubc29\uc5d0\ub294 \ube44\ubc00\ubc88\ud638\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\ube44\ubc00\ubc88\ud638\ub294 8\uc790 \uc774\uc0c1\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\ube44\ubc00\ubc88\ud638\ub294 UTF-8 \uae30\uc900 72\ubc14\uc774\ud2b8 \uc774\ud558\uc5ec\uc57c \ud569\ub2c8\ub2e4.")`<br>반환: `null`; `passwordEncoder.encode(rawPassword)` |
| `private void verifyJoinPassword( StudyRoom room, String password )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:683](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L683) | 호출 대상: `room.isPublic`, `room.isPrivate`, `password.isBlank`, `invalidRoomPassword`, `password.getBytes`, `room.getPasswordHash`, `passwordEncoder.matches`<br>분기 조건: `(room.isPublic())`; `(!room.isPrivate())`; `(password == null \|\| password.isBlank())`; `(password.getBytes(StandardCharsets.UTF_8).length > 72)`; `(storedHash == null \|\| !passwordEncoder.matches(password, storedHash))`<br>예외: `new IllegalStateException("\uc720\ud6a8\ud558\uc9c0 \uc54a\uc740 \uc2a4\ud130\ub514\ub8f8 \uacf5\uac1c \ubc94\uc704\uc785\ub2c8\ub2e4.")`; `invalidRoomPassword()`<br>반환: `` |
| `private ResponseStatusException invalidRoomPassword()`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java:720](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java#L720) | 반환: `new ResponseStatusException(HttpStatus.FORBIDDEN, "\uc2a4\ud130\ub514\ub8f8 \ube44\ubc00\ubc88\ud638\uac00 \uc62c\ubc14\ub974\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")` |

### StudyRoomStartupRecoveryRunner.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java)

시작 시 대상 방을 커서 배치로 순회하고 각 방 복구를 별도 트랜잭션으로 실행한다. 실패하면 기동을 실패시키고 완료 시 게이트를 개방한다.

타입: `CLASS StudyRoomStartupRecoveryRunner @Slf4j @Component @Order(Ordered.HIGHEST_PRECEDENCE) @ConditionalOnProperty(prefix = "notgae.playlist.recovery", name = "enabled", havingValue = "true") public implements ApplicationRunner`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomStartupRecoveryScanRepository scanRepository`
- `private final StudyRoomStartupRecoveryTxService recoveryTxService`
- `private final StudyRoomRecoveryGate recoveryGate`
- `private final int batchSize`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudyRoomStartupRecoveryRunner( StudyRoomStartupRecoveryScanRepository scanRepository, StudyRoomStartupRecoveryTxService recoveryTxService, StudyRoomRecoveryGate recoveryGate, @Value("${notgae.playlist.recovery.batch-size:100}") int batchSize )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java:36](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java#L36) | 분기 조건: `(batchSize < 1 \|\| batchSize > 1000)`<br>값 변경: `this.scanRepository = scanRepository`; `this.recoveryTxService = recoveryTxService`; `this.recoveryGate = recoveryGate`; `this.batchSize = batchSize`<br>예외: `new IllegalArgumentException("recovery.batch-size\ub294 1~1000\uc774\uc5b4\uc57c \ud569\ub2c8\ub2e4.")` |
| `@Override public void run(ApplicationArguments args)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java:56](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java#L56) | 호출 대상: `log.info`, `scanRepository.scanAfter`, `roomIds.isEmpty`, `recoveryTxService.recoverOne`, `log.error`, `roomIds.size`, `recoveryGate.markCompleted`<br>분기 조건: `(roomIds.isEmpty())`; `(recovered)`; `(roomIds.size() < batchSize)`<br>값 변경: `lastRoomId = roomId`<br>예외: `new IllegalStateException("\uc2a4\ud130\ub514\ub8f8 \uc7ac\uc0dd \uc0c1\ud0dc \ubcf5\uad6c\uc5d0 \uc2e4\ud328\ud588\uc2b5\ub2c8\ub2e4. roomId=" + roomId, ex)` |

### StudyRoomStartupRecoveryTxService.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxService.java)

서버 재시작 뒤 방별 재생 상태와 대기열의 일관성을 복원한다. 중복 실행 가능한 복구 단위다.

타입: `CLASS StudyRoomStartupRecoveryTxService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomRepository roomRepository`
- `private final ApplicationEventPublisher eventPublisher`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public boolean recoverOne(Long roomId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxService.java:37](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxService.java#L37) | 호출 대상: `Objects.requireNonNull`, `roomRepository.findByIdForUpdate(roomId).orElse`, `roomRepository.findByIdForUpdate`, `room.getStatus`, `room.playbackRevision`, `room.getAutoPlaybackRevision`, `room.recoverAfterServerRestart`, `Instant.now`, `eventPublisher.publishEvent`<br>분기 조건: `(room == null \|\| room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!changed)`; `(room.getAutoPlaybackRevision() != previousAutoRevision)`; `(room.playbackRevision() != previousPlaybackRevision)`<br>반환: `false`; `true` |

### StudyRoomVideoRequestLimiter.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java)

DB 대기열 개수와 마지막 성공 신청 시각을 읽어 정책을 적용한다. 성공 시각은 영상 INSERT와 같은 트랜잭션에서 upsert한다.

타입: `CLASS StudyRoomVideoRequestLimiter @Component @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudyRoomPlaylistItemRepository playlistRepository`
- `private final JdbcTemplate jdbcTemplate`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public void validateDuration( StudyRoomVisibility visibility, ValidatedYoutubeVideo video )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java:34](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java#L34) | 호출 대상: `Objects.requireNonNull`, `StudyRoomVideoRequestPolicy.from(visibility).validateDuration`, `StudyRoomVideoRequestPolicy.from`, `video.durationMs` |
| `@Transactional(propagation = Propagation.MANDATORY) public void validateLocked( StudyRoom room, UUID memberId, ValidatedYoutubeVideo video, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java:53](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java#L53) | 호출 대상: `Objects.requireNonNull`, `StudyRoomVideoRequestPolicy.from`, `room.getVisibility`, `room.getId`, `playlistRepository.countByRoom_Id`, `playlistRepository.countByRoom_IdAndAddedBy_Id`, `findLastAcceptedAt`, `policy.validate`, `video.durationMs` |
| `private Instant findLastAcceptedAt( Long roomId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java:100](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java#L100) | 호출 대상: `jdbcTemplate.query`, `rs.getObject("last_accepted_at", OffsetDateTime.class).toInstant`, `rs.getObject`, `results.isEmpty`, `results.get`<br>반환: `results.isEmpty() ? null : results.get(0)` |
| `@Transactional(propagation = Propagation.MANDATORY) public void recordAcceptedLocked( Long roomId, UUID memberId, Instant acceptedAt )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java:132](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java#L132) | 호출 대상: `Objects.requireNonNull`, `OffsetDateTime.ofInstant`, `jdbcTemplate.update` |
| `public void validatePreflight( StudyRoom room, UUID memberId, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java:174](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java#L174) | 호출 대상: `Objects.requireNonNull`, `StudyRoomVideoRequestPolicy.from`, `room.getVisibility`, `room.getId`, `playlistRepository.countByRoom_Id`, `playlistRepository.countByRoom_IdAndAddedBy_Id`, `findLastAcceptedAt`, `policy.validateCapacity`, `policy.validateInterval` |

### StudyRoomVideoRequestPolicy.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java)

공개방 회원 3개/방 20개/30초 간격, 비공개방 회원 5개/방 30개/10초 간격을 검증한다. 영상 길이는 양수만 검사하며 최대 길이 제한은 없다.

타입: `RECORD StudyRoomVideoRequestPolicy public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final int maxMemberItems`
- `private final int maxRoomItems`
- `private final Duration requestInterval`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static StudyRoomVideoRequestPolicy from( StudyRoomVisibility visibility )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java:18](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java#L18) | 호출 대상: `Objects.requireNonNull`, `Duration.ofSeconds`<br>반환: `switch (visibility) { case PUBLIC -> yield new StudyRoomVideoRequestPolicy(3, 20, Duration.ofSeconds(30)); case PRIVATE -> yield new StudyRoomVideoRequestPolicy(5, 30, Duration.ofSeconds(10)); }` |
| `public void validateDuration(long durationMs)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java:46](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java#L46) | 분기 조건: `(durationMs <= 0)`<br>예외: `new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "\uc601\uc0c1 \uae38\uc774\uac00 \uc62c\ubc14\ub974\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")` |
| `public void validateCapacity( long roomItemCount, long memberItemCount )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java:61](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java#L61) | 분기 조건: `(roomItemCount < 0 \|\| memberItemCount < 0)`; `(roomItemCount >= maxRoomItems)`; `(memberItemCount >= maxMemberItems)`<br>예외: `new IllegalArgumentException("\ub300\uae30\uc5f4 \uac1c\uc218\ub294 \uc74c\uc218\uc77c \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.CONFLICT, "\uc2a4\ud130\ub514\ub8f8\uc758 \uc601\uc0c1 \ub300\uae30\uc5f4\uc774 \uac00\ub4dd \ucc3c\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.CONFLICT, "\ud68c\uc6d0\ubcc4 \ucd5c\ub300 \uc601\uc0c1 \uc2e0\uccad \uac1c\uc218\ub97c \ucd08\uacfc\ud588\uc2b5\ub2c8\ub2e4.")` |
| `public void validateInterval( Instant lastAcceptedAt, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java:91](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java#L91) | 호출 대상: `Objects.requireNonNull`, `lastAcceptedAt.plus`, `now.isBefore`<br>분기 조건: `(lastAcceptedAt == null)`; `(now.isBefore(nextAllowedAt))`<br>예외: `new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "\uc601\uc0c1 \uc2e0\uccad \uac04\uaca9\uc774 \uc9c0\ub098\uc9c0 \uc54a\uc558\uc2b5\ub2c8\ub2e4.")`<br>반환: `` |
| `public void validate( long durationMs, long roomItemCount, long memberItemCount, Instant lastAcceptedAt, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java:121](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java#L121) | 호출 대상: `validateDuration`, `validateCapacity`, `validateInterval` |

### YoutubeVideoIdParser.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java)

허용된 YouTube HTTPS URL 형식과 호스트를 검사하고 11자리 영상 ID를 추출한다.

타입: `CLASS YoutubeVideoIdParser public final`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final Pattern VIDEO_ID = Pattern.compile("^[A-Za-z0-9_-]{11}$")`
- `private static final Set<String> YOUTUBE_HOSTS = Set.of("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com")`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private YoutubeVideoIdParser()`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java:26](../../backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java#L26) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `public static String extract(String input)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java:28](../../backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java#L28) | 호출 대상: `input.isBlank`, `input.length`, `invalidUrl`, `URI.create`, `input.trim`, `"https".equalsIgnoreCase`, `uri.getScheme`, `uri.getHost`, `uri.getUserInfo`, `uri.getPort`, `uri.getHost().toLowerCase`, `uri.getPath`, `"youtu.be".equals`, `singlePathSegment`, `YOUTUBE_HOSTS.contains`, `"/watch".equals`, `findVideoQueryParam`, `uri.getRawQuery`, `path.split`, `Set.of("shorts", "live", "embed").contains`, `Set.of`, `"www.youtube-nocookie.com".equals`, `"embed".equals`, `VIDEO_ID.matcher(videoId).matches`, `VIDEO_ID.matcher`<br>분기 조건: `(input == null \|\| input.isBlank() \|\| input.length() > 2048)`; `(!"https".equalsIgnoreCase(uri.getScheme()) \|\| uri.getHost() == null \|\| uri.getUserInfo() != null \|\| uri.getPort() != -1)`; `("youtu.be".equals(host))`; `(YOUTUBE_HOSTS.contains(host))`; `("/watch".equals(path))`; `(segments.length != 3 \|\| !Set.of("shorts", "live", "embed").contains(segments[1]))`; `("www.youtube-nocookie.com".equals(host))`; `(segments.length != 3 \|\| !"embed".equals(segments[1]))`; `(videoId == null \|\| !VIDEO_ID.matcher(videoId).matches())`<br>값 변경: `videoId = singlePathSegment(path)`; `videoId = findVideoQueryParam(uri.getRawQuery())`; `videoId = segments[2]`<br>예외: `invalidUrl()`<br>반환: `videoId` |
| `private static String singlePathSegment(String path)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java:106](../../backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java#L106) | 호출 대상: `path.matches`, `invalidUrl`, `path.substring`<br>분기 조건: `(path == null \|\| !path.matches("^/[A-Za-z0-9_-]{11}$"))`<br>예외: `invalidUrl()`<br>반환: `path.substring(1)` |
| `private static String findVideoQueryParam(String query)`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java:114](../../backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java#L114) | 호출 대상: `invalidUrl`, `Arrays.stream(query.split("&")).filter((part)->part.startsWith("v=")).map((part)->URLDecoder.decode(part.substring(2), StandardCharsets.UTF_8)).toList`, `Arrays.stream(query.split("&")).filter((part)->part.startsWith("v=")).map`, `Arrays.stream(query.split("&")).filter`, `Arrays.stream`, `query.split`, `part.startsWith`, `URLDecoder.decode`, `part.substring`, `matches.size`, `matches.get`<br>분기 조건: `(query == null)`; `(matches.size() != 1)`<br>예외: `invalidUrl()`<br>반환: `matches.get(0)` |
| `private static ResponseStatusException invalidUrl()`<br>[backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java:135](../../backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java#L135) | 반환: `new ResponseStatusException(HttpStatus.BAD_REQUEST, "\uc62c\ubc14\ub978 YouTube \uc601\uc0c1 URL\uc774 \uc544\ub2d9\ub2c8\ub2e4.")` |

## 패키지 com.notgae.backend.studyroom.youtube

스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구.

### ValidatedYoutubeVideo.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/youtube/ValidatedYoutubeVideo.java](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/ValidatedYoutubeVideo.java)

검증된 영상 ID·제목·채널명·durationMs를 담으며 생성 시 필수 값과 양수 길이를 검사한다.

타입: `RECORD ValidatedYoutubeVideo public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final String videoId`
- `private final String title`
- `private final String channelTitle`
- `private final long durationMs`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public ValidatedYoutubeVideo`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/ValidatedYoutubeVideo.java:9](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/ValidatedYoutubeVideo.java#L9) | 호출 대상: `videoId.isBlank`, `title.isBlank`<br>분기 조건: `(videoId == null \|\| videoId.isBlank())`; `(title == null \|\| title.isBlank())`; `(durationMs <= 0)`<br>예외: `new IllegalArgumentException("YouTube \uc601\uc0c1 ID\uac00 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc601\uc0c1 \uc81c\ubaa9\uc774 \ud544\uc694\ud569\ub2c8\ub2e4.")`; `new IllegalArgumentException("\uc601\uc0c1 \uae38\uc774\ub294 \uc591\uc218\uc5ec\uc57c \ud569\ub2c8\ub2e4.")` |

### YoutubeDataApiConfig.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java)

Google APIs RestClient(연결 3초·읽기 5초 제한)와 API 키를 받는 메타데이터 클라이언트를 등록한다.

타입: `CLASS YoutubeDataApiConfig @Configuration(proxyBeanMethods = false) public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Bean("youtubeDataRestClient") public RestClient youtubeDataRestClient( RestClient.Builder builder )`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java:15](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java#L15) | 호출 대상: `factory.setConnectTimeout`, `Duration.ofSeconds`, `factory.setReadTimeout`, `builder.baseUrl("https://www.googleapis.com").requestFactory(factory).build`, `builder.baseUrl("https://www.googleapis.com").requestFactory`, `builder.baseUrl`<br>반환: `builder.baseUrl("https://www.googleapis.com").requestFactory(factory).build()` |
| `@Bean public YoutubeVideoMetadataClient youtubeVideoMetadataClient( @Qualifier("youtubeDataRestClient") RestClient restClient, @Value("${youtube.data-api-key:}") String apiKey )`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java:31](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java#L31) | 반환: `new YoutubeVideoMetadataClient(restClient, apiKey)` |

### YoutubeVideoMetadataClient.java

소스: [backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java)

YouTube videos.list에서 영상 존재·공개/일부공개·외부 재생·라이브 여부와 양수 재생시간을 검증하고 제목·채널명·길이를 반환한다.

타입: `CLASS YoutubeVideoMetadataClient public` / `RECORD VideoListResponse @JsonIgnoreProperties(ignoreUnknown = true) private` / `RECORD VideoResource @JsonIgnoreProperties(ignoreUnknown = true) private` / `RECORD VideoSnippet @JsonIgnoreProperties(ignoreUnknown = true) private` / `RECORD VideoStatus @JsonIgnoreProperties(ignoreUnknown = true) private` / `RECORD VideoContentDetails @JsonIgnoreProperties(ignoreUnknown = true) private`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final Pattern VIDEO_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{11}$")`
- `private final RestClient restClient`
- `private final String apiKey`
- `private final List<VideoResource> items`
- `private final String id`
- `private final VideoSnippet snippet`
- `private final VideoStatus status`
- `private final VideoContentDetails contentDetails`
- `private final String title`
- `private final String channelTitle`
- `private final String liveBroadcastContent`
- `private final String privacyStatus`
- `private final Boolean embeddable`
- `private final String duration`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public YoutubeVideoMetadataClient( RestClient restClient, String apiKey )`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java:23](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java#L23) | 값 변경: `this.restClient = restClient`; `this.apiKey = apiKey` |
| `public ValidatedYoutubeVideo validate(String videoId)`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java:70](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java#L70) | 호출 대상: `VIDEO_ID_PATTERN.matcher(videoId).matches`, `VIDEO_ID_PATTERN.matcher`, `reject`, `apiKey.isBlank`, `restClient.get().uri((builder)->builder.path("/youtube/v3/videos").queryParam("part", "snippet,contentDetails,status").queryParam("id", videoId).queryParam("key", apiKey).build()).retrieve().body`, `restClient.get().uri((builder)->builder.path("/youtube/v3/videos").queryParam("part", "snippet,contentDetails,status").queryParam("id", videoId).queryParam("key", apiKey).build()).retrieve`, `restClient.get().uri`, `restClient.get`, `builder.path("/youtube/v3/videos").queryParam("part", "snippet,contentDetails,status").queryParam("id", videoId).queryParam("key", apiKey).build`, `builder.path("/youtube/v3/videos").queryParam("part", "snippet,contentDetails,status").queryParam("id", videoId).queryParam`, `builder.path("/youtube/v3/videos").queryParam("part", "snippet,contentDetails,status").queryParam`, `builder.path("/youtube/v3/videos").queryParam`, `builder.path`, `response.items`, `invalidUpstreamResponse`, `response.items().isEmpty`, `response.items().get`, `videoId.equals`, `video.id`, `video.snippet`, `video.status`, `video.contentDetails`, `video.status().privacyStatus`, `"public".equals`, `"unlisted".equals`, `Boolean.TRUE.equals`, `video.status().embeddable`, `"none".equals`, `video.snippet().liveBroadcastContent`, `video.contentDetails().duration`, `Duration.parse(rawDuration).toMillis`, `Duration.parse`, `normalize`, `video.snippet().title`, `video.snippet().channelTitle`<br>분기 조건: `(videoId == null \|\| !VIDEO_ID_PATTERN.matcher(videoId).matches())`; `(apiKey == null \|\| apiKey.isBlank())`; `(response == null \|\| response.items() == null)`; `(response.items().isEmpty())`; `(video == null \|\| !videoId.equals(video.id()) \|\| video.snippet() == null \|\| video.status() == null \|\| video.contentDetails() == null)`; `(!"public".equals(privacy) && !"unlisted".equals(privacy))`; `(!Boolean.TRUE.equals(video.status().embeddable()))`; `(!"none".equals(video.snippet().liveBroadcastContent()))`; `(rawDuration == null)`; `(durationMs <= 0)`; `(title == null)`<br>값 변경: `response = restClient.get().uri((builder)->builder.path("/youtube/v3/videos").queryParam("part", "snippet,contentDetails,status").queryParam("id", videoId).queryParam("key", apiKey).build()).retrieve().body(VideoListResponse.class)`; `durationMs = Duration.parse(rawDuration).toMillis()`<br>예외: `reject("\uc720\ud6a8\ud558\uc9c0 \uc54a\uc740 YouTube \uc601\uc0c1 ID\uc785\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "YouTube API \ud0a4\uac00 \uc124\uc815\ub418\uc9c0 \uc54a\uc558\uc2b5\ub2c8\ub2e4.")`; `new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "YouTube \uc601\uc0c1 \uc815\ubcf4\ub97c \uc870\ud68c\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.", ex)`; `invalidUpstreamResponse()`; `reject("\uc874\uc7ac\ud558\uc9c0 \uc54a\uac70\ub098 \uc811\uadfc\ud560 \uc218 \uc5c6\ub294 YouTube \uc601\uc0c1\uc785\ub2c8\ub2e4.")`; `reject("\ube44\uacf5\uac1c \ub610\ub294 \uc811\uadfc\ud560 \uc218 \uc5c6\ub294 \uc601\uc0c1\uc785\ub2c8\ub2e4.")`; `reject("\uc678\ubd80 \uc0ac\uc774\ud2b8\uc5d0\uc11c \uc7ac\uc0dd\ud560 \uc218 \uc5c6\ub294 \uc601\uc0c1\uc785\ub2c8\ub2e4.")`; `reject("\ub77c\uc774\ube0c \ubc29\uc1a1 \ubc0f \uc608\uc815\ub41c \ubc29\uc1a1\uc740 \uc2e0\uccad\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`; `reject("\uc601\uc0c1 \uae38\uc774\ub97c \ud655\uc778\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`<br>반환: `new ValidatedYoutubeVideo(videoId, title, channelTitle, durationMs)` |
| `private String normalize(String value, int maxLength)`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java:212](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java#L212) | 호출 대상: `value.isBlank`, `value.strip`, `normalized.codePointCount`, `normalized.length`, `normalized.offsetByCodePoints`, `normalized.substring`<br>분기 조건: `(value == null \|\| value.isBlank())`; `(codePoints <= maxLength)`<br>반환: `null`; `normalized`; `normalized.substring(0, endIndex)` |
| `private ResponseStatusException reject(String message)`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java:237](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java#L237) | 반환: `new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message)` |
| `private ResponseStatusException invalidUpstreamResponse()`<br>[backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java:244](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java#L244) | 반환: `new ResponseStatusException(HttpStatus.BAD_GATEWAY, "YouTube API \uc751\ub2f5\uc774 \uc62c\ubc14\ub974\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4.")` |
