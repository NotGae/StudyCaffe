# backend-config 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend.config

Spring 빈·인증·캐시·시간·스케줄링 설정.

### JpaAuditingConfig.java

소스: [backend/src/main/java/com/notgae/backend/config/JpaAuditingConfig.java](../../backend/src/main/java/com/notgae/backend/config/JpaAuditingConfig.java)

JPA Auditing을 활성화해 BaseTimeEntity의 생성·수정 시각을 관리한다.

타입: `CLASS JpaAuditingConfig @Configuration(proxyBeanMethods = false) @EnableJpaAuditing public`

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### PlaylistSchedulingConfig.java

소스: [backend/src/main/java/com/notgae/backend/config/PlaylistSchedulingConfig.java](../../backend/src/main/java/com/notgae/backend/config/PlaylistSchedulingConfig.java)

@EnableScheduling으로 재생목록 스케줄링 인프라를 활성화한다. 개별 종료 스케줄러 실행 여부는 별도 프로퍼티로 제어한다.

타입: `CLASS PlaylistSchedulingConfig @Configuration(proxyBeanMethods = false) @EnableScheduling public`

직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.

### RedisConfig.java

소스: [backend/src/main/java/com/notgae/backend/config/RedisConfig.java](../../backend/src/main/java/com/notgae/backend/config/RedisConfig.java)

RedisCacheManager를 생성한다. 기본 TTL 10분, studyRoomDetail TTL 5분, null 캐시 금지, DTO JSON 직렬화와 트랜잭션 인식 캐시를 설정한다.

타입: `CLASS RedisConfig @Configuration @EnableCaching public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Bean public RedisCacheManager cacheManager( RedisConnectionFactory connectionFactory )`<br>[backend/src/main/java/com/notgae/backend/config/RedisConfig.java:19](../../backend/src/main/java/com/notgae/backend/config/RedisConfig.java#L19) | 호출 대상: `RedisCacheConfiguration.defaultCacheConfig().entryTtl(Duration.ofMinutes(10)).disableCachingNullValues`, `RedisCacheConfiguration.defaultCacheConfig().entryTtl`, `RedisCacheConfiguration.defaultCacheConfig`, `Duration.ofMinutes`, `defaults.entryTtl(Duration.ofMinutes(5)).serializeValuesWith`, `defaults.entryTtl`, `RedisSerializationContext.SerializationPair.fromSerializer`, `RedisCacheManager.builder(connectionFactory).cacheDefaults(defaults).withInitialCacheConfigurations(Map.of("studyRoomDetail", studyRoomDetailConfig)).transactionAware().build`, `RedisCacheManager.builder(connectionFactory).cacheDefaults(defaults).withInitialCacheConfigurations(Map.of("studyRoomDetail", studyRoomDetailConfig)).transactionAware`, `RedisCacheManager.builder(connectionFactory).cacheDefaults(defaults).withInitialCacheConfigurations`, `RedisCacheManager.builder(connectionFactory).cacheDefaults`, `RedisCacheManager.builder`, `Map.of`<br>반환: `RedisCacheManager.builder(connectionFactory).cacheDefaults(defaults).withInitialCacheConfigurations(Map.of("studyRoomDetail", studyRoomDetailConfig)).transactionAware().build()` |

### RoomPasswordConfig.java

소스: [backend/src/main/java/com/notgae/backend/config/RoomPasswordConfig.java](../../backend/src/main/java/com/notgae/backend/config/RoomPasswordConfig.java)

BCrypt 비용 12의 PasswordEncoder를 제공해 비공개 방 비밀번호를 해시한다.

타입: `CLASS RoomPasswordConfig @Configuration public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Bean public PasswordEncoder passwordEncoder()`<br>[backend/src/main/java/com/notgae/backend/config/RoomPasswordConfig.java:11](../../backend/src/main/java/com/notgae/backend/config/RoomPasswordConfig.java#L11) | 반환: `new BCryptPasswordEncoder(12)` |

### SecurityConfig.java

소스: [backend/src/main/java/com/notgae/backend/config/SecurityConfig.java](../../backend/src/main/java/com/notgae/backend/config/SecurityConfig.java)

OAuth2 로그인, 세션 인증, 공개 GET/보호 API 구분, 401 응답, 로그아웃을 설정한다. 현재 CSRF는 비활성화되어 있다.

타입: `CLASS SecurityConfig @Configuration @RequiredArgsConstructor public`

<details><summary>필드·record 구성요소·enum 상수</summary>

- `private final CustomOAuth2UserService customOAuth2UserService`

</details>

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Bean public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception`<br>[backend/src/main/java/com/notgae/backend/config/SecurityConfig.java:20](../../backend/src/main/java/com/notgae/backend/config/SecurityConfig.java#L20) | 호출 대상: `http.csrf((csrf)->csrf.disable()).requestCache((cache)->cache.requestCache(new NullRequestCache())).authorizeHttpRequests((auth)->auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated().requestMatchers("/api/**").authenticated().anyRequest().permitAll()).oauth2Login((oauth)->oauth.userInfoEndpoint((userInfo)->userInfo.userService(customOAuth2UserService)).defaultSuccessUrl("/", true)).logout((logout)->logout.logoutUrl("/api/logout").invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID").logoutSuccessHandler((request,response,authentication)->{ response.setStatus(HttpStatus.NO_CONTENT.value()); })).exceptionHandling`, `http.csrf((csrf)->csrf.disable()).requestCache((cache)->cache.requestCache(new NullRequestCache())).authorizeHttpRequests((auth)->auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated().requestMatchers("/api/**").authenticated().anyRequest().permitAll()).oauth2Login((oauth)->oauth.userInfoEndpoint((userInfo)->userInfo.userService(customOAuth2UserService)).defaultSuccessUrl("/", true)).logout`, `http.csrf((csrf)->csrf.disable()).requestCache((cache)->cache.requestCache(new NullRequestCache())).authorizeHttpRequests((auth)->auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated().requestMatchers("/api/**").authenticated().anyRequest().permitAll()).oauth2Login`, `http.csrf((csrf)->csrf.disable()).requestCache((cache)->cache.requestCache(new NullRequestCache())).authorizeHttpRequests`, `http.csrf((csrf)->csrf.disable()).requestCache`, `http.csrf`, `csrf.disable`, `cache.requestCache`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated().requestMatchers("/api/**").authenticated().anyRequest().permitAll`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated().requestMatchers("/api/**").authenticated().anyRequest`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated().requestMatchers("/api/**").authenticated`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated().requestMatchers`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers("/api/study-rooms/**").authenticated`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll().requestMatchers`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll().requestMatchers`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms", "/api/study-rooms/*").permitAll`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated().requestMatchers`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers(HttpMethod.GET, "/api/study-rooms/members/me").authenticated`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated().requestMatchers`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers("/ws", "/ws/**").authenticated`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll().requestMatchers`, `auth.requestMatchers("/oauth2/**", "/login/oauth2/**", "/error").permitAll`, `auth.requestMatchers`, `oauth.userInfoEndpoint((userInfo)->userInfo.userService(customOAuth2UserService)).defaultSuccessUrl`, `oauth.userInfoEndpoint`, `userInfo.userService`, `logout.logoutUrl("/api/logout").invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID").logoutSuccessHandler`, `logout.logoutUrl("/api/logout").invalidateHttpSession(true).clearAuthentication(true).deleteCookies`, `logout.logoutUrl("/api/logout").invalidateHttpSession(true).clearAuthentication`, `logout.logoutUrl("/api/logout").invalidateHttpSession`, `logout.logoutUrl`, `response.setStatus`, `HttpStatus.NO_CONTENT.value`, `exception.authenticationEntryPoint`, `http.build`<br>반환: `http.build()` |

### StudyRoomOwnerOfflineSchedulingConfig.java

소스: [backend/src/main/java/com/notgae/backend/config/StudyRoomOwnerOfflineSchedulingConfig.java](../../backend/src/main/java/com/notgae/backend/config/StudyRoomOwnerOfflineSchedulingConfig.java)

owner-offline.enabled=true일 때 전용 2스레드 스케줄러를 생성한다. 취소 작업 제거와 종료 정책을 설정한다.

타입: `CLASS StudyRoomOwnerOfflineSchedulingConfig @Configuration(proxyBeanMethods = false) public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Bean("ownerOfflineGraceTaskScheduler") @ConditionalOnProperty( prefix = "notgae.playlist.owner-offline", name = "enabled", havingValue = "true" ) public ThreadPoolTaskScheduler ownerOfflineGraceTaskScheduler()`<br>[backend/src/main/java/com/notgae/backend/config/StudyRoomOwnerOfflineSchedulingConfig.java:11](../../backend/src/main/java/com/notgae/backend/config/StudyRoomOwnerOfflineSchedulingConfig.java#L11) | 호출 대상: `scheduler.setPoolSize`, `scheduler.setThreadNamePrefix`, `scheduler.setRemoveOnCancelPolicy`, `scheduler.setWaitForTasksToCompleteOnShutdown`<br>반환: `scheduler` |

### TimeConfig.java

소스: [backend/src/main/java/com/notgae/backend/config/TimeConfig.java](../../backend/src/main/java/com/notgae/backend/config/TimeConfig.java)

Clock.systemUTC() 빈을 제공한다. 서비스의 시간 계산과 고정 시각 테스트를 분리한다.

타입: `CLASS TimeConfig @Configuration public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@Bean public Clock clock()`<br>[backend/src/main/java/com/notgae/backend/config/TimeConfig.java:11](../../backend/src/main/java/com/notgae/backend/config/TimeConfig.java#L11) | 호출 대상: `Clock.systemUTC`<br>반환: `Clock.systemUTC()` |
