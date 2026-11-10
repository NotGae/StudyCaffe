# 설정 파일·마이그레이션 전체 안내

[문서 안내](README.md) · [전체 경로 목록](reference/files.md)

2026-11-09 로컬 소스 기준. 아래 값은 설정 파일/코드의 기본값이며 실제 실행 환경의 환경변수나 IDE override 값은 아니다. 실제 `.env` 내용은 이 문서에 수록하지 않았다.

## Spring Java Config 전부

| 파일 / 패키지 | 메소드·빈 | 적용 로직 |
| --- | --- | --- |
| `config/JpaAuditingConfig.java` | 직접 선언 메소드 없음 | `@EnableJpaAuditing`; BaseTimeEntity 감사 필드 자동 설정 |
| `config/PlaylistSchedulingConfig.java` | 직접 선언 메소드 없음 | `@EnableScheduling`; 개별 작업의 조건부 빈과 실행 주기는 별도 |
| `config/RedisConfig.java` | `cacheManager(RedisConnectionFactory)` | 기본 TTL 10분·null 제외; `studyRoomDetail`은 5분·StudyRoomResponse JSON; transactionAware |
| `config/RoomPasswordConfig.java` | `passwordEncoder()` | BCryptPasswordEncoder(12) |
| `config/SecurityConfig.java` | `securityFilterChain(HttpSecurity)` | OAuth2 로그인·HTTP 세션·경로별 권한·401·로그아웃 설정 |
| `config/StudyRoomOwnerOfflineSchedulingConfig.java` | `ownerOfflineGraceTaskScheduler()` | owner-offline.enabled=true에만 생성. 풀 2개, `owner-offline-` 이름, 취소 작업 제거, 종료 시 완료 대기 안 함 |
| `config/TimeConfig.java` | `clock()` | Clock.systemUTC() |
| `realtime/config/WebSocketConfig.java` | `registerStompEndpoints`, `configureMessageBroker`, `configureClientInboundChannel`, `configureWebSocketTransport` | `/ws` same-origin STOMP, `/app`, simple `/topic` 브로커, StompInboundGuard, 실제 소켓 registry 등록·해제 |
| `studyroom/youtube/YoutubeDataApiConfig.java` | `youtubeDataRestClient`, `youtubeVideoMetadataClient` | Google APIs base URL, 연결 3초·읽기 5초, youtube.data-api-key 주입 |

실제 선언·파라미터·콜백은 [config](reference/backend-config.md), [realtime](reference/backend-realtime.md), [studyroom](reference/backend-studyroom.md)에 모두 있다. 위 경로는 `backend/src/main/java/com/notgae/backend/` 기준이다.

### SecurityConfig 상세

- `/oauth2/**`, `/login/oauth2/**`, `/error`, Swagger/OpenAPI 경로는 공개다.
- `/ws`와 하위 경로는 인증이 필요하다.
- `GET /api/study-rooms/members/me`는 인증이 필요하다. 방 목록과 단일 방 GET은 SecurityFilterChain에서 공개 허용한다. 세부 도메인 공개 정책은 서비스가 추가 적용한다.
- 나머지 `/api/study-rooms/**`, `/api/**`는 인증이 필요하다.
- OAuth 사용자 서비스는 CustomOAuth2UserService이며 성공 후 `/`로 이동한다.
- `/api/logout`은 세션 무효화·인증 삭제·JSESSIONID 삭제 후 204를 반환한다.
- 인증되지 않은 보호 요청은 401을 반환한다. 저장된 요청 캐시는 NullRequestCache다.
- 현재 CSRF는 비활성화되어 있다. 문서는 이 동작을 기록하며 이번 작업에서 보안 정책을 변경하지 않았다.

## application.yml 전체 설정 그룹

원본: [application.yml](../backend/src/main/resources/application.yml)

| 키 | 기본값 / 공급원 | 의미 |
| --- | --- | --- |
| `logging.level.org.hibernate.SQL` | DEBUG | SQL 로깅 |
| `logging.level.org.hibernate.orm.jdbc.bind` | TRACE | SQL 바인딩 값 로깅 |
| `logging.level.org.hibernate.stat` | DEBUG | Hibernate 통계 로깅 |
| `notgae.playlist.completion.enabled` | `${PLAYLIST_COMPLETION_SCHEDULER_ENABLED:false}` | 완료/유휴 방 스캔 스케줄러 생성 여부 |
| `notgae.playlist.completion.fixed-delay-ms` | 1000 | 실행 완료 이후 다음 tick까지 지연 |
| `notgae.playlist.completion.initial-delay-ms` | 10000 | 첫 실행 지연 |
| `notgae.playlist.completion.batch-size` | 100 | 한 번에 읽는 방 수, 생성자에서 1~1000 검증 |
| `notgae.playlist.owner-offline.enabled` | `${PLAYLIST_OWNER_OFFLINE_ENABLED:false}` | 방장 오프라인 유예 조정기 및 전용 스케줄러 |
| `notgae.playlist.owner-offline.grace-seconds` | 30 | 마지막 연결 해제 후 유예 |
| `notgae.playlist.owner-offline.retry-seconds` | 2 | 유예 만료 처리 실패의 재시도 간격 |
| `notgae.playlist.recovery.enabled` | `${PLAYLIST_STARTUP_RECOVERY_ENABLED:false}` | 기동 복구 및 완료 전 게이트 |
| `notgae.playlist.recovery.batch-size` | 100 | 복구 대상 방 조회 배치, 1~1000 |
| `spring.data.redis.host` | `${SPRING_DATA_REDIS_HOST:localhost}` | Redis 주소 |
| `spring.data.redis.port` | `${SPRING_DATA_REDIS_PORT:6379}` | Redis 포트 |
| `spring.data.redis.timeout` | 3s | Redis 연결/명령 관련 타임아웃 설정 |
| `spring.cache.type` | redis | 캐시 제공자 |
| `spring.cache.redis.time-to-live` | 10m | YAML 캐시 기본 TTL; 실제 CacheManager 빈 설정도 확인 |
| `spring.cache.redis.cache-null-values` | false | null 캐시 제외 |
| `spring.cache.redis.repositories.enabled` | false | 파일에 존재하는 키. 일반적인 Redis repository 설정 위치와 다르므로 이 키만으로 repository 비활성화가 적용됐다고 단정하지 않음 |
| `spring.application.name` | backend | 애플리케이션 이름 |
| `spring.datasource.url` | 소스에 지정된 Supabase PostgreSQL JDBC 주소 | 환경변수 `SPRING_DATASOURCE_URL`로 override 가능 |
| `spring.datasource.username/password` | DB_USERNAME / DB_PASSWORD | DB 접속 정보 |
| `spring.datasource.driver-class-name` | org.postgresql.Driver | PostgreSQL 드라이버 |
| Google OAuth registration | GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET, email/profile | Google 인증 등록 |
| Naver OAuth registration | NAVER_CLIENT_ID / NAVER_CLIENT_SECRET, authorization_code, name/email | Naver 인증 등록 |
| 양쪽 redirect-uri | `{baseUrl}/login/oauth2/code/{provider}` | 프록시를 거친 실제 baseUrl/콜백 설정과 일치 필요 |
| Naver provider | nid.naver.com authorize/token, openapi.naver.com `/v1/nid/me`, response 속성 | 인가·토큰·사용자 정보 엔드포인트와 사용자 이름 속성 |
| `spring.jpa.hibernate.ddl-auto` | validate | 엔티티와 기존 스키마 일치 검사. 테이블 생성은 Flyway |
| `spring.jpa.open-in-view` | false | 뷰 단계의 영속성 컨텍스트 유지 안 함 |
| `spring.jpa.properties.hibernate.format_sql` | true | SQL 표시 형식 |
| `spring.jpa.properties.hibernate.generate_statistics` | true | Hibernate 통계 수집 |
| `spring.jpa.properties.hibernate.jdbc.time_zone` | UTC | JDBC 시간 기준 |
| `spring.flyway.enabled` | true | 시작 시 마이그레이션 |
| `spring.flyway.locations` | classpath:db/migration | SQL 위치 |
| `spring.flyway.baseline-on-migrate` | false | 기존 DB 자동 baseline 안 함 |
| `server.port` | 8080 | 백엔드 HTTP 포트 |
| `youtube.data-api-key` | `${YOUTUBE_DATA_API_KEY:}` | 외부 영상 정보 검증 키. 빈 값은 검증 요청 시 오류 |

자동재생 ON/OFF는 **방의 DB 상태**이고, 위 세 플래그는 **서버 기능 활성화 설정**이다. 방에서 자동재생을 켜는 것만으로 기본 비활성 스케줄러가 활성화되지는 않는다.

## 루트·백엔드 실행/빌드 설정

| 파일 | 역할·동작 |
| --- | --- |
| [docker-compose.yml](../docker-compose.yml) | backend, frontend, redis 3개 서비스. PostgreSQL은 외부. 프론트만 3000:80 공개; 백엔드 8080/Redis 6379는 내부 expose. Redis healthy 이후 백엔드 시작. restart unless-stopped |
| [.env.example](../.env.example) | DB 사용자/비밀번호, Google/Naver ID·secret의 placeholder 6개. YouTube/재생 기능 플래그는 아직 예시 파일에 없음 |
| 루트 `.env` | Compose의 backend `env_file`. 내용 비공개. Compose environment의 Redis host/port가 별도로 지정됨 |
| `backend/.env` | 로컬 IDE 실행용 환경 파일. 자동으로 Gradle/bootRun에 주입되는 것은 아님 |
| [backend/build.gradle](../backend/build.gradle) | Java toolchain 21, Spring Boot 4.1.1, dependency-management 1.1.7. OAuth/Security/Validation/JPA/WebMVC/WebSocket/Redis/Cache/RestClient, PostgreSQL/Flyway, Lombok, Springdoc 3.1.1, JUnit/Testcontainers. test는 JUnit Platform |
| [backend/settings.gradle](../backend/settings.gradle) | 루트 Gradle 프로젝트 이름 backend |
| [gradle-wrapper.properties](../backend/gradle/wrapper/gradle-wrapper.properties) | Gradle 9.5.1 배포 ZIP, GRADLE_USER_HOME 캐시, 10초 네트워크 timeout, retries=0, URL 검증 |
| [backend/gradlew](../backend/gradlew), [gradlew.bat](../backend/gradlew.bat) | Unix/Windows Gradle Wrapper 진입점. JAVA_HOME/Java로 wrapper 실행 |
| `backend/gradle/wrapper/gradle-wrapper.jar` | Wrapper 실행 바이너리. 직접 작성된 앱 메소드 분석 대상 아님 |
| [backend/Dockerfile](../backend/Dockerfile) | Temurin 21 JDK로 dependencies와 bootJar, 21 JRE 이미지에서 app.jar 실행. Dockerfile 자체는 test를 실행하지 않음 |
| [backend/.dockerignore](../backend/.dockerignore) | 캐시·build·IDE·Git·환경변수·키 파일을 Docker context에서 제외 |
| [backend/.gitignore](../backend/.gitignore) | build/cache/IDE/.env 제외, wrapper JAR와 src 내부 특수 경로 예외 |
| [backend/.gitattributes](../backend/.gitattributes) | Git 파일 줄바꿈/속성 정책 |
| [.gitignore](../.gitignore) | 비밀값, 의존성, 산출물, IDE·에이전트 상태 및 별도 paper-fold 프로젝트/배포 묶음 제외 |
| [StudyCaffe_8-6_2-6_local_verify.ps1](../StudyCaffe_8-6_2-6_local_verify.ps1) | `LogDirectory`, `NoAudit` 파라미터. 환경/lockfile 해시 기록 후 npm ci → test → lint → build. 단계별 로그/results.json 저장, 실패 시 중단, finally로 작업 디렉터리 복원 |

Redis Compose 명령은 maxmemory 256mb, allkeys-lru다. healthcheck는 redis-cli ping, 10초 간격·3초 timeout·5회 재시도다. Redis 연결은 캐시와 비공개 방 가입 시도 제한에 사용된다.

## 프론트엔드 설정 전부

| 파일 | 역할·구체 설정 |
| --- | --- |
| [frontend/package.json](../frontend/package.json) | React 19, Router 7, Bootstrap 5, STOMP 7, Leaflet 의존성. dev=Vite, build=tsc -b 후 Vite, lint=ESLint, test=Node 타입 제거 모드의 `tests/*.test.mjs` |
| [frontend/package-lock.json](../frontend/package-lock.json) | npm ci의 정확한 전이 의존성 잠금. package.json 범위와 구별 |
| [frontend/vite.config.ts](../frontend/vite.config.ts) | React + Babel React compiler 플러그인; `/api`, `/oauth2`, `/login/oauth2`, `/ws`를 localhost:8080으로 프록시. `/ws`는 WebSocket 지원 |
| [frontend/tsconfig.json](../frontend/tsconfig.json) | app/node 두 TypeScript 프로젝트 참조 |
| [frontend/tsconfig.app.json](../frontend/tsconfig.app.json) | src, ES2023+DOM, esnext/bundler, react-jsx, noEmit, TS 확장 import, unused/fallthrough 검사 |
| [frontend/tsconfig.node.json](../frontend/tsconfig.node.json) | vite.config.ts, ES2023, Node 타입, nodenext, noEmit, unused/fallthrough 검사 |
| [frontend/eslint.config.js](../frontend/eslint.config.js) | JS/TS 권장, React hooks·refresh 규칙, 브라우저 전역, dist 제외 |
| [frontend/nginx.conf](../frontend/nginx.conf) | 80 포트 SPA, `/api/`, OAuth 콜백·시작 경로, Swagger/OpenAPI 프록시. `/ws` 업그레이드와 장시간 읽기 timeout. SPA fallback=index.html |
| [frontend/Dockerfile](../frontend/Dockerfile) | Node 22 Alpine에서 npm ci/build; Nginx로 dist 제공 |
| [frontend/.dockerignore](../frontend/.dockerignore) | node_modules/dist/IDE/Git/환경변수/키를 이미지 빌드 입력에서 제외 |
| [frontend/.gitignore](../frontend/.gitignore) | 로컬 프론트 산출물·에디터 파일 제외 |
| [frontend/index.html](../frontend/index.html) | React root와 main.tsx 모듈 로드 |
| [frontend/src/config/navigation.ts](../frontend/src/config/navigation.ts) | home/login 경로 상수와 홈 탐색 메뉴 |
| [frontend/src/router/router.tsx](../frontend/src/router/router.tsx) | 루트 인증·소속 loader, lazy 페이지, 방 목록 페이지 파라미터/roomId 검증, `/study` 호환 리다이렉트 |
| `frontend/openapi*.runtime.json` 4개 | 기본·moderation·player·playlist API의 과거 런타임 스냅샷. 현재 서버를 자동 생성/설정하는 파일은 아님 |

`App.css`, `index.css`는 앱 공통 스타일, `ParticipantGrid.css`, `RoomPlaylist.css`, `YouTubeWatchPlayer.css`는 해당 컴포넌트 레이아웃이다. QA/인수인계 Markdown·PNG·로그·텍스트 파일은 [전체 파일 목록](reference/files.md)에 각각 기록했다.

## Flyway SQL 전체

모든 파일은 [backend/src/main/resources/db/migration](../backend/src/main/resources/db/migration)에 있다. `V1`부터 숫자 순으로 적용된다. 적용된 migration을 수정하는 대신 변경 목적에 맞는 새 migration을 추가하는 흐름을 따른다. 이번 영상 길이 상한 제거는 Java 정책 변경으로 처리됐으며 DB의 양수 제약은 유지된다.

| 파일 | 생성/변경 대상과 로직 |
| --- | --- |
| V1__create_study_cafe_schema.sql | members, posts, comments, study_rooms, study_room_members, study_sessions. FK, 정원 2~50, 상태 제약, 회원별 활성 공부 세션 unique index |
| V2__create_study_session_segments.sql | 공부 구간 테이블, 시작<끝 제약, session/time 인덱스 |
| V3__enforce_single_study_room_membership.sql | 기존 단일 소속 조건을 확인한 뒤 member 기준 unique 제약 |
| V4__create_study_room_chat_messages.sql | 방·발신자 FK와 채팅 내용 제약/방·메시지 인덱스 |
| V5__add_study_room_visibility.sql | visibility, password_hash 및 공개범위와 비밀번호 조합 제약 |
| V6__create_study_room_bans.sql | 방·회원·처리자 FK, 방별 밴 관계와 조회 인덱스 |
| V7__create_study_room_playlist.sql | watch_enabled 기본 false, 영상 ID/순서/신청자 기반 대기열 테이블 및 제약 |
| V8__add_study_room_playback_state.sql | 재생 상태·영상 ID·위치·anchorAt·revision과 상태 조합 제약 |
| V9__study_room_video_queue.sql | 자동재생 플래그·중지 이유·현재 항목 연결, QUEUED/PLAYING·메타데이터·길이, 방당 PLAYING 1개, 이력 테이블 |
| V10__create_video_request_cooldowns.sql | room/member별 마지막 성공 신청 시각 |
| V11__add_study_room_auto_playback_revision.sql | auto_playback_revision 기본 0 및 음수 금지 |
| V12__cancel_playlist_on_room_close.sql | CANCELLED 최종 상태·cancellation_reason 및 일관성 제약 |

## 로컬 IDE 설정 전부

이 파일들은 로컬 개발 편의를 위한 것이며 Docker 런타임 설정과 다르다. 사용자별 DB 접속 정보/작업 이력은 복제하지 않는다.

| 파일 | 용도 |
| --- | --- |
| `.vscode/launch.json` | Java 실행 2개. `Current File`은 backend/.env를 envFile로 읽고 BackendApplication 실행; 다른 구성은 envFile 지정 없음 |
| `.vscode/settings.json` | Java null analysis와 build configuration 자동 갱신, Live Server 8081 |
| `backend/.vscode/NEWLY_CREATED_BY_SPRING_INITIALIZR` | Spring Initializr 생성 표시 파일 |
| `.idea/.gitignore` | IDE 사용자별 파일 제외 |
| `.idea/compiler.xml` | IntelliJ 컴파일러 설정 |
| `.idea/dbnavigator.xml` | IDE DB 탐색기 로컬 설정. 연결 값은 문서에서 제외 |
| `.idea/demo-project.iml` | IntelliJ 모듈 정의 |
| `.idea/gradle.xml` | IDE Gradle 프로젝트 연결 |
| `.idea/jarRepositories.xml` | IDE 라이브러리 저장소 목록 |
| `.idea/misc.xml` | IDE 프로젝트 SDK/공통 설정 |
| `.idea/modules.xml` | 프로젝트 모듈 연결 목록 |
| `.idea/modules/backend.main.iml`, `.idea/modules/backend.test.iml` | 백엔드 main/test 소스 집합의 IDE 모듈 설정 |
| `.idea/templateLanguages.xml` | 템플릿 언어 매핑 |
| `.idea/uiDesigner.xml` | UI 디자이너 설정 |
| `.idea/vcs.xml` | VCS 루트 매핑 |
| `.idea/workspace.xml` | 사용자별 작업 상태·실행 구성·창/작업 기록. 공유 런타임 계약 아님 |

## 별도 paper-fold 설정·지원 파일

StudyCaffe와 별도인 종이접기 앱이다. 현재 폴더에 포함돼 있어 문서화했으며 이번 작업에서 설치/배포하지 않았다. 실제 함수 목록은 [paper-fold 참조](reference/paper-fold.md)에 있다.

| 파일/그룹 | 설정·처리 |
| --- | --- |
| `paper-fold/package.json` | Node >=22.13.0, React 19, Next 호환 Vinext, Vite/Cloudflare, Drizzle/D1, Tailwind/shadcn. install:ci/dev/build/start/lint/db:generate 스크립트 |
| `paper-fold/package-lock.json` | npm 설치 잠금 |
| `paper-fold/.npmrc` | audit/fund/update-notifier=false |
| `paper-fold/.gitignore` | 독립 저장소의 생성물·로컬 상태 제외 |
| `paper-fold/next.config.ts` | 현재 빈 NextConfig 객체 export |
| `paper-fold/vite.config.ts` | Vinext + Sites + connectorPreview + Cloudflare. hosting.json의 D1/R2 바인딩을 로컬로 연결. execution profile별 mock auth/호스트, 샌드박스 polling, 로컬 상태 디렉터리 설정 |
| `paper-fold/.openai/hosting.json` | D1 binding `DB`, R2 없음, Sites 프로젝트 식별자. 인증 비밀값 파일은 아님 |
| `paper-fold/drizzle.config.ts` | SQLite dialect, db/schema.ts 입력, drizzle 출력 |
| `paper-fold/tsconfig.json` | ES2017, strict, noEmit, bundler, Next 플러그인, `@/*` alias, Cloudflare/Node 타입. examples 제외 |
| `paper-fold/next-env.d.ts` | Next 관련 타입 선언 연결 |
| `paper-fold/cloudflare-env.d.ts` | Worker/선택적 binding 타입 선언 |
| `paper-fold/postcss.config.mjs` | @tailwindcss/postcss 플러그인 |
| `paper-fold/eslint.config.mjs` | Next vitals/TS 기본, build 등 제외; vendored UI/hook에 일부 규칙 완화 |
| `paper-fold/components.json` | shadcn new-york, RSC/TSX, globals.css, neutral CSS 변수 및 components/utils/ui/lib/hooks alias |
| `paper-fold/db/schema.ts` | records: UUID id, name, width, height, thickness, folds, created |
| `paper-fold/db/index.ts` | Worker DB binding에서 Drizzle 접근 객체 제공 |
| `paper-fold/drizzle/0000_adorable_gauntlet.sql` | records SQLite 테이블 생성 |
| `paper-fold/drizzle/meta/_journal.json`, `0000_snapshot.json` | Drizzle migration 이력·스키마 스냅샷 |
| `paper-fold/examples/d1/` | 선택적으로 사용하는 notes 예제 스키마/API. 현재 records 앱과 구별 |
| `paper-fold/build/sites-vite-plugin.ts`, `.LICENSE` | Sites Vite 지원 플러그인 소스와 라이선스 |
| `paper-fold/build/sites-worker.ts` | 배포 Worker 요청 진입 지원 |
| `paper-fold/build/connector-preview-plugin.mjs`, `connector-preview-worker.mjs` | 로컬 커넥터 미리보기 플러그인·보조 Worker |
| `paper-fold/scripts/execution-profile.mjs` | portable/managed-linux 실행 방식 판별 |
| `paper-fold/scripts/run-framework.mjs` | profile별 dev/build 명령 분기 |
| `paper-fold/scripts/sites-env.mjs`, `sites-env.sh` | 실행 환경 기본값 및 로컬 상태 경로 설정 |
| `paper-fold/scripts/install-ci.mjs`, `install-ci.sh` | profile별 고정 의존성 설치 진입 |
| `paper-fold/scripts/npm-install.mjs`, `pnpm-install.mjs`, `install-pnpm.sh` | 패키지 관리자 설치 실행 보조 |
| `paper-fold/scripts/build-verified.sh` | managed Linux 빌드 실행·제한 시간 제어 |
| `paper-fold/scripts/connector-preview/protocol.mjs`, `host-binding.mjs`, `connector-preview-session.mjs` | 로컬 커넥터 요청 프로토콜·호스트 연결·세션 지원 |
| `paper-fold/scripts/test-physics.mjs` | 물리 함수 초기 치수·축 선택·두께 배증·접기 한계·잘못된 방향·10회 초과 사례 검증 |
| `paper-fold/vendor/shadcn-tailwind-4.13.0.css`, `.LICENSE.md` | 외부 제공 스타일과 라이선스 |
| `paper-fold/app/globals.css`, `public/*.svg` | 앱 스타일·정적 아이콘 |
| `paper-fold/tsconfig.tsbuildinfo` | TS 증분 빌드 메타데이터. 수동 수정 대상 아님 |
| `paper-fold/README.md` | 원래 Sites starter 실행 안내. 루트 StudyCaffe 실행 방법과 구별 |

`.next`, `.wrangler`, `.sites-runtime`, `.npm-cache`, `node_modules`, `dist` 등은 생성/실행 상태다. `.git` 내부와 함께 인벤토리에서 디렉터리 단위로 기록한다. 루트 `paper-fold-deploy.tar.gz`는 과거 배포 묶음이다.
