# StudyCaffe 8-6 프론트 2-6 로컬 검증

검증일: 2026-11-07 (Asia/Seoul)

## 대상과 범위

현재 로컬 작업 트리의 2-1~2-5 구현 및 이전 단계에서 보완한 안전 가드를 검증한다.
외부 ZIP을 중복 적용하지 않았으며, 백엔드/API/Flyway/스케줄러 설정을 변경하지 않았다.
이 문서는 제공된 별도 컨테이너 보고서의 결과를 복사하지 않고 이번 실행 결과를 기록한다.

## 재현

프로젝트 루트에서 PowerShell로 실행한다.

```powershell
.\StudyCaffe_8-6_2-6_local_verify.ps1
```

스크립트는 `npm ci` → `npm test` → `npm run lint` → `npm run build` 순서로 실행한다.
실패하면 즉시 중단하며, `exports/frontend-2-6-<실행시각>/`에 단계별 전체 로그,
환경/잠금파일 SHA256, 시작·종료 시각과 종료 코드(`results.json`)를 저장한다.
기존 테스트를 제외하거나 STOMP import shim으로 대체하지 않는다.

설치 중 자동 취약점 감사 처리만 장시간 지연될 때는 다음 옵션으로 감사만 제외할 수 있다.
이 옵션은 잠금파일 기반 설치와 패키지 설치 스크립트를 그대로 실행한다.

```powershell
.\StudyCaffe_8-6_2-6_local_verify.ps1 -NoAudit
```

## 이번 실행

- 최초 실행 로그: `exports/frontend-2-6-20261107-150058/`
- 감사 제외 재실행 로그: `exports/frontend-2-6-20261107-151008/`
- Node.js: v22.17.0
- npm: 11.7.0
- 잠금파일 SHA256: `8F7A94C808D8B6EAE41C4FE5A8BD40FB07AD14917EF21EDE8294AAA9D35CE00A`
- 일반 `npm ci`: npm 감사 응답 이후에도 설치가 장시간 지속되어 중단했다. 성공으로 기록하지 않는다.
  원본 npm 디버그 로그를 최초 실행 디렉터리의 `npm-ci-debug.log`에 보존했다.
  감사 제외 재실행도 약 3분 소요되었으므로 지연 원인이 감사만이었다고 단정하지 않는다.
- `npm ci --no-audit`: 성공, 패키지 169개 설치. 설치 전후 잠금파일 SHA256 동일.
- 정식 패키지 확인: `@stomp/stompjs` 7.5.0, `ws` 8.22.0.
  STOMP의 `bundles/stomp.umd.js` 진입점과 `esm6/client.js` 구현(35,406 bytes)을 확인했다.
- `npm test`: **159개 통과, 0 실패, 0 제외**. 로컬 STOMP 네트워크 fixture 테스트 포함.
- `npm run lint`: 성공 (종료 코드 0).
- `npm run build`: TypeScript 및 Vite 프로덕션 빌드 성공 (종료 코드 0).
- 네 단계의 실제 종료 코드는 재실행 로그 디렉터리의 `results.json`에 기록되어 있다.

## 실제 백엔드·브라우저 E2E

미실행. 사용자가 `http://localhost:3000/`의 일반창과 시크릿창을 준비했다고 확인했다.
브라우저 연결 도구와 Windows 창 목록 조회가 시간 초과되어 두 계정의 화면/세션을 확인하지 못했다.
창 목록 재시도도 시간 초과되었고 세션 초기화 시도 중 사용자 중단이 있었다.
앞서 8080/5173 응답 확인은 각각 3초 내 완료되지 않았으며, 이는 서버 미실행을 확정하는 증거는 아니다.
일반 Node 테스트의 로컬 STOMP fixture 통과는 실제 백엔드/OAuth/YouTube 검증과 구분한다.

설정 파일의 다음 기본값은 모두 `false`이다. 실행 환경의 실제 값이나 운영 활성화 여부는 미확인이다.

- `PLAYLIST_COMPLETION_SCHEDULER_ENABLED`
- `PLAYLIST_OWNER_OFFLINE_ENABLED`
- `PLAYLIST_STARTUP_RECOVERY_ENABLED`

후속 E2E에서 확인할 항목:

- [ ] 방장·회원 권한, 영상 2개 이상 신청 및 양쪽 FIFO 표시 일치
- [ ] START/STOP/재개/SKIP과 위치·대기열 보존 및 서버 이력
- [ ] 실제 STOMP 이벤트 후 REST 재조회 및 두 revision 헤더
- [ ] 현재 항목 삭제·이동 차단, 신청자/방장 삭제 권한, 전체 ID 순서 요청
- [ ] 중복 클릭과 409 후 POST 재시도 없음
- [ ] YouTube ENDED 이벤트에서 클라이언트가 다음 영상 명령을 보내지 않음
- [ ] 테스트 환경 완료 스케줄러에 의한 다음 영상 진행
- [ ] 방장 마지막 연결 종료 유예 및 OWNER_OFFLINE, 복귀 후 수동 재시작
- [ ] 방장 부재 시 신규 신청, watch OFF 상태 동기화
- [ ] 연결 해제·재연결·방 이동 후 오래된 응답 차단
- [ ] 방 폐쇄 이력과 테스트 환경 기동 복구 결과

실제 두 계정 E2E와 스케줄러 실행 로그가 없으므로 **2-6 전체 완료로 판정하지 않는다.**

## 참고: 사용자가 제시한 백엔드 테스트 로그 확인

2026-11-07 16:56경 생성된 로컬 JUnit XML 집계는 545개, 실패 0, 오류 0, 제외 0이다.
`StudySessionControllerTest`는 9개 모두 통과했다. 이 결과는 이번 프론트 검증 스크립트가
백엔드 테스트를 실행했다는 의미가 아니라, 사용자의 실행 결과 파일을 읽어 확인한 것이다.
로그의 `localhost:10404`와 `HikariPool-12`는 앞선
`StudyRoomPlaylistItemRepositoryIntegrationTest`의 PostgreSQL 컨테이너에 대응한다.
후속 테스트 도중 이전 풀에서 연결 거부 경고가 발생한 것으로 보이며,
컨테이너와 Spring 테스트 컨텍스트/커넥션 풀의 종료 수명 검토가 필요하다.
이 확인 과정에서 백엔드 소스나 DB 설정은 변경하지 않았다.
