# StudyCaffe Git 운영 규칙

## 통합 기준

- 기존 `main` 이력은 보존한다. 이번 미커밋 작업은 `integration/studycaffe-history-cleanup`에서 정리한다.
- 정리 브랜치를 검증하고 PR로 `main`에 병합하기 전까지 후속 작업의 기준은 정리 브랜치다. 병합 후에는 최신 `main`을 기준으로 한다.
- `develop`은 별도의 통합 환경이 필요할 때 팀 합의로 도입한다. 현재는 불필요한 브랜치를 만들지 않는다.
- 이번 커밋들은 기존 작업물의 의존성을 보존한 순차적 통합 이력이다. 각각 독립 배포 가능한 기능 브랜치였다고 간주하지 않는다.

## 새 기능 작업 순서

1. 이슈에 변경 범위, API 계약, 검증 항목을 적는다.
2. 작업 트리가 깨끗한지 확인하고 `git fetch origin`을 실행한다.
3. 최신 통합 기준에서 `feature/<기능>`을 생성한다. 수정은 `fix/<문제>`, 구조 개선은 `refactor/<범위>`, 운영 작업은 `chore/<작업>`을 사용한다.
4. 구현과 관련 테스트, 필요한 Flyway 마이그레이션을 한 목적의 커밋으로 묶는다.
5. 경로를 지정한 `git add` 또는 `git add -p`로 스테이징한다. `git diff --cached`와 `git diff --cached --check`를 검토한다.
6. 비밀값과 생성물이 포함되지 않았는지 확인하고 로컬 테스트를 실행한다.
7. `git push -u origin <새-브랜치>` 후 PR을 열어 검증 결과와 의존성을 기록한다.
8. 리뷰와 통합 검증을 거쳐 병합한다. 여러 기능별 커밋의 추적이 필요하면 merge commit 방식으로 보존한다.

## 커밋과 PR

- Conventional Commits: `feat(playback): ...`, `fix(study-session): ...`, `test(realtime): ...`, `docs: ...`.
- 한 커밋은 한 목적을 가진다. 공통 모델과 서비스가 서로 의존하면 결합 이유를 PR에 기록한다.
- 구현 및 회귀 테스트를 함께 포함하고 이미 커밋된 기능을 다시 만들지 않는다.
- PR에는 목적, 변경 파일/기능, API 및 스키마 영향, 실제 테스트 결과, 실행하지 못한 항목, 선행 PR을 적는다.
- 테스트 실패를 숨기거나 기능 코드를 바꾸어 형상관리 작업을 통과시키지 않는다.
- `main`/`develop` 직접 push, 기존 이력 재작성, 강제 push, 기존 브랜치 삭제는 이번 정리 작업의 범위가 아니다.
- 이미 공유한 변경을 되돌릴 때는 영향과 데이터 마이그레이션을 검토한 후 새 revert 커밋을 사용한다.

## 검증

```powershell
cd backend
.\gradlew.bat test
cd ../frontend
npm.cmd test
npm.cmd run lint
npm.cmd run build
```

- 백엔드는 Java 21과 Docker/Testcontainers가 필요하다. PostgreSQL 통합 테스트는 실제 컨테이너 초기화 성공까지 확인한다.
- Gradle 캐시 경로 권한과 Windows PATH의 잘못된 따옴표를 확인한다. 환경 보정은 해당 프로세스에만 적용한다.
- Docker Compose의 backend는 `.env`를 사용하고 Redis 서비스를 참조한다. 현재 Compose에는 PostgreSQL 서비스가 없으므로 런타임 DB 설정은 별도로 필요하다.
- 브라우저 QA 스크립트는 별도 Playwright 경로 등 실행 조건을 확인한다. 단위 테스트 통과를 실제 OAuth/YouTube 운영 연동 검증으로 표시하지 않는다.
- Windows CRLF 파일 검사에는 `git -c core.whitespace=cr-at-eol diff --cached --check`를 사용할 수 있다. 기존 공백 경고는 소스 변경 없이 별도로 기록한다.

## 보존과 비밀정보

- `.env`, 자격 증명, 비밀키는 커밋하지 않는다. `.env.example`은 예시 값만 포함한다.
- `exports/`, 런타임 OpenAPI 스냅샷, QA 이미지, 의존성/빌드 결과는 로컬에 보존하고 버전 관리에서 제외한다.
- 큰 정리 작업 전에는 저장소 밖에 소스, 미추적 파일과 `.git`을 백업하고 해시로 검증한다. 백업은 원격으로 올리지 않는다.
- 스테이징과 실제 파일이 다르면 각각 백업한다. 복원 전에는 현재 작업도 별도로 보존한다.
