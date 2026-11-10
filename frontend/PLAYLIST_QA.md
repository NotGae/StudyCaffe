# NOTGAE 7-8 공동 YouTube 재생목록 프론트엔드 결과

작성일: 2026-10-29
상태: 프론트 구현 및 로컬 QA 완료. 실행 Swagger 대조 완료. 실서버 2계정 E2E 및 백엔드 7-7 회귀 결과 미확인. 배포 완료 아님.

## 구현 범위
- 기존 스터디룸의 참가자 격자/타이머 아래 공동 재생목록 영역 추가.
- 목록 조회, HTTPS YouTube URL 추가, 등록자/방장 삭제 확인 모달, 방장 전체 ID 순서 변경(위/아래 버튼), 같이보기 ON/OFF.
- OFF에서는 방장 포함 전원 추가 비활성화. 기존 항목의 등록자/방장 삭제 및 방장 순서 변경은 유지.
- 서버 응답의 videoId로 썸네일/YouTube 링크 표시. 이미지 요청 실패 시 아이콘. 제목/채널 메타데이터를 만들어내지 않음.
- 기존 apiFetch와 OAuth2/JSESSIONID 쿠키 인증 재사용. DELETE 204 JSON 파싱 없음. memberId 요청 본문 없음.
- 기존 STOMP client에 playlist/watch-settings 두 구독 추가. 별도 Client, JWT, SockJS 또는 topic SEND 없음.
- 두 토픽의 이벤트는 GET /playlist 무효화 신호로만 사용. 초기 구독 후 조회, 연결 복원 시 새 스냅샷, 탭 복귀 및 수동 새로고침 지원.
- 실행 중 조회에 이벤트가 들어오면 pending으로 한 번 이상 추가 조회. 이전 방/연결은 AbortController 및 disposed 검사로 응답 무시.
- mutation 중 잠금 및 새로고침. 오류 시 재조회하고 POST 자동 재시도 없음. 순서 변경은 낙관적 UI 변경 없이 서버 스냅샷으로 반영.
- GET 401/403은 private 목록 제거 및 기존 연결 종료/소속 확인 흐름으로 연결. mutation 403은 OFF/권한 오류 안내 후 GET으로 현재 상태 확인.
- 재생/일시정지/seek/동시 재생 기능은 이번 단계에 포함하지 않음.

## 이번 작업 수정 파일
- src/services/roomPlaylist.ts (신규): DTO 파서, 5개 API, 입력/권한 helper, 오류 안내, snapshot controller.
- src/components/RoomPlaylist.tsx (신규): 권한별 UI, 추가/삭제/순서/설정, 중복 요청 및 늦은 mutation 응답 방지.
- src/components/RoomPlaylist.css (신규): 기존 테마 색상 및 좁은 화면 대응 레이아웃.
- src/services/studyRoomChat.ts: 단일 연결에 두 구독, 초기 조회, refresh/dispose 추가.
- src/components/RoomChat.tsx: playlist 상태/UI 및 탭 복귀 동기화 연결.
- tests/roomPlaylist.test.mjs (신규): API/파서/오류/경합/구독 및 재연결 8개 테스트.
- tests/stomp-fixture.mjs: 두 토픽 허용 및 테스트용 이벤트 발행 지원.
- tests/room-policy-preview.mjs: PREVIEW_PLAYLIST=owner/member 로컬 브라우저 fixture 지원.
- playlist-qa.png: 로컬 브라우저 화면 증거.
- PLAYLIST_QA.md: 이 보고서.

기존 사용자 수정과 앞 단계 기능을 보존했고 백엔드 파일은 수정하지 않았다.

## API 계약 확인
현재 소스의 StudyRoomPlaylistController, StudyRoomPlaylistDtos, YoutubeVideoIdParser, GlobalExceptionHandler, StudyRoomPlaylistEventListener, StompInboundGuard를 확인했다.

| 동작 | 소스에서 확인한 계약 |
|---|---|
| 조회 | GET /api/study-rooms/{roomId}/playlist → 200 {roomId, watchEnabled, items} |
| 추가 | POST /playlist/items, {url} → 201 ItemResponse 및 Location |
| 삭제 | DELETE /playlist/items/{itemId} → 204 |
| 순서 | PATCH /playlist/items/order, {itemIds: 전체 ID 배열} → 200 PlaylistResponse |
| 설정 | PATCH /watch-settings, {enabled} → 200 {roomId, watchEnabled} |

ItemResponse는 id/videoId/sortOrder/addedBy/createdAt. STOMP 이벤트 및 토픽도 문서와 일치한다.
GlobalExceptionHandler의 BusinessException은 ProblemDetail title/detail을 반환하며 기존 apiFetch가 이를 사용한다. 비로그인 /api/me 및 /api/study-rooms/1/playlist는 실제 401과 빈 본문을 반환하여 기존 apiFetch 처리와 호환된다. 인증된 URL/목록 오류의 실제 실행 응답은 미확인이다.

실행 Swagger: 서버 기동 후 http://localhost:3000/v3/api-docs 재조회 성공. 5개 API 경로/메서드, AddRequest(url), ReorderRequest(itemIds), WatchSettingsRequest(enabled), ItemResponse/PlaylistResponse/WatchSettingsResponse 필드와 정상 응답 200/201/204가 프론트와 일치한다. 원본은 openapi.playlist.runtime.json에 저장했다. 이전 연결 거부 상태는 해소되었다.

## 자동 검증
- npm run build: TypeScript 및 production Vite 빌드 통과.
- npm run lint: 통과.
- npm test: 총 108개 통과, 실패 0 (기존 100 + 신규 8).
- 신규 검증: 쿠키/정확한 본문/상태코드, 204 파싱 생략, 잘못된 응답/중복 ID/다른 방 거부, 가짜 도메인 거부, 삭제 권한, 400/401/403/404/409/500 전달 및 POST 미재시도, 이벤트 burst 병합, snapshot만 적용, disposal/늦은 응답 무시, GET 권한 오류 정리, 수동 복구, 단일 STOMP 구독 및 재연결 GET.

## 브라우저 QA (로컬 fixture, 실서버 아님)
실제 브라우저에서 production dist와 로컬 REST/STOMP fixture로 확인했다.
- 방장 OFF에서 URL/추가 비활성, 기존 목록 및 삭제/이동 활성.
- ON 전환 후 영상 추가 성공, 두 번째 탭 자동 반영.
- 같은 URL 추가 시 중복 안내, 중복 항목 없음.
- OFF 전환 후 위/아래 순서 변경 성공.
- 삭제 확인 모달 및 204 삭제 성공, 두 탭에서 항목 제거.
- 브라우저 새로고침 후 OFF 및 현재 목록 복원.
- 일반 회원: 같이보기 토글/이동 버튼 없음, 본인 항목 삭제 버튼만 표시.
- 기존 참가자 카드/온라인 1명/채팅 연결/타이머 화면 유지.

브라우저 fixture 실행 예 (PowerShell, frontend 디렉터리):
```powershell
$env:PREVIEW_PLAYLIST='owner'
$env:PREVIEW_PORT='4177'
node tests/room-policy-preview.mjs
```
일반 회원은 PREVIEW_PLAYLIST='member', 다른 포트 사용. 테스트 데이터는 프로세스 메모리에만 존재하며 실제 백엔드/DB로 요청을 전달하지 않는다.

## 남은 검증
- 백엔드 7-7 회귀 통과 결과와 인증된 변경 요청의 실제 오류 응답 확인. 실행 Swagger 계약 대조는 완료.
- 실제 로그인 2계정 이상에서 추가/삭제/순서/ON-OFF, 서버 권한 거부, 강퇴/밴 시 playlist 구독 정리 E2E.
- 영상의 실존/공개/임베드 가능 여부는 이 단계에서 검증하지 않는다.

## 서버 기동 후 확인
- GET /: 200 HTML. 배포 entry bundle index-Cw1ney7_.js는 이번 production 빌드와 일치.
- 비로그인 GET /api/me, GET /api/study-rooms/1/playlist: 401, 빈 본문.
- 실제 브라우저에서 배포 스터디룸 목록 렌더링 확인. 브라우저는 비로그인 상태라 인증된 목록/변경 및 2계정 E2E는 수행하지 않았다.
- 이번 재검증은 계약/배포 확인이며 소스 코드 변경이 없어 빌드/108개 테스트를 재실행하지 않았다.
