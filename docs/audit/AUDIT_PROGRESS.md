# StudyCaffe Ponytail Audit — 재개 체크포인트

## 현재 상태

- 마지막 저장: **CP-28 / 2026-11-13 / 지정 정적 리뷰 범위 완료, 실행 미검증**.
- 다음 진행 단위: **잔여 전이 의존성 권고 대조(CP-28 참조)**. 아래 14개 단위의 정적 범위는 완료했으며, 실행 검증·운영 환경 확인은 남아 있다.
- 전체 감사: **정적 리뷰 완료 / 실행 검증 미완료**. 404개 모든 파일의 모든 줄·바이너리·외부 의존성까지 검증했다는 뜻이 아니다. 각 체크포인트의 실제 열람 범위와 한계를 따른다.
- 기준 HEAD: `897f9a0706ab1a643da4c004b304ff8b1e82bdff`.
- 기준 브랜치: `integration/studycaffe-history-cleanup`.
- 시작 시 작업 트리 clean. 기존 감사 404개 추적 파일 SHA256과 현재 파일이 모두 일치하며 신규 추적 파일도 없다. 따라서 기존 정적 분석 16개를 재사용한다.
- 수정 허용: `docs/audit/AUDIT_PROGRESS.md`, `docs/audit/AUDIT_FINDINGS.md` 두 보고서만. 소스·테스트·설정·AGENTS.md·Git 브랜치 변경 금지. 커밋/push/리팩터링 금지.
- 설치된 `C:/Users/yong/.agents/skills/ponytail-audit/SKILL.md` 적용. 일회 보고서 방식 대신 사용자의 지시에 따라 체크포인트를 누적한다.
- 실행 검증: 없음. 이번 작업은 정적 읽기 전용 리뷰다. 외부 스킬 스크립트·훅 실행 없음.

## 기준 자료

- [이전 보고서](C:/Users/yong/.codex/visualizations/2026/11/10/01a1c4b6-6bb1-7741-9df5-b957cf1c7962/studycaffe-ponytail-audit-20261111/StudyCaffe-Ponytail-Audit.md)
- [404개 파일의 SHA256 기준 목록](C:/Users/yong/.codex/visualizations/2026/11/10/01a1c4b6-6bb1-7741-9df5-b957cf1c7962/studycaffe-ponytail-audit-20261111/source-inventory.json)
- [누적 발견 기록](C:/Users/yong/Downloads/demo-project/docs/audit/AUDIT_FINDINGS.md)
- 원본 보고서 1~16은 기존 증거 수준 그대로 승계. 코드 해시 일치는 실행 재현을 뜻하지 않는다. 새 확인 결과가 기존 판단과 다르면 원문 삭제 대신 정정 이력을 추가한다.

## 완료 기준

`기존 부분 검토`: 이전 보고서의 위험 경로 분석·검색만 완료. 기능 전체 정독 완료로 세지 않는다.

`정적 범위 완료`: 아래 명시한 파일과 호출/상태/오류 경로를 읽고 관련 테스트 본문의 검증 범위까지 대조했다는 뜻이다. 운영·브라우저·동시성 실행 통과를 뜻하지 않는다.

`실행 미검증`: 소스상 경로 확인은 가능하지만 실제 서버/DB/브라우저 동작, 성능, 외부 설정 확인은 남아 있다.

## 기능별 범위와 남은 작업

| ID | 기능 범위 | 상태 | 다음 확인 |
|---|---|---|---|
| B01 | OAuth·회원·인증·로그아웃 | 지정 정적 범위 완료(CP-14), 실행 미검증 | #2/#3/#7, 실제 OAuth callback·선택 정보 누락·로그아웃 테스트 |
| B02 | 방 생성·가입·탈퇴·강퇴·밴 | 지정 정적 범위 완료(CP-15), 실행 미검증 | #1 정산, 실제 Redis Lua/TTL·캐시 경합·비밀번호 경계 검증 |
| B03 | 공부 세션·통계 | 지정 정적 범위 완료(CP-04), 실행 미검증 | #1 강퇴/밴 정산 통합 테스트, 동시 통계 조회 검증 |
| B04 | 채팅·소속·presence·공부 상태 | 지정 정적 범위 완료(CP-07), 실행 미검증 | #2 세션 만료/로그아웃, #20 역전 재현; 영상 접근 회수 테스트는 B06에 이관 |
| B05 | 영상 등록·정책·playlist | 지정 정적 범위 완료(CP-11), 실행 미검증 | #21 외부 호출량 제한, Unicode 후보 도달 가능성, 종료 경로 B06 연계 |
| B06 | 재생·자동재생·스케줄러·복구 | 지정 정적 범위 완료(CP-13), 실행 미검증 | #6 잠금, #22 최초 offline 예약 누락, 장애·재시작 실행 검증 |
| F01 | 라우터·인증·홈·탐색·생성 UI | 지정 정적 범위 완료(CP-01), 실행 미검증 | #17~18의 UI/복구 테스트는 미실행 |
| F02 | 방 설정·가입·강퇴·밴 UI | 지정 정적 범위 완료(CP-02), 실행 미검증 | dialog·네트워크 경합 브라우저 검증은 남음 |
| F03 | 타이머·기록·통계 UI | 지정 정적 범위 완료(CP-03), 실행 미검증 | #19 교차 탭 종료 후 revision 갱신 테스트 |
| F04 | 실시간 연결·채팅·참여자 UI | 지정 정적 범위 완료(CP-05), 실행 미검증 | 실제 React 재연결·스크롤·권한 회수 검증, B04 순서 보장 대조 |
| F05 | 영상 플레이어·playlist UI | 지정 정적 범위 완료(CP-08), 실행 미검증 | 실제 YouTube callback·React 재마운트·visibility 및 네트워크 경합 |
| X01 | 설정·마이그레이션·의존성 | 지정 정적 범위 완료(CP-16), 실행 미검증 | #4/#11/#23, 운영 override·TLS·실제 의존성 해석·취약점 검증 |
| X02 | 스타일·정적 asset·문서 도구 | 지정 정적 범위 완료(CP-17), 실행 미검증 | CSS cascade·테마·실제 브라우저, 과거 fixture와 현 API 차이 |
| T01 | 테스트 본문 및 전수 목록 대조 | 지정 정적 범위 완료(CP-18), 실행 미검증 | backend 74개와 frontend 26개 테스트·4개 도구 대조; 실제 실행은 별도 |

## 재개 절차

1. 이 파일과 AUDIT_FINDINGS.md 마지막 체크포인트부터 읽는다.
2. `git status --porcelain`, HEAD·브랜치와 위 source-inventory의 파일 해시를 대조한다. 감사 문서 두 개의 변경은 예상된 변경이다.
3. 달라진 코드가 있으면 해당 기능의 상태를 재검토 필요로 되돌리고 기존 발견의 위치·전제를 갱신한다. 사용자의 변경은 덮어쓰지 않는다.
4. 진행 중인 단위와 실제 열람 파일을 먼저 기록하고 읽기를 시작한다. 기능 단위 완료 직후 두 문서를 모두 갱신한다.
5. 파일 검색만 한 범위를 정독 완료로 올리지 않는다. 실제 테스트 실행이 없으면 통과했다고 쓰지 않는다.
6. 종료 전에 마지막 완료 단위·다음 파일·남은 불확실성·문서 외 변경 여부를 기록한다.

## 체크포인트 이력

### CP-00 — 기존 분석·소스 일치 확인

- 읽음: 기존 StudyCaffe-Ponytail-Audit.md 및 설치 스킬.
- 검증: 동일 HEAD, 동일 브랜치, 404개 파일 해시 일치, 신규 추적 파일 없음.
- 누적 발견: 기존 1~16 원문 보존. 새 결함 없음.
- **다음 작업:** F01부터 미완료 화면 흐름을 분석하고 관련 인증 테스트를 대조한다. B01과 중첩되면 중복 읽기를 줄이고 완료 범위를 파일명으로 명시한다.

### CP-01 — F01 정적 검토 완료 / F02 진행 중

- 본문 확인: frontend/src/router/router.tsx, App.tsx, config/navigation.ts; pages/HomePage.tsx, RoomListPage.tsx, CreateRoomPage.tsx, LoginPage.tsx, NotFoundPage.tsx; components/RoomForm.tsx, AuthControls.tsx, RoomMembershipPolicy.tsx, SidebarNav.tsx, SiteHeader.tsx, MyStudyRoom.tsx; services/auth.ts, api.ts, myStudyRoom.ts. 기존 studyRooms.ts 분석과 연결했다.
- 테스트 본문 대조: frontend/tests/auth.test.mjs, myStudyRoom.test.mjs, api.test.mjs, roomVisibility.test.mjs, roomJoin.test.mjs. 실행하지 않음.
- 결과: #17 소속 조회 실패 시 생성 UI 복구 누락, #18 null 오류 JSON에서 HTTP 상태 손실 추가. 이전 16개 번호 유지.
- F02 소스 1차 읽음: ConfirmDialog.tsx, RoomJoinDialog.tsx, RoomAccessSettings.tsx, RoomKickDialog.tsx, RoomBanSettings.tsx. 아직 관련 테스트/부모 RoomPage의 lifecycle 대조 전이므로 F02 완료 아님.
- **다음 작업:** F02의 RoomPage.tsx 및 roomSettings/roomKick/roomBans/roomActions 테스트를 읽어 mutation·dialog·late response 처리를 마무리한다. 이후 F03 타이머·통계 화면과 테스트를 대조한다.

### CP-02 — F02 지정 정적 범위 완료

- CP-01에서 읽은 다섯 dialog/설정 컴포넌트에 더해 RoomPage.tsx, services/roomBans.ts, roomKick.ts를 본문 대조했다. 기존 services/roomActions.ts, studyRooms.ts 검토를 재사용했다.
- 테스트 본문: roomSettings.test.mjs, roomKick.test.mjs, roomBans.test.mjs, roomActions.test.mjs. CP-01 roomJoin/roomVisibility 테스트와 연결했다.
- 확인: native dialog showModal/close·Escape pending 방어·focus 복귀, mutation 중복 ref lock, 비밀번호 제출 시 state 비우기, 방/회원 key 변경으로 상태 격리, ban list abort/version 기반 늦은 응답 차단, 서버 응답 후 갱신, 네트워크 오류를 강퇴로 오인하지 않는 처리.
- 추가 결함 확정 없음. #18의 오류 본문 손실은 이 경로에도 영향을 준다. 테스트 함수가 서비스 중심이므로 실제 dialog keyboard/focus 동작은 미검증이다.
- **다음 작업:** F03: pages/StudyPage.tsx, features/study 전체 4개 파일, services/studySessions.ts·studyStatistics.ts, tests/studySessions.test.mjs·studyStatistics.test.mjs를 확인한다. 그 후 B03의 통계/정산 테스트와 #1을 연결한다.

### CP-03 — F03 지정 정적 범위 완료 / B03 진행 중

- 본문 확인: pages/StudyPage.tsx, features/study/useStudySession.ts·FocusTimerPanel.tsx·SessionHistory.tsx·StudyStatistics.tsx, services/studySessions.ts·studyStatistics.ts. 테스트 studySessions.test.mjs·studyStatistics.test.mjs 본문 대조, 실행 없음.
- 유지해야 할 장치: 회원 key 격리, read sequence/abort, mutation ref lock, 불확실한 mutation 결과의 조회 복구(명령 재전송 금지), monotonic timer, KST 서버 집계, 실패를 빈 기록/0초로 바꾸지 않는 처리.
- #19 추가: 외부 탭 종료를 active 조회로 감지해도 history/statistics revision은 갱신하지 않는다. 실제 React/BroadcastChannel 검증은 미실행.
- B03 시작: StudySessionService.java, StudySessionStatisticsService.java, StudySessionSegmentRepository.java 정독. 통계 REPEATABLE_READ와 저장·진행 구간의 일자별 정수 초 배분을 보존해야 한다. 아직 B03 테스트 대조 전이므로 완료 아님.
- **다음 작업:** B03 domain/repository/controller/DTO 및 세션·통계 테스트를 읽고 #1 강퇴 시 segment 누락과 연결한다.

### CP-04 — B03 지정 정적 범위 완료 / 재개 지점 확정

- 프로덕션 본문: backend/src/main/java/com/notgae/backend/studysession 아래 domain 3개, dto 4개, controller 2개, service 2개, repository 2개 및 projection 1개. CP-03에서 읽은 서비스·SQL을 재사용해 호출 관계를 대조했다.
- 테스트 본문: 같은 패키지의 StudySessionStatisticsIntegrationTest, domain/StudySessionTest, service/StudySessionServiceTest·StudySessionHistoryServiceTest·StudySessionStatisticsServiceTest·StudySessionRecoveryIntegrationTest·StudySessionConcurrencyIntegrationTest, repository/StudySessionSegmentRepositoryIntegrationTest, controller/StudySessionControllerTest·StudySessionStatisticsControllerTest·StudySessionOptimisticLockExceptionTest. 모든 테스트는 읽기만 했고 실행하지 않았다.
- 스키마: V2__create_study_session_segments.sql 전체와 V1__create_study_cafe_schema.sql의 65~90행 세션 테이블/활성 세션 유일성 부분 확인. V1 전체 완료로 세지 않는다.
- 교차 기능: StudyRoomModerationService.evictJoinedMember 및 kick_studyingMember_finishesSession 테스트를 재대조. #1 결론 유지. 강퇴/밴의 나머지 경합 테스트까지 완료한 것은 아니다(B02 남음).
- 확인된 보존 항목: 회원 행 잠금, @Version, 활성 세션 partial unique index, 구간 unique/range 제약, 구간 저장 실패 시 상태/시간/version rollback, 통계 REPEATABLE_READ, 구간 시작부터 누적 floor 차이를 사용한 KST 자정 정수 초 보존. DTO record/static from 및 JPA projection은 별도 Mapper/인터페이스 삭제 대상 아님.
- 추가 결함 번호 없음. #1 근거와 테스트 한계를 FINDINGS에 보강했다. 통계 조회와 pause/finish의 실제 동시 실행, 쿼리 계획·운영 부하, 서버 clock 보정 상황은 미검증이다.
- 변경 검증: 기존 404개 SHA256 불일치 없음, 신규 추적 파일 없음. HEAD/브랜치 동일. git status에서 미추적 감사 문서 두 개만 확인. 소스/테스트 실행·수정, 커밋/push 없음.
- **다음 작업(첫 순서):** F04의 실시간 연결 provider/hook을 파일 목록에서 확인하고 RoomChat·ParticipantGrid·RoomPresence와 services/studyRoomChat.ts·studyRoomChatHistory.ts·studyRoomPresence.ts·roomStudyStatus.ts·roomParticipants.ts·chatBubbles.ts를 읽는다. capability 실패 복구(#5), 메시지 병합(#8), stringify/parse(#15), effect 정리·재연결·인증 변경을 관련 테스트와 대조한다. 이후 B04 서버 이벤트/구독/인가와 연결한다.
- 그 다음: F05/B05/B06 영상 흐름 → B01/B02의 남은 테스트/경계 → X01/X02/T01 잔여. 기존 분석을 폐기하지 말고 기능별 표의 미완료 범위만 보충한다.

### CP-05 — F04 지정 정적 범위 완료 / B04 시작

- 재개 검증: HEAD/브랜치 동일, 404개 파일 SHA256 변경 0개. 시작 시 git status는 기존 감사 문서 두 개만 미추적. 이전 CP-04 분석을 재사용한다.
- 본문: frontend/src/components/RoomChat.tsx·ParticipantGrid.tsx·RoomPresence.tsx; services/studyRoomChat.ts·studyRoomChatHistory.ts·studyRoomPresence.ts·roomStudyStatus.ts·roomParticipants.ts·chatBubbles.ts·roomCapabilities.ts.
- 테스트 본문: frontend/tests/studyRoomChat.test.mjs·studyRoomChatHistory.test.mjs·studyRoomPresence.test.mjs·roomStudyStatus.test.mjs·participants.test.mjs·roomCapabilities.test.mjs·roomRealtimeModeration.test.mjs·chatNetwork.test.mjs. 네트워크 테스트는 fixture 서버를 사용하며 Spring 서버 검증과 구별한다. 실행 없음.
- #5·#8·#15 결론 유지. 새로운 결함 확정 없음. #10은 MemberStudyStatus 사용을 재확인했으나 미사용 후보의 전 저장소 재검색은 이번 단계에서 반복하지 않았다.
- 보존: 방/회원 key, stop/abort와 늦은 콜백 방어, 구독 후 snapshot 조회, REST/live 버퍼 병합, 권한 오류 중지, presence version 비교, 공부 상태의 별도 이벤트 버퍼, bubble 상한/만료, mutation 재전송 금지.
- 제한: 실제 React 컴포넌트 mount·스크롤 anchor·echo timeout·pagehide 복귀와 동시 서버 이벤트 순서는 미실행. 서비스 테스트의 통과 여부도 판단하지 않음.
- 다음: B04 WebSocketConfig, study-status query/event, 채팅 저장/조회/after-commit 및 관련 테스트부터 확인. owner-offline/재생 경로는 B06으로 분리한다.

### CP-06 — B04 부분 검토 저장 / #20 추가

- 본문 확인: realtime/config/WebSocketConfig; security/StudyRoomAuthorizationService·StompInboundGuard; chat의 controller 2개·service 2개·dto 3개·domain/StudyRoomChatMessage·repository/StudyRoomChatMessageRepository·event 2개; studystatus의 controller·service·dto 3개·event 2개; presence/service/StudyRoomPresenceRegistry·listener/StudyRoomPresenceEventListener·controller/StudyRoomPresenceController; listener/StudyRoomRosterChangedEventListener. 공통 경로는 backend/src/main/java/com/notgae/backend/이다.
- 테스트 본문: realtime/chat/service/StudyRoomChatServiceTest·StudyRoomChatQueryServiceTest, realtime/studystatus/service/RoomStudyStatusQueryServiceTest, realtime/presence/service/StudyRoomPresenceRegistryTest. backend/src/test/java/com/notgae/backend/ 기준.
- 부분 정독: StudyRoomStompNetworkIntegrationTest.java 966~1131의 공부 상태 전이·rollback·REST snapshot 세 테스트. 이 파일 다른 테스트/fixture 전체는 미완료.
- #20: 공부 상태 이벤트 역전 방어 부족. Spring 공식 순서 문서와 저장소 설정/클라이언트 로직 대조. 런타임 재현 없음. 상세 개선 방향·위험·테스트는 FINDINGS 참조.
- B04 전체 완료 표시 금지: 권한 회수·네트워크 경합과 DB 통합 테스트 전체가 남았다. F04 지정 정적 범위는 완료지만 #20 실행 검증은 남음.
- **다음 첫 작업:** realtime/chat/StudyRoomChatPersistenceIntegrationTest.java·StudyRoomChatHistoryIntegrationTest.java부터 읽는다. 이어 security/StudyRoomAuthorizationServiceTest.java·StompInboundGuardTest.java, session/WebSocketSessionRegistry 및 관련 테스트, listener 회수/roster 테스트, StudyRoomAccessRevocationIntegrationTest·StudyRoomModerationStompIntegrationTest 및 StompNetworkIntegrationTest 잔여를 대조한다. owner 연결/grace coordinator는 B06에서 확인한다.
- 다음 순서: B04 잔여 → F05/B05/B06 → B01/B02 잔여 → X01/X02/T01. 신규 발견이 없더라도 읽은 파일·남은 검증을 매 체크포인트에 명시한다.
- 이번 실행: 소스·테스트 실행 없음. 외부 스크립트·훅 실행 없음. 감사 문서 두 개만 갱신, 소스/테스트/설정/브랜치 변경·커밋·push 없음.

### CP-07 — B04 채팅·인가·세션 회수 지정 정적 범위 완료 (2026-11-12)

- 재개 확인: CP-06 기록을 읽고 기존 source-inventory의 404개 파일 해시 변경 0개 확인. HEAD/브랜치 동일. 작업 트리는 감사 문서 두 개만 미추적이며 기존 코드 수정 없음.
- 신규 프로덕션 정독(backend/src/main/java/com/notgae/backend 기준): realtime/session/WebSocketSessionRegistry.java; realtime/listener/WebSocketSessionEventListener.java·StudyRoomAccessRevokedListener.java; realtime/presence/dto/StudyRoomPresenceResponse.java; realtime/event/StudyRoomAccessRevokedEvent.java·StudyRoomRosterChangedEvent.java; studyroom/service/StudyRoomMemberQueryService.java·controller/StudyRoomMemberQueryController.java·dto/StudyRoomMembersResponse.java·repository/StudyRoomMemberRepository.java. CP-06 guard·조회·이벤트 로직을 함께 대조했다.
- 테스트 전체 본문(backend/src/test/java/com/notgae/backend 기준): realtime/chat/StudyRoomChatPersistenceIntegrationTest.java·StudyRoomChatHistoryIntegrationTest.java; realtime/security/StudyRoomAuthorizationServiceTest.java·StompInboundGuardTest.java; realtime/session/WebSocketSessionRegistryTest.java; realtime/listener/StudyRoomRosterChangedEventListenerTest.java; realtime/StudyRoomAccessRevocationIntegrationTest.java·StudyRoomModerationStompIntegrationTest.java; studyroom/service/StudyRoomMemberQueryServiceTest.java.
- StudyRoomStompNetworkIntegrationTest.java: 이번에 1~965행(설정·세션 fixture·인가·채팅 DB/rollback·presence)과 2329~2599행(채팅·presence·공부 상태 probe/helper·close) 정독. CP-06의 966~1131행과 연결했다. 1132~2328행 및 2600행 이후는 B02/B05/B06의 private room·playlist·playback·owner 관련 검토로 명시적으로 이관하며 파일 전체 완료로 표시하지 않는다.
- 확인된 검증 의미: PostgreSQL 저장·cursor 페이지, 비가입 접근 차단, after-commit 회수와 rollback 보존, 강퇴/밴의 기존 다중 탭 종료·재구독 거부·재가입 정책, ban/leave 및 kick/ban 동시성, roster 한 번 발행, 타 회원 연결 유지. 테스트 본문 분석일 뿐 실제 통과 판정 없음.
- 새 결함 확정 없음. #1은 강퇴 네트워크 테스트도 segment/통계 합계를 확인하지 않는다는 근거 보강. #2는 방 소속 회수 테스트와 HTTP 세션 종료 테스트를 구별. #13의 축약 전 guard 테스트 확대 필요성 보강. #20 미실행 상태 유지.
- 유지: 실제 COMMIT을 위한 비트랜잭션 테스트 fixture, probe MESSAGE로 구독 준비 확인, 제한 시간·실패 전파, AFTER_COMMIT, 회원→방 잠금, 회원 프로필 DTO 최소 필드 및 fetch join/EntityGraph. 단순히 길다는 이유로 테스트를 제거하지 않는다.
- **다음 첫 작업:** F05에서 frontend/src/components/RoomPlayback.tsx·RoomPlaylist.tsx, services/youtubePlayer.ts·roomPlayback.ts·roomAutoPlayback.ts·roomAutoPlaybackControls.ts·roomPlaylist.ts·roomPlaylistQueuePolicy.ts를 읽는다. 대응하는 youtubePlayer/roomPlayback/roomAutoPlayback/roomAutoPlaybackControls/roomAutoPlaybackStomp/roomPlaylist/roomPlaylistQueuePolicy 테스트와 대조하고, CP-05에서 확인한 createChat·RoomChat 연결부를 재사용한다.
- 이후: B05/B06에서 위 이관한 네트워크 테스트 및 owner-offline registry/grace coordinator를 확인 → B01/B02 잔여 → X01/X02/T01 잔여. 남은 실행 검증은 별도 목록으로 유지한다.
- 실행/변경: 서버·DB·테스트·외부 스킬 스크립트·훅 실행 없음. 보고서 두 개만 갱신. 소스·테스트·설정·AGENTS.md·Git 브랜치 변경, 커밋/push 없음.

### CP-08 — F05 영상 플레이어·재생목록 지정 정적 범위 완료 (2026-11-12)

- 재개 확인: CP-07과 누적 발견을 기준으로 404개 파일 SHA256 변경 없음 확인. 기존 분석을 재사용했다. 이번 범위의 새 확정 결함은 없으며 누적 20개 모두 미수정이다.
- 프로덕션 전체 본문(frontend/src 기준): components/RoomPlayback.tsx·RoomPlaylist.tsx·YouTubeWatchPlayer.tsx; services/youtubePlayer.ts·playbackClock.ts·roomPlayback.ts·roomAutoPlayback.ts·roomAutoPlaybackControls.ts·roomPlaylist.ts·roomPlaylistQueuePolicy.ts. CP-05의 RoomChat/createChat 연결·재연결 처리를 함께 대조했다.
- 테스트 전체 본문(frontend/tests 기준): youtubePlayer.test.mjs·roomPlayback.test.mjs·roomAutoPlayback.test.mjs·roomAutoPlaybackControls.test.mjs·roomAutoPlaybackStomp.test.mjs·roomPlaylist.test.mjs·roomPlaylistQueuePolicy.test.mjs. 모두 읽기만 했으며 실행하지 않았다.
- 확인: 플레이어 adapter의 브라우저 오류/ENDED는 서버 skip으로 변환하지 않는다. paused cue·늦은 PLAYING 방어·드리프트 보정 cooldown·로컬 mute/volume·dispose, 단일 API loader promise, monotonic clock과 capped RTT를 확인했다. React wrapper의 ready timeout·visibility listener·주기 동기화·타이머/DOM/player 정리도 읽었다.
- API/상태: 수동 재생 revision 및 자동재생의 두 revision 전달, 명령 중복 방지, 409 후 조회와 명령 재전송 금지, 단일 조회와 pending 재조회, 낮은 revision/오래된 응답 차단, 401/403 상태 제거를 확인했다. playlist 이벤트는 REST 재조회 알림이며 payload로 목록을 직접 덮어쓰지 않는다.
- UI 보호: 방/재생 상태와 current item/video/revision이 맞지 않으면 목록 변경을 막는다. 재생·일시정지 중 current item 삭제/자리 이동을 막고 reorder에는 모든 ID를 보낸다. 삭제 확인 시 최신 정책을 다시 확인하며 skip은 공유 자동재생 명령을 사용한다.
- 한계: adapter/controller mock 테스트는 실제 YouTube iframe·브라우저 자동재생 정책이나 React effect 실행 증거가 아니다. roomPlaylistQueuePolicy의 UI 소스 정규식 검사는 실제 클릭/삭제 dialog 경합을 재현하지 않는다. API loader 실패/timeout·재시도 및 unmount 경합도 실제 브라우저에서 미검증이다. 별도 브라우저 도구/스크립트의 상세 감사는 X02/T01에 남긴다.
- **다음 첫 작업:** B05의 backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java·StudyRoomVideoRequestPolicy.java·StudyRoomVideoRequestLimiter.java와 youtube/YoutubeVideoMetadataClient.java·YoutubeDataApiConfig.java·ValidatedYoutubeVideo.java를 읽고 대응 parser/policy/metadata 테스트를 대조한다. 이어 StudyRoomPlaylistService·StudyRoomPlaylistAddTxService·StudyRoomPlaylistFinishService, domain/DTO/controller/repository 및 playlist 단위·HTTP·동시성·persistence 테스트, V7/V9/V10/V12 migration을 확인한다. 검토 시작 시 진행 중 범위를 먼저 기록한다.
- 이후 B06의 자동재생·owner/grace·복구와 CP-07에서 이관한 네트워크 테스트 잔여 → B01/B02 → X01/X02/T01. F05 완료는 B05/B06 서버 안전성 또는 전체 감사 완료를 뜻하지 않는다.
- 실행/변경: 서버·DB·테스트·외부 스크립트·훅 실행 없음. 보고서 두 개만 갱신. 소스·테스트·설정·AGENTS.md·Git 브랜치 수정, 커밋/push 없음.

### CP-09 작업 시작 — B05 진행 중

- CP-08 기록과 현재 404개 파일 해시 일치, HEAD/브랜치 동일 확인. 현재 B05 parser·policy·limiter·metadata 6개 파일을 읽었으며 테스트/트랜잭션 호출부 대조 중이다. B05 완료 아님.

### CP-09 — B05 등록 정책·메타데이터 부분 검토 저장 (2026-11-12)

- 위 작업 시작 기록의 진행분을 저장했다. 기존 404개 파일 해시 변경 없음, HEAD/브랜치 동일. B05 전체 완료 아님.
- 전체 본문 확인(backend/src/main/java/com/notgae/backend/studyroom 기준): service/YoutubeVideoIdParser.java·StudyRoomVideoRequestPolicy.java·StudyRoomVideoRequestLimiter.java·StudyRoomPlaylistAddTxService.java·StudyRoomPlaylistService.java·StudyRoomPlaylistFinishService.java; youtube/YoutubeVideoMetadataClient.java·YoutubeDataApiConfig.java·ValidatedYoutubeVideo.java. FinishService는 호출 대상 domain/테스트 대조가 남아 있으므로 B06 완료로 세지 않는다.
- 테스트 전체 본문(backend/src/test/java/com/notgae/backend/studyroom 기준): service/YoutubeVideoIdParserTest.java·StudyRoomVideoRequestPolicyTest.java·StudyRoomPlaylistAddTxServiceTest.java; youtube/YoutubeVideoMetadataClientTest.java. 출력에서 생략된 AddTxServiceTest 마지막 부분은 386행 이후를 별도로 읽어 보완했다.
- 부분 본문: service/StudyRoomPlaylistServiceTest.java 1~190행의 fixture·등록 호출 순서·사전 거부·외부 API 실패·metadata ID 불일치. 191행 이후는 미완료. StudyRoomPlaylistConcurrencyIntegrationTest.java는 테스트 이름/위치 검색만 했으므로 정독 완료 아님.
- migration: V10__create_video_request_cooldowns.sql 전체 확인. 방/회원 FK와 복합 PK, 삭제 cascade를 확인했다. V7/V9/V12 및 다른 migration은 이번 범위에서 정독하지 않았다.
- 보존: 외부 요청은 NOT_SUPPORTED, 사전/최종 검증은 별도 Bean의 트랜잭션 경계; 최종 방 잠금 이후 Clock 확정; 저장·cooldown 기록·이벤트 발행 순서, cooldown GREATEST, sort_order overflow 차단. preflight와 최종 검증은 삭제할 중복이 아니다.
- 테스트 의미: Mockito의 cooldown 기록 실패 시 이벤트 미발행 검사는 DB rollback 증거가 아니다. metadata 테스트는 MockRestServiceServer를 사용하며 실제 API/timeout 실행 증거가 아니다. public/private 긴 영상 허용은 테스트에 명시된 계약이므로 길이 제한 없음 자체를 버그로 분류하지 않았다.
- 새 확정 결함 없음. 기존 20개 유지. 후속 조사 후보: 성공한 등록에만 cooldown이 기록되므로 실패 요청 반복/동시 preflight가 외부 API 호출량 제한을 받는지 배포 프록시·컨트롤러·통합 테스트까지 대조한다. 아직 독립 결함으로 확정하지 않았다.
- **다음 첫 작업:** StudyRoomPlaylistConcurrencyIntegrationTest.java 전체를 읽어 잠금·등록/설정 변경 경합·rollback/cooldown/after-commit을 대조한다. 이어 StudyRoomPlaylistServiceTest.java 191행 이후 및 StudyRoomPlaylistFinishServiceTest.java, domain/StudyRoomPlaylistItem.java·StudyRoomPlaylistHistory.java와 history 테스트, DTO/controller/repository 및 HTTP/persistence 테스트를 읽는다. V7/V9/V12, CP-07 네트워크 잔여와 B06 연계는 계속 남아 있다.
- 실행 없음. 보고서 두 개만 작성했으며 소스·테스트·설정·AGENTS.md·브랜치 변경, 커밋/push, 외부 스크립트·훅 실행 없음.

### CP-10 작업 시작 — B05 잔여 검토 중

- CP-09 재개 확인: 404개 파일 해시 변경 없음, HEAD/브랜치 동일, 감사 문서 두 개만 미추적. ConcurrencyIntegrationTest 전체 본문 확인; 서비스 잔여·domain·persistence 대조 진행 중. 테스트 실행 없음.

### CP-10 — B05 동시성·도메인·제약 부분 검토 저장 (2026-11-12)

- CP-09의 404개 파일 해시 일치, HEAD/브랜치 동일 확인. 기존 분석 재사용. B05 전체 완료 아님.
- 테스트 전체 본문(backend/src/test/java/com/notgae/backend/studyroom 기준): service/StudyRoomPlaylistConcurrencyIntegrationTest.java·StudyRoomPlaylistFinishServiceTest.java; repository/StudyRoomPlaylistItemRepositoryIntegrationTest.java; domain/StudyRoomPlaylistHistoryTest.java. service/StudyRoomPlaylistServiceTest.java 191행 이후를 읽어 CP-09의 1~190행과 합쳐 전체 본문 확인을 마쳤다.
- 프로덕션 전체 본문(backend/src/main/java/com/notgae/backend/studyroom 기준): domain/StudyRoomPlaylistItem.java·StudyRoomPlaylistHistory.java; dto/StudyRoomPlaylistDtos.java; controller/StudyRoomPlaylistController.java; repository/StudyRoomPlaylistItemRepository.java·StudyRoomPlaylistHistoryRepository.java. CP-09의 서비스 흐름과 대조했다. StudyRoom 전체 도메인/자동재생 경로는 B06에 남는다.
- migration 전체: V7__create_study_room_playlist.sql·V9__study_room_video_queue.sql·V12__cancel_playlist_on_room_close.sql. V12는 첫 출력 생략 구간을 별도 읽어 보완했다. CP-09의 V10과 연결했다.
- 확인: 다른 회원의 동시 영상 등록, 동일 영상 한 건만 성공, watch OFF와 등록 직렬화, 삭제와 전체 ID 재정렬 경합, 등록 rollback 시 영상/cooldown/메시지 부재, 설정 rollback 및 commit 알림 테스트가 있다. 자동재생 동일 두 revision 요청 중 한 건 성공·manual seek 거부·늦은 가입 조회도 해당 테스트 파일에 포함돼 있다. 서버 네트워크 전체 검증은 아니며 SimpMessagingTemplate과 YouTube client는 mock이다.
- 종료/이력 검증: stale revision 무시/409 구별, PAUSED 자동 완료 금지, 이력 생성·FK 해제·활성 항목 삭제·revision 및 이벤트, 실패 사유·미저장 원본·시간 역행 방어를 테스트 본문과 대조했다. 실제 DB 종료 rollback/실패 주입 검증은 남아 있다.
- 제약 보존: 재정렬용 DEFERRABLE UNIQUE, 방별 PLAYING partial unique, FIFO index, 현재 playback_item FK, original_item_id UNIQUE와 종료 이력 제약. DTO는 필요한 ID만 사용하므로 LAZY 연관 자체만으로 N+1을 확정하지 않는다. 쿼리 실행 횟수는 측정하지 않았다.
- 새 확정 결함 없음. 20개 유지. Unicode 길이 단위 불일치는 코드상 확인했으나 실제 외부 응답의 도달 가능성 미검증으로 별도 후보 기록. CP-09 외부 API 요청량 후보 역시 미해결이다.
- **다음 첫 작업:** repository/StudyRoomPlaylistPersistenceIntegrationTest.java 전체 → controller/StudyRoomPlaylistControllerTest.java·StudyRoomPlaylistHttpIntegrationTest.java 전체. 위 테스트를 먼저 읽고 CP-09 외부 요청량 후보를 frontend/nginx.conf·배포/필터 경로와 대조한다. Unicode 후보는 외부 API의 실제 허용 길이/샘플 확인 전 확정 결함으로 승격하지 않는다.
- 이후: CP-07에서 남긴 StudyRoomStompNetworkIntegrationTest.java 1132~2328행 및 2600행 이후 중 playlist 부분과 B06 재생/owner 부분을 구분해 확인한다. B06 관련 StudyRoom 도메인·queue/auto service·scheduler·recovery는 미완료 유지.
- 서버/DB/테스트 실행 및 외부 스크립트·훅 실행 없음. 감사 문서 두 개만 갱신. 소스·테스트·설정·AGENTS.md·브랜치 변경, 커밋/push 없음.

### CP-11 작업 시작 — B05 HTTP·persistence 검토 중

- CP-10 기록과 현재 404개 파일 해시 일치, HEAD/브랜치 동일. persistence 테스트 본문 대조 중이며 생략 출력은 별도 확인한다. 테스트 실행 없음.

### CP-11 — B05 HTTP·persistence·알림 지정 정적 범위 완료 (2026-11-12)

- 재개 확인: CP-10 기록과 404개 파일 해시 일치, HEAD/브랜치 동일. 기존 정독 결과 재사용. 전체 감사 완료 아님.
- 테스트 전체 본문(backend/src/test/java/com/notgae/backend/studyroom 기준): repository/StudyRoomPlaylistPersistenceIntegrationTest.java; controller/StudyRoomPlaylistControllerTest.java·StudyRoomPlaylistHttpIntegrationTest.java. persistence 출력 생략 구간은 266~375행 별도 조회로 보완했다. 실행하지 않았다.
- 추가 본문: backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java; config/SecurityConfig.java; studyroom/filter/StudyRoomRecoveryGateFilter.java; frontend/nginx.conf·docker-compose.yml. 후자의 설정은 외부 호출 제한 경로 대조 목적으로 확인했으며 X01 전체 완료로 세지 않는다.
- 네트워크 테스트 부분: backend/src/test/java/com/notgae/backend/realtime/StudyRoomStompNetworkIntegrationTest.java 1212~1403행(playlist/watch 알림·비가입 구독 거부·auto-playback 구독), 2600행~끝(playlist probe helper). 1132~1211행은 B02 private-room, 1404~2328행은 B06 재생·접근 회수·owner/helper에 남긴다. 기존 CP-06/07의 완료 구간과 합쳐도 아직 파일 전체 완료 아님.
- persistence 확인: FIFO/활성 개수, PLAYING partial unique 위반 rollback, original item 이력 유일성, 이력 저장·FK 해제·항목 삭제 및 동일 영상 재신청, metadata 호출 시 트랜잭션 부재, 성공 항목/cooldown 저장, upstream 실패 시 저장 없음, public 회원 3개 제한, 성공 후 30초 제한, 동일 회원 동시 등록 한 건 성공. 종료 이력 테스트는 repository를 직접 조합하므로 실제 FinishService 전체 rollback 검증으로 확대하지 않는다.
- HTTP 확인: 실제 random-port 서버/쿠키와 PostgreSQL fixture의 OFF 등록 거부, 비가입 조회/등록 거부, 소유자·신청자 삭제/재정렬 권한, 중복/잘못된 URL, 201/204/200 계약. OAuth/YouTube 자체는 실제 연동 검증이 아니며 테스트 세션 endpoint는 테스트 설정이다. 무인증 검증도 모든 메서드 전수 행렬로 세지 않는다.
- #21 추가: 성공 cooldown은 실패한 metadata 조회 반복을 제한하지 않는다. 저장소의 프록시/필터 경로와 호출 순서상 확인; 실제 외부 호출량/운영 설정은 미검증. 기존 Unicode 후보는 도달 가능성 미확인 상태로 유지한다.
- **다음 첫 작업:** B06에서 StudyRoom.java의 playback/queue/auto 전이와 StudyRoomPlaybackService·StudyRoomQueuePlaybackService·StudyRoomAutoPlaybackControlService·StudyRoomAutoPlaybackTxService의 호출 관계부터 읽는다. 이어 completion scheduler/scan·recovery·owner registry/grace coordinator와 관련 테스트를 연결한다. CP-09/10에서 읽은 FinishService·테스트는 재사용하되 실제 종료 실패/rollback 통합 테스트를 추가 대조한다.
- 남은 범위: B06 → B01/B02 → X01/X02/T01. B05의 지정 정적 완료는 실제 DB/HTTP/STOMP 실행 완료가 아니며 #21 및 Unicode 후보 확인을 별도 유지한다.
- 실행/변경: 테스트·서버·DB·외부 API·스크립트·훅 실행 없음. 감사 문서 두 개만 갱신. 소스·테스트·설정·AGENTS.md·Git 브랜치 수정, 커밋/push 없음.

### CP-12 작업 시작 — B06 / 최대 5시간 연속 감사

- 시작 2026-11-12 09:00:47 UTC (18:00:47 KST), 작업 상한 14:00:47 UTC (23:00:47 KST). CP-11 기록과 404개 파일 해시 일치, HEAD/브랜치 동일. 단위별 체크포인트를 저장하며 B06부터 진행한다. 테스트 실행·소스 변경 없음.

### CP-12 — B06 프로덕션 흐름·도메인·owner/recovery 단위 테스트 중간 저장

- 5시간 작업의 첫 저장. B06 전체 완료 아님. CP-11 소스 기준 유지.
- 전체 본문(main/java/com/notgae/backend 기준): studyroom/domain/StudyRoom.java·StudyRoomPlayback.java·StudyRoomPlaybackSnapshot.java; service/StudyRoomPlaybackService·StudyRoomQueuePlaybackService·StudyRoomAutoPlaybackControlService·StudyRoomAutoPlaybackTxService·StudyRoomIdleAutoPlaybackScanService·StudyRoomPlaybackCompletionScanService·StudyRoomOnlineQueuePlaybackService·StudyRoomOwnerOfflineTxService·StudyRoomStartupRecoveryRunner·StudyRoomStartupRecoveryTxService·StudyRoomRecoveryGate; scheduler/StudyRoomPlaybackCompletionScheduler; repository/StudyRoomRepository·StudyRoomStartupRecoveryScanRepository; controller/StudyRoomPlaybackController·StudyRoomAutoPlaybackController; dto/StudyRoomPlaybackRequests·StudyRoomAutoPlaybackResponse; realtime/presence/service/StudyRoomOwnerConnectionRegistry·StudyRoomOwnerOfflineGraceCoordinator; realtime/listener/StudyRoomOwnerStompConnectionListener·StudyRoomPlaybackChangedEventListener·StudyRoomAutoPlaybackSettingsEventListener; config/PlaylistSchedulingConfig·StudyRoomOwnerOfflineSchedulingConfig. 확장자는 모두 .java.
- 테스트 전체 본문(test/java/com/notgae/backend 기준): studyroom/domain/StudyRoomPlaybackTest·StudyRoomWatchPlaybackConsistencyTest·StudyRoomRestartRecoveryTest; realtime/presence/service/StudyRoomOwnerConnectionRegistryTest·StudyRoomOwnerOfflineGraceCoordinatorTest; realtime/listener/StudyRoomOwnerStompConnectionListenerTest; studyroom/service/StudyRoomStartupRecoveryTxServiceTest·StudyRoomOwnerOfflineTxServiceTest·StudyRoomOnlineQueuePlaybackServiceTest; studyroom/filter/StudyRoomRecoveryGateFilterTest. 모두 .java, 실행 없음.
- 보존: playback/auto 두 revision, current item과 수동 재생 분리, skip 이력 커밋과 다음 시작 분리, 스캔 cursor/최종 잠금 재검증, generation 취소/재검사, 재접속과 DB 커밋의 직렬화, 복구 시 persisted anchor 위치 동결, 복구 실패 시 ready gate 미개방. #6 전역 registry 잠금 판단 유지.
- 다음: playback/auto/queue 서비스·scheduler 단위 테스트와 controller/repository/HTTP/event/interop 통합 테스트, owner 네트워크 테스트 및 StompNetwork 잔여. B06 정독 범위 완료로 표시하지 않는다.
- 조사 후보: 마지막 disconnect 처리 중 findActiveOwnedRoomId DB 조회가 실패하면 registry는 이미 offline으로 바뀌고 중복 disconnect는 무시되므로 유예 예약 없이 남을 수 있다. 관련 네트워크·장애 테스트와 호출 경로를 대조한 뒤 확정 여부 판단.

### CP-13 — B06 지정 정적 범위 완료 / B01 진행 시작

- CP-12 프로덕션·단위 테스트 정독에 이어 아래 테스트 전체 본문을 확인했다. 출력 생략 구간은 별도 재조회했다. 실행하지 않았다.
- backend/src/test/java/com/notgae/backend 기준: studyroom/service/StudyRoomAutoPlaybackControlServiceTest·StudyRoomAutoPlaybackTxServiceTest·StudyRoomQueuePlaybackServiceTest·StudyRoomPlaybackServiceTest·StudyRoomPlaybackRevisionTest·StudyRoomPlaybackCompletionScanServiceTest·StudyRoomPlaybackServiceIntegrationTest·StudyRoomPlaybackEventIntegrationTest·StudyRoomQueueInteropIntegrationTest; studyroom/scheduler/StudyRoomPlaybackCompletionSchedulerTest; studyroom/repository/StudyRoomPlaybackRepositoryIntegrationTest; studyroom/controller/StudyRoomPlaybackControllerTest·StudyRoomAutoPlaybackRevisionIntegrationTest; realtime/StudyRoomOwnerOfflineNetworkIntegrationTest. 확장자는 모두 .java.
- realtime/StudyRoomStompNetworkIntegrationTest.java 잔여 1132~1211행 및 1404~2328행 확인. CP-06/07/11과 합쳐 파일 전체 정독 완료. private-room 사례는 서비스 호출 검증이며 실제 HTTP 비밀번호 전송 시험으로 확대하지 않는다.
- 실제 DB 테스트 본문에서 종료·폐쇄 이력, FK 해제, rollback 시 DB/이벤트 보존, 이력 INSERT 제약 실패, 동일 revision HTTP 경합, 재시작 복구 멱등성과 명시적 재개를 확인했다. 재시작 테스트는 recoverOne 직접 호출이며 프로세스 재기동 시험은 아니다. QueueInterop은 완료/idle SQL과 FIFO 다음 시작 및 offline 차단을 대조한다.
- 네트워크 테스트는 재연결 후 REST 복구, 강퇴/밴/폐쇄의 playback 구독·REST 회수, rollback 시 연결 유지, 다중 탭 마지막 종료, grace 내 재접속 및 grace 이후 pause를 다룬다. 브라우저·실제 YouTube 시험은 아니다.
- #22 확정 추가: 마지막 disconnect 직후 방 조회 실패 시 offline 예약 누락. 전체 main 호출 검색과 관련 테스트 본문에서 누락 예약을 복구하는 주기 경로를 찾지 못했다. 누적 22개, 수정 0개.
- 보존: 수동 play의 409 계약, 두 revision, registry generation, 잠금 내 online 재검사부터 DB 커밋까지의 직렬화, after-commit과 독립 다음 시작, 복구 gate. 테스트 이름·주석의 과거 403/삭제 설명보다 실제 409 assertion과 현재 서비스 계약을 우선했다.
- 다음 첫 작업 B01: auth/oauth2 전체·member 전체, GlobalExceptionHandler와 SecurityConfig를 인증 프론트·테스트에 연결한다. 이후 B02 → X01/X02/T01. 최대 5시간 연속 감사 진행 중이며 이 체크포인트에서 작업 종료하지 않는다.

### CP-14 — B01 지정 정적 범위 완료 / B02 시작

- auth/oauth2의 CustomOAuth2User·CustomOAuth2UserService, userinfo의 GoogleOAuth2UserInfo·NaverOAuth2UserInfo·OAuth2UserInfo·OAuth2UserInfoFactory 전체, member의 controller/domain/dto/repository/service 전체 9개 Java 파일을 정독했다. SecurityConfig·GlobalExceptionHandler·application.yml·frontend/services/auth.ts·tests/auth.test.mjs와 대조했다.
- 기존 #2 HTTP 세션과 socket 종료 분리, #3 CSRF, #7 최초 OAuth 회원 생성 경합, #9 빈 MemberCommandService 판단 유지. OAuth2UserInfo는 실제 두 provider의 외부 응답 차이를 캡슐화하므로 불필요한 인터페이스로 분류하지 않는다. MemberQueryService는 읽기 트랜잭션과 DTO 경계가 있어 단순 위임이라는 이유만으로 제거하지 않는다.
- backend 테스트 이름/본문 참조에서 실제 OAuthMemberService.getOrCreate·provider mapper 직접 테스트를 찾지 못했다. 대부분 CustomOAuth2User mock 또는 테스트 세션 직접 생성이다. frontend logout mock은 실제 서버 세션 만료·socket 종료 검증이 아니다. 테스트 부재는 실행 검증 완료로 표시하지 않는다.
- provider 값 누락·길이 경계는 DB NOT NULL/length에 의존한다. 선택 정보 거부 시 실제 upstream 응답 계약과 callback 오류 처리는 미검증 후보로 유지하며 인증 우회라고 단정하지 않는다. 실제 외부 OAuth를 호출하지 않았다.
- 다음 B02: StudyRoomService·StudyRoomModerationService·RoomJoinAttemptLimiter, DTO/controller/domain/repository, password 검증 및 방 관리/동시성/DB 제약 테스트 잔여. B03/B04/B06의 이미 읽은 교차 테스트는 재사용한다.

### CP-15 — B02 지정 정적 범위 완료 / X01 시작

- 소스 확인: 404개 기준 SHA256 변경 0개, HEAD·브랜치 동일. git status는 docs/audit 미추적만 확인. 보고서 두 개 이외 작성 없음.
- 전체 본문(main 패키지 기준): studyroom/service/StudyRoomService·StudyRoomModerationService·RoomJoinAttemptLimiter; controller/StudyRoomController·StudyRoomModerationController·StudyRoomBanController; domain/StudyRoomMember·StudyRoomBan; repository/StudyRoomBanRepository; dto/MyStudyRoomResponse·StudyRoomBanListResponse·StudyRoomCreateRequest·StudyRoomJoinRequest·StudyRoomPasswordChangeRequest·StudyRoomResponse·StudyRoomUpdateRequest·StudyRoomVisibilityChangeRequest. 모두 Java. StudyRoom·Room/MemberRepository는 CP-07/12를 재사용. RedisConfig 전체도 확인.
- 테스트 전체: studyroom/RoomPasswordEncoderTest; domain/StudyRoomVisibilityTest·StudyRoomWatchPolicyTest; service/RoomJoinAttemptLimiterTest·StudyRoomServiceTest(1081행 전체)·StudyRoomModerationServiceTest·StudyRoomConcurrencyIntegrationTest; repository/StudyRoomRepositoryIntegrationTest·StudyRoomMembershipConstraintIntegrationTest; controller/StudyRoomControllerTest·StudyRoomControllerExceptionTest·StudyRoomBanControllerTest. CP-07의 ModerationStomp/AccessRevocation 및 CP-13 playback event rollback 테스트와 연결.
- 보존: 대상 회원→방 잠금, 비밀번호 실패도 시도 횟수 소비, Redis Lua INCR/최초 EXPIRE 원자 경계, 실패 시 허용하지 않음, 원문 공백 유지·code point 최소 길이·UTF8 72바이트 상한, ban의 방별 범위, unban은 자동 재가입 아님, AFTER_COMMIT 소켓 회수. DTO @Valid와 서비스 보안/상태 검증은 동일 책임의 중복이 아니다.
- 실제 Redis 테스트는 찾지 못했다. RoomJoinAttemptLimiterTest는 RedisTemplate mock 반환 5/6/null만 확인하며 Lua 동시성·TTL/실제 장애는 미검증. RedisConfig.transactionAware는 보존. 메모리 cache를 사용하는 DB 통합 테스트로 Redis 장애/캐시 일관성까지 검증됐다고 할 수 없다.
- #1 재확인: 강퇴/밴 테스트는 accumulatedSeconds를 확인하지만 segment 집계와의 일치를 확인하지 않는다. 새 확정 번호 없음(22개 유지).
- 다음 X01: 모든 migration을 순서대로 대조하고 남은 config/빌드/Compose/nginx/환경예시·CI를 확인한다. 이후 X02 도구/스타일/정적 자원 및 T01 전수 파일 대조. 실행 없음.

### CP-16 — X01 설정·migration 지정 정적 범위 완료

- 전체 정독 추가: V1·V3·V4·V5·V6·V8·V11 SQL. CP-04의 V2, CP-09/10의 V7/V9/V10/V12와 합쳐 12 migration 전체 확인. 새 빈 DB 설치와 기존 데이터 변경의 차이, V3 중복 가입 fail-fast, 기존 비밀번호 기본 PUBLIC, 재생 상태/이력 CHECK를 대조했다. 실행/실제 DB 업그레이드 검증은 없음.
- 전체 본문: backend/build.gradle·settings.gradle·Dockerfile·gradle-wrapper.properties·.dockerignore·.gitignore·.gitattributes; frontend/package.json·Dockerfile·nginx.conf·vite.config.ts·tsconfig 3개·eslint.config.js·.dockerignore·.gitignore; docker-compose.yml·.env.example·.gitignore·docs/CONFIGURATION.md. 실제 .env 비밀값을 열거나 복제하지 않았다.
- Config 잔여 RoomPasswordConfig·TimeConfig·JpaAuditingConfig 및 BackendApplication·BaseTimeEntity 정독. 기존 CP의 Redis/Security/Playlist/Owner/WebSocket/YouTube Config와 연결. backend/post/domain/Post·repository/PostRepository, comment/domain/Comment도 정독해 누락 범위를 보완했다.
- package-lock.json은 JSON 구조·직접 의존성 일치·install-script 플래그 조사. 전이 패키지 소스 전체/현재 CVE/설치 후 해석 트리를 감사한 것은 아니다. npm/Gradle/Docker·wrapper JAR 실행 없음. 추적 .github CI 파일 없음 확인.
- #23 추가: 공용 Redis allkeys-lru에서 비밀번호 시도 키도 퇴거 가능. Redis 공식 eviction 문서 대조, 실제 부하 미실행. #4 로그 설정과 #11 의존성 중복 판단 유지. Jackson annotation import만을 근거로 databind 의존성을 즉시 삭제하자는 결론은 내리지 않았다.
- 완료 스케줄러·owner grace·startup recovery 플래그는 기본 false이며 운영 override 필요성이 기존 CONFIGURATION에 명시돼 있다. 실제 환경 설정을 확인하지 않아 운영에서 안전장치가 꺼져 있다고 단정하지 않는다. .env.example에 해당 플래그/YouTube 키가 없는 점은 문서 보완 후보다.
- Post/Comment는 현재 API 호출이 없지만 JPA entity scan·FK·DDL validate와 PostRepository Spring proxy라는 런타임 참조가 있다. 미사용 검색 결과만으로 entity/테이블 삭제 제안하지 않는다.
- 다음 X02: scripts/readme 도구, 로컬 verify 스크립트, frontend preview/browser fixture, CSS와 정적 asset. T01에서 전체 74 backend/30 frontend 테스트 파일 대비 읽은 범위를 마지막 대조한다.

### CP-17 — X02 도구·스타일·정적 자원 지정 정적 범위 완료

- 사용자 재개 요청 시 CP-16 두 기록 재독 및 404개 해시 변경 0개·HEAD/브랜치 동일·보고서 두 개만 미추적 확인. CP-16 lockfile JSON은 빈 이름 키 때문에 첫 파싱이 실패했고 -AsHashtable로 재조회해 구조/직접 의존성/설치 스크립트 플래그 확인을 완료했다.
- 전체 본문: scripts/readme/JavaCatalog.java·generate.mjs·verify.mjs, StudyCaffe_8-6_2-6_local_verify.ps1; frontend/tests/room-policy-preview.mjs·statistics-preview.mjs·stomp-fixture.mjs·room-uiux-browser.mjs. 읽기만 했고 실행하지 않았다.
- 도구 경계: JavaCatalog는 Java AST parse(-proc:none) 후 지정 출력 파일 작성; generate는 local TypeScript와 임시 Java catalog를 읽어 docs/reference를 덮어쓴다. verify는 생성 기록과 링크/파일 존재를 대조하며 앱 동작을 검증하지 않는다. local_verify는 npm ci/test/lint/build 및 exports 로그를 작성하므로 이번 읽기 전용 감사에서 실행할 대상이 아니다.
- preview는 loopback에만 listen하고 실제 백엔드/DB로 프록시하지 않는다. browser 도구는 환경변수의 Playwright 모듈을 import하고 Chrome/자식 서버를 실행하며 exports에 결과·스크린샷을 쓴다. 기존 QA 결과를 현재 통과로 간주하지 않는다. preview 계약은 일부 과거 수동 재생/삭제 정책이므로 현재 서버 회귀 시험과 구별한다.
- 전체 스타일: frontend/src/index.css·App.css·components/ParticipantGrid.css·RoomPlaylist.css·YouTubeWatchPlayer.css. 긴 한 줄 출력은 규칙별 분리 조회로 보완했다. focus-visible, 44px 버튼, reduced-motion, min-width/overflow, 화면 폭별 cascade와 실제 import 경로를 확인. 실제 렌더/키보드/명암비 시험은 없음.
- 추가 UI 전체: main.tsx·features/theme/ThemeProvider.tsx·ThemeToggle.tsx·context.ts·components/RoomError.tsx·RoomVisibilityBadge.tsx·LoginButton.tsx, frontend/index.html. SVG는 실행 요소/외부 참조·import 여부 중심 조사이며 그래픽 path 좌표 전수 의미 검증은 아님. favicon 사용, react/vite 예제 SVG는 앱 import가 검색되지 않음. 이미지 QA 산출물은 과거 증거이며 전수 시각 검증 제외.
- 다음 T01: 기존 기록과 backend 74개/frontend 30개 테스트 목록 대조. BackendApplicationTests.java 전체를 읽었으며 contextLoads는 프로세스/Redis/외부 OAuth 검증이 아님. enum/event record 잔여 및 공식 upstream 문서를 통한 미확정 후보 보강 후 최종 상태를 정리한다.

### CP-18 — T01 목록 대조 및 정적 리뷰 마감

- 2026-11-12 기준 backend/src/test 74개와 frontend/tests 30개 파일을 기존 체크포인트의 실제 열람 목록과 대조했다. 이름 누락 0개. frontend 30개는 자동 테스트 26개와 CP-17의 preview/browser/fixture 도구 4개로 구분한다. 파일명 일치 자체를 본문 검토 증거로 쓰지 않고 CP-01~17의 본문 열람 기록과 함께 판단했다.
- BackendApplicationTests.java 전체 본문 확인: PostgreSQL container 기반 contextLoads이며 Redis·OAuth 실제 연동 또는 운영 recovery 실행을 검증하는 테스트가 아니다. 테스트 실행 없음.
- 잔여 선언 본문 확인: realtime/event의 StudyRoomAutoPlaybackSettingsChangedEvent·StudyRoomOwnerConnectionChangedEvent·StudyRoomPlaylistChangedEvent·StudyRoomWatchSettingsChangedEvent; studyroom/domain의 StudyRoomPlaybackStatus·StudyRoomQueueFinalStatus·StudyRoomQueueStatus·StudyRoomStatus·StudyRoomPlaybackStopReason·StudyRoomVisibility; repository/projection/RoomMemberCount; global/exception/ErrorCode·BusinessException. 기존 서비스·이벤트 발행/소비·DB 제약 검토와 연결했다. scripts/readme/.gitignore도 확인했다.
- 최종 범위: B 6개 + F 5개 + X 2개 + T 1개 = 14개 정적 단위. 인벤토리는 backend main 164개(리소스 포함), backend test 74개, frontend src 68개(스타일/asset 포함), frontend tests 30개, 기타 68개다. 기타 문서·QA 이미지·wrapper 바이너리·lockfile의 모든 내용과 전이 의존성 소스는 전수 의미 검증 범위가 아니다. 과거 보고서의 부분 검토 한계는 해당 후속 CP에서 실제 보완한 범위만 해소했다.
- Unicode 후보 공식 계약 보강: YouTube videos.snippet.title은 최대 100 characters로 안내된다. 128개 emoji 제목 예시는 정상 upstream 제목을 가정한 재현 사례로 사용할 수 없다. channelTitle의 동일 길이 상한은 확인하지 못했으며 channels.brandingSettings.channel.title의 제한을 snippet.title에 전용하지 않는다. 확정 발견 번호 추가 없음. 근거 링크는 FINDINGS CP-18에 기록.
- 최종 소스 확인: 기준 404개 SHA256 불일치 0개, 추적 파일 404개, HEAD와 브랜치 동일. git status에는 감사 문서 두 개만 미추적이다. 소스·테스트·설정·브랜치 변경, 설치·외부 스크립트·훅·서버·테스트 실행, 커밋·push 없음.
- 시간 체크: 이 작업 시작 18:00:47 KST, 마지막 시각 확인 23:11:39 KST. 요청한 5시간 상한을 지난 것을 확인해 추가 분석을 종료하고 보고서 마감만 수행했다. 5시간 이내 종료했다고 기록하지 않는다.

### 다음 세션에서 할 일과 남은 검증

1. 먼저 두 문서의 CP-18 및 상단 상태를 읽고 동일 HEAD/브랜치와 404개 해시를 다시 대조한다. 변경된 기능만 재검토한다. 현재 지정 정적 범위의 미독 테스트를 찾아 처음부터 반복할 필요는 없다.
2. 23개 항목은 모두 미수정이다. 사용자가 승인한 항목을 정한 뒤에만 별도 브랜치에서 구현한다. 이번 읽기 전용 요청은 소스 수정·테스트 실행·외부 서비스 호출 승인이 아니다.
3. 우선 검증: #1 강퇴/밴의 segment·통계, #2 로그아웃/만료 후 실제 socket 회수, #3 CSRF와 운영 쿠키/도메인, #4 로그 민감정보. 다음 #21 실패 metadata 요청 제한, #22 최초 disconnect DB 장애 후 grace 복구, #23 Redis eviction과 시도 제한을 격리 환경에서 재현한다.
4. 기타 실행 잔여: 실제 DB 동시성/rollback/migration, Redis Lua·TTL·캐시 경합, React/브라우저 lifecycle·접근성·반응형, YouTube callback, 실제 OAuth 선택 정보 누락, 운영 feature flag/TLS/프록시, 의존성 해석·최신 취약점. 각 발견의 필요한 테스트를 사용하며 정적 검토만으로 통과 표시하지 않는다.
5. Unicode channelTitle 경계·OAuth 누락 응답은 미확정 후보다. 외부 계약과 실제 응답 증거가 확보되기 전 확정 결함으로 승격하지 않는다. CSS 및 과거 preview 계약 정리는 운영 결함 23개와 별도 보완 후보로 유지한다.

### CP-19 — 재개 일치 확인 및 OAuth 외부 계약 조사

- 두 문서 상단·CP-18·남은 작업을 재독하고 설치된 Ponytail 지침을 적용했다. 기준 404개 SHA256 변경 0개, 추적 파일 404개, 동일 HEAD 897f9a0706ab1a643da4c004b304ff8b1e82bdff 및 integration/studycaffe-history-cleanup. 기존 14개 정적 단위의 완료 상태를 재사용한다.
- 미완료 후보 중 OAuth 정보 누락을 진행했다. CustomOAuth2UserService·GoogleOAuth2UserInfo·NaverOAuth2UserInfo·OAuthMemberService·Member·SecurityConfig 본문, V1 회원 DDL 및 application.yml scope를 재대조했다. 관련 직접 테스트 이름 참조도 재검색했다. 외부 스크립트나 앱/테스트는 실행하지 않았다.
- Naver 공식 가이드의 선택 정보 미제공 계약을 확인해 #24 추가. 신규 가입뿐 아니라 기존 회원 프로필 갱신도 null을 대입하는 조건부 실패 경로다. 운영 콘솔 설정·실제 callback 결과는 미검증. Google ID token 설명을 UserInfo 보장으로 혼용하지 않는다.
- 다음 작업: 실제 실행이 필요한 #1~4/#21~24 검증은 별도 환경과 범위로 진행한다. 읽기 전용 후속은 Google UserInfo 필드 계약·YouTube channelTitle 경계 등 남은 후보만 대상으로 하며, 근거가 없으면 결함 수를 늘리지 않는다. 의존성 최신 취약점·운영 배포 설정 확인도 미완료 상태다. 소스 리팩터링은 승인된 항목만 별도 브랜치에서 수행할 후속 작업이다.
- 최신 합계 24개, 수정 0개. CP-18의 23개 및 OAuth 후보 유지 문구는 당시 상태이며 이 CP가 Naver 부분을 갱신한다. 보고서 두 개만 갱신했다.


### CP-20 — 잔여 후보 조사 완료 / 실행 및 외부 증거 대기

- 두 문서 CP-19 및 현재 상태 확인. 404개 SHA256 변경 0개, 추적 404개, HEAD/브랜치 동일. 14개 지정 정적 단위 완료 상태 유지. 새 결함 번호 없음(24개 유지).
- 재대조: YoutubeVideoMetadataClient 전체, StudyRoomPlaylistItem metadata 경계, YoutubeVideoMetadataClientTest 오류/정상 입력과 Unicode 관련 검색; GoogleOAuth2UserInfo 전체 및 application.yml provider/scope, backend/build.gradle·frontend/package.json. 실행 없음.
- 외부 공식 문서: OIDC Core UserInfo 5.3.2/Scope 5.4, Spring CommonOAuth2Provider main, Google OAuth2 v2 discovery, YouTube channels. #24 일반 UserInfo 누락 계약을 보강하되 라이브러리 main·다른 API 버전으로 실제 Google 응답을 단정하지 않았다. channelTitle 길이는 미확정 유지.
- 최신 재개 기준은 CP-20이다. CP-18의 23개 및 CP-19의 후보 조사 순서는 역사적 기록이다. 누적 24개 모두 미수정이며 소스·테스트·설정·브랜치·커밋/push 변경 없음. 보고서 두 개만 갱신.

### 현재 남은 작업과 재개 조건(CP-20 기준)

| 남은 작업 | 현재 상태 | 다음에 필요한 증거/환경 |
|---|---|---|
| #1~4, #21~24 우선 검증 및 다른 발견의 회귀 확인 | 실행 미검증 | 격리 PostgreSQL/Redis·HTTP/STOMP·브라우저와 항목별 테스트 계획. 소스 수정은 별도 승인 항목만 |
| Google UserInfo 누락·길이 | 공개 문서 조사 완료, 실제 응답 미확인 | 프로젝트가 실제 해석한 Spring 버전/ClientRegistration, 동의된 비식별 응답 fixture; 새 증거 없이 재검색 반복하지 않음 |
| YouTube channelTitle Unicode | 길이 단위 차이 확인, 정상 외부 입력 도달성 미확인 | 실제 허용 채널명 계약 또는 비식별 API fixture; 가상 128 emoji만으로 확정하지 않음 |
| 운영 TLS/프록시/쿠키·feature flag·OAuth 콘솔 | 운영 증거 미확인 | 비밀값을 제외한 실제 설정·배포 토폴로지 |
| 의존성 최신 취약점 및 해석 버전 | 미완료 | lockfile/해석된 의존성 목록과 공식 보안 권고 대조; 설치·외부 스캐너는 실행하지 않은 상태 |

- 일반 재개 요청 시 먼저 소스 차이를 확인한다. 같다면 기존 전체 리뷰를 다시 완료 처리하거나 미확정 후보를 새 결함으로 늘리지 않는다. 읽기 전용으로 남아 있는 독립 작업은 의존성 공식 보안 권고 대조이며, 실제 테스트/운영 확인은 별도 검증 단계다.


### CP-21 — 의존성 보안 권고 1차 / 신규 #25

- CP-20 진행/발견 기록 재독. 기준 404개 해시 변경 0개, 추적 404개, 동일 HEAD/브랜치. 설치된 Ponytail의 구체 사례·적용 조건 구분 원칙을 유지했다.
- 읽기: frontend package-lock의 버전/패키지 키, package.json, vite.config.ts, Dockerfile, docker-compose.yml, backend/build.gradle. 소스/스크립트의 host·custom middleware·SSR 및 backend DPoP/WebAuthn/분산 session 사용 여부 검색. 최초 검색이 node_modules까지 포함되어 중단한 뒤 src/tests/config/scripts로 범위를 좁혀 재검색했다. 의존성 코드 전수 분석으로 세지 않는다.
- 공식 권고 7개 대조 결과 및 URL은 FINDINGS CP-21 표에 기록. #25 Vite 8.2.2 영향 버전 추가: 네트워크에 노출한 dev server 조건이며 기본 nginx 운영 배포와 구별한다. 누적 25개, 수정 0개. npm/Gradle/install/audit scanner/PoC/테스트/서버 실행 없음.
- 의존성 검토는 일부 완료다. 다음 순서: (1) React Router 나머지 공식 권고의 영향 버전과 SPA 적용 여부, ws·STOMP·React/Bootstrap/Leaflet 직접 의존성 권고 (2) lock의 전이 패키지 (3) Boot 4.1.1 공식 BOM과 실제 해석 버전을 구분해 Spring 나머지·Tomcat/Jackson 등 대조. 컨테이너 tag는 실제 digest/version 증거 없이 패치 여부 확정하지 않는다.
- #25 수정은 별도 승인 단계이며 이번 요청으로 lockfile을 바꾸지 않았다. 기존 정적 기능 리뷰 14개 완료, 실행/운영 검증 미완료 유지. 재개 시 CP-21의 이미 대조한 권고를 재검색하기보다 나머지부터 진행한다.


### CP-22 — React Router·ws 개별 권고 대조 및 사용 경로

- CP-21의 진행/발견 기록을 읽고 기준 404개 SHA256 변경 0개·추적 파일 404개·HEAD 897f9a0706ab1a643da4c004b304ff8b1e82bdff·integration/studycaffe-history-cleanup 일치를 확인했다. 보고서 두 개 외 Git 변경 없음.
- lock 버전 재조회: react-router/react-router-dom 7.18.3, ws 8.22.0, @stomp/stompjs 7.5.0, bootstrap 5.3.8, leaflet 1.9.4. src/tests에서 createRoot·STOMP Client·Node ws 사용을 대조했다.
- 신규 개별 권고 13개(React Router 9, ws 4) 대조: 모두 저장소 버전은 명시 영향 범위 밖. FINDINGS CP-22에 URL·버전 범위 표 저장. CP-21 포함 개별 권고 누적 20개 대조. 이 숫자는 전체 의존성 완전성이나 취약점 개수가 아니다.
- React Router는 공식 목록 첫 화면 10개(CP-21의 jjmj 포함), ws는 조회된 공식 목록 4개 대조 완료. Bootstrap/Leaflet 공식 repository 목록 게시 없음 확인은 외부 DB 전수 확인과 구별. STOMP 목록 두 차례 timeout으로 미완료. 새로운 결함 없음, 누적 발견 25개 유지.
- 다음 미완료: React 핵심/RSC 공식 권고, STOMP 조회 실패 보완, Bootstrap/Leaflet 외부 공식 권고 교차 확인 → 나머지 npm 도구·전이 패키지 → backend Boot 4.1.1 BOM 및 실제 해석 버전 구분. CP-22 표의 13개를 반복 조사하지 않는다. 기존 테스트 실행·운영 설정 확인 잔여는 유지한다.
- 설치/스캐너/PoC/테스트 실행, 소스/lockfile/설정/브랜치 수정, 커밋/push 없음. 보고서 두 개만 갱신.


### CP-23 — React 공식 10개 권고 적용 범위 / 조회 실패 분리

- CP-22 두 문서 기록을 읽고 404개 SHA256 변경 0개·추적 404개·동일 HEAD/브랜치를 확인. source-inventory 및 기존 14개 기능 정적 완료 기록 재사용.
- lock react/react-dom 19.2.8 및 STOMP/Bootstrap/Leaflet 버전을 재조회. react-server-dom/next/remix/plugin-rsc 관련 lock 키 없음. React 공식 목록 10개 권고의 대상 패키지·버전 부분을 대조해 별도 RSC 패키지 대상임을 기록했다. 권고 URL은 FINDINGS CP-23에 모두 저장. CP-21~23 개별 권고 대조 누적 30개; 모두의 PoC/구현 소스를 정독하거나 실행한 수치가 아니다.
- React 신규 발견 없음. 버전 숫자 19.2.8만 비교해 RSC 취약점에 잘못 포함하지 않았다. 이전 배포/렌더링 경로 확인을 재사용했다. 누적 발견 25개·수정 0개.
- STOMP 공식 목록 timeout, 대체 공개 API 접근 불가. Bootstrap/Leaflet 추가 검색은 적용 가능한 공식 개별 권고 근거를 확보하지 못했다. 안전 판정/전수 완료로 처리하지 않는다. 같은 실패 URL을 매 세션 반복하는 대신 새로운 조회 경로 또는 공식 증거가 있을 때 보완한다.
- 다음 독립 작업: frontend/package-lock.json의 나머지 빌드 도구·전이 패키지 버전 목록부터 공식 권고 대조. 이후 backend Boot 4.1.1 BOM과 실제 해석 버전을 구분해 Spring/Tomcat/Jackson 등 검토. 이전 CP-21~23의 30개 권고는 중복 조사하지 않는다. 테스트 실행·운영 설정 확인은 별도 잔여 상태 유지.
- 소스/테스트/설정/lockfile/브랜치 변경 및 설치·외부 스크립트·스캐너·PoC 실행 없음. 보고서 두 개만 갱신.


### CP-24 — Babel/glob 전이 의존성 / 신규 #26

- CP-23 두 기록 재독. 기준 404개 SHA256 변경 0개, 추적 404개, HEAD 897f9a0706ab1a643da4c004b304ff8b1e82bdff 및 integration/studycaffe-history-cleanup 동일.
- lock의 빌드 도구/전이 버전 목록 열람. Babel 4개, minimatch 최근 4개, brace-expansion 최근 1개 공식 권고 대조. Rolldown 공식 목록 게시 없음 확인. 단순 검색 요약 또는 미열람 권고를 완료에 포함하지 않았다.
- #26 추가: minimatch 10.2.6 및 brace-expansion 5.0.9 영향 버전. lock의 ESLint/typescript-estree/config-array 연결과 eslint.config.js 고정 glob, 설치 패키지 버전, 제한된 Minimatch 호출부 검색 확인. 운영 외부 입력 도달성은 미확인으로 명시. 전체 node_modules 리뷰/실행이 아니다.
- 개별 권고 대조 누적 39개, 발견 26개·수정 0개. 설치·스캐너·PoC·lint/test/build 실행 없음. 보고서 두 개만 작성; source/lockfile/branch/commit/push 변경 없음.
- 다음 미완료: minimatch 공식 목록의 23c5-xmqv-rm74 / 7r86-cg39-jmmj / 3ppc-4f35-3m26, brace-expansion 목록의 6jwq 이외 8개부터 버전 대조. 이후 ESLint·ajv·flatted·json5·cross-spawn·semver·postcss 등 나머지 전이 의존성과 backend Boot BOM/해석 버전. CP-24에서 대조한 9개는 새 증거 없으면 반복하지 않는다. 운영/실행 검증 잔여 유지.


### CP-25 — 2026-11-13 / glob 권고 잔여 대조 완료

- CP-24 두 문서 읽고 기준 404개 SHA256 불일치 0개·추적 404개·HEAD 897f9a0706ab1a643da4c004b304ff8b1e82bdff 및 integration/studycaffe-history-cleanup 일치 확인. 감사 문서 두 개만 변경 상태다.
- minimatch 남은 3개와 brace-expansion 남은 8개 공식 권고를 대조했다. CP-24와 합쳐 당시 공식 목록 minimatch 7개·brace-expansion 9개 완료. URL·영향/수정 버전·lock 판정은 FINDINGS CP-25 표에 저장했다.
- brace-expansion 5.0.9에 추가로 적용되는 3개 권고는 기존 #26에 누적했다. 현재 고정 glob에서의 실제 악용 경로 미확인 상태 유지. 새 발견 번호 없음: 누적 26개, 수정 0개. 개별 권고 대조 누적 50개.
- 다음 미완료 첫 순서: ajv 6.15.0 / flatted 3.4.4 / json5 2.2.3 / cross-spawn 7.0.6 / semver 루트 6.3.1 및 중첩 버전 / postcss 8.5.26의 공식 권고·의존 경로 대조. 이후 ESLint/나머지 전이 패키지와 backend Boot BOM·실제 해석 버전. CP-24~25 glob 16개를 새 증거 없이 재조사하지 않는다.
- 구현 승인·설치·스캐너·PoC·테스트 실행 없음. 소스·테스트·lockfile·브랜치·커밋/push 변경 없음. 운영 검증 및 STOMP 공개 정보 조회 미완료 한계는 이전 CP와 같다.


### CP-26 — 2026-11-13 / JSON·프로세스·버전·CSS 전이 패키지 대조

- CP-25 진행/발견 기록과 현재 소스를 대조했다. 기준 404개 SHA256 불일치 0개, 추적 404개, HEAD `897f9a0706ab1a643da4c004b304ff8b1e82bdff`와 `integration/studycaffe-history-cleanup` 동일. 기존 정적 분석 재사용.
- `frontend/package-lock.json`에서 ajv 6.15.0, flatted 3.4.4, json5 2.2.3, cross-spawn 7.0.6, semver 루트 6.3.1 및 typescript-estree 중첩 7.8.5, postcss 8.5.26과 부모 의존 경로를 읽었다.
- 개별 공개 권고 11개를 대조했다. 모두 명시된 영향 버전 범위 밖이며 새 발견 번호는 없다. 누적 발견 26개·수정 0개, CP-21 이후 개별 권고 대조 누적 61개. 이는 전체 CVE 조사 완료나 실행 안전성 보증이 아니다. 근거와 일차 자료 확인 한계는 FINDINGS CP-26에 기록.
- 완료: 위 여섯 패키지에 대한 이번 11개 권고의 lock 버전 대조. 미완료: 해당 패키지의 다른 권고 전수성, 실제 설치/빌드 산출물 및 입력 경로의 동적 검증.
- 다음 독립 작업: lock의 ESLint/plugin-kit 및 glob-parent/picomatch/tinyglobby/nanoid/cookie/set-cookie-parser 등 잔여 패키지 존재·버전부터 확인하고 개별 권고 대조. 이어 backend Boot 4.1.1 BOM과 실제 해석 버전을 구분해 Spring/Tomcat/Jackson 등을 검토한다. 이미 기록한 61개 권고는 새 근거 없이 반복하지 않는다.
- 기존 14개 기능 지정 정적 범위 완료 유지. 실행/운영 환경 검증, STOMP 공개 정보 확보 등은 미완료 유지. 설치·외부 스크립트·훅·스캐너·PoC·테스트/서버 실행 없음. 보고서 두 개 외 소스·테스트·설정·lockfile·브랜치 변경, 커밋/push 없음.


### CP-27 — 2026-11-13 / lint·glob·cookie 전이 의존성 및 신규 #27

- CP-26 두 보고서를 읽고 기존 정적 기능 범위를 재사용했다. source-inventory 404개 SHA256 불일치 0개, 추적 404개, HEAD `897f9a0706ab1a643da4c004b304ff8b1e82bdff`, 브랜치 `integration/studycaffe-history-cleanup` 동일. 감사 문서 두 개 외 변경 없음.
- lock의 ESLint 10.9.0 / plugin-kit 0.7.2 / glob-parent 6.0.2 / picomatch 4.0.5 / tinyglobby 0.2.17 / nanoid 3.3.18 / cookie 1.1.1 / set-cookie-parser 2.7.2 및 부모 요구 범위를 확인했다. 목록 조회만 한 패키지는 권고 대조 완료로 세지 않았다.
- 공식 개별 권고 7개(plugin-kit 2, picomatch 2, nanoid 1, cookie 1, set-cookie-parser 1)를 읽고 버전/조건 대조. 누적 개별 권고 68개. plugin-kit의 옛 권고는 영향 범위 `*`와 수정 버전이 함께 적힌 메타데이터 한계를 보존했다.
- 신규 #27: set-cookie-parser 2.7.2 영향 버전. 로컬 패키지의 parseString/parse 본문과 React Router dist 호출 검색을 통해 속성 덮어쓰기 경로와 실제 소비 함수가 다름을 구별했다. React Router에서 확인한 소비는 splitCookiesString이며, 앱은 createBrowserRouter 및 nginx 정적 배포다. 현재 서비스의 악용 가능성/프로토타입 오염 재현을 확정하지 않았다. 누적 발견 27개, 수정 0개.
- 다음 작업: nanoid 나머지 4개 후보(2v37-7h3g-55p8, 28wg-ghj8-5hjv, mwcw-c2x4-8c55, qrpm-p2h7-hrv2)의 일차 자료 및 버전 대조; glob-parent 외부 권고, tinyglobby 목록 조회 실패, ESLint 자체와 잔여 전이 패키지. picomatch 공개 이슈 #234의 추가 수정 여부도 공식 확정 권고와 구별해 확인 필요. 이후 backend Boot 4.1.1 BOM과 실제 해석 버전 구분. 이미 대조한 68개는 새 증거 없이 반복하지 않는다.
- 지정 기능 정적 리뷰 14개 완료, 운영/실행/외부 의존성 전수 검증 미완료 유지. 소스·테스트·lockfile·설정·브랜치 수정 없음. 설치·외부 스크립트·훅·PoC·테스트·빌드 실행 및 커밋/push 없음.


### CP-28 — 2026-11-13 / nanoid·glob-parent 잔여 및 picomatch 추가 위험

- CP-27 두 기록 재독. 기준 404개 SHA256 불일치 0개, 동일 HEAD `897f9a0706ab1a643da4c004b304ff8b1e82bdff` 및 `integration/studycaffe-history-cleanup`. 문서 두 개 외 변경 없음. 기존 지정 기능 정적 리뷰 재사용.
- nanoid 3.3.18의 잔여 권고 4개와 glob-parent 6.0.2의 권고 2개 대조 완료: 명시 영향 범위 밖. 릴리스·PR·수정 커밋 일차 자료를 함께 읽었다. PostCSS의 nanoid/non-secure 소비는 고정 size 6임을 로컬 파일에서 확인했다.
- picomatch 공개 이슈 #234를 따라 CVE-2026-112366 / GHSA-fc5q-39xc-vjpf와 발행기관 VulnCheck 원문을 읽었다. 로컬 4.0.5 parse.js에서 단일 분기 검사 누락 및 extglobClose 경로 확인. 신규 #28에 버전/구현 근거, 운영 입력 도달성 미확인, 수정 릴리스 미확정 상태를 분리 기록했다. CP-27의 이전 두 권고 범위 밖이라는 결론은 그대로이나 picomatch 전체 안전을 뜻하지 않는다.
- 개별 권고 추가 7개, 누적 75개. 발견 28개·수정 0개. 공개 DB 범위 대조와 코드 읽기를 실행 재현으로 세지 않는다.
- ESLint 자체 공식 목록은 게시 없음 확인. tinyglobby 목록 재조회는 Cache miss로 실패; 안전 판정하지 않는다. 같은 URL 반복 대신 다른 일차 자료가 있을 때 보완한다.
- 다음 작업: #28 picomatch 수정 릴리스/관련 PR의 실제 병합·배포 여부 확인(임의로 4.0.8을 수정 버전으로 추정하지 않음), 나머지 npm 도구·전이 패키지 목록 정리, backend Boot 4.1.1 BOM과 실제 해석 버전 구분. 기존 75개 권고는 새 근거 없이 반복하지 않는다. tinyglobby/STOMP 조회 한계 및 실제 운영·실행 검증 잔여는 별도 유지.
- 소스·테스트·설정·lockfile·AGENTS·브랜치 변경 없음. 외부 스크립트·훅·설치·스캐너·PoC·테스트·빌드 실행, 커밋/push 없음. 두 감사 보고서만 갱신.


## FV-01 시작 / 최종 종합 재검증 (2026-11-22 KST)
- 기준: main / HEAD 3ab88f9de9c695a820462b73d6c066ae67a49165. CP-28은 과거 상태이며 현재 수정 완료 증거로 취급하지 않는다.
- 기존 미커밋 6개: StudyRoomOwnerStompConnectionListener.java 및 네트워크/owner listener/auto revision/playback event/playlist concurrency 테스트 5개. 미추적 review patch·JSON·docs/audit 보존. 감사 대상은 HEAD와 작업 트리를 구분한다.
- 28개 상태 재판정 진행 중. 보고서 두 개만 누적 수정; 운영/테스트/설정/브랜치/커밋/Push 변경 없음.

## FV-01 완료 / 2026-11-22 KST
- main 및 원격 main SHA 일치: 3ab88f9de9c695a820462b73d6c066ae67a49165. PR #28~#33 GitHub merged 확인, 이전 수정은 로컬 merge 이력 및 현재 소스 대조.
- 28건 재판정: PASS 11 / PARTIAL 16 / FAIL 1 / NOT VERIFIED 0. PASS는 원 지적의 제한된 정적/실행/권고 정정 판정이며 백엔드 실행 통과 아님. 상세는 FINDINGS FV-01 표와 FV-A~D.
- #24 신규 Naver email/name 누락 경로 FAIL, 기존 Naver 보존/Google 갱신은 유지. #20 발행 순서 설정은 반영됐으나 commit callback/snapshot 경합 PARTIAL. #7 advisory lock 코드 확인, 강제 경합 테스트 보강 필요. #28 공식 권고 철회 확인(11월 18일), 미수정 취약점 목록에서 제외.
- 실제 테스트: frontend 전체 182 중 179 통과/localhost EACCES 3 실패(원인 확인 재실행도 동일). 해당 network 파일을 제한 해제하여 3/3 통과. 전체 한 번에 182/182라고 주장하지 않음. Java 실제 서버 테스트가 아닌 Node STOMP fixture임.
- 백엔드/빌드/설치 미실행: 두 문서 외 쓰기 및 기존 결과 보존 제한. 과거 테스트 결과로 최신 HEAD를 통과 처리하지 않음.
- 시작 전 기존 modified 6개/import·서식 정리와 미추적 patch/JSON 보존. 코드/테스트/설정 수정, stage/commit/push/PR/merge 없음. 이번 변경은 두 감사 문서 append만.
- 다음 재개: FV-A 신규 가입 정책 승인→현재 SHA 기준 백엔드 실행 검증 및 FV-B/C/D 경합 검증→실제 OAuth/운영 검증. 감사 요청 범위 종료; 자동 수정하지 않음.
