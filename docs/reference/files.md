# 전체 파일·디렉터리 목록

[문서 안내](../README.md)

현재 작업 폴더에서 Git ignore 여부와 관계없이 조사했다. 직접 관리하는 파일은 경로별로 나열했다. 의존성·Git 내부·캐시·컴파일 산출물은 아래 디렉터리 단위로 기록하며 그 내부의 복제 코드/바이너리를 앱 메소드 목록에 합산하지 않는다. `paper-fold/build`는 빌드 지원 **소스**이므로 포함한다. `exports`는 현재 앱 소스가 아닌 아카이브로 경로를 모두 기록한다. `.env`와 로컬 도구 상태의 비밀값은 복제하지 않는다. 이 문서 생성으로 만들어진 docs/reference 파일은 문서 안내에서 열거한다.


## .

| 파일 | 역할 |
| --- | --- |
| [.env](../../.env) | 로컬 환경변수·인증정보 파일. 존재만 기록하며 내용은 문서화하지 않음. |
| [.env.example](../../.env.example) | 환경변수 예시. 실제 키/비밀번호를 넣지 않는 설정 템플릿. |
| [.gitignore](../../.gitignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## .idea

| 파일 | 역할 |
| --- | --- |
| [.idea/.gitignore](../../.idea/.gitignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/compiler.xml](../../.idea/compiler.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/dbnavigator.xml](../../.idea/dbnavigator.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/demo-project.iml](../../.idea/demo-project.iml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/gradle.xml](../../.idea/gradle.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/jarRepositories.xml](../../.idea/jarRepositories.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/misc.xml](../../.idea/misc.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/modules.xml](../../.idea/modules.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## .idea/modules

| 파일 | 역할 |
| --- | --- |
| [.idea/modules/backend.main.iml](../../.idea/modules/backend.main.iml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/modules/backend.test.iml](../../.idea/modules/backend.test.iml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## .idea

| 파일 | 역할 |
| --- | --- |
| [.idea/templateLanguages.xml](../../.idea/templateLanguages.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/uiDesigner.xml](../../.idea/uiDesigner.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/vcs.xml](../../.idea/vcs.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [.idea/workspace.xml](../../.idea/workspace.xml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## .vscode

| 파일 | 역할 |
| --- | --- |
| [.vscode/launch.json](../../.vscode/launch.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |
| [.vscode/settings.json](../../.vscode/settings.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |

## .

| 파일 | 역할 |
| --- | --- |
| [README.md](../../README.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [StudyCaffe_8-6_2-6_local_verify.ps1](../../StudyCaffe_8-6_2-6_local_verify.ps1) | 실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조. |

## backend

| 파일 | 역할 |
| --- | --- |
| [backend/.dockerignore](../../backend/.dockerignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [backend/.env](../../backend/.env) | 로컬 환경변수·인증정보 파일. 존재만 기록하며 내용은 문서화하지 않음. |
| [backend/.gitattributes](../../backend/.gitattributes) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [backend/.gitignore](../../backend/.gitignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## backend/.vscode

| 파일 | 역할 |
| --- | --- |
| [backend/.vscode/NEWLY_CREATED_BY_SPRING_INITIALIZR](../../backend/.vscode/NEWLY_CREATED_BY_SPRING_INITIALIZR) | 보조 파일. 원본 링크로 확인 가능하며 실행 메소드 없음 또는 별도 도구 입력. |

## backend

| 파일 | 역할 |
| --- | --- |
| [backend/Dockerfile](../../backend/Dockerfile) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [backend/HELP.md](../../backend/HELP.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [backend/build.gradle](../../backend/build.gradle) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## backend/gradle/wrapper

| 파일 | 역할 |
| --- | --- |
| [backend/gradle/wrapper/gradle-wrapper.jar](../../backend/gradle/wrapper/gradle-wrapper.jar) | 배포/도구 바이너리 아카이브. 내부 생성 파일은 소스 메소드 분석 대상에서 제외. |
| [backend/gradle/wrapper/gradle-wrapper.properties](../../backend/gradle/wrapper/gradle-wrapper.properties) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## backend

| 파일 | 역할 |
| --- | --- |
| [backend/gradlew](../../backend/gradlew) | 실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조. |
| [backend/gradlew.bat](../../backend/gradlew.bat) | 실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조. |
| [backend/settings.gradle](../../backend/settings.gradle) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## backend/src/main/java/com/notgae/backend

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/BackendApplication.java](../../backend/src/main/java/com/notgae/backend/BackendApplication.java) | Spring Boot 애플리케이션 시작점. 컴포넌트 스캔과 자동 설정을 시작한다. |

## backend/src/main/java/com/notgae/backend/auth/oauth2

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2User.java) | Spring Security OAuth2User와 프로젝트 회원 ID·권한·속성을 연결하는 인증 주체다. |
| [backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2UserService.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/CustomOAuth2UserService.java) | OAuth 사용자 정보를 조회하고 제공자별 공통 정보로 변환한 뒤 회원 저장/갱신 및 CustomOAuth2User 생성으로 연결한다. |

## backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/GoogleOAuth2UserInfo.java) | Google OAuth 응답에서 ID, 이메일, 이름, 프로필 이미지를 읽는다. |
| [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/NaverOAuth2UserInfo.java) | Naver의 response 중첩 객체에서 공통 회원 정보를 읽는다. |
| [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfo.java) | OAuth 제공자별 사용자 정보를 공통 getter 계약으로 정의한다. |
| [backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java](../../backend/src/main/java/com/notgae/backend/auth/oauth2/userinfo/OAuth2UserInfoFactory.java) | registrationId에 따라 Google 또는 Naver 사용자 정보 어댑터를 선택한다. |

## backend/src/main/java/com/notgae/backend/comment/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/comment/domain/Comment.java](../../backend/src/main/java/com/notgae/backend/comment/domain/Comment.java) | 댓글 엔티티 초안. 현재 댓글 Controller/Service/Repository는 없다. |

## backend/src/main/java/com/notgae/backend/config

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/config/JpaAuditingConfig.java](../../backend/src/main/java/com/notgae/backend/config/JpaAuditingConfig.java) | JPA Auditing을 활성화해 BaseTimeEntity의 생성·수정 시각을 관리한다. |
| [backend/src/main/java/com/notgae/backend/config/PlaylistSchedulingConfig.java](../../backend/src/main/java/com/notgae/backend/config/PlaylistSchedulingConfig.java) | @EnableScheduling으로 재생목록 스케줄링 인프라를 활성화한다. 개별 종료 스케줄러 실행 여부는 별도 프로퍼티로 제어한다. |
| [backend/src/main/java/com/notgae/backend/config/RedisConfig.java](../../backend/src/main/java/com/notgae/backend/config/RedisConfig.java) | RedisCacheManager를 생성한다. 기본 TTL 10분, studyRoomDetail TTL 5분, null 캐시 금지, DTO JSON 직렬화와 트랜잭션 인식 캐시를 설정한다. |
| [backend/src/main/java/com/notgae/backend/config/RoomPasswordConfig.java](../../backend/src/main/java/com/notgae/backend/config/RoomPasswordConfig.java) | BCrypt 비용 12의 PasswordEncoder를 제공해 비공개 방 비밀번호를 해시한다. |
| [backend/src/main/java/com/notgae/backend/config/SecurityConfig.java](../../backend/src/main/java/com/notgae/backend/config/SecurityConfig.java) | OAuth2 로그인, 세션 인증, 공개 GET/보호 API 구분, 401 응답, 로그아웃을 설정한다. 현재 CSRF는 비활성화되어 있다. |
| [backend/src/main/java/com/notgae/backend/config/StudyRoomOwnerOfflineSchedulingConfig.java](../../backend/src/main/java/com/notgae/backend/config/StudyRoomOwnerOfflineSchedulingConfig.java) | owner-offline.enabled=true일 때 전용 2스레드 스케줄러를 생성한다. 취소 작업 제거와 종료 정책을 설정한다. |
| [backend/src/main/java/com/notgae/backend/config/TimeConfig.java](../../backend/src/main/java/com/notgae/backend/config/TimeConfig.java) | Clock.systemUTC() 빈을 제공한다. 서비스의 시간 계산과 고정 시각 테스트를 분리한다. |

## backend/src/main/java/com/notgae/backend/global/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/global/domain/BaseTimeEntity.java](../../backend/src/main/java/com/notgae/backend/global/domain/BaseTimeEntity.java) | 엔티티 공통 생성·수정 시각을 선언하는 JPA 감사 기반 클래스다. |

## backend/src/main/java/com/notgae/backend/global/exception

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/global/exception/BusinessException.java](../../backend/src/main/java/com/notgae/backend/global/exception/BusinessException.java) | ErrorCode를 전달하는 비즈니스 예외다. |
| [backend/src/main/java/com/notgae/backend/global/exception/ErrorCode.java](../../backend/src/main/java/com/notgae/backend/global/exception/ErrorCode.java) | 비즈니스 오류의 HTTP 상태·코드·메시지 목록이다. |
| [backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java](../../backend/src/main/java/com/notgae/backend/global/exception/GlobalExceptionHandler.java) | 비즈니스 오류, 입력 검증, 상태 오류, 동시성 충돌을 HTTP 응답으로 변환한다. |

## backend/src/main/java/com/notgae/backend/member/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/member/controller/MemberController.java](../../backend/src/main/java/com/notgae/backend/member/controller/MemberController.java) | 인증 주체를 통해 현재 로그인 회원 정보를 반환한다. |

## backend/src/main/java/com/notgae/backend/member/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/member/domain/Member.java](../../backend/src/main/java/com/notgae/backend/member/domain/Member.java) | 영속 도메인/값 객체. 저장 필드, 제약 및 상태 전환 메소드가 아래에 정리되어 있다. |
| [backend/src/main/java/com/notgae/backend/member/domain/MemberRole.java](../../backend/src/main/java/com/notgae/backend/member/domain/MemberRole.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |
| [backend/src/main/java/com/notgae/backend/member/domain/OAuthProvider.java](../../backend/src/main/java/com/notgae/backend/member/domain/OAuthProvider.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |

## backend/src/main/java/com/notgae/backend/member/dto

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/member/dto/MemberResponse.java](../../backend/src/main/java/com/notgae/backend/member/dto/MemberResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/member/repository

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java](../../backend/src/main/java/com/notgae/backend/member/repository/MemberRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/member/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/member/service/MemberCommandService.java](../../backend/src/main/java/com/notgae/backend/member/service/MemberCommandService.java) | 미구현 명령 서비스 초안. registerMember()는 현재 return만 수행하며 실제 OAuth 회원 생성·갱신은 OAuthMemberService가 처리한다. |
| [backend/src/main/java/com/notgae/backend/member/service/MemberQueryService.java](../../backend/src/main/java/com/notgae/backend/member/service/MemberQueryService.java) | 회원 조회 및 조회 실패 처리를 담당한다. |
| [backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java](../../backend/src/main/java/com/notgae/backend/member/service/OAuthMemberService.java) | OAuth 제공자와 providerId로 기존 회원을 찾고 신규 회원 생성 또는 정보 갱신을 조정한다. |

## backend/src/main/java/com/notgae/backend/post/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/post/domain/Post.java](../../backend/src/main/java/com/notgae/backend/post/domain/Post.java) | 게시글 엔티티 초안. 현재 이 패키지에는 게시글 Controller/Service가 없다. |

## backend/src/main/java/com/notgae/backend/post/repository

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/post/repository/PostRepository.java](../../backend/src/main/java/com/notgae/backend/post/repository/PostRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/realtime/chat/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatController.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatHistoryController.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/controller/StudyRoomChatHistoryController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |

## backend/src/main/java/com/notgae/backend/realtime/chat/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/domain/StudyRoomChatMessage.java) | 방·발신자·내용·생성 시각을 영속화하는 채팅 엔티티다. |

## backend/src/main/java/com/notgae/backend/realtime/chat/dto

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatHistoryResponse.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatHistoryResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatMessageResponse.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatMessageResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatSendRequest.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/dto/StudyRoomChatSendRequest.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/realtime/chat/event

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |
| [backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatSentEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/event/StudyRoomChatSentEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |

## backend/src/main/java/com/notgae/backend/realtime/chat/repository

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/repository/StudyRoomChatMessageRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/realtime/chat/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryService.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryService.java) | 가입·활성 상태를 검사하고 메시지 ID 커서로 채팅 이력을 조회한다. |
| [backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatService.java](../../backend/src/main/java/com/notgae/backend/realtime/chat/service/StudyRoomChatService.java) | 방 권한과 채팅 내용 검증 뒤 메시지를 저장하고 커밋 이후 전달할 이벤트를 발행한다. |

## backend/src/main/java/com/notgae/backend/realtime/config

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java](../../backend/src/main/java/com/notgae/backend/realtime/config/WebSocketConfig.java) | /ws STOMP 진입점, /app 전송 접두사, /topic 메모리 브로커, 인바운드 권한 검사와 소켓 등록·정리를 연결한다. |

## backend/src/main/java/com/notgae/backend/realtime/event

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAccessRevokedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAccessRevokedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAutoPlaybackSettingsChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomAutoPlaybackSettingsChangedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomOwnerConnectionChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomOwnerConnectionChangedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaybackChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaybackChangedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaylistChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomPlaylistChangedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomRosterChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomRosterChangedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomWatchSettingsChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/event/StudyRoomWatchSettingsChangedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |

## backend/src/main/java/com/notgae/backend/realtime/listener

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAccessRevokedListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAccessRevokedListener.java) | 탈퇴·강퇴·밴·폐쇄 이후 접근 회수 이벤트를 받아 관련 구독/소켓을 정리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAutoPlaybackSettingsEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomAutoPlaybackSettingsEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |
| [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListener.java) | STOMP 연결·해제 이벤트를 방장 온라인 registry와 연결한다. |
| [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaybackChangedEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaybackChangedEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |
| [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomPlaylistEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |
| [backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |
| [backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/listener/WebSocketSessionEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |

## backend/src/main/java/com/notgae/backend/realtime/presence/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/presence/controller/StudyRoomPresenceController.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/controller/StudyRoomPresenceController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |

## backend/src/main/java/com/notgae/backend/realtime/presence/dto

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/presence/dto/StudyRoomPresenceResponse.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/dto/StudyRoomPresenceResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/realtime/presence/listener

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/listener/StudyRoomPresenceEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |

## backend/src/main/java/com/notgae/backend/realtime/presence/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistry.java) | 회원의 활성 STOMP 연결과 온라인 실행 구간을 동기화한다. 방장 연결 상태 판단의 기준이다. |
| [backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinator.java) | 방장 마지막 연결 해제 후 유예 작업을 예약하고 복귀 시 취소한다. 유예 만료 처리 실패 시 재시도한다. |
| [backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java](../../backend/src/main/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistry.java) | STOMP 세션·구독과 방별 온라인 회원을 메모리에서 관리한다. 중복 연결과 마지막 연결 해제를 구분한다. |

## backend/src/main/java/com/notgae/backend/realtime/security

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java](../../backend/src/main/java/com/notgae/backend/realtime/security/StompInboundGuard.java) | CONNECT/SUBSCRIBE/SEND 등 STOMP 인바운드 메시지에서 인증·방 접근·목적지 허용 여부를 검증한다. |
| [backend/src/main/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationService.java](../../backend/src/main/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationService.java) | 실시간 방 접근에 필요한 활성 방·가입·회원 식별 검증을 제공한다. |

## backend/src/main/java/com/notgae/backend/realtime/session

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java](../../backend/src/main/java/com/notgae/backend/realtime/session/WebSocketSessionRegistry.java) | 실제 WebSocketSession을 등록·해제하고 접근 회수 대상 연결을 닫을 수 있게 관리한다. |

## backend/src/main/java/com/notgae/backend/realtime/studystatus/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/studystatus/controller/RoomStudyStatusController.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/controller/RoomStudyStatusController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |

## backend/src/main/java/com/notgae/backend/realtime/studystatus/dto

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomMemberStudyStatus.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyState.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyState.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyStatusSnapshot.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/dto/RoomStudyStatusSnapshot.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/realtime/studystatus/event

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusChangedEvent.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusChangedEvent.java) | 상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다. |
| [backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/event/RoomStudyStatusEventListener.java) | 이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조. |

## backend/src/main/java/com/notgae/backend/realtime/studystatus/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryService.java](../../backend/src/main/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryService.java) | 소속 회원의 공부 상태와 서버 시각을 조회해 방 전체 스냅샷을 만든다. |

## backend/src/main/java/com/notgae/backend/studyroom/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomBanController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomMemberQueryController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomMemberQueryController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomModerationController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomModerationController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java](../../backend/src/main/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |

## backend/src/main/java/com/notgae/backend/studyroom/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoom.java) | 방의 소유자·정원·공개범위·비밀번호·같이보기·자동재생·revision과 재생 상태를 관리하는 도메인 엔티티다. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomBan.java) | 방별 입장 금지 회원 관계를 저장한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomMember.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomMember.java) | 회원과 스터디룸의 소속 관계 및 가입 시각을 저장한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlayback.java) | 재생 상태, 영상, 기준 위치, anchorAt, revision을 관리하고 서버 시각에 따른 현재 위치를 계산하는 값 객체다. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackSnapshot.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackSnapshot.java) | 영속 도메인/값 객체. 저장 필드, 제약 및 상태 전환 메소드가 아래에 정리되어 있다. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStatus.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStopReason.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackStopReason.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistory.java) | 완료·건너뛰기·취소 항목을 활성 대기열과 분리해 최종 상태와 원본 정보를 보관한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistItem.java) | 활성 대기열 항목. 영상 메타데이터·신청자·정렬 순서·QUEUED/PLAYING 및 상태 전환을 관리한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueFinalStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueFinalStatus.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomQueueStatus.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomStatus.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomStatus.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |
| [backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomVisibility.java](../../backend/src/main/java/com/notgae/backend/studyroom/domain/StudyRoomVisibility.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |

## backend/src/main/java/com/notgae/backend/studyroom/dto

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/MyStudyRoomResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/MyStudyRoomResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomAutoPlaybackResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomAutoPlaybackResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomBanListResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomBanListResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomCreateRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomCreateRequest.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomJoinRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomJoinRequest.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomMembersResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomMembersResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPasswordChangeRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPasswordChangeRequest.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaybackRequests.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaybackRequests.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomPlaylistDtos.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomResponse.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomUpdateRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomUpdateRequest.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomVisibilityChangeRequest.java](../../backend/src/main/java/com/notgae/backend/studyroom/dto/StudyRoomVisibilityChangeRequest.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/studyroom/filter

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java](../../backend/src/main/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilter.java) | 복구가 끝나기 전 보호 대상 HTTP 요청을 거절하는 필터다. |

## backend/src/main/java/com/notgae/backend/studyroom/repository

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomBanRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomMemberRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistHistoryRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomStartupRecoveryScanRepository.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/StudyRoomStartupRecoveryScanRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/studyroom/repository/projection

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java](../../backend/src/main/java/com/notgae/backend/studyroom/repository/projection/RoomMemberCount.java) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## backend/src/main/java/com/notgae/backend/studyroom/scheduler

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java](../../backend/src/main/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionScheduler.java) | 완료 후보 처리 및 유휴 방 다음 항목 시작을 주기적으로 조정한다. 기능 플래그와 복구 게이트를 확인한다. |

## backend/src/main/java/com/notgae/backend/studyroom/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiter.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiter.java) | 비공개 방 비밀번호 가입 시도의 횟수·대기 시간을 관리해 반복 입력을 제한한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlService.java) | 방장 온라인 상태를 보장하는 실행 구간에서 자동재생 명령을 위임한다. skip 이력 확정 후 다음 영상 시작을 별도 트랜잭션에서 시도한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxService.java) | 자동재생 시작·중지·건너뛰기·조회. 방 잠금, 방장 권한, playback revision과 autoPlaybackRevision을 검사하며 상태 변경과 이벤트를 확정한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomIdleAutoPlaybackScanService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomIdleAutoPlaybackScanService.java) | 같이보기·자동재생이 켜지고 STOPPED이며 QUEUED 항목이 남은 방을 커서 방식으로 스캔한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryService.java) | 방 소속과 접근 조건을 검증한 뒤 회원 프로필 목록을 응답한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomModerationService.java) | 방장의 강퇴·밴·밴 해제와 밴 목록을 처리한다. 소속·공부 상태·자기 자신 대상 여부 등 서버 정책을 검사하고 접근 회수 이벤트를 발행한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackService.java) | 방장이 온라인인 조건에서만 다음 대기열 항목을 시작하도록 registry와 queue 서비스를 연결한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxService.java) | 방장 오프라인 유예 만료 후 방을 잠그고 재생 위치를 보존하며 OWNER_OFFLINE 중지 상태를 반영한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanService.java) | 재생 중인 방을 ID 커서와 배치 크기로 스캔하고 서버 재생 위치가 영상 길이에 도달한 후보를 반환한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackService.java) | 수동 play/pause/resume/seek/stop을 방장 권한과 예상 revision 검사 뒤 적용한다. 자동 대기열과의 충돌을 방지하고 새 스냅샷을 발행한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxService.java) | 사전 검사와 외부 API 이후의 최종 추가를 분리한다. 최종 추가는 방 행 잠금 안에서 자격·중복·신청 정책을 재검사하고 항목·쿨다운·변경 이벤트를 함께 기록한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishService.java) | 현재 항목과 revision/길이 조건을 확인해 종료·건너뛰기 이력을 확정하고 활성 대기열에서 제거한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistService.java) | 재생목록 조회, YouTube URL 추출·외부 검증, 추가 트랜잭션 위임, 삭제·순서 변경·같이보기 설정을 담당한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackService.java) | 유휴 상태의 방에서 FIFO 다음 항목을 선택하고 PLAYING 상태와 방의 재생 스냅샷을 일치시킨다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomRecoveryGate.java) | 시작 복구 완료 여부를 공유해 요청과 스케줄러의 진입을 제어한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomService.java) | 방 조회·생성·가입·탈퇴·수정·폐쇄·공개범위·비밀번호 변경을 처리한다. 회원/방 잠금, 단일 소속, 정원, 진행 중 세션, 밴과 비밀번호를 검사하고 캐시 및 실시간 이벤트를 갱신한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryRunner.java) | 시작 시 대상 방을 커서 배치로 순회하고 각 방 복구를 별도 트랜잭션으로 실행한다. 실패하면 기동을 실패시키고 완료 시 게이트를 개방한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxService.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxService.java) | 서버 재시작 뒤 방별 재생 상태와 대기열의 일관성을 복원한다. 중복 실행 가능한 복구 단위다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestLimiter.java) | DB 대기열 개수와 마지막 성공 신청 시각을 읽어 정책을 적용한다. 성공 시각은 영상 INSERT와 같은 트랜잭션에서 upsert한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicy.java) | 공개방 회원 3개/방 20개/30초 간격, 비공개방 회원 5개/방 30개/10초 간격을 검증한다. 영상 길이는 양수만 검사하며 최대 길이 제한은 없다. |
| [backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java](../../backend/src/main/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParser.java) | 허용된 YouTube HTTPS URL 형식과 호스트를 검사하고 11자리 영상 ID를 추출한다. |

## backend/src/main/java/com/notgae/backend/studyroom/youtube

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studyroom/youtube/ValidatedYoutubeVideo.java](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/ValidatedYoutubeVideo.java) | 검증된 영상 ID·제목·채널명·durationMs를 담으며 생성 시 필수 값과 양수 길이를 검사한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeDataApiConfig.java) | Google APIs RestClient(연결 3초·읽기 5초 제한)와 API 키를 받는 메타데이터 클라이언트를 등록한다. |
| [backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java](../../backend/src/main/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClient.java) | YouTube videos.list에서 영상 존재·공개/일부공개·외부 재생·라이브 여부와 양수 재생시간을 검증하고 제목·채널명·길이를 반환한다. |

## backend/src/main/java/com/notgae/backend/studysession/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |
| [backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java](../../backend/src/main/java/com/notgae/backend/studysession/controller/StudySessionStatisticsController.java) | HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조. |

## backend/src/main/java/com/notgae/backend/studysession/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySession.java) | STUDYING/PAUSED/COMPLETED 전환, 누적 공부시간, 재개·종료 시각과 버전을 관리한다. |
| [backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionSegment.java) | 실제로 공부한 연속 구간의 시작·끝 시각을 저장해 날짜 경계에 걸친 통계를 계산할 수 있게 한다. |
| [backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionStatus.java](../../backend/src/main/java/com/notgae/backend/studysession/domain/StudySessionStatus.java) | 도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조. |

## backend/src/main/java/com/notgae/backend/studysession/dto

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studysession/dto/DailyStudyTimeResponse.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/DailyStudyTimeResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionResponse.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStartRequest.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStartRequest.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStatisticsResponse.java](../../backend/src/main/java/com/notgae/backend/studysession/dto/StudySessionStatisticsResponse.java) | 요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/studysession/repository

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |
| [backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java](../../backend/src/main/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepository.java) | Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다. |

## backend/src/main/java/com/notgae/backend/studysession/repository/projection

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java](../../backend/src/main/java/com/notgae/backend/studysession/repository/projection/DailyStudyTimeProjection.java) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## backend/src/main/java/com/notgae/backend/studysession/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionService.java) | 회원별 공부 시작·일시정지·재개·종료와 현재/완료 기록을 처리한다. 종료 구간을 segment로 저장하고 공부 상태 변경 이벤트를 발행한다. |
| [backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java](../../backend/src/main/java/com/notgae/backend/studysession/service/StudySessionStatisticsService.java) | KST 오늘·월요일 시작 주간·월간 날짜별 합계를 구한다. 저장된 segment와 현재 STUDYING 구간을 합쳐 빈 날짜를 0으로 채운다. |

## backend/src/main/resources

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/resources/application.yml](../../backend/src/main/resources/application.yml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## backend/src/main/resources/db/migration

| 파일 | 역할 |
| --- | --- |
| [backend/src/main/resources/db/migration/V10__create_video_request_cooldowns.sql](../../backend/src/main/resources/db/migration/V10__create_video_request_cooldowns.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V11__add_study_room_auto_playback_revision.sql](../../backend/src/main/resources/db/migration/V11__add_study_room_auto_playback_revision.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V12__cancel_playlist_on_room_close.sql](../../backend/src/main/resources/db/migration/V12__cancel_playlist_on_room_close.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V1__create_study_cafe_schema.sql](../../backend/src/main/resources/db/migration/V1__create_study_cafe_schema.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V2__create_study_session_segments.sql](../../backend/src/main/resources/db/migration/V2__create_study_session_segments.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V3__enforce_single_study_room_membership.sql](../../backend/src/main/resources/db/migration/V3__enforce_single_study_room_membership.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V4__create_study_room_chat_messages.sql](../../backend/src/main/resources/db/migration/V4__create_study_room_chat_messages.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V5__add_study_room_visibility.sql](../../backend/src/main/resources/db/migration/V5__add_study_room_visibility.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V6__create_study_room_bans.sql](../../backend/src/main/resources/db/migration/V6__create_study_room_bans.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V7__create_study_room_playlist.sql](../../backend/src/main/resources/db/migration/V7__create_study_room_playlist.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V8__add_study_room_playback_state.sql](../../backend/src/main/resources/db/migration/V8__add_study_room_playback_state.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |
| [backend/src/main/resources/db/migration/V9__study_room_video_queue.sql](../../backend/src/main/resources/db/migration/V9__study_room_video_queue.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |

## backend/src/test/java/com/notgae/backend

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/BackendApplicationTests.java](../../backend/src/test/java/com/notgae/backend/BackendApplicationTests.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/StudyRoomAccessRevocationIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/realtime/StudyRoomAccessRevocationIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/StudyRoomModerationStompIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/realtime/StudyRoomModerationStompIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/StudyRoomOwnerOfflineNetworkIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/realtime/StudyRoomOwnerOfflineNetworkIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/StudyRoomStompNetworkIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/realtime/StudyRoomStompNetworkIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime/chat

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/chat/StudyRoomChatHistoryIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/realtime/chat/StudyRoomChatHistoryIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/chat/StudyRoomChatPersistenceIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/realtime/chat/StudyRoomChatPersistenceIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime/chat/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryServiceTest.java](../../backend/src/test/java/com/notgae/backend/realtime/chat/service/StudyRoomChatQueryServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/chat/service/StudyRoomChatServiceTest.java](../../backend/src/test/java/com/notgae/backend/realtime/chat/service/StudyRoomChatServiceTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime/listener

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListenerTest.java](../../backend/src/test/java/com/notgae/backend/realtime/listener/StudyRoomOwnerStompConnectionListenerTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListenerTest.java](../../backend/src/test/java/com/notgae/backend/realtime/listener/StudyRoomRosterChangedEventListenerTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime/presence/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistryTest.java](../../backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerConnectionRegistryTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinatorTest.java](../../backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomOwnerOfflineGraceCoordinatorTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistryTest.java](../../backend/src/test/java/com/notgae/backend/realtime/presence/service/StudyRoomPresenceRegistryTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime/security

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/security/StompInboundGuardTest.java](../../backend/src/test/java/com/notgae/backend/realtime/security/StompInboundGuardTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationServiceTest.java](../../backend/src/test/java/com/notgae/backend/realtime/security/StudyRoomAuthorizationServiceTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime/session

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/session/WebSocketSessionRegistryTest.java](../../backend/src/test/java/com/notgae/backend/realtime/session/WebSocketSessionRegistryTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/realtime/studystatus/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryServiceTest.java](../../backend/src/test/java/com/notgae/backend/realtime/studystatus/service/RoomStudyStatusQueryServiceTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/RoomPasswordEncoderTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/RoomPasswordEncoderTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackRevisionIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomAutoPlaybackRevisionIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomBanControllerTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomBanControllerTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerExceptionTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerExceptionTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomControllerTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackControllerTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaybackControllerTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistControllerTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistControllerTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistHttpIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/controller/StudyRoomPlaylistHttpIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomPlaybackTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistoryTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomPlaylistHistoryTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomRestartRecoveryTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomRestartRecoveryTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomVisibilityTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomVisibilityTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomWatchPlaybackConsistencyTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomWatchPlaybackConsistencyTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomWatchPolicyTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/domain/StudyRoomWatchPolicyTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom/filter

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilterTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/filter/StudyRoomRecoveryGateFilterTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom/repository

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomMembershipConstraintIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomMembershipConstraintIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomPlaybackRepositoryIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomPlaybackRepositoryIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepositoryIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistItemRepositoryIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistPersistenceIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomPlaylistPersistenceIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomRepositoryIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/repository/StudyRoomRepositoryIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom/scheduler

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionSchedulerTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/scheduler/StudyRoomPlaybackCompletionSchedulerTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiterTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/RoomJoinAttemptLimiterTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackControlServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomAutoPlaybackTxServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomConcurrencyIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomConcurrencyIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomMemberQueryServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomModerationServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomModerationServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomOnlineQueuePlaybackServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomOwnerOfflineTxServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackCompletionScanServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackEventIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackEventIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackRevisionTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackRevisionTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackServiceIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackServiceIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaybackServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistAddTxServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistConcurrencyIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistConcurrencyIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistFinishServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomPlaylistServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomQueueInteropIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomQueueInteropIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomQueuePlaybackServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxServiceTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomStartupRecoveryTxServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicyTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/StudyRoomVideoRequestPolicyTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParserTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/service/YoutubeVideoIdParserTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studyroom/youtube

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClientTest.java](../../backend/src/test/java/com/notgae/backend/studyroom/youtube/YoutubeVideoMetadataClientTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studysession

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studysession/StudySessionStatisticsIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studysession/StudySessionStatisticsIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studysession/controller

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionControllerTest.java](../../backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionControllerTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionOptimisticLockExceptionTest.java](../../backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionOptimisticLockExceptionTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionStatisticsControllerTest.java](../../backend/src/test/java/com/notgae/backend/studysession/controller/StudySessionStatisticsControllerTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studysession/domain

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studysession/domain/StudySessionTest.java](../../backend/src/test/java/com/notgae/backend/studysession/domain/StudySessionTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studysession/repository

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepositoryIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studysession/repository/StudySessionSegmentRepositoryIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |

## backend/src/test/java/com/notgae/backend/studysession/service

| 파일 | 역할 |
| --- | --- |
| [backend/src/test/java/com/notgae/backend/studysession/service/StudySessionConcurrencyIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studysession/service/StudySessionConcurrencyIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studysession/service/StudySessionHistoryServiceTest.java](../../backend/src/test/java/com/notgae/backend/studysession/service/StudySessionHistoryServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studysession/service/StudySessionRecoveryIntegrationTest.java](../../backend/src/test/java/com/notgae/backend/studysession/service/StudySessionRecoveryIntegrationTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studysession/service/StudySessionServiceTest.java](../../backend/src/test/java/com/notgae/backend/studysession/service/StudySessionServiceTest.java) | 백엔드 테스트. backend-tests 참조. |
| [backend/src/test/java/com/notgae/backend/studysession/service/StudySessionStatisticsServiceTest.java](../../backend/src/test/java/com/notgae/backend/studysession/service/StudySessionStatisticsServiceTest.java) | 백엔드 테스트. backend-tests 참조. |

## .

| 파일 | 역할 |
| --- | --- |
| [docker-compose.yml](../../docker-compose.yml) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## docs

| 파일 | 역할 |
| --- | --- |
| [docs/CONFIGURATION.md](../../docs/CONFIGURATION.md) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [docs/LOGIC.md](../../docs/LOGIC.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [docs/README.md](../../docs/README.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |

## exports/2026-11-06

| 파일 | 역할 |
| --- | --- |
| [exports/2026-11-06/CHATGPT_MEMORY_UPDATE.md](../../exports/2026-11-06/CHATGPT_MEMORY_UPDATE.md) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/2026-11-06/PACKAGE_MANIFEST.json](../../exports/2026-11-06/PACKAGE_MANIFEST.json) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/2026-11-06/demo-project-2026-11-06.zip](../../exports/2026-11-06/demo-project-2026-11-06.zip) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/2026-11-06/package_snapshot.py](../../exports/2026-11-06/package_snapshot.py) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/frontend-2-6-20261107-150058

| 파일 | 역할 |
| --- | --- |
| [exports/frontend-2-6-20261107-150058/environment.txt](../../exports/frontend-2-6-20261107-150058/environment.txt) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/frontend-2-6-20261107-150058/npm-ci-debug.log](../../exports/frontend-2-6-20261107-150058/npm-ci-debug.log) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/frontend-2-6-20261107-151008

| 파일 | 역할 |
| --- | --- |
| [exports/frontend-2-6-20261107-151008/01-npm-ci.log](../../exports/frontend-2-6-20261107-151008/01-npm-ci.log) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/frontend-2-6-20261107-151008/02-npm-test.log](../../exports/frontend-2-6-20261107-151008/02-npm-test.log) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/frontend-2-6-20261107-151008/03-npm-lint.log](../../exports/frontend-2-6-20261107-151008/03-npm-lint.log) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/frontend-2-6-20261107-151008/04-npm-build.log](../../exports/frontend-2-6-20261107-151008/04-npm-build.log) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/frontend-2-6-20261107-151008/environment.txt](../../exports/frontend-2-6-20261107-151008/environment.txt) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/frontend-2-6-20261107-151008/results.json](../../exports/frontend-2-6-20261107-151008/results.json) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/queue-ui-backup-20261107-144753/src/components

| 파일 | 역할 |
| --- | --- |
| [exports/queue-ui-backup-20261107-144753/src/components/RoomPlaylist.tsx](../../exports/queue-ui-backup-20261107-144753/src/components/RoomPlaylist.tsx) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/queue-ui-backup-20261107-144753/src/services

| 파일 | 역할 |
| --- | --- |
| [exports/queue-ui-backup-20261107-144753/src/services/roomPlaylistQueuePolicy.ts](../../exports/queue-ui-backup-20261107-144753/src/services/roomPlaylistQueuePolicy.ts) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/queue-ui-backup-20261107-144753/tests

| 파일 | 역할 |
| --- | --- |
| [exports/queue-ui-backup-20261107-144753/tests/roomPlaylistQueuePolicy.test.mjs](../../exports/queue-ui-backup-20261107-144753/tests/roomPlaylistQueuePolicy.test.mjs) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/uiux-20261108

| 파일 | 역할 |
| --- | --- |
| [exports/uiux-20261108/after-collapsed-disconnected.png](../../exports/uiux-20261108/after-collapsed-disconnected.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-member-1440-playing.png](../../exports/uiux-20261108/after-member-1440-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-member-320-playing.png](../../exports/uiux-20261108/after-member-320-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-member-390-playing.png](../../exports/uiux-20261108/after-member-390-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-member-player.png](../../exports/uiux-20261108/after-member-player.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-1440-playing.png](../../exports/uiux-20261108/after-owner-1440-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-390-empty.png](../../exports/uiux-20261108/after-owner-390-empty.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-390-off.png](../../exports/uiux-20261108/after-owner-390-off.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-390-paused.png](../../exports/uiux-20261108/after-owner-390-paused.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-390-playing.png](../../exports/uiux-20261108/after-owner-390-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-900-playing.png](../../exports/uiux-20261108/after-owner-900-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-conflict.png](../../exports/uiux-20261108/after-owner-conflict.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/after-owner-player.png](../../exports/uiux-20261108/after-owner-player.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before-member-1440-playing.png](../../exports/uiux-20261108/before-member-1440-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before-member-390-playing.png](../../exports/uiux-20261108/before-member-390-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before-member-player.png](../../exports/uiux-20261108/before-member-player.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before-owner-1440-playing.png](../../exports/uiux-20261108/before-owner-1440-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before-owner-390-playing.png](../../exports/uiux-20261108/before-owner-390-playing.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before-owner-player.png](../../exports/uiux-20261108/before-owner-player.png) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/uiux-20261108/before

| 파일 | 역할 |
| --- | --- |
| [exports/uiux-20261108/before/App.css](../../exports/uiux-20261108/before/App.css) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/RoomChat.tsx](../../exports/uiux-20261108/before/RoomChat.tsx) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/RoomPlayback.tsx](../../exports/uiux-20261108/before/RoomPlayback.tsx) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/RoomPlaylist.css](../../exports/uiux-20261108/before/RoomPlaylist.css) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/RoomPlaylist.tsx](../../exports/uiux-20261108/before/RoomPlaylist.tsx) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/YouTubeWatchPlayer.tsx](../../exports/uiux-20261108/before/YouTubeWatchPlayer.tsx) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/uiux-20261108/before/dist/assets

| 파일 | 역할 |
| --- | --- |
| [exports/uiux-20261108/before/dist/assets/CreateRoomPage-CsV6Axij.js](../../exports/uiux-20261108/before/dist/assets/CreateRoomPage-CsV6Axij.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/HomePage-BzLYQtmo.js](../../exports/uiux-20261108/before/dist/assets/HomePage-BzLYQtmo.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/LoginPage-C6zuyhvN.js](../../exports/uiux-20261108/before/dist/assets/LoginPage-C6zuyhvN.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/NotFoundPage-MI6XNuPc.js](../../exports/uiux-20261108/before/dist/assets/NotFoundPage-MI6XNuPc.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/RoomListPage-DShPy75V.js](../../exports/uiux-20261108/before/dist/assets/RoomListPage-DShPy75V.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/RoomMembershipPolicy-BWqglMkA.js](../../exports/uiux-20261108/before/dist/assets/RoomMembershipPolicy-BWqglMkA.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/RoomPage-DMTje1VB.js](../../exports/uiux-20261108/before/dist/assets/RoomPage-DMTje1VB.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/RoomPage-Dug0js3L.css](../../exports/uiux-20261108/before/dist/assets/RoomPage-Dug0js3L.css) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/RoomVisibilityBadge-CxORF36j.js](../../exports/uiux-20261108/before/dist/assets/RoomVisibilityBadge-CxORF36j.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/StudyPage-pFEK016B.js](../../exports/uiux-20261108/before/dist/assets/StudyPage-pFEK016B.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/index-B97u1fXA.js](../../exports/uiux-20261108/before/dist/assets/index-B97u1fXA.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/index-BjxECizK.css](../../exports/uiux-20261108/before/dist/assets/index-BjxECizK.css) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/studySessions-DVr95T2_.js](../../exports/uiux-20261108/before/dist/assets/studySessions-DVr95T2_.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/assets/useStudySession-Bawj5uwv.js](../../exports/uiux-20261108/before/dist/assets/useStudySession-Bawj5uwv.js) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/uiux-20261108/before/dist

| 파일 | 역할 |
| --- | --- |
| [exports/uiux-20261108/before/dist/favicon.svg](../../exports/uiux-20261108/before/dist/favicon.svg) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/icons.svg](../../exports/uiux-20261108/before/dist/icons.svg) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |
| [exports/uiux-20261108/before/dist/index.html](../../exports/uiux-20261108/before/dist/index.html) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## exports/uiux-20261108

| 파일 | 역할 |
| --- | --- |
| [exports/uiux-20261108/browser-results.json](../../exports/uiux-20261108/browser-results.json) | 과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존. |

## frontend

| 파일 | 역할 |
| --- | --- |
| [frontend/.dockerignore](../../frontend/.dockerignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/.gitignore](../../frontend/.gitignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/Dockerfile](../../frontend/Dockerfile) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/PARTICIPANT_GRID_QA.md](../../frontend/PARTICIPANT_GRID_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/PLAYBACK_QA.md](../../frontend/PLAYBACK_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/PLAYBACK_REVISION_QA.md](../../frontend/PLAYBACK_REVISION_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/PLAYLIST_QA.md](../../frontend/PLAYLIST_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/README.md](../../frontend/README.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/REALTIME_MODERATION_QA.md](../../frontend/REALTIME_MODERATION_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/ROOM_BAN_QA.md](../../frontend/ROOM_BAN_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/ROOM_KICK_QA.md](../../frontend/ROOM_KICK_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/ROOM_SETTINGS_QA.md](../../frontend/ROOM_SETTINGS_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/YOUTUBE_PLAYER_QA.md](../../frontend/YOUTUBE_PLAYER_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |

## frontend/docs

| 파일 | 역할 |
| --- | --- |
| [frontend/docs/AUTO_PLAYBACK_2_6_QA.md](../../frontend/docs/AUTO_PLAYBACK_2_6_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/docs/STUDY_ROOM_UIUX_20261108.md](../../frontend/docs/STUDY_ROOM_UIUX_20261108.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/docs/UIUX_RENEWAL_HANDOFF_2026-10-20.md](../../frontend/docs/UIUX_RENEWAL_HANDOFF_2026-10-20.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/docs/WEBSOCKET_AUTO_PLAYBACK_QA.md](../../frontend/docs/WEBSOCKET_AUTO_PLAYBACK_QA.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |

## frontend

| 파일 | 역할 |
| --- | --- |
| [frontend/eslint.config.js](../../frontend/eslint.config.js) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/index.html](../../frontend/index.html) | 보조 파일. 원본 링크로 확인 가능하며 실행 메소드 없음 또는 별도 도구 입력. |
| [frontend/nginx.conf](../../frontend/nginx.conf) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/openapi.moderation.runtime.json](../../frontend/openapi.moderation.runtime.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |
| [frontend/openapi.player.runtime.json](../../frontend/openapi.player.runtime.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |
| [frontend/openapi.playlist.runtime.json](../../frontend/openapi.playlist.runtime.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |
| [frontend/openapi.runtime.json](../../frontend/openapi.runtime.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |
| [frontend/package-lock.json](../../frontend/package-lock.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/package.json](../../frontend/package.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/playback-qa.png](../../frontend/playback-qa.png) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [frontend/playback-test-results.log](../../frontend/playback-test-results.log) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/playlist-qa.png](../../frontend/playlist-qa.png) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [frontend/playlist-test-results.log](../../frontend/playlist-test-results.log) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |

## frontend/public

| 파일 | 역할 |
| --- | --- |
| [frontend/public/favicon.svg](../../frontend/public/favicon.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [frontend/public/icons.svg](../../frontend/public/icons.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |

## frontend/src

| 파일 | 역할 |
| --- | --- |
| [frontend/src/App.css](../../frontend/src/App.css) | 화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음. |
| [frontend/src/App.tsx](../../frontend/src/App.tsx) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## frontend/src/assets

| 파일 | 역할 |
| --- | --- |
| [frontend/src/assets/react.svg](../../frontend/src/assets/react.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [frontend/src/assets/vite.svg](../../frontend/src/assets/vite.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |

## frontend/src/components

| 파일 | 역할 |
| --- | --- |
| [frontend/src/components/AuthControls.tsx](../../frontend/src/components/AuthControls.tsx) | AuthControls React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/ConfirmDialog.tsx](../../frontend/src/components/ConfirmDialog.tsx) | ConfirmDialog React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/LoginButton.tsx](../../frontend/src/components/LoginButton.tsx) | LoginButton React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/MyStudyRoom.tsx](../../frontend/src/components/MyStudyRoom.tsx) | MyStudyRoom React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/ParticipantGrid.css](../../frontend/src/components/ParticipantGrid.css) | 화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음. |
| [frontend/src/components/ParticipantGrid.tsx](../../frontend/src/components/ParticipantGrid.tsx) | 온라인 회원 프로필·공부시간·말풍선을 참여자 카드로 표시한다. |
| [frontend/src/components/RoomAccessSettings.tsx](../../frontend/src/components/RoomAccessSettings.tsx) | RoomAccessSettings React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomBanSettings.tsx](../../frontend/src/components/RoomBanSettings.tsx) | RoomBanSettings React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomChat.tsx](../../frontend/src/components/RoomChat.tsx) | STOMP 연결과 재접속·채팅 이력·참여자/공부/재생 상태를 화면과 연결한다. |
| [frontend/src/components/RoomError.tsx](../../frontend/src/components/RoomError.tsx) | RoomError React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomForm.tsx](../../frontend/src/components/RoomForm.tsx) | RoomForm React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomJoinDialog.tsx](../../frontend/src/components/RoomJoinDialog.tsx) | RoomJoinDialog React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomKickDialog.tsx](../../frontend/src/components/RoomKickDialog.tsx) | RoomKickDialog React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomMembershipPolicy.tsx](../../frontend/src/components/RoomMembershipPolicy.tsx) | RoomMembershipPolicy React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomPlayback.tsx](../../frontend/src/components/RoomPlayback.tsx) | 방장 재생 제어와 revision 일치 검사, YouTubeWatchPlayer 연결. |
| [frontend/src/components/RoomPlaylist.css](../../frontend/src/components/RoomPlaylist.css) | 화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음. |
| [frontend/src/components/RoomPlaylist.tsx](../../frontend/src/components/RoomPlaylist.tsx) | 영상 신청, 순서 이동, 삭제 확인과 현재 FIFO 상태 안내 UI. |
| [frontend/src/components/RoomPresence.tsx](../../frontend/src/components/RoomPresence.tsx) | RoomPresence React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/RoomVisibilityBadge.tsx](../../frontend/src/components/RoomVisibilityBadge.tsx) | RoomVisibilityBadge React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/SidebarNav.tsx](../../frontend/src/components/SidebarNav.tsx) | SidebarNav React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/SiteHeader.tsx](../../frontend/src/components/SiteHeader.tsx) | SiteHeader React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |
| [frontend/src/components/YouTubeWatchPlayer.css](../../frontend/src/components/YouTubeWatchPlayer.css) | 화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음. |
| [frontend/src/components/YouTubeWatchPlayer.tsx](../../frontend/src/components/YouTubeWatchPlayer.tsx) | IFrame 인스턴스 생성·해제, 서버 시계 전달, 준비/종료/오류/음량 UI. |

## frontend/src/config

| 파일 | 역할 |
| --- | --- |
| [frontend/src/config/navigation.ts](../../frontend/src/config/navigation.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## frontend/src/features/study

| 파일 | 역할 |
| --- | --- |
| [frontend/src/features/study/FocusTimerPanel.tsx](../../frontend/src/features/study/FocusTimerPanel.tsx) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/src/features/study/SessionHistory.tsx](../../frontend/src/features/study/SessionHistory.tsx) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/src/features/study/StudyStatistics.tsx](../../frontend/src/features/study/StudyStatistics.tsx) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/src/features/study/useStudySession.ts](../../frontend/src/features/study/useStudySession.ts) | React에서 공부 세션 복원·명령 실행·타이머 표시·오류·갱신 수명주기를 관리한다. |

## frontend/src/features/theme

| 파일 | 역할 |
| --- | --- |
| [frontend/src/features/theme/ThemeProvider.tsx](../../frontend/src/features/theme/ThemeProvider.tsx) | 테마 상태와 컨텍스트를 제공하고 사용자가 선택한 표시 모드를 UI에 반영한다. |
| [frontend/src/features/theme/ThemeToggle.tsx](../../frontend/src/features/theme/ThemeToggle.tsx) | 테마 상태와 컨텍스트를 제공하고 사용자가 선택한 표시 모드를 UI에 반영한다. |
| [frontend/src/features/theme/context.ts](../../frontend/src/features/theme/context.ts) | 테마 상태와 컨텍스트를 제공하고 사용자가 선택한 표시 모드를 UI에 반영한다. |

## frontend/src

| 파일 | 역할 |
| --- | --- |
| [frontend/src/index.css](../../frontend/src/index.css) | 화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음. |
| [frontend/src/main.tsx](../../frontend/src/main.tsx) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## frontend/src/pages

| 파일 | 역할 |
| --- | --- |
| [frontend/src/pages/CreateRoomPage.tsx](../../frontend/src/pages/CreateRoomPage.tsx) | CreateRoomPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다. |
| [frontend/src/pages/HomePage.tsx](../../frontend/src/pages/HomePage.tsx) | HomePage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다. |
| [frontend/src/pages/LoginPage.tsx](../../frontend/src/pages/LoginPage.tsx) | LoginPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다. |
| [frontend/src/pages/NotFoundPage.tsx](../../frontend/src/pages/NotFoundPage.tsx) | NotFoundPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다. |
| [frontend/src/pages/RoomListPage.tsx](../../frontend/src/pages/RoomListPage.tsx) | RoomListPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다. |
| [frontend/src/pages/RoomPage.tsx](../../frontend/src/pages/RoomPage.tsx) | 방 상세 화면에서 소속/권한, 타이머, 참여자, 채팅, 재생목록, 방장 설정을 결합한다. |
| [frontend/src/pages/StudyPage.tsx](../../frontend/src/pages/StudyPage.tsx) | StudyPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다. |

## frontend/src/router

| 파일 | 역할 |
| --- | --- |
| [frontend/src/router/router.tsx](../../frontend/src/router/router.tsx) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## frontend/src/services

| 파일 | 역할 |
| --- | --- |
| [frontend/src/services/api.ts](../../frontend/src/services/api.ts) | 공통 /api fetch, 세션 쿠키, JSON 파싱 및 ApiError 변환. |
| [frontend/src/services/auth.ts](../../frontend/src/services/auth.ts) | Google/Naver 로그인 진입점과 현재 회원 조회·로그아웃. anonymous와 서버 접근 실패를 구분한다. |
| [frontend/src/services/chatBubbles.ts](../../frontend/src/services/chatBubbles.ts) | 실시간 수신 채팅에만 4초 말풍선을 생성하고 메시지 ID 중복과 보관량을 제한한다. |
| [frontend/src/services/myStudyRoom.ts](../../frontend/src/services/myStudyRoom.ts) | 현재 회원 소속 방 조회와 루트 loader의 인증·소속 상태 결합. |
| [frontend/src/services/playbackClock.ts](../../frontend/src/services/playbackClock.ts) | 요청 왕복 시간의 제한된 편도 보정과 performance.now() 기반 목표 재생 위치 계산. |
| [frontend/src/services/roomActions.ts](../../frontend/src/services/roomActions.ts) | 가입·탈퇴·폐쇄·설정 오류를 UI 안내로 변환하고 탈퇴 전 공부 상태를 확인한다. |
| [frontend/src/services/roomAutoPlayback.ts](../../frontend/src/services/roomAutoPlayback.ts) | 자동재생 명령·두 revision 검사에 필요한 상태 관리. 이벤트 수신은 서버 재조회를 유발한다. |
| [frontend/src/services/roomAutoPlaybackControls.ts](../../frontend/src/services/roomAutoPlaybackControls.ts) | 방장/연결/스냅샷 일치 여부로 시작·중지·건너뛰기·수동 재생 UI 허용 여부를 계산한다. |
| [frontend/src/services/roomBans.ts](../../frontend/src/services/roomBans.ts) | 밴 등록·해제·조회, 응답 검증, 최신 요청 우선 목록 상태 관리. |
| [frontend/src/services/roomCapabilities.ts](../../frontend/src/services/roomCapabilities.ts) | 선택적 접속자/공부상태/채팅이력 API 가용성을 조회하고 없는 기능의 반복 재시도를 막는다. |
| [frontend/src/services/roomKick.ts](../../frontend/src/services/roomKick.ts) | 강퇴 권한 UI, 강퇴 요청 및 실제 소속 상실 확인. 네트워크 실패만으로 강퇴를 단정하지 않는다. |
| [frontend/src/services/roomParticipants.ts](../../frontend/src/services/roomParticipants.ts) | 회원 프로필 로스터와 온라인 ID 결합. 알 수 없는 회원은 제한된 재조회로 동기화한다. |
| [frontend/src/services/roomPlayback.ts](../../frontend/src/services/roomPlayback.ts) | 수동 재생 명령과 revision 전송, 스냅샷 검증, 조회 시계와 연결별 갱신. |
| [frontend/src/services/roomPlaylist.ts](../../frontend/src/services/roomPlaylist.ts) | 재생목록 API·YouTube URL 검증·응답 검증·오류 안내와 연결별 갱신 컨트롤러. |
| [frontend/src/services/roomPlaylistQueuePolicy.ts](../../frontend/src/services/roomPlaylistQueuePolicy.ts) | 현재 재생 항목을 삭제·이동하지 못하도록 UI를 제한하고 스냅샷 불일치 때 대기열 조작을 잠근다. |
| [frontend/src/services/roomStudyStatus.ts](../../frontend/src/services/roomStudyStatus.ts) | 서버 공부 상태 스냅샷/이벤트 검증과 클라이언트 단조 시계의 경과 시간 표시. |
| [frontend/src/services/studyRoomChat.ts](../../frontend/src/services/studyRoomChat.ts) | STOMP 연결과 구독 수명주기, 채팅 정규화·중복 제거, 각 방 실시간 상태 컨트롤러 연결. |
| [frontend/src/services/studyRoomChatHistory.ts](../../frontend/src/services/studyRoomChatHistory.ts) | 커서 이력 조회와 실시간 메시지 병합. 이전 연결의 늦은 응답을 무시한다. |
| [frontend/src/services/studyRoomPresence.ts](../../frontend/src/services/studyRoomPresence.ts) | 접속자 스냅샷 검증, 버전별 재조회, 연결 종료 시 요청 정리. |
| [frontend/src/services/studyRooms.ts](../../frontend/src/services/studyRooms.ts) | 스터디룸 REST 요청, 페이지 응답 정규화, 공개범위·비밀번호 입력 정책. |
| [frontend/src/services/studySessions.ts](../../frontend/src/services/studySessions.ts) | 공부 세션 REST API와 단조 시계 기반 표시 시간, 시간 문자열 형식화. |
| [frontend/src/services/studyStatistics.ts](../../frontend/src/services/studyStatistics.ts) | 오늘/주/월 통계 API 조회와 공부시간 표시. |
| [frontend/src/services/youtubePlayer.ts](../../frontend/src/services/youtubePlayer.ts) | YouTube IFrame API 로드, 서버 스냅샷 기반 cue/play/pause/seek 보정과 플레이어 오류 표시. 로컬 이벤트가 서버 다음 영상 명령을 만들지 않는다. |

## frontend/tests

| 파일 | 역할 |
| --- | --- |
| [frontend/tests/api.test.mjs](../../frontend/tests/api.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/auth.test.mjs](../../frontend/tests/auth.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/chatNetwork.test.mjs](../../frontend/tests/chatNetwork.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/myStudyRoom.test.mjs](../../frontend/tests/myStudyRoom.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/participants.test.mjs](../../frontend/tests/participants.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/room-policy-preview.mjs](../../frontend/tests/room-policy-preview.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/room-uiux-browser.mjs](../../frontend/tests/room-uiux-browser.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomActions.test.mjs](../../frontend/tests/roomActions.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomAutoPlayback.test.mjs](../../frontend/tests/roomAutoPlayback.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomAutoPlaybackControls.test.mjs](../../frontend/tests/roomAutoPlaybackControls.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomAutoPlaybackStomp.test.mjs](../../frontend/tests/roomAutoPlaybackStomp.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomBans.test.mjs](../../frontend/tests/roomBans.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomCapabilities.test.mjs](../../frontend/tests/roomCapabilities.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomJoin.test.mjs](../../frontend/tests/roomJoin.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomKick.test.mjs](../../frontend/tests/roomKick.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomPlayback.test.mjs](../../frontend/tests/roomPlayback.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomPlaylist.test.mjs](../../frontend/tests/roomPlaylist.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomPlaylistQueuePolicy.test.mjs](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomRealtimeModeration.test.mjs](../../frontend/tests/roomRealtimeModeration.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomSettings.test.mjs](../../frontend/tests/roomSettings.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomStudyStatus.test.mjs](../../frontend/tests/roomStudyStatus.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/roomVisibility.test.mjs](../../frontend/tests/roomVisibility.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/statistics-preview.mjs](../../frontend/tests/statistics-preview.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/stomp-fixture.mjs](../../frontend/tests/stomp-fixture.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/studyRoomChat.test.mjs](../../frontend/tests/studyRoomChat.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/studyRoomChatHistory.test.mjs](../../frontend/tests/studyRoomChatHistory.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/studyRoomPresence.test.mjs](../../frontend/tests/studyRoomPresence.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/studySessions.test.mjs](../../frontend/tests/studySessions.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/studyStatistics.test.mjs](../../frontend/tests/studyStatistics.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/tests/youtubePlayer.test.mjs](../../frontend/tests/youtubePlayer.test.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## frontend

| 파일 | 역할 |
| --- | --- |
| [frontend/tsconfig.app.json](../../frontend/tsconfig.app.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/tsconfig.json](../../frontend/tsconfig.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/tsconfig.node.json](../../frontend/tsconfig.node.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [frontend/uiux-test-results.txt](../../frontend/uiux-test-results.txt) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [frontend/vite.config.ts](../../frontend/vite.config.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [frontend/youtube-player-qa.png](../../frontend/youtube-player-qa.png) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [frontend/youtube-player-test-results.log](../../frontend/youtube-player-test-results.log) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |

## .

| 파일 | 역할 |
| --- | --- |
| [paper-fold-deploy.tar.gz](../../paper-fold-deploy.tar.gz) | 배포/도구 바이너리 아카이브. 내부 생성 파일은 소스 메소드 분석 대상에서 제외. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/.gitignore](../../paper-fold/.gitignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [paper-fold/.npmrc](../../paper-fold/.npmrc) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## paper-fold/.openai

| 파일 | 역할 |
| --- | --- |
| [paper-fold/.openai/hosting.json](../../paper-fold/.openai/hosting.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/README.md](../../paper-fold/README.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |

## paper-fold/app/api/records

| 파일 | 역할 |
| --- | --- |
| [paper-fold/app/api/records/route.ts](../../paper-fold/app/api/records/route.ts) | 종이접기 랭킹 API. GET은 접기 횟수 내림차순·생성 시각 오름차순 상위 100개를 반환한다. POST는 Zod 입력 검증과 서버 simulate 재계산 후 UUID 중복 삽입을 무시하며 기록을 저장한다. |

## paper-fold/app

| 파일 | 역할 |
| --- | --- |
| [paper-fold/app/chatgpt-auth.ts](../../paper-fold/app/chatgpt-auth.ts) | Sites 서버 요청의 인증 헤더를 읽고 로그인/로그아웃 경로 및 인증 필요 페이지 처리를 제공한다. |
| [paper-fold/app/globals.css](../../paper-fold/app/globals.css) | 화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음. |
| [paper-fold/app/layout.tsx](../../paper-fold/app/layout.tsx) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [paper-fold/app/page.tsx](../../paper-fold/app/page.tsx) | 종이접기 시뮬레이터 화면. 크기·두께·접기 방향 입력, 시뮬레이션 결과와 랭킹 조회/저장을 결합한다. |

## paper-fold/build

| 파일 | 역할 |
| --- | --- |
| [paper-fold/build/connector-preview-plugin.mjs](../../paper-fold/build/connector-preview-plugin.mjs) | Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다. |
| [paper-fold/build/connector-preview-worker.mjs](../../paper-fold/build/connector-preview-worker.mjs) | Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다. |
| [paper-fold/build/sites-vite-plugin.LICENSE](../../paper-fold/build/sites-vite-plugin.LICENSE) | 보조 파일. 원본 링크로 확인 가능하며 실행 메소드 없음 또는 별도 도구 입력. |
| [paper-fold/build/sites-vite-plugin.ts](../../paper-fold/build/sites-vite-plugin.ts) | Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다. |
| [paper-fold/build/sites-worker.ts](../../paper-fold/build/sites-worker.ts) | Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/cloudflare-env.d.ts](../../paper-fold/cloudflare-env.d.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [paper-fold/components.json](../../paper-fold/components.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |

## paper-fold/components

| 파일 | 역할 |
| --- | --- |
| [paper-fold/components/connector-error.tsx](../../paper-fold/components/connector-error.tsx) | connector-error React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다. |

## paper-fold/components/ui

| 파일 | 역할 |
| --- | --- |
| [paper-fold/components/ui/accordion.tsx](../../paper-fold/components/ui/accordion.tsx) | accordion UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/alert-dialog.tsx](../../paper-fold/components/ui/alert-dialog.tsx) | alert-dialog UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/alert.tsx](../../paper-fold/components/ui/alert.tsx) | alert UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/aspect-ratio.tsx](../../paper-fold/components/ui/aspect-ratio.tsx) | aspect-ratio UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/attachment.tsx](../../paper-fold/components/ui/attachment.tsx) | attachment UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/avatar.tsx](../../paper-fold/components/ui/avatar.tsx) | avatar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/badge.tsx](../../paper-fold/components/ui/badge.tsx) | badge UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/breadcrumb.tsx](../../paper-fold/components/ui/breadcrumb.tsx) | breadcrumb UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/bubble.tsx](../../paper-fold/components/ui/bubble.tsx) | bubble UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/button-group.tsx](../../paper-fold/components/ui/button-group.tsx) | button-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/button.tsx](../../paper-fold/components/ui/button.tsx) | button UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/calendar.tsx](../../paper-fold/components/ui/calendar.tsx) | calendar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/card.tsx](../../paper-fold/components/ui/card.tsx) | card UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/carousel.tsx](../../paper-fold/components/ui/carousel.tsx) | carousel UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/chart.tsx](../../paper-fold/components/ui/chart.tsx) | chart UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/checkbox.tsx](../../paper-fold/components/ui/checkbox.tsx) | checkbox UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/collapsible.tsx](../../paper-fold/components/ui/collapsible.tsx) | collapsible UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/combobox.tsx](../../paper-fold/components/ui/combobox.tsx) | combobox UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/command.tsx](../../paper-fold/components/ui/command.tsx) | command UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/context-menu.tsx](../../paper-fold/components/ui/context-menu.tsx) | context-menu UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/dialog.tsx](../../paper-fold/components/ui/dialog.tsx) | dialog UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/direction.tsx](../../paper-fold/components/ui/direction.tsx) | direction UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/drawer.tsx](../../paper-fold/components/ui/drawer.tsx) | drawer UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/dropdown-menu.tsx](../../paper-fold/components/ui/dropdown-menu.tsx) | dropdown-menu UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/empty.tsx](../../paper-fold/components/ui/empty.tsx) | empty UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/field.tsx](../../paper-fold/components/ui/field.tsx) | field UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/form.tsx](../../paper-fold/components/ui/form.tsx) | form UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/hover-card.tsx](../../paper-fold/components/ui/hover-card.tsx) | hover-card UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/input-group.tsx](../../paper-fold/components/ui/input-group.tsx) | input-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/input-otp.tsx](../../paper-fold/components/ui/input-otp.tsx) | input-otp UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/input.tsx](../../paper-fold/components/ui/input.tsx) | input UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/item.tsx](../../paper-fold/components/ui/item.tsx) | item UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/kbd.tsx](../../paper-fold/components/ui/kbd.tsx) | kbd UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/label.tsx](../../paper-fold/components/ui/label.tsx) | label UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/marker.tsx](../../paper-fold/components/ui/marker.tsx) | marker UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/menubar.tsx](../../paper-fold/components/ui/menubar.tsx) | menubar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/message-scroller.tsx](../../paper-fold/components/ui/message-scroller.tsx) | message-scroller UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/message.tsx](../../paper-fold/components/ui/message.tsx) | message UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/native-select.tsx](../../paper-fold/components/ui/native-select.tsx) | native-select UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/navigation-menu.tsx](../../paper-fold/components/ui/navigation-menu.tsx) | navigation-menu UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/pagination.tsx](../../paper-fold/components/ui/pagination.tsx) | pagination UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/popover.tsx](../../paper-fold/components/ui/popover.tsx) | popover UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/progress.tsx](../../paper-fold/components/ui/progress.tsx) | progress UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/radio-group.tsx](../../paper-fold/components/ui/radio-group.tsx) | radio-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/resizable.tsx](../../paper-fold/components/ui/resizable.tsx) | resizable UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/scroll-area.tsx](../../paper-fold/components/ui/scroll-area.tsx) | scroll-area UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/select.tsx](../../paper-fold/components/ui/select.tsx) | select UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/separator.tsx](../../paper-fold/components/ui/separator.tsx) | separator UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/sheet.tsx](../../paper-fold/components/ui/sheet.tsx) | sheet UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/sidebar.tsx](../../paper-fold/components/ui/sidebar.tsx) | sidebar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/skeleton.tsx](../../paper-fold/components/ui/skeleton.tsx) | skeleton UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/slider.tsx](../../paper-fold/components/ui/slider.tsx) | slider UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/sonner.tsx](../../paper-fold/components/ui/sonner.tsx) | sonner UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/spinner.tsx](../../paper-fold/components/ui/spinner.tsx) | spinner UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/switch.tsx](../../paper-fold/components/ui/switch.tsx) | switch UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/table.tsx](../../paper-fold/components/ui/table.tsx) | table UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/tabs.tsx](../../paper-fold/components/ui/tabs.tsx) | tabs UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/textarea.tsx](../../paper-fold/components/ui/textarea.tsx) | textarea UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/toggle-group.tsx](../../paper-fold/components/ui/toggle-group.tsx) | toggle-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/toggle.tsx](../../paper-fold/components/ui/toggle.tsx) | toggle UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |
| [paper-fold/components/ui/tooltip.tsx](../../paper-fold/components/ui/tooltip.tsx) | tooltip UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다. |

## paper-fold/db

| 파일 | 역할 |
| --- | --- |
| [paper-fold/db/index.ts](../../paper-fold/db/index.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [paper-fold/db/schema.ts](../../paper-fold/db/schema.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/drizzle.config.ts](../../paper-fold/drizzle.config.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold/drizzle

| 파일 | 역할 |
| --- | --- |
| [paper-fold/drizzle/0000_adorable_gauntlet.sql](../../paper-fold/drizzle/0000_adorable_gauntlet.sql) | DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조. |

## paper-fold/drizzle/meta

| 파일 | 역할 |
| --- | --- |
| [paper-fold/drizzle/meta/0000_snapshot.json](../../paper-fold/drizzle/meta/0000_snapshot.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |
| [paper-fold/drizzle/meta/_journal.json](../../paper-fold/drizzle/meta/_journal.json) | 데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/eslint.config.mjs](../../paper-fold/eslint.config.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold/examples/d1/app/api/notes

| 파일 | 역할 |
| --- | --- |
| [paper-fold/examples/d1/app/api/notes/route.ts](../../paper-fold/examples/d1/app/api/notes/route.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold/examples/d1/db

| 파일 | 역할 |
| --- | --- |
| [paper-fold/examples/d1/db/schema.ts](../../paper-fold/examples/d1/db/schema.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold/hooks

| 파일 | 역할 |
| --- | --- |
| [paper-fold/hooks/use-mobile.ts](../../paper-fold/hooks/use-mobile.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold/lib

| 파일 | 역할 |
| --- | --- |
| [paper-fold/lib/connector-context.ts](../../paper-fold/lib/connector-context.ts) | Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈. |
| [paper-fold/lib/connector-contract.mts](../../paper-fold/lib/connector-contract.mts) | Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈. |
| [paper-fold/lib/connector-errors.mts](../../paper-fold/lib/connector-errors.mts) | Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈. |
| [paper-fold/lib/connector-preview.d.ts](../../paper-fold/lib/connector-preview.d.ts) | Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈. |
| [paper-fold/lib/connectors.ts](../../paper-fold/lib/connectors.ts) | Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈. |
| [paper-fold/lib/physics.ts](../../paper-fold/lib/physics.ts) | 종이 너비·높이를 mm로 변환하고 각 x/y 접기마다 두께와 곡률 비용을 적용한다. 더 접을 수 없는 길이면 거절한다. |
| [paper-fold/lib/utils.ts](../../paper-fold/lib/utils.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/next-env.d.ts](../../paper-fold/next-env.d.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [paper-fold/next.config.ts](../../paper-fold/next.config.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [paper-fold/package-lock.json](../../paper-fold/package-lock.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [paper-fold/package.json](../../paper-fold/package.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [paper-fold/postcss.config.mjs](../../paper-fold/postcss.config.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## paper-fold/public

| 파일 | 역할 |
| --- | --- |
| [paper-fold/public/favicon.svg](../../paper-fold/public/favicon.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [paper-fold/public/file.svg](../../paper-fold/public/file.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [paper-fold/public/globe.svg](../../paper-fold/public/globe.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |
| [paper-fold/public/window.svg](../../paper-fold/public/window.svg) | 정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음. |

## paper-fold/scripts

| 파일 | 역할 |
| --- | --- |
| [paper-fold/scripts/build-verified.sh](../../paper-fold/scripts/build-verified.sh) | 실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조. |

## paper-fold/scripts/connector-preview

| 파일 | 역할 |
| --- | --- |
| [paper-fold/scripts/connector-preview/connector-preview-session.mjs](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/connector-preview/host-binding.mjs](../../paper-fold/scripts/connector-preview/host-binding.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/connector-preview/protocol.mjs](../../paper-fold/scripts/connector-preview/protocol.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |

## paper-fold/scripts

| 파일 | 역할 |
| --- | --- |
| [paper-fold/scripts/execution-profile.mjs](../../paper-fold/scripts/execution-profile.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/install-ci.mjs](../../paper-fold/scripts/install-ci.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/install-ci.sh](../../paper-fold/scripts/install-ci.sh) | 실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조. |
| [paper-fold/scripts/install-pnpm.sh](../../paper-fold/scripts/install-pnpm.sh) | 실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조. |
| [paper-fold/scripts/npm-install.mjs](../../paper-fold/scripts/npm-install.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/pnpm-install.mjs](../../paper-fold/scripts/pnpm-install.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/run-framework.mjs](../../paper-fold/scripts/run-framework.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/sites-env.mjs](../../paper-fold/scripts/sites-env.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |
| [paper-fold/scripts/sites-env.sh](../../paper-fold/scripts/sites-env.sh) | 실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조. |
| [paper-fold/scripts/test-physics.mjs](../../paper-fold/scripts/test-physics.mjs) | 개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/tsconfig.json](../../paper-fold/tsconfig.json) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [paper-fold/tsconfig.tsbuildinfo](../../paper-fold/tsconfig.tsbuildinfo) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |

## paper-fold/vendor

| 파일 | 역할 |
| --- | --- |
| [paper-fold/vendor/shadcn-tailwind-4.13.0.LICENSE.md](../../paper-fold/vendor/shadcn-tailwind-4.13.0.LICENSE.md) | 설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별. |
| [paper-fold/vendor/shadcn-tailwind-4.13.0.css](../../paper-fold/vendor/shadcn-tailwind-4.13.0.css) | 화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음. |

## paper-fold

| 파일 | 역할 |
| --- | --- |
| [paper-fold/vite.config.ts](../../paper-fold/vite.config.ts) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## scripts/readme

| 파일 | 역할 |
| --- | --- |
| [scripts/readme/.gitignore](../../scripts/readme/.gitignore) | 실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조. |
| [scripts/readme/JavaCatalog.java](../../scripts/readme/JavaCatalog.java) | 보조 파일. 원본 링크로 확인 가능하며 실행 메소드 없음 또는 별도 도구 입력. |
| [scripts/readme/generate.mjs](../../scripts/readme/generate.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |
| [scripts/readme/verify.mjs](../../scripts/readme/verify.mjs) | 아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다. |

## 디렉터리 단위 기록

| 경로 | 분류 |
| --- | --- |
| `.git/` | Git 내부 이력/객체 |
| `.pnpm-store/` | 의존성·캐시·생성 산출물 |
| `backend/.gradle/` | 의존성·캐시·생성 산출물 |
| `backend/build/` | 의존성·캐시·생성 산출물 |
| `frontend/dist/` | 의존성·캐시·생성 산출물 |
| `frontend/node_modules/` | 의존성·캐시·생성 산출물 |
| `paper-fold/.git/` | Git 내부 이력/객체 |
| `paper-fold/.next/` | 의존성·캐시·생성 산출물 |
| `paper-fold/.npm-cache/` | 의존성·캐시·생성 산출물 |
| `paper-fold/.sites-runtime/` | 의존성·캐시·생성 산출물 |
| `paper-fold/.wrangler/` | 의존성·캐시·생성 산출물 |
| `paper-fold/dist/` | 의존성·캐시·생성 산출물 |
| `paper-fold/node_modules/` | 의존성·캐시·생성 산출물 |
