# SQL 로그 설정 (#4)

- 기본 및 `prod`: Hibernate SQL, bind/extract 값 출력 OFF. `show-sql=false`로 stdout 직접 출력도 막는다. 애플리케이션 오류 로그/스택 추적 수준은 변경하지 않는다.
- Docker Compose backend는 `SPRING_PROFILES_ACTIVE=prod`를 명시한다.
- 로컬의 가상 데이터만 사용하는 DB에서 SQL 진단이 필요하면 `--spring.profiles.active=local,sql-debug`로 실행한다. 두 프로필을 모두 지정해야 bind TRACE와 SQL DEBUG, Hibernate 내부 통계 수집이 켜진다. 이 로그에는 데이터 값이 포함되므로 공유·운영 로그 수집기로 보내지 않는다. 진단 후 프로필을 제거한다.
- `prod`를 함께 지정하면 순서와 무관하게 sql-debug 문서가 비활성화된다. `local` 단독이나 `sql-debug` 단독은 상세 로그를 활성화하지 않는다.
- 기존 전역 `generate_statistics=true`는 내부 카운터/측정 비용이 있고, 애플리케이션에서 이를 소비하는 코드는 확인되지 않았다. 수집은 로컬 진단으로 옮겼다. 공부 시간 통계 기능과는 별개다. `format_sql`, 시간대, Repository/API/스키마는 변경하지 않았다.

## 배포 확인

설정 파일은 외부 환경변수·JVM 옵션·명령줄 설정을 무효화하는 보안 경계가 아니다. 배포 시 `LOGGING_LEVEL_*`, `SPRING_JPA_SHOW_SQL`, `SPRING_JPA_PROPERTIES_HIBERNATE_SHOW_SQL`, `SPRING_JPA_PROPERTIES_HIBERNATE_GENERATE_STATISTICS`, `SPRING_APPLICATION_JSON` 및 외부 logging 설정에 상세 SQL override가 없는지 확인한다. 운영에 local/sql-debug 프로필을 지정하지 않는다. 이번 작업은 실제 배포 환경이나 기존 로그 저장소를 열람·삭제하지 않았다.

정상 DB bind/extract 로그 비노출을 검증하며, 모든 예외 메시지·SQL literal·DB 서버 자체 로그의 개인정보를 자동 마스킹하는 기능은 아니다. 과거 수집 로그의 보관/접근 범위는 운영 담당자가 별도로 확인해야 한다.

## 검증

`SqlLoggingIntegrationTest`는 실제 Spring Boot 앱과 PostgreSQL에서 기본/prod/local/sql-debug 및 혼합 프로필 7개를 기동한다. 가상 OAuth 회원 정보, 채팅 본문, 방 비밀번호 해시를 저장·조회하고 출력 캡처로 확인한다. 로컬 디버그 케이스는 값 출력의 양성 대조이며, 오류 로그와 스택 추적 보존도 확인한다.

실제 의존성은 Spring Boot 4.1.1 / Hibernate ORM 7.4.5.Final. 구체적인 실행 결과는 FIX_PROGRESS.md의 최신 #4 체크포인트를 따른다.
