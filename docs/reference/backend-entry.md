# backend-entry 파일·메소드 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## 패키지 com.notgae.backend

애플리케이션 시작 및 검증.

### BackendApplication.java

소스: [backend/src/main/java/com/notgae/backend/BackendApplication.java](../../backend/src/main/java/com/notgae/backend/BackendApplication.java)

Spring Boot 애플리케이션 시작점. 컴포넌트 스캔과 자동 설정을 시작한다.

타입: `CLASS BackendApplication @SpringBootApplication @EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO) public`

| 선언 / 위치 | 처리·조건·반환 |
| --- | --- |
| `@PostConstruct public void started()`<br>[backend/src/main/java/com/notgae/backend/BackendApplication.java:15](../../backend/src/main/java/com/notgae/backend/BackendApplication.java#L15) | 호출 대상: `TimeZone.setDefault`, `TimeZone.getTimeZone` |
| `public static void main(String[] args)`<br>[backend/src/main/java/com/notgae/backend/BackendApplication.java:20](../../backend/src/main/java/com/notgae/backend/BackendApplication.java#L20) | 호출 대상: `SpringApplication.run` |
