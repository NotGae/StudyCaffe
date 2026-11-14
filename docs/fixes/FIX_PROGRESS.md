# Finding #1 수정 체크포인트

**현재 상태: FIX-01-D / 2026-11-13 / #1 수정 및 전체 테스트 통과. 커밋·push 승인 대기.**

백엔드 564개, 프론트엔드 159개 통과. 최신 결과는 FIX-01-D를 따른다. 이전 단계 기록은 이력으로 보존한다.

- 감사 중단 기준: CP-28. 다른 발견 사항 수정 금지, 커밋/push는 별도 승인 필요.
- 기준 HEAD: 897f9a0706ab1a643da4c004b304ff8b1e82bdff.
- 전용 브랜치: codex/fix-1-moderation-study-settlement (생성 완료).
- 시작 작업: 추적 파일 clean, 기존 미추적 docs/audit 두 파일 보존. 기존 FIX_PROGRESS.md 없음으로 새로 작성.

## FIX-01-A / 구현 조사 완료, 재현 준비

- moderation은 member→room 잠금 후 session.finish만 호출한다. 정상 finish는 같은 now로 종료하고 STUDYING의 양수 초 구간을 segment에 저장한다.
- 우선 PostgreSQL Testcontainers 통합 테스트를 추가해 STUDYING 강퇴/밴 후 segment 및 일/주/월 통계 누락을 재현한다. 성공적인 red 확인 전 운영 소스는 수정하지 않는다.
- 환경: JDK 21 설치 확인. PATH java는 오래된 Java 경로이므로 테스트 명령에서 JAVA_HOME/PATH를 프로세스 범위로 지정할 예정. Docker Linux engine pipe가 없어 실행 환경 확인 중.
- 다음: Docker 가용성 확보 → 통합 테스트 red → 최소 수정 → 관련/전체 회귀 → 결과 기록. 현재 테스트 통과 및 수정 완료 아님.

## FIX-01-B / PostgreSQL red 확인 및 최소 수정

- 재현: JDK21, gradlew.bat test --tests '*StudyRoomModerationSettlementIntegrationTest' --console=plain. PostgreSQL16 Testcontainers에서 6개 실행, STUDYING 강퇴·밴(30초/자정 경계120초) 4개 통계 assertion 실패, PAUSED 2개 통과. 실행 3m41s.
- 기존 moderation 트랜잭션 내부에서 상태/시작 시각 보존, now 1회 사용, finish 후 STUDYING 양수 초 segment 저장. member→room 잠금, API, AFTER_COMMIT 이벤트 그대로. 단위 테스트 mock 의존성 추가.
- 동일 테스트 green 실행 중. 다음은 롤백/동시 요청 보강 및 관련/전체 회귀. 커밋/push 없음.

## FIX-01-C / 재현 테스트 green, 전체 회귀 진행

- 수정 후 최초 6개 PostgreSQL 테스트 모두 통과(0 실패/오류/skip), 실행 3m28s. XML timestamp 2026-11-13T07:54:10.275Z. 최초 red 4건이 green으로 전환됨.
- 롤백 2개, 강퇴/밴과 pause/finish 동시 실행 4개를 추가했다. 첫 green 실행은 추가 코드 컴파일 전에 시작되어 6개만 포함했으므로 추가 6개는 아직 통과로 표시하지 않는다.
- 전체 backend gradlew.bat test 실행 중: docs/fixes/backend-regression.log (실행 세션 15626). 새 12개 테스트 및 기존 WebSocket rollback/회수 통합 테스트 포함 예정.
- frontend npm test: 159개 중156통과/3실패, 실패는 localhost 연결 EACCES. 진단 후 권한 허용 환경에서 전체 재실행 중(세션75535), docs/fixes/frontend-test.log.
- Git 변경: moderation 서비스, 기존 단위 테스트 mock, 새 PostgreSQL 통합 테스트, FIX_PROGRESS. 기존 감사 파일 두 개는 보존. CRLF를 고려한 git diff --check 통과. 커밋/push 없음.
- 재개 시 실행중 프로세스/최신 XML 및 로그를 확인하고 완료한 red/6개 green은 재실행하지 않는다. 전체 테스트 실패 시 원인과 #1 관련성을 구분하며 다른 발견 사항 수정 금지.

- 프론트엔드 전체 회귀 최종 결과: 권한 허용 실행에서 159/159 통과, 실패/오류/skip 없음. 이전 3건은 sandbox localhost EACCES이며 소스 수정 없이 해소. 로그 frontend-test.log 보존.

## FIX-01-D / 수정 및 전체 회귀 검증 완료 — 커밋 승인 대기

- 전체 backend: JDK21에서 `./gradlew.bat test --console=plain`, BUILD SUCCESSFUL, 11m34s. 최신 TEST-*.xml 합계 **564 tests / 0 failures / 0 errors / 0 skipped**.
- 신규 StudyRoomModerationSettlementIntegrationTest **12/12 통과**: STUDYING 강퇴/밴 통계 일치 2개, KST 자정 경계 2개, PAUSED 중복 segment 방지 2개, rollback 2개, pause/finish와 강퇴/밴 동시 요청 4개.
- 기존 관련 테스트도 모두 통과: ModerationServiceTest13, ModerationStompIntegrationTest14, AccessRevocationIntegrationTest4, StudySessionConcurrencyIntegrationTest5, StudySessionStatisticsIntegrationTest3 등 전체 실행에 포함. WebSocket 회수·rollback 시 연결 유지/이벤트 미발행과 기존 잠금/버전 동작 회귀 검증.
- 전체 frontend: `npm.cmd test`, **159/159 통과, 0 실패/취소/skipped**. 샌드박스 EACCES를 권한 허용 실행으로 해소했으며 frontend 소스는 수정하지 않았다.
- 결과 로그: docs/fixes/backend-regression.log, docs/fixes/frontend-test.log (기존 *.log ignore 적용). 상세 backend XML/HTML은 backend/build/test-results/test 및 backend/build/reports/tests/test/index.html. 이 산출물은 다음 실행에서 덮어쓸 수 있어 본 문서에 집계를 보존한다.
- 변경 파일: StudyRoomModerationService.java (정산 저장), StudyRoomModerationServiceTest.java (추가 의존성 mock), StudyRoomModerationSettlementIntegrationTest.java (신규12케이스), 본 문서. 기존 감사 문서 두 개는 변경하지 않았다.
- API/트랜잭션 경계/member→room 잠금/AFTER_COMMIT 회수 이벤트 유지. now 한 번으로 종료와 segment 끝을 일치시키고 양수 초만 저장한다. PAUSED는 기존 segment를 유지한다. 다른 발견 사항 수정 없음.
- 변경 위험/한계: 이미 과거에 누락된 데이터의 복구는 하지 않았다. 동시성 테스트는 이번 실행의 경합 시나리오 검증이지 모든 스케줄 증명은 아니다. 실제 운영 배포 검증은 별도다.
- 최종 diff 검사: CRLF를 고려한 `git -c core.whitespace=cr-at-eol diff --check` 통과. 브랜치 codex/fix-1-moderation-study-settlement, 기준 HEAD 그대로, commit/push 미실행.
- **다음 작업:** 사용자 변경 리뷰 및 커밋/push 승인 대기. 승인 전 커밋/push/다른 발견 수정 금지. 소스가 변하지 않았다면 완료한 재현/회귀 테스트를 반복하지 않는다. 후속 변경이 있으면 해당 범위 검증 후 집계를 갱신한다.


## FIX-01-E / 커밋·push 승인 수신 및 사전 검토

- 사용자 명시 승인: #1 파일만 커밋하고 현재 브랜치를 원격에 일반 push. #4는 이후 별도 브랜치에서 수정/테스트만 진행.
- 브랜치와 기준 HEAD 및 diff가 FIX-01-D와 일치. 기존 backend XML 564/0실패/0오류/0skip 및 frontend 로그159/159 확인. 소스 변경 없이 기존 검증 재사용.
- CRLF 파일의 줄 끝을 고려한 diff --check 통과. 감사 보고서 두 개는 미추적 상태로 보존하고 stage하지 않는다.
- 예정 커밋: fix(studyroom): persist study segments on member eviction. 명시한 소스/테스트3개와 본 문서만 포함.
