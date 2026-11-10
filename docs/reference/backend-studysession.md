# backend-studysession 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.studysession.controller

공부 세션 상태 전환·구간 저장·KST 통계.

### StudySessionController.java

소스: [backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudySessionController @Tag(name = "StudySession", description = "\uacf5\ubd80 \uc138\uc158 \uad00\ub9ac API") @RestController @RequestMapping("/api/study-sessions") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudySessionService studySessionService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation(summary = "공부 시작") @PostMapping public ResponseEntity<StudySessionResponse> start( @AuthenticationPrincipal CustomOAuth2User principal, @Valid @RequestBody StudySessionStartRequest request )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java:35](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java#L35) | 호출 대상: `principal.getMemberId`, `studySessionService.start`, `request.roomId`, `ResponseEntity.created(URI.create("/api/study-sessions/" + response.id())).body`, `ResponseEntity.created`, `URI.create`, `response.id`<br>반환: `ResponseEntity.created(URI.create("/api/study-sessions/" + response.id())).body(response)` |
| `@Operation(summary = "공부 일시정지") @PostMapping("/{sessionId}/pause") public ResponseEntity<StudySessionResponse> pause( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long sessionId )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java:47](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java#L47) | 호출 대상: `ResponseEntity.ok`, `studySessionService.pause`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(studySessionService.pause(sessionId, principal.getMemberId()))` |
| `@Operation(summary = "공부 재개") @PostMapping("/{sessionId}/resume") public ResponseEntity<StudySessionResponse> resume( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long sessionId )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java:56](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java#L56) | 호출 대상: `ResponseEntity.ok`, `studySessionService.resume`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(studySessionService.resume(sessionId, principal.getMemberId()))` |
| `@Operation(summary = "공부 종료") @PostMapping("/{sessionId}/finish") public ResponseEntity<StudySessionResponse> finish( @AuthenticationPrincipal CustomOAuth2User principal, @PathVariable Long sessionId )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java:65](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java#L65) | 호출 대상: `ResponseEntity.ok`, `studySessionService.finish`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(studySessionService.finish(sessionId, principal.getMemberId()))` |
| `@Operation(summary = "내 완료된 공부 세션 기록 조회") @GetMapping("/me") public ResponseEntity<Page<StudySessionResponse>> getCompleted( @AuthenticationPrincipal CustomOAuth2User principal, @PageableDefault(size = 20, sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java:74](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java#L74) | 호출 대상: `ResponseEntity.ok`, `studySessionService.getCompleted`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(studySessionService.getCompleted(principal.getMemberId(), pageable))` |
| `@Operation(summary = "내 활성 공부 세션 조회") @GetMapping("/me/active") public ResponseEntity<StudySessionResponse> getActive( @AuthenticationPrincipal CustomOAuth2User principal )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java:84](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java#L84) | 호출 대상: `ResponseEntity.ok`, `studySessionService.getActive`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(studySessionService.getActive(principal.getMemberId()))` |

### StudySessionStatisticsController.java

소스: [backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java)

HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.

타입: `CLASS StudySessionStatisticsController @Tag(name = "StudySession Statistics", description = "\uacf5\ubd80 \uc2dc\uac04 \ud1b5\uacc4 \uc870\ud68c API") @RestController @RequestMapping("/api/study-sessions/statistics") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final StudySessionStatisticsService statisticsService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Operation( summary = "오늘 공부 시간 조회", description = "한국 시간 기준 오늘의 공부 시간을 조회합니다." ) @GetMapping("/today") public ResponseEntity<StudySessionStatisticsResponse> getToday( @AuthenticationPrincipal CustomOAuth2User principal )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java:27](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java#L27) | 호출 대상: `ResponseEntity.ok`, `statisticsService.getToday`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(statisticsService.getToday(principal.getMemberId()))` |
| `@Operation( summary = "이번 주 공부 시간 조회", description = "한국 시간 기준 월요일부터 일요일까지의 공부 시간을 조회합니다." ) @GetMapping("/week") public ResponseEntity<StudySessionStatisticsResponse> getThisWeek( @AuthenticationPrincipal CustomOAuth2User principal )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java:40](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java#L40) | 호출 대상: `ResponseEntity.ok`, `statisticsService.getThisWeek`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(statisticsService.getThisWeek(principal.getMemberId()))` |
| `@Operation( summary = "이번 달 공부 시간 조회", description = "한국 시간 기준 매월 1일부터 마지막 날까지의 공부 시간을 조회합니다." ) @GetMapping("/month") public ResponseEntity<StudySessionStatisticsResponse> getThisMonth( @AuthenticationPrincipal CustomOAuth2User principal )`<br>[backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java:53](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java#L53) | 호출 대상: `ResponseEntity.ok`, `statisticsService.getThisMonth`, `principal.getMemberId`<br>반환: `ResponseEntity.ok(statisticsService.getThisMonth(principal.getMemberId()))` |

## 패키지 com.notgae.backend.studysession.domain

공부 세션 상태 전환·구간 저장·KST 통계.

### StudySession.java

소스: [backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java)

STUDYING/PAUSED/COMPLETED 전환, 누적 공부시간, 재개·종료 시각과 버전을 관리한다.

타입: `CLASS StudySession @Entity @Table(name = "study_sessions", indexes = {@Index(name = "idx_sessions_member_started", columnList = "member_id, started_at"), @Index(name = "idx_sessions_room_started", columnList = "room_id, started_at")}) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id", nullable = false) private Member member`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false) private StudyRoom room`
- `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private StudySessionStatus status`
- `@Column(name = "started_at", nullable = false) private Instant startedAt`
- `@Column(name = "last_resumed_at") private Instant lastResumedAt`
- `@Column(name = "ended_at") private Instant endedAt`
- `@Column(name = "accumulated_seconds", nullable = false) private Long accumulatedSeconds = 0L`
- `@Version private Long version`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Builder private StudySession( Member member, StudyRoom room, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:63](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L63) | 값 변경: `this.member = member`; `this.room = room`; `this.status = StudySessionStatus.STUDYING`; `this.startedAt = now`; `this.lastResumedAt = now` |
| `public void pause(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:76](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L76) | 호출 대상: `validateStatus`, `accumulate`<br>값 변경: `this.status = StudySessionStatus.PAUSED`; `this.lastResumedAt = null` |
| `public void resume(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:85](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L85) | 호출 대상: `validateStatus`<br>값 변경: `this.status = StudySessionStatus.STUDYING`; `this.lastResumedAt = now` |
| `public void finish(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:92](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L92) | 호출 대상: `accumulate`<br>분기 조건: `(this.status == StudySessionStatus.COMPLETED)`; `(this.status == StudySessionStatus.STUDYING)`<br>값 변경: `this.status = StudySessionStatus.COMPLETED`; `this.lastResumedAt = null`; `this.endedAt = now`<br>예외: `new IllegalStateException("\uc774\ubbf8 \uc885\ub8cc\ub41c \uacf5\ubd80 \uc138\uc158\uc785\ub2c8\ub2e4.")` |
| `public long getCurrentStudySeconds(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:108](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L108) | 호출 대상: `calculateElapsedSeconds`<br>분기 조건: `(this.status != StudySessionStatus.STUDYING)`<br>반환: `accumulatedSeconds`; `accumulatedSeconds + calculateElapsedSeconds(lastResumedAt, now)` |
| `private void accumulate(Instant now)`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:117](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L117) | 호출 대상: `calculateElapsedSeconds`<br>값 변경: `this.accumulatedSeconds += calculateElapsedSeconds(lastResumedAt, now)` |
| `private long calculateElapsedSeconds( Instant from, Instant to )`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:122](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L122) | 호출 대상: `to.isBefore`, `Duration.between(from, to).getSeconds`, `Duration.between`<br>분기 조건: `(from == null \|\| to.isBefore(from))`<br>예외: `new IllegalArgumentException("\uc720\ud6a8\ud558\uc9c0 \uc54a\uc740 \uc2dc\uac04 \ubc94\uc704\uc785\ub2c8\ub2e4.")`<br>반환: `Duration.between(from, to).getSeconds()` |
| `private void validateStatus(StudySessionStatus expected)`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java:135](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java#L135) | 분기 조건: `(this.status != expected)`<br>예외: `new IllegalStateException("\ud604\uc7ac \uc0c1\ud0dc\uc5d0\uc11c\ub294 \uc2e4\ud589\ud560 \uc218 \uc5c6\ub294 \ub3d9\uc791\uc785\ub2c8\ub2e4.")` |

### StudySessionSegment.java

소스: [backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java)

실제로 공부한 연속 구간의 시작·끝 시각을 저장해 날짜 경계에 걸친 통계를 계산할 수 있게 한다.

타입: `CLASS StudySessionSegment @Entity @Table(name = "study_session_segments") @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "session_id", nullable = false) private StudySession session`
- `@Column(name = "started_at", nullable = false) private Instant startedAt`
- `@Column(name = "ended_at", nullable = false) private Instant endedAt`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private StudySessionSegment( StudySession session, Instant startedAt, Instant endedAt )`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java:32](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java#L32) | 호출 대상: `Objects.requireNonNull`, `endedAt.isAfter`<br>분기 조건: `(!endedAt.isAfter(startedAt))`<br>값 변경: `this.session = Objects.requireNonNull(session)`; `this.startedAt = Objects.requireNonNull(startedAt)`; `this.endedAt = Objects.requireNonNull(endedAt)`<br>예외: `new IllegalArgumentException("\uacf5\ubd80 \uc885\ub8cc \uc2dc\uac04\uc740 \uc2dc\uc791 \uc2dc\uac04 \uc774\ud6c4\uc5ec\uc57c \ud569\ub2c8\ub2e4.")` |
| `public static StudySessionSegment of( StudySession session, Instant startedAt, Instant endedAt )`<br>[backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java:48](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java#L48) | 반환: `new StudySessionSegment(session, startedAt, endedAt)` |

### StudySessionStatus.java

소스: [backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionStatus.java](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionStatus.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM StudySessionStatus public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ STUDYING /* = new StudySessionStatus() */ /*enum*/`
- `/*public static final*/ PAUSED /* = new StudySessionStatus() */ /*enum*/`
- `/*public static final*/ COMPLETED /* = new StudySessionStatus() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.studysession.dto

공부 세션 상태 전환·구간 저장·KST 통계.

### DailyStudyTimeResponse.java

소스: [backend/src/main/java/com/notgae/backend/studysession/dto/DailyStudyTimeResponse.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/DailyStudyTimeResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD DailyStudyTimeResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final LocalDate date`
- `private final long studySeconds`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudySessionResponse.java

소스: [backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionResponse.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudySessionResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Long id`
- `private final Long roomId`
- `private final UUID memberId`
- `private final StudySessionStatus status`
- `private final Instant startedAt`
- `private final Instant lastResumedAt`
- `private final Instant endedAt`
- `private final long accumulatedSeconds`
- `private final long currentStudySeconds`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static StudySessionResponse from(StudySession session, Instant now)`<br>[backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionResponse.java:20](../../backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionResponse.java#L20) | 호출 대상: `session.getId`, `session.getRoom().getId`, `session.getRoom`, `session.getMember().getId`, `session.getMember`, `session.getStatus`, `session.getStartedAt`, `session.getLastResumedAt`, `session.getEndedAt`, `session.getAccumulatedSeconds`, `session.getCurrentStudySeconds`<br>반환: `new StudySessionResponse(session.getId(), session.getRoom().getId(), session.getMember().getId(), session.getStatus(), session.getStartedAt(), session.getLastResumedAt(), session.getEndedAt(), session.getAccumulatedSeconds(), session.getCurrentStudySeconds(now))` |

### StudySessionStartRequest.java

소스: [backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStartRequest.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStartRequest.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudySessionStartRequest public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@NotNull @Positive private final Long roomId`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### StudySessionStatisticsResponse.java

소스: [backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStatisticsResponse.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStatisticsResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD StudySessionStatisticsResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final LocalDate startDate`
- `private final LocalDate endDate`
- `private final long totalStudySeconds`
- `private final List<DailyStudyTimeResponse> dailyStudyTimes`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.studysession.repository.projection

공부 세션 상태 전환·구간 저장·KST 통계.

### DailyStudyTimeProjection.java

소스: [backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java](../../backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

타입: `INTERFACE DailyStudyTimeProjection public interface`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `String getStudyDate();`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java:4](../../backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java#L4) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `Long getStudySeconds();`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java:5](../../backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java#L5) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

## 패키지 com.notgae.backend.studysession.repository

공부 세션 상태 전환·구간 저장·KST 통계.

### StudySessionRepository.java

소스: [backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudySessionRepository public interface implements JpaRepository<StudySession, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `Optional<StudySession> findByMemberIdAndStatusIn( UUID memberId, Collection<StudySessionStatus> statuses );`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java:20](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java#L20) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `boolean existsByMemberIdAndStatusIn( UUID memberId, Collection<StudySessionStatus> statuses );`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java:25](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java#L25) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@EntityGraph(attributePaths = {"member", "room"}) Page<StudySession> findByMemberIdAndStatus( UUID memberId, StudySessionStatus status, Pageable pageable );`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java:30](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java#L30) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Query(""" SELECT s FROM StudySession s JOIN FETCH s.member WHERE s.room.id = :roomId AND s.status IN :statuses """) List<StudySession> findActiveByRoomId( @Param("roomId") Long roomId, @Param("statuses") Collection<StudySessionStatus> statuses );`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java:37](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java#L37) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### StudySessionSegmentRepository.java

소스: [backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE StudySessionSegmentRepository public interface implements JpaRepository<StudySessionSegment, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Query(value = """ SELECT TO_CHAR(days.day_local, 'YYYY-MM-DD') AS "studyDate", CAST( COALESCE( SUM( FLOOR( EXTRACT(EPOCH FROM ( LEAST( seg.ended_at, (days.day_local + INTERVAL '1 day') AT TIME ZONE 'Asia/Seoul' ) - seg.started_at )) ) - FLOOR( EXTRACT(EPOCH FROM ( GREATEST( seg.started_at, days.day_local AT TIME ZONE 'Asia/Seoul' ) - seg.started_at )) ) ) FILTER ( WHERE seg.session_id IS NOT NULL ), 0 ) AS BIGINT ) AS "studySeconds" FROM generate_series( CAST(:startDate AS timestamp), CAST(:endDate AS timestamp), INTERVAL '1 day' ) AS days(day_local) LEFT JOIN ( SELECT s.session_id, s.started_at, s.ended_at FROM study_session_segments s JOIN study_sessions ss ON ss.id = s.session_id WHERE ss.member_id = :memberId AND s.started_at < ( (CAST(:endDate AS timestamp) + INTERVAL '1 day') AT TIME ZONE 'Asia/Seoul' ) AND s.ended_at > ( CAST(:startDate AS timestamp) AT TIME ZONE 'Asia/Seoul' ) ) seg ON seg.started_at < ( (days.day_local + INTERVAL '1 day') AT TIME ZONE 'Asia/Seoul' ) AND seg.ended_at > ( days.day_local AT TIME ZONE 'Asia/Seoul' ) GROUP BY days.day_local ORDER BY days.day_local """, nativeQuery = true) List<DailyStudyTimeProjection> sumStudySecondsByDay( @Param("memberId") UUID memberId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate );`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java:18](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java#L18) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `List<StudySessionSegment> findBySessionId(Long sessionId);`<br>[backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java:99](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java#L99) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

## 패키지 com.notgae.backend.studysession.service

공부 세션 상태 전환·구간 저장·KST 통계.

### StudySessionService.java

소스: [backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java)

회원별 공부 시작·일시정지·재개·종료와 현재/완료 기록을 처리한다. 종료 구간을 segment로 저장하고 공부 상태 변경 이벤트를 발행한다.

타입: `CLASS StudySessionService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final List<StudySessionStatus> ACTIVE_STATUSES = List.of(StudySessionStatus.STUDYING, StudySessionStatus.PAUSED)`
- `private final StudySessionRepository sessionRepository`
- `private final StudySessionSegmentRepository segmentRepository`
- `private final StudyRoomRepository roomRepository`
- `private final StudyRoomMemberRepository roomMemberRepository`
- `private final MemberRepository memberRepository`
- `private final Clock clock`
- `private final ApplicationEventPublisher eventPublisher`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public StudySessionResponse start(Long roomId, UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:47](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L47) | 호출 대상: `memberRepository.findByIdForUpdate(memberId).orElseThrow`, `memberRepository.findByIdForUpdate`, `roomRepository.findById(roomId).orElseThrow`, `roomRepository.findById`, `room.getStatus`, `roomMemberRepository.existsByRoomIdAndMemberId`, `sessionRepository.existsByMemberIdAndStatusIn`, `clock.instant`, `StudySession.builder().member(member).room(room).now(now).build`, `StudySession.builder().member(member).room(room).now`, `StudySession.builder().member(member).room`, `StudySession.builder().member`, `StudySession.builder`, `sessionRepository.save`, `publishAndReturn`<br>분기 조건: `(room.getStatus() != StudyRoomStatus.ACTIVE)`; `(!roomMemberRepository.existsByRoomIdAndMemberId(roomId, memberId))`; `(sessionRepository.existsByMemberIdAndStatusIn(memberId, ACTIVE_STATUSES))`<br>예외: `new BusinessException(ErrorCode.ROOM_NOT_ACTIVE)`; `new BusinessException(ErrorCode.ROOM_NOT_JOINED)`; `new BusinessException(ErrorCode.SESSION_ALREADY_ACTIVE)`<br>반환: `publishAndReturn(session, now)` |
| `@Transactional public StudySessionResponse pause( Long sessionId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:79](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L79) | 호출 대상: `getOwnedSession`, `session.getStatus`, `clock.instant`, `session.getLastResumedAt`, `session.pause`, `saveSegment`, `publishAndReturn`<br>분기 조건: `(session.getStatus() != StudySessionStatus.STUDYING)`<br>예외: `new BusinessException(ErrorCode.SESSION_INVALID_STATE)`<br>반환: `publishAndReturn(session, now)` |
| `@Transactional public StudySessionResponse resume(Long sessionId, UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:100](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L100) | 호출 대상: `getOwnedSession`, `session.getStatus`, `clock.instant`, `session.resume`, `publishAndReturn`<br>분기 조건: `(session.getStatus() != StudySessionStatus.PAUSED)`<br>예외: `new BusinessException(ErrorCode.SESSION_INVALID_STATE)`<br>반환: `publishAndReturn(session, now)` |
| `@Transactional public StudySessionResponse finish( Long sessionId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:112](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L112) | 호출 대상: `getOwnedSession`, `session.getStatus`, `session.getLastResumedAt`, `clock.instant`, `session.finish`, `saveSegment`, `publishAndReturn`<br>분기 조건: `(session.getStatus() == StudySessionStatus.COMPLETED)`; `(wasStudying)`<br>예외: `new BusinessException(ErrorCode.SESSION_INVALID_STATE)`<br>반환: `publishAndReturn(session, now)` |
| `public StudySessionResponse getActive(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:138](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L138) | 호출 대상: `sessionRepository.findByMemberIdAndStatusIn(memberId, ACTIVE_STATUSES).orElseThrow`, `sessionRepository.findByMemberIdAndStatusIn`, `StudySessionResponse.from`, `clock.instant`<br>반환: `StudySessionResponse.from(session, clock.instant())` |
| `public Page<StudySessionResponse> getCompleted(UUID memberId, Pageable pageable)`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:146](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L146) | 호출 대상: `clock.instant`, `sessionRepository.findByMemberIdAndStatus(memberId, StudySessionStatus.COMPLETED, pageable).map`, `sessionRepository.findByMemberIdAndStatus`, `StudySessionResponse.from`<br>반환: `sessionRepository.findByMemberIdAndStatus(memberId, StudySessionStatus.COMPLETED, pageable).map((session)->StudySessionResponse.from(session, now))` |
| `private void saveSegment( StudySession session, Instant startedAt, Instant endedAt )`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:154](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L154) | 호출 대상: `Duration.between(startedAt, endedAt).getSeconds`, `Duration.between`, `segmentRepository.save`, `StudySessionSegment.of`<br>분기 조건: `(Duration.between(startedAt, endedAt).getSeconds() <= 0)`<br>반환: `` |
| `private StudySession getOwnedSession( Long sessionId, UUID memberId )`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:173](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L173) | 호출 대상: `memberRepository.findByIdForUpdate(memberId).orElseThrow`, `memberRepository.findByIdForUpdate`, `sessionRepository.findById(sessionId).orElseThrow`, `sessionRepository.findById`, `session.getMember().getId().equals`, `session.getMember().getId`, `session.getMember`<br>분기 조건: `(!session.getMember().getId().equals(memberId))`<br>예외: `new BusinessException(ErrorCode.SESSION_ACCESS_DENIED)`<br>반환: `session` |
| `private StudySessionResponse publishAndReturn( StudySession session, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:203](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java#L203) | 호출 대상: `StudySessionResponse.from`, `eventPublisher.publishEvent`, `response.roomId`, `RoomMemberStudyStatus.from`<br>반환: `response` |

### StudySessionStatisticsService.java

소스: [backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java)

KST 오늘·월요일 시작 주간·월간 날짜별 합계를 구한다. 저장된 segment와 현재 STUDYING 구간을 합쳐 빈 날짜를 0으로 채운다.

타입: `CLASS StudySessionStatisticsService @Service @RequiredArgsConstructor @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final ZoneId KST = ZoneId.of("Asia/Seoul")`
- `private static final List<StudySessionStatus> STUDYING_ONLY = List.of(StudySessionStatus.STUDYING)`
- `private final StudySessionSegmentRepository segmentRepository`
- `private final StudySessionRepository sessionRepository`
- `private final Clock clock`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public StudySessionStatisticsResponse getToday(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java:37](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java#L37) | 호출 대상: `clock.instant`, `now.atZone(KST).toLocalDate`, `now.atZone`, `aggregate`<br>반환: `aggregate(memberId, today, today, now)` |
| `public StudySessionStatisticsResponse getThisWeek(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java:45](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java#L45) | 호출 대상: `clock.instant`, `now.atZone(KST).toLocalDate`, `now.atZone`, `today.with`, `TemporalAdjusters.previousOrSame`, `start.plusDays`, `aggregate`<br>반환: `aggregate(memberId, start, end, now)` |
| `public StudySessionStatisticsResponse getThisMonth(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java:59](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java#L59) | 호출 대상: `clock.instant`, `now.atZone(KST).toLocalDate`, `now.atZone`, `today.withDayOfMonth`, `today.with`, `TemporalAdjusters.lastDayOfMonth`, `aggregate`<br>반환: `aggregate(memberId, start, end, now)` |
| `private StudySessionStatisticsResponse aggregate( UUID memberId, LocalDate startDate, LocalDate endDate, Instant now )`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java:72](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java#L72) | 호출 대상: `date.isAfter`, `date.plusDays`, `dailySeconds.put`, `segmentRepository.sumStudySecondsByDay`, `LocalDate.parse`, `row.getStudyDate`, `dailySeconds.containsKey`, `row.getStudySeconds`, `sessionRepository.findByMemberIdAndStatusIn(memberId, STUDYING_ONLY).ifPresent`, `sessionRepository.findByMemberIdAndStatusIn`, `addRunningTime`, `dailySeconds.entrySet().stream().map((entry)->new DailyStudyTimeResponse(entry.getKey(), entry.getValue())).toList`, `dailySeconds.entrySet().stream().map`, `dailySeconds.entrySet().stream`, `dailySeconds.entrySet`, `entry.getKey`, `entry.getValue`, `dailySeconds.values().stream().mapToLong(Long::longValue).sum`, `dailySeconds.values().stream().mapToLong`, `dailySeconds.values().stream`, `dailySeconds.values`<br>분기 조건: `(dailySeconds.containsKey(date))`<br>값 변경: `date = date.plusDays(1)`<br>반환: `new StudySessionStatisticsResponse(startDate, endDate, totalStudySeconds, dailyStudyTimes)` |
| `private void addRunningTime( StudySession session, Instant now, Map<LocalDate, Long> dailySeconds )`<br>[backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java:133](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java#L133) | 호출 대상: `session.getLastResumedAt`, `now.isAfter`, `dailySeconds.keySet`, `date.atStartOfDay(KST).toInstant`, `date.atStartOfDay`, `date.plusDays(1).atStartOfDay(KST).toInstant`, `date.plusDays(1).atStartOfDay`, `date.plusDays`, `resumedAt.isAfter`, `now.isBefore`, `overlapEnd.isAfter`, `Duration.between(resumedAt, overlapEnd).getSeconds`, `Duration.between`, `Duration.between(resumedAt, overlapStart).getSeconds`, `dailySeconds.merge`<br>분기 조건: `(resumedAt == null \|\| !now.isAfter(resumedAt))`; `(!overlapEnd.isAfter(overlapStart))`; `(seconds > 0)`<br>반환: `` |
