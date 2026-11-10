# NOTGAE 6-3-5 프론트엔드 연동 결과 — 2026-10-29

## 구현
- 기존 OAuth2/JSESSIONID API 계층 및 단일 STOMP 연결을 재사용했다. JWT/SockJS/별도 소켓은 추가하지 않았다.
- 기존 강퇴/밴 확인 모달, 중복 요청 잠금, 방장/본인 구분, 방 설정의 밴 목록/해제 UI를 재사용했다.
- 기존 STOMP client에 `/topic/rooms/{roomId}/members` 구독을 연결했다. 현재 방의 `ROSTER_CHANGED`만 받아 members/study-status/presence REST 스냅샷을 갱신한다.
- 기존 각 스냅샷 제어기의 실행 중 요청 + pending 재조회 방식을 재사용하여 연속 이벤트를 병합한다. 연결 해제 시 구독/AbortController를 정리하고 늦은 응답을 무시한다.
- 성공한 참가자 스냅샷을 기준으로 온라인 카드를 필터링하여 오래된 Presence 때문에 제거된 회원 카드/타이머가 남지 않게 했다.
- WebSocket close/transport/STOMP 오류 및 로스터/채팅 기록 권한 오류를 동일한 소속 확인 흐름에 연결했다. 소속 유지 확인 후에만 기존 제한 재연결(최대 3회, 2/4/8초)을 사용한다. 소속 상실은 방 목록으로 이동하며 강퇴/밴 사유를 추정하지 않는다.
- 소속 확인 401은 로그인 만료, 네트워크/5xx/잘못된 응답은 판정 불가로 처리하고 자동 재연결을 중지한다.
- 과거 채팅 기록은 기존처럼 말풍선을 생성하지 않는다.

## 이번 작업 수정 파일
- src/services/studyRoomChat.ts: roster 구독 및 소속 확인 후 재시도할 수 있는 연결 오류 상태.
- src/services/roomParticipants.ts: 성공한 로스터 초기화 상태.
- src/components/RoomChat.tsx: roster refresh 연결, 공통 권한/연결 오류 처리, 401 안내.
- src/components/ParticipantGrid.tsx: 성공한 로스터와 Presence 교집합 카드 표시.
- tests/stomp-fixture.mjs: 기존 테스트 브로커에 members 토픽 허용.
- tests/roomRealtimeModeration.test.mjs: 단일 client/4개 구독, malformed/다른 방 이벤트 무시, 20개 이벤트 병합, 스냅샷 교체, 구독 해제, 늦은 응답 무시 검증.
- openapi.moderation.runtime.json: 실행 중 app-backend 컨테이너의 Swagger 원본.
- REALTIME_MODERATION_QA.md: 이 보고서.

작업 전부터 존재하던 프론트엔드/백엔드 수정은 보존했다. 백엔드 코드는 수정하지 않았다.

## API 계약 대조
2026-10-29 사용자 안내에 따라 http://localhost:3000/v3/api-docs 를 다시 조회했다. 아래 결과가 이전 컨테이너 내부 조회 결과를 대체한다. 원본은 openapi.moderation.runtime.json에 저장했다.

| 계약 | 최신 실행 Swagger 대조 |
|---|---|
| POST /api/study-rooms/{roomId}/members/{targetMemberId}/kick | 경로 및 성공 204 확인. 기존 프론트와 일치. 이전 200 문서 불일치 해소. |
| POST /api/study-rooms/{roomId}/bans/{memberId} | 경로 및 성공 204 확인. 기존 프론트와 일치. |
| DELETE /api/study-rooms/{roomId}/bans/{memberId} | 경로 및 성공 204 확인. 자동 재가입 없음 명시. |
| GET /api/study-rooms/{roomId}/bans | 성공 200, {roomId,members:[{memberId,name,bannedAt}]} 확인. 기존 파서와 일치. |
| GET /api/study-rooms/{roomId}/members | 성공 200, {roomId,members:[{memberId,name,profileImage}]} 확인. 기존 파서와 일치. |

강퇴/밴/해제는 204 본문을 JSON 파싱하지 않는 기존 구현을 유지한다. 계약이 일치하여 이번 재확인에서는 애플리케이션 코드 변경이 없다. Swagger 확인은 인증된 실제 변경 요청 성공 검증과는 구분한다.

## 검증
- `npm run build`: TypeScript 및 Vite production build 통과.
- `npm run lint`: 통과.
- `npm test`: 기존 99개 테스트 통과, 실패 0.
- `node --experimental-strip-types --test tests/roomRealtimeModeration.test.mjs`: 추가한 통합 테스트 1개 통과. 합계 100개 통과.
- 기존 테스트에는 쿠키 인증, 204 파싱 생략, 방장 대상 제한, 밴 재가입 오류, 소속 유지/상실/이동/401/네트워크 실패, 실제 로컬 STOMP 프레임의 다중 구독/여러 탭 Presence, 채팅 기록/말풍선, 공부 타이머가 포함된다.
- 실제 로그인 계정을 통한 브라우저 강퇴/밴/해제 다중 사용자 E2E는 수행하지 않았다. 모의 API 테스트 결과를 실서버 성공으로 간주하지 않는다.

## 남은 사항
- 이전에 보고한 밴 API 미노출 및 강퇴 Swagger 응답 불일치는 최신 localhost:3000 Swagger에서 해소되었다.
- 로그인한 방장/일반 회원/대상 회원으로 실서버 강퇴 후 재가입, 밴 후 거부, 해제 후 재가입, 모든 대상 탭 이탈과 일반 참가자 실시간 갱신 E2E 확인은 아직 수행하지 않았다.
- localhost:3000의 Swagger 접근은 확인했다. 별도 Vite 개발 서버는 현재 proxy 대상 localhost:8080의 호스트 접근 여부를 별도로 확인해야 한다.
