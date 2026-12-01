# StudyCaffe

함께 공부하는 온라인 스터디 카페입니다. 스터디룸에 모여 공부 시간을 기록하고, 실시간 채팅과 접속 상태로 서로의 공부 현황을 확인할 수 있습니다.

Spring Boot 백엔드와 React 프론트엔드를 하나의 저장소에서 관리합니다.

> 문서 기준: **2026-12-01 `main` (`bd7df32`, PR #40 반영 완료)**. `docs/` 하위 상세 레퍼런스 문서는 이전 스냅샷 기준일 수 있습니다.

## 전체 코드 문서 읽기

이 README는 실행 방법과 서비스 흐름을 설명합니다. 모든 관리 대상 파일·패키지·직접 선언된 메소드/함수는 아래 상세 문서에 연결되어 있습니다.

| 문서 | 내용 |
| --- | --- |
| [상세 문서 안내](docs/README.md) | 패키지별 문서 색인, 분석 범위, 재생성 방법 |
| [설정 파일 전체 설명](docs/CONFIGURATION.md) | 모든 Spring Config, application.yml, 환경변수, Docker, Vite/Nginx/TypeScript, IDE 설정, DB 마이그레이션 |
| [기능별 처리 흐름](docs/LOGIC.md) | 인증, 방 가입·권한, 공부 시간, 실시간 통신, 영상 신청·재생·복구 |
| [전체 파일 목록](docs/reference/files.md) | Git ignore 대상까지 포함한 파일별 역할, 백업·산출물 구분 |
| [백엔드 스터디룸](docs/reference/backend-studyroom.md) | 가장 큰 도메인의 파일·필드·메소드·분기·호출·예외·반환 |
| [프론트엔드](docs/reference/frontend.md) | 페이지·컴포넌트·서비스·테스트·함수와 콜백 |
| [백엔드 테스트](docs/reference/backend-tests.md) | 모든 테스트 파일과 테스트/fixture 메소드 |
| [별도 paper-fold 프로젝트](docs/reference/paper-fold.md) | 종이접기 시뮬레이터, 랭킹 API, Sites 지원 모듈·UI |

`paper-fold/`는 루트 Git에서 제외된 별도 저장소이며 StudyCaffe Docker Compose와 연결되지 않습니다. 현재 작업 폴더에 존재하므로 별도 참조 문서에 포함했습니다.

## 주요 기능

- **소셜 로그인**: Google·네이버 OAuth2 로그인 및 서버 세션 기반 인증 (DB `Member.role` 권한 매핑)
- **스터디룸**: 활성 방 목록·상세 조회, 생성, 가입·탈퇴, 방장 수정·폐쇄, **카테고리 태그(`개발/어학/자격증/취준/독서/밤샘`)·필터 칩**, **방장 1줄 고정 공지 배너**
- **내 스터디룸**: 회원당 한 개의 방 소속 관리 및 현재 소속 방 복귀
- **집중 타이머 & Focus UX**: 서버 상태 기반 시작·일시정지·재개·종료, **과목/태그 선택(`코딩/어학/자격증/독서/알고리즘` + 직접 입력)**, **뽀모도로 리듬(`자유/25-5/50-10`)·브라우저 탭 제목 타이머·Web Audio 종료 차임**, **집중 모드(Zen Mode)**, **방별 투두 체크리스트**
- **공부 기록·성취 대시보드**: 완료 기록(과목 표시)과 KST 기준 오늘·이번 주·이번 달 공부 시간, **일일 목표 게이지(`1h~6h`)**, **연속 공부 스트릭**, **GitHub 스타일 공부 히트맵**
- **실시간 소통**: WebSocket/STOMP 채팅, 채팅 기록 조회, 접속자·공부 상태 확인, **조용한 응원 리액션(`☕`, `🔥`, `👏`)**
- **방 접근 관리**: 공개/비공개 전환, BCrypt 비밀번호(DB 행 락 밖 검증), 가입 시도 제한, 강퇴·밴·밴 해제
- **YouTube 같이보기**: URL/영상 메타데이터 검증(프론트엔드 `/playlist` URL 사전 가드 포함), 공동 재생목록, 수동 재생 동기화, FIFO 자동재생, **IFrame 언마운트 없는 오디오 집중 모드**
- **재생 일관성**: `revision` 충돌 검사, 종료·건너뛰기·취소 이력, 방장 오프라인 30초 유예 및 서버 시작 시 복구
- **디자인 시스템**: Warm Espresso 테마 적용

### 현재 영상 신청 정책

| 항목 | 공개 방 | 비공개 방 |
| --- | --- | --- |
| 영상 길이 상한 | 없음 | 없음 |
| 회원당 활성 대기열 항목 | 최대 3개 | 최대 5개 |
| 방 전체 활성 대기열 항목 | 최대 20개 | 최대 30개 |
| 성공한 신청 사이의 간격 | 30초 | 10초 |

QUEUED와 PLAYING을 합산합니다. 길이를 확인할 수 없거나 0 이하인 영상, 진행 중/예정된 라이브, 접근 불가 또는 외부 재생 불가 영상은 거절합니다. 같은 영상의 중복 신청과 권한 검사는 별도로 적용합니다. 정책 원본은 [StudyRoomVideoRequestPolicy.java](backend/src/main/java/com/notgae/backend/studyroom/watch/service/StudyRoomVideoRequestPolicy.java)입니다.

### 요청과 상태 변경 흐름

```mermaid
flowchart LR
    UI[React 화면] --> API[REST API / 세션 인증]
    API --> Service[권한·입력·revision 검사]
    Service --> DB[(PostgreSQL)]
    Service --> Cache[(Redis 캐시·가입 제한)]
    Service --> YT[YouTube Data API]
    Service --> Event[커밋 후 변경 이벤트]
    Event --> WS[WebSocket / STOMP]
    WS --> UI
    UI --> Refresh[서버 스냅샷 재조회]
    Refresh --> API
```

실시간 registry와 STOMP simple broker는 서버 프로세스 메모리에 있습니다. Redis는 캐시/가입 제한에 사용하며, 현재 설정에 Redis 기반 분산 STOMP 브로커나 Spring Session 저장소는 없습니다.

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| Frontend | React 19, TypeScript 6, Vite 8, React Router 7, Bootstrap 5 |
| Backend | Java 21, Spring Boot 4.1.1, Spring Security, Spring Data JPA |
| 인증 | OAuth2 Client, HTTP 세션 |
| 데이터 | PostgreSQL, Flyway, Redis 7.4 |
| 실시간 통신 | Spring WebSocket, STOMP, @stomp/stompjs |
| 실행 환경 | Docker Compose, Nginx |
| 테스트 | JUnit, Spring Boot Test, Testcontainers, Node.js Test Runner |

## 프로젝트 구조

```text
.
├── backend/
│   ├── src/main/java/com/notgae/backend/
│   │   ├── auth/           # OAuth2 인증
│   │   ├── member/         # 회원
│   │   ├── studyroom/      # 스터디룸, 접근 관리
│   │   │   └── watch/      # YouTube 같이보기, 재생목록, 동기화 재생, 복구
│   │   ├── studysession/   # 공부 세션(과목 태그)과 통계
│   │   └── realtime/       # 채팅, 응원 리액션, 접속자, 공부 상태, STOMP 보안
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── application-prod.yml
│   │   └── db/migration/   # Flyway 마이그레이션 (V1 ~ V13)
│   └── src/test/
├── frontend/
│   ├── src/
│   │   ├── pages/          # 페이지
│   │   ├── components/     # 공통 UI
│   │   ├── features/       # 공부·테마 기능
│   │   ├── services/       # API와 실시간 통신
│   │   └── router/         # 라우팅
│   ├── tests/
│   └── nginx.conf
├── .env.example
└── docker-compose.yml
```

## 빠르게 시작하기

### 1. 준비 사항

- Docker Engine 또는 Docker Desktop과 Docker Compose
- 접속 가능한 PostgreSQL 데이터베이스
- Google·네이버 OAuth 애플리케이션의 Client ID와 Client Secret

Compose는 프론트엔드, 백엔드, Redis를 실행합니다. **PostgreSQL은 포함되어 있지 않으므로 별도로 준비해야 합니다.** Docker로 실행할 때는 호스트에 Java와 Node.js를 설치할 필요가 없습니다.

### 2. 환경변수 설정

저장소 루트에서 `.env.example`을 `.env`로 복사하고 값을 입력합니다. 기존 `.env`가 있다면 덮어쓰지 않고 필요한 항목만 확인합니다.

```powershell
# Windows PowerShell
Copy-Item .env.example .env
```

```bash
# macOS / Linux
cp .env.example .env
```

| 변수 | 설명 |
| --- | --- |
| `DB_USERNAME` | PostgreSQL 사용자 이름 |
| `DB_PASSWORD` | PostgreSQL 비밀번호 |
| `GOOGLE_CLIENT_ID` | Google OAuth Client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth Client Secret |
| `NAVER_CLIENT_ID` | 네이버 OAuth Client ID |
| `NAVER_CLIENT_SECRET` | 네이버 OAuth Client Secret |
| `SPRING_DATASOURCE_URL` | 선택: 기본 JDBC URL 대신 사용할 PostgreSQL 연결 주소 |
| `YOUTUBE_DATA_API_KEY` | 영상 신청 시 YouTube 메타데이터 검증에 사용. 기본 빈 값이면 신청 검증 실패 |
| `PLAYLIST_COMPLETION_SCHEDULER_ENABLED` | 기본 `false`. 서버 시각 기준 영상 완료와 유휴 방의 다음 영상 시작 스캔 |
| `PLAYLIST_OWNER_OFFLINE_ENABLED` | 기본 `false`. 방장 연결 해제 후 유예 처리 |
| `PLAYLIST_STARTUP_RECOVERY_ENABLED` | 기본 `false`. 시작 시 재생 상태 복구와 완료 전 요청 게이트 |

세 재생 기능 플래그는 독립적입니다. `.env.example`에는 현재 DB/OAuth 예시만 있으므로 필요한 선택 항목은 별도로 설정합니다. 전체 기본값과 설정 간 관계는 [설정 문서](docs/CONFIGURATION.md)를 참고하세요.

기본 데이터베이스 주소는 `backend/src/main/resources/application.yml`에 설정되어 있습니다. 다른 데이터베이스를 사용하려면 루트 `.env`에 다음 변수를 추가합니다.

```dotenv
SPRING_DATASOURCE_URL=jdbc:postgresql://YOUR_DB_HOST:5432/YOUR_DB_NAME
```

컨테이너 안의 `localhost`는 컨테이너 자신을 가리킵니다. 호스트에서 실행 중인 DB를 연결할 경우 Docker 환경에서 접근 가능한 주소를 사용해야 합니다.

백엔드 시작 시 Flyway가 마이그레이션을 적용하고 JPA가 스키마를 검증합니다. 개발용 데이터베이스를 준비하고, 기존 데이터베이스를 연결한다면 스키마와 마이그레이션 호환성을 먼저 확인하세요.

### 3. OAuth 콜백 등록

Google·네이버 개발자 콘솔에 실행 환경에 맞는 콜백 URL을 등록합니다.

| 제공자 | Docker Compose 기준 콜백 URL |
| --- | --- |
| Google | `http://localhost:3000/login/oauth2/code/google` |
| 네이버 | `http://localhost:3000/login/oauth2/code/naver` |

Vite 개발 서버를 사용할 때는 실제 접속 포트에 맞춰 등록합니다. 기본 포트는 `5173`입니다.

### 4. 실행

저장소 루트에서 실행합니다.

```bash
docker compose up -d --build
docker compose ps
```

- 서비스: [http://localhost:3000](http://localhost:3000)
- Swagger UI: [http://localhost:3000/swagger-ui/index.html](http://localhost:3000/swagger-ui/index.html)
- OpenAPI: [http://localhost:3000/v3/api-docs](http://localhost:3000/v3/api-docs)

브라우저 요청은 Nginx를 통해 백엔드로 전달됩니다. 백엔드 `8080`과 Redis `6379`는 Compose 내부에서만 노출되며 호스트 포트에 연결되어 있지 않습니다.

```bash
# 백엔드 로그 확인
docker compose logs -f backend

# 종료
docker compose down
```

## 로컬 개발

Docker 전체 실행 대신 백엔드와 Vite 개발 서버를 각각 실행할 수도 있습니다.

### 백엔드

Java 21, PostgreSQL, 접근 가능한 Redis가 필요합니다. 위 환경변수들을 IDE 실행 설정 또는 셸 환경변수로 주입한 뒤 실행합니다.

**로컬 `bootRun`은 `.env` 파일을 자동으로 읽지 않습니다.** 루트 `.env`를 백엔드에 주입하는 동작은 Docker Compose의 `env_file` 설정입니다.

Redis 기본 연결은 `localhost:6379`이며, `SPRING_DATA_REDIS_HOST`와 `SPRING_DATA_REDIS_PORT`로 변경할 수 있습니다. Compose의 Redis에는 호스트 포트 매핑이 없으므로 로컬 백엔드용 Redis는 별도로 접근 가능하게 준비해야 합니다.

```powershell
cd backend
.\gradlew.bat bootRun
```

macOS/Linux에서는 `./gradlew bootRun`을 사용합니다. 백엔드 기본 포트는 `8080`입니다.

### 프론트엔드

Node.js 22.12 이상인 22.x 환경과 npm을 준비합니다.

```bash
cd frontend
npm ci
npm run dev
```

Vite가 출력하는 주소로 접속합니다. 기본 주소는 [http://localhost:5173](http://localhost:5173)이며, `/api`, `/oauth2`, `/login/oauth2`, `/ws` 요청은 `localhost:8080`으로 프록시됩니다.

## 주요 화면

| 경로 | 화면 |
| --- | --- |
| `/` | 홈 및 내 공부 상태 |
| `/login` | 소셜 로그인 |
| `/study-rooms` | 스터디룸 목록 |
| `/study-rooms/new` | 스터디룸 생성 |
| `/study-rooms/:roomId` | 스터디룸 상세, 타이머, 채팅 및 참여자 상태 |
| `/my-study` | 내 공부 기록·통계 |

기존 `/study` 경로는 `roomId` 쿼리 값에 따라 스터디룸 또는 `/my-study`로 이동합니다.

## 빌드 및 테스트

프론트엔드:

```bash
cd frontend
npm run lint
npm test
npm run build
```

백엔드:

```powershell
cd backend
.\gradlew.bat test
.\gradlew.bat bootJar
```

macOS/Linux에서는 `./gradlew`를 사용합니다. 백엔드의 PostgreSQL 통합 테스트는 Testcontainers를 사용하므로 실행 가능한 Docker 환경이 필요합니다.

실제 OAuth 로그인, 서로 다른 계정의 방장·회원 권한, 다중 브라우저의 채팅과 공부 상태 동기화는 실제 실행 환경에서도 확인해야 합니다.

### 확인된 최근 검증 범위

2026-11-29 PR #40(`bd7df32`, Warm Espresso 테마 + `/playlist` 가드 + Phase 1~3) 머지 기준 검증 결과입니다.

- **프론트엔드 단위 테스트 (`npm test`)**: **202 / 202 PASS**
- **프론트엔드 린트 (`npm run lint`)**: **PASS** (0 errors, 0 warnings)
- **프론트엔드 프로덕션 빌드 (`npm run build`)**: **PASS** (`tsc -b && vite build`)
- **실제 Chrome 브라우저 테스트 (Phase 1 완료 시점)**: `roomPlayerRemount` (5/5), `post12ReconnectAndResume` (3/3), `post14PerfAndCleanup` (3/3) **PASS**
- **백엔드 컨텍스트·스키마 통합 테스트 (`BackendApplicationTests`, Testcontainers PostgreSQL/Redis)**: **PASS** (`V1`~`V13` Flyway 적용 + Hibernate `ddl-auto: validate`)
- **백엔드 전체 테스트 (`.\gradlew.bat test`)**: 805개 중 804개 통과, 유일한 실패(`StudySessionControllerTest#start_authenticated`) 수정 후 `StudySessionControllerTest` + `StudyRoomReactionUnitTest` 재실행 **PASS** (해당 3줄 수정 후 805개 전체 재실행은 미실행)

문서 생성과 파일/링크 누락 검사는 [상세 문서 안내](docs/README.md)의 명령을 사용합니다.

## 환경설정 및 보안

- 실제 `.env`, 인증서·개인 키, 빌드 산출물은 Git에 포함하지 않습니다. 환경변수 예시는 비밀값이 없는 `.env.example`로 공유합니다.
- 프론트엔드의 `VITE_*` 변수는 클라이언트 번들에 포함될 수 있으므로 DB 비밀번호나 OAuth Client Secret을 넣지 않습니다.
- 인증은 서버 세션과 쿠키를 사용하며, Spring Security 기본 정책은 `.anyRequest().denyAll()`을 유지합니다. CSRF 실패 응답은 토큰 값을 노출하지 않는 고정 `ProblemDetail`(403) 계약을 따릅니다.
- 프로덕션 프로파일(`application-prod.yml`) 및 `frontend/nginx.conf`에서는 Swagger UI/OpenAPI 문서를 차단하며, `geo $trusted_proxy` 기반 Forwarded 헤더 전달을 적용합니다.
- 운영 배포 전에는 HTTPS·세션 쿠키(`Secure`/`SameSite`), 외부 PostgreSQL 연결 정보, YouTube Data API 키, 재생 기능 플래그 활성화 여부를 확인해야 합니다.

프론트엔드 구현 상세와 기존 검증 기록은 [frontend/README.md](frontend/README.md)를 참고하세요. 화면 경로는 현재 라우터와 이 문서의 주요 화면 표를 기준으로 합니다.
