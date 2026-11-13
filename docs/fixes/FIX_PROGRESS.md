# Finding #1 / #4 수정 체크포인트

**현재 상태: FIX-04-I / #4 최종 리뷰 및 기존 검증 기록 확인 완료. 사용자 승인에 따라 7개 파일만 커밋·일반 Push 진행.**

최신 backend 결과는 FIX-04-H의 571/571 통과를 따른다. frontend는 FIX-01-D의 기존 159/159 결과를 재사용하며 이번에 재실행하지 않았다. 이전 단계와 실패 기록은 이력으로 보존한다.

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

## FIX-04-A / #1 push 완료, #4 분석 시작

- #1 commit: ba75ee4156c8468449d6bfce472cd9fccfd31180. origin/codex/fix-1-moderation-study-settlement에 일반 push 성공(new branch), upstream 설정 및 원격 추적 HEAD 일치 확인. 감사 문서는 커밋에 미포함.
- 현재 브랜치: codex/fix-4-sensitive-sql-logging, 시작 HEAD는 위 #1 커밋. 분기 직전 tracked clean, 미추적 감사 문서 두 개 보존.
- #4 기준: application.yml에 SQL DEBUG, bind TRACE, stat DEBUG, generate_statistics=true. 별도 profile/logback 설정 없음. Compose에 운영 profile 없음.
- 실제 실행 로그의 Hibernate ORM 7.4.5.Final, build.gradle Boot4.1.1 확인. 통계 수집 API를 사용하는 애플리케이션 코드는 검색에서 발견하지 못했다(공부 시간 통계 서비스와 Hibernate 내부 통계는 별개).
- 계획: 기본/prod SQL·bind·extract OFF, show_sql false, 내부 통계 수집은 명시적 local+sql-debug에서만 허용. prod와 debug 동시 활성화 시에도 debug 설정 제외. Compose prod 명시. 오류 로그는 유지.
- 관련 PostgreSQL 로그 캡처 테스트로 실제 회원/채팅/방 비밀번호 해시 저장 시 가상 값의 비노출과 로컬 디버그 양성 대조 검증 후 backend 전체 회귀 실행. frontend는 #1의159통과 기록만 재사용. #4 커밋/push 금지.

## FIX-04-B / 설정 수정 및 자동 검증 작성

- 변경: application.yml 안전 기본값, application-prod.yml 명시적 안전값, application-sql-debug.yml의 `local & sql-debug & !prod` 조건, Compose prod 활성화. SQL/bind/extract OFF, show-sql=false. Hibernate 내부 통계 수집은 로컬 진단에서만 활성화; format_sql 및 애플리케이션 오류 로깅은 유지.
- 실제 캐시의 hibernate-core-7.4.5.Final.jar를 javap로 읽어 JdbcBindingLogging.NAME=org.hibernate.orm.jdbc.bind, JdbcExtractingLogging.NAME=org.hibernate.orm.jdbc.extract 확인. Hibernate 문서 URL 조회 실패를 바이너리 상수 확인으로 보완. Boot4.1.1 공식 external-config 소스에서 profile 문서 및 외부 설정 우선순위 확인.
- 신규 SqlLoggingIntegrationTest: 실제 앱/PG 기동 7개 프로필 조합, 가상 회원정보/채팅/비밀번호 해시 DB 저장·조회 후 로그 비노출, 로컬 디버그 출력 양성 대조, 오류 스택 보존, 통계 수집 상태 확인.
- 운영 안내 docs/fixes/SQL_LOGGING.md 추가. 설정만으로 운영자가 외부 override한 로그 수준까지 금지한다고 주장하지 않으며 배포 시 override 확인 필요.
- 다음 명령: JDK21로 backend/gradlew.bat test --tests '*SqlLoggingIntegrationTest' --console=plain, 통과 후 전체 backend test. 아직 #4 테스트 통과 아님. #4 커밋/push 금지.

## FIX-04-C / 사용량 제한 후 복구

- 복구 브랜치 codex/fix-4-sensitive-sql-logging / HEAD ba75ee4156c8468449d6bfce472cd9fccfd31180. staged 변경 없음. #1의 소스/테스트3개와 FIX_PROGRESS가 커밋에 포함됨을 git show로 확인.
- git ls-remote 결과 origin의 refs/heads/codex/fix-1-moderation-study-settlement도 같은 해시. #1 커밋/push 재실행하지 않음.
- #4 설정3개, Compose, 통합 테스트1개, 운영 안내, 본 기록이 존재하고 계획과 일치. 기존 미추적 감사 문서 보존. diff 검사 통과.
- 이전 테스트 명령은 자동 승인 검토가 사용량 한도로 완료되지 않아 실행되지 않았다. 관련 로그 없음. 따라서 #4는 설정/테스트 작성 완료, 실행 검증 미완료에서 재개.
- 다음: JDK21 관련 테스트 → 성공 시 전체 backend test. frontend는 기존159통과 기록 사용(이번 재검증 주장 금지). #4 commit/push 금지.

## FIX-04-D / 관련 테스트 첫 실행 및 판정 보정

- 관련 테스트 최초 실행: 7개 모두 show_sql 속성 맵 assertion 실패(예상 문자열 false, 실제 null), 12m26s. 7개 앱 기동 및 SQL/bind/extract logger 활성화 상태 검사는 통과. 민감 값 저장/로그 검증은 해당 assertion 뒤여서 아직 미검증.
- Spring/Hibernate가 false 기본값을 속성 맵에 명시하지 않는 경우를 확인. 테스트를 SessionFactoryImplementor의 실제 SqlStatementLogger.isLogToStdout() 검사로 보정했다. 운영 설정이나 비노출 assertion을 완화하지 않았다.
- 다음: 보정된 관련 테스트 재실행 후 전체 backend 회귀. 최초 로그 fix-4-related.log 보존, 재실행은 fix-4-related-retry.log. #4 커밋/push 금지.
## FIX-04-E / 관련 PostgreSQL 검증 완료, 전체 회귀 시작

- JDK21 `./gradlew.bat test --tests '*SqlLoggingIntegrationTest' --console=plain`: BUILD SUCCESSFUL, 5m54s. XML timestamp 2026-11-13T13:17:47.785Z, 7 tests / 0 failures / 0 errors / 0 skipped.
- 기본/prod/local/sql-debug 단독 및 prod 혼합 순서2개에서 가상 OAuth 회원정보·채팅·비밀번호 해시 로그 비노출 확인. local,sql-debug에서 출력 양성 대조 확인. 7개 모두 앱 기동, stdout SQL 비활성화, 오류 로그/스택 보존 및 통계 수집 정책 검증.
- `docker compose config --quiet` 및 CRLF 고려 diff 검사 통과. 상세 로그 fix-4-related-retry.log. 원래 실패 기록도 보존.
- 다음 실행: JDK21 `./gradlew.bat test --console=plain` (전체 backend), 로그 docs/fixes/fix-4-regression.log. 아직 전체 회귀 완료 아님. frontend는 소스/API 변경 없어 FIX-01-D 159/159 기록만 재사용.
- 현재 branch codex/fix-4-sensitive-sql-logging, HEAD ba75ee4156c8468449d6bfce472cd9fccfd31180 그대로. #4 stage/commit/push 없음.
## FIX-04-F / 전체 회귀 실행 중 발견된 실패 (최종 결과 대기)

- 전체 backend 실행 세션 83707, 로그 docs/fixes/fix-4-regression.log. 시작 2026-11-13 22:24 KST. 테스트 JVM17864 실행 확인. 아직 완료/통과로 판단하지 않음.
- 현재 StudyRoomModerationStompIntegrationTest.bannedMember_newConnection_cannotSubscribeMembersTopic 1건 실패 보고: 테스트 close()의 session.disconnect(), 304행 MessageDeliveryException/IllegalStateException. 기존 테스트/서비스 수정 없음. 최종 XML 원인 메시지 확인 후 해당 테스트를 재검증할 예정.
- 중단 시 먼저 로그/프로세스 및 최신 XML timestamp를 확인하고 실행이 살아 있으면 중복 시작하지 않는다. 관련 SqlLoggingIntegrationTest 7개 단독 통과는 FIX-04-E에 보존됨.
## FIX-04-G / 전체 회귀 첫 결과 및 재검증

- JDK21 `./gradlew.bat test --console=plain`: 25m1s, 571 tests / 1 failure / 0 errors / 0 skipped (570 통과). 로그 fix-4-regression.log, 실패 stack fix-4-regression-failure.log.
- #4 SqlLoggingIntegrationTest 7/7 및 #1 ModerationSettlementIntegrationTest 12/12 통과.
- 유일한 실패: bannedMember_newConnection_cannotSubscribeMembersTopic의 finally close(), 304행. 원인 `The WebSocket session [13] has been closed and no method (apart from close()) may be called on a closed session`. 기존 catch는 번호 없는 `WebSocket session has been closed` 문자열만 무시하므로 종료 경합 예외가 전파됨. 로그 설정 기능 실패의 증거는 없고 기존 테스트 정리 경합으로 판단하되, 이번 범위 밖이므로 해당 코드 변경하지 않음.
- 스레드 덤프에서 테스트 종료 후 Spring/Hikari shutdown 진행 확인. 강제 종료 없음.
- 동일 소스로 전체 회귀 1회 재실행해 재현 여부/전체 통과 확인 예정. Gradle 직전 실패로 test 재실행됨. 로그 fix-4-regression-retry.log. 첫 실패 이력은 삭제하지 않음.
## FIX-04-H / 복구 작업 및 #4 검증 완료 (2026-11-13 KST)

- 현재 branch `codex/fix-4-sensitive-sql-logging`, HEAD `ba75ee4156c8468449d6bfce472cd9fccfd31180`. staged 변경 없음. #4 commit/push 실행하지 않음.
- #1: 위 해시의 커밋이 moderation 서비스/기존 단위 테스트/신규 정산 통합 테스트/FIX_PROGRESS 4개 파일만 포함함을 확인. `git ls-remote --heads origin codex/fix-1-moderation-study-settlement`가 동일 해시를 반환해 push 완료 확인. 중복 커밋/push 없음.
- #4 수정 완료: 기본/prod SQL·bind·extract 및 내부 통계 로그 OFF, show-sql=false. `local & sql-debug & !prod` 조건으로 가상 데이터 로컬 진단만 명시적 활성화. Compose prod 지정. 오류 로그/스택, API, DB 스키마, 기존 서비스/트랜잭션/잠금/WebSocket 로직 변경 없음.

### 실제 검증 결과

PowerShell에서 backend 디렉터리, 프로세스 범위로 다음 환경을 지정했다.

```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-21'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
./gradlew.bat test --tests '*SqlLoggingIntegrationTest' --console=plain
./gradlew.bat test --console=plain
```

- 관련 테스트: 판정 보정 후 7/7 통과, 5m54s (FIX-04-D/E). 기본/prod/local/sql-debug/혼합 7개 실제 앱+PostgreSQL 기동, 가상 회원정보·채팅·비밀번호 해시 저장/조회 및 로그 정책, 오류 스택 보존 확인.
- 전체 최초: 571 중570 통과/1실패, 25m1s. 기존 WebSocket 테스트의 이미 닫힌 세션 정리 경합. 상세는 FIX-04-G에 보존.
- **전체 재실행: 동일 소스에서 BUILD SUCCESSFUL, 17m8s. XML 합계 571 tests / 0 failures / 0 errors / 0 skipped.** 로그 `docs/fixes/fix-4-regression-retry.log`.
- 전체 재실행 포함: SqlLoggingIntegrationTest 7/7 (XML timestamp 2026-11-13T13:53:57.205Z), ModerationStompIntegrationTest 14/14 (13:51:39.736Z), ModerationSettlementIntegrationTest 12/12 (14:00:26.383Z).
- frontend는 소스/API 변경 없어 기존 FIX-01-D의159/159 통과 기록 사용. 이번 frontend 재검증 아님.
- `docker compose config --quiet` 통과. `git -c core.whitespace=cr-at-eol diff --check` 통과. 기존 CRLF 줄 끝을 고려한 검사이며 Git 설정 변경 없음.

### #4 변경 파일 (7개)

1. backend/src/main/resources/application.yml
2. backend/src/main/resources/application-prod.yml (신규)
3. backend/src/main/resources/application-sql-debug.yml (신규)
4. backend/src/test/java/com/notgae/backend/config/SqlLoggingIntegrationTest.java (신규)
5. docker-compose.yml
6. docs/fixes/SQL_LOGGING.md (신규)
7. docs/fixes/FIX_PROGRESS.md

기존 미추적 docs/audit/AUDIT_FINDINGS.md와 AUDIT_PROGRESS.md는 그대로 보존했고 stage/수정하지 않았다. 실행 로그/스레드 덤프는 기존 *.log ignore 대상이고 build XML/HTML은 빌드 산출물이다. 다른 발견 사항 수정 없음.

### 남은 사항 및 다음 재개 지점

- 이번 범위 구현/로컬 자동 검증은 완료. **#4 커밋·Push는 하지 않고 사용자 검토/별도 승인 대기. Finding #2를 자동 시작하지 않는다.**
- 실제 배포 환경변수/JVM/외부 로깅 override, 운영 로그 수집 설정 및 과거 민감 로그 보관 범위는 미검증. SQL_LOGGING.md의 배포 확인을 적용해야 한다. 모든 예외/SQL literal/DB 서버 로그를 자동 마스킹하는 기능은 아니다.
- 첫 전체 실행의 기존 WebSocket 테스트 정리 경합은 재실행에서 재현되지 않았으나 제거됐다고 보장하지 않는다. 이번 범위 밖으로 수정하지 않았으며 별도 테스트 안정화 검토 대상이다.
- 다음 세션은 먼저 아래 상태 확인만 수행한다. HEAD/검증 대상 소스가 그대로면 완료한 테스트를 이유 없이 반복하지 않는다. 승인 없는 commit/push/다른 결함 수정 금지.

```powershell
git status --short
git branch --show-current
git rev-parse HEAD
git diff --cached --name-only
git -c core.whitespace=cr-at-eol diff --check
Get-Content docs/fixes/FIX_PROGRESS.md -Tail 80
```

## FIX-04-I / 최종 리뷰 및 Git 확정 승인

- 사용자 명시 승인: #4 관련 7개 파일만 `fix(config): disable sensitive SQL logging by default`로 커밋하고 현재 브랜치를 일반 Push. #2 시작/다른 브랜치 병합 금지.
- 시작 branch codex/fix-4-sensitive-sql-logging, HEAD ba75ee4156c8468449d6bfce472cd9fccfd31180. staged 없음, 기존 감사 문서2개 미추적 상태 보존. 예상 밖 변경 없음.
- 7개 파일 최종 리뷰: 기본/prod SQL·bind·extract OFF 및 stdout SQL 비활성화, local+sql-debug 동시 opt-in과 !prod 조건, Compose prod 설정 확인. 테스트의 7개 프로필·실제 DB 가상 값 비노출·양성 대조·오류 스택 보존 검증 범위 확인. 커밋 차단 문제 없음.
- 기존 최신 XML 571 tests / 0 failures / 0 errors / 0 skipped, 포함된 SqlLoggingIntegrationTest 7/7 재확인. 단독 성공 로그5m54s 및 전체 재실행 성공 로그17m8s 확인. 리소스3개는 테스트 빌드 리소스와 SHA256 일치, 테스트 소스는 당시 컴파일/실행 이전 수정시각이며 이전 검증 소스와 동일. 소스 변경/불필요한 테스트 재실행 없음.
- CRLF 고려 diff --check 통과. 원격 refs/heads/codex/fix-4-sensitive-sql-logging 조회 결과 없음. 강제 Push 없이 새 브랜치 Push 예정. 활성 Git hook 파일 없음.
- **미해결 테스트 안정화 항목 WS-CLEANUP-01:** FIX-04-G의 기존 WebSocket session 종료 정리 경합. 동일 소스 재실행은 통과했으나 원인 제거한 것이 아님. 별도 검토 대상으로 보존하고 이번에 수정하지 않음.
- 운영 환경 override 및 과거 민감 로그 보관 범위 미검증 상태 유지. 승인 범위 밖 작업 없음.
- 다음: 7개 명시 stage → staged 파일/공백 검사 → 승인 메시지 commit → 일반 Push → 원격 해시 확인. 실제 커밋 해시/Push 결과는 후속 체크포인트에 기록하며 그 기록이 미커밋이면 최종 보고에 명시한다.
