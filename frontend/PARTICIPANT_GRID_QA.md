# 참여자 격자 / 채팅 말풍선 검증 (2026-10-27)

기준: `FRONTEND_HANDOFF_PARTICIPANT_GRID_2026-10-27.md`.

## ZIP 참조 구현 병합 후 최종 확인

`NOTGAE_step5_participant_grid_2026-10-27.zip`의 전체 React/TypeScript/CSS/README를 기존 구현과 비교했다. 별도 화면이나 중복 소켓을 만들지 않고 현재 구조에 맞춰 통합했다.

| ZIP의 역할 | 프로젝트 적용 위치 / 선택 |
| --- | --- |
| ParticipantGrid 및 반응형 CSS | 기존 `ParticipantGrid.tsx`, `ParticipantGrid.css` 유지. 온라인 필터, 프로필 fallback, 본인/방장, 2줄 말풍선, 모바일 격자 구현됨 |
| useRoomChatBubbles | 기존 `chatBubbles.ts` 컨트롤러와 `RoomChat.tsx` 수신 콜백 사용. 방/메시지 ID/발신자/내용 검증 보강. 4초 수명과 bounded cache 유지 |
| roomMembers API | 공통 세션 API 클라이언트 유지. roomId 검증 추가, 알 수 없는 온라인 ID 재조회를 150ms 단위로 묶고 종료 시 예약 취소 |
| study 타이머 | 기존 serverTime + monotonic clock 계산 유지. 사용자 기기 시각 변경의 영향을 줄임 |
| 연결 및 타입 | 기존 DTO 타입과 한 개의 room STOMP 클라이언트를 재사용 |

### 백엔드 계약과 실행 상태

- `GET /api/study-rooms/{roomId}/members`: 로컬 컨트롤러/서비스/DTO 확인. `{roomId,members:[{memberId,name,profileImage}]}`. JDK 21과 기존 Gradle 캐시로 `StudyRoomMemberQueryServiceTest` 실행: **2개 통과**, 실패/스킵 없음.
- `GET .../presence`, `/topic/rooms/{roomId}/presence`: `{roomId,version,onlineMemberIds,onlineCount}` 소스 확인.
- `GET .../study-status`, `/topic/rooms/{roomId}/study-status`: 스냅샷 `{roomId,serverTime,members}`와 단일 회원 변경 이벤트 `{roomId,occurredAt,member}` 소스 확인.
- 채팅 `/app/rooms/{roomId}/chat.send`, `/topic/rooms/{roomId}/chat` 및 `/ws`: 현행 서버 설정/리스너 확인. 별도 연결 없음.
- **ZIP 설명과의 차이:** 현행 ErrorCode의 `ROOM_NOT_JOINED`, `ROOM_NOT_ACTIVE`는 409이다. 프론트 로스터는 HTTP 401/403뿐 아니라 이 업무 코드도 권한/소속 오류로 처리한다.
- 로컬 3000/8080의 Swagger 조회는 연결 거부, `docker compose ps` 결과 실행 컨테이너 없음. 따라서 **배포 서버의 인증된 HTTP/STOMP 응답을 검증한 것은 아니다**. 없는 API를 정상 데이터로 대체하지 않고 미지원/오류 상태를 유지한다.

### 최종 테스트 및 회귀 결과

- 프론트 전체 **86개 테스트 통과**. TypeScript, Vite 빌드, ESLint 통과.
- 신규 검증: 빠른 Presence 변경을 한 로스터 재조회로 묶기, 예약된 조회 취소, 잘못된 roomId 요청 차단 및 잘못된 echo 무시.
- STOMP 클라이언트와 채팅 기록/말풍선 컨트롤러를 조합한 테스트: 클라이언트 1개, 초기/이전 REST 기록에서 말풍선 없음, publish 직후 없음, 서버 echo에서만 표시, 중복 echo가 만료 시각을 연장하지 않음, 연결 종료 후 수신 무시.
- 기존 자동 회귀 테스트 통과: 세션 인증/소속 조회, 공개·비공개방 생성/가입과 429, 방장 공개 범위·비밀번호 API, 채팅 기록/송수신, Presence 다중 탭/재연결, 공부 상태 경쟁 조건·타이머/통계.
- 화면/CSS는 앞서 확인한 1/2/10/50명 및 360px 브라우저 QA 결과를 유지한다. 이번 병합에서는 화면/CSS 변경 없음.
- 실제 OAuth 계정으로 수행하는 브라우저 종단 간 회귀 및 배포 서버 QA는 아래 잔여 항목과 같이 미실행이다.

이번 ZIP 비교 후 수정: `src/services/roomParticipants.ts`, `src/services/chatBubbles.ts`, `src/components/RoomChat.tsx`, `tests/participants.test.mjs`, 이 문서. 전체 기능 변경 파일은 하단 목록 참조.

## 구현 및 API 확인 범위

- 로컬 `StudyRoomMemberQueryController`, `StudyRoomMemberQueryService`, `StudyRoomMembersResponse`에서 `GET /api/study-rooms/{roomId}/members`와 `roomId/members[{memberId,name,profileImage}]` 계약을 확인했다. 로그인 사용자, ACTIVE 방, 방 가입 상태를 서버에서 검사하는 코드가 있다. 운영 서버 배포/백엔드 통합 테스트 완료를 확인한 것은 아니다.
- 응답을 검증한 뒤 필요한 프로필 필드만 보관한다. API가 404/501이면 연결 수명 동안 자동 재시도를 중단하고 안내한다. 다른 조회 실패도 사용자의 상태 새로고침으로 재시도한다. 401/403 및 ROOM_NOT_JOINED/ROOM_NOT_ACTIVE는 채팅 연결을 종료하고 소속 정보를 재조회한다.
- 프로필은 채팅 senderName이나 ID로 추측하지 않는다. 미확인 온라인 ID는 대기 표시와 ID당 한 차례 추가 재조회로 처리한다. 최초 조회 중 도착한 Presence도 조회 후 처리한다.
- 기존 방 소켓의 Presence/공부 상태/채팅 콜백을 재사용한다. 새 STOMP 연결은 추가하지 않았다. 연결마다 로스터를 다시 읽고, 종료 시 요청 취소 및 말풍선 타이머를 정리한다.
- 카드에는 온라인 회원만 표시한다. 본인 → 방장 → 이름 → ID 순서로 정렬하며 프로필 이미지 실패 시 이니셜을 표시한다. 공부 상태와 서버 기준 타이머는 기존 컴포넌트를 재사용한다.
- 말풍선은 실시간 수신 콜백에서만 생성한다. 기록 조회·과거 페이지 로드·send 직후에는 생성하지 않는다. 4초 후 제거, 동일 발신자의 새 메시지로 교체, 동일 ID 중복 수신은 무시한다. 수신 ID 캐시는 500개, 활성 말풍선은 50개로 제한한다. 재연결 시 기존 말풍선은 지우고 최근 수신 ID를 유지한다.
- React 텍스트 렌더링, 2줄 말줄임, aria-hidden, reduced-motion 대응을 적용했다. 모바일 2열/매우 좁은 폭 1열, 데스크톱 자동 격자, 최대 높이와 스크롤을 제공한다. 기존 채팅 접기/열기 및 타이머 영역은 유지한다.

## 완료한 검증

- 전체 Node 테스트 83개 통과: 기존 채팅/STOMP/Presence/공부 상태/방 설정 테스트 포함.
- 신규 6개 테스트: 프로필 필드 제한·스키마 검증, 온라인 필터와 정렬 및 1/2/10/50명, 미확인 ID 재조회 경쟁 조건, 미지원/권한 실패/취소, 4초 만료·중복·교체, 방 분리·캐시 상한·재연결 정리.
- 실제 ParticipantGrid에 임시 테스트 데이터를 넣어 브라우저에서 1/2/10/50명 배치를 확인했다. 테스트용 페이지는 검증 후 삭제했다.
- 360×800 뷰포트에서 50개 카드, 2열, 문서 가로 넘침 없음, 말풍선 최대 높이 54px 확인. 긴 이름·긴 메시지가 카드 밖으로 넘치지 않음.
- 데스크톱 1280×900에서 50개 카드의 자동 격자 및 스크롤, 가로 넘침 없음 확인.
- 접근성 트리에 말풍선이 중복 노출되지 않음을 확인. IDLE은 타이머 미표시, STUDYING 증가, PAUSED 고정 표시 확인.
- TypeScript 검사, Vite 프로덕션 빌드, ESLint 통과.

## 실제 서버/계정으로 남은 QA

- 운영 멤버 API 응답과 비가입자 권한 거부, 세션 만료 및 방 폐쇄 시나리오.
- 두 계정·다중 탭에서 온라인 2명/가입 5명 표시, 실시간 서버 echo와 말풍선 연결, 채팅 기록 로드 시 말풍선 없음.
- 네트워크 중단과 재연결 후 전체 스냅샷 복원, 방 이동 및 계정 변경 시 이전 데이터 없음.
- 실제 모바일 기기의 IME/Enter 입력, 채팅 스크롤·접기/열기, 공부 버튼과 동시에 사용하는 흐름.
- 이미지 실패 fallback 및 OS reduced-motion 설정의 실기기 확인.

## 이번 작업 수정 파일

- `src/components/ParticipantGrid.tsx`, `ParticipantGrid.css`: 참여자 카드 및 반응형 격자 추가.
- `src/services/roomParticipants.ts`: 검증된 멤버 조회와 온라인 ID 조합 및 재조회 제어.
- `src/services/chatBubbles.ts`: 임시 말풍선 수명주기와 중복 방지.
- `src/components/RoomChat.tsx`: 기존 소켓 콜백과 로스터/말풍선 연결.
- `src/pages/RoomPage.tsx`: 방장 ID 전달.
- `src/components/RoomWorldViewport.tsx`: 기존 책상형 화면 제거.
- `tests/participants.test.mjs`: 신규 회귀 테스트.
