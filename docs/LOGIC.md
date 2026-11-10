# 기능별 메소드와 처리 흐름

[루트 README](../README.md) · [설정](CONFIGURATION.md) · [파일·메소드 색인](README.md)

아래는 실제 코드의 서비스 경계와 상태 전환을 설명한다. 각 메소드의 전체 입력·어노테이션·조건식·호출 대상·반환은 연결된 패키지별 참조 문서에 있다.

## 1. 시작과 요청 경로

`BackendApplication.main` → Spring Boot 자동 설정 → DataSource/Flyway → JPA 스키마 검증 → Security/WebSocket/Cache/Clock 빈 → 조건부 복구 runner/스케줄러 순으로 관련 구성요소가 준비된다. 이는 논리적 의존 관계를 설명한 것이며 모든 빈의 정확한 초기화 순서를 보장하는 목록은 아니다.

브라우저는 같은 출처의 `/api`와 `/ws`를 사용한다. 개발에서는 Vite가 localhost:8080으로, Compose에서는 Nginx가 backend:8080으로 전달한다. React `main.tsx`가 앱을 마운트하고 `router.tsx`가 루트 인증/소속 loader와 페이지 loader를 실행한다. `App.tsx`는 공통 레이아웃과 하위 라우트를 결합한다.

| 계층 | 담당 |
| --- | --- |
| Controller | 경로·HTTP/STOMP 매핑, 입력 DTO 검증, 인증 회원 추출, Service 호출 |
| Service | 권한, 도메인 규칙, 잠금/트랜잭션, 여러 Repository 조합, 이벤트 발행 |
| Domain | 상태 전환, 시간 계산, 불변 조건 |
| Repository | 파생 쿼리, JPQL/SQL, 잠금·커서·집계 |
| DTO/Event | 요청·응답/변경 알림 데이터 계약 |
| Listener | 커밋 후 전송·소켓 종료·registry 갱신 |
| Frontend service | API 계약 검증, 연결별 비동기 수명주기, 서버 스냅샷과 UI 상태 결합 |

## 2. OAuth 로그인과 회원

참조: [auth](reference/backend-auth.md), [member](reference/backend-member.md), [frontend](reference/frontend.md).

1. `LoginButton`/`auth.loginProviders`가 OAuth 시작 경로로 이동한다.
2. Spring Security OAuth2가 인가·콜백·토큰 및 사용자 정보 조회를 처리한다.
3. `CustomOAuth2UserService.loadUser`는 `OAuth2UserInfoFactory`로 Google/Naver 응답을 공통 정보로 변환한다.
4. `OAuthMemberService.getOrCreate`가 제공자와 providerId 기준으로 회원을 조회한다. 기존 회원은 updateOAuthProfile로 갱신하고, 없으면 ROLE_USER 회원을 생성해 Repository에 저장한다.
5. `CustomOAuth2User`가 프로젝트 회원 ID·권한과 OAuth 속성을 SecurityContext에 제공한다.
6. 프론트 `getAuth`와 `loadRootData`가 현재 회원 및 소속 방을 읽는다. 401은 비로그인, 네트워크/서버 문제는 unavailable로 구분한다.
7. 로그아웃은 `/api/logout`으로 세션과 쿠키를 정리한다.

`Member`, `MemberRole`, `OAuthProvider`, `MemberResponse`가 저장 모델·권한·제공자·응답을 나눈다. `MemberRepository`는 영속 조회를 맡으며 OAuth 제공자별 응답 구조는 userinfo 패키지 밖으로 퍼뜨리지 않는다.

`MemberCommandService.registerMember`는 현재 아무 작업 없이 반환하는 초안이다. 실제 구현된 회원 생성 경로와 혼동하지 않는다.

## 3. 방 목록·소속·접근 관리

참조: [studyroom](reference/backend-studyroom.md).

| 주요 메소드 | 처리 흐름 |
| --- | --- |
| `StudyRoomService.findAll` | ACTIVE 방 페이지 조회 → 방 ID 목록 → 회원 수 일괄 집계 → StudyRoomResponse 페이지 변환. 현재 쿼리는 visibility=PUBLIC 필터가 아니라 status=ACTIVE 기준 |
| `findById` | 방 조회 → 소속 수 집계 → 응답. studyRoomDetail 캐시 적용 |
| `getMyRoom` | 현재 회원의 단일 소속을 조회하고 없으면 roomId=null 계약 반환 |
| `create` | 회원 잠금/기존 소속 검사 → 공개범위·비밀번호 처리 → 방 생성 및 방장 소속 생성 |
| `join` | 회원/방 관련 동시성 보호 → 활성/밴/기존 소속/비밀번호/정원 검사 → 소속 저장 → 로스터 이벤트·캐시 갱신 |
| `leave` | 소속·방장 여부·활성 공부 세션 조건 검사 → 소속 제거 → 로스터/접근 회수 이벤트 |
| `update` | 방장/활성 조건과 정원 등 검증 → 이름·설명·정원 변경 → 캐시 제거 |
| `changeVisibility` | 방장 권한, 현재 상태, 비밀번호 조합 검증 → visibility/password hash 변경 → 캐시 제거 |
| `changePassword` | 비공개 방·방장 권한·비밀번호 형식 검사 → BCrypt 해시 교체 → 캐시 제거 |
| `close` | 회원 → 방 잠금 → 방장·활성 검사 → 방장만 남아 있고 활성 공부 세션 없음 확인 → 방 폐쇄/현재 항목 연결 해제 → 남은 영상 CANCELLED 이력 → 활성 항목 삭제 → 방장 소속 제거 → 변경/접근 회수 이벤트 |

회원당 한 방 소속은 서비스뿐 아니라 V3의 DB unique 제약으로 보호한다. 비공개 방 입장 비밀번호는 `RoomJoinAttemptLimiter.acquire`의 Redis Lua INCR/EXPIRE를 거치며 회원·방별 **600초 동안 5회** 상수 제한이 있다. 비밀번호를 평문으로 저장하지 않는다.

`StudyRoomModerationService`는 강퇴·밴·밴 해제/목록을 담당한다. Controller는 인증 회원과 대상을 전달하고 서비스가 방장·대상·공부 상태 등 정책을 판정한다. 접근 회수 이벤트는 커밋 후 `StudyRoomAccessRevokedListener.onAccessRevoked` → `WebSocketSessionRegistry.closeAllForMember`로 연결된다. UI 버튼을 숨기는 것만으로 권한을 보장하지 않는다.

## 4. 공부 시간과 통계

참조: [studysession](reference/backend-studysession.md).

```mermaid
stateDiagram-v2
    [*] --> STUDYING: start
    STUDYING --> PAUSED: pause + 구간 저장
    PAUSED --> STUDYING: resume
    STUDYING --> COMPLETED: finish + 구간 저장
    PAUSED --> COMPLETED: finish
```

- `StudySessionService.start`: 활성 방·가입·회원의 기존 활성 세션 여부를 확인하고 세션을 시작한다.
- `pause`: 소유 세션과 현재 상태를 검사한다. 공부한 구간을 누적/저장하고 PAUSED로 전환한다.
- `resume`: PAUSED 세션을 STUDYING으로 바꾸고 새 재개 시각을 기준으로 삼는다.
- `finish`: STUDYING이면 마지막 구간을 저장하고, PAUSED이면 중지 중인 시간은 더하지 않으며 COMPLETED로 전환한다.
- `getActive`, `getCompleted`: 현재 상태 복원과 완료 기록 페이지를 제공한다.
- `saveSegment`, `getOwnedSession`, `publishAndReturn` 등 내부 메소드가 구간 저장·소유권·변경 이벤트·응답 변환을 분리한다.

`StudySession`과 `StudySessionSegment`는 전체 세션과 실제 공부한 연속 구간을 나눈다. DB의 회원별 활성 세션 unique index와 버전/트랜잭션 검사는 동시 시작/상태 변경을 보호한다.

`StudySessionStatisticsService.getToday/getThisWeek/getThisMonth`는 Clock의 현재 시각을 KST로 변환하고 범위를 정한다. 주간은 월요일~일요일이다. `aggregate`가 모든 날짜를 0으로 초기화하고 저장 구간 집계를 넣은 뒤 `addRunningTime`으로 아직 저장되지 않은 STUDYING 구간의 날짜별 겹침 시간을 더한다. 일별 값을 합쳐 총 공부시간을 반환한다. 서비스는 REPEATABLE_READ 읽기 트랜잭션을 사용한다.

프론트는 서버가 반환한 시간을 기준으로 `performance.now()` 경과량을 더한다. 표시 타이머가 서버 저장 시간을 직접 변경하지 않는다. `useStudySession`은 복원/명령/로딩/오류/갱신을, `FocusTimerPanel`, `SessionHistory`, `StudyStatistics`는 해당 UI를 담당한다.

## 5. 실시간 통신과 채팅

참조: [realtime](reference/backend-realtime.md).

1. 세션 인증된 `/ws` 연결을 WebSocketConfig가 받아 실제 소켓을 registry에 등록한다.
2. STOMP 인바운드 메시지는 `StompInboundGuard`에서 인증·목적지·가입/접근 조건을 검사한다.
3. 채팅 SEND는 `/app/rooms/{roomId}/chat.send` → `StudyRoomChatController` → `StudyRoomChatService`로 전달된다.
4. 내용과 접근을 검증하고 메시지를 영속화한다. 채팅 이벤트 리스너가 커밋 이후 구독자에게 전송한다.
5. 과거 메시지는 `StudyRoomChatQueryService`의 REST 커서 조회로 읽는다. 프론트 `createChatHistory`/`mergeChatMessages`가 실시간 메시지와 합치고 중복을 제거한다.
6. 접속자 registry는 소켓/구독과 회원을 연결해 중복 탭 및 마지막 연결 해제를 구분한다.
7. 공부 상태는 REST 전체 스냅샷과 변경 이벤트를 함께 사용한다. 프론트는 연결 범위 밖의 늦은 응답을 무시한다.

`StudyRoomPresenceRegistry`, `StudyRoomOwnerConnectionRegistry`, `WebSocketSessionRegistry`는 용도가 다르다. 각각 방별 접속 상태, 자동재생용 온라인 실행 조건, 실제 연결 종료를 위한 소켓 보관을 맡는다. 모두 현재 프로세스 메모리 상태이며 다중 인스턴스 공유 저장소가 아니다.

프론트 `createChat`은 여러 방 상태 컨트롤러를 연결별로 생성·정리한다. `roomCapabilities`는 선택적 API가 없는 환경에서 반복 404 요청을 피한다. `roomParticipants`는 프로필과 접속 ID를 결합하며, `chatBubbles`는 실제 수신한 신규 메시지만 4초 말풍선으로 표시한다.

## 6. YouTube 영상 신청

```mermaid
sequenceDiagram
    participant U as RoomPlaylist
    participant S as PlaylistService
    participant T as AddTxService
    participant Y as YouTube API
    participant D as PostgreSQL
    U->>S: URL 추가 요청
    S->>S: URL/영상 ID 검사
    S->>T: preflight
    T->>D: 가입·중복·개수·간격 검사
    S->>Y: 메타데이터 검증(DB 트랜잭션 밖)
    Y-->>S: 제목·채널·양수 길이
    S->>T: addValidated
    T->>D: 방 잠금·최종 재검사·항목/쿨다운 저장
    T-->>U: 항목 응답 + 커밋 후 변경 알림
```

`YoutubeVideoIdParser.extract`는 허용 URL에서 영상 ID를 추출한다. `YoutubeVideoMetadataClient.validate`는 ID·API 키·외부 응답, 존재/접근, public/unlisted, embeddable, liveBroadcastContent=none, ISO 8601 duration을 확인한다.

영상 **최대 길이 제한은 없다**. `durationMs > 0` 검사, 활성 항목 개수와 성공 신청 간격만 남아 있다. 과거의 공개방 15분/비공개방 30분 제한은 제거됐다.

`preflight`는 잠금 없는 빠른 거절용 검사라서 최종 판정이 아니다. 외부 API 호출 중 방 상태가 달라질 수 있으므로 `addValidated`가 방 잠금 안에서 조건을 다시 확인한다. `StudyRoomVideoRequestLimiter.validateLocked`는 QUEUED+PLAYING 수와 마지막 성공 시각을 조회한다. `recordAcceptedLocked`는 영상 추가와 같은 트랜잭션에 성공 시각을 기록하며 GREATEST로 과거 시각 덮어쓰기를 방지한다.

삭제는 삭제 권한과 QUEUED 상태를 검증한다. 순서 변경은 전체 항목 ID 집합과 현재 PLAYING 위치 유지 조건을 검사한다. UI의 `roomPlaylistQueuePolicy`는 현재 항목 보호와 snapshot 일치 여부를 표현하지만 최종 권한은 서버가 판정한다.

## 7. 수동 재생·FIFO 자동재생

| 축 | 관련 메소드·상태 |
| --- | --- |
| 같이보기 설정 | `StudyRoomPlaylistService.changeWatchSettings`; 영상 신청/같이보기의 방 설정 |
| 수동 재생 | `StudyRoomPlaybackService`의 play/pause/resume/seek/stop |
| 자동재생 명령 | `StudyRoomAutoPlaybackControlService` → `StudyRoomAutoPlaybackTxService`의 start/stop/skip |
| 다음 항목 | `StudyRoomOnlineQueuePlaybackService` → `StudyRoomQueuePlaybackService.startNextIfIdle` |
| 완료 판정 | `StudyRoomPlaybackCompletionScanService` → `StudyRoomPlaylistFinishService.completeIfElapsed` |
| 주기 처리 | `StudyRoomPlaybackCompletionScheduler.scheduledTick/runOnce` |
| 기준 데이터 | `StudyRoomPlayback`, `StudyRoomPlaybackSnapshot`, `StudyRoomAutoPlaybackResponse`, `StudyRoomPlaylistItem` |

수동 명령은 `X-Playback-Revision`, 자동재생 변경은 여기에 `X-Auto-Playback-Revision`을 추가한다. 서버가 본 최신 상태와 요청 시점이 다르면 충돌로 거절한다. 프론트는 409 이후 최신 상태를 다시 읽고 명령 중복을 제한한다.

자동재생 제어는 먼저 요청자가 방장인지 확인하고 registry의 온라인 실행 구간에서 트랜잭션을 호출한다. `skip`은 현재 항목의 SKIPPED 이력을 먼저 확정하고 다음 항목 시작을 별도 트랜잭션에서 시도한다. 다음 시작 실패가 이미 확정한 이력을 되돌리지 않으며 유휴 방 스캔이 재시도할 수 있다.

`StudyRoomPlayback`은 기준 위치와 anchorAt으로 서버 현재 위치를 계산한다. 완료 스케줄러는 이 값과 저장된 영상 길이를 비교한다. 브라우저 YouTube ENDED 이벤트가 다음 영상 진행의 권위 있는 명령이 되는 구조가 아니다.

프론트 `playbackClock`은 서버 스냅샷을 받은 단조 시각과 제한된 네트워크 지연 보정으로 목표 위치를 계산한다. `createYouTubeSync`가 IFrame 상태를 cue/play/pause/seek로 보정한다. 자동재생 차단·외부 재생 불가·로딩 실패는 플레이어 UI로 표시한다. 로컬 플레이어 이벤트는 REST/STOMP 명령을 직접 생성하지 않는다.

## 8. 방장 오프라인·재기동 복구

- owner-offline 기능이 켜져 있으면 `StudyRoomOwnerOfflineGraceCoordinator`가 마지막 연결 해제 후 30초 유예 작업을 예약하고 복귀 시 취소한다.
- 만료 시 `StudyRoomOwnerOfflineTxService`가 방을 잠그고 온라인 조건과 현재 상태를 재확인하여 OWNER_OFFLINE 중지 상태를 반영한다. 실패 시 기본 2초 재시도 경로가 있다.
- 복귀만으로 자동 진행을 복원하는 UI 계약이 아니라 방장의 명시적 시작이 필요한 상태를 표시한다.
- recovery 기능이 켜져 있으면 `StudyRoomStartupRecoveryRunner.run`이 방을 커서 배치로 읽고 `recoverOne`을 방별 트랜잭션으로 실행한다.
- `recoverOne`은 ACTIVE 방을 잠그고 `recoverAfterServerRestart`를 호출한다. 현재 영상과 대기열을 삭제하지 않으며 실제 revision 변화가 있을 때만 이벤트를 발행한다.
- 도메인의 복구는 PLAYING이면 저장된 anchorAt으로 pause하여 서버 중단 기간의 경과 시간을 더하지 않고 basePositionMs를 보존한다. 자동재생을 OWNER_OFFLINE 이유로 해제한다.
- 복구 실패는 runner 예외로 기동을 실패시킨다. 완료 시 `StudyRoomRecoveryGate.markCompleted`로 진입을 허용한다. 필터와 스케줄러는 게이트를 확인한다.

이 기능들의 기본 활성화 값은 모두 false다. 코드가 존재하는 것과 현재 서버에서 실행되는 것은 구별해야 한다.

## 9. 프론트엔드 파일 묶음

| 폴더/파일 | 화면과 연결 |
| --- | --- |
| `pages/HomePage`, `LoginPage` | 홈·로그인 화면 |
| `RoomListPage`, `CreateRoomPage`, `RoomPage` | 목록·생성·방의 모든 실시간 기능 |
| `StudyPage`, `NotFoundPage` | 개인 공부 기록·통계 및 경로 오류 |
| `components/RoomForm`, `RoomJoinDialog`, `RoomMembershipPolicy` | 입력 검증·비공개 방 가입·단일 소속 안내 |
| `RoomAccessSettings`, `RoomKickDialog`, `RoomBanSettings` | 방장의 공개범위/비밀번호/강퇴/밴 UI |
| `RoomChat`, `RoomPresence`, `ParticipantGrid` | 채팅·접속자·공부상태·말풍선 |
| `RoomPlaylist`, `RoomPlayback`, `YouTubeWatchPlayer` | 신청·FIFO 상태·재생 제어·IFrame |
| `AuthControls`, `LoginButton`, `MyStudyRoom` | 인증·로그아웃·현재 방 복귀 |
| `ConfirmDialog`, `RoomError`, `RoomVisibilityBadge` | 확인·오류·공개범위 공통 UI |
| `SiteHeader`, `SidebarNav`, `App` | 공통 탐색/레이아웃 |
| `features/theme` | 테마 컨텍스트·provider·전환 버튼 |
| `features/study` | 공부 세션 hook, 타이머 패널, 완료 기록, 통계 |

상세 참조에는 각 컴포넌트 내부 이벤트 핸들러·effect 콜백·상태 갱신 함수까지 포함했다. CSS, HTML, JSON은 실행 함수가 없으므로 파일/설정 목록으로 설명한다.

## 10. 별도 paper-fold의 처리 흐름

이 앱은 종이접기 시뮬레이터이며 StudyCaffe 백엔드를 호출하는 모듈이 아니다.

`app/page.tsx`에서 치수와 두께·방향을 입력한다. `lib/physics.simulate`는 너비/높이를 mm로 바꾸고 x/y 방향별로 `length > 2πt`인지 검사한다. 접는 축의 길이를 `(length - πt) / 2`로 줄이고 두께를 2배로 한다. 이는 코드에 구현된 단순화된 모델이며 실제 종이의 모든 물성을 모델링한 것은 아니다.

`app/api/records/route.ts`의 POST는 UUID·이름·치수·최대 40개 방향 배열을 Zod로 검증하고 simulate를 서버에서 다시 실행한다. 유효할 때 Drizzle records 테이블에 저장하며 같은 ID 충돌은 무시한다. GET은 접기 횟수 내림차순과 생성 시각 오름차순으로 상위 100개를 반환한다. 입력/물리 검증 오류는 400, 저장소 오류는 503이다.

`db`와 `drizzle`은 D1/SQLite 저장 구조다. `components/ui`는 제공된 재사용 UI 프리미티브이고 모든 파일이 현재 페이지에서 사용된다는 뜻은 아니다. `lib/connector*`, `build`, `scripts/connector-preview`는 Sites 실행·커넥터 기반 코드다. `app/chatgpt-auth.ts`는 인증 helper를 제공하지만 그 존재만으로 records API가 인증 필수라고 해석하면 안 된다. 실제 records 라우트에는 해당 helper 호출이 없다.

## 11. 테스트와 참고 자료

백엔드 단위 테스트는 정책·도메인·서비스·Controller·registry·플레이어 스캔을 검사하며, 통합 테스트는 DB 제약·경쟁 요청·트랜잭션·STOMP/HTTP 경로를 검사하도록 구성되어 있다. Testcontainers 테스트에는 Docker가 필요하다.

프론트 `*.test.mjs`는 Node Test Runner로 서비스·파서·상태 수명주기·권한·시간 계산을 검증한다. 별도 browser/preview 스크립트는 fixture를 이용한 UI 확인 용도이므로 실제 OAuth/YouTube 검증과 구별한다.

`frontend/*QA.md`, `frontend/docs`, OpenAPI JSON, `exports`는 당시 검증/전달 기록이다. 현재 구현을 설명할 때는 이 문서와 소스의 함수·설정·테스트를 우선하고 기록 시점이 다른 결과를 현재 성공으로 취급하지 않는다.
