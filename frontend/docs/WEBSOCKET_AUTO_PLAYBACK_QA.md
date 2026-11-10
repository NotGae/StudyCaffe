# 자동재생 토픽 구독 시 WebSocket 종료 진단

검증일: 2026-11-07 (Asia/Seoul)

## 관찰

- 대상: Docker 프론트 `http://localhost:3000`, 동일 방에 들어간 일반창/시크릿창 두 계정.
- 사용자 화면: “채팅 권한 또는 요청 처리 오류”, 참여자 연결 안내.
- 실행 Nginx 설정에 `/ws` Upgrade 프록시가 있고 접근 로그에서 HTTP 101 확인.
- 백엔드 로그에서 STOMP 연결 성공 직후 CloseStatus 1002 종료가 반복됨.
- 프론트는 `/topic/rooms/{roomId}/auto-playback`을 구독하지만,
  `StompInboundGuard`의 SUBSCRIBE 허용 목록에는 해당 토픽이 없었음.
- 서버 발행 리스너는 이미 같은 토픽에 `AUTO_PLAYBACK_SETTINGS_CHANGED`를 발행함.

## 수정

`StompInboundGuard`에 자동재생 토픽의 정확한 패턴만 추가하고,
기존 인증 및 방 소속 검증을 동일하게 수행한다. 클라이언트 SEND는 허용하지 않는다.
기존 사용자 변경을 보존하고 해당 분기만 추가했다.

## 검증

- `StompInboundGuardTest`: 16개 통과. 신규 가입자 허용/비회원 거부/SEND 거부/잘못된 경로 거부 포함.
- 실제 WebSocket 자동재생 이벤트 수신·연결 유지 통합 테스트: 실행 중.
- 로컬 Docker 백엔드 반영: 준비 중.
- 브라우저 직접 조작: 연결 도구 시간 초과로 미실행. 사용자가 두 창의 상태를 제공함.

HTTP 101만으로 STOMP 구독 성공을 판정하지 않는다. 수정 반영 후 두 창에서
채팅 연결·참여자 표시가 유지되는지와 자동재생 상태 전파를 추가 확인해야 한다.
