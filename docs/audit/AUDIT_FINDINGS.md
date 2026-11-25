# 누적 감사 발견 사항

**최신 체크포인트: CP-28 / 2026-11-13.** 원본 1~16 + 후속 17~28, 총 28개 검토 항목. 모두 미수정. B01~B06·F01~F05·X01~X02·T01의 지정 정적 범위 완료. 실행 검증·운영 환경·외부 의존성 취약점 검증은 미완료다. 아래 원본 보고서는 역사적 기록이며 최신 범위와 정정은 CP-28 및 AUDIT_PROGRESS.md를 우선한다.

체크포인트 CP-00 / 2026-11-11. 기존 16개 항목을 원문 그대로 승계한다. 번호 1~16은 고정 ID이며 후속 발견은 17부터 추가한다. 원문에는 당시의 결과와 한계가 포함되어 있다. 이후 정정·추가 확인은 아래 체크포인트 이력에서 우선 적용한다. 수정 완료를 뜻하는 항목은 없다.

현재 기준 HEAD: 897f9a0706ab1a643da4c004b304ff8b1e82bdff. 기존 source-inventory의 404개 파일 해시 대조 결과는 AUDIT_PROGRESS.md에 기록한다. 테스트·서버 실행 없음. 분석 상태와 구현 상태를 분리한다.

---
# StudyCaffe — Ponytail Audit

What this repo does: StudyCaffe는 OAuth 로그인, 스터디룸 가입·관리, 공부 시간 기록·통계, 실시간 채팅·접속 상태와 YouTube 공동 재생을 제공한다. Spring Boot/Java 백엔드, PostgreSQL·Redis, React/TypeScript 프론트엔드로 구성된다.

**감사 기준:** 2026-11-11, HEAD `897f9a0706ab1a643da4c004b304ff8b1e82bdff`, 브랜치 `integration/studycaffe-history-cleanup`. 적용 지침은 설치된 [ponytail-audit/SKILL.md](C:/Users/yong/.agents/skills/ponytail-audit/SKILL.md)이다. 현재 설치는 플러그인 네임스페이스가 없는 사용자 스킬이므로 `$ponytail-audit`가 실제 이름이며, 요청한 Ponytail Audit 내용을 적용했다.

**가정한 부하:** 현재 Compose 구성대로 백엔드 1개, 여러 스터디룸과 사용자·다중 탭이 동시에 작동하고 공부 중 수 시간 동안 연결을 유지한다. 수만 명 또는 다중 서버를 현재 요구사항으로 가정하지 않았다. 단일 서버 메모리 registry/simple broker는 문서에 명시된 설계 한계이며, 그 자체를 결함으로 세지 않았다.

**결과:** 승인 검토 항목 16개. Must fix 4개, Should fix 7개, Nice to have 5개. 정적 코드로 확인한 문제와 실행 재현이 필요한 위험을 각 항목에 구분했다. 심각도는 방치 위험, 변경 위험은 제안 구현 시 회귀 가능성이다. 소스·테스트·설정·AGENTS.md 수정, 삭제, 커밋, push, 브랜치 생성은 하지 않았다.

## 조사 범위와 증거 수준

- Git 추적 파일 404개를 색인·해시 기록했다. 백엔드 main 164개(리소스 포함), backend test 74개, frontend src 68개(스타일·이미지 포함), frontend tests 30개를 포함한다. 전체 파일 목록은 같은 폴더의 `source-inventory.json`에 있다.
- README, 빌드·배포·의존성 설정, 라우트·REST/STOMP 진입점, 서비스·도메인·repository·DTO 선언, DB 제약과 참조 관계를 조사했다. 인증, 가입/탈퇴/강퇴/밴, 공부 정산과 통계, 재생목록 등록·완료·복구, revision, WebSocket 연결/회수, 프론트엔드 연결·재조회 흐름을 집중 추적했다.
- 미사용 후보는 소스뿐 아니라 테스트·설정·문서·스크립트의 이름 참조, Spring annotation, JPA mapping, 동적 import/반사 호출 경로를 검색했다. 컴포넌트 스캔과 JPA 프록시 생성을 사용 호출과 혼동하지 않았다.
- **전 파일의 모든 줄을 동일 깊이로 정독한 감사는 아니다.** CSS·정적 이미지·단순 화면 마크업, 전체 테스트 본문과 문서 생성 도구는 색인/참조 조사 중심이다. 주요 문제의 호출부·저장부·테스트는 직접 대조했다. 색인에 있다고 모두 의미적으로 검증됐다는 뜻은 아니다.
- 애플리케이션·DB·브라우저·부하 테스트는 실행하지 않았다. 다운로드한 스킬의 보조 스크립트도 실행하지 않았다. 아래 “필요한 테스트”는 **향후 실행할 검증**이며, 통과 결과가 아니다. 과거 QA 파일이나 테스트 결과 파일을 이번 실행 증거로 사용하지 않았다.

## Must fix — 먼저 해결할 문제

### 1. 강퇴·밴 종료가 공부 통계의 마지막 구간을 누락한다

- **파일:** [StudyRoomModerationService.java:277](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java:277), [StudySessionService.java:129](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java:129), [StudySessionStatisticsService.java:89](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java:89).
- **역할·문제:** `evictJoinedMember`는 `session.finish()`로 누적 초와 완료 상태를 갱신하지만 `StudySessionSegment`를 저장하지 않는다. 120초 공부 후 첫 일시정지 없이 강퇴하면 완료 기록은 120초인데, 통계는 segment가 없고 COMPLETED 세션은 진행 중 합산에서도 제외되어 0초가 된다. 밴으로 강퇴하는 경로도 같다. **정적 흐름으로 확인된 데이터 불일치.**
- **개선:** 종료 직전 상태·lastResumedAt·한 번 읽은 now를 보존하고 정상 finish와 같은 segment 정산을 현재 트랜잭션 안에서 수행한다. 필요하면 정산 부분만 공통화하되 회원→방 잠금 순서, segment 고유 제약, AFTER_COMMIT 회수 이벤트를 유지한다. 단순히 다른 public 서비스 메서드를 호출해 잠금/이벤트를 중복시키지 않는다.
- **예상 효과·방치 영향:** 강제 종료도 기록과 일/주/월 통계가 일치한다. 이미 발생한 누락의 복구는 별도 데이터 조사 대상으로 두며 임의 마이그레이션으로 추정 복원하지 않는다.
- **위험도:** 심각도 높음 / 변경 위험 중간. API 형식 변경 없이 수정 가능.
- **필요한 테스트:** PostgreSQL 통합 테스트로 STUDYING 강퇴·밴 후 segment와 오늘/주/월 합계를 검증한다. PAUSED 강퇴는 추가 segment 없음, KST 자정 경계 배분, pause/finish와 동시 강퇴, 롤백 시 membership·segment·이벤트가 모두 복원되는지 확인한다. 기존 `StudyRoomModerationServiceTest.kick_studyingMember_finishesSession`은 완료 상태·누적 120초만 검사하므로 통계 검증을 보완해야 한다.

### 2. HTTP 로그아웃·세션 만료와 기존 WebSocket 회수가 연결되지 않는다

- **파일:** [SecurityConfig.java:75](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/config/SecurityConfig.java:75), [StompInboundGuard.java:222](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java:222), [WebSocketSessionRegistry.java:69](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java:69), [AuthControls.tsx:15](C:/Users/yong/Downloads/demo-project/frontend/src/components/AuthControls.tsx:15).
- **역할·문제:** 방 탈퇴/강퇴/밴/폐쇄는 서버가 소켓을 닫지만, 로그아웃은 HTTP 세션 무효화만 한다. STOMP는 연결에 저장된 Authentication과 현재 방 소속을 확인하고 HTTP 세션 유효성은 다시 확인하지 않는다. 탭 B에서 로그아웃하고 탭 A의 소켓을 유지하거나 사용자 클라이언트가 `chat-disconnect`를 무시하면 기존 구독이 남는 경로가 있다. **회수 연결 부재는 확인, 실제 전송 지속은 네트워크 재현 필요.**
- **개선:** HTTP 세션과 WebSocket 연결을 연계해 해당 세션의 로그아웃·만료에 연결을 닫는다. 기존 memberId 전체 회수를 재사용하면 다른 기기의 별도 로그인까지 끊을 수 있으므로 우선 세션 단위 의미를 유지한다. 강퇴/밴의 회원 단위 회수와 구분한다.
- **예상 효과·방치 영향:** 로그아웃 후 실시간 데이터 수신/송신 지속 위험을 줄인다. 프론트엔드 이벤트는 UX 보조이며 서버 권한 회수의 대체 수단이 아니다.
- **위험도:** 심각도 높음 / 변경 위험 높음. 로그인 세션 범위를 명확히 유지해야 한다.
- **필요한 테스트:** 실제 HTTP 세션으로 소켓 연결 후 다른 탭/직접 HTTP로 logout, 기존 구독 수신 중단 및 SEND 저장 차단, idle 세션 만료, 다른 기기 세션 유지, logout과 동시 handshake, 기존 강퇴·롤백 네트워크 테스트를 실행한다.
- **근거 문서:** [Spring STOMP 인증](https://docs.spring.io/spring-framework/reference/web/websocket/stomp/authentication.html)은 handshake의 사용자를 메시지에 연결한다고 설명한다. 이 저장소에 추가 회수 경로가 없다는 판단과 결합한 분석이다.

### 3. 세션 인증에서 CSRF 보호를 전역 해제했다

- **파일:** [SecurityConfig.java:25](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/config/SecurityConfig.java:25), [StudySessionController.java:48](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java:48), [api.ts:10](C:/Users/yong/Downloads/demo-project/frontend/src/services/api.ts:10), [auth.ts:43](C:/Users/yong/Downloads/demo-project/frontend/src/services/auth.ts:43).
- **역할·문제:** 인증은 브라우저 세션 쿠키인데 CSRF 검증을 끈 상태다. pause/finish처럼 JSON 본문이 필요 없는 POST는 쿠키가 포함되는 same-site 외부 origin 등의 요청 조건에서 위조 요청 표적이 된다. 기본 logout matcher도 CSRF 해제 시 GET 등으로 로그아웃을 수행할 수 있다. 실제 외부 사이트 공격 가능 범위는 배포 도메인과 쿠키 정책에 따라 달라지며 침해 발생을 뜻하지 않는다.
- **개선:** HTTP 상태 변경 요청에 Spring Security의 CSRF 토큰 검증을 도입하고 프론트 API/logout 경로에 토큰 전달·갱신을 연결한다. OAuth callback와 WebSocket origin 정책을 보존한다. **토큰 요구는 클라이언트 요청 계약을 강화하므로 순수한 무변경 리팩터링에 포함할 수 없다. 별도 보안 변경 승인과 기존 클라이언트 동시 대응이 필요하다.**
- **예상 효과·방치 영향:** 브라우저가 자동 전송하는 세션 쿠키만으로 상태를 바꾸는 위험을 줄인다. CORS 설정이나 JSON 전용 API 일부만으로 전체 CSRF 방어가 됐다고 판단하면 안 된다.
- **위험도:** 심각도 높음 / 변경 위험 높음. 이번 단계에서는 변경하지 않음.
- **필요한 테스트:** 유효/누락/잘못된 토큰 POST·PATCH·DELETE, GET logout이 상태를 바꾸지 않음, 로그인/로그아웃 후 토큰 갱신, 두 탭, OAuth redirect, 공개 GET, 실제 STOMP 연결을 확인한다. 배포 쿠키 SameSite/Secure 설정도 실제 응답으로 확인한다.
- **근거:** [Spring CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html), [logout 동작](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html).

### 4. 기본 설정이 SQL 바인딩 값을 운영 로그에 출력한다

- **파일:** [application.yml:4](C:/Users/yong/Downloads/demo-project/backend/src/main/resources/application.yml:4), [application.yml:79](C:/Users/yong/Downloads/demo-project/backend/src/main/resources/application.yml:79), [docker-compose.yml](C:/Users/yong/Downloads/demo-project/docker-compose.yml).
- **역할·문제:** Hibernate bind TRACE, SQL DEBUG, 통계 수집이 공통 설정에 켜져 있고 Compose에 이를 끄는 운영 profile 지정이 없다. 별도 환경변수 override 없이 실행하면 채팅 본문·이메일·방 비밀번호 해시 등 DB 바인딩 값이 애플리케이션 로그에 추가 복제될 수 있다. **기본 설정은 확인, 실제 운영 override와 저장 로그는 미확인.**
- **개선:** 기본은 bind 출력 OFF, 필요한 SQL 진단은 명시적인 개발 설정으로 옮긴다. 민감 값 없는 요청/오류 추적 로그는 유지한다. 기존 로그 저장소 노출 여부는 운영 접근 권한을 가진 사람이 확인한다.
- **예상 효과·방치 영향:** 개인정보·해시의 로그 노출과 로그 I/O를 줄인다. 평문 방 비밀번호를 DB에 저장한다는 뜻은 아니다.
- **위험도:** 심각도 높음 / 변경 위험 낮음. API 계약 영향 없음.
- **필요한 테스트:** 실제 기본/운영 설정으로 채팅 작성과 OAuth 프로필 저장 시 민감 문자열이 로그에 없는지 확인하고 오류 추적 가능성도 검증한다.

## Should fix — 안정성과 유지보수를 개선할 항목

### 5. 일시적 API 오류가 방 기능을 계속 비활성화할 수 있다

- **파일:** [roomCapabilities.ts:9](C:/Users/yong/Downloads/demo-project/frontend/src/services/roomCapabilities.ts:9), [RoomChat.tsx:59](C:/Users/yong/Downloads/demo-project/frontend/src/components/RoomChat.tsx:59), [roomCapabilities.test.mjs](C:/Users/yong/Downloads/demo-project/frontend/tests/roomCapabilities.test.mjs).
- **역할·문제:** 기능 탐지에서 500·네트워크 오류도 `false`로 정상 반환한다. RoomChat은 이를 성공으로 저장하고 capError를 지우므로, 최초 접속 때 잠깐 500이 나면 presence/studyStatus/history가 비활성화되고 오류 재시도 버튼도 없다. 채팅 재연결의 attempt 변경은 탐지 effect의 의존성이 아니다. **서비스와 UI 연결에서 확인된 복구 누락.**
- **개선:** 확인된 미지원(기존 404/501 정책)과 일시 실패를 구별한다. 일시 실패는 재시도 가능한 오류로 전달하고 사용자 재시도나 제한된 재탐지로 복구한다. 401/403의 연결 차단은 유지한다. 방 없는 404를 전역 기능 미지원으로 캐시하는 정책도 코드/에러 의미가 구별되는지 확인한다.
- **예상 효과·방치 영향:** 서버 회복 후 새로고침 전까지 정상 기능이 사라지는 상황을 줄인다. 첫 탐지 결과를 즉시 버리고 다시 조회하는 중복 요청 최적화는 복구 정확성 확보 후 별도로 한다.
- **위험도:** 심각도 중간 / 변경 위험 중간.
- **필요한 테스트:** UI 수준으로 첫 GET 500→다음 200, 네트워크 오류→복구, 채팅 재연결, 401/403, 실제 404/501 미지원의 반복 요청 억제를 검증한다. 현 서비스 테스트는 함수를 직접 두 번 호출하므로 UI가 두 번째 호출을 하지 않는 문제를 잡지 못한다.

### 6. 한 방의 DB 지연이 모든 회원의 연결 registry를 막는다

- **파일:** [StudyRoomOwnerConnectionRegistry.java:211](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:211), [StudyRoomOwnerConnectionRegistry.java:246](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:246), [StudyRoomOnlineQueuePlaybackService.java:69](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackService.java:69).
- **역할·문제:** singleton의 `synchronized runIfOnline/runIfStillOffline`이 DB 트랜잭션 완료까지 `action.run()`을 전역 monitor 안에서 실행한다. 방 A의 DB 행 잠금이 지연되면 무관한 회원 B의 connected/disconnected/snapshot까지 같은 monitor에서 대기한다. **잠금 범위 확인, 실제 지연 규모는 부하 측정 필요.**
- **개선:** 온라인 확인→DB commit의 원자성을 유지하면서 회원별 안정적인 lock/상태 단위로 범위를 줄인다. 락을 푼 뒤 isOnline만 재확인하는 변경은 금지한다. lock 객체 교체·정리와 generation의 과거 이벤트 무효화를 함께 설계한다.
- **예상 효과·방치 영향:** 특정 방의 지연이 서버 전체 연결 상태 처리로 번지는 것을 줄인다. 단일 방 성능 수치 개선은 측정 전 단정할 수 없다.
- **위험도:** 심각도 중간 / 변경 위험 높음. 코드가 늘어도 안전성 우선.
- **필요한 테스트:** 회원 A의 트랜잭션을 latch로 멈추고 B 연결 처리가 진행되는지 확인한다. 같은 회원 재접속/오프라인 중단 경합, 다중 탭, stale generation, DB 예외 후 락 해제, 기존 owner-offline 네트워크 테스트를 유지한다.

### 7. 같은 신규 OAuth 계정의 동시 첫 로그인이 충돌한다

- **파일:** [OAuthMemberService.java:25](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java:25), [Member.java](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/member/domain/Member.java), [V1 마이그레이션](C:/Users/yong/Downloads/demo-project/backend/src/main/resources/db/migration/V1__create_study_cafe_schema.sql).
- **역할·문제:** 조회 후 없으면 INSERT하며 `(provider, provider_id)` UNIQUE 충돌을 복구하지 않는다. 신규 계정이 두 브라우저/로그인 흐름에서 동시에 callback을 완료하면 둘 다 없는 것으로 읽고 한 요청이 실패할 수 있다. DB 고유 제약은 중복 계정 생성을 막으므로 반드시 유지한다. **check-then-insert 경합 확인, 실제 OAuth 동시 테스트는 미실행.**
- **개선:** 해당 고유 키의 충돌만 대상으로 PostgreSQL upsert 후 읽기, 또는 실패한 트랜잭션 종료 후 별도 트랜잭션 재조회 중 작은 방식을 선택한다. 모든 무결성 예외를 성공으로 무시하거나 rollback-only 트랜잭션 안에서 재조회하지 않는다.
- **예상 효과·방치 영향:** 동일 계정의 동시 첫 로그인에서 간헐적 실패를 줄이며 회원 ID를 하나로 유지한다.
- **위험도:** 심각도 중간 / 변경 위험 중간.
- **필요한 테스트:** 두 독립 트랜잭션의 최초 조회를 barrier로 맞춰 시작하고 모두 같은 회원 ID를 얻는지 확인한다. 다른 provider, 같은 이메일, 프로필 갱신, 실제 제약 위반 오류는 별도로 검증한다.

### 8. 채팅 전체 목록을 두 계층이 반복 병합·정렬한다

- **파일:** [studyRoomChatHistory.ts:26](C:/Users/yong/Downloads/demo-project/frontend/src/services/studyRoomChatHistory.ts:26), [RoomChat.tsx:121](C:/Users/yong/Downloads/demo-project/frontend/src/components/RoomChat.tsx:121), [RoomChat.tsx:206](C:/Users/yong/Downloads/demo-project/frontend/src/components/RoomChat.tsx:206).
- **역할·문제:** history controller가 이미 전체 목록을 병합·정렬한 뒤 UI callback이 다시 전체 목록을 병합·정렬한다. 한 화면에 오래 머무르거나 이전 기록을 많이 읽으면 누적 목록과 DOM이 계속 커지고 매 메시지마다 전체 복사/정렬을 반복한다. **반복 작업은 확인, 체감 지연은 프로파일링 필요.**
- **개선:** 재연결 시 기존 메시지 보존 책임을 한 곳에 명시하고 controller 또는 UI 한 계층이 정렬된 메시지 저장소를 소유하도록 한다. 새 ID만 삽입하고 기존 정렬·중복 제거 의미를 유지한다. DOM 가상화는 측정 후 도입하며 기록을 임의로 잘라 기능을 줄이지 않는다.
- **예상 효과·방치 영향:** 중복 배열 생성과 정렬을 줄이고 긴 세션의 메모리·렌더 비용을 완화한다. 단순히 `setHistory(next)`로 바꾸면 재연결 전에 읽은 기록을 잃을 수 있다.
- **위험도:** 심각도 중간 / 변경 위험 중간.
- **필요한 테스트:** live/REST 경합, 중복 ID, 이전 페이지 cursor, 재연결 후 이전 기록 보존, 스크롤 anchor, unread, 권한 회수 시 삭제를 검증한다. 1천·1만 메시지에서 병합 횟수/렌더 시간/메모리를 비교하되 테스트에서만 대량 fixture를 사용한다.

### 9. 빈 회원 서비스와 사용하지 않는 생성자 의존성이 남아 있다

- **파일:** [MemberCommandService.java:11](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/member/service/MemberCommandService.java:11), [StudyRoomPlaylistService.java:44](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:44).
- **역할·문제:** `registerMember()`는 return만 하고 호출부가 없다. Spring은 이 빈을 생성하지만 회원 생성은 OAuthMemberService가 수행한다. PlaylistService의 `memberRepository`, `finishService`도 필드 선언 외 사용이 없어 Lombok 생성자와 테스트 fixture 의존성만 늘린다.
- **개선:** 승인 시 빈 MemberCommandService를 제거하고 PlaylistService의 두 미사용 주입·import만 제거한다. `StudyRoomPlaylistFinishService` 자체는 자동재생·스케줄러가 사용하므로 유지한다. 빈 이름 조회/반사/설정 참조는 추적 파일에서 발견하지 못했지만 외부 모듈 참조는 미확인이다.
- **예상 효과·방치 영향:** 구현된 기능처럼 보이는 빈 서비스와 실제 동작에 필요 없는 의존성 간선을 없앤다. 대략 20~30줄과 생성자 인수 두 개 축소 후보이며 런타임 성능 개선은 미미하다.
- **위험도:** 심각도 낮음 / 변경 위험 낮음.
- **필요한 테스트:** Spring 컨텍스트 로딩, OAuth 신규/기존 회원 로그인, PlaylistService 관련 fixture 수정 후 add/delete/reorder 테스트. 기대 검증을 삭제하지 않는다.

### 10. 이전 프론트 화면 export가 남았지만 파일 전체는 삭제하면 안 된다

- **파일:** [LoginButton.tsx:5](C:/Users/yong/Downloads/demo-project/frontend/src/components/LoginButton.tsx:5), [RoomPresence.tsx:7](C:/Users/yong/Downloads/demo-project/frontend/src/components/RoomPresence.tsx:7), [ParticipantGrid.tsx:7](C:/Users/yong/Downloads/demo-project/frontend/src/components/ParticipantGrid.tsx:7).
- **역할·문제:** LoginButton과 RoomPresence 함수 자체는 소스·테스트의 호출/import가 발견되지 않았고 router 동적 import 대상에도 없다. 반면 같은 RoomPresence 파일의 `MemberStudyStatus`는 ParticipantGrid에서 사용한다. 파일 이름만 보고 제거하면 현재 공부 상태 표시가 깨진다.
- **개선:** LoginButton과 미사용 RoomPresence 함수만 제거 후보로 삼는다. MemberStudyStatus와 필요한 hook·type·시간 계산 import는 남기고, 파일명 이동은 필요할 때만 한다.
- **예상 효과·방치 영향:** 현재 경로와 다른 오래된 UI 구현을 유지할 부담을 줄인다. 대략 45~55줄 후보. 이미 tree shaking될 수 있으므로 번들 용량 감소를 보장하지 않는다.
- **위험도:** 심각도 낮음 / 변경 위험 낮음.
- **필요한 테스트:** TypeScript 검사, production build, 익명/로그인 내비게이션과 ParticipantGrid의 STUDYING/PAUSED/IDLE 표시를 확인한다. 간접 import가 새로 생겼는지 변경 시점에 재검색한다.

### 11. Leaflet 두 의존성은 사용 흔적이 없고 WebSocket starter는 중복 선언됐다

- **파일:** [package.json:16](C:/Users/yong/Downloads/demo-project/frontend/package.json:16), [package.json:26](C:/Users/yong/Downloads/demo-project/frontend/package.json:26), [build.gradle:35](C:/Users/yong/Downloads/demo-project/backend/build.gradle:35), [build.gradle:52](C:/Users/yong/Downloads/demo-project/backend/build.gradle:52).
- **역할·문제:** `leaflet`, `@types/leaflet`는 소스·테스트·HTML·Vite 설정에 사용 참조가 없고 manifest/lockfile에 남아 있다. `spring-boot-starter-websocket`은 같은 좌표로 두 번 선언돼 있다. Gradle 중복 선언이 곧 중복 JAR 탑재라는 뜻은 아니다.
- **개선:** 지도 의존성 두 개를 manifest/lockfile에서 함께 제거하고 WebSocket starter 선언은 하나 유지한다. React Compiler용 Babel, STOMP, 테스트용 ws, Jackson, Flyway·Testcontainers는 이름만으로 제거하지 않는다.
- **예상 효과·방치 영향:** 직접 패키지 두 개의 설치·업데이트 관리 범위를 줄인다. WebSocket 중복 정리는 설정 가독성 효과이며 패키징 크기 감소로 세지 않는다.
- **위험도:** 심각도 낮음 / 변경 위험 낮음.
- **필요한 테스트:** 깨끗한 환경에서 npm ci·build·lint·frontend test, Gradle dependency resolution 및 WebSocket 네트워크 테스트. 설치 스크립트 실행은 당시 승인 조건을 다시 적용한다.

## Nice to have — 작은 범위로 선택 가능한 단순화

### 12. 사용하지 않는 영상 길이 검증 전달 메서드만 제거할 수 있다

- **파일:** [StudyRoomVideoRequestLimiter.java:34](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java:34), [StudyRoomVideoRequestPolicy.java:46](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java:46).
- **문제:** Limiter의 `validateDuration(visibility, video)`는 정책 메서드로 전달만 하고 호출부·handler annotation이 없다. 동일 이름의 Policy 메서드는 `validate()`와 테스트에서 사용하므로 미사용이 아니다.
- **개선·효과:** Limiter wrapper와 전용 import만 제거 후보로 둔다. 실제 길이 검증, preflight와 locked 최종 검증은 유지한다. 약 15~20줄과 잘못 선택할 수 있는 진입점 하나를 줄인다.
- **위험도:** 심각도 낮음 / 변경 위험 낮음.
- **필요한 테스트:** 정책 경계값, metadata 검증, 등록 트랜잭션, 동시 신청과 cooldown 원자성 테스트. 실제 Policy 검증이 여전히 실행되는지 확인한다.

### 13. STOMP 구독 목적지의 반복 분기를 명시적 허용 목록으로 줄일 수 있다

- **파일:** [StompInboundGuard.java:24](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java:24), [StompInboundGuard.java:98](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java:98).
- **문제:** 여덟 구독 topic마다 Pattern·Matcher·if/else를 반복해 topic 추가 때 여러 부분을 함께 수정해야 한다. 현재의 허용/거부 자체가 틀렸다는 지적은 아니다.
- **개선·효과:** `^/topic/rooms/([1-9][0-9]*)/(chat|presence|study-status|members|playlist|watch-settings|playback|auto-playback)$`처럼 현재 허용값만 열거하고 roomId 변환을 한 번 수행한다. SEND의 `/app/.../chat.send`와 command 차단, 소속 검증은 따로 유지한다. 약 50~80줄 감소 후보.
- **위험도:** 심각도 낮음 / 변경 위험 중간. `.*`, startsWith 또는 방 번호 존재 확인만으로 대체하면 안 된다.
- **필요한 테스트:** 여덟 합법 topic 전부, 다른 방, 미가입, 0/음수/Long overflow, suffix·slash·개행 변형, 임의 topic/SEND, 허용하지 않은 STOMP command에 대해 기존 결과와 일치하는 매개변수화 테스트 및 네트워크 테스트.

### 14. 동일한 ProblemDetail 작성 코드만 한 곳으로 모을 수 있다

- **파일:** [GlobalExceptionHandler.java:19](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java:19), [GlobalExceptionHandler.java:39](C:/Users/yong/Downloads/demo-project/backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java:39).
- **문제:** BusinessException과 optimistic lock handler가 status/detail/title/ResponseEntity를 똑같이 작성한다. 에러 응답 속성 추가 시 두 구현을 따로 고쳐야 한다.
- **개선·효과:** 같은 클래스의 작은 `response(ErrorCode)` 메서드만 추출하고 예외 매핑은 유지한다. `ResponseStatusException`·검증 예외까지 일괄 BusinessException으로 바꾸거나 SESSION_CONCURRENT_MODIFICATION 코드 의미를 변경하지 않는다. 약 8~12줄 감소 후보.
- **위험도:** 심각도 낮음 / 변경 위험 낮음.
- **필요한 테스트:** 기존 비즈니스 오류와 두 optimistic lock 예외의 HTTP status, content-type, title, detail이 동일한지 계약 테스트. 기존 예외 테스트는 보존한다.

### 15. 채팅 기록의 JSON stringify→parse 왕복을 제거할 수 있다

- **파일:** [studyRoomChatHistory.ts:20](C:/Users/yong/Downloads/demo-project/frontend/src/services/studyRoomChatHistory.ts:20), [studyRoomChat.ts:29](C:/Users/yong/Downloads/demo-project/frontend/src/services/studyRoomChat.ts:29).
- **문제:** REST가 이미 해석한 메시지 객체를 stringify한 뒤 WebSocket용 parseChat에서 다시 JSON.parse한다. 기록 30~50개를 읽을 때 매 항목마다 불필요한 문자열을 만든다.
- **개선·효과:** `unknown` 객체 검증 함수와 프레임 문자열 파싱을 분리하고 REST는 객체 검증을 직접 사용한다. 안전한 정수 ID·roomId·필드 타입·날짜 검증은 모두 유지한다. 작은 할당 감소이며 체감 성능을 보장하지 않는다.
- **위험도:** 심각도 낮음 / 변경 위험 낮음.
- **필요한 테스트:** malformed JSON(STOMP), 잘못된 객체(REST), 다른 방 ID, 잘못된 날짜/ID, cursor 경계와 중복 메시지 병합 테스트. TypeScript 타입 단언만으로 런타임 검증을 대체하지 않는다.

### 16. Spring Page 응답의 두 형식을 해석하는 중복을 좁게 공유할 수 있다

- **파일:** [studyRooms.ts:11](C:/Users/yong/Downloads/demo-project/frontend/src/services/studyRooms.ts:11), [studySessions.ts:10](C:/Users/yong/Downloads/demo-project/frontend/src/services/studySessions.ts:10).
- **문제:** 둘 다 `response.page ?? response`, content 배열, number/totalPages/totalElements 검증을 반복한다. Spring Page 응답 호환 처리를 수정하면 두 도메인을 따로 수정해야 한다.
- **개선·효과:** 페이지 공통 메타데이터 검증만 작은 generic 함수로 공유하고 방 목록의 first/last 계산과 각 도메인 메시지는 유지한다. 공통 API client 프레임워크나 범용 DTO Mapper를 추가하지 않는다. 절감량은 작아 다른 중요 항목 뒤에 둔다.
- **위험도:** 심각도 낮음 / 변경 위험 낮음.
- **필요한 테스트:** 평탄/중첩 page 형식 둘 다, 빈 페이지, 누락·잘못된 숫자 metadata, content 보존, first/last 계산, 기존 오류 메시지 계약을 확인한다.

## 삭제·통합하면 안 되는 것과 보류한 후보

| 대상 | 조사 결과와 판단 |
|---|---|
| AddTxService / preflight / addValidated | 외부 YouTube 호출은 NOT_SUPPORTED, 최종 검사는 별도 빈 트랜잭션+방 잠금이다. 같은 검증이 두 번 보이더라도 조회 중 강퇴·OFF·다른 신청이 발생할 수 있어 둘 다 유지한다. |
| OnlineQueue / AutoPlaybackControl / TxService | registry 락 범위와 DB commit 경계를 만드는 역할이 있다. 단순 전달 서비스라는 이유로 합치면 AOP 자기 호출 또는 락 해제 시점이 달라질 수 있다. #6에서 범위만 개선한다. |
| CompletionScan / Finish / StartupRecoveryTx | 잠금 없는 후보 조회와 잠금 후 stale revision 재검사, 방별 독립 복구 트랜잭션을 유지한다. 전역 트랜잭션으로 합치지 않는다. |
| DTO / Mapper | Java record와 static from을 이미 사용한다. 별도 Mapper 계층을 추가할 근거가 없다. 요청/응답 DTO의 분리는 비밀번호·entity 내부 상태의 노출 방지와 API 계약을 위한 것이다. |
| OAuth2UserInfo 인터페이스·Factory | Google/Naver 두 구현과 서로 다른 provider 응답을 연결한다. 단일 구현용 불필요한 추상화가 아니다. |
| JpaRepository 및 projection 인터페이스 | Spring이 런타임 구현을 생성한다. Java 구현 클래스가 없거나 호출이 간접적이라는 이유로 삭제 금지. |
| Controller @Valid + Service/Domain 검증 | HTTP 입력, 내부 호출, 상태 불변식을 각각 지킨다. BCrypt 72바이트/유니코드 길이, DB 고유 제약, revision, 잠금 후 권한 검사를 줄 수만 보고 합치지 않는다. |
| 프론트 presence/playback/auto-playback 상태기 | 코드 모양은 비슷하지만 버전 체계가 각각 global version/재생 revision/이중 revision이다. 공부 상태는 revision 없이 event buffer를 쓰므로 하나의 범용 상태기로 섣불리 통합하지 않는다. |
| RoomPresence 파일 | 미사용 함수와 실제 사용 MemberStudyStatus가 함께 있다. #10의 부분 정리만 가능. |
| getAuthStatus / appendChat | 운영 소스 호출은 없지만 테스트가 직접 호출한다. 테스트가 검증하는 인증 결과·중복 메시지 의미를 실제 경로로 옮기기 전에는 삭제 목록에 넣지 않는다. |
| failCurrent / failQueued | 현재 main 호출부를 찾지 못했지만 실패 이력 처리의 테스트·DB 상태 모델이 있다. 예약된 내부 기능인지 승인 없이 판단하지 않고 보류한다. 브라우저 player 오류와 직접 연결하면 안 된다. |
| Post / Comment / PostRepository | 현재 REST/UI 경로는 없으나 JPA entity 스캔·repository bean·초기 스키마와 연결된다. 실제 DB 데이터/외부 사용 확인 없이 entity·테이블·migration을 삭제하지 않는다. |
| 수동 playback API | QUEUED/PLAYING 상태는 모두 거절하지만 legacy 수동 상태와 API 계약을 처리한다. 도달 가능성 일부만 보고 endpoint 또는 DTO 삭제 금지. |
| 테스트·QA fixture | 테스트 수나 길이는 삭제 근거가 아니다. 동시성/rollback/revision/재접속 테스트는 유지하고 실제 공통 fixture만 검증 의미를 보존하며 정리한다. |

## 승인 후 단계별 적용 제안

아래 순서는 계획일 뿐이며 브랜치를 만들거나 변경을 시작하지 않았다. 사용자가 승인한 번호만 별도 `codex/` 브랜치에서 처리한다.

1. **데이터 정확성:** #1을 독립 변경으로 처리한다. 정상 종료·강제 종료·통계 경계의 회귀 테스트부터 추가한다.
2. **보안:** #2, #3, #4는 각각 별도로 승인·검증한다. #3은 요청 계약 강화이므로 일반 리팩터링과 분리한다.
3. **작은 제거:** #9~#12. 참조 검색을 다시 수행하고 기대 동작 테스트는 삭제하지 않는다.
4. **복구·동시성:** #5, #7, 이후 #6. 잠금 변경은 독립 PR로 두고 네트워크·DB 동시성 테스트를 필수로 한다.
5. **성능·중복:** #8은 프로파일링 후, #13~#16은 기존 계약을 고정한 작은 변경으로 진행한다.

공통 승인 기준: REST URL·메서드·응답 코드·JSON 필드·오류 code, STOMP destination/payload, 회원→방 잠금 순서, DB 제약, 트랜잭션·AFTER_COMMIT, playback/autoPlayback revision 증가 및 stale 차단을 보존한다. 보안 취약 동작의 수정은 정상 클라이언트 기능 보존과 함께 별도 예외 승인을 받는다.

## 제한과 최종 판단

Verdict: 서비스/DTO를 대량 통합할 프로젝트는 아니다. **강퇴·밴 통계 누락을 먼저 수정하고, 로그아웃 연결 회수와 CSRF·운영 로그 정책을 검증한 뒤 작은 미사용 항목부터 정리한다.**

Lean: **약 -140~-220줄, -2개 직접 npm 의존성 가능.** #9~#16의 선택적 정리 추정이며 실행한 diff 수치가 아니다. WebSocket starter는 중복 선언 1개만 정리되므로 고유 의존성 감소에는 포함하지 않았다. 버그 수정·필수 테스트 추가와 #6의 안전한 잠금 개선으로 전체 줄 수는 오히려 늘 수 있다.

Not checked: 실제 운영 서버·로그·쿠키 설정, DB 데이터와 실행 계획, Redis eviction 상황, OAuth 공급자 실제 응답, 외부 공격 재현, 종단간 브라우저 실행, 전체 테스트 실행, 다중 서버 운영, 의존성 CVE 전수 스캔, Git 과거 이력의 비밀 전체 검색. 별도 저장소 `paper-fold`, node_modules, dist/build, 로컬 비밀 .env와 인증 파일은 감사 대상 소스로 읽지 않았다. 스타일·이미지와 단순 화면 마크업, 테스트 전체 본문은 전수 정독하지 않았다. 미열람/미실행 영역에 문제가 없다고 보증하지 않는다.

검토 중 경미한 import·주석·표현식 스타일 차이는 번호 항목으로 올리지 않았다. 이런 스타일 후보의 개수는 집계하지 않았고 절감 추정에도 넣지 않았다.

## 후속 체크포인트 기록

### CP-01 / F01 — 라우터·인증·탐색·생성 UI

기존 #2·#3의 보안상 한계는 유지한다. 401만 익명 처리하고 회원 소속 조회 실패를 소속 없음으로 바꾸지 않는 동작은 적절하다. 방 검색이 현재 페이지만 대상으로 하는 것은 화면에 명시된 정책이므로 전역 검색 누락 버그로 분류하지 않는다. 확인한 테스트는 서비스 함수 중심이며 React 화면 분기와 실제 router/browser 실행을 검증하지 않는다.

### 17. 소속 조회 장애 시 방 생성 화면에 복구 동작이 사라진다

- **분류/증거:** Should fix / 정적 UI 분기 확인, 브라우저 미실행.
- **파일:** [CreateRoomPage.tsx:30](C:/Users/yong/Downloads/demo-project/frontend/src/pages/CreateRoomPage.tsx:30), [myStudyRoom.ts:35](C:/Users/yong/Downloads/demo-project/frontend/src/services/myStudyRoom.ts:35), [AuthControls.tsx:23](C:/Users/yong/Downloads/demo-project/frontend/src/components/AuthControls.tsx:23).
- **문제/조건:** /api/me는 200이지만 /members/me가 500이면 `authenticated + membership.unavailable`이다. 생성 화면은 폼도 조회 실패 안내도 렌더링하지 않고 상단은 인증 성공으로 로그아웃만 표시한다. 페이지 안에서 소속 조회를 다시 시도하는 조작이 없다. focus/새로고침으로 회복 가능하므로 영구 장애라고 표현하지 않는다.
- **개선 방향:** 생성 화면에서 unavailable/ready-with-room/ready-without-room을 명시적으로 나누고 실패에는 revalidate 버튼과 오류 안내를 제공한다. 실패를 roomId=null로 해석하거나 생성 권한 제한을 풀지 않는다.
- **효과/위험도:** 장애 후 재시도 경로 제공. 방치 심각도 낮음, 변경 위험 낮음, API 변경 없음.
- **필요한 테스트:** root loader의 authenticated+unavailable 상태로 생성 화면을 렌더링하고 재시도 후 ready/null이면 폼, ready/roomId면 현재 방 안내가 표시되는지 확인한다. 기존 myStudyRoom.test.mjs의 실패 상태 보존 테스트는 유지한다.

### 18. JSON null 오류 본문이 HTTP 상태를 가진 ApiError 대신 TypeError를 만든다

- **분류/증거:** Should fix / 정적 분기 확인, 재현 테스트 미실행.
- **파일:** [api.ts:16](C:/Users/yong/Downloads/demo-project/frontend/src/services/api.ts:16), [roomAutoPlayback.ts](C:/Users/yong/Downloads/demo-project/frontend/src/services/roomAutoPlayback.ts), [api.test.mjs](C:/Users/yong/Downloads/demo-project/frontend/tests/api.test.mjs).
- **문제/조건:** JSON 오류 응답 본문이 `null`이면 `problem = await response.json()`은 성공하지만 이후 `problem.title` 접근이 TypeError를 던진다. 예를 들어 409 + null에서는 호출부가 ApiError.status===409로 판단하지 못해 자동재생의 최신 상태 재조회가 실행되지 않는다. 403의 denied 처리도 상태 기반 분기를 잃는다. 401 auth-expired 이벤트는 그 전에 발생하므로 그것까지 누락된다고 주장하지 않는다.
- **개선 방향:** 오류 JSON을 unknown으로 받고 null이 아닌 객체인지, title/detail이 문자열인지 검증한 값만 사용한다. 유효하지 않은 본문은 빈 객체 fallback으로 처리해 원래 HTTP 상태와 기본 메시지를 유지한다. 성공 응답 계약이나 상태 코드를 바꾸지 않는다.
- **효과/위험도:** proxy/비표준 오류 본문에서도 상태별 복구·권한 처리를 유지. 심각도 중간, 변경 위험 낮음.
- **필요한 테스트:** 400/401/403/409/500에 null·배열·문자열·객체·잘못된 title/detail을 조합해 ApiError의 status 보존을 확인하고, 409 재조회·403 denied 연동을 검증한다. 기존 비JSON/빈 본문/ProblemDetail 테스트는 삭제하지 않는다.

### CP-02 / F02 — 방 관리 UI 검토 결과

- 위 #18 외 새 문제 확정 없음. 이 문장은 전체 기능 무결점 또는 테스트 통과를 뜻하지 않는다.
- confirm/join dialog의 native showModal과 pending 시 취소 방어, 제출 비밀번호 state 정리, RoomPage의 room/member key, ban list의 AbortController와 version 검사 등은 유지 대상이다. 코드 줄 수만 보고 effect/ref/중복 방어를 없애지 않는다.
- 기존 테스트는 HTTP 메서드·쿠키·정확한 204·실패 mutation 미재시도·정책 메시지·늦은 목록 응답 무시를 검증한다. 실제 React dialog 동작, keyboard focus, 방 전환 중 진행 중 mutation은 브라우저 검증이 남았다.

## CP-03 — F03 후속 발견

### 19. 다른 탭에서 공부 종료 후 기록·통계 revision 갱신 누락

- 근거: `frontend/src/features/study/useStudySession.ts:27`의 refresh는 snapshot/expired만 갱신한다. historyVersion/statisticsVersion 증가는 mutate 성공 경로(61~62행)에만 있다. `frontend/src/pages/StudyPage.tsx`의 StudyRecords는 조회 hook만 사용하고 해당 revision을 SessionHistory/StudyStatistics에 전달한다. `SessionHistory.tsx:10`은 page/revision/retry key 변경 때 조회하며, `StudyStatistics.tsx:15`는 range/revision key와 focus/visibility/60초 polling(58행)에 의존한다.
- 문제점: 기록 화면 A를 열어 둔 채 탭 B에서 종료하면 BroadcastChannel 이벤트는 A의 active를 null로 바꾸지만 history revision은 그대로다. 완료 기록은 기존 목록으로 남는다. 통계도 그 메시지로 직접 갱신되지 않으며 studying=false로 바뀌면 polling이 중단된다. 수동 새로고침(통계는 focus/visibility도 가능)으로 회복되므로 영구 데이터 손실은 아니다.
- 개선 방향: 외부 변경 알림/재조회 시 기록·통계의 무효화를 명시적으로 전달한다. 매 타이머 tick마다 재조회하거나 mutation을 재전송하지 않는다. 같은 탭 이벤트와 BroadcastChannel 중복에도 요청이 폭증하지 않게 한다.
- 예상 효과: 외부 탭 변경 후 기록과 통계가 실제 세션 상태에 맞게 갱신된다. API 변경 불필요.
- 위험도: 사용자 영향 낮음~중간(오래된 표시), 수정 위험 중간(effect·중복 요청). 인증 key, abort/sequence, pending lock 유지.
- 필요한 테스트: 두 hook/화면을 마운트해 다른 탭 finish 알림 후 active=null, 새 완료 기록, 최종 통계 조회를 확인. pause/resume, focus 중복, 지연 응답, unmount, 401도 대조. 기존 studySessions/studyStatistics 서비스 단위 테스트만으로는 이 연결을 검증하지 못한다.
- 검증 수준: 소스상 누락 경로 확인. 브라우저/React 재현 미실행, 서버 저장 실패로 판단하지 않음.

## CP-04 — B03 기존 발견 보강 및 보존 판단

### #1 강퇴/밴 시 공부 구간 누락 — 결론 유지

- 재확인: `backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java:277`은 도메인 finish만 호출한다. `studysession/service/StudySessionService.java`의 정상 pause/finish는 lastResumedAt을 먼저 보관하고 같은 트랜잭션 안에서 segment를 저장한다. 통계는 segment와 현재 STUDYING 구간만 합산한다.
- 테스트 근거: `backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomModerationServiceTest.java:121`의 kick 테스트는 120초 누적/완료 상태/종료 시각과 소속 제거를 확인하지만 segment 저장·최종 통계 일치를 검증하지 않는다. 반면 `studysession/service/StudySessionRecoveryIntegrationTest.java`는 정상 pause/resume/finish 후 900초·2개 segment·통계 900초를 확인하도록 작성돼 있다. 정상 경로의 테스트를 강퇴 경로까지 통과한 증거로 사용하면 안 된다.
- 개선/예상 효과: 기존 #1의 동일 트랜잭션 내 정산 공통화 제안 유지. 종료 이력과 통계의 불일치를 없애되 actor 권한·회원→방 잠금 순서·after-commit 소켓 회수는 유지한다. 강퇴 명령을 일반 사용자 종료 API로 우회시키지 않는다.
- 위험/필요 테스트: 변경 위험 높음. 강퇴/밴 STUDYING·PAUSED, 자정 경계, pause/finish와 경합, segment INSERT 실패 시 소속 제거까지 rollback, 커밋 실패 시 이벤트 미전송을 검증해야 한다. 이 테스트는 이번 감사에서 실행하지 않았다.

### 단순화 시 유지할 근거

- `StudySessionConcurrencyIntegrationTest.java`는 단순 중복이 아니다. 도메인 직접 동시 수정의 @Version 검증과 회원 잠금을 거치는 서비스 동시 요청/segment 정합성 검증은 서로 다른 경로다. UNIQUE 충돌 시 상태·초·version이 rollback되는 검증도 보존한다.
- `StudySessionSegmentRepository.java`의 SQL floor 차이와 `StudySessionStatisticsService.java`의 Duration 차이는 자정에 걸친 1.3초를 날짜별 0초+1초로 배분하는 동일 계약이다. 더 짧은 일별 overlap floor 합으로 바꾸면 합계가 달라진다. 관련 repository 통합 테스트와 service 단위 테스트를 유지한다.
- 통계 서비스의 REPEATABLE_READ, 세션 partial unique index, 구간 unique/range 제약은 중복 검증으로 삭제하지 않는다. 코드와 SQL 사이 안전장치다. 실제 동시 통계 조회와 PostgreSQL 실행 계획 검증은 남아 있다.
- B03 DTO record/static factory 및 Spring Data projection은 현재 역할이 명확하다. 별도 Mapper 추가나 인터페이스 제거의 이득은 확인하지 못했다.

**다음 재개 지점:** AUDIT_PROGRESS.md의 CP-04와 F04 항목. 누적 19개 중 수정 완료 0개; 테스트 실행 0회. 새로운 심각한 문제를 발견하면 번호 상한을 이유로 누락하지 말고 후속 기록한다.

## CP-05 — F04 재검토

- #5: roomCapabilities 테스트는 500 후 함수를 직접 다시 호출한다. RoomChat의 실제 재탐지 조건은 capAttempt 등이며 채팅 attempt와 다르다. UI 복구 누락 결론 유지.
- #8/#15: controller와 UI 양쪽의 병합, REST 객체 stringify/parse 왕복을 재확인. controller만 정리하면 재연결 시 UI에 남긴 과거 기록이 사라질 수 있으므로 소유권을 함께 설계해야 한다.
- 단순화 보존: presence의 서버 전역 version과 공부 상태의 revision 없는 이벤트 버퍼는 같은 알고리즘이 아니다. subscribe-before-GET, abort/stopped, 제한된 재조회, bubble 메모리 상한 및 4초 만료 테스트를 삭제하지 않는다.
- 테스트 한계: chatNetwork.test.mjs는 로컬 STOMP fixture와 실제 프레임을 확인하는 코드다. 운영 Spring 인가·트랜잭션 검증을 대신하지 않는다. 이번에는 테스트 본문만 읽었다.
- 누적 19개 유지, 수정 0개. B04에서 서버 이벤트 순서와 snapshot 일관성을 추가 확인 중.

## CP-06 — B04/F04 교차 발견

### 20. 공부 상태 이벤트 순서 역전을 방어하지 못한다

- 분류/증거: Should fix. 정적 코드와 공식 프레임워크 문서상 위험 확인. 실제 스레드 스케줄링으로 역전되는 네트워크 재현은 미실행.
- 파일: `backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java:37`, `backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java`, `backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusChangedEvent.java`, `frontend/src/services/roomStudyStatus.ts:125` 및 127행.
- 문제/조건: 같은 회원의 PAUSED 다음 STUDYING 이벤트가 발행되어도 클라이언트에 STUDYING→PAUSED 순서로 도착하면 마지막 수신 상태를 그대로 덮어써 휴식 상태로 되돌아간다. 현재 payload에는 순서 비교용 revision이 없고 WebSocketConfig에는 발행 순서 보존 설정이 없다. focus/visibility·수동 조회 등으로 회복할 수 있지만, 다른 참여자의 화면에 추가 이벤트가 없으면 잘못된 상태가 유지될 수 있다. DB 세션·통계 자체가 되돌아간다는 의미는 아니다.
- 공식 근거: [Spring 메시지 순서 문서](https://docs.spring.io/spring-framework/reference/web/websocket/stomp/ordered-messages.html)는 outbound executor 처리로 수신 순서가 발행 순서와 달라질 수 있으며 preservePublishOrder 설정이 세션별 발행 순서를 보존한다고 설명한다. 저장소 전체 backend/src 검색에서 해당 설정이나 별도 outbound 직렬화 구현은 찾지 못했다.
- 개선 방향: 우선 현재 payload/API 계약을 유지하는 발행 순서 보존 설정을 검토하고 실제 서버 테스트로 확인한다. 다만 이것만으로 서로 다른 트랜잭션의 AFTER_COMMIT 콜백 순서나 GET snapshot과 이벤트 사이 경합까지 해결된다고 판단하지 않는다. 해당 경합은 이벤트를 무효화 알림으로 삼아 기존 REST snapshot을 병합·재조회하는 방식 등 계약을 유지하는 복구를 함께 검토한다. revision 필드 추가는 별도 프로토콜 설계/승인 대상으로 남긴다. occurredAt의 단순 크기 비교를 DB 순서의 대체로 사용하지 않는다.
- 예상 효과: 다른 참여자의 공부/휴식 표시와 경과 시간이 과거 이벤트로 되돌아가는 위험 감소. 기존 presence version, playback revision, 트랜잭션과 AFTER_COMMIT은 유지한다.
- 위험도: 방치 중간(표시 정확성), 변경 중간~높음(채널 처리량·순서·snapshot 경합). 안전장치 제거를 통한 단순화 대상 아님.
- 필요한 테스트: 클라이언트에 PAUSED/STUDYING을 의도적으로 역순 전달하는 테스트, Spring outbound 첫 이벤트 처리를 latch로 지연하는 두 이벤트 테스트, GET 진행 중 이벤트·종료 후 새 세션·다중 탭 요청의 최종 상태를 DB와 대조. 부하와 권한 회수도 회귀 확인한다.
- 기존 테스트 한계: `frontend/tests/roomStudyStatus.test.mjs`는 수신 순서대로 적용되는 버퍼와 늦은 REST를 확인하지만 역순 이벤트의 최신 상태 판정은 하지 않는다. `backend/src/test/java/com/notgae/backend/realtime/StudyRoomStompNetworkIntegrationTest.java:966`은 각 이벤트를 inbox에서 받은 뒤 다음 명령을 호출하므로 두 이벤트가 outbound에서 동시에 경쟁하는 상황을 만들지 않는다. 해당 파일 전체 정독·실행 완료를 뜻하지 않는다.

### B04 보존 판단과 미확인 범위

- 채팅 service의 회원→방 잠금 후 소속 재검증과 AFTER_COMMIT 전송, history size+1/cursor 페이지 및 fetch join을 확인했다. STOMP guard에서 먼저 검사했다는 이유로 service 검증을 제거하지 않는다.
- presence는 다중 탭의 구독 개수를 세고 전역 version을 증가시킨다. 전송 순서가 달라도 프론트 version 비교가 있어 공부 상태와 같은 결함으로 묶지 않는다.
- RoomStudyStatusQueryService는 활성 세션을 일괄 조회하고 가입 목록에 맞춰 IDLE을 생성한다. 일반적인 N+1 조회라고 단정할 근거는 확인하지 못했다.
- 채팅 persistence/history DB 통합 테스트 전체, 보안 guard/회수 테스트 상세, owner-offline 경로는 아직 남았다. 기존 #2·#6 판단을 검증 완료로 올리지 않는다.

## CP-07 — B04 테스트 대조 보강 (2026-11-12)

새 확정 결함 없음. 누적 20개, 수정 0개. 아래 내용은 테스트 소스를 읽은 결과이며 실행 통과가 아니다.

### #1 강퇴 정산 누락 — 네트워크 테스트도 통계 검증은 하지 않는다

- 근거: `backend/src/test/java/com/notgae/backend/realtime/StudyRoomModerationStompIntegrationTest.java`의 kick_studyingMember_broadcastsRosterAndClosesSocketAndExcludesStudyStatus는 COMPLETED·소속 제거·socket close·snapshot 제외를 검증한다. segment 개수나 통계 합계 검증은 없다. ban_pausedMember 테스트는 이미 pause로 정산한 초가 보존되는 다른 경로다.
- 기존 개선 방향/위험도 유지. 미래 수정 시 STUDYING 강퇴/밴에 명시적 Clock을 적용해 0초가 아닌 마지막 구간을 만들고 정상 종료와 통계가 일치하는지 확인해야 한다. 지금 존재하는 네트워크/rollback 검증을 그 테스트로 대체하지 말고 함께 유지한다.

### #2 방 소속 회수와 HTTP 로그인 세션 종료는 별개다

- 근거: `realtime/session/WebSocketSessionRegistry.java`의 map은 memberId→WebSocketSession이며 HTTP sessionId 연계가 없다. `realtime/listener/StudyRoomAccessRevokedListener.java`는 방 접근 회수 AFTER_COMMIT 이벤트를 받는다. WebSocketSessionEventListener는 연결/종료를 기록할 뿐 HTTP 만료를 처리하지 않는다. 경로 기준은 backend/src/main/java/com/notgae/backend이다.
- 테스트 범위: `StudyRoomAccessRevocationIntegrationTest.java`는 실제 DB 트랜잭션과 mock socket으로 탈퇴/폐쇄 commit·rollback을 확인한다. `StudyRoomModerationStompIntegrationTest.java`는 실제 HTTP 세션·소켓으로 강퇴/밴, 다중 탭, 재구독, 소속 경합을 확인한다. 둘 모두 HTTP logout/idle session expiry 검증을 대신하지 않는다.
- 개선/효과/위험: 기존 #2의 HTTP 세션 단위 연결 회수 제안 유지. 회원 전체 회수를 무조건 logout에 연결하면 다른 기기 로그인까지 끊을 수 있다. 세션 범위 정책과 handshake/logout 경합 테스트가 필요하며 실제 전송 지속 여부는 미실행이다.

### #13 guard 축약 시 테스트 범위를 함께 고정해야 한다

- 근거: `backend/src/test/java/com/notgae/backend/realtime/security/StompInboundGuardTest.java`는 members/playlist/watch-settings/playback/auto-playback 경로와 일부 malformed/overflow를 다룬다. 읽은 테스트를 여덟 topic 및 모든 command·인증 변형의 전수 매트릭스로 간주하지 않는다. 실제 네트워크의 own/other-room 구독 테스트는 별도로 존재한다.
- 개선 방향: 축약 전에 여덟 허용 topic과 나머지 거부 destination, 인증 없음/익명, SEND/UNSUBSCRIBE/DISCONNECT/미지원 command의 계약을 고정한다. 테스트 코드가 늘어도 권한 보존이 우선이다. 새로운 취약점을 확정했다는 뜻은 아니다.

### 불필요한 추상화로 분류하지 않은 항목

- StudyRoomMemberQueryService는 방 상태·소속을 확인하고 이름/프로필 이미지/ID만 DTO로 반환한다. 공통 StudyRoomAuthorizationService와 검사 모양이 비슷해도 BusinessException 코드와 AccessDeniedException 응답 계약이 다르므로 단순 통합하면 안 된다.
- roster의 findAllWithMemberByRoomId(fetch join)와 study-status의 findAllByRoomIdOrderByIdAsc(EntityGraph)는 정렬 기준도 다르다. 중복 repository 메서드라며 임의 삭제하지 않는다.
- StudyRoomRosterChangedEventListenerTest의 직접 호출은 destination/payload를 확인하며 AFTER_COMMIT 의미는 다른 통합 테스트가 담당한다. 검증 층이 다르므로 중복 삭제 대상이 아니다.
- 테스트 세션 발급 컨트롤러는 src/test 아래 TestConfiguration에서만 구성한다. 이를 운영 인증 우회 endpoint로 오인하지 않는다. 실제 배포 artifact 검사까지 수행한 것은 아니다.

**다음 재개 지점:** CP-07의 F05. B04의 지정 정적 범위 완료와 테스트 실행 완료는 구별한다. 영상/owner 관련 네트워크 테스트 잔여는 B05/B06에서 이어간다.

## CP-08 — F05 플레이어·재생목록 검토 (2026-11-12)

새 확정 결함 없음. 누적 20개, 수정 0개. 아래는 단순화 시 보존해야 할 구조와 남은 검증이며 신규 결함 번호로 세지 않는다. 테스트는 실행하지 않았다.

### revision·조회 controller를 무리하게 통합하지 않는다

- 근거 파일: `frontend/src/services/roomPlayback.ts`, `roomAutoPlayback.ts`, `roomPlaylist.ts`, `playbackClock.ts`; 대응 frontend/tests/roomPlayback.test.mjs·roomAutoPlayback.test.mjs·roomPlaylist.test.mjs.
- 검토 결과: 조회/abort/pending 형태는 유사하지만 playback은 revision·serverTime·clock generation, auto-playback은 playback/auto 두 revision, playlist는 순차 REST snapshot과 무효화 이벤트를 사용한다. 공통 controller로 축약하며 비교 조건을 하나로 만들면 정합성이 약해질 수 있다.
- 개선 방향/예상 효과: 현재 분리를 유지한다. 향후 공통화가 필요하면 순수 요청 생명주기만 후보로 삼고 도메인별 응답 수용 규칙을 보존한다. UI와 controller의 중복 명령 방지도 다른 진입점을 보호하므로 단순 중복으로 삭제하지 않는다.
- 변경 위험/필요 테스트: 높음. 낮은 revision·같은 revision의 오래된 serverTime·두 revision 중 하나만 뒤처진 응답·조회 중 이벤트 폭주·권한 회수·dispose 후 응답·409 후 명령 미재전송을 유지해야 한다. 기존 #18 오류 JSON null 처리 문제는 공통 api.ts의 별도 개선 대상이며 이 기능들이 해결한 것으로 보지 않는다.

### 로컬 플레이어와 서버 재생 명령 분리를 유지한다

- 근거 파일: `frontend/src/components/YouTubeWatchPlayer.tsx`, `RoomPlayback.tsx`, `frontend/src/services/youtubePlayer.ts`, `playbackClock.ts`; `frontend/tests/youtubePlayer.test.mjs`.
- 검토 결과: 로컬 ENDED/오류/자동재생 차단은 서버 skip을 호출하지 않는다. adapter는 최신 서버 clock을 받아 동기화하고 사용자 클릭으로 로컬 재생을 복구한다. duration clamp, cue 전환, seek cooldown, dispose 검증은 각기 다른 브라우저 상태를 방어한다.
- 개선 방향/예상 효과: 코드 길이만으로 callback·clock·wrapper를 합치지 않는다. 서버 권위와 사용자별 브라우저 정책을 분리해 한 클라이언트 오류가 방 전체 재생을 바꾸는 일을 방지한다. 새로운 서버 기능/API 변경 제안은 없다.
- 위험/필요 테스트: 변경 위험 높음. 실제 iframe에서 빠른 영상 교체 뒤 늦은 callback, 재연결 key 재마운트, ready 이전 PAUSED/STOPPED 수신, 자동재생 차단 후 클릭, 숨김 탭 복귀, loader timeout·재시도·unmount 중 API 완료를 확인해야 한다. mock adapter/loader 테스트 본문은 이 브라우저 실행의 대체 증거가 아니다.

### 재생목록 정책과 삭제 확인의 재검증을 유지한다

- 근거 파일: `frontend/src/components/RoomPlaylist.tsx`, `frontend/src/services/roomPlaylistQueuePolicy.ts`, `roomAutoPlaybackControls.ts`; `frontend/tests/roomPlaylistQueuePolicy.test.mjs`, `roomAutoPlaybackControls.test.mjs`, `roomAutoPlaybackStomp.test.mjs`.
- 검토 결과: 현재 item ID뿐 아니라 video/status/revision 및 방 일치도 확인한다. 삭제 확인 후 최신 항목/권한을 재평가하며 current item은 삭제 대신 revision을 동반하는 skip으로 처리한다. 재생 중인 자리와 전체 reorder ID 계약을 보존한다. UI의 방어는 서버 인가를 대체하지 않으며 서버 구현 상세는 B05/B06에서 대조해야 한다.
- 개선 방향/효과: 정책 helper를 화면에 재복제하거나 DTO에 없는 queueStatus를 추측하지 않는다. 현 공유 정책을 유지해 불확실한 snapshot에서 파괴적인 조작을 줄인다.
- 위험/필요 테스트: 변경 위험 높음. 삭제 dialog가 열린 동안 current item/권한/연결 상태가 바뀌는 실제 UI 테스트, pending 중 중복 클릭, paused current의 이동/삭제 금지, owner offline 중 신청 정책, 409 후 재조회와 명령 미재전송을 확인해야 한다. 현재 테스트의 소스 정규식 검사는 클릭 흐름의 실행 검증이 아니다.

**다음 재개 지점:** AUDIT_PROGRESS.md CP-08의 B05 파일 목록. F05 지정 정적 범위만 완료이며 서버 정책·스케줄러·브라우저 검증과 전체 감사는 진행 중이다.

## CP-09 — B05 등록 정책·메타데이터 부분 검토 (2026-11-12)

새 확정 결함 없음. 누적 20개, 수정 0개. B05 전체 완료와 테스트 실행 통과를 뜻하지 않는다.

### 별도 AddTxService와 사전/최종 검증은 유지한다

- 근거: `backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:70`의 add는 NOT_SUPPORTED로 외부 API를 호출한다. `StudyRoomPlaylistAddTxService.java`는 사전 조회와 방 행 잠금 후 최종 등록을 별도 트랜잭션으로 처리한다. `StudyRoomPlaylistAddTxServiceTest.java`는 preflight 이후 소속/중복이 바뀌는 경우를 검증한다.
- 판단/개선 방향: 이 서비스 분리는 호출 전달만 하는 불필요한 추상화가 아니다. 통합 후 같은 객체 내부 호출로 바꾸는 식의 단순화를 피하고 트랜잭션 경계를 유지한다. #9의 미사용 의존성 정리와 서비스 자체 제거를 구별한다.
- 예상 효과/위험: 외부 API 응답 대기 동안 DB 잠금을 오래 점유하지 않으면서 저장 직전의 가입/방 상태/중복/개수/간격을 검증한다. 변경 위험 높음.
- 필요한 테스트: 실제 Spring proxy를 경유한 외부 호출 중 트랜잭션 부재, API 대기 중 탈퇴·watch 비활성화·동일 영상 추가, 동시 등록의 개수/간격 제한, cooldown 쓰기 실패 시 영상 INSERT rollback과 이벤트 미전송. Mockito 호출 순서 검사는 이 DB 검증을 대신하지 않는다. 통합 테스트 상세 대조는 다음 체크포인트에 남겼다.

### metadata DTO·표준 라이브러리 사용과 검증 경계

- 근거: `studyroom/service/YoutubeVideoIdParser.java`, `studyroom/youtube/YoutubeVideoMetadataClient.java`, `YoutubeDataApiConfig.java`, `ValidatedYoutubeVideo.java`(backend/src/main/java/com/notgae/backend 기준).
- 판단: URI/URLDecoder·Duration·record를 이미 사용한다. URL에서 받은 호스트로 직접 HTTP 요청하지 않고 추출한 ID를 고정 API 주소에 전달한다. metadata의 ID 일치·공개 여부·embed 가능·live 여부·duration·제목을 확인한다. 입력 URL 검사, 외부 응답 검사, 저장 정책은 서로 다른 경계이므로 한쪽 검증만 남기지 않는다.
- 개선 방향/효과: 별도 Mapper/인터페이스 추가 이득은 확인하지 못했다. #12의 미사용 limiter 전달 메서드 후보와 실제 policy.validateDuration 호출은 구별한다. Unicode code point 기준 제목 길이 조정도 단순 substring으로 바꾸지 않는다.
- 위험/필요 테스트: 변경 위험 중간. 현재 읽은 parser/metadata 테스트 외에 누락 필드·잘못된 ID 응답·duration overflow·Unicode 경계·API timeout을 대조해야 한다. mock 서버 테스트에 없는 경로를 전체 테스트 부재라고 단정하지 않는다. 운영 API 호출 및 timeout 동작은 미실행이다.

### 후속 조사 후보 — 성공 cooldown과 외부 요청 제한의 차이

- 관찰 파일: `StudyRoomPlaylistService.add`, `StudyRoomVideoRequestLimiter.validatePreflight/recordAcceptedLocked`, `V10__create_video_request_cooldowns.sql`.
- 관찰: 마지막 성공 시각은 INSERT 후 같은 트랜잭션에서 기록된다. 잘못된 영상의 metadata 거부는 이 기록까지 도달하지 않는다. 여러 요청이 첫 성공 전에 preflight를 통과할 수도 있다. 저장 정합성 보호와 외부 호출량 보호는 다른 문제다.
- 미확정: 컨트롤러·프록시·배포 정책과 관련 통합 테스트 대조가 남아 있어 정식 결함 번호를 부여하지 않았다. 다음 단계에서 동일 가입자의 반복 실패 요청에 대한 외부 호출 횟수와 제한 경로를 확인한다. 개선이 필요하더라도 기존 성공 간격/rollback 계약을 실패 간격으로 임의 변경하지 않는다.

**다음 재개 지점:** CP-09의 B05 DB 통합 테스트부터. 정확한 완료 파일과 부분 정독 행은 AUDIT_PROGRESS.md에 기록했다.

## CP-10 — B05 동시성·도메인·DB 제약 대조 (2026-11-12)

누적 확정 발견 20개, 수정 0개. 다음 내용은 보존 판단과 추가 조사 후보이며 테스트 실행 통과가 아니다.

### rollback 테스트의 확인 범위와 한계

- 근거: `backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistConcurrencyIntegrationTest.java:472`는 addValidated 이후 외부 트랜잭션을 rollbackOnly로 설정하고 항목·cooldown·STOMP 발송 부재를 확인한다. 삭제/재정렬 경합과 watch OFF/등록 경합도 같은 파일에 있다.
- 판단: CP-09의 Mockito 단위 테스트보다 넓은 DB 검증이 존재한다. 다만 rollbackOnly 시나리오를 cooldown SQL 자체 실패 주입이나 commit 실패 검증과 동일시하지 않는다. 두 작업 동시 출발 테스트는 외부 API 대기 중 특정 상태 변경 순서를 강제하는 테스트와도 다르다.
- 개선 방향/효과: 기존 경합·rollback 테스트를 보존하고 수정 대상에 맞춰 실패 지점을 제어하는 테스트를 추가한다. 변경 위험 높음. API 대기 중 권한 회수·실제 cooldown 기록 실패·커밋 실패 후 이벤트 미전송을 필요 테스트로 유지한다. 이번에는 실행하지 않았다.

### 재정렬 및 종료 처리의 DB 제약은 단순화 대상이 아니다

- 근거: `backend/src/main/resources/db/migration/V7__create_study_room_playlist.sql`, `V9__study_room_video_queue.sql`, `V12__cancel_playlist_on_room_close.sql`; `backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java`; `backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepositoryIntegrationTest.java`.
- 판단: 순서를 맞바꾸는 동안만 UNIQUE 검사를 미루고 최종 IMMEDIATE로 검사한다. PLAYING 한 건 제약, current item FK 및 original item 이력 유일성은 각기 다른 정합성을 보호한다. FinishService의 이력 저장→재생 중지/FK 해제 flush→항목 삭제 순서를 줄이면 회귀 가능성이 있다.
- 개선 방향/효과/위험: 현재 제약과 순서를 보존한다. 변경 위험 높음. 재정렬 중 실패 rollback, current item 순서 유지, 종료 중 이력 저장/삭제 실패, 같은 원본 중복 종료·방 폐쇄 이력은 DB 통합 검증을 유지해야 한다. 단위 테스트에서 flush 호출 확인만으로 실제 FK 검증을 완료했다고 하지 않는다.

### 조사 후보: metadata 정규화와 저장 검증의 Unicode 길이 단위 차이

- 근거: `backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java`의 normalize는 codePointCount/offsetByCodePoints로 최대 255 문자를 반환한다. `backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java`의 setValidatedMetadata는 title.length()/channelTitle.length() > 255를 거부한다. `StudyRoomPlaylistAddTxService.addValidated`가 이 값을 그대로 전달한다.
- 구체 조건: 보조 평면 문자 U+1F600 128개는 code point 128개지만 UTF-16 길이는 256이다. 그런 metadata는 정규화를 통과하고 저장 전 IllegalArgumentException을 일으킨다. 코드상의 두 검증 계약 불일치는 확인했으나 해당 길이의 제목/채널명이 실제 YouTube API에서 반환 가능한지는 확인하지 않았다. 운영 결함으로 단정하거나 확정 발견 수에 포함하지 않는다.
- 개선 방향/예상 효과: 외부 응답의 실제 상한을 먼저 확인한다. 도달 가능한 경우 저장과 정규화의 길이 단위를 통일해 유효한 metadata 거부를 막는다. 단순 substring으로 surrogate pair를 자르는 수정은 피한다. 변경 위험 낮음~중간, 실제 영향도 미확정.
- 필요한 테스트: ASCII/한글/보조 평면 문자 혼합의 경계, 정규화 결과를 실제 item.setValidatedMetadata와 DB 저장까지 전달하는 테스트. CP-09에서 읽은 metadata 테스트에는 이 경계 시나리오가 없었다. 다른 테스트 전체에 없다고 단정하지 않는다.
- 이전 CP-09의 Unicode 보존 판단 보완: 정규화 자체만 확인한 판단을 저장 계층까지 안전하다는 뜻으로 확대하지 않는다.

**다음 재개 지점:** CP-10의 B05 persistence/HTTP 테스트 잔여. CP-09 외부 호출량 제한 후보는 여전히 미확정이다.

## CP-11 — B05 HTTP·persistence 완료 및 후속 발견 (2026-11-12)

### 21. 실패한 영상 신청을 반복하면 외부 메타데이터 조회가 매번 발생한다

- 분류/증거: Should fix. 저장소에 포함된 단일 backend+nginx 구성과 코드 경로에서 확인한 외부 호출량 보호 누락. 실제 부하·운영 할당량 소진·장애는 재현하지 않았다. 사용자 지시의 누적 체크포인트에 따라 기존 20개 번호를 유지하고 추가한다.
- 근거 파일: `backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java:104`, `StudyRoomPlaylistAddTxService.java:161`, `StudyRoomVideoRequestLimiter.java:174` 및 133행; `frontend/nginx.conf`, `backend/src/main/java/com/notgae/backend/config/SecurityConfig.java`, `studyroom/filter/StudyRoomRecoveryGateFilter.java`.
- 구체 조건/문제: 가입 회원이 watch ON인 방에서 최근 성공한 등록이 없고 대기열이 차지 않은 상태로, URL 형식은 맞지만 metadata 검증에서 거절되는 영상을 반복 신청한다. preflight는 성공 시각만 확인하며 metadata가 실패하면 recordAcceptedLocked에 도달하지 않는다. 따라서 다음 요청도 외부 조회를 수행한다. 동시 요청도 첫 성공 이전에는 여러 개가 preflight를 통과할 수 있다. 저장 정합성은 최종 잠금으로 보호되지만 외부 호출량은 그 잠금으로 제한되지 않는다.
- 범위/한계: 저장소 nginx에는 해당 호출 제한이 없고 SecurityConfig는 인증/인가, RecoveryGateFilter는 복구 준비 여부만 검사한다. 관련 filter/interceptor/rate-limit 구현 검색과 실제 등록 경로에서 별도 시도 제한을 찾지 못했다. 저장소 밖의 프록시/WAF/운영 제한 유무는 미확인이다. 무인증 사용자가 호출할 수 있다는 주장은 아니다.
- 개선 방향: 성공 등록 cooldown과 별도로, 인증된 회원의 외부 metadata 조회 시도를 원자적으로 제한하는 작은 경계를 preflight 이후·외부 호출 직전에 둔다. 동일 회원의 진행 중 조회 중복 억제도 함께 검토한다. 기존 성공 간격 기록을 실패 시에도 갱신하는 변경이나 외부 호출 동안 DB 방 잠금을 잡는 변경은 피한다. 기존 API 필드와 성공/rollback 계약을 유지하되 추가 429 정책의 적용 범위는 승인 시 명시한다.
- 예상 효과: 반복 실패·빠른 재시도에서 외부 요청과 연결 점유를 줄여 다른 회원의 영상 등록에 미치는 영향을 낮춘다. 구체적인 할당량 수치나 비용 절감량은 산정하지 않았다.
- 위험도: 방치 중간(외부 서비스 자원 사용·가용성), 변경 중간(정상 재시도·다중 탭·제한 상태 저장). 제한 실패를 성공으로 취급하거나 기존 DB 최종 검증을 제거하면 안 된다.
- 필요한 테스트: 같은 회원의 연속 metadata 거절/503와 병렬 요청에서 외부 호출 횟수 상한, 제한 만료 후 복구, 다른 회원 영향, 비가입/잘못된 URL은 외부 호출 전에 거부, 외부 실패 시 영상·성공 cooldown 미저장, 등록 직전 권한 회수와 DB rollback 보존. 실제 외부 API에 부하를 보내지 않고 mock 응답과 제어된 동시성으로 먼저 검증한다.
- 기존 테스트 의미: `StudyRoomPlaylistPersistenceIntegrationTest.java`의 add_youtubeApiFailure_doesNotSaveAnything는 실패 시 cooldown도 0개임을 검증한다. add_secondRequestWithin30Seconds_returns429는 성공한 첫 요청 뒤의 제한이며, concurrentAdd_sameMember_onlyOneRequestSucceeds는 DB 등록 한 건만 확인한다. 이들을 실패 반복 시 외부 호출 제한의 증거로 사용하면 안 된다.

### CP-09/10의 테스트 미확인 범위 보강

- `StudyRoomPlaylistPersistenceIntegrationTest.java`에는 실제 Spring proxy를 경유한 metadata mock 안에서 isActualTransactionActive()==false를 확인하는 검증이 있다. 따라서 해당 테스트 존재는 이제 확인했지만 실행 통과는 미검증이다.
- 같은 테스트의 종료/재신청은 repository 직접 조합이다. 실제 FinishService 호출 중 실패 주입·트랜잭션 rollback 검증까지 완료한 것은 아니다(B06 잔여).
- `StudyRoomPlaylistHttpIntegrationTest.java`는 실제 쿠키 HTTP 테스트이며 controller slice와 역할이 다르다. 네트워크 테스트의 probe는 구독 준비를 확인하므로 단순 중복/불필요한 대기 코드로 삭제하지 않는다.
- `StudyRoomPlaylistEventListener.java`의 AFTER_COMMIT 전송 실패 로깅은 이미 커밋된 DB 명령을 다시 실패/재시도시키지 않기 위한 분리다. frontend의 재연결 REST 복구와 함께 보존한다. 무조건 예외 재전파로 통일하지 않는다.

누적 확정 발견 21개, 수정 0개. CP-10 Unicode 후보는 별도 미확정 상태 유지. **다음 재개 지점: B06 재생·자동재생·스케줄러·복구.**

## CP-12 — B06 중간 보존 판단

- #6 재확인: StudyRoomOwnerConnectionRegistry의 runIfOnline/runIfStillOffline은 전역 synchronized 안에서 외부 action과 DB 트랜잭션 완료까지 기다린다. ControlService·OnlineQueuePlaybackService·GraceCoordinator에서 실제로 이 경계를 사용한다. 회원별 분리 시 단순 isOnline 조회 후 잠금 해제로 바꾸지 않는다.
- owner/recovery 단위 테스트는 오래된 generation 무시, 취소된 작업 실행 차단, DB 중단 작업 실패 후 재예약, 복구 멱등성 및 persisted position을 검증하도록 작성되어 있다. 단순히 중복 검증이나 긴 코드라고 삭제할 대상이 아니다. 테스트 실행 없음.
- 미확정 후보: disconnect에서 registry 변경 후 방 조회 실패 시 유예 작업 자체가 예약되지 않는 경로. Coordinator의 DB 재시도는 이미 예약된 작업의 pause 실패만 다룬다. 후속 네트워크 테스트와 대조 중이며 아직 확정 수(21개)에 포함하지 않는다.
- B06 전체 완료 아님. 상세 열람 파일은 CP-12 진행 기록 참조.
## CP-13 — B06 장애 경로 확인

### 22. 마지막 방장 연결 종료 직후 DB 조회가 실패하면 offline 유예 작업이 예약되지 않는다

- 분류/증거: Should fix. 정적 호출 경로로 확인한 장애 복구 누락이며 DB 장애를 실행 재현한 것은 아니다. CP-12 후보를 승격한다.
- 근거: backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java:61, :70, :75; realtime/presence/service/StudyRoomOwnerConnectionRegistry.java의 disconnected; StudyRoomOwnerOfflineGraceCoordinator.java:81 및 :230; studyroom/service/StudyRoomOwnerOfflineTxService.java:29.
- 문제: registry.disconnected가 마지막 세션을 제거한 뒤 findActiveOwnedRoomId가 예외를 던지면 이벤트 발행에 도달하지 않는다. 유예 예약 자체가 없으며 같은 세션의 중복 disconnect는 registry가 무시한다. coordinator의 retry는 이미 예약된 작업 안에서 pause 트랜잭션이 실패한 경우만 처리한다. DB가 회복돼도 이 경로만으로 자동재생 OFF/PAUSED 전이가 복구되지 않는다.
- 영향/한계: 현재 영상은 유예 시간에 멈추지 않고 길이 도달까지 진행할 수 있다. 완료 스케줄러의 offline guard는 다음 영상 시작을 막지만 자동재생 ON 설정을 OFF로 고치지 않는다. 이후 재접속 시 idle 스캔이 다음 영상을 시작할 가능성도 있다. 서버 재시작 복구나 후속 정상 disconnect는 별개 회복 경로이므로 영구적으로 항상 멈추지 않는다고 단정하지 않는다.
- 개선 방향: memberId/generation을 가진 미처리 연결 전이를 DB 조회 이전부터 추적하고, 조회 실패를 제한된 재시도로 복구하거나 offline 상태와 DB를 주기 대조한다. 최신 generation과 방 소유/활성 상태를 매번 재검증하고 재접속·방 폐쇄 후 오래된 작업은 버린다. 중복 disconnect 무시 장치나 DB 잠금을 제거하는 해결은 피한다.
- 예상 효과: 짧은 DB 장애가 유예 일시정지 누락으로 이어지는 것을 막는다. API 응답 필드/기존 revision 계약은 유지할 수 있다.
- 위험도: 방치 중간(공유 재생 정책 불일치), 변경 높음(재접속·세대·예약 수명·중복 처리 경합).
- 필요한 테스트: 마지막 disconnect의 findActiveOwnedRoomId에 일회 실패 주입 후 DB 회복 시 단 한 번 pause, 중복 disconnect, 실패 중 재접속으로 stale retry 무효화, 방 폐쇄/소유 변경 시 no-op, 여러 탭 중 한 탭 종료는 미예약, 기존 pause 실패 재시도와 중복되지 않음. 서비스 mock 테스트와 실제 DB/소켓 장애 시험을 구분한다.
- 기존 테스트: OwnerStompConnectionListenerTest·OwnerOfflineGraceCoordinatorTest·OwnerOfflineNetworkIntegrationTest와 StompNetworkIntegrationTest를 대조했다. 조회 실패 이전의 전이 복구 검증은 발견하지 못했다. coordinator의 pause 실패 재시도 검증을 이 문제의 테스트로 간주하지 않는다.

### B06 기존 증거 보강

- StudyRoomPlaybackEventIntegrationTest의 이력 INSERT 충돌은 실제 DB 제약 실패 뒤 폐쇄 전체 rollback과 이벤트 부재를 검증하도록 작성돼 있다. CP-11의 FinishService 통합 대조 미확인 범위를 보완했다. 종료의 모든 실패 지점/실제 커밋 장애까지 검증됐다는 뜻은 아니다.
- StudyRoomAutoPlaybackRevisionIntegrationTest의 HTTP 경합·트랜잭션 경합은 두 revision 보존 근거다. ControllerTest의 mock play 성공 응답은 실제 서비스에서 QUEUED 수동 play를 허용한다는 증거가 아니다.
- 코드 단축을 위해 queue/finish/online guard 트랜잭션 경계를 합치거나 긴 통합 테스트를 삭제하지 않는다. 누적 확정 발견 22개, 수정 0개. 다음 B01.
## CP-14 — B01 인증·회원 검토

- 확정 발견 22개 유지. #7의 find-then-save 경합은 OAuthMemberService.getOrCreate의 실제 호출과 unique(provider, provider_id)를 재확인했다. 별도 새 번호를 붙이지 않는다.
- OAuth2UserInfo/Google/Naver 구현은 실제 provider 응답 형식 차이를 처리한다. 이를 단일 무검증 Map이나 cast로 합쳐 코드량을 줄이지 않는다. record DTO의 from 메서드와 읽기 트랜잭션도 유지 가능하다.
- 추가 확인 필요: Naver response Map 외의 필수 문자열/길이 검증은 없고 OAuthMemberService가 null 값을 그대로 Member 생성/갱신으로 전달한다. DB 제약이 실패를 막지만 친절한 인증 실패 처리까지 보장하지 않는다. 외부 provider가 어떤 동의 거부 응답을 반환하는지 확인하지 않았으므로 새 운영 결함으로 확정하지 않았다.
- 개선 방향/효과/위험/검증: provider별 필수 식별자와 선택 프로필 정책을 문서화한 후 OAuth2AuthenticationException 매핑을 검토한다. 오류 복구 개선 효과, 변경 위험 중간. 없는 이메일을 임의 생성하거나 providerId 대신 이메일로 계정을 합치지 않는다. 동의 거부·누락·타입/길이 경계·동일 provider 동시 최초 로그인·다른 provider 동일 이메일·기존 회원 프로필 갱신 rollback 시험이 필요하다.
- tests/auth.test.mjs의 세션 종료 재조회는 보존하되 실제 callback/HTTP session/socket 통합 테스트를 대체하지 않는다. 새 테스트나 소스는 작성하지 않았다. 다음 B02.
## CP-15 — B02 방 관리·검증·중복 검토

- 확정 발견 22개 유지. #1의 공부 정산 누락을 StudyRoomModerationServiceTest 전체 및 CP-07 통합 검토와 대조했다. STUDYING/PAUSED의 도메인 accumulatedSeconds 검증은 유지하면서 segment·일별 통계 일치 검증을 추가해야 한다.
- 보존/근거: StudyRoomService의 가입·탈퇴·폐쇄와 StudyRoomModerationService의 강퇴·밴·해제는 같은 회원→방 잠금 순서를 따른다. 공통 검증 메서드 추출 시 호출 순서/예외 status/title/트랜잭션을 변경하지 않는다. 회원 존재, 방 소유·활성 상태, 금지된 자기 강퇴, 가입 여부는 각기 다른 계약이다. 별도 범용 Validator/Mapper 계층을 추가할 근거는 없다.
- RoomJoinAttemptLimiter는 Lua에서 INCR과 최초 EXPIRE를 묶는다. 성공 DB 트랜잭션과 달리 실패 비밀번호 시도도 소비하는 게 목적이므로 rollback에 맞춰 Redis 횟수를 되돌리지 않는다. RoomJoinAttemptLimiterTest는 실제 Redis Lua/TTL 검증이 아니다. 향후 실제 Redis 병렬 5/6번째, 최초 TTL 설정·미연장, 만료 복구, 연결 예외 차단을 검증한다. 변경 위험 높음, 보존 시 효과는 제한 우회 방지.
- RedisConfig의 transactionAware와 detail TTL 5분을 확인했다. 반복되는 @CacheEvict는 이름이 같아도 각 mutation 진입점의 무효화 계약이므로 삭제하지 않는다. 메모리 캐시 DB 테스트는 Redis 직렬화/장애/동시 cache fill 보장 증거가 아니다. 해당 운영 경합은 실행 미검증으로 남긴다.
- 비밀번호 예제는 테스트 fixture로 생성/비교되는 경로임을 확인했다. 외부 서비스에서 재사용됐는지까지 조사한 것은 아니므로 실제 자격증명 여부를 일괄 단정하지 않는다. 검사 도구나 Git 이력을 변경하지 않았다.
## CP-16 — X01 배포·의존성·DB 검토

### 23. 캐시 퇴거 정책이 비밀번호 시도 제한 기록도 지울 수 있다

- 분류/증거: Should fix. 설정과 코드로 확인한 제한 상태 보존 위험, 실제 메모리 압박 재현 없음.
- 근거 파일: docker-compose.yml의 redis --maxmemory 256mb / --maxmemory-policy allkeys-lru; backend/src/main/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiter.java:19 및 acquire/Lua INCR; config/RedisConfig.java의 같은 기본 connection factory.
- 문제: 캐시와 가입 시도 횟수가 같은 Redis에 저장된다. 메모리 압박으로 아직 TTL 600초가 남은 attempt 키가 퇴거되면 다음 INCR는 새 횟수 1부터 시작하므로 10분에 5회라는 제한이 느슨해질 수 있다. Redis 연결 실패 시 차단하는 기존 로직도 정상 응답하는 키 소실은 구별하지 못한다. [Redis 공식 eviction 설명](https://redis.io/docs/latest/develop/reference/eviction/)의 allkeys-lru 정책과 저장소 경로를 연결한 판단이다.
- 범위/한계: 일반 부하에서 256MB 도달을 관찰한 것은 아니며 특정 사용자가 쉽게 메모리를 채울 수 있다고 입증하지 않았다. 운영 별도 Redis/override 유무도 미확인. 저장소 Compose 구성에서 발생 가능한 보안 제한 약화다.
- 개선 방향: 제한 상태를 캐시 퇴거와 분리해 저장하거나 전용 noeviction Redis와 용량/오류 정책을 둔다. 같은 인스턴스에서 DB 번호나 key prefix만 바꾸는 것은 충분하지 않다. volatile 정책도 attempt에 TTL이 있으므로 그대로 적용하면 보호되지 않는다. 기존 실패 시 차단·원자 INCR/EXPIRE·정상 TTL 계약을 유지한다.
- 예상 효과: 캐시 부하가 비밀번호 시도 횟수를 초기화하는 경로 제거. 위험도: 방치 중간, 변경 중간~높음(저장소 분리·가용성·용량·배포).
- 필요한 테스트: 격리 Redis에서 작은 maxmemory로 TTL 전 attempt 키 퇴거/재허용을 재현하고 수정 후 제한 유지 확인, 5/6번째 경계·병렬 요청·TTL 만료, 저장소 unavailable/noeviction 오류 시 허용하지 않음, 캐시 부하가 제한 상태에 영향 없음. 운영 Redis를 사용한 부하 실험은 하지 않았다.

### 보존 및 별도 검증

- DB 제약과 @Version/행 잠금은 중복 방어라도 다른 실패 범위를 다루므로 유지한다. 이미 적용된 migration을 줄이거나 재작성하지 않는다. 기존 데이터 migration/rollback 및 쿼리 계획은 실제 DB 검증이 필요하다.
- Post/Comment/Repository는 API에서 쓰이지 않는 기반 코드지만 JPA 스캔·매핑·스키마 참조가 있다. 사용 계획과 데이터 보존 정책 없이 제거하지 않는다. 명시적인 REST 기능 버그나 성능 결함으로 세지 않는다.
- 자동재생 기능 플래그 및 .env.example 누락은 CONFIGURATION에서 이미 안내한다. 배포 기본값은 의도 확인이 필요하며 기능을 무조건 켜거나 소스 수정하지 않았다. TLS/forwarded header·쿠키 운영 속성은 실제 ingress가 없으므로 결론 보류.
- 누적 확정 발견 23개, 수정 0개. 외부 의존성 최신 취약점 스캔은 수행하지 않았으며 안전 판정을 내리지 않는다. 다음 X02/T01.
## CP-17 — X02 도구·스타일 검토 보강

- 누적 확정 발견 23개 유지. 보고서 생성 도구는 앱 정합성 검증 도구가 아니다. generate.mjs의 walk는 Git ignore와 별도로 로컬 트리를 열거하며 Java/TS 본문을 문서에 추출한다. 향후 재생성 전에 출력 범위·임시 catalog 최신성·로컬 파일 포함 범위를 확인해야 한다. 이번에는 실행하거나 기존 문서를 덮어쓰지 않았다.
- 근거/문제: frontend/tests/room-policy-preview.mjs는 현재 영상 DELETE 시 중지/삭제하고 수동 play를 허용하는 과거 정책을 구현한다. 현재 StudyRoomPlaylistService/PlaybackService는 current item DELETE·QUEUED 수동 play를 409로 막는다. browser 도구의 mock은 skip마다 auto revision까지 증가시켜 현재 서버와 다르다. 이는 개발 fixture의 계약 차이이며 운영 API 결함으로 분류하지 않는다.
- 개선 방향/효과/위험/테스트: preview를 현재 계약에 맞추거나 과거 화면 전용임을 명확히 표시한다. API 정책 오인 방지 효과, 변경 위험 중간(과거 비교 화면 깨짐). 실제 서버 계약 테스트와 UI mock 검증을 분리하고 DELETE/current-item·skip 두 revision·watch OFF 위치 보존을 교차 대조한다. 기존 fixture 로그를 서버 검증 통과 증거로 쓰지 않는다.
- 단순화 후보: RoomPlaylist.css는 동일 selector의 기본 규칙 뒤 덮어쓰기를 누적한다(playlist-panel, playlist-item-info, 480px playlist-input-row 등). App.css의 모바일 fixed timer는 RoomPlaylist.css의 더 구체적인 static 규칙으로 재정의된다. 한 컴포넌트 스타일이 timer/chat까지 바꾸는 연결을 문서화하고 같은 적용 범위의 최종 선언을 묶을 수 있다. 가독성 개선, 변경 위험 중간. 320/390/767/768/1023/1400px, chat 접기·모바일 키보드·테마·focus/reduced-motion 회귀 확인 전 중복 문자열만 보고 제거하지 않는다. 실제 UI 결함 확정은 아님.
- ThemeProvider의 localStorage 예외 처리는 현재 탭 테마 변경을 보존한다. React StrictMode와 effect 정리는 삭제 대상이 아니다. SVG 예제의 미사용 import 검색은 빌드/배포 확인 전 삭제 승인으로 취급하지 않는다. 다음 T01.

## CP-18 — 최종 범위·미확정 후보 정정·후속 순서

- 지정 정적 범위 14개 완료. 누적 검토 항목 23개, 수정 0개. 각 항목의 정적 근거와 실행 재현 필요성을 구별한다. 최초 보고서의 16개 요약은 역사적 수치이며 현재 합계가 아니다. 테스트 74개 backend / 26개 frontend 및 frontend 도구 4개를 체크포인트와 대조했지만 실행 결과는 없다.
- Unicode 후보 정정: [YouTube videos 공식 문서](https://developers.google.com/youtube/data/reference/rest/v3/videos?hl=en)는 snippet.title을 최대 100 characters로 제한한다. 따라서 128개 emoji 제목으로 UTF-16 255 경계를 넘는 예는 정상 API 제목의 도달 가능성을 입증하지 못한다. normalization의 code-point 길이와 entity의 UTF-16 길이 차이는 소스상 존재하지만 이것만으로 실제 영상 등록 결함을 확정하지 않는다. [channels 공식 문서](https://developers.google.com/youtube/data/reference/rest/v3/channels)의 brandingSettings.channel.title 제한은 별도 필드이므로 snippet.title/channelTitle의 보편적 상한으로 대체하지 않는다. channelTitle 경계는 미확정이며 실제 API 호출 없음. 향후 계약상 허용되는 응답 fixture로 검증할 때만 판단을 보강한다.
- 보존 결론: DTO record/projection, OAuth provider 인터페이스, Spring repository, 트랜잭션·@Version·행 잠금·DB 제약, AFTER_COMMIT, revision 비교·늦은 콜백 방어는 코드 줄 수를 이유로 제거하지 않는다. 테스트 파일 수나 반복 문장만으로 검증 삭제를 권하지 않는다.
- 후속 우선순위: #1~4의 정합성·권한·CSRF·로그 위험부터 승인 검토. #21~23은 외부 호출 실패·disconnect DB 장애·Redis 메모리 압박 경로를 격리 재현한다. 단순화 #9~16은 해당 안전장치 및 API 계약을 보존하면서 별도 승인 단위로 다룬다. #3은 클라이언트 요청 계약 강화가 필요한 보안 변경이며 무변경 리팩터링으로 취급하지 않는다.
- 검증 한계: 운영 설정/실제 자격증명 재사용, 실제 브라우저·OAuth·YouTube·DB·Redis, 부하·최신 CVE 및 전이 의존성 소스는 검증하지 않았다. 기존 fixture/QA 산출물은 이번 통과 증거가 아니다. 소스 동일성 확인은 실행 안정성 보증이 아니다.
- 최종 기준: HEAD 897f9a0706ab1a643da4c004b304ff8b1e82bdff, integration/studycaffe-history-cleanup, 기준 404개 해시 변경 0개. 보고서 두 개만 작성. 다음 재개는 AUDIT_PROGRESS.md의 CP-18 및 후속 검증 목록을 따른다.

## CP-19 — 소스 재대조 및 OAuth 미확정 후보 보강

### 24. 제공되지 않은 OAuth 프로필을 필수 회원 필드에 그대로 저장한다

- 분류/증거: Should fix. 제공자 공식 계약과 코드·DDL을 대조한 조건부 로그인 실패 경로. 운영에서 실제 발생했거나 callback HTTP 상태를 재현한 것은 아니다. CP-14/18의 OAuth 누락 후보 중 Naver 선택 제공 경로를 구체화했다.
- 근거 파일: backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java:30, :35; member/service/OAuthMemberService.java:30, :39; member/domain/Member.java:33, :36, :76; backend/src/main/resources/db/migration/V1__create_study_cafe_schema.sql:5. CustomOAuth2UserService는 누락 정책 처리 없이 회원 서비스로 전달한다.
- 문제/구체 사례: Naver 애플리케이션에서 이메일 또는 이름이 추가 제공 항목이고 사용자가 제공을 거부하면, 유효한 id는 있지만 email 또는 name은 없는 프로필 응답이 가능하다. mapper는 null을 반환하고 신규 가입은 그 null을 INSERT한다. 기존 회원도 updateOAuthProfile이 저장된 값을 null로 덮어쓰므로 트랜잭션 flush/commit에서 NOT NULL 제약과 충돌해 로그인 완료가 실패한다. 롤백되므로 기존 DB 값이 실제로 null로 훼손됐다고 주장하지 않는다.
- 외부 근거: [Naver 공식 개발가이드 3.3.4~3.3.5](https://developers.naver.com/docs/login/devguide/devguide.md)는 추가 항목의 제공 여부를 사용자가 선택하며 거부한 정보는 프로필 API에서 얻을 수 없다고 명시한다. application.yml의 scope 선언만으로 개발자 콘솔 필수/추가 제공 설정이나 사용자 동의를 증명할 수 없다. 실제 콘솔은 미확인이다.
- 개선 방향: 회원 저장 전에 필수 정보 누락 정책을 명시한다. 현재 DB/API 계약을 유지하는 최소 변경은 누락을 OAuth 인증 오류로 변환하고 안전한 재동의/오류 안내로 종료하는 것이다. 신규 보충 입력 흐름, nullable 스키마, 기존 값 유지 정책은 별도 제품·개인정보 처리 결정 후 적용한다. 제공 거부를 무시해 과거 값을 무조건 재사용하거나 가짜 이메일 생성·email 기반 계정 병합으로 해결하지 않는다. provider+providerId 식별과 역할·트랜잭션 경계 유지.
- 예상 효과: 정상적인 정보 제공 거부를 예측 가능한 로그인 결과로 처리하고 DB 예외에 의존하는 가입/재로그인을 줄인다. 위험도: 방치 중간 / 변경 중간~높음(인증 실패 UX 및 필수 정보 정책). API/회원 필드 변경은 이번 승인 범위 밖이다.
- 필요한 테스트: 유효 id + email 누락/name 누락/둘 다 누락을 각각 신규·기존 회원으로 검증한다. 실제 PostgreSQL에서 예외 시 기존 값 보존과 신규 row 미생성, 선택한 인증 실패 경로와 로그인 성공 처리 미호출을 확인한다. 모두 제공한 정상 가입·재로그인, provider가 다른 같은 email, #7 동시 최초 가입도 회귀 검증한다. 테스트 파일의 OAuthMemberService/getOrCreate/NaverOAuth2UserInfo/GoogleOAuth2UserInfo 직접 참조 검색 결과 없음. 실행하지 않았다.
- 구분: [Google OIDC 문서](https://developers.google.com/identity/openid-connect/openid-connect?hl=en)의 name 비보장 설명은 ID token 문맥이다. 현재 DefaultOAuth2UserService의 UserInfo 응답에 그대로 전용해 Google 운영 재현까지 확정하지 않는다. Google 및 길이 경계는 추가 확인 대상으로 남긴다.

- 누적 24개 검토 항목, 수정 0개. 404개 해시 불일치 0개, 추적 파일 수 404개, HEAD/브랜치 동일. 문서 두 개 이외 수정 없음. 기존 14개 정적 단위 완료 상태 유지; 실행/운영 검증은 여전히 미완료다.


## CP-20 — 잔여 외부 계약 확인 및 증거 대기 조건

- 재개 검증: 기준 404개 SHA256 변경 0개, 추적 파일 수 404개, 동일 HEAD/브랜치. 기존 14개 정적 단위 및 #1~24를 재사용한다. 새 확정 발견 없음, 누적 24개·수정 0개.
- #24 보강: [OIDC Core 5.3.2 및 5.4](https://openid.net/specs/openid-connect-core-1_0.html#UserInfoResponse)는 UserInfo에서 요청한 일부 claim을 생략할 수 있으며 profile/email scope를 voluntary claim 요청으로 설명한다. 이는 ID token만의 설명과 구별되는 근거다. 다만 일반 표준을 Google 특정 계정의 실제 누락 응답 재현으로 취급하지 않는다. 유효 sub와 누락 name/email의 저장 실패에 대한 #24 테스트 행렬은 Google mapper에도 적용할 수 있다.
- 버전/엔드포인트 한계: application.yml은 Google scope email/profile과 기본 provider 구성을 사용한다. [Spring 공식 CommonOAuth2Provider 소스(main)](https://raw.githubusercontent.com/spring-projects/spring-security/main/config/src/main/java/org/springframework/security/config/oauth2/client/CommonOAuth2Provider.java)는 Google UserInfo v3와 sub를 지정한다. main은 프로젝트의 해석된 라이브러리 버전 증거가 아니다. [Google OAuth2 v2 discovery](https://www.googleapis.com/discovery/v1/apis/oauth2/v2/rest)는 다른 버전이므로 해당 필드 정의로 v3 필수/선택 값을 확정하지 않는다. 실제 effective ClientRegistration과 provider 응답이 있어야 운영 적용 범위를 확정할 수 있다. openid scope를 임의 추가하면 인증 처리 경로가 달라질 수 있으므로 해결책으로 제안하지 않는다.
- Unicode 후보: YoutubeVideoMetadataClient.normalize는 code point 255개, StudyRoomPlaylistItem.setValidatedMetadata의 192/199행은 UTF-16 length 255를 기준으로 한다. 보충 문자 128개의 가상 channelTitle은 두 경계가 다름을 설명하지만 실제 제공자가 허용하는 채널명인지 입증하지 못한다. [YouTube channels 문서](https://developers.google.com/youtube/data/reference/rest/v3/channels)의 brandingSettings.channel.title 제한을 snippet/channelTitle 전체에 전용하지 않는다. 새 결함으로 승격하지 않는다.
- 향후 경계 검증: 기존 YoutubeVideoMetadataClientTest의 일반 한글 제목/채널명 성공과 오류 테스트는 이 두 단계 길이 일치를 검증하지 않는다. 승인된 테스트 단계에서 BMP 255/256, 보충 문자 127/128, 혼합 문자열, 앞뒤 공백, null 채널명, 빈 제목을 metadata→entity 연계로 확인한다. 외부 계약상 허용 입력과 고의 비정상 fixture를 구분해야 한다. 개선 후보는 길이 단위 명시/일관화이며 가독성·오류 예측성을 높인다. 변경 위험 중간(기존 API 문자열·저장 길이 경계); 운영 결함 또는 무조건 자르기 권고가 아니다.
- 증거 대기: Google 실제 UserInfo 및 YouTube channelTitle 경계는 같은 코드·공개 문서 재독만으로 결론을 바꾸지 않는다. 제공자 계약 변경, 동의된 비식별 응답 fixture, 실제 해석 버전/ClientRegistration 확인 등 새 증거가 있을 때 재개한다. 외부 계정 로그인·인증 API·테스트·서버·설치·훅 실행 없음. 최신 CVE 전수 확인과 운영 환경 검증도 수행하지 않았다.


## CP-21 — 의존성 보안 권고 1차 대조

### 25. lockfile이 Vite 개발 서버 코드 실행 취약점 영향 버전을 고정한다

- 분류/증거: Should fix(개발 환경 의존성). 버전 영향은 확인, 공격 전제 충족·침해·실행 재현은 미확인. 공식 심각도 Critical을 현재 nginx 운영 서비스의 확정 취약점으로 옮겨 적지 않는다.
- 근거 파일: frontend/package-lock.json:2735~2736의 vite 8.2.2, frontend/package.json의 devDependencies vite ^8.2.0 및 dev 명령; frontend/vite.config.ts; frontend/Dockerfile.
- 문제/구체 사례: [공식 GHSA-p4f5-76q4-ffq7](https://github.com/vitejs/vite/security/advisories/GHSA-p4f5-76q4-ffq7)(2026-11-10)은 Vite 8.2.0~8.2.4에 영향을 주며 8.2.5에서 수정됐다고 명시한다. 해당 lock으로 설치한 개발자가 --host 등으로 개발 서버를 네트워크에 노출하면 공격자 HTTP 요청에 의한 개발 서버 코드 실행 위험이 있다. npm ci는 package.json의 허용 범위가 아니라 lock의 8.2.2를 재현한다.
- 적용 범위: 저장소 vite.config.ts/package.json에는 host 노출 설정이 없고 frontend Dockerfile 최종 단계는 nginx 정적 파일 배포다. 이 운영 구성에 Vite dev server가 실행된다고 주장하지 않는다. 실제 개발 실행 옵션·프록시·터널은 확인하지 않았다. 취약점 PoC는 실행하지 않았다.
- 개선 방향: 승인 후 Vite를 해당 권고의 수정 버전(8.2 계열 최소 8.2.5) 이상으로 올리고 lockfile을 함께 갱신한다. 버전 선택 시 나머지 최신 권고 및 플러그인 호환성도 확인한다. package.json만 바꿔 기존 lock을 유지하는 것으로 완료하지 않는다. 개발 서버 외부 노출 없이 필요한 프록시를 유지한다.
- 예상 효과/위험도: 개발 서버 코드 실행 취약점 패치 적용. 방치 위험은 외부 노출 시 높음, 현재 노출 여부 미확인. 변경 위험 중간(빌드·React compiler·Babel/Rolldown 플러그인 호환성). API·인증·STOMP 계약 변경 필요 없음.
- 필요한 테스트: 승인된 환경에서 lock 기준 설치 후 실제 Vite 버전, build/lint/frontend test, 개발 HMR, /api·/oauth2·/login/oauth2·/ws 프록시, nginx 산출물과 경로 새로고침을 확인한다. 보안 회귀 검증은 격리 환경의 무해 fixture로 진행하며 실제 비밀 파일/외부 공개 서버를 사용하지 않는다. 이번 단계에서는 설치·실행·업데이트하지 않았다.

### 대조한 권고와 제외 근거

| 공식 권고 | 저장소 대조 결과 |
|---|---|
| [Vite GHSA-9jrq-w75r-8gcw](https://github.com/vitejs/vite/security/advisories/GHSA-9jrq-w75r-8gcw) | 8.2.2는 영향 범위지만 custom middleware/transformIndexHtml 조건을 저장소에서 찾지 못함. 기본 SPA 구성과 nginx 배포로 현재 적용 결함으로 세지 않음 |
| [Vite GHSA-fx2h-pf6j-xcff](https://github.com/vitejs/vite/security/advisories/GHSA-fx2h-pf6j-xcff) | 영향 8.0.0~8.0.15; lock 8.2.2는 이 권고 범위 밖. Windows라는 이유만으로 적용하지 않음 |
| [Vite GHSA-8g5g-mxqh-grgj](https://github.com/vitejs/vite/security/advisories/GHSA-8g5g-mxqh-grgj) | 영향 6.4.4; 8.2.2는 범위 밖 |
| [React Router GHSA-jjmj-jmhj-qwj2](https://github.com/remix-run/react-router/security/advisories/GHSA-jjmj-jmhj-qwj2) | react-router 영향 7.9.6~7.12.0; lock 7.18.3은 범위 밖. react-router-dom 7.18.3도 권고의 6.x 범위 밖 |
| [Spring CVE-2026-41707](https://spring.io/security/cve-2026-41707/) | DPoP proof decoder 사용 전제. src/build에서 DPoP 및 resource-server 구성 참조 없음. 실제 해석된 Spring Security 버전은 미확인 |
| [Spring CVE-2026-47841](https://spring.io/security/cve-2026-47841/) | WebAuthn + REQUIRED verification + 분산 HTTP session 전제. 해당 인증 구성/Session 의존성 참조 없음. Redis cache 사용만으로 적용하지 않음 |

- 버전 증거: lock packages 195개 엔트리(루트 포함). react/react-dom 19.2.8, react-router/react-router-dom 7.18.3, vite 8.2.2, ws 8.22.0, @stomp/stompjs 7.5.0, bootstrap 5.3.8, leaflet 1.9.4, @babel/core 7.29.7을 읽었다. 이 목록을 읽었다고 모든 패키지 권고를 검증한 것은 아니다. react-server/plugin-rsc 이름의 lock 엔트리 없음; RSC 권고 전부 검토 완료라는 뜻은 아니다.
- 범위 한계: 총 7개 개별 공식 권고 대조(신규 #25 포함). React Router/Spring 보안 목록 전체 페이지·과거 권고·나머지 npm 전이 패키지·OS/JDK/컨테이너·Jackson/Tomcat/Redis 등은 미완료. Gradle을 실행하지 않아 Boot 4.1.1 선언만으로 모든 전이 버전을 확정하지 않았다. 전체 의존성 안전 판정 없음.

## CP-22 — React Router·ws 권고 및 직접 의존성 사용 경로

- CP-21 이후 신규 공식 권고 13개를 대조했다(React Router 9개, ws 4개). 모두 아래 명시한 lock 버전은 영향 범위 밖이다. 새 발견 없음, 누적 25개·수정 0개. 전체 의존성 안전 판정이 아니다.

| 공식 권고 | 패키지 | 관련 영향 범위 | 수정 경계 | 저장소 판단 |
|---|---|---|---|---|
| [GHSA-qwww-vcr4-c8h2](https://github.com/remix-run/react-router/security/advisories/GHSA-qwww-vcr4-c8h2) | react-router | >=7.12.0,<7.18.2 | 7.18.2 | 7.18.3: 범위 밖 |
| [GHSA-chx6-hx7r-mcp5](https://github.com/remix-run/react-router/security/advisories/GHSA-chx6-hx7r-mcp5) | react-router | >=7.0.0,<7.18.0 | 7.18.0 | 7.18.3: 범위 밖 |
| [GHSA-h8fp-f39c-q6mh](https://github.com/remix-run/react-router/security/advisories/GHSA-h8fp-f39c-q6mh) | react-router | >=7.11.0,<7.18.0 | 7.18.0 | 7.18.3: 범위 밖 |
| [GHSA-337j-9hxr-rhxg](https://github.com/remix-run/react-router/security/advisories/GHSA-337j-9hxr-rhxg) | react-router | >=6.4.0,<7.18.0 | 7.18.0 | 7.18.3: 범위 밖 |
| [GHSA-wrjc-x8rr-h8h6](https://github.com/remix-run/react-router/security/advisories/GHSA-wrjc-x8rr-h8h6) | react-router | >=6.0.0,<7.18.0 | 7.18.0 | 7.18.3: 범위 밖 |
| [GHSA-84g9-w2xq-vcv6](https://github.com/remix-run/react-router/security/advisories/GHSA-84g9-w2xq-vcv6) | react-router | >=7.12.0,<7.15.1 | 7.15.1 | 7.18.3: 범위 밖 |
| [GHSA-49rj-9fvp-4h2h](https://github.com/remix-run/react-router/security/advisories/GHSA-49rj-9fvp-4h2h) | react-router | >=7.0.0,<=7.14.1 | 7.14.2 | 7.18.3: 범위 밖 |
| [GHSA-2j2x-hqr9-3h42](https://github.com/remix-run/react-router/security/advisories/GHSA-2j2x-hqr9-3h42) | react-router | >=7.0.0,<7.14.1 | 7.14.1 | 7.18.3: 범위 밖 |
| [GHSA-8x6r-g9mw-2r78](https://github.com/remix-run/react-router/security/advisories/GHSA-8x6r-g9mw-2r78) | react-router | >=7.0.0,<7.15.0 | 7.15.0 | 7.18.3: 범위 밖 |
| [GHSA-96hv-2xvq-fx4p](https://github.com/websockets/ws/security/advisories/GHSA-96hv-2xvq-fx4p) | ws | >=8.0.0,<8.21.0 | 8.21.0 | 8.22.0: 범위 밖 |
| [GHSA-58qx-3vcg-4xpx](https://github.com/websockets/ws/security/advisories/GHSA-58qx-3vcg-4xpx) | ws | >=8.0.0,<8.20.1 | 8.20.1 | 8.22.0: 범위 밖 |
| [GHSA-3h5v-q93c-6h6q](https://github.com/websockets/ws/security/advisories/GHSA-3h5v-q93c-6h6q) | ws | >=8.0.0,<8.17.1 | 8.17.1 | 8.22.0: 범위 밖 |
| [GHSA-6fc8-4gx4-v693](https://github.com/websockets/ws/security/advisories/GHSA-6fc8-4gx4-v693) | ws | 5/6/7 계열만 명시 | 8.x 영향 범위 없음 | 8.22.0: 범위 밖 |

- 표는 저장소 버전 판단에 필요한 관련 계열을 요약한다. 다른 메이저/Remix 패키지의 전체 범위는 원문을 따른다. CP-21의 jjmj 권고와 합쳐 React Router 목록 첫 화면의 10개를 대조했지만 과거 모든 권고를 확인한 것은 아니다. ws 공식 목록에 표시된 4개는 대조 완료다.
- 실제 사용: frontend/src/main.tsx:2,8은 createRoot, router/router.tsx는 createBrowserRouter를 사용한다. SSR/RSC 서버 대신 nginx 정적 배포다. hydrateFallbackElement 이름만으로 SSR 사용으로 판단하지 않는다. @remix-run/server-runtime 및 react-server/plugin-rsc lock 엔트리 없음. Framework/RSC/SSR 조건이 있는 권고는 이 경계도 함께 대조했다. 버전 제외는 단지 사용 경로 추정에 의존하지 않는다.
- frontend/src/services/studyRoomChat.ts는 @stomp/stompjs Client를 사용하고 tests/chatNetwork.test.mjs 및 stomp-fixture.mjs는 Node ws client/server를 사용한다. ws 취약점을 Spring WebSocket 서버의 취약점으로 옮겨 세지 않는다. 테스트와 개발 의존성도 위험 대조에서 제외하지 않았다.
- [Bootstrap 공식 목록](https://github.com/twbs/bootstrap/security/advisories), [Leaflet 공식 목록](https://github.com/Leaflet/Leaflet/security/advisories)은 조회 당시 게시 권고 없음으로 표시됐다. 이는 과거 CVE·외부 DB에 권고가 없다는 보증이 아니다. main.tsx는 Bootstrap CSS만 import하며 src의 Leaflet import 검색 결과 없음(#11 유지). @stomp/stompjs 공식 목록은 두 차례 timeout이어서 검토 미완료로 남긴다.
- 필요한 후속: 패키지 변경은 이번 결과만으로 불필요하게 수행하지 않는다. #25 Vite는 별도 미수정 유지. 향후 승인된 의존성 변경 시 라우트 redirect·로그인·개발 프록시·STOMP 재연결·테스트 fixture를 회귀 검증한다. 이번 검토에서 설치·npm audit·서버·PoC·테스트는 실행하지 않았다.
- 범위/다음: React 핵심 및 RSC 권고의 해당 패키지 구분, STOMP 조회 실패 보완, Bootstrap/Leaflet 외부 공식 권고 교차 확인, 나머지 도구/전이 패키지와 backend BOM 대조가 남아 있다. 동일 버전인 패키지를 근거 없이 취약 또는 안전으로 표시하지 않는다.

## CP-23 — React/RSC 패키지 적용 여부 및 STOMP 조회 한계

- 소스 일치: 기준 404개 해시 변경 0개, 추적 404개, HEAD/브랜치 동일. CP-22 완료 범위를 재사용했다. 새 결함 없음, 누적 발견 25개·수정 0개.
- React 공식 목록에 표시된 10개 개별 권고의 대상 패키지/버전 부분을 대조했다. 공통 대상은 react-server-dom-parcel/webpack/turbopack 계열이며 lock에는 이 패키지들이 없다. react/react-dom 19.2.8과 이름이 다른 패키지를 동일시하지 않는다. 이전 확인한 main.tsx createRoot·createBrowserRouter·nginx 정적 배포 및 RSC 플러그인 부재와 연결해 현재 저장소에 해당 RSC 권고를 새 발견으로 추가하지 않았다. 전체 React 코드의 안전 판정이 아니다.

- [GHSA-xqc2-xf4c-x3h3](https://github.com/react/react/security/advisories/GHSA-xqc2-xf4c-x3h3)
- [GHSA-h3gv-c5rc-p453](https://github.com/react/react/security/advisories/GHSA-h3gv-c5rc-p453)
- [GHSA-wx67-qw84-cm4g](https://github.com/react/react/security/advisories/GHSA-wx67-qw84-cm4g)
- [GHSA-rv78-f8rc-xrxh](https://github.com/react/react/security/advisories/GHSA-rv78-f8rc-xrxh)
- [GHSA-479c-33wc-g2pg](https://github.com/react/react/security/advisories/GHSA-479c-33wc-g2pg)
- [GHSA-83fc-fqcc-2hmg](https://github.com/react/react/security/advisories/GHSA-83fc-fqcc-2hmg)
- [GHSA-7gmr-mq3h-m5h9](https://github.com/react/react/security/advisories/GHSA-7gmr-mq3h-m5h9)
- [GHSA-2m3v-v2m8-q956](https://github.com/react/react/security/advisories/GHSA-2m3v-v2m8-q956)
- [GHSA-925w-6v3x-g4j4](https://github.com/react/react/security/advisories/GHSA-925w-6v3x-g4j4)
- [GHSA-fv66-9v8q-g76r](https://github.com/react/react/security/advisories/GHSA-fv66-9v8q-g76r)

- 최신 xqc2/h3gv 권고의 패키지 표는 19.2.8까지 포함하고 19.2.9를 수정 버전으로 제시한다. wx67은 19.2.7까지 및 수정 19.2.8을 명시한다. 최신 권고를 과거 패치 버전으로 안전하다고 판정하지 않는다. h3gv의 설명 본문과 패키지 표는 끝 버전 표현이 다르므로 임의로 범위를 좁히지 않았다. 여기서는 대상 패키지 미포함이 판단 근거다.
- [React 공식 설명](https://react.dev/blog/2025/12/11/denial-of-service-and-source-code-exposure-in-react-server-components)은 서버에서 React를 사용하지 않고 RSC 지원 프레임워크/플러그인이 없는 앱을 해당 이슈 영향에서 제외한다. 이 과거 설명을 이후 모든 취약점에 일반화하지 않고 각 개별 권고의 대상 패키지도 대조했다. 향후 RSC/SSR 또는 관련 플러그인을 추가할 때는 현재 제외 결론을 재검토해야 한다.
- STOMP: 공식 repository advisories는 이번에도 timeout, GitHub 공개 API 대체 조회도 도구에서 접근 불가였다. 검색에서 특정 권고가 나오지 않았다는 사실은 안전 판정이 아니다. unscoped stompjs/다른 STOMP broker의 권고를 @stomp/stompjs 7.5.0에 전용하지 않았다. 다음 세션에서 같은 URL 반복 조회를 우선 작업으로 삼지 않고 조회 가능 상태 변화/공식 발표/패키지별 공개 데이터가 생길 때 보완한다.
- Bootstrap/Leaflet: 추가 검색에서 저장소 버전에 적용할 공식 개별 권고를 확보하지 못했다. CP-22의 공식 목록 게시 없음·CSS만 import·Leaflet 미사용 후보 범위만 유지한다. 제3자 검색 요약의 '취약점 없음'을 근거로 전수 검토 완료라고 쓰지 않는다.
- 실행/변경: npm/Gradle/스캐너/PoC/테스트/설치 실행 없음. 소스·lockfile·브랜치 수정 없음. 필요한 후속은 나머지 개발 도구/전이 패키지와 backend BOM·실제 해석 버전 대조다. 현재 25개 발견의 구현 승인 또는 테스트 통과를 뜻하지 않는다.




## CP-24 — 빌드 도구·glob 전이 의존성 1차 대조

### 26. lint 의존성의 glob 처리 라이브러리가 보안 권고 영향 버전이다

- 분류: Should fix(개발 도구 의존성 유지보수). 버전 영향 확인, 현재 앱/고정 lint 설정의 공격 경로는 미확인. 운영 서비스 DoS 또는 파일 권한 우회가 재현됐다는 뜻이 아니다.
- 근거 파일: frontend/package-lock.json:1321의 brace-expansion 5.0.9, :2260의 minimatch 10.2.6; :330(@eslint/config-array), :1128(@typescript-eslint/typescript-estree), :1533(eslint)의 minimatch 의존성. frontend/eslint.config.js는 files **/*.{ts,tsx}, ignore dist라는 고정 패턴이다. 설치된 두 패키지 package.json 버전도 lock과 같음을 읽기만 해 확인했다.
- [GHSA-g3hv-75wg-m249](https://github.com/isaacs/minimatch/security/advisories/GHSA-g3hv-75wg-m249): minimatch 10.2.6, optimizationLevel >=2에서 공격자 패턴으로 계산/메모리 사용량 증폭. 수정 11.0.1. 공식 페이지 package 칸은 비어 있으나 설명에서 minimatch와 버전을 명시한다.
- [GHSA-c859-jr93-m5j4](https://github.com/isaacs/minimatch/security/advisories/GHSA-c859-jr93-m5j4): minimatch >=7.4.0,<=11.0.7에서 escape 결과가 literal 입력과 다른 파일을 매칭할 수 있음. 수정 11.0.8. 외부 파일명을 escape하여 필터/허용 규칙을 만드는 사용처에서 오매칭 위험이 있다. 현재 앱/도구에서 해당 escape 호출이나 보안 필터 사용을 찾지 못했다.
- [GHSA-6jwq-xf8q-xcwh](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-6jwq-xf8q-xcwh): 4.x~5.0.12를 포함한 영향 범위에서 단일 비정상 확장 패턴이 과도한 CPU 작업을 유발할 수 있음. 5.x 수정 5.0.13. 현재 5.0.9는 범위 안이다.
- 구체 조건: 향후 lint/파일 검색에 외부 제공 glob을 전달하거나 다른 도구가 위 escape/optimizationLevel 옵션을 사용하면 영향 경로가 생길 수 있다. 현재 고정 패턴을 사용한 일반 npm lint에서 장애를 확인한 것은 아니다. node_modules/@eslint/config-array/dist/esm/index.js와 eslint/lib/eslint/eslint-helpers.js의 Minimatch 호출은 확인했으나 전체 플러그인의 런타임 입력을 실행 추적하지 않았다. src/tests/scripts/config에서 직접 minimatch/brace-expansion 및 optimizationLevel 사용 검색 결과 없음.
- 개선 방향: 승인 후 상위 lint 도구가 지원하는 수정 의존성 조합으로 갱신한다. brace-expansion은 해당 계열 수정 버전 이상, minimatch는 위 권고들을 함께 충족하는 버전을 선택한다. 현재 상위 의존성이 ^10.2.x를 요구하므로 11.0.8을 강제 override하기 전 Node 엔진·ESM/CJS·glob 동작 호환성을 확인해야 한다. 단순 lock 수동 치환이나 무조건 major override는 권하지 않는다.
- 예상 효과/위험: 알려진 glob 처리 결함 제거 및 향후 도구 입력 변경 시 위험 감소. 현재 노출 확인 안 됨, 방치 위험 조건부 중간 / 변경 위험 중간~높음(메이저 호환성·lint 대상 누락/확대).
- 필요한 테스트: 승인된 격리 환경에서 실제 해석 버전, npm lint 대상 파일/ignore 집합 동일성, Windows 경로·!/#/괄호/백슬래시 파일명, 무해한 제한 길이 glob 회귀와 시간/메모리 상한 확인. build/test 및 React compiler 플러그인 호환성도 확인한다. 악성 대규모 패턴·PoC·lint는 이번 단계에서 실행하지 않았다. API·인증·transaction·WebSocket 코드는 변경하지 않는다.

### 기타 대조 결과(확정 발견으로 추가하지 않음)

| 공식 권고 | lock/대상 비교 |
|---|---|
| [Babel 4x5r-pxfx-6jf8](https://github.com/babel/babel/security/advisories/GHSA-4x5r-pxfx-6jf8) | @babel/core 7.29.7, 수정 7.29.6 이후 |
| [Babel fv7c-fp4j-7gwp](https://github.com/babel/babel/security/advisories/GHSA-fv7c-fp4j-7gwp) | 대상 plugin-transform-modules-systemjs lock에 없음. core와 혼동하지 않음 |
| [Babel 968p-4wvh-cqc8](https://github.com/babel/babel/security/advisories/GHSA-968p-4wvh-cqc8) | helpers 7.29.7은 수정 7.26.10 이후, runtime 계열 lock에 없음 |
| [Babel 67hx-6x53-jw92](https://github.com/babel/babel/security/advisories/GHSA-67hx-6x53-jw92) | traverse 7.29.8은 수정 7.23.2 이후, unscoped babel-traverse 없음 |
| [minimatch cf2h-pxjq-68xw](https://github.com/isaacs/minimatch/security/advisories/GHSA-cf2h-pxjq-68xw) | 영향 11.0.0~11.0.6; 10.2.6 범위 밖 |
| [minimatch hqmv-qgp3-jx75](https://github.com/isaacs/minimatch/security/advisories/GHSA-hqmv-qgp3-jx75) | 영향 11.0.3~11.0.7; 10.2.6 범위 밖 |

- [Rolldown 공식 목록](https://github.com/rolldown/rolldown/security/advisories)은 게시 권고 없음으로 표시됐다. 버전 1.2.5 및 플랫폼별 바인딩의 바이너리 안전성을 검증한 결과는 아니다.
- 이번 개별 권고 대조 9개(#26의 3개 + 제외 6개), 누적 39개. 발견 누적 26개, 수정 0개. 나머지 minimatch/brace-expansion 과거 권고·ESLint/기타 전이 패키지·backend BOM은 아직 미완료다. 버전 목록 열람을 전수 보안 검증으로 세지 않는다.

## CP-25 — 2026-11-13 / glob 잔여 11개 권고 및 #26 보강

- CP-24 진행/발견 기록 재독 후 기준 404개 SHA256 변경 0개·추적 404개·동일 HEAD/브랜치 확인. 이전 정적 리뷰 재사용. 이번 추가 개별 권고는 11개, CP-21 이후 누적 50개 대조. 이는 전체 의존성 완전성 또는 취약점 수가 아니다.

| 공식 권고 | 저장소와 관련된 영향 계열 | 해당 계열 수정 버전 | 판정 |
|---|---|---|---|
| [GHSA-23c5-xmqv-rm74](https://github.com/isaacs/minimatch/security/advisories/GHSA-23c5-xmqv-rm74) | 10.x <10.2.3 | 10.2.3 | 10.2.6 범위 밖 |
| [GHSA-7r86-cg39-jmmj](https://github.com/isaacs/minimatch/security/advisories/GHSA-7r86-cg39-jmmj) | 10.x <10.2.3 | 10.2.3 | 10.2.6 범위 밖 |
| [GHSA-3ppc-4f35-3m26](https://github.com/isaacs/minimatch/security/advisories/GHSA-3ppc-4f35-3m26) | 10.x <10.2.1 | 10.2.1 | 10.2.6 범위 밖 |
| [GHSA-q2hr-2g5m-vwhr](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-q2hr-2g5m-vwhr) | >=4.0.0,<5.0.12 | 5.0.12 | 5.0.9 영향 범위 |
| [GHSA-qhr7-859c-m2p7](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-qhr7-859c-m2p7) | >=4.0.0,<5.0.11 | 5.0.11 | 5.0.9 영향 범위 |
| [GHSA-6j4f-fj2g-mc7p](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-6j4f-fj2g-mc7p) | >=4.0.0,<5.0.10 | 5.0.10 | 5.0.9 영향 범위 |
| [GHSA-rgw5-rvv9-x895](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-rgw5-rvv9-x895) | >=4.0.0,<5.0.9 | 5.0.9 | 수정 버전과 일치 |
| [GHSA-mh99-v99m-4gvg](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-mh99-v99m-4gvg) | 4.0.0~5.0.7 | 5.0.8 | 범위 밖 |
| [GHSA-3jxr-9vmj-r5cp](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-3jxr-9vmj-r5cp) | >=3.0.0,<5.0.7 | 5.0.7 | 범위 밖 |
| [GHSA-jxxr-4gwj-5jf2](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-jxxr-4gwj-5jf2) | >=5.0.0,<5.0.6 | 5.0.6 | 범위 밖 |
| [GHSA-f886-m6hf-6m8v](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-f886-m6hf-6m8v) | >=5.0.0,<5.0.5 | 5.0.5 | 범위 밖 |

- 표는 현재 lock 버전이 속한 계열만 요약한다. 다른 메이저 버전의 영향 범위는 공식 원문을 따른다. CP-24와 합쳐 당시 목록의 minimatch 7개·brace-expansion 9개 대조를 마쳤다. 과거 모든 외부 권고 DB와 바이너리 코드 검증 완료를 의미하지 않는다.
- #26 보강: brace-expansion 5.0.9는 새로 대조한 q2hr(특정 괄호/쉼표 재작성의 제곱 시간 CPU 사용), qhr7(중첩 brace 재귀), 6j4f(parseCommaParts 재귀)의 영향 범위에 포함된다. 같은 lock·lint 의존성 경로와 같은 갱신 단위이므로 새 번호를 부여하지 않는다. 현재 고정 ESLint 패턴으로 문제를 재현하거나 운영 입력에서 도달함을 입증한 것은 아니다.
- 개선/효과/위험: #26의 brace-expansion 5.0.13 이상이라는 기존 권고는 이번 세 수정 경계도 포함한다. 승인 후 상위 의존성 호환성과 재생성된 lock을 검증하며 부분 패치 5.0.10만으로 모든 권고가 해소됐다고 표시하지 않는다. 효과는 알려진 CPU·재귀 고갈 경로 제거, 변경 위험은 glob 대상/ignore 동작과 상위 패키지 호환성이다.
- 필요한 테스트 보강: 격리 환경에서 제한 길이의 중첩 brace·쉼표 그룹·닫는 괄호 재작성 패턴에 대한 오류/상한 처리, 평상시 lint 파일 집합 유지 및 Windows 경로 회귀를 검증한다. 실행/PoC는 하지 않았다. 신뢰하지 않는 glob을 받는 운영 API가 있다는 주장은 하지 않는다.
- 남은 패키지 버전 재확인: ajv 6.15.0, flatted 3.4.4, json5 2.2.3, cross-spawn 7.0.6, semver 6.3.1, postcss 8.5.26. 이번에는 이 버전을 읽었을 뿐 각 권고 검증은 다음 단계다. 전이 semver 중첩 경로는 별도로 대조해야 한다.
- 누적 발견 26개·수정 0개. #25 Vite와 #26 glob은 계속 미수정. 보고서 두 개만 작성; source/test/lockfile/branch 변경, npm/Gradle/외부 스크립트/스캐너/PoC/테스트 실행 없음.




### CP-26 — 2026-11-13 / 전이 의존성 11개 권고 대조

**결론:** 이번 표의 명시 영향 범위에 해당하는 새 항목 없음. 누적 발견 26개·수정 0개 유지. CP-21 이후 개별 권고 대조 누적 61개이며 전체 취약점 전수 조사 또는 실행 검증 완료 수치가 아니다.

#### 저장소 근거 및 의존 경로

- `frontend/package-lock.json:1252`: ajv 6.15.0. ESLint의 요구 범위는 같은 파일 1516행의 `^6.14.0`.
- `frontend/package-lock.json:1764`: flatted 3.4.4. flat-cache가 1757행에서 `^3.2.9` 요구.
- `frontend/package-lock.json:1930`: json5 2.2.3. Babel core가 84행에서 `^2.2.3` 요구.
- `frontend/package-lock.json:1409`: cross-spawn 7.0.6. ESLint가 1517행에서 `^7.0.6` 요구.
- `frontend/package-lock.json:2557`: semver 6.3.1. Babel 경로에서 사용. 1144행의 typescript-estree 중첩 semver는 7.8.5로 별도 확인했으며 루트 버전만으로 판정하지 않았다.
- `frontend/package-lock.json:2409`: postcss 8.5.26. Vite가 2744행에서 `^8.5.26` 요구.

| 패키지 / 권고 | 공개 영향 범위와 수정 정보 | 현재 lock 대조 |
|---|---|---|
| flatted [rf6f-7fwh-wjgh](https://github.com/WebReflection/flatted/security/advisories/GHSA-rf6f-7fwh-wjgh) | <=3.4.1, 수정 3.4.2; parse의 prototype 참조 문제 | 3.4.4는 범위 밖 |
| flatted [25h7-pfq9-p65f](https://github.com/WebReflection/flatted/security/advisories/GHSA-25h7-pfq9-p65f) | <=3.3.3; 공식 페이지 Patched versions는 None | 3.4.4는 명시 범위 밖. 특정 수정 버전을 임의로 추정하지 않음 |
| json5 [9c47-m6qq-7p4h](https://github.com/json5/json5/security/advisories/GHSA-9c47-m6qq-7p4h) | >=2.0.0 <2.2.2 및 <1.0.2; 수정 2.2.2/1.0.2 | 2.2.3 범위 밖 |
| ajv [2g4f-4pwh-qvx6](https://github.com/advisories/GHSA-2g4f-4pwh-qvx6) | <6.14.0 및 >=7.0.0-alpha.0 <8.18.0; 수정 6.14.0/8.18.0; 동적 pattern ReDoS | 6.15.0 범위 밖. 아래 일차 자료 한계 참조 |
| ajv [v88g-cgmw-v5xw](https://github.com/advisories/GHSA-v88g-cgmw-v5xw) | <6.12.3, 수정 6.12.3; 신뢰하지 않는 schema 관련 | 6.15.0 범위 밖 |
| cross-spawn [3xgq-45jj-v275](https://github.com/advisories/GHSA-3xgq-45jj-v275) | >=7.0.0 <7.0.5 또는 <6.0.6; 수정 7.0.5/6.0.6 | 7.0.6 범위 밖 |
| semver [c2qf-rxjj-qqgw](https://github.com/advisories/GHSA-c2qf-rxjj-qqgw) | >=7.0.0 <7.5.2, >=6.0.0 <6.3.1, >=2.0.0-alpha <5.7.2 | 루트 6.3.1은 수정 경계, 중첩 7.8.5도 범위 밖 |
| postcss [fxqj-rqcc-2cmp](https://github.com/postcss/postcss/security/advisories/GHSA-fxqj-rqcc-2cmp) | <=8.5.22, 수정 8.5.23; sourceMappingURL 처리의 불완전 수정 | 8.5.26 범위 밖 |
| postcss [r28c-9q8g-f849](https://github.com/postcss/postcss/security/advisories/GHSA-r28c-9q8g-f849) | <=8.5.17, 수정 8.5.18; source map 경로 처리 | 8.5.26 범위 밖 |
| postcss [6g55-p6wh-862q](https://github.com/postcss/postcss/security/advisories/GHSA-6g55-p6wh-862q) | <=8.5.11, 수정 8.5.12; 파일 읽기 | 8.5.26 범위 밖 |
| postcss [qx2v-qp2m-jg93](https://github.com/postcss/postcss/security/advisories/GHSA-qx2v-qp2m-jg93) | <8.5.10, 수정 8.5.10; style 삽입 시 escaping | 8.5.26 범위 밖 |

#### 일차 자료 보강 및 한계

- ajv의 [6.12.3 공식 릴리스](https://github.com/ajv-validator/ajv/releases/tag/v6.12.3)는 신뢰하지 않는 schema 관련 취약점 수정을 명시한다. [6.14.0 릴리스](https://github.com/ajv-validator/ajv/releases/tag/v6.14.0)는 태그 존재만 확인되며 수정 설명이 없었다. 2g4f의 프로젝트 security URL은 404였다. 따라서 이 항목은 공개 DB의 범위 대조만 기록하고 일차 자료로 수정 내용까지 검증한 것으로 세지 않는다.
- cross-spawn [공식 CHANGELOG](https://raw.githubusercontent.com/moxystudio/node-cross-spawn/master/CHANGELOG.md)의 7.0.4 backtracking 수정, 7.0.5 escaping 회귀 수정, 7.0.6 lock 버전 수정을 함께 확인했다.
- semver [6.3.1 공식 릴리스](https://github.com/npm/node-semver/releases/tag/v6.3.1)의 whitespace 처리 변경을 대조했다. 7.8.5 중첩 버전은 별도 lock 항목으로 확인했다.
- 개선 방향/예상 효과: 이번 11개만을 이유로 추가 업그레이드·삭제를 제안하지 않는다. 기존 #25/#26 변경 승인 시 이 전이 경로도 함께 재확인하여 의존성 변경의 회귀를 방지한다.
- 위험도: 이번 대조로 신규 영향 버전은 확인되지 않았지만, 다른 권고·실제 설치 상태·운영 산출물까지 안전 판정하지 않는다. 개발 도구 경로라는 이유만으로 공격 가능성을 배제하지 않는다.
- 필요한 후속 검증: 승인된 의존성 변경 후 lock 재해석과 중첩 버전 대조, lint/typecheck/build 및 기존 프론트엔드 테스트. 이번에는 설치·스캐너·PoC·애플리케이션/테스트를 실행하지 않았다.
- 다음 범위는 PROGRESS CP-26에 명시. 기존 소스 및 API 계약·안전장치 변경 없음.


### CP-27 — 2026-11-13 / 추가 공식 권고 7개와 #27

#### 이번 대조 범위

저장소 근거는 `frontend/package-lock.json`의 plugin-kit(393행), cookie(1396행), eslint(1496행), glob-parent(1796행), nanoid(2283행), picomatch(2396행), set-cookie-parser(2567행), tinyglobby(2606행). ESLint는 plugin-kit `^0.7.2`와 glob-parent `^6.0.2`, PostCSS는 nanoid `^3.3.17`, React Router는 cookie `^1.0.1`과 set-cookie-parser `^2.6.0`을 요구한다. Vite/typescript-estree의 tinyglobby 및 Vite/tinyglobby 등의 picomatch 연결도 lock에서 확인했다.

| 패키지 / 공식 권고 | 영향·수정 정보 | 현재 판정 |
|---|---|---|
| plugin-kit [xffm-g5w8-qvg7](https://github.com/eslint/rewrite/security/advisories/GHSA-xffm-g5w8-qvg7) | <0.3.4, 수정 0.3.4; JSON 유사 config 파싱 ReDoS | 0.7.2는 범위 밖 |
| plugin-kit [7q7g-4xm8-89cq](https://github.com/eslint/rewrite/security/advisories/GHSA-7q7g-4xm8-89cq) | 영향 `*`, 수정 0.2.3으로 게시; 문자열 config 파싱 ReDoS | 0.7.2는 명시 수정 버전 이후. `*`를 근거로 최신 버전도 취약하다고 단정하지 않으며 영향 구간을 임의 재작성하지 않음 |
| picomatch [3v7f-55p6-f55p](https://github.com/micromatch/picomatch/security/advisories/GHSA-3v7f-55p6-f55p) | 4.x 중 <4.0.4; 3.x <3.0.2 및 <2.3.2도 영향. POSIX 문자 클래스의 상속 속성 참조 | 4.0.5 범위 밖 |
| picomatch [c2c7-rcm5-vvqj](https://github.com/micromatch/picomatch/security/advisories/GHSA-c2c7-rcm5-vvqj) | 위와 같은 영향/수정 경계; 비신뢰 extglob의 ReDoS | 4.0.5 범위 밖. 이후 별도 우회 보고의 해소 여부까지 보증하지 않음 |
| nanoid [xwg4-73v4-xw9w](https://github.com/ai/nanoid/security/advisories/GHSA-xwg4-73v4-xw9w) | <=3.3.11 또는 >=4.0.0 <=5.1.10; 수정 3.3.12/5.1.11. size 정수 overflow | 3.3.18 범위 밖 |
| cookie [pxg6-pf52-xh8x](https://github.com/jshttp/cookie/security/advisories/GHSA-pxg6-pf52-xh8x) | <0.7.0, 수정 0.7.0; name/path/domain 문자 검증 | 1.1.1 범위 밖. js-cookie는 다른 패키지이므로 그 권고와 혼동하지 않음 |
| set-cookie-parser [mxfr-qhmh-pcx4](https://github.com/nfriedly/set-cookie-parser/security/advisories/GHSA-mxfr-qhmh-pcx4) | <=2.7.2 및 3.0.0~3.1.4; 수정 2.7.3/3.2.0 | 2.7.2 포함, 아래 #27 |

- [plugin-kit 공식 changelog](https://raw.githubusercontent.com/eslint/rewrite/main/packages/plugin-kit/CHANGELOG.md)의 0.3.4 정규식 수정도 확인했다. 0.7.3의 별도 `__proto__` 보존 변경을 이번 두 권고의 패치라고 혼동하지 않았다.
- [picomatch 4.0.5 릴리스](https://github.com/micromatch/picomatch/releases/tag/4.0.5)는 반복 extglob 재작성의 분기 보존과 Windows basename 옵션 수정. 공식 권고 2개 범위 밖이라는 판단을 이후 모든 ReDoS 보고 해소로 확장하지 않는다.
- glob-parent 공식 security 목록 게시 없음은 취약점 없음과 다르다. tinyglobby 공식 목록/보안 페이지는 조회 실패. nanoid 검색에서 추가 권고 4개를 찾았지만 이번에는 일차 자료/범위 검증을 마치지 않아 대조 수에 넣지 않았다. ESLint 자체 권고도 미완료.

### 27. set-cookie-parser 영향 버전 포함 — 현재 소비 경로와 취약 함수는 구별 필요

- **분류:** Should fix / 의존성 유지보수. 공식 권고 High이나 현재 앱의 직접 악용 경로는 미확인. 기존 #25/#26과 다른 패키지·수정 단위다.
- **근거 파일:** `frontend/package-lock.json:2486` React Router 요구 범위, `frontend/package-lock.json:2567` 2.7.2 고정. 로컬 `frontend/node_modules/set-cookie-parser/package.json:3`도 2.7.2. `frontend/node_modules/set-cookie-parser/lib/set-cookie.js:21`의 parseString과 71행 속성 할당, 140행 기본 배열 모드 파싱을 직접 읽었다. node_modules는 추적 소스 404개 해시 보증에 포함되지 않는 보조 증거다.
- **문제:** 초기 cookie name 검증 후 일반 속성을 다시 대입하면서 `name`/`value`를 덮어쓸 수 있다. 이 결과를 일반 객체의 키로 사용하는 소비 코드가 추가되면 프로토타입 변경 등으로 이어질 수 있다. 파서 자체가 항상 전역 Object.prototype을 오염시킨다는 뜻은 아니다. [공식 권고](https://github.com/nfriedly/set-cookie-parser/security/advisories/GHSA-mxfr-qhmh-pcx4)의 조건과 로컬 본문이 일치한다.
- **현재 적용 조건:** `frontend/src/router/router.tsx:10`은 createBrowserRouter. `frontend/Dockerfile`은 build 후 nginx 정적 파일 배포이며 nginx는 API/OAuth를 backend로 프록시한다. src/tests/vite.config 검색에서 직접 set-cookie-parser 호출 없음. 설치된 React Router dist의 개발/운영·CJS/ESM 참조 검색에서 소비는 `splitCookiesString`이며, 직접 확인한 운영 `chunk-UODOIDHR.mjs:736`은 문자열 분리 후 헤더에 append한다. 권고의 `parse/parseString`과는 별도 함수다. 따라서 현 배포에서 외부 입력이 취약 파싱→객체 키 할당으로 도달한다는 증거는 없다. 빌드 산출물/런타임 검증은 하지 않았다.
- **개선 방법:** 별도 승인 단계에서 상위 React Router 호환성을 유지하며 2.x 수정 버전 2.7.3 이상을 해결하도록 lock 갱신을 검토한다. `^2.6.0` 범위에 맞는 패치 계열부터 확인하며, 3.x 강제 override나 사용 경로 삭제는 제안하지 않는다. 실제 갱신 시 새 권고·지원 버전도 재확인한다.
- **예상 효과:** 알려진 취약 구현 제거와 향후 서버 측 쿠키 처리 도입 시 위험 감소. 현재 운영에서 확인되지 않은 계정 탈취를 해결했다고 표현하지 않는다.
- **위험도:** 변경 위험 낮음~중간(전이 의존성 해석과 쿠키 호환성). 현 서비스 노출도 미확정, 서버 측 배열 파싱을 도입하면 재평가 필요.
- **필요한 테스트:** 승인 후 lock/설치 버전 재확인, 기존 프론트엔드 lint/typecheck/build/test, 로그인 redirect·세션 유지 회귀. 서버 측 소비 경로를 추가한다면 cookie name/value 덮어쓰기 거부, 일반 Set-Cookie·Expires 쉼표 분리 호환성도 검증한다. 이번에는 테스트나 PoC를 실행하지 않았다.

이번 CP 후 누적 발견 27개·수정 0개, 개별 권고 대조 68개. 보고서 두 개만 수정했다. 나머지 패키지와 운영/실행 검증은 PROGRESS CP-27의 다음 작업으로 남긴다.


### CP-28 — 2026-11-13 / 추가 권고 7개 대조

근거 버전은 `frontend/package-lock.json:2283` nanoid 3.3.18, 1796행 glob-parent 6.0.2, 2396행 picomatch 4.0.5. 중첩 경로를 포함한 lock 키 조회에서 이 패키지들은 각각 한 항목이었다. node_modules의 읽기는 제한된 구현 확인이며 전체 의존성 코드 검증이 아니다.

| 권고 | 현재 계열의 영향·수정 경계 | 판정 |
|---|---|---|
| nanoid [2v37-7h3g-55p8](https://github.com/advisories/GHSA-2v37-7h3g-55p8) | 3.x <3.3.18, 수정 3.3.18; custom generator size 0 루프 | 현재 3.3.18 범위 밖 |
| nanoid [28wg-ghj8-5hjv](https://github.com/advisories/GHSA-28wg-ghj8-5hjv) | 3.x <3.3.16, 수정 3.3.16; non-secure 음수 size 루프 | 현재 범위 밖 |
| nanoid [mwcw-c2x4-8c55](https://github.com/advisories/GHSA-mwcw-c2x4-8c55) | 3.x <3.3.8, 수정 3.3.8; 비정수 size | 현재 범위 밖 |
| nanoid [qrpm-p2h7-hrv2](https://github.com/advisories/GHSA-qrpm-p2h7-hrv2) | >=3.0.0 <3.1.31, 수정 3.1.31; valueOf를 통한 ID 재생성 | 현재 범위 밖 |
| glob-parent [ww39-953v-wcq6](https://github.com/advisories/GHSA-ww39-953v-wcq6) | >=4.0.0 <5.1.2, 수정 5.1.2; enclosure 정규식 ReDoS | 6.0.2 범위 밖 |
| glob-parent [cj88-88mr-972w](https://github.com/advisories/GHSA-cj88-88mr-972w) | 6.0.0, 수정 6.0.1; ReDoS 회귀 | 6.0.2 범위 밖 |
| picomatch [fc5q-39xc-vjpf](https://github.com/advisories/GHSA-fc5q-39xc-vjpf) / CVE-2026-112366 | 발행기관 원문 <=4.0.7; 단일 분기 반복 extglob 검사 누락 | 4.0.5 포함, 신규 #28 |

- 표의 nanoid는 현재 3.x 계열만 요약한다. 다른 메이저 범위는 원문 참조. [3.3.17](https://github.com/ai/nanoid/releases/tag/3.3.17)의 zero size 수정과 [3.3.18](https://github.com/ai/nanoid/releases/tag/3.3.18)의 React Native async 추가 수정을 구별했다. DB의 최종 수정 경계 3.3.18을 임의로 3.3.17로 낮추지 않았다. [3.3.16](https://github.com/ai/nanoid/releases/tag/3.3.16)은 음수 size 수정이다.
- 비정수는 [nanoid PR #510](https://github.com/ai/nanoid/pull/510)의 v3 병합 및 설명, valueOf는 [수정 커밋](https://github.com/ai/nanoid/commit/2b7bd9332bc49b6330c7ddb08e5c661833db2575)의 수치 변환과 테스트 diff를 읽었다. 릴리스 태그 존재만으로 수정 본문을 검증했다고 하지 않았다.
- `frontend/node_modules/postcss/lib/input.js:3,80`의 nanoid/non-secure 호출은 CSS 입력 식별자 생성용 `nanoid(6)`이다. 앱 src/tests/config에서는 직접 nanoid 호출을 찾지 못했다. 다른 간접 소비 전수 검증은 아니며, 이 경로를 인증 토큰 생성으로 오인하지 않는다.
- glob-parent는 [공식 릴리스 목록](https://github.com/gulpjs/glob-parent/releases)의 5.1.2 수정과 [6.0.1 릴리스](https://github.com/gulpjs/glob-parent/releases/tag/v6.0.1)의 CVE-2021-35065 수정을 함께 대조했다.
- [ESLint 공식 목록](https://github.com/eslint/eslint/security/advisories)은 게시 없음. tinyglobby 공식 목록은 재조회도 실패했으며 전체 안전 또는 권고 전수 완료로 처리하지 않는다.

### 28. picomatch 4.0.5에 단일 분기 반복 extglob ReDoS 검사 누락이 남아 있다

- **분류:** Should fix / 빌드 도구 의존성. 발행기관 심각도 High, 현재 서비스에서 비신뢰 패턴 도달 여부와 실행 영향은 미확인. #26 minimatch/brace-expansion과 별도 패키지·수정 단위다.
- **파일:** `frontend/package-lock.json:2396` picomatch 4.0.5, 2614행 tinyglobby 요구 및 2743행 Vite 요구. `frontend/node_modules/picomatch/package.json:4`도 4.0.5. `frontend/node_modules/picomatch/lib/parse.js:287` analyzeRepeatedExtglob, 299행 branches.length 조건, 344행 부근 false 반환 및 542행 extglobClose 분석 호출을 읽었다.
- **문제·근거:** 단일 분기의 wildcard 검사는 복수 분기 조건 안에 있어 일부 반복 extglob을 위험하지 않다고 통과시킬 수 있다. [CVE 발행기관 원문](https://www.vulncheck.com/advisories/picomatch-through-4.0.7-redos-via-single-branch-repeated-extglob-patterns)은 <=4.0.7의 해당 패턴에서 과도한 정규식 backtracking을 보고한다. 로컬 4.0.5 구현에도 그 조건이 존재한다. 실행 시간/CPU 영향은 이번에 재현하지 않았다. [프로젝트 이슈 #234](https://github.com/micromatch/picomatch/issues/234)는 해당 CVE를 논의하며, 참조 [PR #194](https://github.com/micromatch/picomatch/pull/194)는 조회 당시 Open이었다. PR 존재만으로 패치 배포를 확정하지 않는다.
- **노출 조건:** 현재 앱 src/tests/vite.config/eslint.config 검색에서 picomatch 직접 호출 없음. Vite 및 tinyglobby 등 빌드 경로에 연결되어 있고, ESLint 설정은 개발자가 정한 고정 파일 패턴이다. 서비스 사용자 입력이 glob 패턴이 되는 경로는 확인하지 못했다. 비신뢰 파일명과 비신뢰 glob 패턴은 다른 조건이다. nginx 정적 운영 배포를 그대로 Node 정규식 공격 표적으로 설명하지 않는다.
- **기존 판단 보완:** CP-27에서 대조한 picomatch 공식 두 권고는 4.0.4가 수정 경계였고 현재 버전은 그 범위 밖이었다. 이번 CVE는 별개이므로 이전 표를 삭제하지 않고 추가한다. GitHub DB의 해당 항목과 프로젝트 공식 security advisory의 게시 상태도 구별한다.
- **개선 방향:** 승인된 의존성 변경 전에 이 CVE를 실제로 해결한 릴리스와 상위 Vite/tinyglobby 호환성을 확인한다. 이번 조사에서 확정 수정 버전을 확보하지 못했으므로 4.0.8 등 숫자를 추정해 권고하지 않는다. 외부 glob 입력을 추가하지 않고, 외부 패턴이 필요한 기능은 패턴 정책 및 처리 상한을 별도 설계한다. 즉석 node_modules 수정이나 API 변경은 하지 않는다.
- **예상 효과:** 수정 검증 후 개발/빌드 도구의 알려진 CPU 고갈 경로 제거. 운영 서비스 장애가 이미 발생했다는 주장은 아니다.
- **위험도:** 노출 여부 미확정, 변경 위험 중간. glob 해석 변경으로 파일 포함/제외, extglob 의미, Windows 경로 동작이 달라질 수 있다.
- **필요한 테스트:** 승인 후 격리된 시간 제한 환경에서 단일 분기 반복 extglob의 비일치 입력 처리 상한을 확인하고 일반 glob·ignore·Windows 경로 결과와 lint/typecheck/build/기존 테스트를 비교한다. 이번에는 패턴 실행·PoC·테스트·빌드 없음.

CP-28 결과: 누적 발견 28개·수정 0개. 개별 권고 대조 누적 75개이며, 전체 의존성 안전성 또는 운영 검증 완료 수치가 아니다. 다음 작업은 PROGRESS CP-28 참조.


## FV-01 — Final Verification Audit (2026-11-22 KST)

What this repo does: StudyCaffe는 OAuth 세션 인증, 공부 시간 정산, 스터디룸 채팅과 공동 영상 재생을 제공한다. 단일 Spring 서버와 PostgreSQL/Redis, 여러 사용자·다중 탭을 가정했다. 아래는 CP-28을 대체 삭제하는 기록이 아니라 현재 소스에 대한 재판정이다.

### 기준과 판정 규칙
- main HEAD: `3ab88f9de9c695a820462b73d6c066ae67a49165`. `git ls-remote --heads origin main`과 일치. 로컬 브랜치 미병합 커밋 없음. GitHub connector로 PR #28~#33의 merged=true 및 merge SHA를 직접 확인했다. 이전 #2~#27 PR 연결은 로컬 first-parent merge 이력으로 확인했으며 전 PR의 CI 결과를 조회한 것은 아니다.
- PR #28 컴포넌트 제거, #29 OAuth 최초 로그인 직렬화, #30 의존성 정리, #31 wrapper 제거, #32 페이지 파싱 공통화, #33 Naver 프로필 보존은 main 병합 상태다.
- 시작 당시 미커밋 6개는 아래에 별도 기록한다. 감사가 수정한 운영·테스트·설정 파일은 없다. 리뷰 patch/JSON과 기존 감사 문서를 보존했다.
- PASS: 해당 지적의 제한된 목표를 현재 정적 근거/실행 또는 공식 권고 정정으로 확인. 전체 제품 안전성이나 백엔드 테스트 실행 PASS와 같지 않다. PARTIAL: 수정 확인, 핵심 실행·운영 검증 또는 일부 문제 남음. FAIL: 기존 문제의 구체적인 미해결 경로 확인. NOT VERIFIED: 해당 지적 자체의 판단 근거 부족.
- **총계: PASS 11 / PARTIAL 16 / FAIL 1 / NOT VERIFIED 0.** 백엔드 실행 검증은 별도로 NOT VERIFIED이며 표의 정적 수정 확인과 혼동하지 않는다. 28건 수정 완료/전체 회귀 통과 판정은 하지 않는다.
- 파일 위치는 저장소 루트 기준이다. 표의 클래스는 `backend/src/main/java/com/notgae/backend/` 아래, 프론트 파일은 명시 경로 아래다. 테스트는 대응하는 `backend/src/test/java/com/notgae/backend/` 및 `frontend/tests/`에서 확인했다.

### 28개 지적사항 재판정

| # | 상태 | 실제 수정·현재 코드 근거 | 검증과 남은 범위 |
|---|---|---|---|
| 1 | PARTIAL | studyroom/service/StudyRoomModerationService.java:282 `evictJoinedMember`: 종료 전 STUDYING/시작 시각 보존, 양수 구간 segment 저장. finish와 소속 제거는 같은 트랜잭션. | StudyRoomModerationSettlementIntegrationTest의 정산/rollback/동시 pause·finish 검증 존재. 최신 HEAD PostgreSQL 재실행 없음. |
| 2 | PARTIAL | realtime/session/HttpSessionWebSocketState.java `register/valueUnbound`, HandshakeInterceptor 및 StompInboundGuard의 실행 시 세션 확인 유지. 세션별 탭 회수와 회원별 회수 구분. | HttpSessionWebSocketRevocationIntegrationTest 및 state 경합 테스트 존재. 이번 Java 네트워크/자연 만료 재실행 없음. WS-CLEANUP-01 관찰 유지. |
| 3 | PARTIAL | config/SecurityConfig.java:27 csrf.spa(), auth/controller/CsrfController.java의 익명 204/no-store/token 생성. frontend/src/services/api.ts·csrf.ts·auth.ts 쿠키/헤더 연계, mutation 자동 재전송 없음. | frontend CSRF/api/auth 테스트 이번 통과. CsrfIntegrationTest의 토큰/로그아웃/OAuth state·세션 교체 검증 소스 확인. 실제 Google/Naver 브라우저 및 운영 쿠키 미검증. |
| 4 | PARTIAL | application.yml 기본 SQL/bind/extract/stat OFF, show-sql/statistics false. application-prod.yml 방어 및 application-sql-debug.yml의 local & sql-debug & !prod 조건. | SqlLoggingIntegrationTest 존재. 운영 환경변수 override/과거 로그 보관 및 최신 Java 실행 미확인. |
| 5 | PARTIAL | frontend/src/components/RoomChat.tsx:192·224·225에서 playlist/playback/autoPlayback 전체 재조회 연결. RoomPlaylist.tsx:134 오류 상태에도 복구 버튼 유지. | 서비스 테스트 통과. 실제 React 렌더링 후 최초 500→새로고침→정상 조작 E2E는 실행하지 않음. |
| 6 | PARTIAL | realtime/presence/service/StudyRoomOwnerConnectionRegistry.java:192·222: 전역 monitor 대신 회원별 MemberState 락. DB 작업 종료까지 같은 회원만 직렬화. | unrelatedMemberConnection_doesNotWaitForOfflineAction/runIfOnline_blocksSameOwnerButNotOtherMember 테스트 존재. Java 실행 없음. 회원 상태 영구 보관 비용은 아래 관찰 사항. |
| 7 | PARTIAL | member/service/OAuthMemberService.java:24·97: READ_COMMITTED, 최초 miss 후 provider+길이+providerId로 advisory transaction lock, 잠금 후 재조회, 기존 unique 제약 유지. CustomOAuth2UserService가 별도 Bean 호출. | OAuthMemberConcurrencyIntegrationTest는 GOOGLE 두 요청/5회/동일 UUID·DB 1행 확인. 실행 안 함. 첫 조회 두 개의 miss를 강제하지 않아 경합 검증 강도 제한. |
| 8 | PASS | frontend/src/services/studyRoomChatHistory.ts `upsertChatMessage`: 이진 탐색 후 삽입/교체. RoomChat.tsx:148~150은 결과 스냅샷을 사용해 두 번째 병합·정렬 제거. | chat/history 테스트 통과. 배열 복사·전체 UI 렌더 비용은 남으며 성능 부하 측정 PASS를 의미하지 않음. |
| 9 | PASS | member/service/MemberCommandService.java 제거. StudyRoomPlaylistService의 memberRepository/finishService 주입 제거, FinishService 자체 유지. | 현재 소스/테스트/스크립트 참조 검색 및 이력 확인. 과거 감사의 역사적 참조는 삭제하지 않음. |
| 10 | PASS | frontend/src/components/LoginButton.tsx 제거, RoomPresence.tsx에는 실제 사용하는 MemberStudyStatus 유지. ParticipantGrid.tsx:7·45 import/사용 확인. | 삭제 export의 현재 호출 흔적 없음. 이번 frontend 테스트 통과; production build/실브라우저 표시 재검증 없음. |
| 11 | PARTIAL | frontend/package.json 및 lock에서 leaflet/@types/leaflet 제거. backend/build.gradle websocket starter 선언 하나. | 선언·참조 정리는 확인. npm ci/Gradle dependency resolution/production build는 이번 미실행. |
| 12 | PASS | studyroom/service/StudyRoomVideoRequestLimiter.java에서 validateDuration wrapper 제거. StudyRoomVideoRequestPolicy.java:46·129 실제 검증 유지. | 소스·테스트 참조 재검색. validateLocked/preflight와 MANDATORY 경계 유지. Java 테스트 이번 미실행. |
| 13 | PARTIAL | realtime/security/StompInboundGuard.java:31 ROOM_TOPIC의 8개 suffix 허용 목록과 verifySubscription 공유. SEND 별도 matcher/소속 확인, queued SUBSCRIBE 재확인 유지. | StompInboundGuardTest에 전체 topic/위조/잘못된 목적지/대기 중 소속 회수 검증 존재. Java 실행 없음. |
| 14 | PARTIAL | global/exception/GlobalExceptionHandler.java `response(ErrorCode)` 공유, BusinessException과 두 optimistic lock 예외 매핑 유지. | 기존 controller exception 테스트 보존. 이번 Java 응답 계약 실행 미검증. |
| 15 | PASS | frontend/src/services/studyRoomChatHistory.ts:20은 validateChatMessage 객체 검증 직접 호출. studyRoomChat.ts는 JSON 파싱과 객체 검증 분리. | chat/history 테스트 통과. cursor·roomId·타입 검증 보존. |
| 16 | PASS | frontend/src/services/pageMetadata.ts:13 readPageMetadata 공유. studyRooms.normalizePage와 studySessions.sessionPage 사용, first/last 및 도메인 오류 문자열 유지. | pageMetadata.test.mjs 4개 및 기존 서비스 테스트 이번 통과. null/음수 메타데이터 허용 범위는 아래 보강 제안이며 새 회귀로 확정하지 않음. |
| 17 | PARTIAL | frontend/src/pages/CreateRoomPage.tsx:44~57 unavailable 분기에 revalidator.revalidate 버튼 제공. | 코드상 복구 동선 있음. 브라우저 500→클릭→소속 없음 전환 직접 실행하지 않음. |
| 18 | PASS | frontend/src/services/api.ts:23 이후 unknown JSON을 object/non-null 및 문자열 필드로 확인한 뒤 ApiError 생성. | api.test.mjs 포함 frontend 테스트 통과. null 오류 본문 때문에 HTTP 상태를 잃는 경로 제거. |
| 19 | PARTIAL | frontend/src/features/study/studySessionSync.ts externalChanged가 숨김/변경 중 알림 보존, useStudySession.ts:45 이후 기록·통계 version 갱신. | studySessionSync.test.mjs 3개 통과. 실제 React 다중 탭·BroadcastChannel 불가 환경까지 검증한 것은 아님. |
| 20 | PARTIAL | realtime/config/WebSocketConfig.java:50 setPreservePublishOrder(true). frontend roomStudyStatus.ts는 여전히 도착 순서로 적용. | STOMP outbound 순서 보존 테스트 추가됨. AFTER_COMMIT 간 역전·REST snapshot과 buffered event 경합은 남음. 상세 아래. |
| 21 | PARTIAL | StudyRoomPlaylistService.java:90~103 preflight→metadataAttemptLimiter.acquire→외부 조회. StudyRoomVideoMetadataAttemptLimiter는 회원별 60초/10회, Lua INCR+EXPIRE, Redis 오류 fail-closed. | limiter mock 테스트 확인. 실제 Redis TTL·동시 요청·외부 API 호출량 실행 미검증. 성공 cooldown을 시도 제한으로 대체하지 않음. |
| 22 | PARTIAL | StudyRoomOwnerStompConnectionListener.publishOwnerChange가 DB 조회 실패 이벤트 발행. StudyRoomOwnerLookupRetryCoordinator가 원래 grace deadline·generation 확인·재시도·중복 억제. | 복구/DB 재실패/재접속/방 없음 단위 테스트 존재. 실제 DB 장애 네트워크 실행 없음. scheduler 예약 실패 경로는 아래 잔여 위험. |
| 23 | PARTIAL | docker-compose.yml:49~50 maxmemory-policy noeviction으로 캐시 퇴거가 보안 제한 키를 지우지 않도록 변경. limiter는 저장 실패를 허용하지 않음. | 운영 Redis가 실제 이 설정인지, 메모리 고갈 시 가입/영상 요청 503과 캐시 가용성 부하 검증은 미실행. |
| 24 | FAIL | OAuthMemberService.java:65~94 기존 NAVER 회원의 null/blank 필드 보존은 반영. 그러나 신규 저장 분기 :50~52는 여전히 email/name null을 Member.createOAuthMember에 전달한다. | Member.java:33·36 NOT NULL과 충돌. 기존 회원 테스트 두 개 및 BackendApplicationTests의 provider별 이미지 assertion은 타당하나 신규 선택 정보 누락 테스트 없음. 상세 아래. |
| 25 | PASS | frontend/package-lock.json과 실제 설치 vite 8.2.6, manifest ~8.2.5. 원 지적 GHSA의 8.2.x 수정 경계 8.2.5 이상. | 해당 권고 버전 대조 통과. HMR/프록시/build 실행 및 모든 신규 CVE 전수검증은 아님. |
| 26 | PASS | lock/설치 minimatch 11.0.9, brace-expansion 5.0.13. 원 #26 권고의 수정 경계를 충족. | 알려진 해당 버전 지적 해결. lint/빌드 및 glob 의미 호환성 이번 실행 없음. |
| 27 | PASS | lock/설치 set-cookie-parser 2.7.3. 공식 GHSA의 2.x 수정 버전과 일치. | 기존 BrowserRouter/nginx 배포 의미 유지. 전 의존성 보안 보증은 아님. |
| 28 | PASS | picomatch는 4.0.5 그대로다. 그러나 GHSA-fc5q-39xc-vjpf는 2026-11-18 철회: 보안 문제가 아니라는 공식 정정 확인. | 코드 수정 완료가 아니라 기존 지적 근거 철회로 종결. 과거 CP-28 기록 보존. 다른 picomatch 권고 전체 무해 판정은 아님. |

### Must fix — 최종 완료 판정을 막는 잔여 사항

**FV-A / #24 신규 OAuth 프로필 누락 (중간, 가입 기능 실패)**
- 위치: `backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java:50`, `backend/src/main/java/com/notgae/backend/member/domain/Member.java:33`, `backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java`.
- 역할/문제: 기존 Naver 회원의 선택 정보가 없는 로그인은 보존되지만 신규 회원은 기존 값이 없어 email/name null이 그대로 저장된다. Naver response에 id만 있고 해당 계정 DB 행이 없으면 PostgreSQL NOT NULL 저장 실패가 발생하는 정적 경로다. 외부 공급자 실제 요청으로 재현한 결과는 아니다.
- 권장 수정: 신규 가입에서 필수 정보가 없을 때 명시적 OAuth 오류로 종료할지, 추가 프로필 입력을 받을지 먼저 계약을 정한다. 임의 가짜 email이나 identity 추정값을 넣지 않는다. 기존 Naver 보존과 Google 갱신 의미는 유지한다.
- 필요한 테스트: 실제 PostgreSQL에서 신규 NAVER id-only, email만/name만 누락, blank; 오류 시 행 없음; 기존 Naver 보존 및 Google null image 갱신 회귀. 같은 identity 동시 첫 가입에도 동일 정책 적용.
- 방치 영향: 선택 정보 미제공 신규 사용자가 가입하지 못하고 내부 저장 오류로 끝난다. #24 전체 해결이라고 표시하면 안 된다.

### Should fix — 경합 검증 및 복구의 남은 범위

**FV-B / #20 발행 순서와 DB 변경 순서는 다르다 (중간)**
- 위치: `backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java:19` AFTER_COMMIT, `frontend/src/services/roomStudyStatus.ts` refresh/receive.
- 조건: 이전 트랜잭션 커밋 후 콜백을 지연시키고 다음 상태 트랜잭션 콜백을 먼저 발행하면, publish-order는 그 역전된 발행 순서를 보존한다. 클라이언트는 마지막 수신 payload를 적용한다. GET 중 더 최신 snapshot을 얻어도 buffered 구형 이벤트를 덮어쓸 수 있다.
- 권장: 우선 latch로 커밋/콜백 및 GET 경합을 강제해 재현한다. 계약 유지가 필요하면 이벤트를 REST 재조회 신호로 활용하는 복구를 설계하고, 필요 시 별도 승인으로 revision 계약을 설계한다. occurredAt을 DB 순서로 간주하지 않는다.
- 테스트: 지연 AFTER_COMMIT, snapshot 이후 늦은 구형 이벤트, finish→새 session, 동시 탭. 현재 Node mock STOMP 3개 통과는 Java 트랜잭션 경합 검증이 아니다.

**FV-C / #7 동시성 테스트가 최초 조회 miss 경합을 강제하지 않는다 (중간 검증 공백)**
- 위치: `backend/src/test/java/com/notgae/backend/member/service/OAuthMemberConcurrencyIntegrationTest.java:101`.
- 시작 latch는 두 task의 출발만 맞춘다. 한 요청이 insert/commit까지 끝난 뒤 다른 요청의 첫 SELECT가 실행되어도 테스트는 통과한다. DB 1행/동일 UUID assertion은 유효하지만 advisory lock이 필요한 경합 자체를 반드시 거쳤다는 증거는 아니다.
- 권장: 두 트랜잭션의 최초 miss 이후를 동기화하거나 별도 연결에서 advisory lock을 선점해 대기·재조회 경로를 증명한다. lock 보유 요청 rollback 후 후속 성공, NAVER, 서로 다른 identity의 비차단도 추가한다. 현재 production의 READ_COMMITTED/재조회/unique 제약을 제거하지 않는다.

**FV-D / #22 예약 실패 시 복구 작업을 잃는 경로 (낮음~중간, 조건부)**
- 위치: `backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerLookupRetryCoordinator.java:119~140` schedule.
- scheduler.schedule이 예외를 던지거나 null이면 pending을 제거하고 로그만 남긴다. 일시 예약 실패 이후 프로세스가 계속 실행되어도 재등록 경로가 없다. DB 재조회 실패 재시도와는 다른 경로다. 일반 운용 중 발생 빈도는 측정하지 않았다.
- 권장: 예약 실패의 운영 알림과 별도 제한된 재등록/대조 경로를 정한다. 종료 중 rejection에 무한 재시도를 추가하지 않는다. 일회 schedule rejection 후 회복·중복 이벤트·재접속 테스트 필요.

### Nice to have — 잔존 복잡성과 보존할 설계
- `StudyRoomOwnerConnectionRegistry.memberStates`는 generation ABA 방지를 위해 회원 상태를 제거하지 않는다고 명시한다. 장기 실행 중 누적 사용자 수에 비례하는 메모리 비용은 남지만, 명시된 정확성 선택을 새 확정 버그로 세지 않는다. 무조건 remove하면 stale generation 안전성이 깨진다. 누적 사용자 규모와 메모리 측정 후 별도 설계.
- `pageMetadata.ts:17`은 null 응답에서 도메인 오류 대신 TypeError가 나고 음수 integer도 허용한다. 이전 normalizePage/sessionPage에도 동일 수준의 검증이 있었으므로 #16이 만든 새 회귀로 단정하지 않는다. `unknown` 입력 경계 및 null/음수/unsafe integer/빈 페이지 테스트를 추가할 후보다. 현재 4개 테스트는 두 형식·우선순위·누락·first/last만 검증한다.
- 강퇴 정산과 일반 finish의 구간 저장 중복은 남는다. 이번에는 통계 정확성·트랜잭션 유지가 우선이며 public 서비스 호출로 합치지 않는다.
- CSRF bootstrap의 공유 promise/개별 abort/직전 cookie 재확인, HTTP session state와 회원 registry 분리, STOMP preSend와 beforeHandle 검증, playlist preflight와 locked 최종 검증은 삭제할 중복이 아니다.
- AddTxService는 외부 조회 뒤 별도 Bean 트랜잭션에서 최종 검증한다. auto-playback의 두 revision과 owner registry 락/DB commit 경계를 유지한 코드를 확인했다. 모든 scheduler/복구 분기를 전수 실행한 것은 아니다.

### 테스트 실행과 증거의 한계
1. `cd frontend; node --experimental-strip-types --test tests/*.test.mjs`: 첫 실행 182개 중 179 PASS, 3 FAIL, 0 skip, 17.199초. 실패 이름/원인을 수집하기 위한 두 번째 실행도 179/3, 15.540초. 오류는 `chatNetwork.test.mjs` 3개 모두 localhost connect EACCES였다.
2. 환경 제한을 해제하고 해당 파일만 `node --experimental-strip-types --test tests/chatNetwork.test.mjs` 실행: 3/3 PASS, 0 fail, 1.483초. 합산하여 모든 182개가 적어도 한 번 통과했으나, 한 번의 전체 실행 182/182 성공이라고 기록하지 않는다.
3. chatNetwork는 Node HTTP/ws와 `stomp-fixture.mjs`를 쓰는 실제 소켓 테스트다. Java Spring 서버·PostgreSQL/Redis·OAuth 브라우저 E2E가 아니다.
4. 백엔드 Gradle/빌드는 이번 실행하지 않았다. 이번 요청의 두 감사 파일 외 쓰기 제한과 기존 build/test 산출물 보존을 위해 기존 보고서를 덮어쓰는 실행을 하지 않았다. 기존 성공 기록은 역사적 참고이며 현재 3ab88f9의 PASS로 전용하지 않는다. 새 OAuth/registry/복구 테스트는 소스 검토 수준이다.
5. production build, lint, npm ci, 실제 PostgreSQL advisory lock 경쟁, Redis 메모리 압력/TTL, Google/Naver 브라우저 E2E, 다중 탭, 운영 TLS/proxy/cookie/log, 장기 연결/부하 및 모든 CVE 전수검색은 NOT VERIFIED.
6. 자연 세션 만료 최초 실패와 WS-CLEANUP-01은 기존 안정성 관찰 항목으로 유지. 테스트 종료 Hikari/PostgreSQL 경고를 새 실패로 계산하지도, 원인 해결로 선언하지도 않는다.

### 미커밋 변경 분리
감사 시작 전부터 아래 6개가 modified였다. diff와 whitespace 제외 diff를 대조했으며 import 제거/순서·공백·annotation 줄 분리이고 assertion 삭제는 확인되지 않았다. owner listener 운영 변경도 미사용 StudyRoom import/공백 정리뿐이다. main 병합 내용에 포함된 것으로 표시하지 않는다.
- backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java
- backend/src/test/java/com/notgae/backend/realtime/StudyRoomStompNetworkIntegrationTest.java
- backend/src/test/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListenerTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackRevisionIntegrationTest.java
- backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackEventIntegrationTest.java
- backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistConcurrencyIntegrationTest.java
미추적 Ponytail/QA/R5 review patch·JSON 및 docs/audit는 기존 그대로 보존. 감사는 이 두 Markdown에만 기록했다.

### 의존성 권고 재대조 출처
- [Vite 원 권고](https://github.com/vitejs/vite/security/advisories/GHSA-p4f5-76q4-ffq7): 8.2.x 수정 8.2.5. 현재 8.2.6.
- [minimatch escape 권고](https://github.com/isaacs/minimatch/security/advisories/GHSA-c859-jr93-m5j4): 수정 11.0.8. 현재 11.0.9.
- [brace-expansion 권고](https://github.com/juliangruber/brace-expansion/security/advisories/GHSA-6jwq-xf8q-xcwh): 5.x 수정 5.0.13. 현재 일치.
- [set-cookie-parser 권고](https://github.com/nfriedly/set-cookie-parser/security/advisories/GHSA-mxfr-qhmh-pcx4): 2.x 수정 2.7.3. 현재 일치.
- [picomatch 권고 철회](https://github.com/advisories/GHSA-fc5q-39xc-vjpf): 11월 18일 철회, 보안 문제가 아니라는 설명. 원 발행기관 URL은 이번 조회 404였고 GitHub 공식 정정으로 확인했다.

### 최종 판정과 우선순위
**Verdict: 조건부 개선 확인 / 전체 완료 판정 보류.** 간접 참조와 안전 경계를 유지하면서 미사용 코드·중복을 줄였고, 주요 보안 수정은 현재 코드에 남아 있다. 그러나 #24 신규 프로필 누락은 미해결이고 #20 순서 경합, Java 실행 증거, 운영 검증이 남았다. 이번 실행에서 확정된 새 프론트엔드 assertion 회귀는 없었다.
1. #24 신규 필수 정보 누락의 가입 정책과 PostgreSQL 실패 테스트를 먼저 확정한다.
2. 현재 SHA/기존 미커밋 변경을 명시한 상태로 백엔드 관련 및 전체 회귀를 별도 허용된 실행 환경에서 검증한다. #7 강제 경합, #20 callback/snapshot 경합, #22 scheduler 실패를 우선 보강한다.
3. OAuth 브라우저/멀티탭/운영 Redis·쿠키·로그 검증, 장기 registry 메모리와 채팅 부하 관찰을 수행한다.
4. #28은 철회 정정으로 관리하고 근거 없는 패키지 교체를 하지 않는다. 페이지 파서 경계 보강과 남은 중복은 위 정확성 검증 뒤 별도 승인한다.
Lean: 이번에는 코드/의존성을 제거하지 않았다. 이미 병합된 감소량과 추가 가능한 감소량을 혼합하거나 추정 줄 수를 성과로 계산하지 않았다.
Not checked: 위 실행 미검증 범위와 전 파일의 모든 분기. 28개 원 지적에 대한 대조 완료가 프로젝트의 모든 결함 부재를 의미하지 않는다.

## FV-02 실행 검증 시작 (2026-11-22 KST)
- 사용자가 로컬에서 가능한 검증 실행 및 본 문서 갱신 승인. 기준 main 3ab88f9, 기존 modified 6개/미추적 파일 보존. 소스·테스트·설정 자동 수정 없음.
- `frontend: npm test` 전체 182/182 PASS, 실패/skip 0, 24.955초. FV-01의 분할 실행 한계를 해소했다. Node STOMP fixture이며 Java 서버 검증과 구분한다.
- `frontend: npm run build` 및 `backend: .\gradlew.bat test --console=plain --rerun-tasks` 실행 중. 최종 결과는 아래 후속 기록을 우선한다. 테스트·빌드 생성 산출물은 이번 실행 승인 범위로 취급하며 성공을 미리 선언하지 않는다.
- FV-02 중간 결과: `npm run build` 성공(exit 0), TypeScript 검사 및 Vite 8.2.6 production bundle 110 modules, Vite 단계 30.03초. PLUGIN_TIMINGS는 성능 안내이며 빌드 실패 아님. 백엔드 전체 테스트는 실행 중.
- FV-02 추가 결과: `npm run lint` exit 0, `npm ls --depth=0` exit 0. 설치된 직접 의존성 invalid/missing 없음, Leaflet 없음. manifest/lock 파일 수정 없이 검사했다. 프론트 테스트·타입/production build·lint 통과를 확인했으나 실제 OAuth/멀티탭 브라우저 E2E는 별개다.

### FV-02 재개 (2026-11-23 KST)
- HEAD 3ab88f9 및 기존 modified 6개/미추적 파일 동일. frontend 182/182, build/lint/npm ls 성공은 재사용하며 재실행하지 않음.
- 이전 Gradle 세션은 종료되어 재연결 불가. 테스트 프로세스 없음, 새 HTML 보고서 없음. 남은 XML 2개/12 tests는 11월 22일 22:40 자료로 이번 실행 시작 전 결과임. binary 결과는 23:25에 갱신됐으나 최종 성공 증거로 사용하지 않음.
- 미완료 백엔드 검증만 `.\gradlew.bat test --console=plain`으로 재개. --rerun-tasks 생략하여 완료된 컴파일 재사용. 실제 종료 결과와 새 XML을 확인 후 판정할 예정.
- FV-02 중단 원인 확인: Gradle daemon-21516.out.log에 11월 22일 23:25 `Build cancelled while executing task :test`, BUILD FAILED 15m 6s 기록. assertion 실패로 분류하지 않으며 재개 실행 결과와 구분한다.

## FV-03 — 사용자 백엔드 전체 회귀 결과 확인 및 판정 갱신 (2026-11-23 KST)

### 증거와 실행 주체
- 사용자 전달 터미널: `BUILD SUCCESSFUL in 11m 24s`, `4 actionable tasks: 1 executed, 3 up-to-date`. Codex가 직접 완료한 백엔드 실행으로 기록하지 않는다.
- 사용자가 지정한 `backend/build/test-results.zip`, `backend/build/reports/tests/test.zip`은 확인 시점에 해당 경로에 없었다. 대신 현재 로컬의 `backend/build/test-results/test/TEST-*.xml` 84개와 `backend/build/reports/tests/test/index.html`을 직접 읽었다. ZIP 자체를 열어 검증한 것으로 주장하지 않는다.
- XML 합계 **690 tests / failures 0 / errors 0 / skipped 0**, HTML **690 tests / failures 0 / skipped 0 / success 100%**로 일치. HTML 테스트 시간 10m36.98s는 전체 Gradle 실행 11m24s와 다른 측정 범위다.
- XML 파일들은 2026-11-23 14:58:59 KST에 생성된 결과이며, 테스트 시작 timestamp는 같은 날 14:48 이후다. 과거 22:40의 12개 결과를 잘못 합산하지 않았다. HTML SHA256: `E256E1BA4F82B731DC421822504700FC99CEF675F92E33935EB589AB352F0AFD`.
- 확인 당시 main HEAD `3ab88f9de9c695a820462b73d6c066ae67a49165`, 기존 미커밋 6개 그대로. 기존 modified+미추적 파일(감사 폴더 제외)의 경로/내용 통합 SHA256 `941A6D336E0361811EBDF96274F68253329FF608123C18A534D49660E9D9BA50`은 FV-02 재개 당시와 동일하다. XML은 소스 SHA를 내장하지 않으므로 사용자 실행 보고·현재 상태와 대조한 결과이지 실행 순간 소스의 암호학적 증명은 아니다.
- frontend는 앞서 Codex가 실행한 `npm test` 182/182, production build, lint, npm ls 성공을 재사용한다. 이번에는 테스트·빌드를 재실행하지 않았다.

### 확인한 핵심 테스트 결과

| 테스트 클래스 | 통과 수 | 확인 범위 |
|---|---:|---|
| BackendApplicationTests | 3 | 컨텍스트, Google/Naver 생성·갱신·조회 |
| StudyRoomModerationSettlementIntegrationTest | 12 | 강퇴/밴 정산, rollback, pause/finish 동시성 |
| HttpSessionWebSocketRevocationIntegrationTest | 12 | 로그아웃·다중 탭/세션 격리·실제 idle expiry·Origin·DB 부작용 차단 |
| CsrfIntegrationTest | 25 | 쿠키/헤더, unsafe 메서드, 로그아웃, OAuth state·session 변경 |
| SqlLoggingIntegrationTest | 7 | 기본/운영/디버그 profile 조합의 로그 정책 |
| OAuthMemberConcurrencyIntegrationTest | 1 | 현재 구현된 GOOGLE 동시 최초 로그인 시나리오(내부 5회) |
| OAuthMemberServiceTest | 11 | identity 검증, lock 이후 재조회, Naver 기존 프로필 보존 |
| StudyRoomOwnerConnectionRegistryTest | 13 | 회원별 락 격리·연결/회수·generation |
| StudyRoomOwnerLookupRetryCoordinatorTest | 5 | lookup 실패 복구·재시도·중복/재접속 방어 |
| StompInboundGuardTest | 49 | 목적지·인증·인가·queued SUBSCRIBE |
| StudyRoomControllerExceptionTest / StudySessionOptimisticLockExceptionTest | 3 / 1 | 오류 응답 계약 |
| StudyRoomVideoMetadataAttemptLimiterTest / RoomJoinAttemptLimiterTest | 2 / 3 | mock Redis의 제한·실패 차단 |

위 표는 전체 690개 중 관련 부분집합이다. 전체 XML의 failure/error/skip가 0인 것을 별도로 집계했다. `realContainerIdleExpiryClosesExistingConnection` 및 `studyStatus_backToBackPauseResume_preservesPublishOrder`도 성공 결과에 포함된다. 한 번의 성공을 근거로 WS-CLEANUP-01과 자연 만료의 과거 경합이 영구 해결됐다고 판정하지 않는다.

### 판정 기준 분리 및 28건 최신 상태
PASS는 원 지적에 대한 현재 구현과 확보된 로컬 검증의 합격이며 운영 배포/E2E 전체 보증이 아니다. 실행 대기만 이유였던 #1/#2/#3/#4/#6/#11/#13/#14를 PASS로 변경한다. PARTIAL은 구현의 미해결 범위 또는 원 지적에 직접 필요한 추가 검증이 남은 경우로 제한한다.

| # | 최신 상태 | FV-03 판단 |
|---|---|---|
| 1 | PASS | 정산 PostgreSQL 통합 및 전체 회귀 확인 |
| 2 | PASS | 실제 HTTP/WS 회수·idle 만료·세션 격리 확인; 장기 안정성 관찰 별도 |
| 3 | PASS | backend CSRF 25개+frontend CSRF 연동 검증; 실제 공급자 브라우저 E2E 별도 |
| 4 | PASS | profile 로그 검증 7개 통과; 운영 override·과거 로그 보관 점검 별도 |
| 5 | PARTIAL | 서비스 회귀 통과, React 오류→복구 버튼→정상 조작 브라우저 검증 남음 |
| 6 | PASS | 회원별 락 격리 검증 13개 통과; 상태 보관의 장기 메모리 관찰 별도 |
| 7 | PARTIAL | 현재 동시성 테스트 실행 성공. 두 최초 조회 miss를 강제하는 경합·rollback/NAVER 확장 검증은 여전히 없음 |
| 8 | PASS | 기존 frontend 채팅/history 검증 유지 |
| 9 | PASS | 제거 후 컨텍스트·회원 경로·전체 회귀 성공 |
| 10 | PASS | 컴포넌트 제거 후 frontend 테스트·타입/production build 성공 |
| 11 | PASS | frontend 설치 의존성 검사/build 및 backend 컴파일·회귀 성공. clean npm ci 실행은 아님 |
| 12 | PASS | 실제 정책 검증을 보존한 wrapper 제거 후 backend 회귀 성공 |
| 13 | PASS | STOMP guard 49개 및 네트워크 회귀 성공 |
| 14 | PASS | 오류 응답·optimistic lock 회귀 성공 |
| 15 | PASS | JSON 왕복 제거 후 frontend 회귀 성공 |
| 16 | PASS | 페이지 parser 공통화 테스트·production build 성공; 입력 경계 보강 제안은 별도 |
| 17 | PARTIAL | UI 복구 코드 존재, 실제 브라우저 오류→재시도 클릭 검증 남음 |
| 18 | PASS | null/비정상 오류 JSON 처리 frontend 회귀 성공 |
| 19 | PARTIAL | sync helper 검증 성공, 실제 React 다중 탭 갱신 E2E 남음 |
| 20 | PARTIAL | publish-order 테스트 성공. AFTER_COMMIT 간 순서·snapshot 경합 검증/해결은 별개 |
| 21 | PARTIAL | limiter·playlist 회귀 성공. 실제 애플리케이션 경유 Redis 동시 시도 제한/외부 호출량 검증 남음 |
| 22 | PARTIAL | 기존 복구 테스트 5개 성공. scheduler.schedule 실패 후 복구 경로 FV-D는 미해결 |
| 23 | PARTIAL | noeviction 설정 및 fail-closed 단위 테스트 확인. 메모리 고갈 상태의 제한 키 보존·애플리케이션 동작 검증은 아직 부족 |
| 24 | FAIL | 기존 Naver 회원 보존 테스트는 성공하나 신규 email/name 누락 저장 경로를 검증하거나 해결하지 않음 |
| 25 | PASS | 기존 권고 수정 버전 + frontend build/lint 성공 |
| 26 | PASS | 기존 권고 수정 버전 + frontend lint/build 성공 |
| 27 | PASS | 기존 권고 수정 버전 유지 |
| 28 | PASS | 권고 철회에 따른 정정 종결; 코드 패치 완료라는 의미가 아님 |

**최신 합계: PASS 19 / PARTIAL 8 / FAIL 1 / NOT VERIFIED 0.** 별도 실행 지표: 사용자 backend 690/690 PASS, Codex frontend 182/182 PASS 및 build/lint/npm ls PASS. 이제 백엔드 전체 실행 자체를 미검증으로 표시하지 않는다.

### 중단 전 Redis 실험의 정확한 상태
- FV-02에서 Codex가 일회용 `redis:7-alpine` 컨테이너로 순차 Lua INCR/최초 EXPIRE를 실행했다. 반환 1~11, 관측 TTL 52초, 정책 noeviction과 counter=11 유지까지 확인했다. 동시 요청 검증은 하지 못했다.
- 메모리 압력 실험은 여러 SET을 하나의 EVAL에서 실행하여 예상 OOM 대신 32를 반환했고, 감사용 검사 자체가 실패했다. 이 실험으로 noeviction 동작 실패를 확정하거나 메모리 고갈 검증 성공을 주장하지 않는다. 컨테이너는 finally에서 종료했다.
- 재검증 시 독립된 여러 요청으로 메모리 압력을 만들고 실패 응답/기존 키/TTL/애플리케이션 fail-closed를 함께 확인해야 한다. 이번 사용자 XML 제출 후에는 추가 실험을 실행하지 않았다.

### 최종 결론
로컬 전체 회귀 검증 공백은 해소됐다. 그러나 테스트 통과가 테스트에 없는 #24 신규 프로필 누락, #20 callback/snapshot 경합, #22 예약 실패 경로를 해결하지 않는다. 후속 우선순위는 #24 신규 가입 정책/재현 → #7 강제 경합 및 #20/#22 미검증 경로 → #5/#17/#19 브라우저·#21/#23 Redis 운영 조건 검증이다.
이번 변경은 본 AUDIT_FINDINGS.md 누적 기록만이며 운영/테스트/설정/기존 미커밋 파일 수정, commit/push/PR/merge는 없다. AUDIT_PROGRESS.md의 이전 FV-01 합계는 역사적 기록이며 최신 판정은 본 FV-03을 따른다.


## FV-04 — #7 OAuth 최초 로그인 강제 경합 재검증 (2026-11-23 KST)

### 기준 및 판정
- 현재 브랜치 `fix/ponytail-24-naver-required-profile`, HEAD `d0f572ae1562e30dcd1d99fea095a4ea17d15300`. 브랜치 전환/원격 fetch/commit/push/PR/merge 없음. 원격 병합 상태를 이번에 새로 확인한 것은 아니다.
- **#7: PARTIAL → PASS.** FV-C의 최초 SELECT 두 건 miss 강제, 실제 advisory lock 대기, commit/rollback 후 재조회, NAVER 및 다른 identity 비차단 검증 공백을 이번 실행으로 해소했다. 운영 코드는 수정하지 않았다.
- #24는 이전 작업에서 신규 Naver 필수 정보 오류 정책 및 PostgreSQL INSERT 미발생을 검증했고 관련 28/28, backend 전체 706/706 통과했다. 해당 수정은 현재 로컬 HEAD에 포함되어 있다. 따라서 #24의 FV-03 FAIL 판정은 PASS로 갱신한다. 외부 공급자 브라우저 E2E/원격 main 확인과는 구분한다.
- 현재 종합 상태: **PASS 21 / PARTIAL 7 / FAIL 0 / NOT VERIFIED 0**. 남은 PARTIAL은 #5, #17, #19, #20, #21, #22, #23이며 이번에 이 항목을 재검증했다고 표시하지 않는다.

### 변경 및 재현 근거
- 테스트만 변경: `backend/src/test/java/com/notgae/backend/member/service/OAuthMemberConcurrencyIntegrationTest.java`.
- `TestConfig.observeMemberLookups`(78행): 테스트 전용 BeanPostProcessor/관찰 프록시가 실제 Repository 호출 결과를 그대로 유지한다. 작업 스레드의 ThreadLocal observer만 최초 조회 결과 이후를 동기화하며 finally에서 제거한다. DB 조회 결과를 mock하거나 운영 lock을 대체하지 않는다.
- `forcedInitialMiss_waitsForAdvisoryLockAndRecoversAfterCompletion`(341행): GOOGLE/NAVER × 선행 트랜잭션 commit/rollback = 신규 4개.
- 서로 다른 PostgreSQL 연결 PID 2개, 실제 최초 조회 Optional.empty 2건, READ COMMITTED를 확인한 뒤 양쪽을 진행시킨다.
- 먼저 생성한 요청은 INSERT를 flush하고 트랜잭션을 유지한다. `pg_locks`에서 상대 연결의 미획득 advisory lock 1건을 관측하며 두 Future 모두 완료 전임을 확인한다. 단순 sleep/출발 latch만으로 경합을 주장하지 않는다.
- 잠금 유지 중 동일 provider의 다른 ID 및 다른 provider의 동일 ID 요청이 제한 시간 내 완료되는지 검증한다.
- commit이면 두 요청이 동일 UUID를 받고 대상 DB 행은 1개다. rollback이면 첫 INSERT가 취소되고 후속 요청이 별도 UUID로 생성하여 대상 DB 행은 여전히 1개다. 양쪽 잠금 후 재조회 총 2회, SQL INSERT 횟수(commit 3 / rollback 4, 독립 identity 2건 포함), 완료 후 해당 PID들의 advisory lock 0건을 확인한다.
- 기존 16개 통합 사례와 12개 단위 사례의 assertion은 삭제/완화하지 않았다. OAuth 정책/READ_COMMITTED/UNIQUE/Advisory Lock 운영 구현은 변경하지 않았다.
- 최종 테스트 파일 SHA256: `6f9b6442ae8f31f00c5f222cd3dde74f09b820da8743daf11385bd311b4e3323`.

### 실행 기록 및 실패 원인
모든 명령은 `backend` 디렉터리에서 실행했다.
1. `./gradlew.bat test --tests '*OAuthMemberConcurrencyIntegrationTest' --tests '*OAuthMemberServiceTest' --console=plain`
   - 최초 구성: 32개 중 기존 28개 통과, 신규 4개 실패, 6분 47초. 작업 스레드 내부 예외가 holderReady 대기 assertion에 가려졌다.
2. `./gradlew.bat test --tests '*OAuthMemberConcurrencyIntegrationTest.forcedInitialMiss*' --console=plain`
   - 진단 실행: 4개 모두 실패, 8분 27초. Spring Data Repository spy에서 `invocation.callRealMethod()` 사용으로 MockitoException 발생. 운영 코드 결함으로 판정하지 않는다.
   - 해결: 테스트 스파이를 실제 Repository를 호출하는 관찰 프록시로 교체했다. 대기 assertion은 유지하고 Future 내부 예외를 드러내도록 했다. 롤백 사례에 실제 INSERT flush도 추가했다.
3. 첫 번째와 동일 명령으로 최종 실행: **32/32 PASS**, failures/errors/skipped 모두 0. **BUILD SUCCESSFUL, 7분 4초**, 종료 코드 0. 사용자 중단 후 기존 실행 세션의 완료 결과와 XML을 확인했으며 중복 실행하지 않았다.
   - `TEST-com.notgae.backend.member.service.OAuthMemberConcurrencyIntegrationTest.xml`: 20/20.
   - `TEST-com.notgae.backend.member.service.OAuthMemberServiceTest.xml`: 12/12.
   - 강제 경합 4개 개별 실행 시간: Google commit 1.018초, Google rollback 0.642초, Naver commit 0.624초, Naver rollback 0.566초.
   - 결과 XML 생성 시각: 2026-11-23 18:56:12 KST.
- `git -c core.whitespace=cr-at-eol diff --check` 통과.

### 검증 한계 및 보존
- 서비스 + 실제 PostgreSQL 16 Testcontainers 검증이다. Google/Naver 실제 HTTP callback, 브라우저 동시 OAuth 승인, 다중 서버 부하/DB 네트워크 장애는 이번 실행 범위 밖이다.
- 이번 최종 실행은 관련 32개만 대상으로 했다. 이전 backend 전체 706개 통과 기록은 보존하되 신규 테스트 추가 후 전체 710개를 실행했다고 주장하지 않는다.
- 시작 시 기존 변경/미추적 27개 파일의 SHA256을 수집했고, 본 기록 추가 직전 모두 동일함을 확인했다. 기존 미커밋 backend 6개, 감사 패치/JSON, AUDIT_PROGRESS.md와 기존 감사 기록을 보존했다. AUDIT_FINDINGS.md는 이 절만 누적 추가한다.
- 이번 변경은 테스트 1개 + 본 감사 문서의 누적 기록뿐이다. 운영 코드 수정이나 Git 확정 작업 없음.
- 다음 항목: #5 실제 브라우저의 API 오류 → 복구 버튼/창 복귀 → 정상 조작 검증. #20/#22는 운영 변경 전 원인 및 수정 방안을 먼저 보고해야 한다.


## FV-05 — #5 API 장애 이후 실제 React/STOMP 복구 검증 (2026-11-23 KST)

### 기준과 최종 판정
- 현재 `main`, HEAD 및 로컬 추적 `origin/main` 모두 `18f4f31fd7e6261e736b0c58d67a39169abaead0`; `origin/main..HEAD` 커밋 차이 없음. 이번 실행에서 fetch/원격 재조회는 하지 않았다.
- #7/#24 완료 기록은 유지한다. 이번 작업은 #5만 검증하며 다른 PARTIAL 분석/수정은 하지 않았다.
- **#5: PARTIAL → FAIL.** 최초 500/네트워크 오류의 버튼 복구 자체는 실제 UI에서 PASS다. 그러나 필수 시나리오 C의 방 간 미지원 캐시 격리와 D의 연속 재시도 요청 억제는 실제 실패했다. 서비스 재호출 성공만으로 전체를 PASS 처리하지 않는다.
- 최신 항목 합계: **PASS 21 / PARTIAL 6 / FAIL 1**. 프로젝트 전체 검증 완료가 아니다.

### 실행 환경 및 변경 파일
- 신규 `frontend/tests/roomCapabilities.browser.mjs`: 기존 설치 Playwright + Chrome 157.0.8103.80 headless, Vite 소스 서버, 실제 RoomChat/React Router 렌더링, 실제 클릭 및 WebSocket/STOMP fixture 송수신.
- 기존 `frontend/tests/stomp-fixture.mjs`를 재사용했다. REST API만 격리된 loopback HTTP 서버/Playwright 라우트에서 응답을 제어한다. 운영 backend/DB로 요청을 전달하지 않는다. 새 라이브러리 설치, production build 없음.
- 작은 테스트용 Router harness에서 방 변경/unmount를 제어한다. 앱 전체 라우팅/실제 Spring 인증 서버를 재현한 것은 아니다.
- 운영 코드, 기존 테스트/assertion, 설정/package 파일은 수정하지 않았다. 변경은 위 신규 테스트 + 본 문서 누적 기록이다. 테스트 서버/브라우저는 finally에서 종료한다.

### 실제 명령과 결과
기존 관련 테스트(작업 디렉터리 `frontend`):
```powershell
node --experimental-strip-types --test tests/roomCapabilities.test.mjs tests/studyRoomChat.test.mjs tests/studyRoomPresence.test.mjs tests/roomStudyStatus.test.mjs tests/studyRoomChatHistory.test.mjs
```
- **29/29 PASS**, fail/cancelled/skipped 0, 종료 코드 0, 9.569초. 전체 npm test가 아니다.

신규 브라우저 테스트(저장소 루트):
```powershell
$env:PLAYWRIGHT_MODULE='C:/Users/yong/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs'
node --test frontend/tests/roomCapabilities.browser.mjs
```
- 최초 실행: 시나리오 10개 중 **7 PASS / 3 FAIL**, 종료 코드 1, 84.027초.
- 네트워크 실패 횟수·다른 방 실제 UI 진단을 추가하고 기존 오류 문구 assertion을 더 정확하게 한 최종 실행: 동일 **7 PASS / 3 FAIL**, 종료 코드 1, 65.950초.
- Node TAP은 부모 테스트의 `subtestsFailed`까지 포함해 tests=11, pass=7, fail=4로 출력한다. 실제 독립 시나리오 실패는 3개다. 실패를 숨기거나 expected failure로 바꾸지 않았다.
- 신규 파일은 `.browser.mjs`이므로 기본 `npm test`의 `*.test.mjs` glob에 포함되지 않는다. 수정 후 이 명령을 명시적으로 다시 실행해야 한다.
- 전체 backend Gradle, 전체 frontend npm test, lint, production build는 미실행. 잔여 항목을 모두 처리한 다음 최종 단계에서 한 번 실행한다.

### 시나리오별 결과 및 요청 근거
GET 수는 presence/study-status/chat-messages 세 경로만 집계한다. 연결 후 정상 snapshot 초기화와 visibility 동기화도 포함되므로, 탐지 재시도 횟수와 구분한다.

| 시나리오 | 판정 | 화면/연결 및 관측 결과 |
|---|---|---|
| A: 최초 HTTP 500 → 200 + 다시 확인 | PASS | 최초 GET 3건이 500. 오류 문구+버튼 표시, 채팅 입력 비활성, socket 0개. 버튼 1회로 탐지 3건 재실행 후 참여자/공부 일시정지/기존 채팅 기록 렌더링 및 입력 활성. 실제 채팅 SEND/echo 확인. |
| A/D: 복구 후 STOMP 끊김·재연결 | PASS | fixture socket terminate → 소속 재확인/2초 후 재연결 안내 → 자동 재연결 1회 → 새 채팅 SEND/echo 성공. 500 복구+연결 snapshot+재연결을 합쳐 optional GET 총 16건. 서버측 Spring 권한 회수 검증은 아님. |
| B: fetch 네트워크 실패 → 복구 | PASS | 최초 3건을 Playwright `route.abort('failed')`로 실패시킴. 오류/버튼/입력 비활성 확인. 버튼 1회 후 UI 및 socket 송수신 정상. 복구 후 서버가 받은 optional GET 8건(탐지 3+정상 snapshot/sync 5). |
| C: 401 | PASS | 권한 오류 안내, socket 0개. 200 전환+버튼 1회 후 기능 모두 복구. 미지원 캐시로 저장되지 않음. 전체 optional GET 11건(실패 3+복구 탐지 3+정상 snapshot/sync 5). |
| C: 403 | PASS | 401과 동일한 권한 오류/비캐시/복구 결과, optional GET 11건. 실제 앱 루트 로그인 화면 이동 E2E까지 검증한 것은 아님. |
| C: 404 같은 방 반복 억제 | PASS | 최초 3건 후 같은 방 재탐지는 추가 GET 0건, 세 capability=false 유지. |
| C: 501 같은 방 반복 억제 | PASS | 최초 3건 후 같은 방 재탐지는 추가 GET 0건. |
| C: 404 후 다른 정상 방으로 변경 | FAIL | 방 2를 200으로 준비했지만 optional GET 0건, presence/studyStatus/history 모두 false. 실제 방 2 참여자 UI에 '온라인 정보 준비 중' 표시. |
| C: 501 후 다른 정상 방으로 변경 | FAIL | 위와 같은 캐시 오염. 정상 방에 대한 탐지가 생략됨. |
| D: 다시 확인 연속 5회 클릭 | FAIL | 실패 후 응답을 보류한 상태에서 클릭 간 60ms로 5회 클릭. 첫 실행 보류 해제 직전 추가 GET 15건, 최종 실행 같은 관측 지점 13건(후속 도착 포함 최종 집계는 동일 총 23건 = 최초 3+재시도 15+정상 snapshot/sync 5). 이전 요청 취소는 되지만 서버 도착 요청을 하나로 합치지 못함. 게이트 해제 후 복구는 성공; 영구 로딩은 관찰되지 않음. |
| D: 이전 요청 지연 중 방 변경 | PASS | 방 1 GET 3건 보류 → 방 2 전환/정상 렌더링 → 이전 응답 해제. AbortSignal 3건, 이전 방 기록 표시 0건. |
| D: 요청 중 unmount | PASS | GET 3건 보류 → unmount → 응답 해제. AbortSignal 3건, 채팅 DOM/socket 0개, 늦은 기록 렌더링 없음. |
| D: 숨김/복귀 이벤트 처리 | PASS(합성 이벤트 한정) | 실제 React에서 visibilityState를 테스트용으로 바꾸고 visibilitychange dispatch. hidden 동안 추가 optional GET 0, visible 복귀 후 presence/study-status GET 2건, 기능 정상. 전체 optional GET 10건. |
| D: 실제 OS 탭 숨김/복귀·브라우저 throttling | NOT VERIFIED | headless 합성 이벤트를 실제 OS 백그라운드 수명주기 검증으로 취급하지 않음. |

성공 시나리오에서는 실제 페이지 예외 0건, 복구 이후 채팅 입력 활성/오류 재시도 버튼 제거를 확인했다. 실패 시나리오는 핵심 assertion에서 중단되므로 그 이후 경로까지 PASS로 주장하지 않는다. 긴 시간의 영구 로딩/탭 절전·프로세스 재개를 검증한 것은 아니다.

### 확인된 결함과 승인 전 최소 수정 제안
1. **중간 — 다른 방까지 미지원 캐시가 전파됨.** `frontend/src/services/roomCapabilities.ts:15,26,42,53`: module 전역 Set의 키가 presence/studyStatus/history뿐이며 roomId가 없다. 방 1의 404/501이 다른 방 탐지에도 재사용된다. 최초 발견 #5에도 방 없는 404의 전역 캐시 위험이 언급되어 있었다.
   - 최소안: 미지원 판정을 방+기능 범위로 제한하고, 캐시 수명/크기를 제한하거나 방 세션 생명주기에 귀속한다. 동일 방의 404/501 반복 억제 정책과 401/403 비캐시는 유지한다. 상태 코드만으로 서버 전체 미지원이라고 단정하지 않는다.
   - 영향: roomCapabilities 서비스와 관련 테스트. REST/STOMP 계약/인증 정책 변경 불필요.
2. **낮음 — 재시도 중 연속 클릭의 요청 증가.** `frontend/src/components/RoomChat.tsx:30,63,91,228`: 오류가 남은 상태에서 재시도 버튼이 계속 활성화되고 클릭마다 capAttempt가 증가한다. 이전 effect를 abort해도 다음 3개 요청이 매번 새로 나간다. 이번 측정은 사용자 5회 클릭에 따른 요청 증가이며 자동 무한 재시도라고 주장하지 않는다.
   - 최소안: 탐지 pending 상태 + 동기 ref guard로 한 번의 탐지만 진행하도록 하고, 완료/실패/취소 시 일관되게 정리한다. 버튼 진행 표시/disabled를 적용하되 방 변경/unmount의 AbortController 및 늦은 응답 차단은 유지한다.
   - 영향: RoomChat의 탐지 UI/effect와 직접 관련 테스트. 인증/인가·STOMP 연결 계약 변경 불필요.
- **운영 수정은 아직 승인받지 않았으므로 적용하지 않았다.** 기존 failing browser assertions를 그대로 유지한 채 위 두 수정에 대한 사용자 판단을 기다린다.

### 미검증과 다음 단계
- 실제 백엔드/실제 JSESSIONID 인증/실제 운영 프록시·네트워크, 브라우저 OS background throttling은 범위 밖이다. 격리 fixture 테스트를 production E2E라고 표현하지 않는다.
- 수동 보완: 테스트/스테이징 환경에서 정상 방 입장 후 다른 탭으로 실제 전환하고 복귀하여 온라인·공부 상태가 갱신되는지, 긴 숨김 뒤 연결이 복구되는지 Network/WS와 함께 확인한다. 이번에는 수동 검증을 수행했다고 기록하지 않는다.
- 승인 후 위 두 코드 경로만 최소 수정하고 신규 브라우저 테스트 및 관련 29개를 재실행한다. 모든 잔여 항목 완료 후 최종 전체 회귀를 한 번 실행하기 전까지 프로젝트 전체 완료를 선언하지 않는다.
- 기존 backend 미커밋 6개, docs/audit 이력, 패치/미추적 파일을 삭제·덮어쓰지 않았다. commit/push/PR/merge/stash/reset/clean 없음. 다른 PARTIAL 항목은 진행하지 않았다.


## FV-06 — #5 승인된 캐시 격리·재시도 중복 방지 수정 및 검증 (2026-11-23 KST)

### 승인 범위 및 판정
- 사용자 '승인 허용할게'에 따라 FV-05의 두 운영 결함만 수정했다. #5 외 항목, REST/STOMP 계약, 인증 정책, 백엔드는 변경하지 않았다.
- **#5: FAIL → PASS (핵심 실패 조건 검증 범위).** 실제 React/Chrome에서 500/네트워크 복구, 401/403 구분, 404/501 방 격리, 반복 클릭 억제, 취소/지연 응답/재연결을 확인했다. 실제 OS background throttling과 최종 전체 회귀는 미검증 상태로 별도 유지한다.
- 최신 합계 **PASS 22 / PARTIAL 6 / FAIL 0**. 남은 PARTIAL #17/#19/#20/#21/#22/#23은 이번에 진행하지 않았다. 프로젝트 전체 검증 완료를 의미하지 않는다.

### 변경 파일과 동작
1. `frontend/src/services/roomCapabilities.ts`: 미지원 캐시 키를 roomId+기능으로 분리. 최대 150개 항목으로 제한하고 초과 시 가장 오래 추가된 항목 제거. 같은 방 404/501 반복 억제 및 401/403/500/네트워크 비캐시 정책 유지. 이미 취소된 신호는 캐시 조회 전 AbortError로 종료.
2. `frontend/src/components/RoomChat.tsx`: ref로 즉시 재시도 진입을 차단하고 pending 상태로 버튼 disabled/'확인 중…' 표시. 성공/실패의 finally에서 현재 요청만 상태를 해제한다. 취소된 이전 요청은 새 요청의 상태를 건드리지 않는다. 기존 방 변경/unmount AbortController/늦은 응답 차단을 유지한다.
3. `frontend/tests/roomCapabilities.test.mjs`: 기존 assertion 유지 + 방 간 404/501 격리, 캐시 상한/퇴출 후 재탐지, 취소된 캐시 조회 거부의 신규 3개.
4. `frontend/tests/roomCapabilities.browser.mjs`: 기존 10개 유지 + 재시도도 실패한 뒤 다음 사용자 재시도가 가능한지 1개 추가. 연속 클릭은 disabled 버튼의 활성화를 기다리는 Playwright locator.click 대신, 버튼을 scrollIntoView한 뒤 실제 mouse 좌표 클릭 5회로 검증한다. 기존 요청 상한 assertion은 유지하고 정확히 3건 및 disabled 표시 assertion을 추가했다.
5. 본 문서: 기존 FV 기록을 보존하고 이 절만 추가.

### 실행 결과
작업 디렉터리 저장소 루트, 실제 최종 서비스 테스트 명령:
```powershell
node --experimental-strip-types --test frontend/tests/roomCapabilities.test.mjs frontend/tests/studyRoomChat.test.mjs frontend/tests/studyRoomPresence.test.mjs frontend/tests/roomStudyStatus.test.mjs frontend/tests/studyRoomChatHistory.test.mjs
```
- **32/32 PASS**, fail/cancelled/skipped 0, 종료 코드 0, 1.589초. 이전 29개 + 신규 3개.
- 최초 실행은 31/32: 새 테스트의 정상 JSON Response에 Content-Type 헤더가 없어 apiFetch가 거부했다. fixture 헤더만 보완한 후 위 명령으로 통과. assertion/API 오류 정책은 유지했다.

브라우저 최종 명령(저장소 루트):
```powershell
$env:PLAYWRIGHT_MODULE='C:/Users/yong/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs'
node --test frontend/tests/roomCapabilities.browser.mjs
```
- **독립 시나리오 11/11 PASS**, 부모 테스트 포함 TAP **12/12 PASS**, fail/cancelled/skipped 0, 종료 코드 0, **31.215초**. Chrome 157.0.8103.80.
- 첫 수정 후 실행은 시나리오 10/11: 연속 클릭 fixture가 화면 밖 버튼 좌표를 눌러 재시도 요청 자체가 0건이었고 pending 버튼 탐색이 timeout됐다. 버튼을 실제 viewport로 스크롤하도록 보완한 후 최종 실행이 통과했다. 기존 assertion 삭제/완화 없음.
- 500 최초 탐지 GET 3건 → 사용자 재시도 1회로 탐지 3건 → UI/채팅 송수신 성공. 이후 socket 종료/재연결까지 optional GET 16건으로 FV-05의 정상 복구 근거 유지.
- 네트워크 실패 3건 → 사용자 재시도 1회 → 정상 snapshot 포함 GET 8건. 401/403 각각 오류 3건+재탐지/정상 snapshot 포함 총 11건, 정상 UI/연결 회복.
- 404/501은 같은 방 최초 3건 이후 추가 재탐지 GET 0건. 다른 방은 capability 3개 모두 true이며 최종 connected 확인에서 실제 참여자/공부 상태/채팅 기록 활성화. 진단의 다른 방 GET 수는 명시적 서비스 재탐지 3건도 포함하며 최종 실행 관측값은 각각 11건이다.
- **연속 5회 클릭 → 새 탐지 GET 정확히 3건**. pending 버튼 disabled 확인. 초기 오류 3건+재탐지 3건+정상 snapshot/sync 5건=총 11건. FV-05의 같은 시나리오 총 23건에서 감소했다.
- 재시도도 500으로 실패 → 버튼 재활성화 → 다시 200으로 재시도 → UI·채팅 송수신 성공. 전체 optional GET 14건.
- 방 변경/unmount 시 지연 응답 무시, AbortSignal 3건 유지. synthetic hidden/visible 이벤트에서는 hidden 추가 GET 0, visible 복귀 시 presence/study-status 2건. 영구 로딩이나 이전 방 데이터 적용은 해당 시나리오에서 관찰되지 않았다.

변경 운영 파일 2개에 한정한 lint(작업 디렉터리 frontend):
```powershell
node node_modules/eslint/bin/eslint.js src/components/RoomChat.tsx src/services/roomCapabilities.ts
```
- 최종 종료 코드 0. 전체 lint는 아니다.
- 중간 검사에서 effect 내부 동기 setCapPending(true)가 react-hooks/set-state-in-effect에 걸렸다. 초기 state와 사용자 클릭에서 이미 pending을 설정하므로 불필요한 effect 동기 갱신을 제거했다. 규칙 비활성화 없이 통과했으며 이후 최종 브라우저 11개도 통과했다.
- `git -c core.whitespace=cr-at-eol diff --check` 통과. 최종 RoomChat 줄바꿈을 원래 LF로 복원한 것은 실행 의미 변경이 아니며 불필요한 전체 파일 diff를 제거했다.

### 보존 및 남은 검증
- 기존 backend 미커밋 6개, 감사/패치/미추적 자료와 기존 assertion을 보존했다. commit/push/PR/merge 및 브랜치 변경 없음.
- 전체 Gradle/npm test/lint/production build 미실행. 남은 항목을 처리한 뒤 마지막에 한 번 실행한다. 기존 backend 706개 결과를 이번 변경의 전체 회귀 결과로 주장하지 않는다.
- 실제 운영 서버/브라우저 OAuth 인증 E2E, 실제 OS 탭 숨김·절전·throttling은 미검증이다. synthetic visibility 이벤트 검증으로 대체 완료했다고 표시하지 않는다.
- 이번 캐시는 방+기능 단위의 크기 제한 캐시다. TTL/서버 기능 배포 감지는 추가하지 않았으며, 같은 방의 404/501을 해당 페이지 수명 또는 캐시 퇴출 전까지 유지하는 기존 정책은 남는다.
- #5 관련 변경/검증 완료 후 종료하며 다른 항목을 자동으로 진행하지 않는다.


## FV-07 — #17 방 생성 화면 소속 조회 실패 후 복구 검증 (2026-11-24 KST)

### 기준 및 판정
- 현재 `main`, HEAD 및 로컬 `origin/main`: `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`. 이번 검증에서 fetch/원격 최신 상태 재조회는 하지 않았다.
- **#17: PARTIAL → PASS.** 실제 앱의 React Router root loader/revalidator, CreateRoomPage, RoomForm을 사용해 핵심 실패 조건 및 요청 경합을 검증했다. 운영 결함이 확인되지 않아 운영 코드는 수정하지 않았다.
- 최신 합계 **PASS 23 / PARTIAL 5 / FAIL 0**. 남은 PARTIAL은 #19/#20/#21/#22/#23이며 이번 작업에서는 진행하지 않았다. 최종 전체 회귀는 아직 실행하지 않았다.

### 현재 코드 및 테스트 범위
- `frontend/src/router/router.tsx`: 실제 createBrowserRouter의 root loader가 request.signal을 loadRootData에 전달하고 shouldRevalidate=true로 재조회한다.
- `frontend/src/services/myStudyRoom.ts`: 401은 anonymous/unauthorized, 다른 실패/잘못된 응답은 authenticated/unavailable. 유효한 양의 안전 정수 또는 명시적 null만 ready로 인정하며 abort는 상위로 전달한다.
- `frontend/src/pages/CreateRoomPage.tsx`: unavailable이면 오류+재조회 버튼, ready/null이면 폼, ready/id이면 기존 방 안내. loading 중 재조회 버튼/폼을 비활성화하고 create()도 revalidator.state로 차단한다.
- `frontend/src/components/RoomForm.tsx`: pending 시 fieldset disabled 및 submit handler 차단. 기존 assertion/코드는 변경하지 않았다.
- 신규 `frontend/tests/createRoomRecovery.browser.mjs`: #5의 설치된 Playwright/Chrome·Vite middleware 방식을 재사용하되, 별도 가짜 root loader가 아닌 실제 index.html → main.tsx → router.tsx → App/CreateRoomPage를 로드한다. 새 의존성/빌드 없이 loopback HTTP 서버에서 /api 응답만 제어한다. 브라우저 Chrome 157.0.8103.80 headless.

### 실제 실행 명령과 결과
기존 서비스 테스트, 작업 디렉터리 `frontend`:
```powershell
node --experimental-strip-types --test tests/myStudyRoom.test.mjs
```
- **6/6 PASS**, 실패/취소/건너뜀 0, 종료 코드 0, 0.727초.

신규 브라우저 테스트, 저장소 루트:
```powershell
$env:PLAYWRIGHT_MODULE='C:/Users/yong/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs'
node --test frontend/tests/createRoomRecovery.browser.mjs
```
- 최초 실행: 독립 시나리오 21/22 통과, 1개 실패(부모 포함 TAP 21 pass/2 fail), 종료 코드 1, 43.458초.
- 실패는 fieldset 컨테이너에 Playwright isDisabled()를 적용한 판정이었다. 렌더된 pending 버튼을 기다린 뒤 HTML fieldset.disabled 속성, 실제 입력·버튼의 inherited disabled 상태를 각각 확인하도록 테스트를 보강했다. 기존 운영 코드나 assertion 강도를 완화하지 않았다.
- 최종 실행: **독립 시나리오 22/22 PASS**, 부모 포함 TAP **23/23 PASS**, 실패/취소/건너뜀 0, 종료 코드 0, **60.732초**.
- 신규 브라우저 테스트는 `.browser.mjs`로 기본 npm test glob에 포함되지 않으므로 명시적으로 실행해야 한다.
- 전체 npm test/Gradle/lint/build 및 다른 항목 테스트 미실행. 서비스 테스트는 수정하지 않아 재실행하지 않았다.

### 시나리오별 실제 증거
아래 소속 GET은 `/api/study-rooms/members/me`, 인증 GET은 `/api/me`를 뜻한다. 모든 시나리오에서 생성 POST는 **0건**이며 browser pageerror도 0건이었다.

| 시나리오 | 판정 | 요청 수·UI·재시도 결과 |
|---|---|---|
| A: me 200 + 소속 500 → 200/null | PASS | 소속 GET 2건, 인증 GET 2건. authenticated 유지, 오류 안내와 '소속 방 다시 확인' 표시, 실패/보류 중 폼 0개. 클릭 1회로 root revalidation 후 정상 폼 활성. 보류 중 '확인 중…' 버튼 disabled. |
| B: 재조회가 roomId=3 | PASS | 소속/인증 GET 각 2건. 폼 0개, '현재 스터디룸으로 이동' 링크 href=/study-rooms/3. 추가 생성 요청 없음. |
| C: 소속 조회 401 | PASS | 인증/소속 GET 각 1건. root authStatus=anonymous, member=null, membership=unauthorized. 로그인 링크 표시, 폼 없음. |
| C: me 401 | PASS | 인증 GET 1건, 소속 GET 0건. anonymous/unchecked, 로그인 안내, 폼 없음. |
| C: 소속 403/404/500 각각 | PASS | 각 시나리오 소속/인증 GET 2건(최초 실패+사용자 재시도). 실패는 unavailable이며 roomId=null로 간주하지 않음. 200/null 복구 후 정상 폼. |
| C: 소속 네트워크 단절 | PASS | 서버에서 소켓을 닫는 fixture. 앱 fetch 호출은 2회(최초+사용자 재시도), 인증 GET 2건. 네트워크 실패 중 서버 도착 GET 7건+복구 1건=8건 관측. 전송 계층 재시도와 앱 재조회 횟수를 구분한다. 실패 UI/비생성 유지 후 복구. |
| C: 잘못된 JSON/roomId 8종 | PASS | 비JSON, 빈 객체, null body, 문자열 '3', 0, -1, 1.5, 안전 정수 초과를 각각 검사. 각 소속/인증 GET 2건. unavailable 유지, 폼 없음, 정상 응답으로 사용자 재시도 후 폼 활성. |
| C: 500이 반복됨 | PASS | 소속/인증 GET 각 3건. 500→다시 500→200/null; 재시도 버튼 재활성화 및 사용자 재시도 2회 성공. |
| D: 재시도 연속 클릭 | PASS | 실제 마우스 5회 클릭에 재조회 소속 GET 1건만 추가(최초 포함 2), 인증 GET 총 2건. 응답 보류 중 버튼 disabled/폼 없음, 해제 후 정상 폼. |
| D: 늦은 재조회 vs 최신 재조회 | PASS | 최초 500→보류된 200/null→더 최신 200/3, GET 각 3건. 이전 신호 abort 1회. 늦은 응답을 해제해도 최신 roomId=3과 기존 방 안내 유지, 폼 없음. 두 번째 revalidation은 실제 router.revalidate()로 제어. |
| D: 재조회 중 목록 페이지 이동 | PASS | GET 각 3건, abort 1회. 실제 목록 링크 클릭으로 CreateRoomPage unmount. 늦은 응답 해제 후 URL=/study-rooms, 최신 roomId=3 유지, 생성 폼 없음. |
| D: 기존 생성 폼 표시 중 재검증 | PASS | 최초 ready/null→보류된 roomId=3, GET 각 2건. 이름 입력 후 실제 root revalidation을 시작하면 fieldset.disabled=true, 이름 input/버튼 disabled. form submit 이벤트를 강제로 발생시켜도 POST 0건. 완료 후 폼 대신 기존 방 안내. |
| D: 최초 조회 자체가 늦음 | PASS | 초기 root 조회를 보류한 채 실제 router.navigate('/study-rooms') 실행. GET 각 2건, abort 1회. 초기 응답을 늦게 해제해도 최신 roomId=3/목록 화면 유지. |

### 변경, 보존, 검증 한계
- 변경 파일: 신규 `frontend/tests/createRoomRecovery.browser.mjs` 및 본 `AUDIT_FINDINGS.md`의 FV-07 누적 기록뿐이다.
- CreateRoomPage/myStudyRoom/RoomForm/root router 및 #5의 운영 코드 diff가 없음을 확인했다. 기존 backend 미커밋 6개, #5 변경이 포함된 현재 HEAD, 감사 문서와 패치/미추적 파일을 보존했다. commit/push/PR/merge/stash/reset/clean 없음.
- `git -c core.whitespace=cr-at-eol diff --check` 통과.
- PASS는 실제 브라우저의 UI·root loader·재검증 흐름에 대한 판정이다. HTTP 응답은 격리 fixture이며 실제 운영 OAuth/JSESSIONID/백엔드 DB·한 방 가입 제약의 서버측 E2E는 NOT VERIFIED다.
- 정상 상태에서 실제 서버에 방을 생성하는 POST 성공 경로는 이번 범위 밖이다. 이번 핵심은 소속 불명확/소속 존재/재조회 중 생성 차단과 조회 실패 후 UI 복구다.
- 전체 프론트/백엔드 회귀, 전체 lint, production build는 모든 잔여 항목 처리 후 마지막에 한 번 실행한다. 프로젝트 전체 완료로 보고하지 않는다.
- #17 검증 결과 보고 후 종료. 다른 감사 항목은 자동 진행하지 않는다.

## FV-08 — #19 멀티탭 공부 기록·통계 동기화 검증 (2026-11-24 KST)

### 판정과 기준선
- **#19: PARTIAL → FAIL.** 다른 탭의 정상 종료 후 기록·통계 동기화는 PASS다. 그러나 필수 B/C의 중복 알림·복귀 이벤트 요청 억제는 실제 Chrome에서 실패했다. 이 FAIL은 기록 유실이나 인증 결함 판정이 아니라, 확인된 중복 GET/취소·재요청 문제를 포함한 이번 요구사항 전체 판정이다.
- 최신 합계 **PASS 23 / PARTIAL 4 / FAIL 1**. PARTIAL #20/#21/#22/#23은 진행하지 않았다. 전체 회귀 완료가 아니다.
- 브랜치 main, HEAD `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`. 기존 미커밋 backend 6개, #17 브라우저 테스트, 감사 문서/패치/미추적 파일을 보존했다. 이번 원격 fetch/병합 여부 재검증은 하지 않았다.
- 이번 변경은 신규 `frontend/tests/studySessionSync.browser.mjs`와 본 FV-08 누적 기록뿐이다. 운영 코드, 기존 테스트/assertion, 설정 파일 변경 및 Git commit/push/PR/merge 없음.

### 환경과 증거 범위
- Chrome **157.0.8103.80**, 기존 bundled Playwright, Vite source middleware, 동일 BrowserContext의 실제 두 Page A/B 사용. 새 라이브러리 설치 없음.
- 실제 App/root loader, StudyPage, FocusTimerPanel, useStudySession, SessionHistory, StudyStatistics를 렌더링했다. 테스트 전용 Router 경로와 ThemeProvider를 사용하며 배포용 전체 router 그대로의 E2E는 아니다. mutation과 기록을 같은 hook에서 검사하는 D/F 시나리오는 테스트용 Combined 화면에 실제 hook/기록/통계 컴포넌트를 결합했다.
- 실제 native BroadcastChannel을 상속하는 계수 wrapper로 postMessage와 message 수신을 관측했다. onmessage 핸들러 직접 호출로 대체하지 않았다. 같은 context에 가상 JSESSIONID 쿠키를 공유했다.
- HTTP는 격리된 Node 서버 fixture다. A/B가 공유하는 세션 상태에서 POST와 active/history/statistics 응답을 생성한다. 일시정지 120초, 완료 240초는 결정적 fixture 값이다. **실제 Spring/DB/OAuth/공부 시간 정산은 연결·검증하지 않았다.** 실제 사용자 데이터 변경 없음.
- hidden/visible은 document.visibilityState를 테스트에서 제어했고 focus/pageshow/visibilitychange는 DOM 이벤트로 발생시켰다. OS의 실제 백그라운드 전환·throttling·BFCache 복원은 **NOT VERIFIED**다.

### 실행 명령과 결과
기존 관련 테스트, 작업 디렉터리 frontend:
```powershell
node --experimental-strip-types --test tests/studySessionSync.test.mjs tests/studySessions.test.mjs tests/studyStatistics.test.mjs
```
- **14/14 PASS**, 실패/취소/건너뜀 0, 종료 코드 0, **2.239초**. 단위 테스트 성공으로 실제 두 탭 검증을 대체하지 않았다.

신규 브라우저 테스트, 저장소 루트:
```powershell
$env:PLAYWRIGHT_MODULE='C:/Users/yong/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs'
$env:AUDIT19_CASE=''
node --test frontend/tests/studySessionSync.browser.mjs
```
- 첫 fixture 실행은 ThemeProvider 누락으로 렌더링 실패하여 중단했다. 제품 결함으로 집계하지 않았다. 테스트 entry에 실제 ThemeProvider를 추가했으며 운영 코드는 변경하지 않았다.
- 완주 실행: **독립 시나리오 10/11 PASS, 1/11 FAIL**, 부모 포함 TAP 10 pass / 2 fail, 종료 코드 1, **56.972초**. 실패는 중복 알림 요청 억제 assertion이다. 부모 실패를 별도 제품 결함으로 중복 집계하지 않는다.
- 이후 생성자 실패/초기부터 API 부재를 구별하도록 fixture 보강 후 E만 실행:
```powershell
$env:AUDIT19_CASE='E:'
node --test frontend/tests/studySessionSync.browser.mjs
```
  **2/2 시나리오 PASS**, 부모 포함 3/3, 종료 코드 0, **25.923초**. absent 시나리오는 React 렌더 전에 BroadcastChannel을 제거하고 typeof undefined를 확인했다.
- 중복 알림 테스트에 보류 응답 해제 후 상태·통계 로딩 종료 확인을 추가한 뒤 B/C만 실행:
```powershell
$env:AUDIT19_CASE='B/C:'
node --test frontend/tests/studySessionSync.browser.mjs
$env:AUDIT19_CASE=''
```
  **0/1 PASS, 1/1 FAIL**, 부모 포함 0 pass / 2 fail, 종료 코드 1, **12.671초**. 중복 GET 실패가 다시 재현되며 응답 해제 후 UI 복구는 성공했다. 실패 assertion은 완화하지 않았다.
- 마지막 테스트 파일 전체를 다시 완주했다고 주장하지 않는다. 변경된 E 및 B/C만 재검증했고 나머지 시나리오는 앞선 완주 결과를 재사용한다. `.browser.mjs`는 기본 npm test와 별도로 명시 실행해야 한다. 선택 실행 필터 AUDIT19_CASE를 비우면 전체 #19 시나리오가 실행된다.
- 전체 npm test/Gradle test/lint/build는 실행하지 않았다. Vite의 HydrateFallback 경고는 초기 loader 표시 안내이며 해당 테스트 실패 원인이 아니다.

### 시나리오별 판정과 요청·화면 근거
요청 수는 별도 표시가 없으면 수신 탭 A의 서버 도착 GET(active / history / statistics) 수다. 취소된 요청도 서버에 도착했다면 포함된다. 자동 mutation 재시도와 GET 재조회는 구분한다.

| 시나리오 | 판정 | 실제 결과 |
|---|---|---|
| A/B: 시작→일시정지→재개→종료 | PASS | 초기 포함 GET 각 5건. start/pause/finish 각각 각 API 1건 추가. B POST 4건·native 메시지 발신 4건, A 수신 4건. A 수동 새로고침 없이 STUDYING→PAUSED(120초)→STUDYING→활성 없음, 완료 기록 및 통계 모두 240초. |
| B: PAUSED에서 종료 | PASS | GET 각 4건, B POST 3건(start/pause/finish). PAUSED 표시 제거, 완료 기록·통계 240초. |
| B/C: native changed 5개 중복 수신 | FAIL | A 조회 응답을 보류하고 B에서 native postMessage 5회. 추가 GET **5 / 1 / 1**. 활성 조회 5개가 시작되어 이전 요청을 반복 취소한다. 단일 진행 중 조회로 합쳐지지 않음. |
| C: 위 알림과 focus/pageshow/visibilitychange 중복 | FAIL | 추가 GET 합계 **8 / 1 / 3~4**(완주 3, 재검증 4). 브라우저 abort 전송 타이밍에 따라 서버 도착 통계 수는 변하지만 활성 조회 8건은 두 번 모두 동일. 응답 해제 후 최신 STUDYING 및 통계 loading 종료를 확인. 영구 로딩·오래된 상태 적용은 이 재현에서는 관측되지 않음. |
| C: hidden 중 B 종료, visible 복귀 | PASS(모의 lifecycle) / 실제 OS NOT VERIFIED | hidden 중 A의 GET 추가 0, native 수신 보존. visible+복귀 이벤트 3종 후 GET 추가 **3 / 1 / 4**, 기록·통계 240초. 데이터 복구는 되지만 중복 요청 발생. |
| D: A pause mutation 응답 보류 중 B finish | PASS | A pending=true 동안 외부 알림으로 active 조회 추가 없음. 늦은 PAUSED 응답을 해제하면 보존된 알림 처리 후 최종 active 없음, 완료 기록·통계 240초. A pause POST 1건, B start/finish 각 1건. A 전체 GET **4 / 4 / 4**. |
| E: BC 생성자 예외 / 초기 API 부재 | PASS(모의 복귀 이벤트) | 각 A 수신 0, B start/finish POST 2건. 복귀 전 기록 없음, 복귀 후 완료 기록·통계 240초. A 전체 GET **2 / 2 / 5**. fallback 동작은 PASS이나 통계 중복 GET은 C와 같은 개선 대상. |
| F: 조회 401 | PASS | B 완료 후 조회를 401로 전환. 실제 auth-expired/root 재검증 후 비로그인 화면, 기록·통계 section 제거. A 전체 GET 각 4건. 실제 서버 세션 만료는 범위 밖. |
| F: 이전 사용자 지연 응답 | PASS | user-1의 history 등 GET 보류 후 user-2로 root 재검증. 빈 기록·통계로 전환. 이전 응답 해제 후에도 user-1 기록 재사용 없음. abort 신호 확인, A 전체 GET 각 5건. |
| F: unmount | PASS | A 조회 보류 중 실제 router로 /away 이동. 요청 abort, channel close 확인. 응답 해제 후 기록 컴포넌트 재출현 없음. A 전체 GET 각 2건. 브라우저 프로세스 강제 종료는 검사하지 않음. |
| F: 종료 연속 호출 + 서버 반영 후 500 | PASS(중복 POST 억제 범위) | 테스트 버튼 click 5회에 finish POST **1건**. 서버는 COMPLETED 저장 후 500 fixture 응답. active 재조회로 NONE 확인, POST 자동 재전송 0건. A 전체 GET **3 / 2 / 2**. 이 시나리오는 실패 응답 후 기록·통계의 최종 내용까지 검증한 것은 아님. |

- A의 abort 계수는 signal.abort 호출 관측이며 이미 완료된 요청에도 발생할 수 있다. 실제 전송 취소/서버 처리 취소 건수로 해석하지 않는다.
- D는 지연된 mutation 응답과 외부 최신 상태, F는 사용자 변경/언마운트에 따른 지연 GET 폐기를 확인한다. 모든 네트워크 순서 조합이나 장시간 연속 이벤트 부하가 검증된 것은 아니다.

### 발견된 문제와 승인 전 최소 수정 제안
**P2 — 서로 다른 브라우저 이벤트 task의 동기화 요청이 합쳐지지 않음.**
- `frontend/src/features/study/studySessionSync.ts:22` externalChanged 및 `:31` queueMicrotask: 같은 task 안의 직접 호출만 묶는다. native BroadcastChannel 메시지는 개별 task에서 처리되어 queued가 다음 메시지 전에 해제된다. 기존 단위 테스트 3개는 이 경계를 재현하지 않는다.
- `studySessionSync.ts:11` sync: 진행 중 refresh 상태를 추적하지 않고 매 호출 refresh 실행.
- `frontend/src/features/study/useStudySession.ts:71` resume 및 `:82` 이후 이벤트 등록: focus/pageshow/visibilitychange가 모두 sync를 즉시 실행한다. refresh는 이전 read를 abort하고 새 GET을 보낸다.
- `frontend/src/features/study/StudyStatistics.tsx:45` sync 및 `:47` 이후: 통계도 같은 복귀 이벤트를 독립 구독하므로 자체 GET과 revision 변경 재마운트 GET이 겹칠 수 있다.
- 영향: 중복 알림/복귀 이벤트가 짧은 시간에 겹치면 불필요한 GET·취소 및 loading 갱신이 늘어난다. 이번 실험은 유한 burst이며 무한 요청 폭증·DB 과부하·기록 유실이 발생했다고 주장하지 않는다.
- 최소 수정 방향(아직 미적용): 동기화 조회 중 추가 알림을 dirty/pending으로 보존하고 완료 후 필요한 최신 조회 1회로 합치는 방식, 근접 복귀 이벤트 통합, 통계 refresh의 중복 실행 억제를 검토한다. 단순히 알림을 무시하거나 abort를 제거하면 최신 상태 손실 위험이 있으므로 금지한다.
- 예상 영향 파일: studySessionSync.ts/useStudySession.ts, 필요 시 StudyStatistics.tsx 및 해당 테스트. REST/POST/인증/DB/STOMP 계약 변경은 필요 없다. mutation lock, sequence, unmount abort, hidden pending, 사용자 key 분리를 유지해야 한다.
- 사용자 승인 후에만 운영 코드 수정. 회귀 기준: 현재 실패 browser burst 테스트, 진행 중 조회 이후 실제 새로운 변경을 놓치지 않는 trailing 재조회 테스트, mutation/hidden 보존과 사용자 변경·unmount 테스트. 기존 assertion은 유지한다.

### 잔여 범위와 다음 작업
1. 운영 코드 수정 승인을 받은 뒤 중복 GET 억제 및 위 직접 관련 테스트 재검증. #19 PASS 전환은 그 이후 판단한다.
2. 실제 OS 탭 숨김·복귀/BFCache·절전 throttling, 실제 backend 세션/통계 정산 E2E는 별도 미검증으로 유지한다.
3. 모든 잔여 항목 처리 후 전체 backend/frontend 테스트, lint, production build를 마지막에 한 번 실행한다.
4. 이번 작업은 #19 결과 보고 후 종료한다. 다른 PARTIAL은 자동 진행하지 않는다.
## FV-09 — #19 중복 GET 수정 및 후속 조회 회귀 검증 (2026-11-24 KST)

### 판정 / 변경 범위
- 사용자 승인 범위인 FV-08 중복 GET만 수정했다. **#19 FAIL → PASS**, 최신 합계 **PASS 24 / PARTIAL 4 / FAIL 0**. 남은 #20/#21/#22/#23은 진행하지 않았다. 전체 프로젝트 회귀 완료 판정은 아니다.
- main / HEAD `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`에서 미커밋 변경으로 작업했다. 기존 backend 6개, #17 테스트, 감사/패치/미추적 파일을 보존했다. commit/push/PR/merge/reset/clean/stash 없음.
- 변경 파일 6개:
  1. frontend/src/features/study/studySessionSync.ts
  2. frontend/src/features/study/useStudySession.ts
  3. frontend/src/features/study/StudyStatistics.tsx
  4. frontend/tests/studySessionSync.test.mjs
  5. frontend/tests/studySessionSync.browser.mjs (FV-08 신규 미추적 파일에 보강)
  6. docs/audit/AUDIT_FINDINGS.md (본 FV-09 추가; FV-08 보존)

### 원인과 수정 흐름
- 기존 queueMicrotask는 같은 task의 호출만 합쳤다. 실제 native BroadcastChannel의 개별 message task 및 복귀 이벤트는 각각 새 GET을 만들었다.
- createStudySessionSync는 refresh의 Promise 완료까지 inFlight를 유지한다. 중간 알림은 pendingRefresh/pendingExternalChange로 보존하고 완료 후 1회 drain한다. 후속 조회 중 새 변경이 오면 다시 pending으로 보존하여 다음 조회에서 반영한다. 임의 debounce/타이머 지연은 추가하지 않았다.
- hidden/mutation 중 외부 변경은 보존한다. 일반 sync는 canSync=false일 때 기존처럼 실행하지 않아, mutation 자체의 일반 이벤트가 불필요한 조회를 예약하지 않도록 했다. dispose 후 완료된 Promise는 새 조회를 시작하지 않는다.
- useStudySession은 refresh Promise를 scheduler에 반환하며, 직접 refresh 호출도 유효한 진행 중 read Promise를 공유한다. AbortController가 이미 취소된 요청은 공유하지 않는다. sequence/mounted 검증, mutation 시작 및 unmount 취소, 사용자별 StudyRecords key는 유지했다.
- 통계는 revision 변경 때 재마운트하지 않고 같은 조회 scheduler에 알린다. focus/pageshow/visibilitychange, 60초 갱신, 수동 갱신도 동일 scheduler를 이용한다. range 변경의 key와 사용자 변경/unmount 취소는 유지한다. 조회 실패 처리 및 401 화면 정책을 삭제하지 않았다.
- 실패 assertion을 완화하지 않았다. 기존 burst assertion에 복귀 이벤트 동시 발생 시 각 진행 중 GET <=1 검증을 추가했다. 기존 단위 테스트 3개를 유지하고 추가 5개를 작성했다.

### 실행 명령과 결과
저장소 루트:
```powershell
node --experimental-strip-types --test frontend/tests/studySessionSync.test.mjs frontend/tests/studySessions.test.mjs frontend/tests/studyStatistics.test.mjs
$env:PLAYWRIGHT_MODULE='C:/Users/yong/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs'
$env:AUDIT19_CASE=''
node --test frontend/tests/studySessionSync.browser.mjs
```
- 최종 단위/서비스: **19/19 PASS**, 종료 코드 0, **1.681초**. 동기화 8개 + 세션 6개 + 통계 5개. 추가 테스트는 진행 중 중복 및 trailing 중 변경, hidden/locked 완료, dispose, rejected Promise 후 pending 보존, mutation 중 일반 sync 억제다.
- 최종 Chrome: **독립 시나리오 12/12 PASS**, 부모 포함 TAP **13/13 PASS**, 실패/취소/건너뜀 0, 종료 코드 0, **62.581초**. Chrome 157.0.8103.80, 동일 BrowserContext 실제 두 탭, native BroadcastChannel 사용.
- 중간 단계 기존 11개 브라우저 회귀 및 새 시나리오 포함 12개 회귀도 통과했다. 최종 수치는 마지막 코드 기준 실행만 사용한다. 전체 npm/Gradle/lint/build는 실행하지 않았다.

변경 운영 파일 lint (frontend 디렉터리):
```powershell
node node_modules/eslint/bin/eslint.js src/features/study/studySessionSync.ts src/features/study/useStudySession.ts src/features/study/StudyStatistics.tsx
```
- 프로젝트 ESLint 설정으로 **PASS**, 오류/경고 출력 없음.
- 기존 ESLint 설정은 ts/tsx만 대상으로 하므로 변경 mjs 2개는 별도 임시 인메모리 설정으로 js recommended + Node/Browser globals를 적용해 검사했다. 저장소 설정 파일을 변경하지 않았다. **PASS**. 정확한 명령:
```powershell
node --input-type=module -e 'import {ESLint} from "eslint"; import js from "@eslint/js"; import globals from "globals"; const e=new ESLint({overrideConfigFile:true,overrideConfig:[{files:["**/*.mjs"],rules:{...js.configs.recommended.rules,"no-unused-vars":["error",{args:"none",caughtErrors:"none"}]},languageOptions:{globals:{...globals.node,...globals.browser}}}]}); const r=await e.lintFiles(["tests/studySessionSync.test.mjs","tests/studySessionSync.browser.mjs"]); console.log((await e.loadFormatter("stylish")).format(r)); process.exitCode=r.some(x=>x.errorCount)?1:0;'
```
- `node --check`로 두 mjs 구문 검사도 통과. `git -c core.whitespace=cr-at-eol diff --check` 통과. 미추적 테스트는 실제 node 실행 및 별도 lint로 검증했다.

### 요청 수 비교 및 핵심 회귀
아래는 A 탭 서버 도착 GET(active / history / statistics)이며 초기 조회 제외, 명시한 관측 구간의 증가량이다. 후속 조회까지 모두 1건이라는 뜻은 아니다.

| 조건 | FV-08 | FV-09 | 판정 |
|---|---|---|---|
| GET 응답 보류 중 native changed 5회 | 5 / 1 / 1 | **1 / 1 / 1** | PASS: 진행 중 요청 공유 |
| 위 상태에서 focus/pageshow/visibilitychange 추가 | 8 / 1 / 3~4 | **1 / 1 / 1** | PASS: 동일 보류 구간 중복 억제 |
| hidden 알림 후 visible+복귀 이벤트 | 3 / 1 / 4 | **2 / 1 / 2** | PASS: 필요한 trailing 포함, 기록/통계 240초 |
| 정상 start/pause/finish 각 변경 | 각 1 / 1 / 1 | 각 **1 / 1 / 1** | PASS: 자동 UI 갱신 유지 |
| 최초 조회 및 trailing 도중 각각 실제 상태 변경 | 미검증 | **3 / 3 / 3** | PASS: 최초+후속+추가 변경 반영 조회 |

- 새 C 시나리오: A의 STUDYING 응답을 서버에서 캡처·보류 → B pause(120초), A 추가 active GET 없음 → 첫 응답 해제, PAUSED 응답의 후속 조회를 다시 보류 → B finish(240초), 다시 중복 GET 없음 → 두 번째 응답 해제 → 세 번째 조회로 active 없음 및 완료 기록/통계 240초. 실제 native 메시지와 공유 서버 상태를 사용하므로 알림을 버리고 요청 수만 맞춘 검증이 아니다.
- 기존 burst 테스트는 응답 해제 후 UI와 통계 loading 종료도 확인한다. 후속 조회가 추가되므로 전체 요청 수는 보류 구간 수치보다 크다.
- A/B 정상 시작·일시정지·재개·종료, PAUSED에서 종료, mutation 중 알림 보존, hidden pending, BC 생성자 실패/API 부재 fallback 모두 PASS.
- F의 조회 401, 이전 사용자 지연 응답 차단, unmount abort/channel close, 종료 연속 호출 시 POST 1건 및 실패 후 POST 자동 재전송 없음 모두 PASS. 기존 sequence/취소 안전장치를 제거하지 않았다.

### 검증 한계 / 다음 작업
- FV-08과 동일하게 실제 React 컴포넌트와 테스트 전용 Router/공유 HTTP fixture를 사용했다. 실제 Spring/DB/OAuth/JSESSIONID 검증 및 실제 정산 시간 정확도 검증은 아니다.
- hidden/visible 및 복귀 이벤트는 제어된 DOM lifecycle이다. OS 탭 숨김/throttling/절전/BFCache는 NOT VERIFIED 유지. 장시간 부하와 모든 네트워크 순서 조합을 검증한 것은 아니다.
- 조회 중 새 알림이 계속 발생하면 최신 반영을 위해 후속 조회도 계속될 수 있다. 보장 범위는 동시 동일 목적 GET 억제 및 각 진행 중 구간의 알림 병합이지, 새 변경을 무시하는 고정 총 요청 수 제한이 아니다.
- 전체 frontend/backend 회귀, 전체 lint, production build는 남은 감사 항목 완료 후 마지막에 한 번 실행한다. 이번에는 #19만 PASS로 전환하고 종료한다.
## FV-10 — #21 실제 Redis 기반 메타데이터 시도 제한 검증 (2026-11-24 KST)

### 체크포인트 A — 실제 앱 경유 신규 검증 완료, 관련 회귀 진행 중
- 기준 main / HEAD `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`. FV-09 및 기존 backend 6개/#17/#19 변경과 감사 패치를 보존했다. 운영 코드 변경 없음.
- 신규 `backend/src/test/java/com/notgae/backend/studyroom/controller/VideoMetadataRedisIntegrationTest.java` 추가. Redis 7.4-alpine 실제 실행 버전 **7.4.12**, PostgreSQL 16-alpine Testcontainers, Spring RANDOM_PORT 실제 HTTP, 실제 CSRF cookie/header, 실제 서비스/제한기/Lua, 로컬 HTTP 메타데이터 서버와 실제 YoutubeVideoMetadataClient 사용. Google API에는 요청하지 않는다.
- 로그인은 기존 테스트 전용 세션 controller, 방 상세 cache는 기존 HTTP 테스트의 ConcurrentMapCacheManager fixture를 재사용한다. RedisConfig의 운영 cache 전체 동작 검증은 아니다. 시도 제한 Redis는 실제 Redis이며 spy의 원래 동작을 사용한다. null 결과 시나리오만 반환값을 주입한 뒤 복원한다.
- 첫 실행 `./gradlew.bat test --tests '*VideoMetadataRedisIntegrationTest' --console=plain` (실제 호출은 저장소 루트에서 `./backend/gradlew.bat -p backend ...`). **9/9 PASS**, 실패/오류/건너뜀 0, BUILD SUCCESSFUL 3m48s. 이후 연결 거부 복구 1개를 추가했으므로 이 결과를 최종 파일의 전체 10개 통과로 표시하지 않는다.
- 자연 TTL: 최초 **59,632ms**, 후속 요청 후 **57,890ms**. 1~10회 외부 호출/422, 11회 429, 외부 호출 10회, 시도 key 값 11. TTL 변경/단축 없이 실제 자연 만료 후 key 제거 확인, 다음 요청 허용(메타데이터 fixture 422), 새 key 값 1, 외부 누적 11회.
- 병렬 실제 HTTP **24건 → 외부 호출 10건 / 422 10건 / 429 14건**, Redis count 24. 영상/cooldown 0행.
- 회원 독립 제한 및 동일 회원의 방 이동 후 공유 제한, 잘못된 URL/비가입 요청 외부 호출 전 거부, 외부 500의 앱 503 및 미저장, Redis pause timeout 503/복구, null 결과 503/복구, 메타데이터 조회 중 탈퇴 후 최종 403, 실제 성공 등록 201 및 성공 cooldown 후 다음 영상 429 모두 PASS.
- 추가한 컨테이너 stop/start 연결 거부·재접속 1개와 기존 직접 관련 회귀는 실행 중이다. 완료 전 최종 판정은 보류한다. #23 maxmemory/noeviction/OOM 검증은 하지 않는다.
### 체크포인트 B — 기존 관련 회귀 완료 / 재시작 fixture 보정
- 관련 실행: 52개 중 **기존 회귀 51/51 PASS**, 추가 연결 거부·재접속 테스트 1개 FAIL. BUILD FAILED 2m50s. 기존 회귀는 limiter 2, PlaylistService 19, AddTxService 20, 실제 Playlist HTTP 7, 최종 잠금/동시성/rollback 선택 3개다.
- 실패는 Redis 중지 시 503·외부 우회 없음 이후, start 후 Redis ready 확인이었다. 별도 격리 Redis의 Docker 동적 포트 변경을 직접 재현했다: stop/start 전 127.0.0.1:11472 → 후 127.0.0.1:11474. Spring은 이전 주소를 사용하므로 새 서버에 연결할 수 없었다. 이 직접 Docker 검사는 원인 분리용이며 앱 통합 PASS를 대신하지 않는다.
- 테스트 컨테이너에 빈 호스트 포트를 명시적으로 고정하여 같은 endpoint의 장애/복구를 검증하도록 보정했다. 운영 Redis 설정/클라이언트는 변경하지 않았다. 기존 assertion을 약화하지 않았다.
- 보정된 신규 통합 테스트 전체 10개를 실행 중이다. 기존 51개는 수정하지 않았으므로 불필요한 재실행 없이 성공 결과를 재사용한다.
### 체크포인트 C — 최종 완료 판정
- **#21 PARTIAL → PASS. 최신 합계 PASS 25 / PARTIAL 3 / FAIL 0.** 잔여 #20/#22/#23은 미진행. 운영 코드 결함은 발견하지 않았고 운영 수정은 필요하지 않다.
- 최종 신규 통합 **10/10 PASS**, failures/errors/skipped 모두 0. BUILD SUCCESSFUL **3m7s**, XML suite time 154.271초. 기존 관련 회귀 **51/51 PASS** 재사용. 합계 고유 관련 검증 **61개 통과**이며 하나의 실행에서 61개를 실행한 것은 아니다.
- 최종 실측 Redis **7.4.12**, TTL 최초 **59,480ms → 57,525ms**, 자연 만료 후 재허용. 테스트가 EXPIRE를 단축하거나 키를 삭제해 만료를 대체하지 않았다.

| 필수 조건 | 최종 판정 | 실제 근거 |
|---|---|---|
| 최초 키/TTL, 1~10 허용, 11 차단 | PASS | HTTP 요청을 통해 실제 Lua 실행. 최초 키 없음→약 60초 TTL; 첫 10건은 로컬 메타데이터 검증까지 도달(422), 11번째 HTTP 429. 외부 호출 정확히 10회, 영상/cooldown 0행. |
| 원자적 병렬 상한 | PASS | 실제 HTTP 24개를 latch로 동시에 시작. 외부 HTTP 10건 / 앱 422 10건 / 429 14건. Redis count=24; 외부 호출이 상한을 넘지 않음. |
| TTL 비연장/자연 만료 | PASS | 59,480→57,525ms. 후속 호출이 첫 요청의 만료 시각을 연장하지 않음. 실제 자연 만료 후 key 없음 확인, 다음 요청이 외부 검증 도달, 새 count=1. |
| 회원 독립/방 간 공유 | PASS | guest의 10회 소비 후 다른 owner는 허용. guest가 실제 leave/join으로 다른 방에 이동해도 다음 요청은 429, 외부 호출 증가 없음. |
| Redis timeout | PASS | 격리 Redis pause 중 앱 503, 외부 호출 증가 없음, DB 0행. unpause 후 다시 외부 검증 도달. |
| 실제 연결 실패와 복구 | PASS | 고정 endpoint의 Redis 컨테이너 stop 중 앱 503·외부 우회 없음. start 후 실제 연결 확인 및 앱 요청 422/외부 호출 재개. |
| Redis null 결과 | PASS(주입) | 실제 앱의 StringRedisTemplate spy 반환만 null로 주입. HTTP 503·외부 호출 0·DB 0행. spy 복원 후 실제 Redis 경유 재허용. 실제 Redis가 null을 자연 반환했다고 주장하지 않음. |
| 비가입/잘못된 URL | PASS | HTTP 403/400, 외부 호출 0, 시도 key도 생성되지 않음. |
| 외부 API 실패와 저장 분리 | PASS | 로컬 upstream 500→앱 503, Redis attempt=1 소비, 영상/cooldown 0행. 실패 반복/제한 차단에도 성공 cooldown 미생성. |
| 최종 잠금/가입 재검증 | PASS | 메타데이터 응답을 latch로 보류한 사이 실제 탈퇴→응답 해제 후 HTTP 403, 영상/cooldown 0행. addValidated의 방 PESSIMISTIC_WRITE 후 자격·중복·정책 재검사 코드 유지. 기존 동일 영상 경합/같이보기 비활성화 경합 2개도 PASS. |
| 성공 cooldown/rollback | PASS | 성공 HTTP 201 후 영상/cooldown 각 1행, 다른 영상 재신청은 429이며 외부 호출 추가 없음. 기존 실제 PostgreSQL rollback 테스트에서 영상/cooldown 및 AFTER_COMMIT 방송 미발생 확인. |

### 재실행 명령
backend 디렉터리, JDK21 및 Docker가 준비된 PowerShell에서 실행했다. 프로세스 환경만 지정했으며 시스템 환경/저장소 설정은 변경하지 않았다.
```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-21'
$env:PATH=($env:PATH -split ';' | ForEach-Object { $_.Trim('"') }) -join ';'
# 최종 신규 10개 (마지막 실행)
./gradlew.bat test --tests '*VideoMetadataRedisIntegrationTest' --console=plain
# 기존 관련 51개 + 연결 복구 테스트 1개 (체크포인트 B 당시 실행)
./gradlew.bat test --tests '*VideoMetadataRedisIntegrationTest.stoppedRedisConnectionFailsClosedAndReconnects' --tests '*StudyRoomVideoMetadataAttemptLimiterTest' --tests '*StudyRoomPlaylistServiceTest' --tests '*StudyRoomPlaylistAddTxServiceTest' --tests '*StudyRoomPlaylistHttpIntegrationTest' --tests '*StudyRoomPlaylistConcurrencyIntegrationTest.rollback_doesNotPersistOrBroadcast' --tests '*StudyRoomPlaylistConcurrencyIntegrationTest.concurrentSameVideo_onlyOneSucceeds' --tests '*StudyRoomPlaylistConcurrencyIntegrationTest.concurrentDisableAndAdd_respectsFinalPolicy' --console=plain
```
- 두 번째 명령 당시 fixture 재접속 실패 1개는 체크포인트 B에 보존했다. 보정 후 첫 번째 명령으로 최종 10개 전체가 성공했다. 기존 assertion 삭제/완화 없음.
- 신규 테스트의 Mockito RedisScript matcher에는 unchecked 컴파일 경고가 있다. Windows Netty TCP_KEEPIDLE/TCP_KEEPINTERVAL 경고 및 정상 shutdown 로그와 실제 테스트 실패는 구분한다. 최종 XML의 실패/오류는 0이다.

### 변경 및 검증 한계
- 이번 변경은 신규 `VideoMetadataRedisIntegrationTest.java`와 본 `AUDIT_FINDINGS.md`의 FV-10 누적 기록 **2개**다. 기존 운영 코드·설정·테스트와 #17/#19 작업은 보존했다. diff check 통과. commit/push/PR/merge 없음.
- 앱 경유 검증과 Redis 직접 검사는 구분한다: 요청 제한/상태 코드/외부 호출량/DB 결과는 실제 앱 HTTP 경로로 검증했다. TTL/key/version 조회 및 Docker 포트 재현은 관측·fixture 원인 분석용이다.
- YouTube 응답은 로컬 HTTP 서버이며 실제 YoutubeVideoMetadataClient의 응답 파싱/검증을 거친다. 실제 Google/Naver OAuth 로그인 및 Google YouTube 서비스 가용성/쿼터는 미검증이다. 테스트 로그인은 기존 테스트용 세션 생성 경로다.
- Redis timeout/connect-timeout은 테스트에서 700ms로 제한했다. 운영 timeout 튜닝/고가용성/failover/장시간 부하 검증은 아니다. timeout 명령이 서버에서 나중에 처리될 수 있으므로 오류 발생 시 attempt가 반드시 미소비된다고 주장하지 않는다; 외부 API 우회 금지가 검증 대상이다.
- 성공 cooldown은 DB 정책(공개 방 30초/비공개 10초)으로 시도 제한과 별개다. 이번 신규 성공 테스트는 공개 방의 즉시 재신청 거부를 확인했으며 해당 정책 값을 변경하지 않았다.
- 정상 용량 Redis만 사용했다. 운영 Compose의 redis:7.4-alpine, maxmemory 256mb/noeviction은 코드상 확인했지만 **메모리 고갈·키 보존·OOM 영향은 #23 NOT VERIFIED**로 남긴다. RedisConfig의 실제 운영 cache 전체 동작도 이번 테스트 범위 밖이다.
- 전체 Gradle/npm 회귀·전체 lint/build는 실행하지 않았다. 잔여 항목 완료 후 일괄 실행해야 하며 프로젝트 전체 검증 완료로 보고하지 않는다. #21 결과 보고 후 종료한다.
## FV-11 — #23 Redis 메모리 고갈 및 가입 시도 키 보존 검증 (2026-11-24 KST)

### 체크포인트 A — 격리 검증 시작
- 기준 main / HEAD `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`, FV-10까지 보존. 기존 backend 6개/#17/#19/#21 테스트와 감사/패치 파일에 변경하지 않았다. 운영 코드 수정 없음.
- 신규 `backend/src/test/java/com/notgae/backend/studyroom/controller/JoinLimiterRedisMemoryIntegrationTest.java`만 추가했다. 별도 Testcontainers Redis 2개(allkeys-lru / noeviction)와 PostgreSQL을 사용한다. 테스트는 기존 Redis/볼륨을 사용하거나 변경하지 않는다.
- docker compose config의 Redis 이미지/command만 조회해 redis:7.4-alpine, redis-server --maxmemory 256mb --maxmemory-policy noeviction임을 확인했다. 운영 중인 Redis에 CONFIG/부하/삭제 명령을 실행하지 않는다. 실제 정책은 새 테스트 컨테이너에서 CONFIG GET으로 검증한다.
- allkeys-lru 비교는 실제 RoomJoinAttemptLimiter+별도 Redis 구성요소 경유이며 HTTP가 아니다. noeviction은 실제 HTTP/Spring Security/RoomJoinAttemptLimiter/Redis 및 PostgreSQL 가입 상태를 검증한다. 테스트 전용 세션 발급만 재사용하며 RedisConfig/RedisCacheManager는 실제 운영 Bean을 사용한다.
- 최초 실행은 Docker 엔진 중지로 Testcontainers initializationError였다. 통합 1 failure, 기존 RoomJoinAttemptLimiterTest 3/3 PASS, BUILD FAILED 1m5s. 제품 결함이나 통합 통과로 간주하지 않는다. Docker Desktop을 시작해 정상 엔진 28.3.0을 확인 후 재실행했다.
- 현재 관련 가입 회귀 및 신규 600초 자연 만료까지 실행 중이다. 초기 상태 PASS 25 / PARTIAL 3 / FAIL 0은 최종 결과 전까지 유지한다.
### 체크포인트 B — 자연 TTL 대기 중, 캐시 응답 assertion 조사 예정
- Docker 기동 후 통합 실행에서 OOM 시험은 가입 제한 키 count=5 유지, 기존/신규 회원의 올바른 비밀번호 요청 HTTP 500 및 DB 미가입까지 통과했다. 이후 warm/cold 캐시 상세 응답 assertion(신규 테스트 129행)이 실패했다. 캐시 가용성 결과와 제한 우회는 분리하여 판단하며 최종 실패 메시지 확인 전 원인을 단정하지 않는다.
- 테스트 전용 noeviction Redis의 TTL을 읽은 중간 관측에서 남은 값 약 465~477초, 정책 noeviction을 확인했다. 자연 만료 검증을 중단하거나 EXPIRE로 단축하지 않았다. 완료 후 실패 시나리오만 필요한 fixture 보강/재검증을 진행한다.
### 체크포인트 C — 600초 자연 만료 및 관련 회귀 완료 / OOM fixture 보강
- 전체 관련 선택 실행 **23개 중 22 PASS / 1 FAIL**, BUILD FAILED 11m8s. 신규 통합 6개 중 5 PASS, 기존 가입 service 11 + controller 3 + limiter 3 = **17/17 PASS**.
- CONFIG 실측 noeviction / maxmemory 268435456(256MiB), Redis **7.4.12**. 첫 제한 TTL 598,324ms. **600초 실제 자연 만료 후 새 시도 HTTP 403(비밀번호 검사까지 도달), count=1**. TTL 변경/단축/해당 키 삭제 없음.
- 과거 allkeys-lru: TTL 599,984ms인 제한 키(기존 count=6)가 32KiB 캐시형 값 256개 추가 중 실제 퇴거. evicted_keys=236, 해당 키 없음 확인 후 실제 제한기 재호출이 허용되고 count=1로 초기화. 구성요소+실제 Redis 경유이며 HTTP 검증은 아니다. 목표 키를 직접 삭제해 위험을 조작하지 않았다.
- 병렬 HTTP 12건: 403 5건 / 429 7건, count=12, 가입 0행. 이후 올바른 비밀번호도 429. 회원/방별 새 키는 각각 count=1로 독립적이고 후속 요청이 TTL을 늘리지 않음.
- Redis pause 장애: 가입 HTTP 500, warm cache 상세 조회 500, 캐시 미사용 목록 조회 200. 복구 후 가입은 기존 제한에 따라 429, 상세 조회 200, TTL 유지. 해당 시나리오 PASS.
- 유일한 실패는 OOM 이후 cold cache 상세 조회가 **예상 500 대신 실제 200**인 assertion이었다. 앞선 OOM 및 가입 거부·미가입·key count=5 보존 assertion은 통과했다. 큰 SET 실패가 이후 작은 캐시 쓰기도 계속 실패한다는 뜻은 아니며, 당시 상세 GET 직전 메모리 초과 상태까지 측정하지 않아 원인을 확정하지 않는다.
- 기존 실패 assertion은 유지하고, test-only 상한을 baseline/2로 낮춘 지속적인 over-limit 조건과 각 상세 조회 직전 used_memory>maxmemory를 추가 검증하도록 fixture를 보강했다. 초기 캐시 부하의 실제 OOM 재현도 유지한다. 운영 설정은 변경하지 않았다.
- 실패한 OOM 메서드 하나만 재실행 중이다. 완료된 600초 자연 만료/다른 22개는 다시 실행하지 않는다.
### 체크포인트 D — 중단 복구 및 비동기 캐시 원인 확인 (2026-11-25 KST)
- Git 상태와 마지막 XML을 다시 확인했다. 기존 기록의 진행 중 표시는 당시 상태이며, 중단 전 단일 OOM 재검증은 1m1s/51s 실행에서도 cold 상세 HTTP 200 때문에 실패한 상태였다. 두 실행을 통과로 간주하지 않는다.
- 마지막 진단에서 RedisCacheManager 실제 Bean, cold key 없음, used_memory 1,799,944 > maxmemory 647,452를 확인해도 HTTP 200 / keyAfter=false였다. 따라서 앞서 검토한 작은 여유 공간 가설로 설명할 수 없다.
- 설치된 spring-data-redis 4.1.1 JAR의 실제 bytecode를 javap로 확인했다. DefaultRedisCacheWriterConfigurer 기본 immediateWrites=false, DefaultRedisCacheWriter.put은 지원되는 비동기 writer.store의 future를 기다리지 않는 경로를 사용한다. 따라서 DB 조회 응답 200과 캐시 쓰기 OOM 실패가 공존할 수 있다. 운영 RedisConfig를 변경하지 않는다.
- 이번에 새로 작성한 테스트의 부정확한 가정(cold cache 쓰기 실패가 반드시 HTTP 500)을 HTTP 200 + errorstat_OOM 증가 + cold key 미생성 검증으로 교정한다. 기존 저장소 테스트/assertion 및 가입 500·미가입·카운트 보존 assertion은 변경하지 않았다. 캐시 실패를 무시해 통과시키는 것이 아니라 실제 비동기 실패를 관측하도록 보강한다.
- 복구 후 캐시 key가 실제로 생성되는지도 bounded wait로 추가 검증한다. 완료된 600초 자연 만료/기존 22개 결과를 재사용하고 OOM 메서드 하나만 재실행한다.
### 체크포인트 E — OOM 재검증 통과 / 복구 TTL 관측 보강 (2026-11-25 KST)
- 중단 후 재검증한 단일 OOM 시나리오 **1/1 PASS**, XML failures/errors/skipped=0, BUILD SUCCESSFUL 3m6s, suite time 103.739초. 완료된 다른 22개는 재실행하지 않았다.
- 실제 cold 상세 HTTP **200**, keyAfter=false, Redis errorstat_OOM **3→4**. used_memory 1,799,976 > forced maxmemory 647,468로 메모리 초과 상태에서도 HTTP 200과 비동기 저장 실패가 공존함을 확인했다. 캐시 미스 500 가정은 잘못된 신규 테스트 기대값이었으며 운영 코드 결함을 수정해 숨긴 것이 아니다.
- 초기 baseline=1,294,936 bytes, 캐시 부하 상한=1,819,224 bytes에서 실제 SET OOM을 먼저 유도한 뒤, 지속 초과 상태를 보장하기 위해 test-only 상한을 baseline/2로 낮췄다. 운영 Compose 값은 변경하지 않았다.
- 가입 HTTP 500, warm 상세 200, cold 상세 200(저장 실패), 목록 200. TTL 594,887→593,317ms, 제한 count=5 보존, 캐시 쓰기 실패 후에도 초기화 없음. 복구 후 기존 가입 제한 429 및 캐시 재생성 확인. YouTube metadata limiter 구성요소 호출은 503(HTTP/외부 호출량 검증은 아님).
- #23 라벨의 생성된 Redis 컨테이너가 종료 후 docker ps -a에 남지 않음을 확인했다. 기존 컨테이너/볼륨에 삭제 명령을 실행하지 않았다.
- 복구 직후 TTL도 양수이며 압박 중 TTL보다 커지지 않고 count=6임을 직접 기록하는 assertion을 추가해 같은 메서드만 최종 재실행한다. 600초 만료 검증은 반복하지 않는다.
### 체크포인트 F — #23 최종 완료 (2026-11-25 KST)
- **#23 PARTIAL → PASS. 최신 합계 PASS 26 / PARTIAL 2 / FAIL 0.** 남은 #20/#22는 진행하지 않았다. 이번 판정은 제한 키 보존·시도 상한·OOM/장애 시 요청 거부에 대한 것이며 프로젝트 전체 회귀 완료가 아니다.
- 복구 TTL까지 보강한 단일 테스트 **1/1 PASS**, failures/errors/skipped=0, BUILD SUCCESSFUL **2m53s**, XML suite time 118.938초. 기존에 통과한 22개(나머지 통합 5 + 관련 회귀 17)를 재사용하여 고유 관련 검증 **23개 모두 PASS**. 마지막 실행에서 23개를 한꺼번에 돌렸다고 주장하지 않는다.

| 검증 항목 | 판정 및 실제 근거 |
|---|---|
| Redis 버전/정책 | Redis 7.4.12. Compose 해석 결과와 동일한 noeviction/256MiB로 새 컨테이너 시작 후 CONFIG GET 확인. 운영/개발 기존 Redis의 실제 런타임 설정은 조회하지 않았으므로 별도 미검증. |
| 과거 allkeys-lru 위험 | PASS(위험 재현). 별도 2MiB Redis, samples=10에서 실제 제한기로 count=6/429, TTL 599,984ms 확인. 32KiB 캐시형 값 256개 쓰기 후 evicted_keys=236 및 해당 제한 key 없음 확인. 다시 acquire 허용/count=1. 구성요소+실제 Redis 검증이며 HTTP는 아니다. 접근 패턴에 따른 모든 환경에서의 확정 퇴거를 의미하지 않는다. |
| noeviction 메모리 압박 | PASS. baseline 1,294,904 bytes, 캐시 부하 cap 1,819,192 bytes에서 실제 SET OOM 관측. 지속 over-limit 검사를 위해 test-only cap 647,452 bytes로 낮춤; used_memory 1,799,944 bytes 확인. 실제 캐시 쓰기 실패 및 명시적 메모리 초과를 구분한다. |
| 제한 키 보존/우회 방지 | PASS. 압박 중 count=5, TTL 양수 유지, evicted_keys 증가 없음. 기존 및 신규 회원이 올바른 비밀번호를 제출해도 HTTP 500, DB 가입 0행. 캐시 쓰기 실패 이후에도 제한 카운트 초기화 없음. |
| 5회/6회 계약 | PASS. 1~5번째 틀린 비밀번호는 검증까지 도달해 403, 6번째는 올바른 비밀번호라도 429. 5회 가입 성공이 아니라 비밀번호 검증 시도 5회 허용이다. |
| 병렬 상한/키 독립 | PASS. 실제 HTTP 12건에서 403 5건 / 429 7건, count=12, 가입 0행. 다른 회원·다른 방의 키는 각각 count=1로 독립. 후속 요청으로 TTL 연장되지 않음. |
| OOM 이후 복구 | PASS. 상한 복원/시험용 부하 key 제거 뒤 기존 count=5 유지; 다음 요청은 429/count=6. TTL **596,235 → 594,493 → 복구 후 593,668ms**로 증가하지 않음. 실제 상세 캐시 쓰기도 다시 성공해 key 생성 확인. |
| 실제 자연 만료 | PASS. 600초 동안 key TTL을 변경하거나 삭제하지 않고 자연 만료를 기다림. 만료 후 새 요청은 비밀번호 검사 단계의 403, count=1. 기존 성공 결과를 재사용하여 장시간 테스트를 불필요하게 반복하지 않음. |
| Redis 장애 | PASS. pause에 의한 timeout 동안 가입 500·캐시 읽기 500, DB 목록 조회 200. unpause 후 기존 제한에 따라 429, TTL 유지, 상세 조회 200. 이번 #23의 장애 시험은 timeout이며 별도 네트워크 분할/재시작 영속성 시험은 아니다. |
| 캐시 가용성 | PASS(관측). 지속 OOM에서 warm 상세 200, cold 상세 200, 목록 200. cold key는 생성되지 않고 Redis errorstat_OOM **3→4** 증가: 비동기 저장 실패가 HTTP 500으로 전파된다고 단정할 수 없다. Redis 자체 연결이 응답하지 않을 때 캐시 읽기는 500이다. |
| #21 연계 | 실제 동일 Redis OOM에서 metadataAttemptLimiter.acquire 구성요소 호출은 ResponseStatusException 503. 이번에 playlist HTTP→YouTube 외부 호출 횟수까지 검증한 것은 아니며 FV-10을 불필요하게 수정/재실행하지 않음. |

### 실제 실행 명령 / 증거
저장소 루트, 프로세스 한정 JDK21/PATH 정리:
```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-21'
$env:PATH=($env:PATH -split ';' | ForEach-Object { $_.Trim('"') }) -join ';'
# 자연 600초 TTL과 기존 가입 회귀를 포함한 최초 선택 실행: 22 PASS / 1 신규 기대값 오류
./backend/gradlew.bat -p backend test --tests '*JoinLimiterRedisMemoryIntegrationTest' --tests '*RoomJoinAttemptLimiterTest' --tests '*StudyRoomServiceTest.join_*' --tests '*StudyRoomControllerTest.join_*' --console=plain
# 중단 복구 후 변경된 단일 시나리오 최종 실행: 1/1 PASS
./backend/gradlew.bat -p backend test --tests '*JoinLimiterRedisMemoryIntegrationTest.noevictionOomPreservesAttemptsAndFailsClosedWhileCacheMissFails' --console=plain
```
- 마지막 XML: `backend/build/test-results/test/TEST-com.notgae.backend.studyroom.controller.JoinLimiterRedisMemoryIntegrationTest.xml`. 최신 선택 실행은 해당 테스트 1개 결과이며 이전 600초/기존 22개의 성공 근거는 위 체크포인트 C에 보존했다.
- 중간 Docker 초기화 실패, cache miss 500 가정 실패, fixture 메모리 초과 보강 및 비동기 writer 확인 이력은 A~E에 그대로 남겼다. 새 테스트의 부정확한 HTTP 가정을 교정하면서 OOM 카운터/캐시 부재/복구 TTL 검증을 추가했다. 기존 저장소 테스트나 보안 assertion을 삭제/완화하지 않았다.
- `git -c core.whitespace=cr-at-eol diff --check` 통과. 최종 noeviction/LRU 테스트 라벨로 docker ps -a 조회 결과 잔존 Redis 컨테이너 없음. Testcontainers가 테스트 자원을 정리했으며 기존 컨테이너/볼륨 삭제, FLUSHALL 및 운영 CONFIG SET은 수행하지 않았다.

### 운영상 관찰 및 변경 제한
- #23 보안 결함의 추가 운영 코드 수정은 필요하지 않다. noeviction은 제한 키의 강제 퇴거를 막지만 Redis 가용성 자체를 보장하지 않는다. 메모리 고갈/장애 시 가입은 현재 HTTP **500**이며, 이를 503으로 바꾸려면 별도 오류 계약 검토/승인이 필요하다.
- 비동기 캐시 쓰기 실패는 HTTP 200 뒤에 발생할 수 있어 HTTP 성공률만으로 캐시 건강 상태를 판단할 수 없다. Redis 메모리/OOM 지표와 캐시 적중률 관측은 운영 후속 사항이다. 이번에 모니터링/예외 정책/캐시 전략을 변경하지 않았다.
- 기존 member→room DB 잠금, 가입 트랜잭션/rollback, 인증·CSRF·비밀번호 검증, 600초/5회 Lua 정책, #21 성공 cooldown 및 시도 제한 정책 유지.
- 변경 파일은 신규 `backend/src/test/java/com/notgae/backend/studyroom/controller/JoinLimiterRedisMemoryIntegrationTest.java`와 `docs/audit/AUDIT_FINDINGS.md`의 FV-11 기록 **2개**다. 기존 backend 6개, #17/#19/#21 작업, 감사/패치 파일 보존. 기준 HEAD는 계속 `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`.
- 미검증: 실제 배포 Redis 런타임 설정, 운영 부하/메모리 크기, 네트워크 분할/재시작 시 영속성, 다른 모든 캐시 사용처의 영향. 테스트 전용 세션 발급을 사용하므로 실제 OAuth 로그인 E2E는 범위 밖이다.
- 전체 Gradle/npm/lint/build 및 다른 감사 항목은 실행하지 않았다. commit/push/PR/merge 없음. 잔여 감사 후 최종 전체 회귀를 실행해야 한다. #23 결과 보고 후 종료한다.

## FV-12 — #22 방장 오프라인 복구 작업 유실 재현 및 수정 설계 (2026-11-25 KST)

### 체크포인트 A — 결함 재현 완료 / 운영 코드 수정 전 승인 대기
- 기준 main / HEAD `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`, FV-11까지 보존. 기존 미커밋 변경(#17, #19, #21, #23, backend 6개 파일, 패치/감사 파일) 보존. 운영 코드 수정 없음.
- `application.yml`의 `notgae.playlist.owner-offline.enabled` 기본값은 `false`임을 확인했다(실제 배포 활성화 여부는 추측하지 않음). 테스트에서는 명시적으로 `true`로 활성화했다.
- **#22 PARTIAL → FAIL. 최신 합계 PASS 26 / PARTIAL 1 / FAIL 1** (#20 미진행).

### 경로별 재현 결과
| 검증 경로 | 판정 | 실제 관측 근거 |
|---|---|---|
| 경로 A — 최초 DB 조회 실패 후 정상 스케줄러 복구 | PASS | 마지막 탭 종료 시 `StudyRoomOwnerLookupFailedEvent` 발행, 원래 `disconnectedAt + 30s` 예약, DB 재실패 시 2초 재시도, 중복 DISCONNECT 무시, `StudyRoomOwnerOfflineGraceCoordinator`와 중복 실행 없음, DB 복구 후 `pauseForOwnerOffline` 1회 실행, 재접속/방 폐쇄/독립 방장 정책 모두 정상. |
| 경로 B1 — `StudyRoomOwnerLookupRetryCoordinator` 최초/재시도 예약 실패 (예외 / `null`) | **FAIL (결함 재현)** | `StudyRoomOwnerLookupRetryCoordinator.java:119-140`에서 `TaskScheduler.schedule()` 예외 또는 `null` 반환 시 `pending.remove(ownerId, generation)`으로 항목을 삭제하고 `log.error`만 남김. 이후 스케줄러가 복구되어도 재실행/재발견 경로가 없고, `registry.disconnected()`가 이미 세션을 제거했으므로 중복 DISCONNECT를 보내도 무시되어 영구 미복구. |
| 경로 B2 — `StudyRoomOwnerOfflineGraceCoordinator` 최초/pause 재시도 예약 실패 (예외 / `null`) | **FAIL (결함 재현)** | `StudyRoomOwnerOfflineGraceCoordinator.java:155-195`에서 `TaskScheduler.schedule()` 예외 또는 `null` 반환 시 `pending.put(...)`을 건너뛰고 `log.error`만 남김. 최초 유예 예약 및 `pauseForOwnerOffline` 실패 후 2초 재시도 예약 모두 동일하게 `hasPending(roomId) == false`가 되며 영구 미복구. |
| 실제 PostgreSQL + WebSocket 네트워크 통합 (정상 스케줄러 경로) | PASS | `StudyRoomOwnerOfflineNetworkIntegrationTest` 4/4 PASS (69.877s): 유예 내 복귀 취소, 유예 만료 후 `PAUSED` + `OWNER_OFFLINE` + revision/대기열 보존 + 재접속 시 자동재생 미재개, 다중 탭 1개 종료 유지, 이미 `PAUSED` 상태에서 playback revision 보존. |

### 실제 실행 명령 / 증거
```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-21'
$env:PATH=($env:PATH -split ';' | ForEach-Object { $_.Trim('"') }) -join ';'
# 기존 #22 단위 테스트 5개 클래스: 40/40 PASS (BUILD SUCCESSFUL 23s)
./backend/gradlew.bat -p backend test --tests '*StudyRoomOwnerStompConnectionListenerTest' --tests '*StudyRoomOwnerLookupRetryCoordinatorTest' --tests '*StudyRoomOwnerOfflineGraceCoordinatorTest' --tests '*StudyRoomOwnerConnectionRegistryTest' --tests '*StudyRoomOwnerOfflineTxServiceTest' --console=plain
# 신규 재현 단위 테스트 + 실제 PostgreSQL/WebSocket 통합 테스트: 16 tests, 8 PASS / 8 FAIL (BUILD FAILED 1m 34s)
./backend/gradlew.bat -p backend test --tests '*StudyRoomOwnerOfflineRecoveryFailureTest' --tests '*StudyRoomOwnerOfflineNetworkIntegrationTest' --continue --console=plain
```
- 단위 테스트 증거(`StudyRoomOwnerOfflineRecoveryFailureTest`): 12 tests — **4 PASS (경로 A) / 8 FAIL (경로 B1 4건 + 경로 B2 4건)**, time 1.983s.
- 실제 네트워크 통합 테스트 증거(`StudyRoomOwnerOfflineNetworkIntegrationTest`): 4 tests — **4/4 PASS**, time 69.877s (Docker Engine 28.3.0, Testcontainers `postgres:16-alpine`).
- 이번 단계 변경 파일(2개):
  1. 신규 `backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineRecoveryFailureTest.java`
  2. `docs/audit/AUDIT_FINDINGS.md` (FV-12 체크포인트 A 추가)
- 운영 코드 수정은 사용자 승인 전까지 보류한다. 전체 Gradle/프론트엔드 테스트·빌드 및 Git commit/push/PR/merge 없음. #20 미진행.

### 체크포인트 B — 승인 후 최소 수정 및 #22 최종 완료 (2026-11-25 KST)
- **#22 FAIL → PASS. 최신 합계 PASS 27 / PARTIAL 1 / FAIL 0** (잔여 PARTIAL: `#20` 1건, 미진행). 전체 프로젝트 회귀 완료 판정이 아니다.
- 사용자 승인(후보 C)에 따라 최소 범위의 운영 코드 3개와 단위 회귀 테스트 1개를 반영했다:
  1. `backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerLookupRetryCoordinator.java`: `Pending(event, executeAt, future)` 구조로 전환. `TaskScheduler.schedule()` 예외/`null` 반환 시 종료 중이 아니면 `future=null`(미예약 상태)로 보존하고, `StudyRoomOwnerConnectionChangedEvent(online=true)` 수신 시 즉시 취소·제거, `reconcileUnscheduled()`로 `future==null` 항목만 1회 재예약 및 stale 정리, `@PreDestroy shutdown()`으로 종료 중 재보관 차단.
  2. `backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java`: 동일하게 `Pending(event, executeAt, future)` 미예약 보존, `reconcileUnscheduled()`, `@PreDestroy shutdown()` 적용. 기존 30초 유예 / 2초 재시도, generation 비교, 회원별 registry 잠금, DB 트랜잭션 경계 유지.
  3. `backend/src/main/java/com/notgae/backend/config/StudyRoomOwnerOfflineSchedulingConfig.java`: `notgae.playlist.owner-offline.enabled=true` 조건에서 `ownerOfflineGraceTaskScheduler`와 독립된 단일 daemon `ownerOfflineReconcileRunner`가 `retry-seconds` 고정 지연으로 두 Coordinator의 `reconcileUnscheduled()`를 실행하고 컨텍스트 종료 시 `shutdownNow()`로 정리.
  4. `backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineRecoveryFailureTest.java`: 기존 12개 시나리오 assertion 보존 + 경로 B 8건 모두 `reconcileUnscheduled()` 후 실제 `pauseForOwnerOffline` 1회 실행 및 중복 예약 방지 검증 추가 + 미예약 중 재접속 취소, 연속 스케줄러 거부 후 복구, 종료 중 재보관 차단 3건 추가(총 15건).

### 최종 실행 명령 / 증거
```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-21'
$env:PATH=($env:PATH -split ';' | ForEach-Object { $_.Trim('"') }) -join ';'
./backend/gradlew.bat -p backend test --tests '*StudyRoomOwnerStompConnectionListenerTest' --tests '*StudyRoomOwnerLookupRetryCoordinatorTest' --tests '*StudyRoomOwnerOfflineGraceCoordinatorTest' --tests '*StudyRoomOwnerConnectionRegistryTest' --tests '*StudyRoomOwnerOfflineTxServiceTest' --tests '*StudyRoomOwnerOfflineRecoveryFailureTest' --tests '*StudyRoomOwnerOfflineNetworkIntegrationTest' --console=plain
```
- **59/59 PASS** (failures=0, errors=0, skipped=0, BUILD SUCCESSFUL 3m 46s):
  - 단위 테스트 6개 클래스 **55/55 PASS**: `StudyRoomOwnerStompConnectionListenerTest` (7), `StudyRoomOwnerConnectionRegistryTest` (13), `StudyRoomOwnerLookupRetryCoordinatorTest` (5), `StudyRoomOwnerOfflineGraceCoordinatorTest` (8), `StudyRoomOwnerOfflineTxServiceTest` (7), `StudyRoomOwnerOfflineRecoveryFailureTest` (15).
  - 실제 PostgreSQL 16 + WebSocket 네트워크 통합 테스트 **4/4 PASS**: `StudyRoomOwnerOfflineNetworkIntegrationTest` (160.851s, 신규 `ownerOfflineReconcileRunner` Bean 로드 및 graceful shutdown 포함).
- #22 이번 작업 총 변경 파일(5개): 위 운영 코드 3개 + 신규 단위 테스트 1개 + `docs/audit/AUDIT_FINDINGS.md`. 기존 #17/#19/#21/#23 변경, backend 기존 미커밋 6개, 패치/감사 파일 보존. `git diff --check` 통과, commit/push/PR/merge 없음.
- 미검증: `notgae.playlist.owner-offline.enabled` 실제 배포 활성화 여부, 프로세스 재시작 시 영속 복구(`PLAYLIST_STARTUP_RECOVERY_ENABLED` 영역), 전체 Gradle/프론트엔드 회귀 및 전체 빌드(잔여 #20 완료 후 일괄 실행).

## FV-13 — #20 공부 상태 이벤트 발행 순서 역전 및 REST 스냅샷 경합 재현 (2026-11-25 KST)

### 체크포인트 A — 실제 PostgreSQL/STOMP 및 클라이언트 결함 재현 완료 / 수정 승인 대기
- 기준 main / HEAD `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`, FV-12까지 보존. 기존 #17/#19/#21/#22/#23 미커밋 변경 및 패치/감사 파일 보존. 운영 코드 수정 없음.
- `WebSocketConfig.java:50`의 `registry.setPreservePublishOrder(true)`는 이미 적용되어 있으며, 이는 같은 세션으로 `convertAndSend`가 호출된 순서만 보존할 뿐 서로 다른 트랜잭션의 DB 커밋 순서를 보장하지 못함을 확인했다.
- **#20 PARTIAL → FAIL. 최신 합계 PASS 27 / PARTIAL 0 / FAIL 1.**

### 경로별 재현 결과
| 검증 경로 | 증거 수준 | 판정 | 실제 관측 근거 |
|---|---|---|---|
| A. AFTER_COMMIT 발행 순서 역전 (`STUDYING → PAUSED → STUDYING`) | 실제 PostgreSQL 16 + Spring WebSocket/STOMP 2개 구독자 | **결함 재현 (서버 역전 증명)** | `StudyRoomStudyStatusOrderingIntegrationTest`에서 Tx A(`PAUSED`) 커밋 후 `AFTER_COMMIT` 콜백을 latch로 지연시키고 Tx B(`STUDYING`)를 커밋·발행한 결과, DB 커밋 순서는 `PAUSED → STUDYING`(최종 DB/REST `STUDYING`)이나 실제 STOMP 발행 및 두 구독자 수신 순서는 `STUDYING → PAUSED`로 역전됨. |
| C. 세션 종료 후 새 세션 (`finish → start`) | 실제 PostgreSQL 16 + Spring WebSocket/STOMP | **결함 재현 (서버 역전 증명)** | Tx A(`finish` → `IDLE`) 지연 후 Tx B(`start` → 새 `sessionId`, `STUDYING`)가 먼저 발행되어 클라이언트는 `[STUDYING(newId), IDLE(null)]` 순으로 수신. DB 및 REST 스냅샷은 `STUDYING(newId)`. |
| 권한 회수 후 REST 스냅샷 차단 | 실제 PostgreSQL 16 + HTTP | PASS | `moderationService.kick` 후 `GET /api/study-rooms/{roomId}/study-status`가 HTTP `403`을 반환해 권한 회수 후 재조회 차단 확인. |
| B/C. 클라이언트 역순 이벤트·REST 스냅샷 경합 | Node 단위 테스트 (`createRoomStudyStatus`) | **FAIL (4건 결함 재현)** | `frontend/src/services/roomStudyStatus.ts`가 (1) 최신 `STUDYING` 스냅샷 이후 늦은 `PAUSED` 이벤트에 덮어쓰임, (2) 역순 `[STUDYING, PAUSED]` 수신 시 `PAUSED` 고착, (3) GET 진행 중 버퍼링된 구형 `PAUSED`가 더 최신 `STUDYING` 스냅샷 위에 재적용(`roomStudyStatus.ts:98`), (4) 새 세션 `sessionId=42`가 이전 세션의 늦은 `IDLE`/`PAUSED`에 덮어쓰임. |

### 실제 실행 명령 / 증거
```powershell
# 1) 프론트엔드 #20 테스트: 14 tests — 10 PASS / 4 FAIL (roomStudyStatus.test.mjs 8/8 PASS, roomStudyStatusOrdering.test.mjs 2 PASS / 4 FAIL)
cd frontend; node --experimental-strip-types --test tests/roomStudyStatus.test.mjs tests/roomStudyStatusOrdering.test.mjs

# 2) 백엔드 기존 #20 관련 테스트 + 신규 PostgreSQL/STOMP 통합 테스트
$env:JAVA_HOME='C:/Program Files/Java/jdk-21'
$env:PATH=($env:PATH -split ';' | ForEach-Object { $_.Trim('"') }) -join ';'
./backend/gradlew.bat -p backend test --tests '*RoomStudyStatusQueryServiceTest' --tests '*StudyRoomStudyStatusOrderingIntegrationTest' --tests '*StudyRoomStompNetworkIntegrationTest.studyStatus_*' --console=plain
# (구독 준비용 __ready__ 프로브 필터 보정 후 StudyRoomStudyStatusOrderingIntegrationTest 단독 재실행: 3/3 PASS, 146.334s)
./backend/gradlew.bat -p backend test --tests '*StudyRoomStudyStatusOrderingIntegrationTest' --console=plain
```
- 백엔드 실행 요약: `RoomStudyStatusQueryServiceTest` **2/2 PASS** (2.518s), `StudyRoomStompNetworkIntegrationTest.studyStatus_*` **4/4 PASS** (302.817s), `StudyRoomStudyStatusOrderingIntegrationTest` **3/3 PASS** (146.334s).
- 프론트엔드 실행 요약: `roomStudyStatus.test.mjs` **8/8 PASS**, `roomStudyStatusOrdering.test.mjs` **2 PASS / 4 FAIL** (총 14 tests, 10 PASS / 4 FAIL, 2.63s).
- 이번 단계 변경 파일(3개, 운영 코드 변경 없음):
  1. 신규 `backend/src/test/java/com/notgae/backend/realtime/studystatus/StudyRoomStudyStatusOrderingIntegrationTest.java`
  2. 신규 `frontend/tests/roomStudyStatusOrdering.test.mjs`
  3. `docs/audit/AUDIT_FINDINGS.md` (FV-13 체크포인트 A 추가)
- 운영 코드 수정은 사용자 승인 전까지 보류한다. 전체 Gradle/npm/lint/build 및 Git commit/push/PR/merge 없음.

### 체크포인트 B — 후보 B 적용 및 #20 최종 완료 (2026-11-25 KST)
- **#20 FAIL → PASS. 최신 합계 PASS 28 / PARTIAL 0 / FAIL 0** (모든 28건 Ponytail Audit 항목 완료; 전체 회귀 테스트 및 전체 빌드는 별도 일괄 실행 대상).
- 사용자 승인(후보 B)에 따라 REST/STOMP 계약 및 백엔드 운영 코드를 변경하지 않고 프론트엔드 1개 운영 파일만 최소 수정했다:
  1. `frontend/src/services/roomStudyStatus.ts`: `createRoomStudyStatus`에서 STOMP `receive(body)`가 방 격리·스키마 유효성(`parseStudyEvent`)만 검증한 뒤 STOMP payload를 `state.members`에 직접 덮어쓰거나 `buffered`로 스냅샷 위에 재적용하지 않고, **single-flight + trailing refresh + 동일 틱 microtask 병합**으로 최신 REST 스냅샷에 수렴하도록 변경. GET 일시 오류 시 무한 재시도를 막기 위해 `refreshQueued`를 비우고, 이후 새 STOMP 이벤트나 수동/재연결 `refresh`로 즉시 복구. 기존 subscribe-before-GET, `AbortController`, `401/403` 중단·초기화, `dispose()`, `displayedStudySeconds`/`timedStudySeconds`, `studyRoomChat.ts` 연동 모두 유지.
  2. `frontend/tests/roomStudyStatus.test.mjs`: 구 직접 덮어쓰기 전제를 후보 B 계약(알림→단일 스냅샷 수렴) 검증으로 갱신(기존 8개 유지).
  3. `frontend/tests/roomStudyStatusOrdering.test.mjs`: 기존 6개 시나리오(4개 FAIL이던 핵심 결함 포함) + GET 실패 후 새 이벤트 복구 시나리오 1건 추가(총 7건).

### 최종 실행 명령 / 증거
```powershell
cd frontend; node --experimental-strip-types --test tests/roomStudyStatus.test.mjs tests/roomStudyStatusOrdering.test.mjs tests/roomBans.test.mjs tests/roomRealtimeModeration.test.mjs
```
- 프론트엔드 관련 테스트 **23/23 PASS** (failures=0, skipped=0, 1.752s):
  - `roomStudyStatus.test.mjs`: 8/8 PASS
  - `roomStudyStatusOrdering.test.mjs`: 7/7 PASS (기존 4건 FAIL 전부 PASS 전환)
  - `roomBans.test.mjs`: 7/7 PASS
  - `roomRealtimeModeration.test.mjs`: 1/1 PASS
- 백엔드 관련 테스트(운영 코드 변경 없음, 체크포인트 A 결과 재사용): `RoomStudyStatusQueryServiceTest` 2/2 PASS + `StudyRoomStompNetworkIntegrationTest.studyStatus_*` 4/4 PASS + `StudyRoomStudyStatusOrderingIntegrationTest` 3/3 PASS = **9/9 PASS**.
- #20 이번 작업 총 변경 파일(5개):
  1. `frontend/src/services/roomStudyStatus.ts`
  2. `frontend/tests/roomStudyStatus.test.mjs`
  3. 신규 `frontend/tests/roomStudyStatusOrdering.test.mjs`
  4. 신규 `backend/src/test/java/com/notgae/backend/realtime/studystatus/StudyRoomStudyStatusOrderingIntegrationTest.java`
  5. `docs/audit/AUDIT_FINDINGS.md`
- 기존 #17/#19/#21/#22/#23 미커밋 변경 및 패치/감사 파일 모두 보존. `git diff --check` 통과, commit/push/PR/merge 없음.
- 잔여 미검증 범위: 전체 백엔드 Gradle 테스트, 전체 프론트엔드 `npm test`, lint 및 프로덕션 빌드 일괄 회귀, 실제 브라우저 React 다중 탭/재연결 E2E.

## FV-14 — Ponytail Audit 28개 완료 후 최종 전체 회귀 테스트 및 빌드 검증 (2026-11-26 KST)

### 최종 판정: **최종 전체 회귀 통과** (Ponytail 최종 합계 **PASS 28 / PARTIAL 0 / FAIL 0**)
- 기준 브랜치 `main`, HEAD `7ce040bb0a30a3a88c389bb7c908ce17e619aa88`, FV-13까지 보존. 운영 코드 및 테스트 코드 수정 없음(본 FV-14 기록 추가만 수행). commit/push/PR/merge/reset/clean/stash 없음.
- 실행 환경: Windows, Java `21.0.1` LTS, Node `v22.17.0`, npm `11.7.0`, Docker Engine `28.3.0`, Chrome `158.0.8127.37` (기존 설치 Playwright), Vite `v8.2.6`.

| 검증 구분 | 전체 수 | PASS | FAIL | SKIPPED |
|---|---:|---:|---:|---:|
| 백엔드 전체 Gradle 테스트 (`--rerun-tasks`, 88 XML suites) | 744 | 744 | 0 | 0 |
| 프론트엔드 전체 Node 테스트 (`npm test`) | 197 | 197 | 0 | 0 |
| 브라우저 테스트 (Chrome `158.0.8127.37`, 독립 시나리오 / TAP 총계) | 45 (TAP 48) | 45 (TAP 48) | 0 | 0 |
| ESLint (`npm run lint`) | 1 (exit 0) | 1 | 0 | 0 |
| TypeScript 및 Vite build (`npm run build`) | 1 (exit 0) | 1 | 0 | 0 |

### 핵심 Ponytail 신규/연관 백엔드 스위트 실측 포함 확인 (XML 기준)
- `#20`: `StudyRoomStudyStatusOrderingIntegrationTest` — **3/3 PASS** (35.634s)
- `#21`: `VideoMetadataRedisIntegrationTest` — **10/10 PASS** (113.281s)
- `#22`: `StudyRoomOwnerOfflineRecoveryFailureTest` — **15/15 PASS** (4.743s), `StudyRoomOwnerOfflineNetworkIntegrationTest` — **4/4 PASS** (24.79s)
- `#23`: `JoinLimiterRedisMemoryIntegrationTest` — **6/6 PASS** (631.525s, 실제 600초 자연 TTL 만료 포함)
- `#7`: `OAuthMemberConcurrencyIntegrationTest` — **20/20 PASS** (76.301s)
- `StudyRoomStompNetworkIntegrationTest` — **27/27 PASS** (49.187s)

### 브라우저 테스트 상세 (`PLAYWRIGHT_MODULE` 명시 실행)
- `roomCapabilities.browser.mjs` (#5 + #20 `roomStudyStatus.ts` 실제 `RoomChat`/STOMP 재연결): 독립 **11/11 PASS** (TAP 12/12)
- `createRoomRecovery.browser.mjs` (#17): 독립 **22/22 PASS** (TAP 23/23)
- `studySessionSync.browser.mjs` (#19): 독립 **12/12 PASS** (TAP 13/13)

### 실제 실행 명령
```powershell
# 1) 백엔드 전체 회귀 (--rerun-tasks, BUILD SUCCESSFUL in 46m 37s)
$env:JAVA_HOME='C:/Program Files/Java/jdk-21'
$env:PATH=($env:PATH -split ';' | ForEach-Object { $_.Trim('"') }) -join ';'
./backend/gradlew.bat -p backend test --rerun-tasks --console=plain

# 2) 프론트엔드 전체 테스트, 린트, 프로덕션 빌드 (exit 0)
cd frontend; npm test; npm run lint; npm run build

# 3) 브라우저 테스트 3종 (exit 0)
$env:PLAYWRIGHT_MODULE='C:/Users/yong/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs'
$env:AUDIT19_CASE=''
node --test frontend/tests/roomCapabilities.browser.mjs
node --test frontend/tests/createRoomRecovery.browser.mjs
node --test frontend/tests/studySessionSync.browser.mjs
```

### 영향 분석 및 잔여 운영 미검증 범위
- 신규 백엔드/프론트엔드 테스트 전부가 전체 회귀에 포함·통과되었고, DI 충돌·테스트 간 Redis/PostgreSQL 오염·#19/#20 동기화 충돌·계약 변경·운영 경로 테스트 코드 유출 없음. `git -c core.whitespace=cr-at-eol diff --check` 통과.
- 미검증(운영 환경 범위): 실제 Google/Naver 외부 OAuth 브라우저 E2E, 실제 OS 백그라운드 탭 throttling, 배포 서버의 실제 Redis/쿠키/nginx/프록시 런타임 설정 및 `notgae.playlist.owner-offline.enabled` 배포 활성화 여부, 별도 STOMP `CONNECT` CSRF 정책 검토.
- Commit/PR 진행 가능 여부: **가능** (단, 현재 워킹 트리에 추적 변경 15개 + 신규 테스트/문서 + 기존 `*.patch`/`audit-fix-preview.json` 미추적 파일이 혼재되어 있으므로, 커밋 전 `*.patch` 등 임시 리뷰 산출물 제외 및 주제별 커밋 분리 후 진행 권장).
