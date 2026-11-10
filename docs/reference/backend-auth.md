# backend-auth 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.auth.oauth2

OAuth 인증 주체와 제공자별 사용자 정보 변환.

### CustomOAuth2User.java

소스: [backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java)

Spring Security OAuth2User와 프로젝트 회원 ID·권한·속성을 연결하는 인증 주체다.

타입: `CLASS CustomOAuth2User public implements OAuth2User,Serializable`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private static final long serialVersionUID = 1L`
- `@Getter private final UUID memberId`
- `private final Map<String, Object> attributes`
- `private final List<GrantedAuthority> authorities`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public CustomOAuth2User( UUID memberId, Map<String, Object> attributes, Collection<? extends GrantedAuthority> authorities )`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java:24](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java#L24) | 호출 대상: `Map.copyOf`, `List.copyOf`<br>값 변경: `this.memberId = memberId`; `this.attributes = Map.copyOf(attributes)`; `this.authorities = List.copyOf(authorities)` |
| `@Override public Map<String, Object> getAttributes()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java:34](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java#L34) | 반환: `attributes` |
| `@Override public Collection<? extends GrantedAuthority> getAuthorities()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java:39](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java#L39) | 반환: `authorities` |
| `@Override public String getName()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java:44](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java#L44) | 호출 대상: `String.valueOf`<br>반환: `String.valueOf(memberId)` |

### CustomOAuth2UserService.java

소스: [backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2UserService.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2UserService.java)

OAuth 사용자 정보를 조회하고 제공자별 공통 정보로 변환한 뒤 회원 저장/갱신 및 CustomOAuth2User 생성으로 연결한다.

타입: `CLASS CustomOAuth2UserService @Service @RequiredArgsConstructor public extends DefaultOAuth2UserService`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final OAuthMemberService oauthMemberService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Override public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2UserService.java:22](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2UserService.java#L22) | 호출 대상: `super.loadUser`, `userRequest.getClientRegistration().getRegistrationId`, `userRequest.getClientRegistration`, `OAuth2UserInfoFactory.create`, `oauth2User.getAttributes`, `OAuthProvider.from`, `oauthMemberService.getOrCreate`, `member.getId`, `oauth2User.getAuthorities`<br>반환: `new CustomOAuth2User(member.getId(), oauth2User.getAttributes(), oauth2User.getAuthorities())` |

## 패키지 com.notgae.backend.auth.oauth2.userinfo

OAuth 인증 주체와 제공자별 사용자 정보 변환.

### GoogleOAuth2UserInfo.java

소스: [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java)

Google OAuth 응답에서 ID, 이메일, 이름, 프로필 이미지를 읽는다.

타입: `CLASS GoogleOAuth2UserInfo public implements OAuth2UserInfo`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Map<String, Object> attributes`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `public GoogleOAuth2UserInfo(Map<String, Object> attributes)`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java:9](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java#L9) | 값 변경: `this.attributes = attributes` |
| `@Override public String getProviderId()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java:13](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java#L13) | 호출 대상: `Objects.toString`, `attributes.get`<br>반환: `Objects.toString(attributes.get("sub"), null)` |
| `@Override public String getEmail()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java:18](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java#L18) | 호출 대상: `Objects.toString`, `attributes.get`<br>반환: `Objects.toString(attributes.get("email"), null)` |
| `@Override public String getName()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java:23](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java#L23) | 호출 대상: `Objects.toString`, `attributes.get`<br>반환: `Objects.toString(attributes.get("name"), null)` |
| `@Override public String getProfileImage()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java:28](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java#L28) | 호출 대상: `Objects.toString`, `attributes.get`<br>반환: `Objects.toString(attributes.get("picture"), null)` |

### NaverOAuth2UserInfo.java

소스: [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java)

Naver의 response 중첩 객체에서 공통 회원 정보를 읽는다.

타입: `CLASS NaverOAuth2UserInfo public implements OAuth2UserInfo`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final Map<String, Object> response`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@SuppressWarnings("unchecked") public NaverOAuth2UserInfo(Map<String, Object> attributes)`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java:10](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java#L10) | 호출 대상: `attributes.get`<br>분기 조건: `(!(responseObject instanceof Map<?, ?>))`<br>값 변경: `this.response = (Map<String, Object>)responseObject`<br>예외: `new IllegalArgumentException("Invalid Naver OAuth2 response")` |
| `@Override public String getProviderId()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java:24](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java#L24) | 호출 대상: `Objects.toString`, `response.get`<br>반환: `Objects.toString(response.get("id"), null)` |
| `@Override public String getEmail()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java:29](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java#L29) | 호출 대상: `Objects.toString`, `response.get`<br>반환: `Objects.toString(response.get("email"), null)` |
| `@Override public String getName()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java:34](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java#L34) | 호출 대상: `Objects.toString`, `response.get`<br>반환: `Objects.toString(response.get("name"), null)` |
| `@Override public String getProfileImage()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java:39](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java#L39) | 호출 대상: `Objects.toString`, `response.get`<br>반환: `Objects.toString(response.get("profile_image"), null)` |

### OAuth2UserInfo.java

소스: [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java)

OAuth 제공자별 사용자 정보를 공통 getter 계약으로 정의한다.

타입: `INTERFACE OAuth2UserInfo public interface`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `String getProviderId();`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java:4](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java#L4) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `String getEmail();`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java:6](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java#L6) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `String getName();`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java:8](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java#L8) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `String getProfileImage();`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java:10](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java#L10) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### OAuth2UserInfoFactory.java

소스: [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java)

registrationId에 따라 Google 또는 Naver 사용자 정보 어댑터를 선택한다.

타입: `CLASS OAuth2UserInfoFactory public final`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `private OAuth2UserInfoFactory()`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java:7](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java#L7) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| `public static OAuth2UserInfo create( String registrationId, Map<String, Object> attributes )`<br>[backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java:10](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java#L10) | 호출 대상: `registrationId.toLowerCase`<br>예외: `new IllegalArgumentException("Unsupported OAuth provider: " + registrationId)`<br>반환: `switch (registrationId.toLowerCase()) { case "google" -> yield new GoogleOAuth2UserInfo(attributes); case "naver" -> yield new NaverOAuth2UserInfo(attributes); default -> throw new IllegalArgumentException("Unsupported OAuth provider: " + registrationId); }` |
