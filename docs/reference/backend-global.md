# backend-global 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.global.domain

공통 감사 엔티티와 HTTP 예외 변환.

### BaseTimeEntity.java

소스: [backend/src/main/java/com/notgae/backend/global/domain/BaseTimeEntity.java](../../backend/src/main/java/com/notgae/backend/global/domain/BaseTimeEntity.java)

엔티티 공통 생성·수정 시각을 선언하는 JPA 감사 기반 클래스다.

타입: `CLASS BaseTimeEntity @Getter @MappedSuperclass @EntityListeners(AuditingEntityListener.class) public abstract`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@CreatedDate @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt`
- `@LastModifiedDate @Column(name = "updated_at") private Instant updatedAt`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

## 패키지 com.notgae.backend.global.exception

공통 감사 엔티티와 HTTP 예외 변환.

### BusinessException.java

소스: [backend/src/main/java/com/notgae/backend/global/exception/BusinessException.java](../../backend/src/main/java/com/notgae/backend/global/exception/BusinessException.java)

ErrorCode를 전달하는 비즈니스 예외다.

타입: `CLASS BusinessException @Getter public extends RuntimeException`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final ErrorCode errorCode`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public BusinessException(ErrorCode errorCode)`<br>[backend/src/main/java/com/notgae/backend/global/exception/BusinessException.java:10](../../backend/src/main/java/com/notgae/backend/global/exception/BusinessException.java#L10) | 호출 대상: `super`, `errorCode.getMessage`<br>값 변경: `this.errorCode = errorCode` |

### ErrorCode.java

소스: [backend/src/main/java/com/notgae/backend/global/exception/ErrorCode.java](../../backend/src/main/java/com/notgae/backend/global/exception/ErrorCode.java)

비즈니스 오류의 HTTP 상태·코드·메시지 목록이다.

타입: `ENUM ErrorCode @Getter @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ MEMBER_NOT_FOUND /* = new ErrorCode(HttpStatus.NOT_FOUND, "\ud68c\uc6d0\uc744 \ucc3e\uc744 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.NOT_FOUND, "\ud68c\uc6d0\uc744 \ucc3e\uc744 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_NOT_FOUND /* = new ErrorCode(HttpStatus.NOT_FOUND, "\uc2a4\ud130\ub514\ub8f8\uc744 \ucc3e\uc744 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.NOT_FOUND, "\uc2a4\ud130\ub514\ub8f8\uc744 \ucc3e\uc744 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_NOT_ACTIVE /* = new ErrorCode(HttpStatus.CONFLICT, "\uc6b4\uc601 \uc911\uc778 \uc2a4\ud130\ub514\ub8f8\uc774 \uc544\ub2d9\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\uc6b4\uc601 \uc911\uc778 \uc2a4\ud130\ub514\ub8f8\uc774 \uc544\ub2d9\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_ALREADY_JOINED /* = new ErrorCode(HttpStatus.CONFLICT, "\uc774\ubbf8 \uac00\uc785\ud55c \uc2a4\ud130\ub514\ub8f8\uc785\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\uc774\ubbf8 \uac00\uc785\ud55c \uc2a4\ud130\ub514\ub8f8\uc785\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_ALREADY_IN_ANOTHER_ROOM /* = new ErrorCode(HttpStatus.CONFLICT, "\uc774\ubbf8 \ub2e4\ub978 \uc2a4\ud130\ub514\ub8f8\uc5d0 \uc18c\uc18d\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\uc774\ubbf8 \ub2e4\ub978 \uc2a4\ud130\ub514\ub8f8\uc5d0 \uc18c\uc18d\ub418\uc5b4 \uc788\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_NOT_JOINED /* = new ErrorCode(HttpStatus.CONFLICT, "\uac00\uc785\ud558\uc9c0 \uc54a\uc740 \uc2a4\ud130\ub514\ub8f8\uc785\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\uac00\uc785\ud558\uc9c0 \uc54a\uc740 \uc2a4\ud130\ub514\ub8f8\uc785\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_FULL /* = new ErrorCode(HttpStatus.CONFLICT, "\uc2a4\ud130\ub514\ub8f8 \uc815\uc6d0\uc774 \ucd08\uacfc\ub418\uc5c8\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\uc2a4\ud130\ub514\ub8f8 \uc815\uc6d0\uc774 \ucd08\uacfc\ub418\uc5c8\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_OWNER_ONLY /* = new ErrorCode(HttpStatus.FORBIDDEN, "\uc2a4\ud130\ub514\ub8f8 \ubc29\uc7a5\ub9cc \uc218\ud589\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.FORBIDDEN, "\uc2a4\ud130\ub514\ub8f8 \ubc29\uc7a5\ub9cc \uc218\ud589\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_OWNER_CANNOT_LEAVE /* = new ErrorCode(HttpStatus.CONFLICT, "\ubc29\uc7a5\uc740 \uc2a4\ud130\ub514\ub8f8\uc744 \ud0c8\ud1f4\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\ubc29\uc7a5\uc740 \uc2a4\ud130\ub514\ub8f8\uc744 \ud0c8\ud1f4\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ ROOM_HAS_MEMBERS /* = new ErrorCode(HttpStatus.CONFLICT, "\ub2e4\ub978 \uac00\uc785\uc790\uac00 \ub0a8\uc544 \uc788\uc5b4 \ud3d0\uc1c4\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\ub2e4\ub978 \uac00\uc785\uc790\uac00 \ub0a8\uc544 \uc788\uc5b4 \ud3d0\uc1c4\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ ACTIVE_SESSION_EXISTS /* = new ErrorCode(HttpStatus.CONFLICT, "\uacf5\ubd80 \uc138\uc158\uc744 \uc885\ub8cc\ud55c \ud6c4 \uc9c4\ud589\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\uacf5\ubd80 \uc138\uc158\uc744 \uc885\ub8cc\ud55c \ud6c4 \uc9c4\ud589\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ SESSION_NOT_FOUND /* = new ErrorCode(HttpStatus.NOT_FOUND, "\uacf5\ubd80 \uc138\uc158\uc744 \ucc3e\uc744 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.NOT_FOUND, "\uacf5\ubd80 \uc138\uc158\uc744 \ucc3e\uc744 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ SESSION_ALREADY_ACTIVE /* = new ErrorCode(HttpStatus.CONFLICT, "\uc774\ubbf8 \uc9c4\ud589 \uc911\uc778 \uacf5\ubd80 \uc138\uc158\uc774 \uc788\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\uc774\ubbf8 \uc9c4\ud589 \uc911\uc778 \uacf5\ubd80 \uc138\uc158\uc774 \uc788\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ SESSION_INVALID_STATE /* = new ErrorCode(HttpStatus.CONFLICT, "\ud604\uc7ac \uacf5\ubd80 \uc138\uc158 \uc0c1\ud0dc\uc5d0\uc11c\ub294 \uc2e4\ud589\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.CONFLICT, "\ud604\uc7ac \uacf5\ubd80 \uc138\uc158 \uc0c1\ud0dc\uc5d0\uc11c\ub294 \uc2e4\ud589\ud560 \uc218 \uc5c6\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ SESSION_ACCESS_DENIED /* = new ErrorCode(HttpStatus.FORBIDDEN, "\ubcf8\uc778\uc758 \uacf5\ubd80 \uc138\uc158\ub9cc \uc870\uc791\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.") */ /*enum*/ (HttpStatus.FORBIDDEN, "\ubcf8\uc778\uc758 \uacf5\ubd80 \uc138\uc158\ub9cc \uc870\uc791\ud560 \uc218 \uc788\uc2b5\ub2c8\ub2e4.")`
- `/*public static final*/ SESSION_CONCURRENT_MODIFICATION /* = new ErrorCode(HttpStatus.CONFLICT, "\ub2e4\ub978 \uc694\uccad\uc73c\ub85c \uacf5\ubd80 \uc138\uc158 \uc0c1\ud0dc\uac00 \ubcc0\uacbd\ub418\uc5c8\uc2b5\ub2c8\ub2e4. \ucd5c\uc2e0 \uc0c1\ud0dc\ub97c \ub2e4\uc2dc \uc870\ud68c\ud574\uc8fc\uc138\uc694.") */ /*enum*/ (HttpStatus.CONFLICT, "\ub2e4\ub978 \uc694\uccad\uc73c\ub85c \uacf5\ubd80 \uc138\uc158 \uc0c1\ud0dc\uac00 \ubcc0\uacbd\ub418\uc5c8\uc2b5\ub2c8\ub2e4. \ucd5c\uc2e0 \uc0c1\ud0dc\ub97c \ub2e4\uc2dc \uc870\ud68c\ud574\uc8fc\uc138\uc694.")`
- `private final HttpStatus status`
- `private final String message`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### GlobalExceptionHandler.java

소스: [backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java](../../backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java)

비즈니스 오류, 입력 검증, 상태 오류, 동시성 충돌을 HTTP 응답으로 변환한다.

타입: `CLASS GlobalExceptionHandler @RestControllerAdvice public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@ExceptionHandler(BusinessException.class) public ResponseEntity<ProblemDetail> handleBusinessException( BusinessException exception )`<br>[backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java:13](../../backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java#L13) | 호출 대상: `exception.getErrorCode`, `ProblemDetail.forStatusAndDetail`, `errorCode.getStatus`, `errorCode.getMessage`, `problem.setTitle`, `errorCode.name`, `ResponseEntity.status(errorCode.getStatus()).body`, `ResponseEntity.status`<br>반환: `ResponseEntity.status(errorCode.getStatus()).body(problem)` |
| `@ExceptionHandler({ ObjectOptimisticLockingFailureException.class, OptimisticLockException.class }) public ResponseEntity<ProblemDetail> handleOptimisticLockException( Exception exception )`<br>[backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java:30](../../backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java#L30) | 호출 대상: `ProblemDetail.forStatusAndDetail`, `errorCode.getStatus`, `errorCode.getMessage`, `problem.setTitle`, `errorCode.name`, `ResponseEntity.status(errorCode.getStatus()).body`, `ResponseEntity.status`<br>반환: `ResponseEntity.status(errorCode.getStatus()).body(problem)` |
