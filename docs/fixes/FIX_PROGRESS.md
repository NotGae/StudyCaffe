# Finding #1 / #4 수정 체크포인트

**현재 상태: FIX-02-I / #2 최종 리뷰·9개 파일 커밋·일반 Push 및 원격 해시 일치 확인 완료. 본 최종 기록은 후속 미커밋 문서 변경.**

최신 backend 결과는 FIX-02-G의 591/591 통과를 따른다. frontend는 FIX-01-D의 기존 159/159 결과를 재사용하며 이번에 재실행하지 않았다. 이전 단계와 실패 기록은 이력으로 보존한다.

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

## FIX-04-J / Git 확정 완료 (2026-11-13 KST)

- 커밋: `98298353aa459c24e2d8ca1cd2cff67e51779cce`
- 메시지: `fix(config): disable sensitive SQL logging by default`
- branch: `codex/fix-4-sensitive-sql-logging`. FIX-04-H 목록의 정확히7개 파일만 포함. 감사 문서 미포함. FIX-04-I 사전 검토 기록은 커밋에 포함됨.
- `git push --set-upstream origin codex/fix-4-sensitive-sql-logging` 성공(new branch). force/다른 브랜치 병합 없음.
- 후속 `git ls-remote --heads origin codex/fix-4-sensitive-sql-logging` 결과 동일 커밋 해시. HEAD와 원격 추적 브랜치 차이 `0 0` 확인. 이 문서 후속 기록 직전 tracked clean, 기존 미추적 docs/audit 보존.
- 검증은 FIX-04-I에서 재확인한 backend571/571, 관련7/7 기록 재사용. 소스 변경 및 테스트 재실행 없음. frontend159/159도 기존 기록이며 새 검증 아님.
- WS-CLEANUP-01은 미해결 별도 테스트 안정화 항목으로 유지. 운영 외부 override/수집 설정/과거 민감 로그 보관 범위는 운영 검증 필요.
- **본 FIX-04-J 및 문서 상단 상태 갱신은 커밋 이후 작성하여 원격 커밋에 포함되지 않은 후속 문서 변경이다.** 추가 커밋/Push하지 않았으며 다음 세션에서 보존한다.
- 다음: 사용자 PR/배포 검토 및 운영 설정 확인. PR 자동 생성/병합 또는 Finding #2 시작은 하지 않음. 재개 시 git status, branch/HEAD와 이 기록을 먼저 확인하고 이미 완료한 commit/push/test를 반복하지 않는다.

## GIT-REVIEW-01 / Finding #1·#4 PR 분리 절차 검토 (2026-11-14 KST)

- 범위: 분석/읽기 전용 GitHub 조회 및 이 체크포인트 추가만 승인. PR 생성/수정/병합, stage/commit/push/fetch/브랜치 변경/삭제 없음. FIX-04-J 후속 문서 변경과 미추적 감사 문서2개 보존.
- 로컬 branch codex/fix-4-sensitive-sql-logging, HEAD98298353aa459c24e2d8ca1cd2cff67e51779cce. staged 없음. 추적 변경은 FIX_PROGRESS.md뿐. 로컬 main 및 origin/main은90c8c0d로 오래된 참조이며 최신 원격 상태로 취급하지 않음.
- GitHub API와 ls-remote: 원격 main4de8e828bda2d47fa3491a1e39c182fa2ced78a7, #1 branch ba75ee4156c8468449d6bfce472cd9fccfd31180, #4 branch98298353aa459c24e2d8ca1cd2cff67e51779cce. main은 기존 기능통합 PR #1의 merge commit이며 parents90c8c0d/897f9a0. 원격main과 감사 기준897f9a0의 tree SHA 모두6689205146c6b710888475b5f4b855291a6710eb로 동일.
- **사용자 설명과 불일치:** 전체 PR(state=all, per_page=100) 조회에 기존 기능통합 PR #1만 존재(merged_at2026-11-10T12:15:29Z). 두 수정 head별 PR 조회도 각각0개. 따라서 Finding #1 PR과 Finding #4 PR 모두 현재 이 저장소에서는 확인되지 않음. Finding 번호와 GitHub PR 번호는 별개다. 사용자에게 보고 있는 #4 URL을 요청함. 다른 저장소/비교 미리보기인지 URL 없이 단정하지 않음.
- 원격 main...#1 비교: 공통조상897f9a0, ahead1/behind1, ba75ee4 1커밋/4파일. main...#4: 같은 조상, ahead2/behind1, ba75ee4+9829835 2커밋/10파일. #4가 #1 위에서 분기해 생긴 정상 ancestry이며 동일 수정이 두 번 적용됐다는 의미가 아님.
- ba75ee4...9829835 원격 비교: #4 1커밋/7파일 정확히 일치. 무관한 Finding 수정/감사 문서 없음. 두 수정의 공통 파일은 FIX_PROGRESS.md이고, #4 변경은 기록 누적이며 #1 재수정이 아님.
- 기존 검증: #1 backend 성공 로그11m34s 및 당시 FIX-01-D564/564 기록 확인(그때 XML은 후속 실행으로 덮였으므로 현재 XML을 #1 전용564 증거로 오인하지 않음). frontend 로그159pass/0fail 확인. #4 관련 성공 로그5m54s, 전체 성공17m8s 및 최신 XML571/0실패/0오류/0skip 재확인. 소스 변경 없고 테스트 재실행하지 않음.

### 권장 절차 (이번에는 실행하지 않음)

1. 먼저 Finding #1 PR을 base=main, head=codex/fix-1-moderation-study-settlement로 생성. 현재 비교가 ba75ee4 1커밋/4파일인지 확인. 이미 별도 URL의 PR이 있다면 중복 생성하지 말고 URL부터 확인.
2. #1을 Create a merge commit으로 병합. 저장소 merge/squash/rebase 옵션은 모두 허용으로 조회됨. main protected=false. rulesets 조회는 private repository 요금제 제한403으로 전체 정책을 확인하지 못했으므로 실제 UI의 필수 조건을 따른다.
3. #1 병합 후 Finding #4를 base=main, head=codex/fix-4-sensitive-sql-logging로 다시 비교. ba75ee4가 main의 조상이 되므로 공통조상이 올라가 #4 1커밋/7파일만 남아야 한다. 이 상태를 확인해 #4 PR 생성/검토 후 Merge commit으로 병합한다. #4 PR이 이미 존재하는 URL이 확인되면 닫거나 재생성하지 말고 같은 PR의 base/head와 갱신된 diff를 확인한다.
4. #1 병합 전 #4만 미리 리뷰하려면 임시 base를 #1 브랜치로 하는 stacked PR이 가능하나, 그 base로 #4를 병합하지 말고 #1→main 병합 이후 base=main으로 변경해야 한다. 현재 권장은 #1 병합 후 #4 PR을 처리하는 단순 순서.

### 병합 방식과 대안

- Merge commit: 기존ba75ee4/9829835 SHA와 ancestry 유지. #1 먼저 병합하면 #4의 중복 표시가 자연히 사라짐. 현재 목표에 가장 안전하며 브랜치 재작성 불필요.
- Squash merge: #1의 내용이 새SHA로 main에 들어가 원본ba75ee4는 조상이 되지 않음. #4의 commit 목록/3-dot diff에 #1이 계속 남을 수 있음. 내용이 실제 두 번 적용된다는 뜻과 구별해야 함.
- GitHub Rebase merge: 원본 커밋 정보/SHA를 새로 쓰므로 이 구조에서는 squash와 마찬가지로 후속 #4 ancestry 정리가 필요할 수 있음.
- #1이 이미 squash/rebase됐다면 권장 대안은 최신main에서 별도 #4-clean 브랜치를 만들고 **9829835만** cherry-pick한 후 diff/기록을 검증하는 것. 원본브랜치/PR은 즉시 삭제·폐쇄하지 않음. GitHub 기존 PR의 head 브랜치를 다른 이름으로 교체할 수 없으므로 새 PR/기존 PR 정리는 별도 승인이 필요. 필요 검증은 실제 충돌/소스 변경 범위에 따라 결정.
- 기존 PR을 유지하고 force 없이 main을 #4에 merge하는 대안은 파일 diff를 #4로 줄일 수 있으나 원본#1 커밋이 목록에 남을 수 있어 '커밋까지 깔끔한 분리'에는 덜 적합. 기존 #4를 rebase하면 이미 push된 이력 재작성/force가 필요하므로 이번 제한에서 제외. 어떠한 재정리 명령도 실행하지 않음.
- 공식 참고: https://docs.github.com/en/pull-requests/reference/pull-request-merges (merge의 이력 보존, squash 이후 기존 커밋 재등장, GitHub rebase의 새SHA 생성).

### 문서와 다음 개발 기준선

- FIX-04-J 및 본 기록은 미커밋 상태로 안전하게 유지. 장기 보존을 위해 두 수정 병합 후 최신main에서 별도 docs 브랜치/문서 커밋으로 반영하는 방안 권장(승인 필요). #4 병합 전 그 브랜치에 문서 전용 추가 커밋을 넣는 선택지도 있으나 이번에는 수행하지 않음. 파일을 통째로 덮어쓰지 말고 최신main의 기록과 대조해 미반영 부분만 반영.
- WS-CLEANUP-01과 운영 logging override/과거 민감 로그 보관 검증은 미해결로 유지.
- Finding #2는 두 PR이 기본브랜치에 반영된 최신 origin/main을 기준으로 별도 브랜치를 만드는 것이 기준. Merge commit 방식이면 ba75ee4와9829835가 모두 조상인지 확인한다. 로컬 오래된main 또는 미병합#4 HEAD를 새 기준으로 사용하지 않는다. 작업 전 미커밋 문서 보존/처리, 승인된 fetch 및 fast-forward 동기화 후 시작. 이번에는 #2 시작하지 않음.
- 다음 세션: git status와 본 기록, 사용자 제공 PR URL, 최신 원격/API 상태를 먼저 재조회. 시간에 따라 PR 존재/병합 상태가 바뀔 수 있으므로 이 조회를 영구 상태로 취급하지 않는다.

## FIX-02-A / 기준선 확인 및 재현 준비 (2026-11-14 KST)

- fetch 완료: origin/main aee394a68817ece485bba19ee0cd1ea4ec1b4e95. PR #2(#1), PR #3(#4) merge commit과 ba75ee4/9829835 조상 관계 확인. 기존HEAD9829835와 파일 tree 차이 없음.
- codex/fix-2-websocket-session-revocation을 최신origin/main에서 생성(no-track). 미커밋 FIX-04-J/GIT-REVIEW-01 파일 해시가 전환 전후 동일함을 확인. 감사 미추적 문서 보존. 별도worktree 불필요.
- 원인: /ws는 HTTP 인증을 확인하지만 HTTP 세션 lifecycle과 WS registry 연결 없음. 기존registry는 memberId 단위, StompInboundGuard는 handshake Authentication/방 소속만 검사. 로그아웃은 SecurityContextLogoutHandler가 HTTP session invalidate, listener는 STOMP 연결/종료 로그만 기록.
- 계획: 실제 HTTP session+STOMP 및 PostgreSQL/Redis 재현부터 실행. HTTP session attribute의 binding lifecycle을 이용한 세션별 상태로 logout/실제expiry/늦은연결 등록 경합을 제어하는 최소 구조 검토. 회원 단위 AFTER_COMMIT 강퇴/밴/탈퇴 회수는 보존. CSRF(#3) 및 WS-CLEANUP-01 별도 결함 수정 금지.
- 현재 production 수정 없음, 테스트 아직 미실행. 다음: 재현 테스트 작성→RED→최소구현→GREEN/경합 테스트→기존관련/전체회귀. commit/push 금지.

- FIX-02-A 환경 진단: 최초 fix-2-red.log는 initializationError 1건으로 실제 시나리오 미실행(2m10s). Docker Linux engine pipe 없음 및 PATH 따옴표 항목으로 Testcontainers InvalidPathException. 결함 RED로 세지 않음. Docker 시작, 프로세스 PATH 정리 후 재실행 예정. OS 영구환경/소스 설정 변경 없음.
- 실제 캐시 버전: Spring Boot4.1.1, Security7.1.1, Framework websocket7.0.9, Tomcat11.0.24. HttpSessionBindingListener의 invalidate/timeout unbind 계약은 Tomcat Servlet6.1 API 문서로 확인. 운영 HTTPsession객체를 request 범위 밖에서 읽지 않고 별도 bound state만 WS에 전달할 계획.

## FIX-02-B / 최초 실제 네트워크 결과 — 일반 시나리오 미재현

- Docker 시작+프로세스 PATH 따옴표 제거 후 `gradlew.bat test --tests '*HttpSessionWebSocketRevocationIntegrationTest' --console=plain`: 수정 전3/3 통과, 4m43s, XML2026-11-14T07:47:11.363Z. PostgreSQL+Redis 실제 사용. 로그 fix-2-red-retry.log. 이 결과를 RED라고 하지 않음.
- 기존 연결 logout 회수/수신·DB쓰기 차단, 두 탭 회수 및 동일계정 다른HTTPsession 유지, Tomcat 실제 유휴expiry가 모두 통과. 현재 Tomcat의 세션 연결 회수 동작이 존재하므로 감사 정적 주장을 그대로 운영 결함 재현으로 취급하지 않음. 원본 감사 기록은 보존.
- production 수정 없이 Security 통과→upgrade 사이 latch를 두고 실제 session invalidate/logout을 수행하는 경합 테스트2개 추가. 명시적 invalidate 경합은 자연expiry와 구분. 다음 경합만 실행해 재현 여부 확인. 실패 재현 없이 불필요한 production 구조를 추가하지 않음.

## FIX-02-C / 세션 종료·handshake 경합 RED 확인

- `gradlew.bat test --tests '*HttpSessionWebSocketRevocationIntegrationTest.*BetweenAuthenticationAndUpgrade*' --console=plain`: 2개 중1통과/1실패, 5m24s. 로그 fix-2-race-red.log.
- 재현: Security 통과 후 실제 upgrade 직전 latch 대기→별도 HTTP 요청에서 실제session.invalidate→release. invalidationBetweenAuthenticationAndUpgradeCannotLeaveLiveConnection에서 STOMP 연결이 살아 있어 assertClosed 12초 조건 실패. logout 경합은통과. 명시적invalidate 경합을 자연expiry 재현으로 부풀리지 않음.
- Tomcat11.0.24 WsServerContainer 소스에서 이미등록된 인증HTTPsession 연결의 자동close 확인. 따라서 일반 logout/expiry 미연계라는 기존 정적설명은 현재 환경에서는 과도하며, 실제 확인된 문제는 만료/무효화와 늦은handshake 경합.
- 수정방향: HTTPsession bound state+handshake 검증+연결 등록/회수 직렬화, STOMP preSend 및 executor 진입 재검증. 기존회원별 회수/DB/API/CSRF 유지. 다음 구현 후3개기본+2개경합 GREEN 및 경합/중복/정리 단위 검증 보강. 커밋/push 없음.

## FIX-02-D / 최소 구현·보강 테스트 작성 및 사용량 중단 복구

- 브랜치 codex/fix-2-websocket-session-revocation / HEAD aee394a68817ece485bba19ee0cd1ea4ec1b4e95 유지. 이전 사용량 제한으로 GREEN 실행 승인 검토가 실패하여 명령 미실행. 사용자 재개 지시 후 파일/Git 상태 확인, GREEN 실행 시작(세션54456, 로그 fix-2-green.log).
- production: HttpSessionWebSocketState(HTTPsession attribute binding lifecycle, 탭별 socket 등록과 revoke 직렬화, lock 밖 close, 중복종료 no-op), HttpSessionWebSocketHandshakeInterceptor(세션 없는/종료된 handshake401), WebSocketConfig(기존회원registry 보존+상태 연결/정리), StompInboundGuard(preSend 및 executor beforeHandle 활성세션 재검증).
- tests: 네트워크5개, state경합/중복/정리/close실패7개, handshake2개 신규. 기존 StompInboundGuardTest는 활성세션 fixture 보강+종료/queued frame/missing state/cleanup4개 추가. 기존 assertion 삭제/완화 없음.
- 실행명령: JDK21 및 프로세스 PATH 따옴표 제거 후 `./gradlew.bat test --tests '*HttpSessionWebSocket*' --tests '*StompInboundGuardTest' --console=plain`. 아직 GREEN 확인 전. 다음 결과확인→필요한 #2 보정→기존관련 및 전체회귀. 자동commit/push/PR금지. #3 및 WS-CLEANUP-01 수정 없음.

## FIX-02-E / 첫 GREEN 및 기존 관련 회귀 준비

- `./gradlew.bat test --tests '*HttpSessionWebSocket*' --tests '*StompInboundGuardTest' --console=plain`: BUILD SUCCESSFUL3m40s, 34 tests / 0 failures / 0 errors / 0 skipped. 네트워크5, 기존+신규guard20, handshake2, state7. RED의 invalidate/authentication→upgrade 경합 GREEN 확인. 로그 fix-2-green.log.
- 이후 실제 handshake attribute capture 후 registry 등록 지점에 test spy latch를 둔 logout/invalidate2개 추가(아직 미검증). 단순timeout을 안전거절로 오인하지 않도록 경합 assertion 보강. 기존 다른HTTPsession 살아있는 케이스에 중복logout 요청 추가. test cleanup은 실제HTTPlogout 사용.
- 다음: `./gradlew.bat test --tests '*realtime*' --console=plain`로 새 네트워크7개와 기존회수/권한/채팅/온라인상태 등을 검증 후 전체backend. PostgreSQL/Redis는 새네트워크 테스트에서 실제컨테이너 사용. source변경은 FIX-02-D와동일. commit/push없음.

- #2 설계/한계: HttpSession 객체 자체나 세션ID 전역 tombstone을 WS에 보관하지 않고 HTTPsession별 bound state만 공유. 정상disconnect/실패등록에서 정리, invalidation은 먼저active=false/등록목록clear 후 lock 밖에서close. 다른 HTTPsession은 다른state. 기존 memberId registry 및 AFTER_COMMIT 회수는 그대로.
- preSend 후 executor 대기 중 종료된 CONNECT/SEND/SUBSCRIBE는 beforeHandle에서 재검증. 종료 전에 이미 handler에 진입한 요청/DB트랜잭션을 취소·롤백하는 설계는 아님(기존트랜잭션 경계/잠금순서 유지). 이미 전송된 네트워크 데이터의 소급회수는 불가능.
- 현재 단일 JVM/컨테이너 HTTPsession 환경을 대상으로 함. Spring Session Redis/다중서버/세션 passivation으로 운영구조가 바뀌면 lifecycle 전달을 재검증해야 함. Redis는 기존캐시/제한기이며 새로운세션저장소를 도입하지 않음. 실제OAuth제공자 로그인 대신 테스트전용endpoint가 실제컨테이너session에 동일Authentication을 저장하며 운영endpoint 추가 없음.

## FIX-02-F / 기존 관련 회귀 GREEN, 전체 backend 시작

- `./gradlew.bat test --tests '*realtime*' --console=plain`: BUILD SUCCESSFUL4m38s, 133 tests / 0 failures / 0 errors / 0 skipped. 로그 fix-2-related.log.
- 포함: 신규 HttpSessionWebSocketRevocationIntegrationTest7/7 (XML2026-11-14T10:31:45.902Z), state7/7, handshake2/2, StompInboundGuard20/20. 기존 ModerationStomp14/14, AccessRevocation4/4, StompNetwork25/25 및 기타realtime 모두통과.
- 실제 PostgreSQL/Redis, HTTPlogout, 다중탭/다른HTTPsession 유지, 자연유휴expiry, 인증→upgrade 및 attribute capture→늦은등록 경합 통과. 통제invalidate와 자연expiry 구분 유지. WS-CLEANUP-01 이번에미재현이지만 미해결항목 유지.
- 다음: 동일소스 JDK21 `./gradlew.bat test --console=plain`, 로그 docs/fixes/fix-2-regression.log. 전체회귀는 아직미완료. frontend/API계약변경없어 frontend재실행예정없음. 원격/commit/HEAD변경없음.

## FIX-02-G / 수정·전체 회귀 완료 (2026-11-14 KST)

### 최종 Git 상태

- branch `codex/fix-2-websocket-session-revocation`, HEAD `aee394a68817ece485bba19ee0cd1ea4ec1b4e95` (#1/#4 merge된 기준선) 유지.
- stage/commit/push/PR 생성·병합 없음. 이전 FIX-04-J/GIT-REVIEW-01 미커밋 기록을 그대로 누적 보존. 기존 docs/audit 두 미추적 파일 수정·삭제 없음.
- 최종 `git -c core.whitespace=cr-at-eol diff --check` 통과. 기존 테스트 삭제/assertion 약화 없음. source/test8개 + 본 문서 총9개가 #2 변경 목록.

### 원인·수정 및 감사 설명 보완

- 일반 logout/다중탭/자연expiry는 수정 전 Tomcat11.0.24에서 이미 통과했다(FIX-02-B). 감사의 정적 'HTTPsession 회수 연계 부재'를 현재 컨테이너의 모든 연결에 대한 확정 누락으로 확대하지 않는다.
- 실제 RED는 인증을 통과한 요청을 upgrade 전에 멈춘 뒤 HTTPsession을 invalidate했을 때, stale Authentication으로 늦게 생성된 STOMP 연결이 살아남는 경합이다. HTTPsession이 이미 없어 Tomcat의 기존 세션별 등록/종료 목록으로 회수되지 않는 경로를 확인했다.
- handshake는 기존 HTTPsession만 사용하며 없거나 종료됐으면401. session attribute에 HttpSessionWebSocketState를 묶고 WS에 같은 상태를 전달해 invalidate/timeout의 unbind 통지를 받는다. 등록과 종료표시/목록clear를 세션별로 직렬화하고 소켓close는 lock 밖에서 수행한다. 정상종료/실패등록 정리, 중복통지 no-op, 한close실패가 다른tab정리를 막지 않는 동작을 검증했다.
- 이미 상태를 받은 handshake의 늦은등록도 닫고, preSend와 executor beforeHandle에서 종료된 CONNECT/STOMP/SEND/SUBSCRIBE를 거부한다. DISCONNECT/UNSUBSCRIBE 정리는 허용한다.
- 기존 memberId 기반 registry, AFTER_COMMIT 강퇴·밴·탈퇴·방 폐쇄 회수, 방 소속/상태 검사, 서비스 트랜잭션/잠금순서 유지. DB/Redis 구조·의존성·SecurityConfig/CSRF·OAuth설정 변경 없음.
- 근거: Tomcat11.0.24 WsServerContainer.registerSession/closeAuthenticatedSession 및 WsHttpUpgradeHandler.init의 onOpen 후 registerSession 순서 확인. https://raw.githubusercontent.com/apache/tomcat/11.0.24/java/org/apache/tomcat/websocket/server/WsServerContainer.java / https://raw.githubusercontent.com/apache/tomcat/11.0.24/java/org/apache/tomcat/websocket/server/WsHttpUpgradeHandler.java

### 실제 검증 결과

- 환경초기화 실패1건은 결함RED가 아니며 FIX-02-A에 보존. Docker Desktop 기동 및 테스트 프로세스 PATH 따옴표 제거로 해소. OS 영구환경 변경 없음.
- 수정전 일반 네트워크3/3 통과, 제어경합2개 중1실패/1통과로 실제RED 확보. 최초GREEN34/34 통과(3m40s). 기존realtime 관련133/133 통과(4m38s).
- **전체 backend `./gradlew.bat test --console=plain`: BUILD SUCCESSFUL12m14s, XML 합계591 tests / 0 failures / 0 errors / 0 skipped.** 로그 `docs/fixes/fix-2-regression.log`.
- 전체에 포함: 신규 HTTPsession 실제네트워크7/7 (XML2026-11-14T10:39:25.199Z), lifecycle/state7/7, handshake2/2, guard20/20(기존16+신규4). 신규검증은 총20개 증가. 기존 ModerationStomp14/14, AccessRevocation4/4, ModerationSettlement12/12 등 모두통과.
- 신규 네트워크는 실제 PostgreSQL16/Redis7 컨테이너, HTTP JSESSIONID, 실제 /api/logout 및 STOMP 프레임/DB조회 사용. 캐시/Redis를 mock으로 대체하지 않음.
- frontend 변경이 없어 새 실행 없음. 기존159/159 기록만 재사용. REST endpoint/STOMP destination/DTO/메시지 형식/프론트 요청 계약 변경 없음. 무효한session의handshake는401로차단.
- WS-CLEANUP-01 이번 관련/전체 실행에 미재현. 별도미해결 안정화항목 유지하며 수정했다고 주장하지 않음.

| 요청 시나리오 | 실제 확인 범위 |
|---|---|
| logout 기존연결 회수 | 실제HTTPlogout 후 연결종료, 구독수신없음, 종료연결send거절 및 해당room DB기록없음 |
| 동일session 여러tab | 두STOMP연결 모두회수 |
| 동일계정 다른HTTPsession | 다른session 연결·구독수신 유지 |
| 실제session만료 | timeout2초 지정 후 추가HTTP요청/invalidate/가짜이벤트 없이 Tomcat 유휴만료로 종료; 이후재접속거절 |
| logout/handshake 경합 | 인증직후와 상태복사후 늦은등록 두위치 latch 제어 |
| 만료/무효화 경합 | 실제invalidate로 제어한 경합 + 별도의 실제유휴만료 검사. 둘을동일시하지않음 |
| 종료후SEND/SUBSCRIBE | 네트워크연결종료 및 guard단위에서 인증잔존/queued frame의 executor 재검증 |
| 기존방권한회수 | 기존강퇴/밴/탈퇴/방폐쇄 및rollback관련테스트 통과 |
| 중복종료 | 실제중복logout + state중복unbind 단위검사 |
| 정리/등록경합 | 30회 동시등록/invalidate 단위경합 및 다른스레드unregister 콜백이 close lock에 막히지 않음 |

### 변경 파일

1. backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java
2. backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java
3. backend/src/main/java/com/notgae/backend/realtime/session/HttpSessionWebSocketHandshakeInterceptor.java (신규)
4. backend/src/main/java/com/notgae/backend/realtime/session/HttpSessionWebSocketState.java (신규)
5. backend/src/test/java/com/notgae/backend/realtime/HttpSessionWebSocketRevocationIntegrationTest.java (신규)
6. backend/src/test/java/com/notgae/backend/realtime/security/StompInboundGuardTest.java
7. backend/src/test/java/com/notgae/backend/realtime/session/HttpSessionWebSocketHandshakeInterceptorTest.java (신규)
8. backend/src/test/java/com/notgae/backend/realtime/session/HttpSessionWebSocketStateTest.java (신규)
9. docs/fixes/FIX_PROGRESS.md (이전 미커밋 기록 포함)

### 남은 위험·다음 재개 지점

- 구현/요청된 로컬검증 완료. 다음은 사용자 리뷰 및 명시적 커밋/Push 승인. 승인 전 실행하지 않음. Finding #3/다른결함 시작 금지.
- 외부OAuth 제공자 로그인 자체/실제운영 프록시·세션timeout·브라우저 조합·다중인스턴스는 검증하지 않았다. 테스트는 실제컨테이너HTTPsession에 test-only경로로 인증을설정한다. 운영점검시 로그아웃/자연expiry/다른기기정상연결유지를 확인한다.
- 종료전에 이미실행중인 메시지/DB작업을소급취소하지 않는다. 모든스케줄의동시성증명은 아니며 테스트의제어지점에대한검증이다. Spring Session Redis나세션복제구조로바꾸면 lifecycle전달을다시검토해야 한다.
- #4 운영로그override/과거로그보관검증, WS-CLEANUP-01 미해결상태유지.
- 재개: `git status --short`, `git branch --show-current`, `git rev-parse HEAD`, 본문서 FIX-02-G와 diff 및 아래 SHA256 대조. source/test가동일하면 완료한테스트를이유없이반복하지않는다. build XML은향후실행으로덮일수있어집계를본기록에보존했다.

검증 당시 source/test SHA256:
- backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java: E93FA945B0CB6557EC3B75D072073276F8C3F2C41D48E7985099238D771DCA10
- backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java: D7BE75048DC5427FF91DDA076E93A99033FF48C1AFF8473D709384F9E07DA95E
- backend/src/main/java/com/notgae/backend/realtime/session/HttpSessionWebSocketHandshakeInterceptor.java: 5D9598DDAC034D163873D5F157F8E025BFF42CDD5181F3B946A8A1B1668AC1F3
- backend/src/main/java/com/notgae/backend/realtime/session/HttpSessionWebSocketState.java: BF5FC22BBC27177CE28630B3E64C54A5E3D857D23184B9C4E1429BB79A67BD21
- backend/src/test/java/com/notgae/backend/realtime/HttpSessionWebSocketRevocationIntegrationTest.java: 42AFEEC1D752AD1882FF103F2A5537E3757C6C60A5028F66E7ECA9F4E3B97523
- backend/src/test/java/com/notgae/backend/realtime/security/StompInboundGuardTest.java: 149CE3392EC52ED861DD80350E21FC97F721D7D44BD42742343D3E8BD6C7DDDC
- backend/src/test/java/com/notgae/backend/realtime/session/HttpSessionWebSocketHandshakeInterceptorTest.java: 31B49A033EAFA55FAF014372CBCF7FCB46F3B449F0FEE9370474C70968D39EA6
- backend/src/test/java/com/notgae/backend/realtime/session/HttpSessionWebSocketStateTest.java: 488629503170326CA5F4D82A370E398A0F84AA768881C13408985C5786171CEC

## FIX-02-H / 최종 리뷰 및 Git 확정 승인 (2026-11-15 KST)

- 시작 branch codex/fix-2-websocket-session-revocation, HEAD aee394a68817ece485bba19ee0cd1ea4ec1b4e95, staged 없음. 예상한 source/test8개+FIX_PROGRESS 변경만 확인. 미추적 감사문서2개 보존.
- 사용자 명시 승인: 지정9개만 `fix(security): revoke websocket sessions after HTTP session termination`으로 커밋·현재 브랜치 일반Push. Force/PR/merge/다른Finding 개발 금지.
- 리뷰: session별 상태객체로 다른HTTPsession 격리, 동일모니터 내 register와 종료표시/clear 직렬화, 늦은register close, 중복종료 no-op 확인. close는 모니터 밖이므로 callback unregister와 상호대기하지 않음. getOrCreate의 세션잠금과 상태잠금을 역순으로 획득하는 운영경로 없음.
- 정리: 정상close/등록실패 시 기존회원registry와 session state에서 제거. 종료시 state 목록clear로 소켓참조 해제. 살아있는HTTPsession의 빈state는 session 수명까지 유지되며 전역tombstone 누적 없음. close IOException/IllegalStateException은 로그 후 다른tab정리를 계속하고 active=false 유지. 물리transport close 실패의 강제종료/재시도 보장이나 이미전송된데이터 회수까지 검증한 것은 아님.
- guard의 CONNECT/STOMP/SEND/SUBSCRIBE 인증·활성session 확인 및 executor 재검증, 기존 방권한조회 유지. DISCONNECT/UNSUBSCRIBE 정리 허용. 기존 memberId AFTER_COMMIT 회수, #1정산/#4로깅 변경 유지(두원본커밋이HEAD조상이며 해당운영파일 추가변경없음).
- 테스트 assertion 범위: 기존네트워크 연결종료·구독수신부재·종료클라이언트send거절/DB부재, 실제idleexpiry와 통제invalidate 구분, 두handshake 경합, 상태/guard단위 검증 확인. 종료client의send거절을 서버가이미수신한진행중트랜잭션 취소 증거로 해석하지 않음. 실제OAuth 제공자 흐름·모든스케줄 증명 아님. 기존기록 한계 유지. 차단문제 발견없음, 코드수정없음.
- FIX-02-G SHA2568/8 일치. 최신XML591 tests/0failures/0errors/0skipped, 전체성공12m14s 및 관련성공4m38s 로그 확인. 관련133/133 집계는 FIX-02-F 기록 재사용(당시XML은전체실행으로대체됨). 신규20개와frontend무변경 확인. 불필요한테스트 재실행없음.
- diff --check(CRLF 고려) 통과. 활성Git hook없음. 원격전용브랜치 ls-remote 결과없음으로 신규 일반Push 예정.
- staged에 포함할 문서이력: 기존미커밋 FIX-04-J, GIT-REVIEW-01, FIX-02-A~G 및 본H. 역사기록의 당시미완료/승인대기표현을 삭제하지 않고 최신체크포인트로 구분한다. 감사문서는stage하지 않음.
- 남은사항: WS-CLEANUP-01, 운영OAuth/프록시/세션timeout/다중인스턴스, #4로그override/과거로그보관 검증 유지. 다음개발은 #2 PR 검토·병합 후 최신origin/main을 기준으로 별도승인하에 진행하며 이번에 #3 시작하지 않음.
- 다음: 명시stage→staged9파일확인→승인메시지commit→일반Push→원격hash대조. 실제결과는 후속기록으로남기고 미커밋이면명시한다.

## FIX-02-I / 커밋·Push 확정 완료 (2026-11-15 KST)

- 커밋 `d9b908ba1c082a5c29261a96f6fdad29e5263c30`
- 메시지 `fix(security): revoke websocket sessions after HTTP session termination`
- branch `codex/fix-2-websocket-session-revocation`, parent `aee394a68817ece485bba19ee0cd1ea4ec1b4e95`.
- FIX-02-G 목록의 source/test8개와 FIX_PROGRESS 총9개만 명시stage/commit. 문서에는 FIX-04-J/GIT-REVIEW-01/FIX-02-A~H 누적이력 포함. 감사2개는미추적보존/커밋미포함.
- `git push --set-upstream origin codex/fix-2-websocket-session-revocation` 신규브랜치 일반Push 성공. force/삭제/PR생성/merge 없음. upstream설정됨.
- 후속 ls-remote 원격 refs/heads/codex/fix-2-websocket-session-revocation 해시가 위커밋과 동일. HEAD...origin 전용브랜치 차이0/0. 최종기록작성 직전 tracked clean 확인.
- 최종리뷰차단문제없음. source/test SHA2568/8 일치로 기존backend591/591, 관련133/133, 신규20개 검증 재사용. 테스트재실행/소스추가수정없음. frontend기존결과만재사용.
- WS-CLEANUP-01 및 운영OAuth/프록시/timeout/다중인스턴스, #4운영로그검증은미해결유지. 상세한계 FIX-02-G/H 참조.
- **본 FIX-02-I 및 문서상단 최종상태는 커밋 후 작성되어 해당커밋/원격에 포함되지 않은 후속 미커밋 문서변경이다.** 추가문서커밋/Push는수행하지않음.
- 다음: 사용자가 #2 PR을 main 기준으로 검토/병합. 다음개발은 #2가반영된 최신origin/main에서 별도브랜치·별도승인으로진행. 현재main반영완료를주장하지않음. Finding #3 시작하지않음. 다음세션은Git상태와본기록을읽고 완료한commit/push/test를중복실행하지않는다.

## FIX-03-A / CSRF 사전 분석만 완료 (2026-11-15 KST)

### 기준선과 수행 범위
- 현재 branch `codex/fix-2-websocket-session-revocation`, HEAD `d9b908ba1c082a5c29261a96f6fdad29e5263c30` 유지.
- `git fetch origin` 성공. 최신 origin/main `8056d6104979f43588120a94ee1c7a192927a5ff`: PR #4 merge. `git merge-base --is-ancestor d9b908ba1c082a5c29261a96f6fdad29e5263c30 origin/main` exit0. HEAD와 origin/main의 tracked tree diff 없음. #2 병합 확인만 했으며 #1/#2/#4 테스트 재검증 안 함.
- 시작 상태: FIX_PROGRESS.md만 tracked 수정, staged 없음, docs/audit/ 미추적. 기존 FIX-02-I 및 감사 문서 보존. 본 절만 append하며 기존 상단/이력 덮어쓰지 않음. 최신 분석 체크포인트는 본 FIX-03-A.
- 브랜치 전환/생성, 소스 수정, 테스트/빌드, commit/push/PR/merge 없음. 인증·HTTP 요청·STOMP 관련 파일만 조사; 감사 #3만 참조. 새 구현의 통과 결과를 주장하지 않음.

### 실제 구조와 영향 범위
- `backend/src/main/java/com/notgae/backend/config/SecurityConfig.java:25`: CSRF 전역 disable. OAuth2 Google/Naver authorization_code + JSESSIONID 유지, 로그인 성공 `/` 고정 redirect. `/oauth2/**`, `/login/oauth2/**` permitAll. CustomOAuth2UserService는 제공자 정보→회원 조회/생성만 담당.
- `/api/logout`: 세션 invalidate/auth clear/JSESSIONID 삭제/204. CSRF 해제 상태의 기본 logout matcher는 POST 외 메서드도 허용할 수 있음. CSRF 도입 후 POST+토큰으로 제한하는 것은 의도된 보안 계약 강화.
- application*.yml에는 session cookie Secure/HttpOnly/SameSite/timeout 명시 override 없음. 실제 Set-Cookie와 배포 TLS/프록시/환경 override는 이번에 확인하지 않았으므로 운영 쿠키 속성을 단정하지 않음. JSESSIONID를 JS-readable로 바꾸면 안 됨.
- 조사한 config/auth/realtime에는 CORS 허용 설정/Origin wildcard 없음. Vite/nginx는 `/api`, `/oauth2`, `/login/oauth2`, `/ws`를 same-origin으로 프록시. CORS/쿠키 SameSite만으로 HTTP CSRF 보호를 대체할 수 없음.
- `frontend/src/services/api.ts`: 공통 apiFetch, credentials include, no-store, redirect error. 401만 auth-expired 이벤트, 403은 현재 권한 오류. JSON body 없는 pause/finish/kick/ban 등도 보호 필요.
- POST/PATCH/DELETE 호출: services/studyRooms.ts(생성/수정/가입/탈퇴/폐쇄/비밀번호), studySessions.ts(시작/일시정지/재개/완료), roomKick.ts, roomBans.ts, roomPlaylist.ts, roomPlayback.ts, roomAutoPlayback.ts 모두 apiFetch 경유. 조사한 프론트 요청에는 PUT 사용 없음; 공통 계층은 PUT도 보호.
- services/auth.ts의 logout만 별도 POST fetch. getAuth의 `/api/me` 및 myStudyRoom.ts의 소속조회는 별도 GET. loadRootData→getAuth→소속조회로 OAuth redirect 후 초기화. AuthControls는 logout 전 chat-disconnect, 성공 후 `/` reload.
- services/studyRoomChat.ts: 같은 host `/ws`, connectHeaders 비어 있음, authorize/loadRootData 후 activate, 자동 reconnectDelay0. WebSocketConfig는 기본 same-origin + #2 HTTPsession handshake 상태와 StompInboundGuard 유지. @EnableWebSocketSecurity나 Spring 메시징 CSRF interceptor는 현재 구성하지 않음.

### 권장 최소 설계 (2단계 승인 후 구현)
1. SecurityConfig의 disable을 `.csrf(csrf -> csrf.spa())`로 교체. 로컬 Gradle cache의 spring-security-config-7.1.1.jar를 javap으로 확인해 spa() 존재 확인(빌드/테스트 아님). 정확한 7.1.1 공식 소스도 확인. spa는 JS-readable CookieCsrfTokenRepository 및 SPA request handler를 설정한다. XSRF-TOKEN cookie→X-XSRF-TOKEN header. JSESSIONID 인증과 별개이며 JWT 도입 없음.
2. 최소 파일 수만 보면 기존 GET /api/me로 쿠키를 발급받을 수 있으나 익명401/인증오류와 초기화 책임을 섞게 됨. 권장안은 명시적인 GET `/api/csrf` 204 bootstrap endpoint 추가, 이 GET만 permitAll, no-store. spa filter가 토큰 쿠키를 발급하도록 하고 JSON DTO는 추가하지 않음. 토큰은 URL/localStorage/로그에 저장하지 않음. Cookie Path=/, Domain 미지정(host-only), 운영HTTPS의 Secure 및 SameSite 정책은 실제 배포와 맞춰 검증; JSESSIONID HttpOnly 유지.
3. 새 services/csrf.ts에서 bootstrap 중복요청을 합치고 현재 cookie를 읽어 unsafe method 헤더를 구성. apiFetch와 auth.logout이 이를 공유. GET/HEAD에는 토큰 헤더 불필요. 기존 signal/headers(특히 revision)/body/credentials/204 처리 보존. 장기 메모리 캐시 금지, 매 mutation 시 cookie 재확인. 실패한 unsafe 요청을 자동 재전송하지 않음.
4. auth.getAuth 초기화 때 bootstrap을 보장하고 로그인 redirect 이후 새 쿠키 사용. Spring 인증/로그아웃은 CSRF 토큰을 삭제/갱신하므로 logout 이후 reload/다음 bootstrap으로 재발급. 다른 탭 로그인/로그아웃 및 동시 최초요청에서 오래된 토큰을 재사용하지 않게 검증. bootstrap 실패를 익명 사용자로 오인하지 말고 기존 unavailable/취소 의미 보존.
5. CSRF 실패403과 업무 권한403 구분이 필요. SecurityConfig의 CSRF용 AccessDeniedHandler에 안정적인 오류 식별자(예: CSRF_INVALID)를 부여하는 소규모 변경 권장; 기존 ProblemDetail title/detail 형식에 맞추고 토큰값은 응답/로그에 넣지 않음. 프론트는 재인증/토큰 갱신 안내, 자동 mutation retry 금지. 토큰 누락시 인증검사보다 먼저403이 나올 수 있음: 모든403을 logout/401로 변환하지 않음. cookie token이 있어도 HTTPsession 만료는 별도401이며 /api/me로 확인.
6. Google/Naver의 현재 GET callback와 OAuth state 검증 유지. GET은 기본 CSRF 검사 제외라 광범위한 `/oauth2/**` 또는 `/api/**` ignore 불필요. permitAll과 CSRF 제외는 다름. POST logout은 예외로 빼지 않음. 향후 form_post callback 도입 시에만 별도 검토.

### REST와 WebSocket 판단
- HTTP CSRF filter는 upgrade GET 이후 STOMP 프레임을 검사하지 않는다. csrf.spa()만으로 CONNECT가 보호됐다고 주장하면 안 됨.
- 현재 raw WebSocket(비 SockJS), 서버 same-origin 검사 + 인증 + #2 세션활성검사 + 방권한 검사를 유지하는 것이 이번 최소 권장안. STOMP CONNECT 토큰은 이 구성에서 자동 필수인 것은 아니며 현 Origin 경계를 유지하는 조건의 추가 방어 선택사항. 배포 프록시의 Origin/Host 전달과 cross-origin 거부 테스트 필요.
- CONNECT CSRF까지 요구하면 별도 승인 범위로 backend WebSocketConfig의 토큰 handshake 전달 + 메시징 CSRF interceptor와 frontend studyRoomChat.ts connectHeaders 초기화/재연결 갱신이 필요. @EnableWebSocketSecurity를 무작정 추가해 기존 authorization을 대체하지 않음. Cookie raw token과 request attribute의 XOR token/메시징 interceptor 기대형식 호환성을 실제 7.1.1 구현으로 추가 확인해야 하며 이번에 검증 완료로 표시하지 않음. DTO/destination은 유지해도 CONNECT header 계약이 추가됨.

### 예상 변경 파일과 테스트
- 운영 backend 필수: `backend/src/main/java/com/notgae/backend/config/SecurityConfig.java`; 신규 예정 `backend/src/main/java/com/notgae/backend/auth/controller/CsrfController.java`(GET bootstrap). 쿠키 운영 override 필요성이 확인될 때만 application*.yml 변경 검토. OAuth 서비스/DB/API 업무 controller/서비스 변경 불필요.
- 운영 frontend 필수: `frontend/src/services/api.ts`, `frontend/src/services/auth.ts`, 신규 `frontend/src/services/csrf.ts`. myStudyRoom.ts/AuthControls.tsx/개별 업무 service는 현재 설계상 변경 불필요. STOMP 추가 보호 선택 시에만 studyRoomChat.ts 변경.
- 신규 backend CSRF 통합 테스트: 실제 SecurityFilterChain으로 GET bootstrap/익명접근/쿠키속성; POST/PUT/PATCH/DELETE 누락·불일치403 및 부작용 없음; 올바른 cookie+header 정상처리; OAuth 로그인 전후 토큰 교체; POST logout204·세션회수·쿠키삭제; GET logout이 세션 종료하지 않음; logout 후 재발급; 만료시401/CSRF403 구별. MockMvc csrf()만으로 cookie bootstrap 동작을 검증했다고 하지 않음.
- 기존 `backend/src/test/java/com/notgae/backend/studyroom/controller/`의 StudyRoomControllerTest, StudyRoomControllerExceptionTest, StudyRoomBanControllerTest, StudyRoomPlaylistControllerTest, StudyRoomPlaybackControllerTest와 `backend/src/test/java/com/notgae/backend/studysession/controller/`의 StudySessionControllerTest, StudySessionOptimisticLockExceptionTest 등 unsafe MockMvc 요청 fixture 점검. 기존 인증/인가 테스트는 유효 CSRF를 붙여 원래401/403/업무 assertion에 도달하게 하고 CSRF 전용 음성 테스트는 별도 작성. 전체 테스트 inventory/확정 변경 개수는 2단계 제한된 참조 조사 후 산출.
- `backend/src/test/java/com/notgae/backend/realtime/HttpSessionWebSocketRevocationIntegrationTest.java`: 실제 HTTP POST login fixture/expire-soon/invalidate/logout에 cookie jar+토큰 획득 연결. 반복logout은 갱신토큰으로 원래 중복정리 시나리오를 유지. 테스트 전용URL이라도 운영CSRF를 전역해제하지 않음. 기존 race/expiry assertion과 #2 세션 격리 유지.
- 프론트 `frontend/tests/api.test.mjs`, `frontend/tests/auth.test.mjs`, 신규 `frontend/tests/csrf.test.mjs`; apiFetch 호출을 mock하는 관련 서비스 테스트 fixture도 cookie/bootstrap 요청에 맞춰 조정(기존 assertion 유지). 헤더·revision·body 보존, 최초 동시요청, 로그인후재발급, logout, 중복탭, bootstrap실패/abort, CSRF403과업무403/401 구별, 자동 재전송 없음 검증.
- 현재 WS 계약을 유지하면 CONNECT 토큰 검증 테스트는 추가하지 않음. 대신 existing same-origin 성공/cross-origin upgrade 거부와 #2 로그아웃 회수 회귀를 확인. CONNECT 보호를 선택하면 누락/잘못된 토큰/갱신/재연결 테스트까지 확대.
- 예상 계약 변화: 기존 endpoint/body/destination/성공응답 유지, 새 GET /api/csrf 추가, unsafe REST 요청 X-XSRF-TOKEN 필수 및 CSRF403 오류 식별자 추가, GET logout 비허용. 프론트·API 테스트·Swagger 직접호출도 토큰 대응 필요. 이는 순수 무변경 리팩터링이 아님.

### 프론트 담당 AI 전달 / 다음 재개 지점
- 전달: 인증은 JSESSIONID 그대로, same-origin GET /api/csrf→XSRF-TOKEN cookie→unsafe 요청 X-XSRF-TOKEN. apiFetch와 별도logout 모두 적용; auth 초기화/로그인후/로그아웃후 토큰 갱신; revision/AbortSignal/credentials 유지; 토큰 URL·로그·localStorage 금지; CSRF403과권한403 구분; 실패 mutation 자동재전송 금지. 최소안 STOMP 변경 없음. 서버와프론트 동시 배포 필요.
- 2단계: 승인 후 fetch/상태 재확인→미커밋 기록/감사문서 보존→최신origin/main 기준 `codex/fix-3-csrf-protection` 별도브랜치(전환 불가시worktree)→CSRF 실패재현→backend/frontend 최소구현→관련HTTP/OAuth/logout/WS 회귀→전체backend/frontend 회귀→결과와hash 체크포인트. 이번에 구현/테스트를 시작하지 않음.
- WS-CLEANUP-01 및 #4운영로그/과거보관 검증 미해결 유지. 운영 TLS/쿠키/프록시, 실제 Google/Naver 로그인 후 브라우저 흐름은 2단계 및 배포 점검 대상.
- 공식 근거: https://raw.githubusercontent.com/spring-projects/spring-security/7.1.1/config/src/main/java/org/springframework/security/config/annotation/web/configurers/CsrfConfigurer.java ; https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html ; https://docs.spring.io/spring-security/reference/servlet/integrations/websocket.html . 일반 reference는 현재7.1.2 표시라 버전 API 판단은 로컬7.1.1 JAR/고정tag를 우선함.
- 저장 상태: 본 FIX-03-A는 기존 FIX-02-I 뒤에 누적한 미커밋 문서. 코드/테스트/브랜치 변경 없음. 분석 종료, 별도 구현 승인 대기.

## FIX-03-B / 2A 백엔드 구현 진행 (2026-11-15 KST)
- 시작: origin/main 8056d6104979f43588120a94ee1c7a192927a5ff, d9b908b 조상 확인. 동일 tree여서 미커밋 문서를 보존하며 codex/fix-3-csrf-protection 생성. 감사문서 미추적 보존.
- 범위: SecurityConfig, 신규 CsrfController, 신규 CSRF 필터 통합 테스트. 프론트/STOMP 변경 및 전체 회귀/commit/push 금지. 다음은 기존 CSRF 비활성 상태 RED 확인.
- RED 완료: `./gradlew.bat test --tests '*CsrfIntegrationTest' --console=plain` 14 tests/14 failed, BUILD FAILED 3m21s (fix-3-2a-red.log). 컴파일 성공. 아래 실패 원인 확인 후 최소 구현 진행; endpoint 미구현 실패와 보호 비활성 결함을 구분.
- RED 원인: unsafe POST/PUT/PATCH/DELETE가403으로 차단되지 않음, GET logout으로session invalid=true. 나머지 bootstrap 기반 테스트는 /api/csrf 미구현에 따른401 등에서 실패한 것으로 보호결함 증거와 구분.
- 구현: csrf.spa(), GET /api/csrf permitAll/204/no-store/명시토큰materialize, CSRF 예외만 고정 ProblemDetail 형식 title=CSRF_INVALID. 그 외 AccessDenied는 기존기본handler 유지. OAuth/HTTPsession/WS 설정 미변경. GREEN 검증 진행중.
- 신규 GREEN: `./gradlew.bat test --tests '*CsrfIntegrationTest' --console=plain` BUILD SUCCESSFUL1m46s, XML14/14 pass, failures/errors/skipped0. compileJava/compileTestJava 성공. 로그 fix-3-2a-green.log. 실제 SecurityFilterChain+MockMvc cookie/header 왕복이며 csrf() 단축헬퍼 미사용, DB/네트워크컨테이너 통합은 아님.
- OAuth 검증 한계: 실제 OAuth2LoginAuthenticationFilter에 설치된 SessionAuthenticationStrategy를 호출하여 쿠키삭제/재발급 및 새cookie+옛header 거부 검증. 외부 Google/Naver authorization/code교환 end-to-end는 이번범위아님. CookieCsrfTokenRepository는 서버측 토큰폐기목록이 아니므로 옛cookie+옛header까지 서버가 일괄폐기한다고 주장하지 않음.
- 기존 관련2클래스 최초실행: `./gradlew.bat test --tests '*StudyRoomControllerTest' --tests '*StudySessionControllerTest' --console=plain` 23 tests/16 failed,1m32s. unsafe 요청에 토큰이 없어 기존401/2xx/400 도달전403으로 종료. fixture만 csrf() 추가, 기존assertion/서비스verify 보존. 신규쿠키검증은 여전히 csrf() 미사용.
- 관련 재검증 첫 시도는 StudySessionControllerTest의 csrf 정적 import 누락으로 compileTestJava 실패(23s); 구현결함이나 테스트통과로 기록하지 않음. import 추가 후 동일3클래스 재실행중. 로그 fix-3-2a-related-green.log 및 별도 retry 로그 보존.

### FIX-03-B 남은 범위 / 프론트 계약
- 수정파일: backend/src/main/java/com/notgae/backend/config/SecurityConfig.java; 신규 backend/src/main/java/com/notgae/backend/auth/controller/CsrfController.java; 신규 backend/src/test/java/com/notgae/backend/auth/controller/CsrfIntegrationTest.java; backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerTest.java; backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionControllerTest.java; 본문서. 기존assertion 삭제/완화 없음.
- 프론트 계약: credentials include로 GET /api/csrf (204,no-store) 후 XSRF-TOKEN cookie를 읽어 POST/PUT/PATCH/DELETE 및 /api/logout에 X-XSRF-TOKEN 전송. CSRF실패403 title=CSRF_INVALID; 기존업무403 코드 유지. 로그인/로그아웃후 재bootstrap, unsafe 자동재시도 금지. 현 프론트는 미연동이므로 mutation/logout403은 예상된 단계간 미완성 상태. 배포 준비 완료가 아님.
- 기존 MockMvc 나머지 fixture 및 실제HTTP 통합 helper는 다음단계에서 토큰추가 필요여부 확인: StudyRoomControllerExceptionTest, StudyRoomBanControllerTest, StudyRoomPlaylistControllerTest, StudyRoomPlaybackControllerTest, StudySessionOptimisticLockExceptionTest 등. HttpSessionWebSocketRevocationIntegrationTest의 test-only POST로그인/expire/invalidate/logout도 실제cookie+header로 대응 필요. 이번에 해당테스트를 실행/통과했다고 주장하지 않음.
- STOMP CONNECT 신규 CSRF검증 미추가. WebSocketConfig 및 #2 guard/session 코드는 diff없음; 서버 기본same-origin 유지. 조사한 realtime 테스트는 same-origin 헤더만 확인했고 교차Origin 명시거부 테스트는 찾지 못함. 다음단계 실제네트워크검증: 유효로그인 세션+same-origin upgrade 성공, 다른Origin(같은site의다른origin 포함) upgrade403/연결미등록, 토큰추가후logout/expiry 회귀. 프록시 Host/Origin 전달도 운영점검 필요. 이번 CSRF MockMvc 테스트로 WS Origin을 검증했다고 하지 않음.
- 이번에는 전체backend/frontend 실행 없음. DB/Flyway/Redis/JWT/외부OAuth/CORS 변경 없음. WS-CLEANUP-01과 #4운영로그 잔여점검 유지.
- 다음 재개: Git status/HEAD와 본절 및 파일hash 확인→프론트 CSRF연동(별도승인)→나머지 테스트fixture 최소조정→관련/실제HTTP/WS 회귀→전체backend/frontend(별도단계). 커밋/Push/PR/Merge 아직금지. 기존미커밋FIX-02-I/FIX-03-A와 감사문서 보존.

### FIX-03-B / 2A 최종 검증 완료
- 최종명령(backend): `./gradlew.bat test --tests '*CsrfIntegrationTest' --tests '*StudyRoomControllerTest' --tests '*StudySessionControllerTest' --console=plain`.
- BUILD SUCCESSFUL1m59s. compileJava/compileTestJava 검증 완료. XML 신규CSRF14 + 기존StudyRoom14 + 기존StudySession9 = 37 tests, failures/errors/skipped0. 로그 docs/fixes/fix-3-2a-related-green-retry.log. 최초RED/fixture실패/import실패 로그 모두 별도보존.
- 사용자 요청 2A 범위 완료: 관련검증만 수행, 전체회귀 미실행. 최종 git diff --check(CRLF 고려) 통과, staged없음. branch codex/fix-3-csrf-protection / HEAD8056d6104979f43588120a94ee1c7a192927a5ff 유지. 추가소스수정없이 아래hash 저장. commit/push 없음.
- 신규검증의 부작용 확인은 테스트controller atomic counter이며 실제DB쓰기 검증이 아님. 필터로 차단되어controller 미호출됨을 검증. 실제OAuth 제공자/운영브라우저/네트워크WS는 후속범위.

최종 source/test SHA256:
- backend/src/main/java/com/notgae/backend/config/SecurityConfig.java: 0D7C6CBC51F75FE8A5E14F42F5337BFF3DC62C8E7E2F0C8C180BA2E68D0AC16A
- backend/src/main/java/com/notgae/backend/auth/controller/CsrfController.java: 768B07CDBC02BC85E495E195E2D078B31523FD012B25820B079DF498FDC5D84E
- backend/src/test/java/com/notgae/backend/auth/controller/CsrfIntegrationTest.java: D29F259F71CB35B66D7886FC29F4F6F5ED54CBFE2D51863E3F3E841E7719671F
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerTest.java: D24EADC442BA74D2A673B3A0B3F8753D62ACECC3949E1FC38829874A3B98EED4
- backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionControllerTest.java: 9C486BF10DF799F72202D421362CAEB4B126F59F8C6AACC73724FBC2F1692E88

## FIX-03-C / 프론트 CSRF 연동 진행
- branch codex/fix-3-csrf-protection / HEAD8056d6104979f43588120a94ee1c7a192927a5ff. FIX-03-B backend 변경/미커밋기록/감사문서 보존.
- 운영변경은 api.ts, auth.ts, 신규csrf.ts만. cookie 재조회, 공유bootstrap/개별abort, unsafe헤더, logout 및 auth 초기화 연결. 관련테스트/타입검사 진행중, 전체회귀/백엔드실행/commit/push 없음.
- 완료: 운영파일 api.ts/auth.ts/신규csrf.ts. 동시bootstrap 공유, 취소는해당waiter만중단(shared fetch는완료), 실패/쿠키누락시mutation차단, 매요청cookie재확인, revision/body/signal/credentials/204 유지. CSRF_INVALID403은 ApiError.code로구별하고401만auth-expired; mutation자동재시도없음. getAuth 초기화실패는unavailable, logout후다음초기화에서현재cookie사용.
- 테스트fixture: 신규 tests/csrf-fixture.mjs 및 기존13개파일에 초기화완료cookie fixture2줄만추가. 기존assertion삭제/완화없음. 신규 tests/csrf.test.mjs 9개는 bootstrap/동시성/abort/실패/갱신/오류구분/재전송없음 검증.
- 실행(frontend): `node --experimental-strip-types --test tests/api.test.mjs tests/auth.test.mjs tests/csrf.test.mjs tests/myStudyRoom.test.mjs tests/roomActions.test.mjs tests/roomAutoPlayback.test.mjs tests/roomBans.test.mjs tests/roomJoin.test.mjs tests/roomKick.test.mjs tests/roomPlayback.test.mjs tests/roomPlaylist.test.mjs tests/roomSettings.test.mjs tests/roomVisibility.test.mjs tests/studySessions.test.mjs` →92/92,fail/cancel/skip0 (fix-3-c-related.log).
- 이후204응답이나cookie미발급 assertion추가후 `node --experimental-strip-types --test tests/csrf.test.mjs` →9/9 (fix-3-c-csrf-final.log). 위92개에포함되는9개의재검증이며101개독립테스트로합산하지않음. 운영소스추가변경없음.
- `node node_modules/typescript/bin/tsc -p tsconfig.app.json --noEmit` exit0. 전체npmtest/build/backendtest 미실행. FIX-03-B backend5파일SHA256일치확인, 기존감사문서보존. commit/push/PR/merge없음.
- 기존 auth 반환값/로그아웃204와후속인증확인/화면이동 유지. CSRF bootstrap은추가HTTP요청이며 실패시안전하게중단. 단위테스트는mock document.cookie/fetch 사용: 실제브라우저쿠키저장·OAuth redirect·배포TLS/proxy E2E는미검증.
- FIX-03-D 재개: 상태/diff와본기록확인→남은backend HTTP/MockMvc fixture토큰대응→실제HTTP logout/expiry 및교차Origin WS검증→승인범위에서전체backend/frontend회귀. 이번에STOMP인증변경없음, WS-CLEANUP-01/#4운영점검미해결유지. 본C는미커밋누적기록.

## FIX-03-D1 / HTTP·WebSocket CSRF 통합 검증 진행
- branch codex/fix-3-csrf-protection / HEAD8056d61 유지. 기존미커밋변경/감사문서보존. B37/C92 성공결과 재사용, 지정6클래스만 최초실행중. 운영소스/프론트/전체회귀/commit/push 변경없음.
- 중단복구: 초기실행31 tests/25 failed(3m10s). network1건은Docker미기동 initializationError, MockMvc24건은CSRF누락으로403. 지정5개MockMvc fixture에csrf() 추가완료, assertion유지. 사용량제한으로Docker상태확인 자동승인검토가실행되지않았으나 재개후Docker28.3.0 확인. 미수정network와수정fixture만 검증재개(fix-3-d1-network-red.log).
- Docker복구후 network7개가기존login fixture(line184)의204 assertion에서실패함을확인. 정상post helper에실제GET /api/csrf→Set-Cookie추출→Cookie+X-XSRF-TOKEN 전달추가. 각post직전새토큰획득으로login후/중복logout에도이전토큰재사용없음. test-only로그인은기존수동SecurityContext방식이며실제OAuth provider교환아님.
- 신규network3시나리오추가: 실제PATCH누락/불일치403+DB미변경/정상PATCH변경, logout누락/불일치403+연결유지/정상logout회수; 다른site/같은host다른port 실제WebSocket upgrade403+registry.register미호출+같은cookie same-origin STOMP성공. 기존7개세션expiry/격리/handshake경합 assertion유지. 운영코드변경없음, GREEN미검증.
- 재개실행최종: 지정6클래스37 tests/7 failed(8m52s). 수정MockMvc5클래스30/30성공; network7개만실패. 해당30개는추가변경없으므로재실행하지않고새network10개만GREEN실행. 실행명령은초기와같은6개 --tests 필터, 로그fix-3-d1-network-red.log.
- 진행명령(backend): `./gradlew.bat test --tests '*HttpSessionWebSocketRevocationIntegrationTest' --console=plain`, 로그 docs/fixes/fix-3-d1-network-green.log. 신규10개GREEN실행중/최종결과미확정. FIX-03-B5개SHA256동일확인, 운영/프론트변경없음. 재개시실행중프로세스/로그/XML부터확인하여중복실행방지.
- network GREEN최초10개중9통과/1실패(5m55s): 교차Origin2/CSRF실제DB+logout/기존경합4/로그아웃격리 등통과. 실패는 natural expiry의종료연결후재접속이예외를던져야한다는기존assertion(line343). 이결과만으로실제HTTPsession만료완료/인증우회라고단정하지않음.
- 원인분리용테스트보강: test-only expireSoon이실제HttpSession참조를보존하고 기존35초await에서 getCreationTime이IllegalStateException(실제무효화완료)을던지는지도함께확인. HTTP추가요청/인위invalidate없이참조상태만읽으며idle갱신없음. 기존socket종료/재접속예외assertion은모두유지, 약화없음. 해당natural-expiry1개만재검증하여단순재실행통과로안정성해결을주장하지않음.

### FIX-03-D1 최종 상태 (2026-11-15 KST)
- 범위완료: 지정MockMvc5클래스30/30, network10개중9개통과후 보강한natural-expiry1개별도통과. 서로다른실행결과이며 단일40/40실행으로표현하지않음. network는기존7+신규3 총10(앞선진행기록의신규10이라는표현은총10을뜻함).
- 최초명령(backend): `./gradlew.bat test --tests '*StudyRoomControllerExceptionTest' --tests '*StudyRoomBanControllerTest' --tests '*StudyRoomPlaylistControllerTest' --tests '*StudyRoomPlaybackControllerTest' --tests '*StudySessionOptimisticLockExceptionTest' --tests '*HttpSessionWebSocketRevocationIntegrationTest' --console=plain`. 초기Docker오류/CSRFfixture실패는 fix-3-d1-initial.log, Docker복구+MockMvc수정후30pass/7CSRFfail은fix-3-d1-network-red.log(8m52s).
- network명령: `./gradlew.bat test --tests '*HttpSessionWebSocketRevocationIntegrationTest' --console=plain` →10중9pass/1fail(5m55s), fix-3-d1-network-green.log. 실패원인/보강은위기록참조.
- 최종명령: `./gradlew.bat test --tests '*HttpSessionWebSocketRevocationIntegrationTest.realContainerIdleExpiryClosesExistingConnection' --console=plain` →BUILD SUCCESSFUL1m42s, XML1test/0failure/0error/0skipped, fix-3-d1-expiry.log. 다른9개의검증코드는추가변경없어재실행하지않음.
- 실제검증: PostgreSQL16/Redis7+random-port Tomcat에서 토큰없는/불일치PATCH403와DB이름미변경, 유효cookie/headerPATCH200와DB이름변경; 토큰없는/불일치logout403과연결/구독유지, 정상logout204와회수; 자연HTTPsession무효화완료+WS종료+재접속거부; 동일계정다른session유지; 기존4개handshake경합(인증직후2/등록직전2) 유지.
- Origin: 실제Java HTTP WebSocket upgrade 경로에서 다른site 및같은localhost다른port가403. registry.register 호출0회 확인; 동일cookie same-origin STOMP는성공하며등록1회. MockMvc Origin검증이나 STOMP CONNECT CSRF추가가아님.
- 수정파일6개: backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerExceptionTest.java, StudyRoomBanControllerTest.java, StudyRoomPlaylistControllerTest.java, StudyRoomPlaybackControllerTest.java; backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionOptimisticLockExceptionTest.java; backend/src/test/java/com/notgae/backend/realtime/HttpSessionWebSocketRevocationIntegrationTest.java. 본문서추가. 업무assertion/401/403/409/revision/기존경합assertion유지. 실제만료전제assertion은강화함.
- 남은주의: 첫만료실패에서WebSocket종료만으로HTTPsession만료완료를판단할수없었음. transport종료와무효화사이의정확한순서는당시계측부재로미확정. 보강후1회성공을모든타이밍의안정성해결로단정하지않고전체회귀에서도관찰. WS-CLEANUP-01별도미해결유지. 외부OAuth제공자실로그인/실제브라우저쿠키/TLS·프록시환경은미검증.
- 전체회귀실행준비: D1지정범위의fixture/실네트워크검증완료. 다음별도승인단계에서전체backend/frontend를실행할수있음; 전체미실행이므로다른fixture/안정성문제없음은보장하지않음. 기존B37/C92결과재사용, B5개hash동일확인. 운영코드/프론트/DB/Redis구조변경없음. branch codex/fix-3-csrf-protection HEAD8056d61 유지, staged/commit/push/PR/merge없음. 감사문서/기존미커밋기록보존.
- 다음재개: git status와본D1기록/아래hash확인→승인된전체회귀(지정완료테스트만별도로중복실행하지않음)→실패요약분류및필요fixture조정. 기존만료첫실패/WS-CLEANUP-01을숨기지말고별도관찰.

D1 최종 테스트 SHA256:
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerExceptionTest.java: 556DBD62BB2DC0A8F9FEC391FB0BE483F2CDCC6D5B28997D7D042422BF60DCEA
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomBanControllerTest.java: 21B3BFEB30151DD2B89EF804DFE8D8547A7C2F5B9F250011502FC05042F382C6
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistControllerTest.java: 26136F20CDF8A8A69CC7A0FC6FC0AF45565B7C04190EFADD3ECF49B57CF2CBF7
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackControllerTest.java: 041FBD1A1795D43DDBEA6C1F4594FF4B992DE6BCE45D050E6B6A6CA7EAB7AA1F
- backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionOptimisticLockExceptionTest.java: 09B2B5FAA15037CC81D3221041C608596B39637219253B1A365F767851F81FFB
- backend/src/test/java/com/notgae/backend/realtime/HttpSessionWebSocketRevocationIntegrationTest.java: 001A6BDC60EA470F55841AA78F42F26C7725856651D2E451889C9E99EB909BDA

## FIX-03-D2 / 사용자 테스트 결과 대기 (2026-11-16 KST)
- 실행 정책 변경: 앞으로 테스트·빌드는 사용자가 로컬 터미널에서 직접 실행한다. Codex는 별도 사용자 승인 없이 Gradle/npm 테스트·빌드 및 타입 검사를 실행하지 않는다.
- 현재 branch codex/fix-3-csrf-protection, HEAD8056d6104979f43588120a94ee1c7a192927a5ff. 기존 미커밋 코드/테스트/문서와 미추적 감사 문서를 보존했다. 이번에는 본 기록만 추가하며 코드·브랜치를 변경하지 않았다.
- 사용자 실행 결과: 아직 전달받지 않음. 백엔드 전체 회귀, 프론트엔드 전체 회귀 및 프론트엔드 빌드는 미검증/결과 대기. 기존 B/C/D1 결과를 재사용하되 전체 통과로 해석하지 않는다.
- Codex 직접 작업: Git 상태 및 체크포인트 끝부분 확인, 본 정책/대기 상태 기록만 수행. 테스트·빌드·commit·push·PR·merge 미실행.
- 자연 세션 만료 테스트의 최초 실패와 WS-CLEANUP-01은 미해결 안정성 관찰 항목으로 유지한다.
- 다음 재개: 사용자가 실행 명령과 실패 로그를 제공하면 해당 실패/관련 파일만 분석하고 최소 수정한다. assertion 삭제·약화 및 전체 프로젝트 반복 분석 금지. 사용자 실행 결과와 Codex 수정 내용을 구분하여 누적 기록하고, 수정 후 정확한 재검증 명령만 안내한다. 사용자 재검증 결과 전에는 통과를 주장하지 않는다.

### FIX-03-D2 / 사용자 실패 결과 분석 및 fixture 수정 (2026-11-16 KST)
- 사용자 제공: roomAutoPlaybackStomp.test.mjs의 auto command 테스트가 Unexpected /api/csrf로실패. 첨부backend index.html 및해당XML은458tests/26failures/0skipped. 사용자실행명령/프론트전체집계/빌드결과는미제공.
- Codex 분석/수정: 해당STOMP서비스테스트는authorize를mock하고CSRF초기화완료cookie가없어 정상apiFetch가bootstrap을호출하자 fetch mock이거부함. frontend/tests/roomAutoPlaybackStomp.test.mjs에기존csrfCookieFixture연결, POST X-XSRF-TOKEN=fixture-token assertion추가. 기존연결상태/이중revision/assertion유지. 운영코드/STOMP인증변경없음.
- backend26실패: 23개는직접InvalidPathException(경로선두따옴표),3개ContainerFetchException도cause가동일InvalidPathException. Testcontainers CommandLine.executableExists→DockerMachine 탐색의PATH처리문제. 실제통합테스트초기화전실패이며CSRF업무결함으로분류하지않음. 환경을고친뒤다른실패여부재확인필요, 현재전체통과아님.
- 사용자재검증(frontend디렉터리): `node --experimental-strip-types --test tests/roomAutoPlaybackStomp.test.mjs`. backend는Docker Desktop기동확인후현재PowerShell프로세스에서PATH항목의양끝따옴표제거/JDK21적용→`./gradlew.bat test --tests '*BackendApplicationTests' --console=plain`로초기화확인, 그후같은터미널에서전체회귀재실행. 영구환경변수수정불필요.
- Codex 테스트/빌드실행없음. 수정후결과는사용자재실행대기이며통과주장없음. 이번변경은해당테스트와본문서뿐. 자연만료최초실패/WS-CLEANUP-01관찰유지, commit/push없음.

### FIX-03-D2 / 최신 backend 보고서 608개 분석 (2026-11-16 KST)
- 사용자 첨부index.html/XML:608tests/56failures/0skipped(보고서duration7m59.31s). 이전PATH초기화오류를넘어실제테스트실행됨. 전체통과아님; 사용자정확실행명령은미제공.
- 실패클래스: StudyRoomModerationStompIntegrationTest13/14, StudyRoomOwnerOfflineNetworkIntegrationTest4/4, StudyRoomStompNetworkIntegrationTest22/25, StudyRoomAutoPlaybackRevisionIntegrationTest10/10, StudyRoomPlaylistHttpIntegrationTest7/7. 테스트용login POST가CSRF토큰없이전송되어204기대에403반환. 이단계이후업무검증은미완료.
- Codex 수정: 위5클래스의login/공통HTTP request fixture에신규 test-only support/HttpCsrfTestSupport.withCsrf 연결. 실제GET /api/csrf로익명/현재session토큰을발급받아변경요청Cookie+X-XSRF-TOKEN에전달. 변경요청마다재발급하므로login후이전토큰캐시없음. GET변경없음, 원래body/revision/header/timeout복사유지. CSRF음성테스트에는적용안함. 운영소스/STOMP인증/assertion수정없음.
- 재검증(backend): `./gradlew.bat test --tests '*StudyRoomModerationStompIntegrationTest' --tests '*StudyRoomOwnerOfflineNetworkIntegrationTest' --tests '*StudyRoomStompNetworkIntegrationTest' --tests '*StudyRoomAutoPlaybackRevisionIntegrationTest' --tests '*StudyRoomPlaylistHttpIntegrationTest' --console=plain`. PATH정리/JDK21/Docker가정상인동일PowerShell사용. 최초실패를통과한뒤다른실패가나오면해당요약으로분석.
- Codex 테스트/빌드/컴파일실행없음. 수정후결과대기이며통과주장없음. 변경은5테스트+신규helper+본문서뿐. 이전frontend수정재검증결과/전체frontend/빌드결과는아직미제공. 자연만료최초실패/WS-CLEANUP-01관찰유지. commit/push/PR/merge없음.

### FIX-03-D2 / 사용자 backend 전체 회귀 성공 확인 (2026-11-16 KST)
- 사용자 실행: backend에서 `./gradlew.bat test --console=plain`. 제공로그 BUILD SUCCESSFUL13m19s, 4 actionable tasks:1executed/3up-to-date.
- Codex 읽기검증: 최신 build/test-results/test XML합계608tests/0failures/0errors/0skipped. backend 전체회귀608/608 통과로기록. 이전56개CSRFfixture실패이후사용자재실행성공이며Codex실행결과가아님.
- 로그의Hikari닫힌connection/localhost연결거부는shutdown hook 진행구간에서발생. 컨테이너와Spring context/connection pool의종료순서에따른경고와부합하나정확한종료순서는이번에추가계측하지않음. 테스트실패는없으며이경고만으로운영maxLifetime등을변경하지않음.
- 자연세션만료최초실패 및 WS-CLEANUP-01은이번전체성공만으로해결완료처리하지않고안정성관찰항목유지.
- 남은사용자결과: frontend 전체회귀(이전roomAutoPlaybackStomp fixture수정포함), frontend build. 아직전달받지않아완료/통과주장하지않음.
- 이번Codex작업: 제공로그/기존XML읽기와본문서누적기록만. 코드수정·테스트·빌드·commit·push·PR·merge없음. 기존미커밋작업/감사문서보존.

### FIX-03-D2 / 사용자 전체 회귀 및 frontend build 결과 확인 완료 (2026-11-16 KST)
- 사용자 제공로그: frontend `npm test` →168tests/168pass/0fail/0cancelled/0skipped/0todo,18.8548164s. 이전roomAutoPlaybackStomp fixture수정후전체회귀성공으로기록.
- 사용자 `npm run build` (`tsc -b && vite build`) →108modules transformed, built in13.36s. TypeScript단계및production build 성공. Type Stripping/MockTimers experimental warning과PLUGIN_TIMINGS는실패표시가아니며이번범위에서설정/의존성수정없음.
- 종합: 사용자backend608/608, frontend168/168, frontend build성공. FIX-03-D2에서요청한전체회귀/빌드결과확인완료. Codex가직접실행한결과로기록하지않음.
- 잔여: 자연세션만료최초실패/WS-CLEANUP-01은안정성관찰항목유지. 실제Google/Naver브라우저로그인·쿠키·TLS/proxy운영검증 및최종코드리뷰는별도. 이번성공으로운영검증까지완료라고주장하지않음.
- branch codex/fix-3-csrf-protection / HEAD8056d6104979f43588120a94ee1c7a192927a5ff. 이번Codex작업은로그/기록읽기와본문서누적추가만. 테스트/빌드/코드수정/commit/push/PR/merge없음. 기존미커밋작업과감사문서보존. 다음은사용자지시에따른최종리뷰; Git확정은별도승인전수행하지않음.

## FIX-03-E / 최종 읽기 전용 코드 리뷰 (2026-11-16 KST)
- 최종 판정: **커밋 가능**. 검토한변경에서차단결함/수정필수사항을발견하지못함. 안전성을절대보증하거나미검증E2E까지통과한것으로해석하지않음. 불필요한리팩터링제안없음.
- 기준선: branch codex/fix-3-csrf-protection, HEAD8056d6104979f43588120a94ee1c7a192927a5ff. Finding#2 d9b908b가HEAD조상(exit0), #2병합기준선대비working-tree diff검토. 원격fetch/브랜치변경없음. staged없음.
- 실제범위: 운영5파일(backend2/frontend3), 테스트/fixture31파일(backend15/frontend16), 진행문서1파일=총37개커밋후보. B/C/D1/D2에서추가된fixture포함으로초기최소계획보다확대됐으나모두CSRF호환성/검증관련. 예상밖운영코드/의존성/DB/Redis/빌드설정변경없음. 미추적docs/audit/AUDIT_FINDINGS.md 및 AUDIT_PROGRESS.md는보존하되커밋후보제외.
- backend 근거: SecurityConfig의csrf.spa 및GET /api/csrf permitAll; CsrfController의getToken materialize/204/no-store. CSRF ignore경로추가없음, POSTlogout보호유지. 기존OAuth2/JSESSIONID/logoutinvalidate/authclear유지. CsrfException만고정ProblemDetail title=CSRF_INVALID, 토큰/exception본문출력없음; 업무GlobalExceptionHandler와일반권한handler유지. 검토운영코드에토큰로그/URL저장없음. XSRF-TOKEN의JS읽기가능설정은헤더전달목적이며JSESSIONID를JS-readable로바꾸지않음.
- frontend 근거: services/api.ts의현재POST/PUT/PATCH/DELETE공통헤더, services/auth.ts의logout도apiFetch경유. 직접fetch의나머지경로는GET뿐임을관련services에서확인. 기존Headers/revision/body/signal/include/no-store/204유지. CSRF_INVALID403은별도code/메시지,401만auth-expired, mutation재전송없음. ensureCsrf는실패시요청차단/초기화promise해제, 개별abort는해당waiter만종료하고공유fetch는계속하며listener정리. getAuth는bootstrap실패를unavailable로반환,취소전파유지.
- 로그인/로그아웃/멀티탭: token값장기캐시없고mutation직전cookie재조회. 쿠키삭제시bootstrap재발급. 공유promise는현재탭/module범위이며브라우저전체탭간초기화를직렬화하지않음. 다른탭이토큰을동시에변경하면일시403가능; 검증우회나자동재전송은없음. 실제브라우저동시탭/OAuth쿠키전달E2E는아래미검증범위로유지.
- WS: realtime운영코드diff없음. WebSocketConfig기본same-origin, #2HTTPsession상태/등록/회수, StompInboundGuard의인증/방권한/세션활성검사유지. D1의실제다른site/다른port upgrade403+registry미등록근거재사용. HTTPcsrf.spa가STOMP CONNECT토큰검증을추가하는것은아님. 별도CONNECT CSRF정책의최종검토/구현은미완료·이번범위밖이며보호완료로표시하지않음.
- 테스트리뷰: 기존업무assertion삭제/완화없음. MockMvc는with(csrf)로기존401/403/409/업무검증에도달, 실제HTTP는bootstrapcookie/header사용. negative CSRF검증은helper우회없이실제누락/불일치요청. 자연만료테스트는기존socket종료및재접속예외assertion보존+실제HttpSession무효화확인추가. frontendfixture는기존assertion유지하며토큰헤더확인추가. 신규OAuth테스트는실제filter의인증전략호출이지외부provider E2E아님.
- 재사용검증: 사용자backend608/608, frontend168/168, frontendbuild성공13.36s. 이번리뷰에서소스/테스트변경없음, 테스트/빌드/전체로그재분석없음. 최초자연만료실패와WS-CLEANUP-01은별도안정성관찰항목유지. shutdown단계Hikari/PostgreSQL경고와테스트실패구분, 운영pool설정수정근거로삼지않음.
- 미검증/남은범위: 실제Google/Naver브라우저OAuth E2E, 멀티탭실브라우저경합,운영TLS/프록시/쿠키속성, 별도STOMP CONNECT CSRF정책최종검토. #4운영로그/과거보관점검도기존미해결상태유지. 현재발견된차단결함으로분류하지않음.
- 문서커밋범위: HEAD대비기존상단FIX-02-H→FIX-02-I상태변경과미커밋FIX-02-I후속commit/push확인기록, FIX-03-A/B/C/D1/D2 및본E전체누적이력포함. 과거실패/당시대기기록을삭제하지않음. 기존상단은과거#2상태로남아있으며최신판정은본E(사용자지시에따라기존기록덮어쓰지않음). 감사문서2개/ignored실행로그/build산출물은포함하지않음.
- 권장커밋메시지: `fix(security): enable CSRF protection for session-authenticated requests`
- 이번쓰기: 본FIX-03-E절추가만. 코드수정/테스트/빌드/stage/commit/push/PR/merge없음. 다음Git확정은사용자별도승인대기.

### FIX-03-E 최종 커밋 대상 파일 (37개, 명시적 목록)
- backend/src/main/java/com/notgae/backend/auth/controller/CsrfController.java
- backend/src/main/java/com/notgae/backend/config/SecurityConfig.java
- backend/src/test/java/com/notgae/backend/auth/controller/CsrfIntegrationTest.java
- backend/src/test/java/com/notgae/backend/realtime/HttpSessionWebSocketRevocationIntegrationTest.java
- backend/src/test/java/com/notgae/backend/realtime/StudyRoomModerationStompIntegrationTest.java
- backend/src/test/java/com/notgae/backend/realtime/StudyRoomOwnerOfflineNetworkIntegrationTest.java
- backend/src/test/java/com/notgae/backend/realtime/StudyRoomStompNetworkIntegrationTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackRevisionIntegrationTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomBanControllerTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerExceptionTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackControllerTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistControllerTest.java
- backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistHttpIntegrationTest.java
- backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionControllerTest.java
- backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionOptimisticLockExceptionTest.java
- backend/src/test/java/com/notgae/backend/support/HttpCsrfTestSupport.java
- docs/fixes/FIX_PROGRESS.md
- frontend/src/services/api.ts
- frontend/src/services/auth.ts
- frontend/src/services/csrf.ts
- frontend/tests/api.test.mjs
- frontend/tests/auth.test.mjs
- frontend/tests/csrf-fixture.mjs
- frontend/tests/csrf.test.mjs
- frontend/tests/myStudyRoom.test.mjs
- frontend/tests/roomActions.test.mjs
- frontend/tests/roomAutoPlayback.test.mjs
- frontend/tests/roomAutoPlaybackStomp.test.mjs
- frontend/tests/roomBans.test.mjs
- frontend/tests/roomJoin.test.mjs
- frontend/tests/roomKick.test.mjs
- frontend/tests/roomPlayback.test.mjs
- frontend/tests/roomPlaylist.test.mjs
- frontend/tests/roomSettings.test.mjs
- frontend/tests/roomVisibility.test.mjs
- frontend/tests/studySessions.test.mjs

## FIX-03-F / 승인된 커밋·일반 Push 사전 확인 (2026-11-16 KST)
- 사용자명시승인: FIX-03-E의37개명시목록만stage/commit, 현재codex/fix-3-csrf-protection으로origin일반Push. force/다른branch/main변경/PR/merge금지.
- 시작HEAD8056d6104979f43588120a94ee1c7a192927a5ff 및branch일치, Finding#2 d9b908b조상확인(exit0), 시작staged없음. 감사2개를제외한실제변경목록이허용37개와정확히일치, 예상밖파일없음. 활성Git hook없음. CRLF고려working diff --check통과.
- E최종리뷰와사용자backend608/608/frontend168/168/build성공기록재사용. 이번소스/테스트변경및재실행없음. 기존문서이력전체보존하고본절만추가.
- 다음검증: 명시37파일stage후cached목록정확대조및cached --check, branch/HEAD재확인→승인메시지commit→현재branch일반Push→원격SHA대조. 실제commit해시/Push성공여부는실행후최종응답에보고하며본사전기록으로완료를주장하지않음.
- 커밋메시지: fix(security): enable CSRF protection for session-authenticated requests
- 감사문서2개/실행로그/build산출물제외. 자연만료최초실패/WS-CLEANUP-01, 실제OAuth브라우저E2E/멀티탭/운영TLS·proxy·cookie 및별도STOMP CONNECT CSRF정책검토미완료유지. 커밋후추가문서쓰기없음.
