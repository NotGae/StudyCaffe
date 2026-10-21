# StudyCaffe 프론트 UI/UX 리뉴얼 인수인계

기준: `NOTGAE_Frontend_UIUX_Master_Plan_2026-10-20.md`. 기존 REST, OAuth 세션 쿠키, STOMP 경로를 유지했다. 신규 의존성 및 백엔드 코드 변경은 없다.

## 구현

- 공통 셸: Calm Focus 색상 토큰, 라이트/다크, 데스크톱 사이드바, 모바일 내비게이션, 명확한 키보드 포커스와 최소 터치 크기.
- 홈과 `/study-rooms` 목록 분리. 목록의 이름 검색·참여 가능·내 방 필터는 현재 페이지에만 적용한다고 명시했다. 실제 가입 인원과 정원을 사용한다.
- `/study-rooms/:roomId`에서 멤버 공간, 내 타이머, 채팅을 함께 사용한다. 모바일에서는 타이머 버튼을 하단에 고정했다. 채팅을 접어도 연결은 유지한다.
- `/study?roomId=...`는 해당 방으로, `/study`는 `/my-study`로 이동한다. 기록 화면에서는 타이머를 중복 제공하지 않는다.
- 서버 응답을 기준으로 공부 시작·일시정지·재개·종료. 화면 이동이나 소켓 단절로 세션을 종료하지 않는다. 탭 간 변경 알림과 재연결 때 상태 재조회.
- 종료·탈퇴·폐쇄는 native dialog 사용. 처리 중 중복 실행 방지, 오류 시 확인창 보존, Esc 취소 및 원래 포커스 복원.
- 방마다 하나의 STOMP 연결 사용. 비정상 close에 2/4/8초 제한 재접속, 매번 소속 재확인. 권한 오류 자동 재시도 없음.
- 선택 API는 GET 응답을 검증한 후 연결한다. 404/501은 새로고침까지 가용성 캐시에 저장하여 반복 요청하지 않는다. 기본 타이머와 실시간 채팅은 유지한다.
- 채팅 Enter 전송, Shift+Enter 줄바꿈, IME 조합 중 전송 차단, 서버 echo 확인, 메시지 ID 중복 제거, 새 메시지 안내, 이전 기록 스크롤 위치 유지. 시간은 KST.
- 운영 코드에 Mock 인증/데이터를 추가하지 않았다. 모의 서버는 `tests/room-policy-preview.mjs`에서만 실행한다.

## 주요 파일

신규:

- `src/components/SidebarNav.tsx`: 데스크톱/모바일 탐색.
- `src/components/ConfirmDialog.tsx`: 확인창 접근성과 대기 상태.
- `src/components/RoomWorldViewport.tsx`: 실제 온라인 회원 및 공부 상태 표현. 향후 2D 공간 확장 지점.
- `src/features/study/FocusTimerPanel.tsx`: 방 안의 서버 기반 공부 제어.
- `src/pages/RoomListPage.tsx`: 목록/검색/필터/페이지네이션.
- `src/services/roomCapabilities.ts`: 선택 API 사전 확인.
- `tests/roomCapabilities.test.mjs`: 선택 API 오류 분리와 누적 시간 표시 검증.

주요 수정:

- `App.tsx`, `index.css`, `App.css`, `SiteHeader.tsx`: 디자인 시스템과 셸. 재검증 중에도 Outlet을 유지해 타이머·소켓의 불필요한 해제를 방지.
- `HomePage.tsx`, `RoomPage.tsx`, `StudyPage.tsx`, `router/router.tsx`: 통합 사용자 흐름.
- `RoomChat.tsx`, `RoomPresence.tsx`, `studyRoomChat.ts`: 실시간 기능과 멤버 공간.
- `useStudySession.ts`, `studySessions.ts`: 상태 동기화와 시간 표시.
- `roomActions.ts`: 새 라우트에 맞는 오류 안내.
- `CreateRoomPage.tsx`, `RoomError.tsx`: 목록 경로 수정.
- 테스트 fixture와 시간대 기대값 갱신.

## 검증 결과

- TypeScript 및 Vite 프로덕션 빌드 성공.
- ESLint 성공.
- 전체 테스트: `node --experimental-strip-types --test --test-concurrency=1 tests/*.test.mjs` — 62/62 통과.
- 병렬 테스트 최초 실행에서 기존 네트워크 테스트의 1초 연결 제한으로 1건 실패했다. Docker 빌드로 호스트 부하가 높았으며, 순차 전체 실행은 모두 통과했다. 테스트 제한을 느슨하게 바꿔 숨기지 않았다.
- 브라우저 모의 서버: 공부 시작 → 정지 → 재개 → 종료, echo 채팅, HTML 문자열의 텍스트 표시, Shift+Enter, Esc 취소/포커스 복귀 확인.
- 공부 중 탈퇴: DELETE 전에 거부하고 확인창 및 오류 안내를 유지함을 확인.
- 선택 API 404: 대체 안내와 함께 타이머 시작 및 실시간 메시지 송수신 확인.
- 320/360/768/1440 너비 검토. 320px에서 body 최소 폭과 스크롤바가 충돌하는 문제 수정 후 document clientWidth/scrollWidth 모두 305px로 확인.
- 데스크톱 실제 방 목록, 모바일 통합 방 및 다크 화면을 스크린샷으로 시각 검토했다. 해당 스크린샷은 작업 대화의 도구 출력에 제공했다.

## 실제 서버 확인 및 남은 검증

Docker Compose의 프론트·백엔드·Redis 기동 성공. 첫 이미지 export에서 Docker 내부 snapshot 오류가 있었으나 데이터 삭제 없이 재시도해 성공했다.

- `http://localhost:3000/`: 200, 실제 홈 표시.
- `/api/study-rooms`: 200, 기존 DB의 실제 방 목록 표시.
- `/api/me`: 비로그인 401, UI 로그인 안내 정상.
- 실제 OAuth 로그인 세션이 없어 실제 계정의 타이머 DB 반영, 두 사용자 채팅, 방 생성/폐쇄 및 선택 API의 인증된 응답은 시연하지 못했다. 이 항목은 **완료로 주장하지 않는다**. 현재까지는 기존 서버 코드 계약 확인, 런타임 응답 검증 로직, 모의 서버와 자동 테스트로 검증했다.
- 실제 휴대폰 소프트 키보드, 긴 채팅 기록의 반복 페이지 로드, 브라우저 강제 종료 및 두 실제 계정 동시 사용은 추가 수동 QA 대상이다.

## 미구현 및 백엔드 협의 사항

- 실제 서버에 없는 좌석 배정·이동·캐릭터 패킷·랭킹은 구현하지 않았다.
- Presence는 회원 ID만 제공하므로 다른 회원은 ID 앞부분으로 식별한다. 이름/프로필 표시는 별도 서버 계약 필요.
- Simple Broker의 실제 heartbeat 협상과 장애 감지 시간은 운영 환경에서 확인해야 한다. 프론트는 10초 heartbeat를 제안하며 자동 재접속 횟수를 제한한다.
- 공부 상태 revision의 엄격한 전역 순서가 필요하다면 백엔드와 별도 계약 필요. 현재 기존 인수인계의 버전/시간 규칙을 유지한다.
- 선택 API가 일시적인 5xx로 사전 확인에 실패해도 해당 방 화면에서는 보조 기능을 비활성화한다. 재입장/새로고침으로 다시 확인할 수 있다. 404/501 캐시는 전체 새로고침 시 초기화된다.

## 실행

2026-10-21 최종 반영: 사용량 제한으로 중단됐던 Docker 프론트 재빌드를 재개해 성공했다. 마지막 탈퇴 안내/목록 링크 수정까지 실행 컨테이너에 포함됐다. 최종 Docker TypeScript/Vite 빌드 성공, 프론트와 공개 목록 200, 비로그인 `/api/me` 401을 재확인했다. 마지막 정책 안내 변경 후 ESLint와 관련 테스트 6개도 통과했다.

실제 앱: Docker Compose 실행 후 `http://localhost:3000`.

모의 UI: 프론트를 빌드한 다음 `node tests/room-policy-preview.mjs`. 다른 포트는 `PREVIEW_PORT`, 선택 API 미지원은 `PREVIEW_OPTIONAL=off`, 비로그인은 `PREVIEW_AUTH=anonymous`로 지정한다. 모의 서버는 실제 백엔드/DB로 요청을 전달하지 않는다.
