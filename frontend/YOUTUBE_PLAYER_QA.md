# NOTGAE 8-5 YouTube 플레이어 동기화

검증일: 2026-11-02. 프론트 구현 및 로컬 검증 완료. 문서의 최종 완료 조건인 실제 백엔드/서로 다른 로그인 계정 E2E는 미완료다.

## 수정 파일

- `src/services/playbackClock.ts` (신규): performance.now() 기반 요청 시작·응답 검증 완료 시각, RTT/2 최대 750ms, 서버 스냅샷 목표 위치 계산. DTO를 변경하지 않고 WeakMap에 요청 메타데이터 보관.
- `src/services/roomPlayback.ts`: GET/명령 응답의 clock 생성 및 상태 전달. 기존 revision/serverTime 비교에 동일 시각 요청 generation 비교 추가. 권한 회수/정리 시 clock 제거.
- `src/services/youtubePlayer.ts` (신규): 공식 스크립트 단일 로딩, 실패/타임아웃 재시도, Player 어댑터, 로컬 상태 매핑·보정·오류·자동재생 차단 처리.
- `src/components/YouTubeWatchPlayer.tsx`, `.css` (신규): Player 생성/ready/해제, 로컬 5초 점검 및 탭 복귀 처리, 내 기기 음량/음소거/재생 시작, 오류·대기 UI, 최소 200×200 viewport.
- `src/components/RoomPlayback.tsx`: 기존 방장 REST 버튼과 재생 상태 패널에 플레이어 통합. 연결 해제/같이보기 OFF에서는 로컬 플레이어 정지.
- `tests/youtubePlayer.test.mjs` (신규): clock, drift, cue/seek, buffering, cooldown, autoplay, error, stop, dispose, 요청 generation, 스크립트 중복 로딩 테스트 10개.
- `youtube-player-test-results.log`, `youtube-player-qa.png`: 자동 테스트 및 브라우저 화면 증빙.

## 동기화 정책

기존 API 계층과 한 개 STOMP 연결을 유지했다. 새로운 백엔드 API나 별도 소켓은 추가하지 않았다. 방장 명령은 기존 revision 헤더/중복 방지/409 재조회 흐름을 사용한다. Player 이벤트·드리프트·음량·자동재생 허용은 REST 명령을 생성하지 않는다.

새 영상 PLAYING은 load, PAUSED는 cue, STOPPED는 stop과 대기 UI로 처리한다. ready 전 마지막 스냅샷만 유지한다. 같은 영상은 매번 reload하지 않는다. CUED/UNSTARTED에서 PAUSED 위치는 cue로 변경하여 seek가 재생을 시작하는 것을 피한다.

로컬 5초 점검에서 PLAYING 오차 1.5초, PAUSED 오차 0.5초 이상일 때 보정한다. 버퍼링·자동재생 차단·보정/영상 변경 후 2초는 과도한 탐색을 억제한다. duration이 양수일 때만 목표를 제한하고, 새 영상 로딩에는 이전 영상 길이를 적용하지 않는다. 5초 점검은 서버 GET을 호출하지 않는다.

기본 음소거로 시작하며 사용자 클릭으로 로컬 소리를 켤 수 있다. 자동재생 차단 시 안내와 재생 시작 버튼을 제공한다. 100/101/150/153 오류를 구별하며 오류나 ENDED를 서버 stop/다음 곡으로 변환하지 않는다. 언마운트 시 player.destroy, 로컬 인터벌/ready 타임아웃/visibility 리스너를 정리한다.

## 검증 결과

- TypeScript/Vite 빌드 통과.
- ESLint 통과.
- 전체 테스트 130개 통과, 실패 0개. 최초 테스트의 Node mock API 호환 문제를 수정하고 전체를 재실행했다.
- 기존 REST 계약, revision 충돌, STOMP 생명주기 및 네트워크 회귀 테스트 유지.
- localhost 테스트 fixture와 실제 YouTube IFrame을 사용하는 브라우저 두 탭 QA 수행. 두 탭은 같은 fixture 사용자이며 실제 OAuth 계정 분리가 아니다.
- 공식 샘플 `M7lc1UVf-VE` 영상의 실제 표시/재생 확인. 사용자 클릭 재생 시작도 확인.
- 첫 샘플 영상의 임베드 제한 오류 안내 및 영상 변경 후 오류 초기화 확인.
- 두 번째 탭 초기 GET에서 같은 영상과 경과한 현재 위치 복원 확인.
- 일시정지, 60초 탐색, 재개, 정지에 대한 두 탭 상태 반영 확인. PAUSED 상태 새로고침 후 복원 확인. 정지 후 영상 숨김 및 대기 UI 확인.
- 최종 빌드로 새로고침 후 재개와 실제 영상 표시를 다시 확인했다.

## 남은 검증 / 완료 판정

`http://localhost:3000/v3/api-docs`는 네트워크 접근이 가능한 실행에서도 연결 거부였다. 이번 작업에서 실제 백엔드 회귀를 실행하거나 배포하지 않았다. 기존 Controller의 REST 경로/필수 헤더/GET no-store 계약을 유지했지만 런타임 Swagger 대조는 미완료다.

다음 항목 통과 후에만 8-5 전체 완료로 판단한다.

1. 실제 백엔드 전체 회귀 및 Swagger 대조.
2. 실제 방장 1명·일반 회원 2명의 서로 다른 로그인 브라우저에서 영상/위치/권한·다른 방 격리 검증.
3. 20초 이후 늦은 입장, 네트워크 지연·실제 소켓 재연결·강퇴/밴/로그아웃 시 Player 정리 검증.
4. 실제 브라우저 autoplay 차단 재현, Safari/모바일 및 백그라운드 복귀, 장시간 drift·서버 요청량 측정. 현재 750ms RTT 상한과 보정 임계값은 초기 정책이며 실측 튜닝 필요.
5. 배포 프록시의 Referrer-Policy/CSP에서 YouTube 스크립트·iframe 허용 및 오류 153 여부 확인. 보안 정책을 임의로 완화하지 않았다.

로컬 fixture QA 및 mock 테스트를 실제 다중 계정 E2E 통과로 간주하지 않는다.

## 공식 참고

구현 전 [YouTube IFrame API](https://developers.google.com/youtube/iframe_api_reference)의 load/cue/seek 및 최소 viewport 계약을 확인했다. 배포 시 [player parameters](https://developers.google.com/youtube/player_parameters)도 함께 참조한다.
