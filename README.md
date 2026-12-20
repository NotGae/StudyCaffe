# StudyCaffe

> 함께 공부하는 온라인 스터디 카페 — **실시간 집중 타이머 · STOMP 채팅 · YouTube 같이보기 동기화 · 풀스택 운영 자동화**

- **Live Service:** https://studycaffe.site
- **Architecture:** Spring Boot 4.1 (Java 21) · React 19 (TypeScript / Vite 8) · PostgreSQL (Supabase) · Redis 7.4 · Docker · Caddy · GitHub Actions (GHCR) · PLG Monitoring

StudyCaffe는 스터디룸에 모여 공부 시간을 기록하고, 실시간 채팅·접속 상태·YouTube 같이보기 재생목록을 동기화하는 온라인 스터디 카페 웹 애플리케이션입니다. 단순 기능 구현을 넘어 **동시성 제어, 보안 불변식, ARM64 클라우드 무인 배포(CI/CD), 관측성(Observability) 스택**까지 실제 서비스 운영 기준으로 설계·구축했습니다.

---

## 목차

- [주요 기능](#주요-기능)
- [시스템 및 운영 아키텍처](#시스템-및-운영-아키텍처)
- [핵심 엔지니어링 및 트러블슈팅](#핵심-엔지니어링-및-트러블슈팅)
- [기술 스택](#기술-스택)
- [프로젝트 구조 및 상세 문서](#프로젝트-구조-및-상세-문서)
- [화면 구성](#화면-구성)
- [로컬 실행 및 테스트](#로컬-실행-및-테스트)
- [보안 및 운영 체크리스트](#보안-및-운영-체크리스트)

---

## 주요 기능

- **소셜 로그인 & 세션 보안**: Google · 네이버 OAuth2 로그인, DB `Member.role` 권한 매핑, `HttpOnly`/`Secure`/`SameSite=Lax` 세션 쿠키, CSRF 방어
- **스터디룸 & 접근 제어**: 공개/비공개 방 생성·탐색(카테고리 태그·필터 칩), 방장 1줄 고정 공지, BCrypt 비밀번호 입장(시도 횟수 제한), 강퇴·밴·밴 해제
- **집중 타이머 & Focus UX**: 서버 상태 기반 시작·일시정지·재개·종료, 과목 태그, 뽀모도로 리듬(`자유`/`25-5`/`50-10`), 탭 제목 타이머·Web Audio 종료 차임, 집중 모드(Zen Mode), 방별 투두 체크리스트
- **공부 기록 & 성취 대시보드**: KST 기준 일/주/월 공부 통계, 일일 목표 게이지(`1h~6h`), 연속 공부 스트릭, GitHub 스타일 공부 히트맵
- **실시간 소통 (WebSocket / STOMP)**: 실시간 채팅·히스토리 조회, 참여자 접속·공부 상태 실시간 동기화, 조용한 응원 리액션(`☕`, `🔥`, `👏`)
- **YouTube 같이보기 동기화**: YouTube Data API 메타데이터 검증(`/playlist` URL 가드 포함), 공동 재생목록(FIFO 자동재생·수동 동기화), `revision` 기반 충돌 방지, **IFrame 언마운트 없는 오디오 집중 모드**, 방장 오프라인 30초 유예 및 서버 기동 시 자동 복구

---

## 시스템 및 운영 아키텍처

### 1. 프로덕션 인프라 · 보안 · 관측성 구조

```mermaid
flowchart TB
    User[Browser / Client] -->|HTTPS 443| Caddy[Caddy - Auto Let's Encrypt TLS]
    Caddy -->|127.0.0.1:3000 + X-Forwarded-*| Nginx[Docker Nginx - SPA / Reverse Proxy / real_ip / Rate Limit]
    Nginx -->|/api, /oauth2, /ws| Backend[Spring Boot :8080]
    Backend --> DB[(Supabase PostgreSQL - Flyway V1~V14 + RLS)]
    Backend --> Redis[(Redis 7.4 - Cache / Rate Limit)]
    Backend --> YT[YouTube Data API]

    subgraph Observability[OCI Internal Monitoring Stack - studycaffe-net]
        Backend -.->|:8081 /actuator/prometheus| Prom[Prometheus - 15d]
        NodeExp[Node Exporter] --> Prom
        Promtail[Promtail - Docker Socket] --> Loki[Loki - 7d]
        Prom --> Grafana[Grafana - 127.0.0.1:3001 SSH Tunnel Only]
        Loki --> Grafana
    end
```

### 2. CI/CD 자동 배포 파이프라인 ([deploy.yml](.github/workflows/deploy.yml))

```mermaid
flowchart LR
    Push[git push main] --> Build[GitHub Actions - QEMU linux/arm64 Build]
    Build --> GHCR[GHCR - Private ARM64 Images]
    GHCR --> SSH[SSH Deploy to OCI Ampere A1]
    SSH --> Compose[docker compose pull & up -d]
```

- **OCI Ampere A1 (ARM64, 4 OCPU / 24GB RAM, `ap-tokyo-1`)** 위에 소스코드 없이 `docker-compose.yml`과 `.env`(`chmod 600`)만으로 이미지 기반 무인 배포
- 배포 시 단기 `GITHUB_TOKEN`을 SSH stdin으로 전달해 GHCR 로그인 후 즉시 로그아웃(`docker logout`)하여 서버에 장기 PAT를 남기지 않음
- 호스트 OS에는 `fail2ban` (`sshd`, `systemd` backend)을 활성화하고, 외부 포트는 `22`, `80`, `443`만 개방

---

## 핵심 엔지니어링 및 트러블슈팅

### 1. Flyway `V14` RLS 마이그레이션 자기 데드락(Self-Deadlock) 진단 및 해결
- **문제**: Supabase Data API 방어를 위해 `public` 스키마 전 테이블에 RLS를 활성화하는 `V14` 마이그레이션 추가 후, 운영 기동 및 CI Testcontainers 테스트가 `V14` 적용 단계에서 무한 대기 발생.
- **원인**: Flyway는 마이그레이션 중 별도 커넥션으로 `flyway_schema_history` 테이블에 락을 보유하는데, `V14`의 `pg_tables` 루프가 `flyway_schema_history`까지 포함해 `ALTER TABLE ... ENABLE ROW LEVEL SECURITY`(`ACCESS EXCLUSIVE` 락 필요)를 실행하면서 자기 데드락이 발생.
- **해결**: [V14__enable_rls_on_public_tables.sql](backend/src/main/resources/db/migration/V14__enable_rls_on_public_tables.sql)에서 `AND tablename <> 'flyway_schema_history'` 조건을 추가해 데드락을 완전히 제거.

### 2. 이중 프록시(Caddy → Nginx) 환경의 `X-Forwarded-For` 위조 방어 및 실IP 복원
- **문제**: Caddy 앞단 배치 후 Docker Nginx 접속 로그(Grafana Loki)에 실제 사용자 IP 대신 프록시 IP(`172.18.0.1`)만 기록됨.
- **고려 사항**: 단순 `set_real_ip_from`만 추가하면 `$remote_addr`가 외부 공인 IP로 치환되면서 기존 `geo $trusted_proxy`가 실패해 `X-Forwarded-Proto: https` 신뢰가 깨지고 OAuth2 콜백이 `http://`로 망가지는 함정이 존재.
- **해결**: [frontend/nginx.conf](frontend/nginx.conf)에서 `geo $realip_remote_addr $trusted_proxy`로 실제 TCP 피어(Caddy) 기준 HTTPS 신뢰를 유지하고, 신뢰 프록시 대역 한정 `set_real_ip_from` + `real_ip_recursive on` + IP 기반 `limit_req`(`429`)를 적용. 외부에서 위조 `X-Forwarded-For: 1.2.3.4` 헤더를 주입해도 실제 공인 IP만 기록됨을 실서버에서 검증.

### 3. `.anyRequest().denyAll()` 보안 불변식을 유지한 Prometheus 메트릭 격리
- **문제**: Spring Boot Actuator `/actuator/prometheus`를 추가했을 때 기본 포트(`8080`)에 열면 외부 노출 위험이 있고, 닫으면 Prometheus가 `401`로 수집 실패.
- **해결**: [application-prod.yml](backend/src/main/resources/application-prod.yml)에서 `management.server.port=8081`로 관리 포트를 분리하고, [SecurityConfig.java](backend/src/main/java/com/notgae/backend/config/SecurityConfig.java)에서 `request.getLocalPort() == managementPort` 조건으로 내부 Docker 네트워크(`studycaffe-net`)의 `8081` 포트 `/actuator/health`, `/actuator/prometheus`만 허용. 외부 `8080` 포트 및 Nginx의 차단 불변식을 100% 유지.

### 4. DB 락 경합 최소화 및 동시성 설계
- **BCrypt 락 밖 검증**: 비공개 방 입장 시 CPU 비용이 큰 BCrypt 비밀번호 검증을 방 행 락 밖에서 수행하도록 `TransactionTemplate` 3단계 분리.
- **채팅 `FOR SHARE` 락**: 실시간 채팅 전송 시 방 행 락을 `PESSIMISTIC_READ`(`FOR SHARE`)로 유지해 동시 채팅 처리량을 확보하면서도 방 폐쇄·강퇴·소속 정합성 보장.
- **재생목록 `revision` 충돌 제어 & 방장 오프라인 복구**: `StudyRoomOwnerConnectionRegistry` 락프리 스냅샷 조회, 방장 이탈 30초 유예 및 ABA/재진입 보호, `AFTER_COMMIT` 이벤트 발행 실패 격리.

### 5. 프론트엔드 세션·플레이어 생명주기 안정화
- `BroadcastChannel` ref 재사용으로 멀티탭 self-echo 방지, `focus`/`pageshow`/`visibilitychange` 복귀 버스트 250ms 병합.
- STOMP 재연결 시 YouTube 플레이어·재생목록 불필요 리마운트 방지, 오디오 집중 모드 전환 시 IFrame 언마운트 없이 재생 유지, 공용 1초 타이머(`subscribeStudyTick`) 및 `Intl.DateTimeFormat` 모듈 스코프 재사용.

---

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| **Backend** | Java 21, Spring Boot 4.1.1, Spring Security (OAuth2 Client), Spring Data JPA, WebSocket / STOMP, Actuator / Micrometer |
| **Frontend** | React 19, TypeScript 6, Vite 8, React Router 7, Bootstrap 5, `@stomp/stompjs`, YouTube IFrame API |
| **Data** | PostgreSQL 17 (Supabase, RLS), Flyway (`V1~V14`), Redis 7.4 |
| **Infra & CI/CD** | Oracle Cloud (Ampere A1 ARM64), Docker Compose, Caddy (Auto HTTPS), Nginx, GitHub Actions, GHCR, `fail2ban` |
| **Observability** | Prometheus, Grafana, Loki, Promtail, Node Exporter |
| **Test** | JUnit 5, Spring Boot Test, Testcontainers (PostgreSQL / Redis), Node.js Test Runner, ESLint |

---

## 프로젝트 구조 및 상세 문서

```text
.
├── .github/workflows/
│   └── deploy.yml              # ARM64 빌드 → GHCR 푸시 → OCI SSH 자동 배포
├── backend/
│   ├── src/main/java/com/notgae/backend/
│   │   ├── auth/               # OAuth2 인증 및 CSRF
│   │   ├── config/             # SecurityConfig, Redis, 스케줄러
│   │   ├── member/             # 회원 도메인
│   │   ├── studyroom/          # 스터디룸, 접근 제어, watch(YouTube 동기화·복구)
│   │   ├── studysession/       # 공부 세션(과목 태그) 및 통계
│   │   └── realtime/           # STOMP 채팅, 리액션, 접속자, Handshake/Channel 인터셉터
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── application-prod.yml
│   │   └── db/migration/       # Flyway 마이그레이션 (V1 ~ V14)
│   └── src/test/
├── frontend/
│   ├── src/
│   │   ├── pages/              # 홈, 스터디룸, 공부 기록, 로그인, 개인정보처리방침, 이용약관
│   │   ├── components/         # 채팅, 플레이어, 재생목록, 접속자, 투두
│   │   ├── features/           # 집중 타이머, 테마
│   │   ├── services/           # REST API, CSRF, STOMP 클라이언트
│   │   └── router/
│   ├── tests/                  # Node.js 단위 테스트 (202개)
│   └── nginx.conf              # SPA, 리버스 프록시, real_ip, Rate Limit, Swagger 차단
├── docs/                       # 상세 아키텍처·설정·흐름 문서
├── .env.example
└── docker-compose.yml
```

| 상세 문서 | 내용 |
| --- | --- |
| [설정 파일 전체 설명](docs/CONFIGURATION.md) | Spring Config, 환경변수, Docker, Vite/Nginx, DB 마이그레이션 |
| [기능별 처리 흐름](docs/LOGIC.md) | 인증, 방 가입·권한, 공부 시간, 실시간 통신, 영상 신청·재생·복구 |
| [상세 문서 색인](docs/README.md) | 패키지별 레퍼런스 문서 색인 |

---

## 화면 구성

| 경로 | 화면 |
| --- | --- |
| `/` | 홈 및 내 공부 상태 |
| `/login` | 소셜 로그인 (Google · 네이버) |
| `/study-rooms` | 스터디룸 탐색 (카테고리 태그 · 필터) |
| `/study-rooms/new` | 스터디룸 생성 |
| `/study-rooms/:roomId` | 스터디룸 (타이머 · 채팅 · 접속자 · YouTube 같이보기 · 투두) |
| `/my-study` | 내 공부 기록 · 통계 · 히트맵 |
| `/privacy` | 개인정보처리방침 |
| `/terms` | 서비스 이용약관 |

---

## 로컬 실행 및 테스트

### 1. 환경변수 설정
```powershell
Copy-Item .env.example .env
```

| 변수 | 설명 |
| --- | --- |
| `DB_USERNAME` / `DB_PASSWORD` | PostgreSQL 계정 정보 (`SPRING_DATASOURCE_URL`로 주소 변경 가능) |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | Google OAuth2 키 |
| `NAVER_CLIENT_ID` / `NAVER_CLIENT_SECRET` | 네이버 OAuth2 키 |
| `YOUTUBE_DATA_API_KEY` | YouTube 영상 메타데이터 검증용 API 키 |
| `PLAYLIST_COMPLETION_SCHEDULER_ENABLED` | 서버 시각 기준 영상 완료 및 다음 영상 자동 시작 (`true`/`false`) |
| `PLAYLIST_OWNER_OFFLINE_ENABLED` | 방장 오프라인 30초 유예 처리 (`true`/`false`) |
| `PLAYLIST_STARTUP_RECOVERY_ENABLED` | 서버 기동 시 재생 상태 복구 및 완료 전 요청 게이트 (`true`/`false`) |

OAuth 콜백 URL (로컬 Docker Compose 기준):
- Google: `http://localhost:3000/login/oauth2/code/google`
- 네이버: `http://localhost:3000/login/oauth2/code/naver`

### 2. Docker Compose 실행
```bash
docker compose up -d --build
# 접속: http://localhost:3000
```

### 3. 검증 명령 및 최근 확인 결과
```bash
# Frontend
cd frontend && npm run lint && npm test && npm run build

# Backend (Testcontainers 사용 — Docker 실행 필요)
cd backend && ./gradlew test
```

- **프론트엔드 (`npm run lint`, `npm test`, `npm run build`)**: 린트 0 errors, **202 / 202 단위 테스트 PASS**, Vite 프로덕션 빌드 PASS
- **백엔드 보안 테스트 (`Post15SecurityAndConsistencyTest`)**: `.anyRequest().denyAll()` 및 포트 분리 정책 **PASS**
- **Nginx 설정 검증 (`nginx -t`, `nginxinc/nginx-unprivileged:1.27-alpine`)**: `real_ip` + `limit_req` 문법 **PASS**
- **실운영 검증 (`https://studycaffe.site`)**: Let's Encrypt HTTPS `HTTP/2 200`, `www` 301 리다이렉트, Swagger/OpenAPI `404` 차단, Google/Naver OAuth2 `https://` 콜백 및 `Secure; HttpOnly; SameSite=Lax` 쿠키, `X-Forwarded-For` 위조 방어 및 실IP 로깅, Prometheus `oci-host` & `studycaffe-backend` `UP` 확인

---

## 보안 및 운영 체크리스트

- `.env`, 개인 키, 인증서는 Git에 포함하지 않으며 `.env.example`만 공유합니다.
- `SecurityConfig` 기본 정책은 `.anyRequest().denyAll()`을 유지하고, CSRF 실패 시 토큰 값을 노출하지 않는 고정 `ProblemDetail`(403)을 반환합니다.
- 프로덕션(`application-prod.yml`, `frontend/nginx.conf`)에서는 Swagger UI/OpenAPI 경로를 `404`로 차단합니다.
- Grafana(`127.0.0.1:3001`), Prometheus, Loki, Actuator(`8081`), Redis(`6379`)는 외부에 노출하지 않고 내부 Docker 네트워크 및 SSH 터널로만 접근합니다.
