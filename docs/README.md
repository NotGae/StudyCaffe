# StudyCaffe 전체 코드 안내

[루트 README](../README.md) · [설정 파일](CONFIGURATION.md) · [처리 흐름](LOGIC.md)

기준일은 2026-11-09이며, 현재 폴더의 소스를 기준으로 작성했다. Git의 마지막 커밋이나 배포 서버를 설명하는 문서가 아니다.

최초 작성 시 Java 225개 파일의 명시적 메소드/생성자 1,233개, TypeScript/JavaScript 192개 파일의 함수/콜백 1,882개를 분석했다. 파일 인벤토리는 599개 경로를 기록했고, Markdown 18개 문서의 로컬 링크 4,237개 검사에서 오류가 없었다. 이후 재생성 결과는 `reference/coverage.json`과 검증 명령 출력을 기준으로 한다.

## 패키지·파일별 README

| 영역 | 상세 문서 | 역할 |
| --- | --- | --- |
| 시작점 | [backend-entry](reference/backend-entry.md) | BackendApplication |
| auth | [backend-auth](reference/backend-auth.md) | OAuth 로그인 주체와 Google/Naver 정보 변환 |
| config | [backend-config](reference/backend-config.md) | 보안·캐시·감사·시간·스케줄러 빈 |
| global | [backend-global](reference/backend-global.md) | 공통 엔티티와 오류 응답 |
| member | [backend-member](reference/backend-member.md) | 회원 등록·조회·갱신 |
| studyroom | [backend-studyroom](reference/backend-studyroom.md) | 방·소속·권한·YouTube·재생·복구 |
| studysession | [backend-studysession](reference/backend-studysession.md) | 공부 타이머·연속 구간·KST 통계 |
| realtime | [backend-realtime](reference/backend-realtime.md) | 채팅·접속자·공부 상태·이벤트·WebSocket |
| post | [backend-post](reference/backend-post.md) | 게시글 엔티티/Repository 초안 |
| comment | [backend-comment](reference/backend-comment.md) | 댓글 엔티티 초안 |
| 백엔드 테스트 | [backend-tests](reference/backend-tests.md) | JUnit 테스트, 통합 테스트, fixture 메소드 |
| 프론트엔드 | [frontend](reference/frontend.md) | React 화면·훅·API 서비스·Node 테스트 |
| 별도 종이접기 앱 | [paper-fold](reference/paper-fold.md) | Vinext/Sites 앱, 랭킹 API, 물리 계산, UI·실행 지원 소스 |
| 파일 인벤토리 | [files](reference/files.md) | 소스·설정·정적 파일·QA 문서·백업 경로 |
| 기계 판독용 범위 | [coverage.json](reference/coverage.json) | 파일 수·메소드 수·구문 진단·포함 경로 |

## 각 파일 문서 읽는 법

파일의 역할 설명 다음에 타입·필드 목록과 메소드 표가 있다. 메소드 표는 실제 선언(어노테이션·파라미터 포함), 소스 위치, 호출 대상, 분기 조건, 값 변경, 예외, 반환 표현식을 기록한다. Repository의 `@Query`, `@Lock`, 서비스의 트랜잭션 어노테이션도 선언에서 확인할 수 있다.

호출 대상 목록은 **정적 구문 트리 탐색 결과**다. 체인 호출·분기·반복·콜백·예외 때문에 실제 실행 순서와 다를 수 있다. 이것을 런타임 호출 추적이나 테스트 커버리지로 해석하지 않는다. 상세한 서비스 간 순서는 [LOGIC.md](LOGIC.md)를 함께 읽는다.

Java는 생성자·private 메소드·중첩 타입의 명시적 메소드까지 분석한다. Lombok getter/builder/생성자와 record의 자동 accessor 등 컴파일러 생성 메소드는 직접 선언 수에 포함하지 않는다. TypeScript/JavaScript는 이름 있는 함수, 객체 메소드, 화살표 함수 및 익명 콜백을 포함한다. 익명 콜백은 `callback@행:열`로 구분한다. 표현식 일부는 읽기 위해 축약하며, 전체 구현은 각 행의 소스 링크가 기준이다.

## 범위와 예외

- `backend/src`, `frontend/src`, 테스트, 설정, SQL, 정적 자산, 설명 문서를 포함한다.
- 루트에서 Git ignore된 별도 `paper-fold` 프로젝트도 조사했다. `paper-fold/build`는 유지 대상 소스이므로 포함한다.
- `exports/`는 과거 전달본·백업이다. 파일 경로를 모두 나열하되 같은 코드의 과거 복제본을 현재 메소드 수에 중복 합산하지 않는다.
- `.git`, `node_modules`, 캐시, `backend/build`, `frontend/dist`, `paper-fold/dist`는 디렉터리 단위로 기록한다. 외부 의존성/자동 생성 파일을 앱의 직접 작성 메소드로 세지 않는다.
- `.env`는 존재·용도만 설명한다. 실제 비밀번호, 토큰, 개인 설정값을 읽어 문서에 복사하지 않는다.
- 기존 OpenAPI JSON·QA 문서·스크린샷은 과거 스냅샷이다. 현재 API 계약은 Controller/DTO/테스트와 대조한다.

## 문서 재생성·검증

JDK 21과 `frontend/node_modules/typescript`가 필요하다. 루트에서 실행한다. Java 분석기는 컴파일러의 구문 트리를 사용하므로 Spring 라이브러리 클래스패스나 애플리케이션 기동이 필요 없다.

```powershell
& 'C:\Program Files\Java\jdk-21\bin\java.exe' scripts/readme/JavaCatalog.java . scripts/readme/java-catalog.tmp.json
node scripts/readme/generate.mjs
node scripts/readme/verify.mjs
```

설치 경로가 다른 환경에서는 Java 21의 실행 파일로 바꾼다. `java-catalog.tmp.json`은 재생성 중간 파일이며 Git에서 제외한다. `generate.mjs`는 `docs/reference`만 갱신한다. 루트 README, 이 문서, CONFIGURATION, LOGIC는 코드 변경에 맞춰 직접 갱신해야 한다.

문서 작성 도구:

| 파일 | 메소드/처리 |
| --- | --- |
| [JavaCatalog.java](../scripts/readme/JavaCatalog.java) | `main`이 Java 파일을 순회·파싱, `visitClass/visitMethod`와 statement visitor가 선언·분기·호출을 추출. `q/array/compact`가 JSON 출력과 문자열을 정리 |
| [generate.mjs](../scripts/readme/generate.mjs) | `walk` 파일 목록, `tsCatalog/visit/scan` TS 구문 분석, `role/fileRole` 역할 분류, `details` 메소드 설명, 모듈 본문에서 참조 문서·coverage 생성 |
| [verify.mjs](../scripts/readme/verify.mjs) | 생성 범위·파일 존재·문서 링크·Java/TS 분석 누락을 검사하고 실패 시 종료 코드 1 반환 |

## 테스트 결과 해석

현재 확인된 실제 테스트 실행은 루트 README의 65개 관련 테스트 결과다. 상세 참조에 나열된 다른 테스트는 **존재하는 테스트의 목록**이며 이번 문서 작업 중 전부 실행했다는 뜻이 아니다. 문서 검증은 소스/링크/범위를 확인하며 서비스 동작 검증을 대신하지 않는다.
