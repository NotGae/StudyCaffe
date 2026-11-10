# backend-comment 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.comment.domain

댓글 엔티티 초안.

### Comment.java

소스: [backend/src/main/java/com/notgae/backend/comment/domain/Comment.java](../../backend/src/main/java/com/notgae/backend/comment/domain/Comment.java)

댓글 엔티티 초안. 현재 댓글 Controller/Service/Repository는 없다.

타입: `CLASS Comment @Entity @Table(name = "comments", indexes = {@Index(name = "idx_comments_post_created", columnList = "post_id, created_at"), @Index(name = "idx_comments_member_id", columnList = "member_id")}) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) public extends BaseTimeEntity`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "post_id", nullable = false) private Post post`
- `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id", nullable = false) private Member member`
- `@Column(nullable = false, columnDefinition = "text") private String content`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Builder private Comment(Post post, Member member, String content)`<br>[backend/src/main/java/com/notgae/backend/comment/domain/Comment.java:45](../../backend/src/main/java/com/notgae/backend/comment/domain/Comment.java#L45) | 값 변경: `this.post = post`; `this.member = member`; `this.content = content` |
| `public void update(String content)`<br>[backend/src/main/java/com/notgae/backend/comment/domain/Comment.java:52](../../backend/src/main/java/com/notgae/backend/comment/domain/Comment.java#L52) | 값 변경: `this.content = content` |
