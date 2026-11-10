# NOTGAE 8-3 재생 상태 STOMP 프론트엔드 QA

검증일: 2026-11-02

## 구현 범위

인수인계 문서 `NOTGAE_FRONTEND_HANDOFF_8-3_PLAYBACK_STOMP_2026-10-31 (1).md`에 따라 서버 재생 상태 조회·명령·실시간 동기화를 기존 스터디룸에 연결했다. 기존 JSESSIONID API 계층과 단일 `/ws` STOMP 클라이언트를 재사용한다. 실제 YouTube IFrame 영상·음성 재생, 자동 재생 및 드리프트 보정은 이번 범위에 포함하지 않는다. 표시 위치는 마지막 서버 조회 시점의 값이다.

## 변경 파일

- `src/services/roomPlayback.ts`: DTO 검증, REST 명령, revision 및 serverTime 기반 오래된 응답 방지, 이벤트 병합 조회, 요청 취소와 상태 정리.
- `src/components/RoomPlayback.tsx`: 재생 상태, 서버 확인 위치, 방장 재생·일시정지·재개·탐색·정지 UI. 중복 명령 방지, 오류 안내, 함께 보기 OFF 및 연결 상태에 따른 비활성화.
- `src/services/studyRoomChat.ts`: 기존 클라이언트에 playback 구독 추가, 구독 후 초기 스냅샷 조회, 연결 해제 시 정리. playlist/watch-settings 알림에서도 상태 재확인.
- `src/components/RoomChat.tsx`: 기존 재생목록·채팅·공부 타이머와 재생 패널 통합, 재연결 및 화면 복귀 시 조회.
- `tests/roomPlayback.test.mjs`: 계약·입력·오류·이벤트·동시 응답·구독 생명주기 테스트 9개.
- `tests/stomp-fixture.mjs`, `tests/room-policy-preview.mjs`: 테스트 전용 playback REST/STOMP 지원.
- `playback-qa.png`: 로컬 브라우저 화면 증빙.

## API 계약 대조

현재 저장소의 `StudyRoomPlaybackController`, `StudyRoomPlaybackRequests`, `StudyRoomPlaybackSnapshot`, `StudyRoomPlaybackService`, `StudyRoomPlaybackChangedEventListener` 소스와 대조했다.

| 요청 | 본문 | 응답 |
| --- | --- | --- |
| GET `/api/study-rooms/{roomId}/playback` | 없음 | 200 snapshot |
| POST `.../playback/play` | `{itemId, positionMs}` | 200 snapshot |
| POST `.../playback/pause` | 없음 | 200 snapshot |
| POST `.../playback/resume` | 없음 | 200 snapshot |
| POST `.../playback/seek` | `{positionMs}` | 200 snapshot |
| POST `.../playback/stop` | 없음 | 200 snapshot |

구독: `/topic/rooms/{roomId}/playback`. `{roomId, type: "PLAYBACK_CHANGED", revision}` 이벤트를 변경 알림으로 처리하고 REST 스냅샷을 조회한다. 다른 방, 잘못된 형식, 이전 revision을 걸러내며 이벤트 연속 수신 시 조회를 병합한다. 명령 응답도 동일한 revision 검사로 반영한다. 권한의 최종 기준은 서버 응답이며 명령을 자동 재시도하지 않는다.

실행 서버 `http://localhost:3000/v3/api-docs`는 이번 검증 시 연결 거부로 접근하지 못했다. 따라서 런타임 Swagger 대조 완료로 간주하지 않는다.

## 검증 결과

- `npm run build`: TypeScript 및 Vite 빌드 통과.
- `npm run lint`: 통과.
- `npm test`: 전체 117개 통과, 실패 0개. 최초 sandbox 실행의 기존 네트워크 테스트 3개는 로컬 소켓 EACCES로 실패했으며, 네트워크 접근이 가능한 재실행에서 모두 통과했다. 실행 로그: `playback-test-results.log`.
- 변경 파일 공백 오류 검사 통과.
- 로컬 테스트 fixture와 실제 브라우저 두 탭에서 재생 → 일시정지 → 60.125초 탐색 → 재개 → 정지 동기화 확인.
- 함께 보기 OFF 시 STOPPED/0초 및 방장 컨트롤 비활성화 확인.
- 재생 중인 영상 삭제 시 두 탭 모두 STOPPED로 갱신되고 재생목록에서 해당 영상 제거 확인.
- 탭 새로고침 후 서버 스냅샷 재조회 확인.
- 공부 타이머·채팅과 재생 패널이 함께 표시되는 화면 확인.

브라우저 검증은 테스트 전용 메모리 서버를 사용했다. 실제 백엔드, 실제 OAuth 로그인 두 계정, 실제 YouTube 플레이어 검증을 의미하지 않는다. 일반 회원 브라우저 권한 시나리오는 이번 수동 QA에 포함하지 않았다.

## 남은 검증

1. 서버 기동 후 실제 Swagger 경로 및 응답 DTO 최종 대조.
2. 실제 방장·일반 회원 계정으로 REST 권한과 STOMP 수신, 재연결 및 방 이동 시 정리 검증.
3. 실제 백엔드에서 OFF/현재 영상 삭제 시 playback 이벤트 연계 검증.
4. 백엔드 전체 회귀 및 실제 채팅·Presence·공부 타이머와의 통합 QA.

기존 백엔드 결과 파일에서 playback 이벤트 통합 테스트 8개 성공 기록을 확인했으나, 이번 작업에서 백엔드 테스트를 실행하지 않았고 전체 회귀 완료의 증거로 사용하지 않았다. 기존 사용자 변경사항을 유지했고 이번 작업으로 백엔드 소스를 수정하지 않았다.
