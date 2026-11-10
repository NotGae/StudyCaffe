# NOTGAE 8-4 playback revision 연동

검증일: 2026-11-02. 8-3 구현에 8-4 문서의 revision 선행 조건을 추가했다.

## 변경 파일

- `src/services/roomPlayback.ts`: 다섯 재생 명령에 필수 `revision` 인자 및 `X-Playback-Revision` 헤더 추가. 누락·음수·소수·안전하지 않은 정수는 전송 전에 거부한다. 기존 JSON 본문 및 pause/resume/stop의 본문 없음 계약은 유지한다.
- `src/components/RoomPlayback.tsx`: 현재 적용된 서버 스냅샷의 revision으로 명령 전송. 초기 스냅샷이 없으면 조작하지 않는다. 기존 오류 안내 및 finally 재조회 흐름으로 409 후 최신 GET을 수행하고, 명령을 자동 재전송하지 않는다. 조회 실패 시 기존 상태 오류로 제어를 막고 수동 새로고침을 제공한다.
- `tests/roomPlayback.test.mjs`: 모든 명령의 헤더와 GET 헤더 없음/no-store 검증, 잘못된 revision 차단, 동시 명령 충돌 및 재조회, 늦은 입장/재연결 시 세 가지 상태 복원 테스트 추가.
- `tests/room-policy-preview.mjs`: 로컬 QA fixture도 필수 헤더와 stale revision 409 계약을 적용한다. 본문 수신 완료 후 현재 revision과 비교한다.

## 유지한 동작

기존 OAuth2/JSESSIONID, 단일 STOMP 클라이언트, 구독 직후 GET 및 재연결 GET, 실행 중 요청과 pending 병합, 역순 응답 방어, 방 이동/해제 시 요청 취소를 재사용한다. revision은 서버 응답 값만 사용하며 임의 증가시키지 않는다. 공통 apiFetch의 `cache: no-store`를 유지한다.

8-3 범위대로 실제 YouTube IFrame 재생은 구현하지 않았다. 8-4의 단조 증가 시계/RTT 위치 추정은 실제 플레이어 연동 시 사용할 선택적 근사 방법이며, 현재 UI는 마지막 서버 확인 위치를 표시한다.

## 계약 대조와 검증

- 현재 백엔드 `StudyRoomPlaybackController` 소스에서 다섯 POST의 `X-Playback-Revision` 필수 헤더 및 GET의 `Cache-Control: no-store` 확인.
- 프론트엔드 전체 테스트: 120개 통과, 실패 0개. 충돌 테스트는 mock 서버의 선행 조건 검사로 프론트 요청·복구 흐름을 검증한다. 실제 DB 잠금/원자성의 증거는 아니다.
- TypeScript/Vite 빌드와 ESLint: 통과.
- localhost:3000/v3/api-docs 재접속 시 연결 거부. 실행 Swagger 대조는 미완료.
- 이번 변경에서는 실제 로그인 브라우저 E2E 및 백엔드 회귀를 실행하지 않았다. 이전 8-3 fixture 브라우저 QA 결과와 구별한다.

## 남은 검증

서버 기동 후 런타임 Swagger, 실제 두 탭/두 계정의 동일 revision 경쟁 요청(200/409), 409 시 이벤트 미발행 및 GET 복구, 권한별 400/401/403, 늦은 입장과 재연결, 백엔드 전체 회귀 결과를 확인해야 한다. 서버 배포 또는 전체 연동 완료로 판정하지 않는다.
