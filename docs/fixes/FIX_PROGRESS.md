# Finding #1 / #4 수정 체크포인트

**현재 상태: FIX-02-H / #2 최종 리뷰·SHA256 및 테스트 기록 확인 완료. 사용자 승인으로 9개 파일 커밋·일반 Push 진행.**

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
