# backend-member 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.member.controller

OAuth 회원 영속화 및 현재 회원 API.

### MemberController.java

소스: [backend/src/main/java/com/notgae/backend/member/controller/MemberController.java](../../backend/src/main/java/com/notgae/backend/member/controller/MemberController.java)

인증 주체를 통해 현재 로그인 회원 정보를 반환한다.

타입: `CLASS MemberController @RestController @RequestMapping("/api") @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final MemberQueryService memberQueryService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@GetMapping("/me") public MemberResponse me( @AuthenticationPrincipal CustomOAuth2User principal )`<br>[backend/src/main/java/com/notgae/backend/member/controller/MemberController.java:19](../../backend/src/main/java/com/notgae/backend/member/controller/MemberController.java#L19) | 호출 대상: `memberQueryService.getMember`, `principal.getMemberId`<br>반환: `memberQueryService.getMember(principal.getMemberId())` |

## 패키지 com.notgae.backend.member.domain

OAuth 회원 영속화 및 현재 회원 API.

### Member.java

소스: [backend/src/main/java/com/notgae/backend/member/domain/Member.java](../../backend/src/main/java/com/notgae/backend/member/domain/Member.java)

영속 도메인/값 객체. 저장 필드, 제약 및 상태 전환 메소드가 아래에 정리되어 있다.

타입: `CLASS Member @Entity @Table(name = "members", uniqueConstraints = @UniqueConstraint(name = "uk_members_provider", columnNames = {"provider", "provider_id"})) @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED) @EntityListeners(AuditingEntityListener.class) public extends BaseTimeEntity`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `@Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id`
- `@Column(nullable = false, length = 255) private String email`
- `@Column(nullable = false, length = 100) private String name`
- `@Column(name = "profile_image", length = 1000) private String profileImage`
- `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private OAuthProvider provider`
- `@Column(name = "provider_id", nullable = false, length = 255) private String providerId`
- `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private MemberRole role = MemberRole.ROLE_USER`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private Member(String email, String name, String profileImage, MemberRole role, OAuthProvider provider, String providerId)`<br>[backend/src/main/java/com/notgae/backend/member/domain/Member.java:53](../../backend/src/main/java/com/notgae/backend/member/domain/Member.java#L53) | 값 변경: `this.email = email`; `this.name = name`; `this.profileImage = profileImage`; `this.role = role`; `this.provider = provider`; `this.providerId = providerId` |
| `public static Member createOAuthMember(String email, String name, String profileImage, MemberRole role, OAuthProvider provider, String providerId)`<br>[backend/src/main/java/com/notgae/backend/member/domain/Member.java:63](../../backend/src/main/java/com/notgae/backend/member/domain/Member.java#L63) | 반환: `new Member(email, name, profileImage, role, provider, providerId)` |
| `public static Member createOAuthMember(String email, String name, String profileImage, OAuthProvider provider, String providerId)`<br>[backend/src/main/java/com/notgae/backend/member/domain/Member.java:69](../../backend/src/main/java/com/notgae/backend/member/domain/Member.java#L69) | 반환: `new Member(email, name, profileImage, MemberRole.ROLE_USER, provider, providerId)` |
| `public void updateOAuthProfile(String email, String name, String profileImage)`<br>[backend/src/main/java/com/notgae/backend/member/domain/Member.java:76](../../backend/src/main/java/com/notgae/backend/member/domain/Member.java#L76) | 값 변경: `this.email = email`; `this.name = name`; `this.profileImage = profileImage` |

### MemberRole.java

소스: [backend/src/main/java/com/notgae/backend/member/domain/MemberRole.java](../../backend/src/main/java/com/notgae/backend/member/domain/MemberRole.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM MemberRole public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ ROLE_USER /* = new MemberRole() */ /*enum*/`
- `/*public static final*/ ROLE_MANAGER /* = new MemberRole() */ /*enum*/`
- `/*public static final*/ ROLE_ADMIN /* = new MemberRole() */ /*enum*/`

</details>

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### OAuthProvider.java

소스: [backend/src/main/java/com/notgae/backend/member/domain/OAuthProvider.java](../../backend/src/main/java/com/notgae/backend/member/domain/OAuthProvider.java)

도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.

타입: `ENUM OAuthProvider public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `/*public static final*/ GOOGLE /* = new OAuthProvider() */ /*enum*/`
- `/*public static final*/ NAVER /* = new OAuthProvider() */ /*enum*/`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static OAuthProvider from(String registrationId)`<br>[backend/src/main/java/com/notgae/backend/member/domain/OAuthProvider.java:7](../../backend/src/main/java/com/notgae/backend/member/domain/OAuthProvider.java#L7) | 호출 대상: `registrationId.toLowerCase`<br>예외: `new IllegalArgumentException("Unsupported OAuth provider: " + registrationId)`<br>반환: `switch (registrationId.toLowerCase()) { case "google" -> yield GOOGLE; case "naver" -> yield NAVER; default -> throw new IllegalArgumentException("Unsupported OAuth provider: " + registrationId); }` |

## 패키지 com.notgae.backend.member.dto

OAuth 회원 영속화 및 현재 회원 API.

### MemberResponse.java

소스: [backend/src/main/java/com/notgae/backend/member/dto/MemberResponse.java](../../backend/src/main/java/com/notgae/backend/member/dto/MemberResponse.java)

요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.

타입: `RECORD MemberResponse public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final UUID id`
- `private final String email`
- `private final String name`
- `private final String profileImage`
- `private final OAuthProvider provider`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public static MemberResponse from(Member member)`<br>[backend/src/main/java/com/notgae/backend/member/dto/MemberResponse.java:16](../../backend/src/main/java/com/notgae/backend/member/dto/MemberResponse.java#L16) | 호출 대상: `member.getId`, `member.getEmail`, `member.getName`, `member.getProfileImage`, `member.getProvider`<br>반환: `new MemberResponse(member.getId(), member.getEmail(), member.getName(), member.getProfileImage(), member.getProvider())` |

## 패키지 com.notgae.backend.member.repository

OAuth 회원 영속화 및 현재 회원 API.

### MemberRepository.java

소스: [backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java](../../backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java)

Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.

타입: `INTERFACE MemberRepository @Repository public interface implements JpaRepository<Member, UUID>`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `Optional<Member> findByProviderAndProviderId( OAuthProvider provider, String providerId );`<br>[backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java:17](../../backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java#L17) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `@Lock(LockModeType.PESSIMISTIC_WRITE) @Query("SELECT m FROM Member m WHERE m.id = :memberId") Optional<Member> findByIdForUpdate( @Param("memberId") UUID memberId );`<br>[backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java:22](../../backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

## 패키지 com.notgae.backend.member.service

OAuth 회원 영속화 및 현재 회원 API.

### MemberCommandService.java

소스: [backend/src/main/java/com/notgae/backend/member/service/MemberCommandService.java](../../backend/src/main/java/com/notgae/backend/member/service/MemberCommandService.java)

미구현 명령 서비스 초안. registerMember()는 현재 return만 수행하며 실제 OAuth 회원 생성·갱신은 OAuthMemberService가 처리한다.

타입: `CLASS MemberCommandService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final MemberRepository memberRepository`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public void registerMember()`<br>[backend/src/main/java/com/notgae/backend/member/service/MemberCommandService.java:14](../../backend/src/main/java/com/notgae/backend/member/service/MemberCommandService.java#L14) | 반환: `` |

### MemberQueryService.java

소스: [backend/src/main/java/com/notgae/backend/member/service/MemberQueryService.java](../../backend/src/main/java/com/notgae/backend/member/service/MemberQueryService.java)

회원 조회 및 조회 실패 처리를 담당한다.

타입: `CLASS MemberQueryService @Service @RequiredArgsConstructor @Transactional(readOnly = true) public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final MemberRepository memberRepository`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public MemberResponse getMember(UUID memberId)`<br>[backend/src/main/java/com/notgae/backend/member/service/MemberQueryService.java:19](../../backend/src/main/java/com/notgae/backend/member/service/MemberQueryService.java#L19) | 호출 대상: `memberRepository.findById(memberId).orElseThrow`, `memberRepository.findById`, `MemberResponse.from`<br>반환: `MemberResponse.from(member)` |

### OAuthMemberService.java

소스: [backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java](../../backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java)

OAuth 제공자와 providerId로 기존 회원을 찾고 신규 회원 생성 또는 정보 갱신을 조정한다.

타입: `CLASS OAuthMemberService @Service @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final MemberRepository memberRepository`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Transactional public Member getOrCreate( OAuthProvider provider, OAuth2UserInfo userInfo )`<br>[backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java:18](../../backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java#L18) | 호출 대상: `memberRepository.findByProviderAndProviderId(provider, userInfo.getProviderId()).map((member)->{ member.updateOAuthProfile(userInfo.getEmail(), userInfo.getName(), userInfo.getProfileImage()); return member; }).orElseGet`, `memberRepository.findByProviderAndProviderId(provider, userInfo.getProviderId()).map`, `memberRepository.findByProviderAndProviderId`, `userInfo.getProviderId`, `member.updateOAuthProfile`, `userInfo.getEmail`, `userInfo.getName`, `userInfo.getProfileImage`, `memberRepository.save`, `Member.createOAuthMember`<br>반환: `memberRepository.findByProviderAndProviderId(provider, userInfo.getProviderId()).map((member)->{ member.updateOAuthProfile(userInfo.getEmail(), userInfo.getName(), userInfo.getProfileImage()); return member; }).orElseGet(()->memberRepository.save(Member.createOAuthMember(userInfo.getEmail(), userInfo.getName(), userInfo.getProfileImage(), MemberRole.ROLE_USER, provider, userInfo.getProviderId())))`; `member` |
