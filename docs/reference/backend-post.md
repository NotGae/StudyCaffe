# backend-post 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.post.domain

게시글 엔티티와 Repository 초안.

### Post.java

소스: [backend/src/main/java/com/notgae/backend/post/domain/Post.java](../../backend/src/main/java/com/notgae/backend/post/domain/Post.java)

게시글 엔티티 초안. 현재 이 패키지에는 게시글 Controller/Service가 없다.

타입: `CLASS Post @Entity @Table(name = "posts", indexes = {@Index(name = "idx_posts_member_id", columnList = "member_id"), @Index(name = "idx_posts_created_at", columnList = "created_at")}) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public extends BaseTimeEntity`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id", nullable = false) private Member member`
- `@Column(nullable = false, length = 255) private String title`
- `@Column(nullable = false, columnDefinition = "text") private String content`
- `@Column(name = "view_count", nullable = false) private Long viewCount = 0L`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Builder private Post(Member member, String title, String content)`<br>[backend/src/main/java/com/notgae/backend/post/domain/Post.java:45](../../backend/src/main/java/com/notgae/backend/post/domain/Post.java#L45) | 값 변경: `this.member = member`; `this.title = title`; `this.content = content` |
| `public void update(String title, String content)`<br>[backend/src/main/java/com/notgae/backend/post/domain/Post.java:52](../../backend/src/main/java/com/notgae/backend/post/domain/Post.java#L52) | 값 변경: `this.title = title`; `this.content = content` |
| `public void increaseViewCount()`<br>[backend/src/main/java/com/notgae/backend/post/domain/Post.java:57](../../backend/src/main/java/com/notgae/backend/post/domain/Post.java#L57) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

## 패키지 com.notgae.backend.post.repository

게시글 엔티티와 Repository 초안.

### PostRepository.java

소스: [backend/src/main/java/com/notgae/backend/post/repository/PostRepository.java](../../backend/src/main/java/com/notgae/backend/post/repository/PostRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE PostRepository public interface implements JpaRepository<Post, Long>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `Page<Post> findByMemberId( UUID memberId, Pageable pageable );`<br>[backend/src/main/java/com/notgae/backend/post/repository/PostRepository.java:11](../../backend/src/main/java/com/notgae/backend/post/repository/PostRepository.java#L11) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
